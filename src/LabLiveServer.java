import static java.nio.charset.StandardCharsets.UTF_8;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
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
import java.net.SocketTimeoutException;
import java.rmi.Remote;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.RMIServerSocketFactory;
import java.rmi.server.UnicastRemoteObject;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import judge.LivePracticeServer;
import judge.LivePracticeServerFactory;
import judge.LiveSubmissionListener;
import judge.ResultComparator;
import judge.TestcaseManager;
import judge.Verdict;

/**
 * Default-package continuous live practice server (DB-PTIT style). Keeps the real network server
 * running so the student simply hits Run in NetBeans/IntelliJ and sees instant results on the UI.
 */
public final class LabLiveServer implements LivePracticeServerFactory {
  private static volatile ZoneId displayZone = ZoneId.systemDefault();

  public static void setDisplayZone(ZoneId zone) {
    if (zone != null) displayZone = zone;
  }

  public LabLiveServer() {}

  @Override
  public LivePracticeServer create(
      TestcaseManager.ExerciseSpec exercise,
      Integer portOverride,
      boolean autoAdvance,
      LivePracticeServer.EventSink sink) {
    return new ManagedLiveServer(exercise, portOverride, autoAdvance, sink);
  }

  private static final class ManagedLiveServer implements LivePracticeServer, LiveSubmissionListener {
    private static final int IO_TIMEOUT_MS = 5000;
    private static final int MAX_SUBMISSIONS = 200;
    private static final AtomicLong SUB_ID_GEN = new AtomicLong(1);

    private final TestcaseManager.ExerciseSpec exercise;
    private final int port;
    private final EventSink sink;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile boolean autoAdvance;
    private volatile int currentTestIndex = 1;

    private final Map<Integer, Verdict> statuses = new ConcurrentHashMap<>();
    private final List<LiveSubmission> submissionLog = new CopyOnWriteArrayList<>();
    private final Map<String, Long> requestStartNanos = new ConcurrentHashMap<>();
    private final ThreadLocal<Long> activeCallStartNanos = new ThreadLocal<>();

    private ServerSocket tcpServer;
    private DatagramSocket udpSocket;
    private Thread ioThread;
    private Registry rmiRegistry;
    private Remote rmiRemote;
    private Endpoint soapEndpoint;

    ManagedLiveServer(
        TestcaseManager.ExerciseSpec exercise,
        Integer portOverride,
        boolean autoAdvance,
        EventSink sink) {
      this.exercise = exercise;
      this.port = portOverride != null ? portOverride : exercise.defaultPort();
      this.autoAdvance = autoAdvance;
      this.sink = sink != null ? sink : new EventSink() {
        @Override public void onSubmission(LiveSubmission s) {}
        @Override public void onStateChanged() {}
      };
    }

    @Override
    public void start() throws IOException {
      TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
      synchronized (Lab.class) {
        Lab.code = exercise.code();
        Lab.protocol = exercise.protocol();
        Lab.task = exercise.task();
        Lab.meta = exercise.meta() != null ? exercise.meta() : new JsonObject();
        Lab.port = port;
        Lab.sequential = false;
        Lab.sessions.clear();
        Lab.judgeContext = null;
        JsonArray arr = new JsonArray();
        for (TestcaseManager.TestcaseSpec t : exercise.tests()) {
          JsonObject o = new JsonObject();
          o.add("input", t.input());
          o.add("expected", t.expected());
          arr.add(o);
        }
        Lab.tests = arr;
        applyCurrentTestLocked(1);
        Lab.liveListener = this;
      }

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

    private void applyCurrentTestLocked(int index) {
      int total = exercise.tests().size();
      int clamped = Math.max(1, Math.min(total, index));
      this.currentTestIndex = clamped;
      TestcaseManager.TestcaseSpec spec = exercise.tests().get(clamped - 1);
      Lab.number = clamped;
      Lab.input = spec.input();
      Lab.expected = spec.expected();
      Lab.sessions.clear();
    }

    @Override
    public void selectTest(int testIndex) {
      synchronized (Lab.class) {
        applyCurrentTestLocked(testIndex);
      }
      sink.onStateChanged();
    }

    @Override
    public void setAutoAdvance(boolean autoAdvance) {
      this.autoAdvance = autoAdvance;
      sink.onStateChanged();
    }

    @Override
    public boolean isAutoAdvance() {
      return autoAdvance;
    }

    @Override
    public void resetProgress() {
      statuses.clear();
      synchronized (Lab.class) {
        applyCurrentTestLocked(1);
      }
      sink.onStateChanged();
    }

    @Override
    public int currentTestIndex() {
      return currentTestIndex;
    }

    @Override
    public int getPort() {
      return port;
    }

    @Override
    public String endpointDescription() {
      if (exercise.isRmi()) return Lab.HOST + ":" + port + " / " + exercise.protocol();
      if (exercise.isSoap()) return "http://" + Lab.HOST + ":" + port + "/" + exercise.protocol() + "?wsdl";
      return Lab.HOST + ":" + port;
    }

    @Override
    public TestcaseManager.ExerciseSpec exercise() {
      return exercise;
    }

    @Override
    public Map<Integer, Verdict> testStatuses() {
      Map<Integer, Verdict> ordered = new LinkedHashMap<>();
      for (int i = 1; i <= exercise.tests().size(); i++) {
        Verdict v = statuses.get(i);
        if (v != null) ordered.put(i, v);
      }
      return ordered;
    }

    @Override
    public List<LiveSubmission> submissions() {
      return Collections.unmodifiableList(new ArrayList<>(submissionLog));
    }

    @Override
    public void clearSubmissions() {
      submissionLog.clear();
      sink.onStateChanged();
    }

    // --- LiveSubmissionListener callbacks (called by Lab.java / ObjectRemote.java) ---

    @Override
    public void onRequest(String studentCode, String method) {
      if (studentCode != null) {
        requestStartNanos.put(studentCode, System.nanoTime());
      }
    }

    @Override
    public void onGraded(
        String studentCode,
        int testId,
        boolean accepted,
        JsonElement input,
        JsonElement expected,
        JsonElement submitted,
        String submittedType) {
      long durationMs = computeDurationMs(studentCode);
      Verdict verdict = accepted ? Verdict.AC : Verdict.WA;
      String diff = null;
      String errMsg = null;
      if (!accepted) {
        String objType = submittedType != null ? submittedType : exercise.expectedObjectType();
        diff = ResultComparator.describeDifference(expected, submitted, exercise.epsilon(), objType);
        errMsg = "Kết quả gửi lên không khớp đáp án mong đợi.";
      }

      statuses.put(testId, verdict);
      if (accepted && autoAdvance) {
        synchronized (Lab.class) {
          int next = (currentTestIndex >= exercise.tests().size()) ? 1 : currentTestIndex + 1;
          applyCurrentTestLocked(next);
        }
      }

      recordAndEmit(
          testId, studentCode, verdict, durationMs, input, expected, submitted, diff, errMsg);
    }

    @Override
    public void onProtocolError(
        String studentCode, int testId, String message, JsonElement input, JsonElement expected) {
      long durationMs = computeDurationMs(studentCode);
      statuses.put(testId, Verdict.PE);
      recordAndEmit(testId, studentCode, Verdict.PE, durationMs, input, expected, null, null, message);
    }

    @Override
    public void onTimeout(
        String studentCode, int testId, String message, JsonElement input, JsonElement expected) {
      statuses.put(testId, Verdict.TLE);
      recordAndEmit(testId, studentCode, Verdict.TLE, IO_TIMEOUT_MS, input, expected, null, null, message);
    }

    private long computeDurationMs(String studentCode) {
      Long start = activeCallStartNanos.get();
      if (start == null && studentCode != null) {
        start = requestStartNanos.remove(studentCode);
      }
      if (start == null) return 0L;
      return Math.max(0L, (System.nanoTime() - start) / 1_000_000L);
    }

    private void recordAndEmit(
        int testId,
        String studentCode,
        Verdict verdict,
        long durationMs,
        JsonElement input,
        JsonElement expected,
        JsonElement submitted,
        String diffDetails,
        String errorMessage) {
      String ts =
          DateTimeFormatter.ofPattern("HH:mm:ss")
              .withZone(displayZone)
              .format(Instant.now());
      LiveSubmission sub =
          new LiveSubmission(
              SUB_ID_GEN.getAndIncrement(),
              ts,
              exercise.code(),
              exercise.task(),
              testId,
              exercise.tests().size(),
              studentCode != null && !studentCode.isBlank() ? studentCode : "—",
              verdict,
              durationMs,
              input,
              expected,
              submitted,
              diffDetails,
              errorMessage);
      submissionLog.add(0, sub);
      while (submissionLog.size() > MAX_SUBMISSIONS) {
        submissionLog.remove(submissionLog.size() - 1);
      }
      sink.onSubmission(sub);
      sink.onStateChanged();
    }

    // --- Protocol servers ---

    private void startTcp() throws IOException {
      ServerSocket ss = new ServerSocket();
      ss.setReuseAddress(true);
      ss.bind(new InetSocketAddress(InetAddress.getByName(Lab.HOST), port), 20);
      this.tcpServer = ss;
      this.running.set(true);

      CountDownLatch ready = new CountDownLatch(1);
      this.ioThread =
          Thread.ofVirtual()
              .name("live-tcp-" + port)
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
                      // Handle sequentially when autoAdvance is enabled so loops in IDE advance cleanly
                      Runnable handler = () -> handleTcpConnection(s);
                      if (autoAdvance) {
                        handler.run();
                      } else {
                        Thread.ofVirtual().name("live-tcp-conn").start(handler);
                      }
                    }
                  });
      awaitLatch(ready);
    }

    private void handleTcpConnection(Socket s) {
      int activeTest = currentTestIndex;
      JsonElement activeInput = Lab.input;
      JsonElement activeExpected = Lab.expected;
      activeCallStartNanos.set(System.nanoTime());
      Lab.currentStudent.remove();
      try (s) {
        s.setSoTimeout(IO_TIMEOUT_MS);
        Object answer = Lab.exchange(s);
        Lab.grade(answer);
      } catch (SocketTimeoutException e) {
        onTimeout(
            Lab.currentStudent.get(),
            activeTest,
            "Quá thời gian chờ dữ liệu (5 giây). Kiểm tra flush() hoặc đóng chiều ghi.",
            activeInput,
            activeExpected);
      } catch (Lab.ProtocolViolationException
          | Lab.ClientClosedException
          | InvalidClassException
          | StreamCorruptedException
          | ClassNotFoundException
          | EOFException e) {
        onProtocolError(
            Lab.currentStudent.get(),
            activeTest,
            e.getMessage() != null ? e.getMessage() : e.toString(),
            activeInput,
            activeExpected);
      } catch (Exception e) {
        if (running.get()) {
          onProtocolError(
              Lab.currentStudent.get(),
              activeTest,
              e.getMessage() != null ? e.getMessage() : e.toString(),
              activeInput,
              activeExpected);
        }
      } finally {
        activeCallStartNanos.remove();
        Lab.currentStudent.remove();
      }
    }

    private void startUdp() throws IOException {
      record UdpTurn(String id, long startNanos, int testId, String studentCode, JsonElement input, JsonElement expected) {}
      DatagramSocket ds = new DatagramSocket(null);
      ds.setReuseAddress(true);
      ds.bind(new InetSocketAddress(InetAddress.getByName(Lab.HOST), port));
      ds.setSoTimeout(250);
      this.udpSocket = ds;
      this.running.set(true);

      CountDownLatch ready = new CountDownLatch(1);
      this.ioThread =
          Thread.ofVirtual()
              .name("live-udp-" + port)
              .start(
                  () -> {
                    ready.countDown();
                    boolean isObject =
                        exercise.protocol().equals("UDP809")
                            || exercise.protocol().equals("UDP2209");
                    Map<SocketAddress, UdpTurn> turns = new HashMap<>();
                    byte[] buf = new byte[65535];

                    while (running.get() && !ds.isClosed()) {
                      long now = System.nanoTime();
                      turns
                          .values()
                          .removeIf(
                              t -> {
                                if (now - t.startNanos() > 5_000_000_000L) {
                                  onTimeout(
                                      t.studentCode(),
                                      t.testId(),
                                      "Quá thời gian chờ 5 giây cho lượt UDP " + t.id(),
                                      t.input(),
                                      t.expected());
                                  return true;
                                }
                                return false;
                              });

                      DatagramPacket packet = new DatagramPacket(buf, buf.length);
                      try {
                        ds.receive(packet);
                      } catch (SocketTimeoutException e) {
                        continue;
                      } catch (IOException e) {
                        if (!running.get() || ds.isClosed()) break;
                        continue;
                      }

                      SocketAddress peer = packet.getSocketAddress();
                      byte[] bytes = Arrays.copyOf(packet.getData(), packet.getLength());
                      String text = new String(bytes, UTF_8);
                      int activeTest = currentTestIndex;
                      JsonElement activeInput = Lab.input;
                      JsonElement activeExpected = Lab.expected;
                      Lab.currentStudent.remove();

                      try {
                        if (text.startsWith(";")) {
                          Lab.check(text.substring(1));
                          String student = Lab.currentStudent.get();
                          String id = UUID.randomUUID().toString().substring(0, 8);
                          var buffer = new ByteArrayOutputStream();
                          buffer.write(id.getBytes(UTF_8));
                          if (isObject) {
                            try (var out = new ObjectOutputStream(buffer)) {
                              out.writeObject(Lab.objectValue());
                            }
                          } else {
                            buffer.write((";" + activeInput.getAsString()).getBytes(UTF_8));
                          }
                          byte[] outBytes = buffer.toByteArray();
                          ds.send(new DatagramPacket(outBytes, outBytes.length, peer));
                          if (autoAdvance) turns.clear();
                          turns.put(
                              peer,
                              new UdpTurn(
                                  id, System.nanoTime(), activeTest, student, activeInput, activeExpected));
                        } else {
                          UdpTurn turn = turns.get(peer);
                          if (turn == null
                              || !text.startsWith(turn.id() + (isObject ? "" : ";"))) {
                            throw new Lab.ProtocolViolationException("Sai requestId hoặc socket UDP");
                          }
                          turns.remove(peer);
                          Lab.currentStudent.set(turn.studentCode());
                          activeCallStartNanos.set(turn.startNanos());
                          try {
                            Object submitted =
                                isObject
                                    ? Lab.readObject(
                                        Lab.objects(
                                            new ByteArrayInputStream(bytes, 8, bytes.length - 8)))
                                    : text.substring(9);
                            Lab.grade(submitted);
                          } finally {
                            activeCallStartNanos.remove();
                            Lab.currentStudent.remove();
                          }
                        }
                      } catch (Exception e) {
                        onProtocolError(
                            Lab.currentStudent.get(),
                            activeTest,
                            e.getMessage() != null ? e.getMessage() : e.toString(),
                            activeInput,
                            activeExpected);
                      } finally {
                        Lab.currentStudent.remove();
                      }
                    }
                  });
      awaitLatch(ready);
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
        throw new IOException(
            "Không thể khởi động RMI Registry trên cổng " + port + ": " + e.getMessage(), e);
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
    public void close() {
      running.set(false);
      synchronized (Lab.class) {
        if (Lab.liveListener == this) {
          Lab.liveListener = null;
        }
        Lab.sessions.clear();
      }
      if (tcpServer != null) {
        try {
          tcpServer.close();
        } catch (Exception ignored) {
        }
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
  }
}
