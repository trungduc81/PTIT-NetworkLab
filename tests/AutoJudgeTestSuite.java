import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import javax.tools.ToolProvider;
import judge.AutoJudge;
import judge.ClientCompiler;
import judge.HistoryManager;
import judge.HtmlReporter;
import judge.JudgeConfig;
import judge.JudgeController;
import judge.JudgeResult;
import judge.NetworkServerFactory;
import judge.ResultComparator;
import judge.TestcaseManager;
import judge.Verdict;

/**
 * Comprehensive automated unit, integration, and regression test suite covering all 26 acceptance
 * criteria for PTIT NetworkLab Auto Judge.
 *
 * Run from repository root:
 *   javac -encoding UTF-8 --release 21 -d target/test-classes -cp "target/classes;target/dependency/*" tests/AutoJudgeTestSuite.java
 *   java -Dfile.encoding=UTF-8 -cp "target/test-classes;target/classes;target/dependency/*" AutoJudgeTestSuite
 */
public final class AutoJudgeTestSuite {
  private static int passed = 0;
  private static int failed = 0;
  private static final List<String> failures = new ArrayList<>();
  private static final NetworkServerFactory FACTORY = AutoJudge.loadServerFactory();

  public static void main(String[] args) throws Exception {
    Path tempReports = Files.createTempDirectory("ptit-judge-test-reports-");
    Path tempWork = Files.createTempDirectory("ptit-judge-test-work-");

    try {
      runTest("UNIT-01 ResultComparator string/object/array/epsilon diffs", AutoJudgeTestSuite::unitComparator);
      runTest("UNIT-02 HtmlReporter XSS escaping & offline structure", AutoJudgeTestSuite::unitHtmlEscaping);
      runTest("UNIT-03 AutoJudge CLI argument parsing", AutoJudgeTestSuite::unitCliParsing);

      runTest("TEST-01 TCP Byte AC 20/20 (C89DAB45)", () -> test01PrimeSumAc(tempReports));
      runTest("TEST-02 Wrong Answer detection & continuation", () -> test02WrongAnswer(tempReports));
      runTest("TEST-03 Compilation Error with file & line", () -> test03CompileError(tempWork));
      runTest("TEST-04 Runtime Error (ArithmeticException)", () -> test04RuntimeError());
      runTest("TEST-05 Timeout (TLE) & process cleanup", () -> test05Timeout());
      runTest("TEST-06 No Connection verdict", () -> test06NoConnection());
      runTest("TEST-07 Wrong question code (Protocol Error)", () -> test07WrongCode());
      runTest("TEST-08 Close socket before sending answer (Protocol Error)", () -> test08CloseEarly());
      runTest("TEST-09 Re-run --failed-only from history", () -> test09FailedOnly(tempReports));
      runTest("TEST-10 Client path containing spaces", () -> test10PathWithSpaces(tempWork));
      runTest("TEST-11 Packaged client (--source & precompiled --classpath)", () -> test11PackagedClient(tempWork));
      runTest("TEST-12 External JAR dependency (--lib)", () -> test12ExternalJar(tempWork));
      runTest("TEST-13 Consecutive runs (no port leak, unique reports)", () -> test13ConsecutiveRuns(tempReports));
      runTest("TEST-14 TCP Byte custom --port 2206", () -> test14CustomPort(tempWork));
      runTest("TEST-15 TCP Data Stream (BANK1201)", () -> testProtocol("BANK1201", "examples/tcp/DataStreamClient.java", 1, 5));
      runTest("TEST-16 TCP Character Stream (BANK1301)", () -> testProtocol("BANK1301", "examples/tcp/CharacterStreamClient.java", 1, 5));
      runTest("TEST-17 TCP Object Stream (BANK1401)", () -> testProtocol("BANK1401", "examples/tcp/ObjectStreamClient.java", 1, 5));
      runTest("TEST-18 UDP Data (BANK2101)", () -> testProtocol("BANK2101", "examples/udp/UdpDataClient.java", 1, 5));
      runTest("TEST-19 UDP Character (BANK2201)", () -> testProtocol("BANK2201", "examples/udp/UdpCharacterClient.java", 1, 5));
      runTest("TEST-20 UDP Object (BANK2301)", () -> testProtocol("BANK2301", "examples/udp/UdpObjectClient.java", 1, 5));
      runTest("TEST-21 RMI Byte/Data/Character/Object", AutoJudgeTestSuite::test21AllRmi);
      runTest("TEST-22 SOAP Data/Character/Object", AutoJudgeTestSuite::test22AllSoap);
      runTest("TEST-23 TCP GZIP & TCP NIO/Frame", AutoJudgeTestSuite::test23GzipAndNio);
      runTest("TEST-24 Legacy manual server (Lab + Demo)", AutoJudgeTestSuite::test24LegacyManualMode);
      runTest("TEST-25 Testcase repository count integrity (163 / 2952)", AutoJudgeTestSuite::test25CaseCounts);
      runTest("TEST-26 Graceful shutdown / Ctrl+C process cleanup", AutoJudgeTestSuite::test26ShutdownCleanup);
      runTest("TEST-27 Web UI server APIs & live SSE judging", AutoJudgeTestSuite::test27WebUiEndToEnd);
    } finally {
      deleteRecursively(tempReports);
      deleteRecursively(tempWork);
    }

    System.out.println();
    System.out.println("==================================================");
    System.out.printf("TEST SUITE SUMMARY: %d passed, %d failed%n", passed, failed);
    System.out.println("==================================================");
    if (!failures.isEmpty()) {
      for (String f : failures) {
        System.err.println("  FAIL: " + f);
      }
      System.exit(1);
    }
  }

  private interface ThrowingRunnable {
    void run() throws Exception;
  }

  private static void runTest(String name, ThrowingRunnable test) {
    long t0 = System.nanoTime();
    try {
      test.run();
      long ms = (System.nanoTime() - t0) / 1_000_000L;
      passed++;
      System.out.printf("[PASS] %-58s (%d ms)%n", name, ms);
    } catch (Throwable e) {
      long ms = (System.nanoTime() - t0) / 1_000_000L;
      failed++;
      failures.add(name + " -> " + e.getMessage());
      System.out.printf("[FAIL] %-58s (%d ms): %s%n", name, ms, e.getMessage());
    }
  }

  private static void assertTrue(boolean cond, String msg) {
    if (!cond) throw new AssertionError(msg);
  }

  private static void assertEquals(Object expected, Object actual, String msg) {
    if (expected == null ? actual != null : !expected.equals(actual)) {
      throw new AssertionError(msg + " (expected=" + expected + ", actual=" + actual + ")");
    }
  }

  private static JudgeConfig baseConfig(String code, Path source) {
    JudgeConfig cfg = new JudgeConfig();
    cfg.questionCode = code;
    cfg.sourceFile = source;
    cfg.noColor = true;
    cfg.noReport = true;
    return cfg;
  }

  private static void unitComparator() {
    String spaceDiff = ResultComparator.describeStringDiff("abc, def", "abc,def");
    assertTrue(spaceDiff.contains("First difference at index 4"), "Expected index 4: " + spaceDiff);
    assertTrue(spaceDiff.contains("Thiếu dấu cách"), "Expected missing space hint: " + spaceDiff);

    String caseDiff = ResultComparator.describeStringDiff("Nguyen An", "NGUYEN AN");
    assertTrue(caseDiff.contains("Khác chữ hoa"), "Expected case hint: " + caseDiff);

    String commaDiff = ResultComparator.describeStringDiff("a:2,b:3,", "a:2,b:3");
    assertTrue(commaDiff.contains("Thiếu dấu phẩy"), "Expected comma hint: " + commaDiff);

    JsonObject expObj = JsonParser.parseString("{\"name\":\"Nguyen An\",\"gpaLetter\":\"A\"}").getAsJsonObject();
    JsonObject subObj = JsonParser.parseString("{\"name\":\"NGUYEN AN\",\"gpaLetter\":\"B\"}").getAsJsonObject();
    String objDiff = ResultComparator.describeDifference(expObj, subObj, 0, "TCP.Student");
    assertTrue(objDiff.contains("TCP.Student") && objDiff.contains("gpaLetter"), "Expected object table: " + objDiff);

    JsonArray expArr = JsonParser.parseString("[1,2,3]").getAsJsonArray();
    JsonArray subArr = JsonParser.parseString("[1,9,3]").getAsJsonArray();
    String arrDiff = ResultComparator.describeDifference(expArr, subArr, 0, null);
    assertTrue(arrDiff.contains("Index [1]"), "Expected array diff index 1: " + arrDiff);

    assertTrue(
        ResultComparator.matches(
            JsonParser.parseString("10.000001"), JsonParser.parseString("10.000002"), 1e-5),
        "Epsilon match should succeed");
    assertTrue(
        !ResultComparator.matches(
            JsonParser.parseString("10.0"), JsonParser.parseString("10.1"), 1e-5),
        "Outside epsilon should fail");
  }

  private static void unitHtmlEscaping() {
    String escaped = HtmlReporter.escape("<script>alert(\"x&y\")</script>");
    assertTrue(!escaped.contains("<script>"), "Must escape <script>");
    assertTrue(escaped.contains("&lt;script&gt;") && escaped.contains("&amp;"), "Must entity-encode");
  }

  private static void unitCliParsing() {
    JudgeConfig cfg =
        AutoJudge.parseArgs(
            new String[] {
              "C89DAB45",
              "--source",
              "D:\\Hoc Tap\\Client.java",
              "--from",
              "2",
              "--to",
              "5",
              "--timeout",
              "3000",
              "--port",
              "2206"
            });
    assertEquals("C89DAB45", cfg.questionCode, "questionCode");
    assertEquals(Path.of("D:\\Hoc Tap\\Client.java"), cfg.sourceFile, "sourceFile");
    assertEquals(2, cfg.fromTest, "fromTest");
    assertEquals(5, cfg.toTest, "toTest");
    assertEquals(3000, cfg.timeoutMs, "timeoutMs");
    assertEquals(2206, cfg.portOverride, "portOverride");
  }

  private static void test01PrimeSumAc(Path reportsDir) throws Exception {
    JudgeConfig cfg = baseConfig("C89DAB45", Path.of("examples/tcp/PrimeSumClient.java"));
    cfg.reportsDir = reportsDir;
    cfg.noReport = false;
    JudgeResult res = new JudgeController(FACTORY).execute(cfg, null);
    assertTrue(res.compileSuccess(), "Should compile");
    assertEquals(20, res.totalTests(), "Total tests");
    assertEquals(20, res.passedCount(), "Passed tests");
    assertEquals(100.0, res.score(), "Score");
    assertTrue(res.isAccepted(), "Final verdict ACCEPTED");

    Path saved = new HistoryManager(reportsDir).saveReport(res);
    assertTrue(Files.isRegularFile(saved.resolve("summary.json")), "summary.json exists");
    assertTrue(Files.isRegularFile(saved.resolve("report.html")), "report.html exists");
    assertTrue(Files.isRegularFile(saved.resolve("details.txt")), "details.txt exists");
    String html = Files.readString(saved.resolve("report.html"), StandardCharsets.UTF_8);
    assertTrue(!html.contains("http://cdn") && !html.contains("https://cdn"), "Offline HTML");
  }

  private static void test02WrongAnswer(Path reportsDir) throws Exception {
    JudgeConfig cfg = baseConfig("C89DAB45", Path.of("examples/tcp/WrongAnswerClient.java"));
    cfg.reportsDir = reportsDir;
    JudgeResult res = new JudgeController(FACTORY).execute(cfg, null);
    assertEquals(20, res.totalTests(), "Must run all 20 tests without stopping on WA");
    assertTrue(res.count(Verdict.WA) > 0, "Must detect WA");
    assertTrue(res.count(Verdict.AC) > 0, "Must also have AC tests");
    assertEquals(res.totalTests(), res.count(Verdict.AC) + res.count(Verdict.WA), "All AC or WA");
    assertTrue(!res.isAccepted(), "Final verdict FAILED");

    // Save for TEST 09 (--failed-only)
    new HistoryManager(reportsDir).saveReport(res);
  }

  private static void test03CompileError(Path tempWork) throws Exception {
    Path bad = tempWork.resolve("BrokenClient.java");
    Files.writeString(
        bad, "public class BrokenClient {\n  public static void main(String[] args) {\n    int x = \"oops\";\n  }\n}\n", StandardCharsets.UTF_8);
    JudgeConfig cfg = baseConfig("C89DAB45", bad);
    JudgeResult res = new JudgeController(FACTORY).execute(cfg, null);
    assertTrue(!res.compileSuccess(), "Should fail compilation");
    assertEquals(0, res.totalTests(), "Must not run tests on CE");
    assertTrue(
        res.compileDiagnostics().contains("BrokenClient.java:3"),
        "Diagnostics must include file & line 3: " + res.compileDiagnostics());
  }

  private static void test04RuntimeError() throws Exception {
    JudgeConfig cfg = baseConfig("C89DAB45", Path.of("examples/tcp/RuntimeErrorClient.java"));
    cfg.singleTest = 1;
    JudgeResult res = new JudgeController(FACTORY).execute(cfg, null);
    assertEquals(1, res.totalTests(), "1 test");
    assertEquals(Verdict.RE, res.results().get(0).verdict(), "Expected RE");
    assertTrue(
        res.results().get(0).clientStderr().contains("ArithmeticException"),
        "stderr must contain ArithmeticException");
  }

  private static void test05Timeout() throws Exception {
    JudgeConfig cfg = baseConfig("C89DAB45", Path.of("examples/tcp/TimeoutClient.java"));
    cfg.fromTest = 1;
    cfg.toTest = 2;
    cfg.timeoutMs = 1000;
    JudgeResult res = new JudgeController(FACTORY).execute(cfg, null);
    assertEquals(2, res.totalTests(), "Must continue to test 2 after test 1 TLE");
    assertEquals(Verdict.TLE, res.results().get(0).verdict(), "Test 1 TLE");
    assertEquals(Verdict.TLE, res.results().get(1).verdict(), "Test 2 TLE");
  }

  private static void test06NoConnection() throws Exception {
    JudgeConfig cfg = baseConfig("C89DAB45", Path.of("examples/tcp/NoConnectionClient.java"));
    cfg.singleTest = 1;
    JudgeResult res = new JudgeController(FACTORY).execute(cfg, null);
    assertEquals(Verdict.NO_CONNECTION, res.results().get(0).verdict(), "Expected NO_CONNECTION");
  }

  private static void test07WrongCode() throws Exception {
    JudgeConfig cfg = baseConfig("C89DAB45", Path.of("examples/tcp/WrongCodeClient.java"));
    cfg.singleTest = 1;
    JudgeResult res = new JudgeController(FACTORY).execute(cfg, null);
    assertEquals(Verdict.PE, res.results().get(0).verdict(), "Expected PE for wrong qCode");
  }

  private static void test08CloseEarly() throws Exception {
    JudgeConfig cfg = baseConfig("C89DAB45", Path.of("examples/tcp/CloseEarlyClient.java"));
    cfg.singleTest = 1;
    JudgeResult res = new JudgeController(FACTORY).execute(cfg, null);
    assertEquals(Verdict.PE, res.results().get(0).verdict(), "Expected PE for closing before answering");
  }

  private static void test09FailedOnly(Path reportsDir) throws Exception {
    List<Integer> prevFailed = new HistoryManager(reportsDir).loadLastFailedTestIds("C89DAB45");
    assertTrue(prevFailed != null && !prevFailed.isEmpty(), "Previous failed IDs must exist");

    JudgeConfig cfg = baseConfig("C89DAB45", Path.of("examples/tcp/PrimeSumClient.java"));
    cfg.reportsDir = reportsDir;
    cfg.failedOnly = true;
    JudgeResult res = new JudgeController(FACTORY).execute(cfg, null);
    assertEquals(prevFailed.size(), res.totalTests(), "Must run ONLY previously failed tests");
    assertEquals(prevFailed.size(), res.passedCount(), "Fixed client must pass all re-run tests");
    for (int i = 0; i < prevFailed.size(); i++) {
      assertEquals(prevFailed.get(i), res.results().get(i).testId(), "Matching test ID");
    }
  }

  private static void test10PathWithSpaces(Path tempWork) throws Exception {
    Path spacedDir = tempWork.resolve("Hoc Tap").resolve("Lap Trinh Mang");
    Files.createDirectories(spacedDir);
    Path target = spacedDir.resolve("PrimeSumClient.java");
    Files.copy(Path.of("examples/tcp/PrimeSumClient.java"), target);

    JudgeConfig cfg = baseConfig("C89DAB45", target);
    cfg.fromTest = 1;
    cfg.toTest = 3;
    JudgeResult res = new JudgeController(FACTORY).execute(cfg, null);
    assertEquals(3, res.passedCount(), "Space-in-path client should pass 3/3");
  }

  private static void test11PackagedClient(Path tempWork) throws Exception {
    Path srcDir = tempWork.resolve("pkg-src").resolve("tcp").resolve("demo");
    Files.createDirectories(srcDir);
    Path srcFile = srcDir.resolve("PackagedClient.java");
    String baseCode = Files.readString(Path.of("examples/tcp/PrimeSumClient.java"), StandardCharsets.UTF_8);
    String packagedCode =
        "package tcp.demo;\n" + baseCode.replace("class PrimeSumClient", "class PackagedClient");
    Files.writeString(srcFile, packagedCode, StandardCharsets.UTF_8);

    // Mode A: --source with auto-detected package + main class
    assertEquals("tcp.demo.PackagedClient", ClientCompiler.detectMainClass(srcFile), "detectMainClass");
    JudgeConfig cfgA = baseConfig("C89DAB45", srcFile);
    cfgA.fromTest = 1;
    cfgA.toTest = 2;
    JudgeResult resA = new JudgeController(FACTORY).execute(cfgA, null);
    assertEquals(2, resA.passedCount(), "Packaged --source should pass 2/2");

    // Mode B: Precompiled --classpath + --main
    Path compiledDir = tempWork.resolve("pkg-classes");
    Files.createDirectories(compiledDir);
    int rc =
        ToolProvider.getSystemJavaCompiler()
            .run(null, null, null, "-encoding", "UTF-8", "-d", compiledDir.toString(), srcFile.toString());
    assertEquals(0, rc, "Precompile packaged client");

    JudgeConfig cfgB = new JudgeConfig();
    cfgB.questionCode = "C89DAB45";
    cfgB.classpath = compiledDir.toString();
    cfgB.mainClass = "tcp.demo.PackagedClient";
    cfgB.fromTest = 1;
    cfgB.toTest = 2;
    cfgB.noColor = true;
    cfgB.noReport = true;
    JudgeResult resB = new JudgeController(FACTORY).execute(cfgB, null);
    assertEquals(2, resB.passedCount(), "Precompiled --classpath --main should pass 2/2");
  }

  private static void test12ExternalJar(Path tempWork) throws Exception {
    // Build a tiny helper JAR on the fly
    Path libSrc = tempWork.resolve("lib-src").resolve("mymath");
    Path libCls = tempWork.resolve("lib-cls");
    Path libDir = tempWork.resolve("libs");
    Files.createDirectories(libSrc);
    Files.createDirectories(libCls);
    Files.createDirectories(libDir);

    Path helperJava = libSrc.resolve("PrimeUtil.java");
    Files.writeString(
        helperJava,
        """
        package mymath;
        public final class PrimeUtil {
          public static boolean isPrime(int n) {
            if (n < 2) return false;
            for (int i = 2; (long) i * i <= n; i++) if (n % i == 0) return false;
            return true;
          }
        }
        """,
        StandardCharsets.UTF_8);
    int rc =
        ToolProvider.getSystemJavaCompiler()
            .run(null, null, null, "-d", libCls.toString(), helperJava.toString());
    assertEquals(0, rc, "Compile helper jar");

    Path jarPath = libDir.resolve("prime-util.jar");
    try (JarOutputStream jos = new JarOutputStream(new FileOutputStream(jarPath.toFile()))) {
      jos.putNextEntry(new JarEntry("mymath/PrimeUtil.class"));
      jos.write(Files.readAllBytes(libCls.resolve("mymath/PrimeUtil.class")));
      jos.closeEntry();
    }

    Path client = tempWork.resolve("LibClient.java");
    Files.writeString(
        client,
        """
        import java.io.*;
        import java.net.*;
        import java.nio.charset.StandardCharsets;
        import mymath.PrimeUtil;
        public class LibClient {
          public static void main(String[] args) throws Exception {
            try (Socket s = new Socket("127.0.0.1", 806)) {
              s.getOutputStream().write("SV01;C89DAB45".getBytes(StandardCharsets.UTF_8));
              s.getOutputStream().flush();
              String data = new String(s.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
              long sum = 0;
              for (String p : data.split(",")) {
                int v = Integer.parseInt(p.trim());
                if (PrimeUtil.isPrime(v)) sum += v;
              }
              s.getOutputStream().write(String.valueOf(sum).getBytes(StandardCharsets.UTF_8));
              s.getOutputStream().flush();
            }
          }
        }
        """,
        StandardCharsets.UTF_8);

    JudgeConfig cfg = baseConfig("C89DAB45", client);
    cfg.libDir = libDir;
    cfg.fromTest = 1;
    cfg.toTest = 3;
    JudgeResult res = new JudgeController(FACTORY).execute(cfg, null);
    assertEquals(3, res.passedCount(), "External JAR client should pass 3/3");
  }

  private static void test13ConsecutiveRuns(Path reportsDir) throws Exception {
    HistoryManager hm = new HistoryManager(reportsDir);
    Path r1 = null, r2 = null;
    for (int i = 0; i < 2; i++) {
      JudgeConfig cfg = baseConfig("C89DAB45", Path.of("examples/tcp/PrimeSumClient.java"));
      cfg.fromTest = 1;
      cfg.toTest = 2;
      JudgeResult res = new JudgeController(FACTORY).execute(cfg, null);
      assertEquals(2, res.passedCount(), "Consecutive TCP run #" + (i + 1));
      Path saved = hm.saveReport(res);
      if (i == 0) r1 = saved;
      else r2 = saved;
    }
    assertTrue(!r1.equals(r2), "Two consecutive reports must not overwrite each other");

    // Also consecutive UDP and RMI runs in the same JVM to verify clean port release
    for (int i = 0; i < 2; i++) {
      testProtocol("BANK2101", "examples/udp/UdpDataClient.java", 1, 2);
      testProtocol("BANK3101", "examples/rmi/RmiByteClient.java", 1, 2);
    }
  }

  private static void test14CustomPort(Path tempWork) throws Exception {
    String code =
        Files.readString(Path.of("examples/tcp/PrimeSumClient.java"), StandardCharsets.UTF_8)
            .replace("806", "2206");
    Path customClient = tempWork.resolve("PrimeSumClient.java");
    Files.writeString(customClient, code, StandardCharsets.UTF_8);

    JudgeConfig cfg = baseConfig("C89DAB45", customClient);
    cfg.portOverride = 2206;
    cfg.fromTest = 1;
    cfg.toTest = 3;
    JudgeResult res = new JudgeController(FACTORY).execute(cfg, null);
    assertEquals(3, res.passedCount(), "Custom port 2206 should pass 3/3");
    assertTrue(res.serverEndpoint().endsWith(":2206"), "Endpoint should reflect port 2206");
  }

  private static void testProtocol(String code, String clientRelPath, int from, int to)
      throws Exception {
    JudgeConfig cfg = baseConfig(code, Path.of(clientRelPath));
    cfg.fromTest = from;
    cfg.toTest = to;
    JudgeResult res = new JudgeController(FACTORY).execute(cfg, null);
    int expectedCount = to - from + 1;
    assertTrue(res.compileSuccess(), code + " compile: " + res.compileDiagnostics());
    assertEquals(
        expectedCount,
        res.passedCount(),
        code + " passed count (results=" + res.results() + ")");
  }

  private static void test21AllRmi() throws Exception {
    testProtocol("BANK3101", "examples/rmi/RmiByteClient.java", 1, 3);
    testProtocol("BANK3201", "examples/rmi/RmiDataClient.java", 1, 3);
    testProtocol("BANK3301", "examples/rmi/RmiCharacterClient.java", 1, 3);
    testProtocol("BANK3401", "examples/rmi/RmiObjectClient.java", 1, 3);
  }

  private static void test22AllSoap() throws Exception {
    testProtocol("BANK4101", "examples/soap/SoapDataClient.java", 1, 2);
    testProtocol("BANK4201", "examples/soap/SoapCharacterClient.java", 1, 2);
    testProtocol("BANK4301", "examples/soap/SoapObjectClient.java", 1, 2);
  }

  private static void test23GzipAndNio() throws Exception {
    testProtocol("1rsBqGCK", "examples/tcp/GzipStreamClient.java", 1, 4);
    testProtocol("SvjNDZXg", "examples/tcp/NioFrameClient.java", 1, 4);
  }

  private static void test24LegacyManualMode() throws Exception {
    String javaBin = Path.of(System.getProperty("java.home"), "bin", "java").toString();
    String sep = System.getProperty("path.separator");
    String cp = "target/classes" + sep + "target/dependency/*";

    Process server =
        new ProcessBuilder(javaBin, "-cp", cp, "Lab", "2Erk4uHa", "1")
            .redirectErrorStream(true)
            .start();
    try {
      StringBuilder serverLog = new StringBuilder();
      var reader = new java.io.BufferedReader(new java.io.InputStreamReader(server.getInputStream(), StandardCharsets.UTF_8));
      long deadline = System.currentTimeMillis() + 5000;
      boolean ready = false;
      while (System.currentTimeMillis() < deadline) {
        String line = reader.readLine();
        if (line == null) break;
        serverLog.append(line).append("\n");
        if (line.contains("TCP 127.0.0.1:2208")) {
          ready = true;
          break;
        }
      }
      assertTrue(ready, "Legacy Lab server did not start: " + serverLog);

      Process demo =
          new ProcessBuilder(javaBin, "-cp", "target/classes", "Demo")
              .redirectErrorStream(true)
              .start();
      assertTrue(demo.waitFor(5, java.util.concurrent.TimeUnit.SECONDS), "Demo client timed out");
      assertEquals(0, demo.exitValue(), "Demo exit code");

      boolean accepted = false;
      long logDeadline = System.currentTimeMillis() + 3000;
      while (System.currentTimeMillis() < logDeadline) {
        if (reader.ready()) {
          String line = reader.readLine();
          if (line != null && line.contains("Accepted")) {
            accepted = true;
            break;
          }
        }
        Thread.sleep(20);
      }
      assertTrue(accepted, "Legacy Lab server did not report Accepted");
    } finally {
      server.destroyForcibly();
      server.waitFor(3, java.util.concurrent.TimeUnit.SECONDS);
    }
  }

  private static void test25CaseCounts() throws Exception {
    TestcaseManager tm = new TestcaseManager(Path.of("cases"));
    List<TestcaseManager.ExerciseSummary> all = tm.listExercises();
    int totalTests = all.stream().mapToInt(TestcaseManager.ExerciseSummary::testCount).sum();
    assertEquals(163, all.size(), "Exercise file count must remain 163");
    assertEquals(2952, totalTests, "Total testcase count must remain 2952");
  }

  private static void test26ShutdownCleanup() throws Exception {
    String javaBin = Path.of(System.getProperty("java.home"), "bin", "java").toString();
    String sep = System.getProperty("path.separator");
    String cp = "target/classes" + sep + "target/dependency/*";

    Process judgeProc =
        new ProcessBuilder(
                javaBin,
                "-cp",
                cp,
                "judge.AutoJudge",
                "C89DAB45",
                "--source",
                "examples/tcp/TimeoutClient.java",
                "--test",
                "1",
                "--timeout",
                "10000",
                "--no-color",
                "--no-report")
            .redirectErrorStream(true)
            .start();

    List<ProcessHandle> spawnedClients = new ArrayList<>();
    try {
      long deadline = System.currentTimeMillis() + 6000;
      while (System.currentTimeMillis() < deadline) {
        List<ProcessHandle> children = judgeProc.toHandle().descendants().toList();
        if (!children.isEmpty()) {
          spawnedClients.addAll(children);
          break;
        }
        Thread.sleep(50);
      }
      assertTrue(!spawnedClients.isEmpty(), "Judge should have spawned TimeoutClient child process");

      // Send graceful termination signal (simulating Ctrl+C)
      judgeProc.destroy();
      boolean exited = judgeProc.waitFor(5, java.util.concurrent.TimeUnit.SECONDS);
      if (!exited) {
        judgeProc.destroyForcibly();
        judgeProc.waitFor(2, java.util.concurrent.TimeUnit.SECONDS);
      }
      // Wait briefly for child process teardown
      Thread.sleep(300);
      for (ProcessHandle child : spawnedClients) {
        assertTrue(!child.isAlive(), "Child client process must be terminated on judge shutdown");
      }
    } finally {
      for (ProcessHandle child : spawnedClients) {
        if (child.isAlive()) child.destroyForcibly();
      }
      if (judgeProc.isAlive()) judgeProc.destroyForcibly();
    }
  }

  private static void test27WebUiEndToEnd() throws Exception {
    var liveFactory = judge.JudgeWebServer.loadLiveServerFactory();
    Path tempBin = Files.createTempDirectory("ptit-live-ui-client-");
    try (judge.JudgeWebServer web = new judge.JudgeWebServer(Path.of(""), liveFactory)) {
      web.start(18765);
      String base = web.url();
      var http = java.net.http.HttpClient.newHttpClient();

      // 1. HTML UI page loads cleanly offline
      var pageResp =
          http.send(
              java.net.http.HttpRequest.newBuilder(java.net.URI.create(base + "/")).GET().build(),
              java.net.http.HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      assertEquals(200, pageResp.statusCode(), "GET / status");
      assertTrue(pageResp.body().contains("DB-PTIT"), "HTML UI title present");

      // 2. Exercises list returns all 163 exercises
      var exResp =
          http.send(
              java.net.http.HttpRequest.newBuilder(java.net.URI.create(base + "/api/exercises"))
                  .GET()
                  .build(),
              java.net.http.HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      assertEquals(200, exResp.statusCode(), "GET /api/exercises status");
      assertEquals(163, JsonParser.parseString(exResp.body()).getAsJsonArray().size(), "163 exercises");

      // 3. Start live practice server for C89DAB45
      JsonObject startReq = new JsonObject();
      startReq.addProperty("questionCode", "C89DAB45");
      startReq.addProperty("autoAdvance", true);
      var startResp =
          http.send(
              java.net.http.HttpRequest.newBuilder(java.net.URI.create(base + "/api/server/start"))
                  .header("Content-Type", "application/json")
                  .POST(java.net.http.HttpRequest.BodyPublishers.ofString(startReq.toString(), StandardCharsets.UTF_8))
                  .build(),
              java.net.http.HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      assertEquals(200, startResp.statusCode(), "Start live server: " + startResp.body());

      // Compile 3 sample IDE clients (WA, AC, PE) to simulate running directly from NetBeans/IntelliJ
      var compiler = ToolProvider.getSystemJavaCompiler();
      int rc =
          compiler.run(
              null,
              null,
              null,
              "-encoding",
              "UTF-8",
              "-d",
              tempBin.toString(),
              "examples/tcp/WrongAnswerClient.java",
              "examples/tcp/PrimeSumClient.java",
              "examples/tcp/WrongCodeClient.java");
      assertEquals(0, rc, "Compile IDE clients");

      String javaBin = Path.of(System.getProperty("java.home"), "bin", "java").toString();

      // Run 1: WrongAnswerClient -> WA, stays on test #1
      Process p1 = new ProcessBuilder(javaBin, "-cp", tempBin.toString(), "WrongAnswerClient").start();
      assertTrue(p1.waitFor(5, java.util.concurrent.TimeUnit.SECONDS), "WA client finished");
      Thread.sleep(100);
      JsonObject st1 =
          JsonParser.parseString(
                  http.send(
                          java.net.http.HttpRequest.newBuilder(java.net.URI.create(base + "/api/state")).GET().build(),
                          java.net.http.HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                      .body())
              .getAsJsonObject();
      assertEquals(1, st1.get("currentTestIndex").getAsInt(), "Should remain on test #1 after WA");
      assertEquals("WA", st1.getAsJsonArray("submissions").get(0).getAsJsonObject().get("verdict").getAsString(), "Latest submission WA");

      // Run 2: PrimeSumClient -> AC on test #1, auto-advances to test #2
      Process p2 = new ProcessBuilder(javaBin, "-cp", tempBin.toString(), "PrimeSumClient").start();
      assertTrue(p2.waitFor(5, java.util.concurrent.TimeUnit.SECONDS), "AC client finished");
      Thread.sleep(100);
      JsonObject st2 =
          JsonParser.parseString(
                  http.send(
                          java.net.http.HttpRequest.newBuilder(java.net.URI.create(base + "/api/state")).GET().build(),
                          java.net.http.HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                      .body())
              .getAsJsonObject();
      assertEquals(2, st2.get("currentTestIndex").getAsInt(), "Should auto-advance to test #2 after AC");
      assertEquals(1, st2.get("passedCount").getAsInt(), "Passed count should be 1");
      assertEquals("AC", st2.getAsJsonArray("submissions").get(0).getAsJsonObject().get("verdict").getAsString(), "Latest submission AC");
      assertEquals("B22DCCN001", st2.getAsJsonArray("submissions").get(0).getAsJsonObject().get("studentCode").getAsString(), "Captured studentCode");

      // Run 3: WrongCodeClient -> PE on test #2
      Process p3 = new ProcessBuilder(javaBin, "-cp", tempBin.toString(), "WrongCodeClient").start();
      assertTrue(p3.waitFor(5, java.util.concurrent.TimeUnit.SECONDS), "PE client finished");
      Thread.sleep(100);
      JsonObject st3 =
          JsonParser.parseString(
                  http.send(
                          java.net.http.HttpRequest.newBuilder(java.net.URI.create(base + "/api/state")).GET().build(),
                          java.net.http.HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                      .body())
              .getAsJsonObject();
      assertEquals("PE", st3.getAsJsonArray("submissions").get(0).getAsJsonObject().get("verdict").getAsString(), "Latest submission PE");
      assertEquals(3, st3.getAsJsonArray("submissions").size(), "Total 3 live submissions recorded");
    } finally {
      deleteRecursively(tempBin);
    }
  }

  private static void deleteRecursively(Path dir) {
    if (dir == null || !Files.exists(dir)) return;
    try (var stream = Files.walk(dir)) {
      stream
          .sorted((a, b) -> b.compareTo(a))
          .forEach(
              p -> {
                try {
                  Files.deleteIfExists(p);
                } catch (IOException ignored) {
                }
              });
    } catch (IOException ignored) {
    }
  }
}
