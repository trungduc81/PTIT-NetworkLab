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
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.nio.file.Path;
import java.rmi.Remote;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.RMIServerSocketFactory;
import java.rmi.server.UnicastRemoteObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import judge.ClientProcessInspector;
import judge.ClientRunner;
import judge.JudgeController;
import judge.LivePracticeServer;
import judge.LivePracticeServerFactory;
import judge.LiveSubmissionListener;
import judge.ResultComparator;
import judge.ServerOutcome;
import judge.TestContext;
import judge.TestResult;
import judge.TestcaseManager;
import judge.Verdict;
import judge.WarmClientSession;

/**
 * Default-package DB-PTIT live server with automatic 20-case replay.
 * The student simply clicks Run ONCE in NetBeans/IntelliJ -> test #1 executes live in the IDE
 * (printing to IDE terminal), while this server captures the client JVM's classpath/MainClass via
 * netstat + JDK Attach API and automatically runs tests #2..#N to report full Passed/Failed counts.
 */
public final class LabLiveServer implements LivePracticeServerFactory {
  public LabLiveServer() {}

  @Override
  public LivePracticeServer create(
      TestcaseManager.ExerciseSpec exercise,
      Integer portOverride,
      LivePracticeServer.EventSink sink) {
    return new AutoReplayLiveServer(exercise, portOverride, sink);
  }

  private static final class AutoReplayLiveServer
      implements LivePracticeServer, LiveSubmissionListener {
    private static final int IO_TIMEOUT_MS = 5000;

    private final TestcaseManager.ExerciseSpec exercise;
    private final int port;
    private final EventSink sink;
    private final ClientRunner runner = new ClientRunner();

    private final AtomicBoolean serverRunning = new AtomicBoolean(false);
    private final AtomicBoolean replaying = new AtomicBoolean(false);
    private final AtomicReference<TestContext> replayContext = new AtomicReference<>();
    private final AtomicReference<Thread> replayThread = new AtomicReference<>();
    private final AtomicLong ideClientSeenConnections = new AtomicLong(0);

    // Current run state
    private volatile String runStatus = "WAITING";
    private volatile String clientLabel = "";
    private volatile String studentCode = "";
    private volatile String infoNotice = "";
    private volatile long runStartNanos = 0L;
    private volatile long totalRuntimeMs = 0L;
    private volatile int currentTestIndex = 1;
    private final List<TestResult> results = new CopyOnWriteArrayList<>();

    // Per-connection capture state for RMI/SOAP/UDP
    private final AtomicReference<ClientProcessInspector.CapturedClient> pendingCaptured =
        new AtomicReference<>();
    private final AtomicReference<Long> pendingStartNanos = new AtomicReference<>();
    private volatile int lastRmiClientPort = -1;
    private volatile int lastRmiServerPort = -1;

    private ServerSocket tcpServer;
    private DatagramSocket udpSocket;
    private Thread ioThread;
    private Registry rmiRegistry;
    private Remote rmiRemote;
    private Endpoint soapEndpoint;

    AutoReplayLiveServer(
        TestcaseManager.ExerciseSpec exercise, Integer portOverride, EventSink sink) {
      this.exercise = exercise;
      this.port = portOverride != null ? portOverride : exercise.defaultPort();
      this.sink = sink != null ? sink : snap -> {};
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
        setActiveTestLocked(1);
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
      emitUpdate();
    }

    private void setActiveTestLocked(int idx) {
      int clamped = Math.max(1, Math.min(exercise.tests().size(), idx));
      this.currentTestIndex = clamped;
      TestcaseManager.TestcaseSpec spec = exercise.tests().get(clamped - 1);
      Lab.number = clamped;
      Lab.input = spec.input();
      Lab.expected = spec.expected();
      Lab.sessions.clear();
    }

    private void beginFreshRun(ClientProcessInspector.CapturedClient captured) {
      results.clear();
      this.runStatus = "RUNNING";
      this.runStartNanos = System.nanoTime();
      this.totalRuntimeMs = 0L;
      this.infoNotice = "";
      this.studentCode = "";
      this.clientLabel = captured != null ? captured.displayLabel() : "IDE Client";
      this.ideClientSeenConnections.set(1);
      synchronized (Lab.class) {
        setActiveTestLocked(1);
      }
      emitUpdate();
    }

    @Override
    public void resetResults() {
      stopActiveReplay();
      results.clear();
      this.runStatus = "WAITING";
      this.clientLabel = "";
      this.studentCode = "";
      this.infoNotice = "";
      this.totalRuntimeMs = 0L;
      synchronized (Lab.class) {
        Lab.judgeContext = null;
        setActiveTestLocked(1);
      }
      emitUpdate();
    }

    @Override
    public void stopActiveReplay() {
      Thread t = replayThread.getAndSet(null);
      if (t != null) {
        ClientRunner.destroyAllActiveProcesses();
        WarmClientSession.destroyAllWorkers();
        t.interrupt();
      }
      TestContext ctx = replayContext.getAndSet(null);
      if (ctx != null) ctx.close();
      replaying.set(false);
      synchronized (Lab.class) {
        Lab.judgeContext = null;
        setActiveTestLocked(1);
      }
      if ("RUNNING".equals(runStatus)) {
        runStatus = "STOPPED";
        emitUpdate();
      }
    }

    @Override
    public int getPort() {
      return port;
    }

    @Override
    public String endpointDescription() {
      if (exercise.isRmi()) return Lab.HOST + ":" + port + " / " + exercise.protocol();
      if (exercise.isSoap())
        return "http://" + Lab.HOST + ":" + port + "/" + exercise.protocol() + "?wsdl";
      return Lab.HOST + ":" + port;
    }

    @Override
    public TestcaseManager.ExerciseSpec exercise() {
      return exercise;
    }

    @Override
    public RunSnapshot snapshot() {
      List<TestResult> copy = new ArrayList<>(results);
      int total = exercise.tests().size();
      int passed = 0;
      int failed = 0;
      for (TestResult r : copy) {
        if (r.verdict() == Verdict.AC) passed++;
        else failed++;
      }
      double score = total > 0 ? Math.round((passed * 10000.0) / total) / 100.0 : 0.0;
      String finalVerdict;
      if ("WAITING".equals(runStatus)) {
        finalVerdict = "WAITING";
      } else if ("RUNNING".equals(runStatus)) {
        finalVerdict = "RUNNING";
      } else if ("STOPPED".equals(runStatus)) {
        finalVerdict = "STOPPED";
      } else {
        finalVerdict = (passed == total && total > 0) ? "ACCEPTED" : "FAILED";
      }
      long elapsed =
          "RUNNING".equals(runStatus) && runStartNanos > 0
              ? (System.nanoTime() - runStartNanos) / 1_000_000L
              : totalRuntimeMs;
      return new RunSnapshot(
          runStatus,
          exercise.code(),
          exercise.section(),
          exercise.task(),
          exercise.statement(),
          exercise.protocol(),
          exercise.protocolDisplayName(),
          endpointDescription(),
          port,
          exercise.defaultPort(),
          clientLabel,
          studentCode,
          total,
          copy.size(),
          passed,
          failed,
          score,
          finalVerdict,
          elapsed,
          infoNotice,
          copy);
    }

    private void emitUpdate() {
      sink.onUpdate(snapshot());
    }

    // --- LiveSubmissionListener (used ONLY during IDE live test #1 or manual loop) ---

    @Override
    public void onRequest(String student, String method) {
      if (replaying.get()) return;
      if (student != null && !student.isBlank()) this.studentCode = student;

      // Capture RMI / SOAP client JVM while it is actively waiting for request...() to return
      if (currentTestIndex == 1
          && (results.isEmpty() || "DONE".equals(runStatus) || "STOPPED".equals(runStatus))) {
        ClientProcessInspector.CapturedClient cap = null;
        if (exercise.isRmi() && lastRmiClientPort > 0 && lastRmiServerPort > 0) {
          cap = ClientProcessInspector.captureForTcp(lastRmiClientPort, lastRmiServerPort);
        }
        if (cap == null) {
          cap = ClientProcessInspector.captureForServerPort(port);
        }
        pendingCaptured.set(cap);
        pendingStartNanos.set(System.nanoTime());
        beginFreshRun(cap);
      } else {
        ideClientSeenConnections.incrementAndGet();
        pendingStartNanos.set(System.nanoTime());
      }
    }

    @Override
    public void onGraded(
        String student,
        int testId,
        boolean accepted,
        JsonElement input,
        JsonElement expected,
        JsonElement submitted,
        String submittedType) {
      if (replaying.get()) return;
      if (student != null && !student.isBlank()) this.studentCode = student;
      long durMs = consumePendingDurationMs();
      Verdict v = accepted ? Verdict.AC : Verdict.WA;
      String diff = null;
      String err = null;
      if (!accepted) {
        String objType = submittedType != null ? submittedType : exercise.expectedObjectType();
        diff = ResultComparator.describeDifference(expected, submitted, exercise.epsilon(), objType);
        err = "Kết quả gửi lên không khớp đáp án mong đợi.";
      }
      recordLiveTestResult(
          new TestResult(testId, v, durMs, input, expected, submitted, diff, err, "", "", 0));
    }

    @Override
    public void onProtocolError(
        String student, int testId, String message, JsonElement input, JsonElement expected) {
      if (replaying.get()) return;
      if (student != null && !student.isBlank()) this.studentCode = student;
      long durMs = consumePendingDurationMs();
      recordLiveTestResult(
          new TestResult(testId, Verdict.PE, durMs, input, expected, null, null, message, "", "", 0));
    }

    @Override
    public void onTimeout(
        String student, int testId, String message, JsonElement input, JsonElement expected) {
      if (replaying.get()) return;
      if (student != null && !student.isBlank()) this.studentCode = student;
      recordLiveTestResult(
          new TestResult(
              testId, Verdict.TLE, IO_TIMEOUT_MS, input, expected, null, null, message, "", "", 0));
    }

    private long consumePendingDurationMs() {
      Long t0 = pendingStartNanos.getAndSet(null);
      return t0 == null ? 0L : Math.max(0L, (System.nanoTime() - t0) / 1_000_000L);
    }

    private void recordLiveTestResult(TestResult tr) {
      results.add(tr);
      int total = exercise.tests().size();

      if (tr.testId() == 1 && total > 1) {
        ClientProcessInspector.CapturedClient cap = pendingCaptured.getAndSet(null);
        if (cap != null) {
          emitUpdate();
          scheduleAutoReplay(cap);
          return;
        }
        // Fallback when client is not an attachable local JVM: advance so repeated Run works
        this.infoNotice =
            "Không tự động bắt được tiến trình JVM của IDE cho Test 2.."
                + total
                + " — bấm Run tiếp hoặc kiểm tra quyền JDK Attach.";
        synchronized (Lab.class) {
          setActiveTestLocked(2);
        }
        emitUpdate();
        return;
      }

      if (tr.testId() >= total) {
        finishRun();
      } else {
        synchronized (Lab.class) {
          setActiveTestLocked(tr.testId() + 1);
        }
        emitUpdate();
      }
    }

    private void finishRun() {
      this.totalRuntimeMs =
          runStartNanos > 0 ? (System.nanoTime() - runStartNanos) / 1_000_000L : 0L;
      this.runStatus = "DONE";
      synchronized (Lab.class) {
        Lab.judgeContext = null;
        setActiveTestLocked(1);
      }
      emitUpdate();
    }

    /**
     * Waits briefly for the IDE process from test #1 to finish exiting (so we don't collide if
     * the student wrote their own 20-iteration loop), then replays tests #2..#N automatically!
     */
    private void scheduleAutoReplay(ClientProcessInspector.CapturedClient captured) {
      long seenAtStart = ideClientSeenConnections.get();
      Thread worker =
          Thread.ofVirtual()
              .name("live-autoreplay-" + exercise.code())
              .start(
                  () -> {
                    try {
                      Optional<ProcessHandle> ph = ProcessHandle.of(captured.pid());
                      if (ph.isPresent() && ph.get().isAlive()) {
                        try {
                          ph.get().onExit().get(1200, TimeUnit.MILLISECONDS);
                        } catch (TimeoutException te) {
                          // If IDE client already opened another connection, student wrote a loop!
                          if (ideClientSeenConnections.get() > seenAtStart) {
                            return;
                          }
                        }
                      }
                      if (ideClientSeenConnections.get() > seenAtStart) {
                        return;
                      }
                      if (!serverRunning.get() || Thread.currentThread().isInterrupted()) return;

                      replaying.set(true);
                      int total = exercise.tests().size();
                      int startupGrace =
                          exercise.isSoap() ? 6000 : (exercise.isRmi() ? 2500 : 0);
                      Path workDir =
                          captured.workingDir() != null && !captured.workingDir().isBlank()
                              ? Path.of(captured.workingDir())
                              : null;
                      List<String> cmd = captured.buildCommand();

                      boolean useWarmWorker =
                          captured.mainTarget() != null
                              && !captured.mainTarget().endsWith(".java");
                      WarmClientSession warmSession = null;
                      if (useWarmWorker) {
                        try {
                          warmSession =
                              new WarmClientSession(
                                  Path.of("").toAbsolutePath(),
                                  captured.javaExecutable(),
                                  captured.classpath(),
                                  captured.mainTarget(),
                                  captured.programArgs(),
                                  workDir);
                        } catch (Exception ignored) {
                          warmSession = null;
                        }
                      }

                      try {
                        for (int idx = 2; idx <= total; idx++) {
                          if (!serverRunning.get() || Thread.currentThread().isInterrupted()) {
                            break;
                          }
                          TestcaseManager.TestcaseSpec spec = exercise.tests().get(idx - 1);
                          TestContext ctx =
                              new TestContext(
                                  spec.index(),
                                  spec.input(),
                                  spec.expected(),
                                  exercise.epsilon(),
                                  exercise.expectedObjectType());

                          synchronized (Lab.class) {
                            setActiveTestLocked(idx);
                            Lab.judgeContext = ctx;
                            replayContext.set(ctx);
                          }

                          try {
                            ClientRunner.RunResult run =
                                warmSession != null
                                    ? warmSession.runTest(ctx, IO_TIMEOUT_MS, startupGrace)
                                    : runner.runCommand(cmd, workDir, ctx, IO_TIMEOUT_MS, startupGrace);
                            ServerOutcome outcome = awaitOutcomeBriefly(ctx, run.timedOut());
                            TestResult tr =
                                JudgeController.evaluateVerdict(
                                    exercise, spec, ctx, run, outcome, IO_TIMEOUT_MS);
                            results.add(tr);
                            emitUpdate();
                          } finally {
                            synchronized (Lab.class) {
                              replayContext.compareAndSet(ctx, null);
                              if (Lab.judgeContext == ctx) Lab.judgeContext = null;
                            }
                            ctx.close();
                          }
                        }
                      } finally {
                        if (warmSession != null) {
                          warmSession.close();
                        }
                      }

                      if (!Thread.currentThread().isInterrupted() && serverRunning.get()) {
                        finishRun();
                      }
                    } catch (InterruptedException e) {
                      Thread.currentThread().interrupt();
                    } catch (Exception e) {
                      infoNotice = "Lỗi khi chạy tự động Test 2..N: " + e.getMessage();
                      finishRun();
                    } finally {
                      replaying.set(false);
                      replayContext.set(null);
                      synchronized (Lab.class) {
                        Lab.judgeContext = null;
                        setActiveTestLocked(1);
                      }
                      replayThread.compareAndSet(Thread.currentThread(), null);
                    }
                  });
      replayThread.set(worker);
    }

    private static ServerOutcome awaitOutcomeBriefly(TestContext ctx, boolean timedOut) {
      if (ctx.outcomeFuture().isDone()) return ctx.outcomeFuture().getNow(null);
      if (timedOut || !ctx.isConnected()) return null;
      try {
        return ctx.outcomeFuture().get(250, TimeUnit.MILLISECONDS);
      } catch (Exception e) {
        return ctx.outcomeFuture().getNow(null);
      }
    }

    // --- Protocol servers ---

    private void startTcp() throws IOException {
      ServerSocket ss = new ServerSocket();
      ss.setReuseAddress(true);
      ss.bind(new InetSocketAddress(InetAddress.getByName(Lab.HOST), port), 20);
      this.tcpServer = ss;
      this.serverRunning.set(true);

      CountDownLatch ready = new CountDownLatch(1);
      this.ioThread =
          Thread.ofVirtual()
              .name("live-tcp-" + port)
              .start(
                  () -> {
                    ready.countDown();
                    while (serverRunning.get() && !ss.isClosed()) {
                      Socket s;
                      try {
                        s = ss.accept();
                      } catch (IOException e) {
                        if (!serverRunning.get() || ss.isClosed()) break;
                        continue;
                      }

                      TestContext rCtx = replayContext.get();
                      if (rCtx != null) {
                        if (!rCtx.tryClaimTcpConnection()) {
                          closeQuietly(s);
                          continue;
                        }
                        Thread.ofVirtual()
                            .name("replay-tcp-" + rCtx.testIndex())
                            .start(() -> handleReplayTcp(s, rCtx));
                      } else if (replaying.get()) {
                        // Replay is transitioning between tests; drop stray sockets cleanly
                        closeQuietly(s);
                      } else {
                        handleIdeTcp(s);
                      }
                    }
                  });
      awaitLatch(ready);
    }

    private void handleIdeTcp(Socket s) {
      boolean isFirstOfNewRun = currentTestIndex == 1 || "DONE".equals(runStatus) || "STOPPED".equals(runStatus);
      ClientProcessInspector.CapturedClient cap = null;
      if (isFirstOfNewRun) {
        cap = ClientProcessInspector.captureForTcp(s.getPort(), port);
        pendingCaptured.set(cap);
        beginFreshRun(cap);
      } else {
        ideClientSeenConnections.incrementAndGet();
      }

      int activeTest = currentTestIndex;
      JsonElement activeInput = Lab.input;
      JsonElement activeExpected = Lab.expected;
      pendingStartNanos.set(System.nanoTime());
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
        if (serverRunning.get()) {
          onProtocolError(
              Lab.currentStudent.get(),
              activeTest,
              e.getMessage() != null ? e.getMessage() : e.toString(),
              activeInput,
              activeExpected);
        }
      } finally {
        Lab.currentStudent.remove();
      }
    }

    private void handleReplayTcp(Socket s, TestContext ctx) {
      ctx.registerResource(s);
      try (s) {
        s.setSoTimeout(IO_TIMEOUT_MS);
        Object answer = Lab.exchange(s);
        if (!ctx.isClosed()) {
          Lab.grade(answer);
        }
      } catch (SocketTimeoutException e) {
        ctx.completeOutcome(
            ServerOutcome.timeout(
                "Quá thời gian chờ dữ liệu (" + IO_TIMEOUT_MS + " ms)", true, ctx.isRequested()));
      } catch (Lab.ProtocolViolationException
          | InvalidClassException
          | StreamCorruptedException
          | ClassNotFoundException e) {
        ctx.completeOutcome(
            ServerOutcome.explicitProtocolError(
                e.getMessage() != null ? e.getMessage() : e.toString(), ctx.isRequested(), null));
      } catch (Lab.ClientClosedException | EOFException e) {
        ctx.completeOutcome(
            ServerOutcome.connectionDrop(
                e.getMessage() != null ? e.getMessage() : "Client đóng kết nối trước khi gửi đáp án",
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
      record UdpTurn(
          String id,
          long startNanos,
          int testId,
          String studentCode,
          JsonElement input,
          JsonElement expected) {}
      DatagramSocket ds = new DatagramSocket(null);
      ds.setReuseAddress(true);
      ds.bind(new InetSocketAddress(InetAddress.getByName(Lab.HOST), port));
      ds.setSoTimeout(150);
      this.udpSocket = ds;
      this.serverRunning.set(true);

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
                    Map<SocketAddress, UdpTurn> ideTurns = new HashMap<>();
                    byte[] buf = new byte[65535];

                    while (serverRunning.get() && !ds.isClosed()) {
                      if (!replaying.get()) {
                        long now = System.nanoTime();
                        ideTurns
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
                      } else {
                        ideTurns.clear();
                      }

                      DatagramPacket packet = new DatagramPacket(buf, buf.length);
                      try {
                        ds.receive(packet);
                      } catch (SocketTimeoutException e) {
                        continue;
                      } catch (IOException e) {
                        if (!serverRunning.get() || ds.isClosed()) break;
                        continue;
                      }

                      TestContext rCtx = replayContext.get();
                      if (rCtx != null) {
                        if (!rCtx.isClosed() && !rCtx.outcomeFuture().isDone()) {
                          handleReplayUdpPacket(ds, packet, rCtx, isObject);
                        }
                        continue;
                      }
                      if (replaying.get()) continue;

                      SocketAddress peer = packet.getSocketAddress();
                      byte[] bytes = Arrays.copyOf(packet.getData(), packet.getLength());
                      String text = new String(bytes, UTF_8);
                      int activeTest = currentTestIndex;
                      JsonElement activeInput = Lab.input;
                      JsonElement activeExpected = Lab.expected;
                      Lab.currentStudent.remove();

                      try {
                        if (text.startsWith(";")) {
                          boolean isFirst =
                              currentTestIndex == 1
                                  || "DONE".equals(runStatus)
                                  || "STOPPED".equals(runStatus);
                          if (isFirst) {
                            ClientProcessInspector.CapturedClient cap =
                                ClientProcessInspector.captureForUdp(packet.getPort());
                            pendingCaptured.set(cap);
                            beginFreshRun(cap);
                            activeTest = 1;
                            activeInput = Lab.input;
                            activeExpected = Lab.expected;
                          } else {
                            ideClientSeenConnections.incrementAndGet();
                          }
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
                          ideTurns.clear();
                          ideTurns.put(
                              peer,
                              new UdpTurn(
                                  id,
                                  System.nanoTime(),
                                  activeTest,
                                  student,
                                  activeInput,
                                  activeExpected));
                        } else {
                          UdpTurn turn = ideTurns.get(peer);
                          if (turn == null
                              || !text.startsWith(turn.id() + (isObject ? "" : ";"))) {
                            throw new Lab.ProtocolViolationException("Sai requestId hoặc socket UDP");
                          }
                          ideTurns.remove(peer);
                          Lab.currentStudent.set(turn.studentCode());
                          pendingStartNanos.set(turn.startNanos());
                          try {
                            Object submitted =
                                isObject
                                    ? Lab.readObject(
                                        Lab.objects(
                                            new ByteArrayInputStream(bytes, 8, bytes.length - 8)))
                                    : text.substring(9);
                            Lab.grade(submitted);
                          } finally {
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

    private void handleReplayUdpPacket(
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
        RMIServerSocketFactory trackingFactory =
            p -> {
              ServerSocket ss =
                  new ServerSocket() {
                    @Override
                    public Socket accept() throws IOException {
                      Socket s = super.accept();
                      if (!replaying.get()) {
                        lastRmiClientPort = s.getPort();
                        lastRmiServerPort = s.getLocalPort();
                      }
                      return s;
                    }
                  };
              ss.setReuseAddress(true);
              ss.bind(new InetSocketAddress(InetAddress.getByName(Lab.HOST), p), 20);
              return ss;
            };
        this.rmiRegistry = LocateRegistry.createRegistry(port, null, trackingFactory);
        this.rmiRemote =
            switch (exercise.protocol()) {
              case "RMIDataService" -> new DataRemote();
              case "RMICharacterService" -> new CharacterRemote();
              case "RMIByteService" -> new ByteRemote();
              default -> new ObjectRemote();
            };
        Remote stub = UnicastRemoteObject.exportObject(this.rmiRemote, 0, null, trackingFactory);
        this.rmiRegistry.rebind(exercise.protocol(), stub);
        this.serverRunning.set(true);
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
        this.serverRunning.set(true);
      } catch (Exception e) {
        close();
        throw new IOException(
            "Không thể khởi động SOAP Endpoint trên cổng " + port + ": " + e.getMessage(), e);
      }
    }

    @Override
    public void close() {
      serverRunning.set(false);
      stopActiveReplay();
      synchronized (Lab.class) {
        if (Lab.liveListener == this) Lab.liveListener = null;
        Lab.judgeContext = null;
        Lab.sessions.clear();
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
