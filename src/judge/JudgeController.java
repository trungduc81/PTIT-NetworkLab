package judge;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public final class JudgeController {
  public interface Listener {
    default void onSessionStart(
        TestcaseManager.ExerciseSpec exercise,
        String serverEndpoint,
        String clientLabel,
        int selectedTests,
        int timeoutMs,
        Integer portOverride) {}

    default void onCompileDone(
        String clientLabel, boolean success, boolean precompiled, long compileTimeMs, String diagnostics) {}

    default void onServerReady(String protocolName, String endpoint, long startTimeMs) {}

    default void onServerError(String message) {}

    default void onTestDone(TestResult result) {}
  }

  private final NetworkServerFactory serverFactory;
  private final ClientCompiler compiler;
  private final ClientRunner runner;

  public JudgeController(NetworkServerFactory serverFactory) {
    this.serverFactory = serverFactory;
    this.compiler = new ClientCompiler();
    this.runner = new ClientRunner();
  }

  public JudgeResult execute(JudgeConfig config, Listener listener) throws IOException {
    Listener cb = listener != null ? listener : new Listener() {};
    Instant startedAt = Instant.now();
    long sessionStartNanos = System.nanoTime();
    String javaVersion = "Java " + Runtime.version().feature();

    TestcaseManager manager = new TestcaseManager(config.casesDir);
    TestcaseManager.ExerciseSpec exercise = manager.loadExercise(config.questionCode);

    List<Integer> failedOnlyIndices = null;
    if (config.failedOnly) {
      HistoryManager history = new HistoryManager(config.reportsDir);
      failedOnlyIndices = history.loadLastFailedTestIds(exercise.code());
      if (failedOnlyIndices == null) {
        throw new IllegalStateException(
            "Không tìm thấy lịch sử chấm gần nhất cho mã bài " + exercise.code());
      }
      if (failedOnlyIndices.isEmpty()) {
        throw new IllegalStateException(
            "Lần chấm gần nhất của bài "
                + exercise.code()
                + " không có testcase sai nào.");
      }
    }

    List<TestcaseManager.TestcaseSpec> selectedTests =
        manager.selectTestcases(
            exercise, config.singleTest, config.fromTest, config.toTest, failedOnlyIndices);

    int effectivePort =
        config.portOverride != null ? config.portOverride : exercise.defaultPort();
    String plannedEndpoint = formatPlannedEndpoint(exercise, effectivePort);
    String clientLabel = buildClientLabel(config);

    cb.onSessionStart(
        exercise,
        plannedEndpoint,
        clientLabel,
        selectedTests.size(),
        config.timeoutMs,
        config.portOverride);

    ClientCompiler.CompileResult compileResult = compiler.prepare(config, exercise);
    cb.onCompileDone(
        clientLabel,
        compileResult.success(),
        compileResult.precompiled(),
        compileResult.compileTimeMs(),
        compileResult.diagnostics());

    if (!compileResult.success()) {
      compileResult.close();
      Instant finishedAt = Instant.now();
      long totalMs = (System.nanoTime() - sessionStartNanos) / 1_000_000L;
      return new JudgeResult(
          exercise.code(),
          exercise.task(),
          exercise.protocol(),
          exercise.protocolDisplayName(),
          plannedEndpoint,
          clientLabel,
          javaVersion,
          startedAt,
          finishedAt,
          compileResult.compileTimeMs(),
          0L,
          totalMs,
          config.timeoutMs,
          false,
          compileResult.diagnostics(),
          null,
          List.of());
    }

    List<TestResult> testResults = new ArrayList<>(selectedTests.size());
    long serverStartMs = 0L;
    String actualEndpoint = plannedEndpoint;

    try (compileResult;
        NetworkServer server =
            serverFactory.create(exercise, config.portOverride, config.timeoutMs)) {
      long srvStartNanos = System.nanoTime();
      try {
        server.start();
      } catch (Exception e) {
        String msg =
            "Không thể khởi động server trên "
                + plannedEndpoint
                + ": "
                + (e.getMessage() != null ? e.getMessage() : e.toString());
        cb.onServerError(msg);
        Instant finishedAt = Instant.now();
        long totalMs = (System.nanoTime() - sessionStartNanos) / 1_000_000L;
        return new JudgeResult(
            exercise.code(),
            exercise.task(),
            exercise.protocol(),
            exercise.protocolDisplayName(),
            plannedEndpoint,
            clientLabel,
            javaVersion,
            startedAt,
            finishedAt,
            compileResult.compileTimeMs(),
            0L,
            totalMs,
            config.timeoutMs,
            true,
            "",
            msg,
            List.of());
      }
      serverStartMs = (System.nanoTime() - srvStartNanos) / 1_000_000L;
      actualEndpoint = server.endpointDescription();
      cb.onServerReady(exercise.protocolDisplayName(), actualEndpoint, serverStartMs);

      int startupGraceMs = config.effectiveStartupGraceMs(exercise.protocol());

      // Reuse one warm child JVM across testcases when running 2+ testcases (6x-10x faster)
      WarmClientSession warmSession = null;
      if (selectedTests.size() > 1) {
        try {
          warmSession =
              new WarmClientSession(
                  config.projectRoot,
                  null,
                  compileResult.runtimeClasspath(),
                  compileResult.mainClass(),
                  List.of(),
                  null);
        } catch (Exception ignored) {
          warmSession = null;
        }
      }

      try {
        for (TestcaseManager.TestcaseSpec test : selectedTests) {
          if (Thread.currentThread().isInterrupted()) {
            break;
          }
          TestResult result =
              runSingleTestcase(
                  exercise, test, server, compileResult, warmSession, config.timeoutMs, startupGraceMs);
          if (Thread.currentThread().isInterrupted()) {
            break;
          }
          testResults.add(result);
          cb.onTestDone(result);
        }
      } finally {
        if (warmSession != null) {
          warmSession.close();
        }
      }
    }

    Instant finishedAt = Instant.now();
    long totalMs = (System.nanoTime() - sessionStartNanos) / 1_000_000L;
    return new JudgeResult(
        exercise.code(),
        exercise.task(),
        exercise.protocol(),
        exercise.protocolDisplayName(),
        actualEndpoint,
        clientLabel,
        javaVersion,
        startedAt,
        finishedAt,
        compileResult.compileTimeMs(),
        serverStartMs,
        totalMs,
        config.timeoutMs,
        true,
        "",
        null,
        List.copyOf(testResults));
  }

  private TestResult runSingleTestcase(
      TestcaseManager.ExerciseSpec exercise,
      TestcaseManager.TestcaseSpec test,
      NetworkServer server,
      ClientCompiler.CompileResult compileResult,
      WarmClientSession warmSession,
      int timeoutMs,
      int startupGraceMs) {
    TestContext ctx =
        new TestContext(
            test.index(),
            test.input(),
            test.expected(),
            exercise.epsilon(),
            exercise.expectedObjectType());

    server.activateTest(ctx);
    try {
      ClientRunner.RunResult run =
          warmSession != null
              ? warmSession.runTest(ctx, timeoutMs, startupGraceMs)
              : runner.run(
                  compileResult.runtimeClasspath(),
                  compileResult.mainClass(),
                  ctx,
                  timeoutMs,
                  startupGraceMs);

      ServerOutcome outcome = awaitOutcomeBriefly(ctx, run.timedOut());
      return evaluateVerdict(exercise, test, ctx, run, outcome, timeoutMs);
    } catch (Exception e) {
      return new TestResult(
          test.index(),
          Verdict.INTERNAL_ERROR,
          0L,
          test.input(),
          test.expected(),
          null,
          null,
          "Lỗi nội bộ khi chạy client: " + e.getMessage(),
          "",
          "",
          -1);
    } finally {
      server.deactivateTest(ctx);
      ctx.close();
    }
  }

  private static ServerOutcome awaitOutcomeBriefly(TestContext ctx, boolean timedOut) {
    if (ctx.outcomeFuture().isDone()) {
      return ctx.outcomeFuture().getNow(null);
    }
    if (timedOut || !ctx.isConnected()) {
      return null;
    }
    try {
      // Allow server handler thread to finish grading/recording after client socket closes
      return ctx.outcomeFuture().get(250, TimeUnit.MILLISECONDS);
    } catch (TimeoutException e) {
      return ctx.outcomeFuture().getNow(null);
    } catch (Exception e) {
      return ctx.outcomeFuture().getNow(null);
    }
  }

  /**
   * Deterministic verdict priority resolution:
   * 1. INTERNAL_ERROR from server/judge.
   * 2. TLE if client process exceeded time limit or server socket timed out.
   * 3. Explicit protocol violations detected by server (wrong qCode, wrong method, wrong class,
   *    invalid requestId, missing request before submit) -> PE (even if RMI/SOAP threw back into
   *    client causing non-zero exit).
   * 4. Client crashed (exitCode != 0) without a valid submission -> RE.
   * 5. Valid submission graded by server -> AC or WA (or RE if client crashed after submitting).
   * 6. Client connected / requested but exited 0 without submitting -> PE.
   * 7. Client exited 0 without ever connecting -> NO_CONNECTION.
   */
  public static TestResult evaluateVerdict(
      TestcaseManager.ExerciseSpec exercise,
      TestcaseManager.TestcaseSpec test,
      TestContext ctx,
      ClientRunner.RunResult run,
      ServerOutcome outcome,
      int timeoutMs) {
    if (outcome != null && outcome.verdict() == Verdict.INTERNAL_ERROR) {
      return new TestResult(
          test.index(),
          Verdict.INTERNAL_ERROR,
          run.durationMs(),
          test.input(),
          test.expected(),
          outcome.submittedJson(),
          null,
          outcome.errorMessage(),
          run.stdout(),
          run.stderr(),
          run.exitCode());
    }

    if (run.timedOut() || (outcome != null && outcome.verdict() == Verdict.TLE)) {
      String msg =
          outcome != null && outcome.errorMessage() != null
              ? outcome.errorMessage()
              : "Client vượt quá giới hạn thời gian (" + timeoutMs + " ms)";
      return new TestResult(
          test.index(),
          Verdict.TLE,
          Math.max(run.durationMs(), timeoutMs),
          test.input(),
          test.expected(),
          null,
          null,
          msg,
          run.stdout(),
          run.stderr(),
          run.exitCode());
    }

    if (outcome != null && outcome.explicitProtocolError()) {
      return new TestResult(
          test.index(),
          Verdict.PE,
          run.durationMs(),
          test.input(),
          test.expected(),
          outcome.submittedJson(),
          null,
          outcome.errorMessage(),
          run.stdout(),
          run.stderr(),
          run.exitCode());
    }

    if (run.exitCode() != 0 && (outcome == null || !outcome.submitted())) {
      String errSummary = extractRuntimeErrorSummary(run.stderr(), run.exitCode());
      return new TestResult(
          test.index(),
          Verdict.RE,
          run.durationMs(),
          test.input(),
          test.expected(),
          null,
          null,
          errSummary,
          run.stdout(),
          run.stderr(),
          run.exitCode());
    }

    if (outcome != null && outcome.submitted()) {
      if (run.exitCode() != 0) {
        String errSummary = extractRuntimeErrorSummary(run.stderr(), run.exitCode());
        return new TestResult(
            test.index(),
            Verdict.RE,
            run.durationMs(),
            test.input(),
            test.expected(),
            outcome.submittedJson(),
            null,
            errSummary,
            run.stdout(),
            run.stderr(),
            run.exitCode());
      }
      if (outcome.verdict() == Verdict.AC) {
        return new TestResult(
            test.index(),
            Verdict.AC,
            run.durationMs(),
            test.input(),
            test.expected(),
            outcome.submittedJson(),
            null,
            null,
            run.stdout(),
            run.stderr(),
            run.exitCode());
      }
      String objType =
          outcome.submittedType() != null
              ? outcome.submittedType()
              : exercise.expectedObjectType();
      String diff =
          ResultComparator.describeDifference(
              test.expected(), outcome.submittedJson(), exercise.epsilon(), objType);
      return new TestResult(
          test.index(),
          Verdict.WA,
          run.durationMs(),
          test.input(),
          test.expected(),
          outcome.submittedJson(),
          diff,
          "Kết quả không khớp với đáp án mong đợi.",
          run.stdout(),
          run.stderr(),
          run.exitCode());
    }

    if (ctx.isConnected() || (outcome != null && outcome.connected())) {
      String msg =
          outcome != null && outcome.errorMessage() != null
              ? outcome.errorMessage()
              : (ctx.isRequested()
                  ? "Client đã lấy đề nhưng kết thúc mà không gửi kết quả lên server."
                  : "Client đã kết nối nhưng đóng kết nối trước khi hoàn tất giao thức.");
      return new TestResult(
          test.index(),
          Verdict.PE,
          run.durationMs(),
          test.input(),
          test.expected(),
          null,
          null,
          msg,
          run.stdout(),
          run.stderr(),
          run.exitCode());
    }

    return new TestResult(
        test.index(),
        Verdict.NO_CONNECTION,
        run.durationMs(),
        test.input(),
        test.expected(),
        null,
        null,
        "Client kết thúc (exit code 0) nhưng chưa kết nối tới server.",
        run.stdout(),
        run.stderr(),
        run.exitCode());
  }

  private static String extractRuntimeErrorSummary(String stderr, int exitCode) {
    if (stderr != null && !stderr.isBlank()) {
      for (String line : stderr.split("\\R")) {
        String trimmed = line.trim();
        if (!trimmed.isEmpty()) {
          return trimmed;
        }
      }
    }
    return "Client kết thúc bất thường với mã thoát " + exitCode;
  }

  private static String buildClientLabel(JudgeConfig config) {
    if (config.sourceFile != null) {
      return config.sourceFile.getFileName().toString();
    }
    if (config.mainClass != null && !config.mainClass.isBlank()) {
      return config.mainClass;
    }
    if (config.sourceRoot != null) {
      return config.sourceRoot.getFileName().toString();
    }
    return "Client";
  }

  private static String formatPlannedEndpoint(TestcaseManager.ExerciseSpec ex, int port) {
    if (ex.isRmi()) return "127.0.0.1:" + port + " / " + ex.protocol();
    if (ex.isSoap()) return "http://127.0.0.1:" + port + "/" + ex.protocol() + "?wsdl";
    return "127.0.0.1:" + port;
  }
}
