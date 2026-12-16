import static java.nio.charset.StandardCharsets.UTF_8;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import jakarta.xml.ws.Endpoint;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectOutputStream;
import java.io.StreamCorruptedException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketAddress;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.rmi.Remote;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.RMIServerSocketFactory;
import java.rmi.server.UnicastRemoteObject;
import java.util.Arrays;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import judge.NetworkServer;
import judge.NetworkServerFactory;
import judge.ServerOutcome;
import judge.TestContext;
import judge.TestcaseManager;

/**
 * Default-package adapter bridging judge.AutoJudge to the existing Lab server logic, protocol
 * handlers, RMI remotes, and SOAP services without breaking backward compatibility.
 */
public final class LabServerAdapter implements NetworkServerFactory {
  public LabServerAdapter() {}

  @Override
  public NetworkServer create(
      TestcaseManager.ExerciseSpec exercise, Integer portOverride, int timeoutMs) {
    return new ManagedLabServer(exercise, portOverride, timeoutMs);
  }

  private static final class ManagedLabServer implements NetworkServer {
    private final TestcaseManager.ExerciseSpec exercise;
    private final int port;
    private final int timeoutMs;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicReference<TestContext> currentContext = new AtomicReference<>();

    private ServerSocket tcpServer;
    private DatagramSocket udpSocket;
    private Thread ioThread;
    private Registry rmiRegistry;
    private Remote rmiRemote;
    private Endpoint soapEndpoint;

    ManagedLabServer(TestcaseManager.ExerciseSpec exercise, Integer portOverride, int timeoutMs) {
      this.exercise = exercise;
      this.port = portOverride != null ? portOverride : exercise.defaultPort();
      this.timeoutMs = Math.max(200, timeoutMs);
    }

    @Override
    public void start() throws IOException {
      TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
      initializeLabState();

      if (exercise.isTcp()) {
        startTcp();
      } else if (exercise.isUdp()) {
        startUdp();
      } else if (exercise.isRmi()) {
        startRmi();
      } else {
        startSoap();
      }
    }

    private void initializeLabState() {
      Lab.code = exercise.code();
      Lab.protocol = exercise.protocol();
      Lab.task = exercise.task();
      Lab.meta = exercise.meta() != null ? exercise.meta() : new JsonObject();
      Lab.port = port;
      Lab.sequential = false;
      Lab.sessions.clear();
      JsonArray testsArr = new JsonArray();
      for (TestcaseManager.TestcaseSpec t : exercise.tests()) {
        JsonObject o = new JsonObject();
        o.add("input", t.input());
        o.add("expected", t.expected());
        testsArr.add(o);
      }
      Lab.tests = testsArr;
      Lab.judgeContext = null;
    }

    private void startTcp() throws IOException {
      ServerSocket ss = new ServerSocket();
      ss.setReuseAddress(true);
      ss.bind(new InetSocketAddress(InetAddress.getByName(Lab.HOST), port), 20);
      this.tcpServer = ss;
      this.running.set(true);

      CountDownLatch ready = new CountDownLatch(1);
      this.ioThread =
          Thread.ofVirtual()
              .name("judge-tcp-" + port)
              .start(
                  () -> {
                    ready.countDown();
                    while (running.get() && !ss.isClosed()) {
                      Socket s;
                      try {
                        s = ss.accept();
                      } catch (IOException e) {
                        if (!running.get() || ss.isClosed()) break;
                        continue;
                      }
                      TestContext ctx = currentContext.get();
                      if (ctx == null || !ctx.tryClaimTcpConnection()) {
                        closeQuietly(s);
                        continue;
                      }
                      Thread.ofVirtual()
                          .name("judge-tcp-conn-" + ctx.testIndex())
                          .start(() -> handleTcpClient(s, ctx));
                    }
                  });
      awaitLatch(ready);
    }

    private void handleTcpClient(Socket s, TestContext ctx) {
      ctx.registerResource(s);
      try (s) {
        s.setSoTimeout(timeoutMs);
        Object answer = Lab.exchange(s);
        if (!ctx.isClosed()) {
          Lab.grade(answer);
        }
      } catch (SocketTimeoutException e) {
        ctx.completeOutcome(
            ServerOutcome.timeout("Quá thời gian chờ dữ liệu (" + timeoutMs + " ms)", true, ctx.isRequested()));
      } catch (Lab.ProtocolViolationException | InvalidClassException | StreamCorruptedException | ClassNotFoundException e) {
        ctx.completeOutcome(
            ServerOutcome.explicitProtocolError(
                e.getMessage() != null ? e.getMessage() : e.toString(), ctx.isRequested(), null));
      } catch (Lab.ClientClosedException | EOFException e) {
        ctx.completeOutcome(
            ServerOutcome.connectionDrop(
                e.getMessage() != null ? e.getMessage() : "Client đóng kết nối trước khi hoàn tất",
                ctx.isRequested()));
      } catch (SocketException e) {
        if (!ctx.isClosed()) {
          ctx.completeOutcome(
              ServerOutcome.connectionDrop(
                  "Kết nối bị ngắt: " + (e.getMessage() != null ? e.getMessage() : e.toString()),
                  ctx.isRequested()));
        }
      } catch (Exception e) {
        if (!ctx.isClosed()) {
          ctx.completeOutcome(
              ServerOutcome.explicitProtocolError(
                  e.getMessage() != null ? e.getMessage() : e.toString(), ctx.isRequested(), null));
        }
      } finally {
        ctx.unregisterResource(s);
      }
    }

    private void startUdp() throws IOException {
      DatagramSocket ds = new DatagramSocket(null);
      ds.setReuseAddress(true);
      ds.bind(new InetSocketAddress(InetAddress.getByName(Lab.HOST), port));
      ds.setSoTimeout(100);
      this.udpSocket = ds;
      this.running.set(true);

      CountDownLatch ready = new CountDownLatch(1);
      this.ioThread =
          Thread.ofVirtual()
              .name("judge-udp-" + port)
              .start(
                  () -> {
                    ready.countDown();
                    boolean isObject =
                        exercise.protocol().equals("UDP809")
                            || exercise.protocol().equals("UDP2209");
                    byte[] buf = new byte[65535];
                    while (running.get() && !ds.isClosed()) {
                      DatagramPacket packet = new DatagramPacket(buf, buf.length);
                      try {
                        ds.receive(packet);
                      } catch (SocketTimeoutException e) {
                        continue;
                      } catch (IOException e) {
                        if (!running.get() || ds.isClosed()) break;
                        continue;
                      }

                      TestContext ctx = currentContext.get();
                      if (ctx == null || ctx.isClosed() || ctx.outcomeFuture().isDone()) {
                        // Discard stale packet from previous testcase or after completion
                        continue;
                      }
                      handleUdpPacket(ds, packet, ctx, isObject);
                    }
                  });
      awaitLatch(ready);
    }

    private void handleUdpPacket(
        DatagramSocket ds, DatagramPacket packet, TestContext ctx, boolean isObject) {
      SocketAddress peer = packet.getSocketAddress();
      byte[] bytes = Arrays.copyOf(packet.getData(), packet.getLength());
      String text = new String(bytes, UTF_8);
      ctx.markConnected();
      try {
        if (text.startsWith(";")) {
          Lab.check(text.substring(1));
          ctx.markRequested();
          String id = UUID.randomUUID().toString().substring(0, 8);
          var buffer = new ByteArrayOutputStream();
          buffer.write(id.getBytes(UTF_8));
          if (isObject) {
            try (var out = new ObjectOutputStream(buffer)) {
              out.writeObject(Lab.objectValue());
            }
          } else {
            buffer.write((";" + ctx.input().getAsString()).getBytes(UTF_8));
          }
          byte[] outBytes = buffer.toByteArray();
          ds.send(new DatagramPacket(outBytes, outBytes.length, peer));
          ctx.udpTurns().clear();
          ctx.udpTurns().put(peer, new TestContext.UdpTurn(id, System.nanoTime()));
        } else {
          TestContext.UdpTurn turn = ctx.udpTurns().get(peer);
          if (turn == null || !text.startsWith(turn.requestId() + (isObject ? "" : ";"))) {
            throw new Lab.ProtocolViolationException("Sai requestId hoặc socket UDP");
          }
          ctx.udpTurns().remove(peer);
          Object submitted =
              isObject
                  ? Lab.readObject(
                      Lab.objects(new ByteArrayInputStream(bytes, 8, bytes.length - 8)))
                  : text.substring(9);
          if (!ctx.isClosed()) {
            Lab.grade(submitted);
          }
        }
      } catch (Exception e) {
        if (!ctx.isClosed()) {
          ctx.completeOutcome(
              ServerOutcome.explicitProtocolError(
                  e.getMessage() != null ? e.getMessage() : e.toString(), ctx.isRequested(), null));
        }
      }
    }

    private void startRmi() throws IOException {
      try {
        System.setProperty("java.rmi.server.hostname", Lab.HOST);
        RMIServerSocketFactory localFactory =
            p -> {
              ServerSocket ss = new ServerSocket();
              ss.setReuseAddress(true);
              ss.bind(new InetSocketAddress(InetAddress.getByName(Lab.HOST), p), 20);
              return ss;
            };
        this.rmiRegistry = LocateRegistry.createRegistry(port, null, localFactory);
        this.rmiRemote =
            switch (exercise.protocol()) {
              case "RMIDataService" -> new DataRemote();
              case "RMICharacterService" -> new CharacterRemote();
              case "RMIByteService" -> new ByteRemote();
              default -> new ObjectRemote();
            };
        Remote stub = UnicastRemoteObject.exportObject(this.rmiRemote, 0, null, localFactory);
        this.rmiRegistry.rebind(exercise.protocol(), stub);
        this.running.set(true);
      } catch (Exception e) {
        close();
        throw new IOException("Không thể khởi động RMI Registry trên cổng " + port + ": " + e.getMessage(), e);
      }
    }

    private void startSoap() throws IOException {
      try {
        Object service = Lab.soapService();
        String url = "http://" + Lab.HOST + ":" + port + "/" + exercise.protocol();
        this.soapEndpoint = Endpoint.publish(url, service);
        this.running.set(true);
      } catch (Exception e) {
        close();
        throw new IOException(
            "Không thể khởi động SOAP Endpoint trên cổng " + port + ": " + e.getMessage(), e);
      }
    }

    @Override
    public void activateTest(TestContext context) {
      synchronized (Lab.class) {
        Lab.number = context.testIndex();
        Lab.input = context.input();
        Lab.expected = context.expected();
        Lab.sessions.clear();
        Lab.judgeContext = context;
        currentContext.set(context);
      }
    }

    @Override
    public void deactivateTest(TestContext context) {
      synchronized (Lab.class) {
        if (currentContext.compareAndSet(context, null)) {
          Lab.judgeContext = null;
        }
        context.close();
      }
    }

    @Override
    public String endpointDescription() {
      if (exercise.isRmi()) {
        return Lab.HOST + ":" + port + " / " + exercise.protocol();
      }
      if (exercise.isSoap()) {
        return "http://" + Lab.HOST + ":" + port + "/" + exercise.protocol() + "?wsdl";
      }
      return Lab.HOST + ":" + port;
    }

    @Override
    public int getPort() {
      return port;
    }

    @Override
    public void close() {
      running.set(false);
      TestContext active = currentContext.getAndSet(null);
      Lab.judgeContext = null;
      if (active != null) {
        active.close();
      }
      if (tcpServer != null) {
        closeQuietly(tcpServer);
        tcpServer = null;
      }
      if (udpSocket != null) {
        udpSocket.close();
        udpSocket = null;
      }
      if (ioThread != null) {
        try {
          ioThread.join(1000);
        } catch (InterruptedException ignored) {
          Thread.currentThread().interrupt();
        }
        ioThread = null;
      }
      if (rmiRegistry != null) {
        try {
          rmiRegistry.unbind(exercise.protocol());
        } catch (Exception ignored) {
        }
      }
      if (rmiRemote != null) {
        try {
          UnicastRemoteObject.unexportObject(rmiRemote, true);
        } catch (Exception ignored) {
        }
        rmiRemote = null;
      }
      if (rmiRegistry != null) {
        try {
          UnicastRemoteObject.unexportObject(rmiRegistry, true);
        } catch (Exception ignored) {
        }
        rmiRegistry = null;
      }
      if (soapEndpoint != null) {
        try {
          soapEndpoint.stop();
        } catch (Exception ignored) {
        }
        soapEndpoint = null;
      }
    }

    private static void awaitLatch(CountDownLatch latch) {
      try {
        latch.await(5, TimeUnit.SECONDS);
      } catch (InterruptedException ignored) {
        Thread.currentThread().interrupt();
      }
    }

    private static void closeQuietly(AutoCloseable c) {
      if (c == null) return;
      try {
        c.close();
      } catch (Exception ignored) {
      }
    }
  }
}
