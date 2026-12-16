package judge;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public final class AutoJudge {
  public static void main(String[] args) {
    HistoryManager.setReportZone(java.time.ZoneId.systemDefault());
    TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
    PrintStream err = new PrintStream(System.err, true, StandardCharsets.UTF_8);

    try {
      if (args != null && args.length > 0 && ("--ui".equals(args[0]) || "--gui".equals(args[0]))) {
        String[] rest = java.util.Arrays.copyOfRange(args, 1, args.length);
        JudgeWebServer.main(rest);
        return;
      }
      JudgeConfig config = parseArgs(args);
      if (config.showHelp) {
        printHelp(out);
        return;
      }

      NetworkServerFactory serverFactory = loadServerFactory();
      if (config.interactive) {
        runInteractiveMenu(config, serverFactory, out, err);
        return;
      }

      int exitCode = runSingleSession(config, serverFactory, out, err);
      if (exitCode != 0) {
        System.exit(exitCode);
      }
    } catch (IllegalArgumentException | IllegalStateException e) {
      err.println("Lỗi: " + e.getMessage());
      err.println("Dùng --help để xem hướng dẫn sử dụng.");
      System.exit(2);
    } catch (Exception e) {
      err.println("Lỗi hệ thống: " + e.getMessage());
      if (Boolean.getBoolean("judge.debug")) {
        e.printStackTrace(err);
      }
      System.exit(3);
    }
  }

  public static NetworkServerFactory loadServerFactory() {
    try {
      Class<?> cls = Class.forName("LabServerAdapter");
      return (NetworkServerFactory) cls.getDeclaredConstructor().newInstance();
    } catch (Exception e) {
      throw new IllegalStateException(
          "Không thể nạp LabServerAdapter (hãy chắc chắn đã biên dịch toàn bộ src/): "
              + e.getMessage(),
          e);
    }
  }

  public static int runSingleSession(
      JudgeConfig config, NetworkServerFactory serverFactory, PrintStream out, PrintStream err)
      throws IOException {
    validateConfig(config);
    saveLocalPreferences(config);

    ConsoleReporter reporter = new ConsoleReporter(out, !config.noColor);
    WebUiSyncListener uiSync = new WebUiSyncListener();
    JudgeController.Listener combined =
        new JudgeController.Listener() {
          @Override
          public void onSessionStart(
              TestcaseManager.ExerciseSpec exercise,
              String serverEndpoint,
              String clientLabel,
              int selectedTests,
              int timeoutMs,
              Integer portOverride) {
            reporter.onSessionStart(
                exercise, serverEndpoint, clientLabel, selectedTests, timeoutMs, portOverride);
            uiSync.onSessionStart(
                exercise, serverEndpoint, clientLabel, selectedTests, timeoutMs, portOverride);
          }

          @Override
          public void onCompileDone(
              String clientLabel,
              boolean success,
              boolean precompiled,
              long compileTimeMs,
              String diagnostics) {
            reporter.onCompileDone(clientLabel, success, precompiled, compileTimeMs, diagnostics);
            uiSync.onCompileDone(clientLabel, success, precompiled, compileTimeMs, diagnostics);
          }

          @Override
          public void onServerReady(String protocolName, String endpoint, long startTimeMs) {
            reporter.onServerReady(protocolName, endpoint, startTimeMs);
            uiSync.onServerReady(protocolName, endpoint, startTimeMs);
          }

          @Override
          public void onServerError(String message) {
            reporter.onServerError(message);
            uiSync.onServerError(message);
          }

          @Override
          public void onTestDone(TestResult result) {
            reporter.onTestDone(result);
            uiSync.onTestDone(result);
          }
        };

    JudgeController controller = new JudgeController(serverFactory);
    JudgeResult result = controller.execute(config, combined);
    uiSync.onDone(result);

    Path reportDir = null;
    if (!config.noReport && result.systemError() == null) {
      HistoryManager history = new HistoryManager(config.reportsDir);
      reportDir = history.saveReport(result);
    }
    reporter.printFinalSummary(result, reportDir);

    if (result.systemError() != null) return 3;
    if (!result.compileSuccess()) return 2;
    return result.isAccepted() ? 0 : 1;
  }

  public static JudgeConfig parseArgs(String[] args) {
    JudgeConfig config = new JudgeConfig();
    if (args == null || args.length == 0) {
      config.interactive = true;
      return config;
    }

    for (int i = 0; i < args.length; i++) {
      String arg = args[i];
      switch (arg) {
        case "-h", "--help" -> config.showHelp = true;
        case "--source", "-s" -> config.sourceFile = Path.of(requireValue(args, ++i, arg));
        case "--source-root" -> config.sourceRoot = Path.of(requireValue(args, ++i, arg));
        case "--classpath", "--cp", "-cp" -> config.classpath = requireValue(args, ++i, arg);
        case "--lib" -> config.libDir = Path.of(requireValue(args, ++i, arg));
        case "--main", "-m" -> config.mainClass = requireValue(args, ++i, arg);
        case "--test", "-t" -> config.singleTest = parseInt(requireValue(args, ++i, arg), arg);
        case "--from" -> config.fromTest = parseInt(requireValue(args, ++i, arg), arg);
        case "--to" -> config.toTest = parseInt(requireValue(args, ++i, arg), arg);
        case "--failed-only" -> config.failedOnly = true;
        case "--timeout" -> {
          config.timeoutMs = parseInt(requireValue(args, ++i, arg), arg);
          if (config.timeoutMs < 100) {
            throw new IllegalArgumentException("--timeout phải >= 100 ms");
          }
        }
        case "--startup-timeout" -> {
          config.startupGraceMs = parseInt(requireValue(args, ++i, arg), arg);
          if (config.startupGraceMs < 0) {
            throw new IllegalArgumentException("--startup-timeout phải >= 0 ms");
          }
        }
        case "--port", "-p" -> {
          int p = parseInt(requireValue(args, ++i, arg), arg);
          if (p < 1 || p > 65535) {
            throw new IllegalArgumentException("--port phải trong khoảng 1..65535");
          }
          config.portOverride = p;
        }
        case "--no-color" -> config.noColor = true;
        case "--verbose", "-v" -> config.verbose = true;
        case "--no-report" -> config.noReport = true;
        case "--rebuild" -> {
          // Handled by wrapper scripts; ignored here
        }
        default -> {
          if (arg.startsWith("-")) {
            throw new IllegalArgumentException("Tham số không hợp lệ: " + arg);
          }
          if (config.questionCode == null) {
            config.questionCode = arg.trim();
          } else {
            throw new IllegalArgumentException("Tham số dư thừa: " + arg);
          }
        }
      }
    }
    return config;
  }

  private static void validateConfig(JudgeConfig config) {
    if (config.questionCode == null || config.questionCode.isBlank()) {
      throw new IllegalArgumentException("Thiếu mã bài tập (ví dụ: C89DAB45).");
    }
    if (config.sourceFile == null
        && config.sourceRoot == null
        && (config.classpath == null || config.classpath.isBlank())) {
      throw new IllegalArgumentException(
          "Cần chỉ định --source <file.java> hoặc --classpath <dir> --main <ClassName>.");
    }
    if (config.singleTest != null && (config.fromTest != null || config.toTest != null)) {
      throw new IllegalArgumentException("Không thể dùng đồng thời --test với --from/--to.");
    }
    if (config.failedOnly
        && (config.singleTest != null || config.fromTest != null || config.toTest != null)) {
      throw new IllegalArgumentException(
          "Không thể dùng đồng thời --failed-only với --test hoặc --from/--to.");
    }
  }

  private static void runInteractiveMenu(
      JudgeConfig baseConfig,
      NetworkServerFactory serverFactory,
      PrintStream out,
      PrintStream err)
      throws IOException {
    BufferedReader reader =
        new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
    TestcaseManager manager = new TestcaseManager(baseConfig.casesDir);
    HistoryManager history = new HistoryManager(baseConfig.reportsDir);

    while (true) {
      out.println();
      out.println("==================================================");
      out.println("              PTIT NETWORK LAB");
      out.println("==================================================");
      out.println();
      out.println("1. Chấm bài tự động (toàn bộ testcase)");
      out.println("2. Chấm một testcase");
      out.println("3. Chấm lại các testcase sai gần nhất");
      out.println("4. Xem danh sách bài tập");
      out.println("5. Tìm kiếm bài tập");
      out.println("6. Xem lịch sử chấm bài");
      out.println("7. Hướng dẫn sử dụng");
      out.println("0. Thoát");
      out.println();
      out.print("Lựa chọn: ");
      String choice = reader.readLine();
      if (choice == null) return;
      choice = choice.replace("\uFEFF", "").trim();

      switch (choice) {
        case "1" -> interactiveJudgeFlow(reader, manager, serverFactory, out, err, false, false);
        case "2" -> interactiveJudgeFlow(reader, manager, serverFactory, out, err, true, false);
        case "3" -> interactiveJudgeFlow(reader, manager, serverFactory, out, err, false, true);
        case "4" -> interactiveListExercises(reader, manager, out);
        case "5" -> interactiveSearchExercises(reader, manager, out);
        case "6" -> interactiveShowHistory(history, out);
        case "7" -> printHelp(out);
        case "0" -> {
          out.println("Tạm biệt!");
          return;
        }
        default -> out.println("Lựa chọn không hợp lệ. Vui lòng chọn 0..7.");
      }
    }
  }

  private static void interactiveJudgeFlow(
      BufferedReader reader,
      TestcaseManager manager,
      NetworkServerFactory serverFactory,
      PrintStream out,
      PrintStream err,
      boolean singleTestMode,
      boolean failedOnlyMode)
      throws IOException {
    JudgeConfig.LocalPreferences prefs =
        JudgeConfig.LocalPreferences.load(JudgeConfig.DEFAULT_LOCAL_CONFIG);

    String code = prompt(reader, out, "Nhập mã câu hỏi", prefs.lastQuestionCode);
    if (code.isBlank()) {
      out.println("Đã hủy.");
      return;
    }

    TestcaseManager.ExerciseSpec exercise;
    try {
      exercise = manager.loadExercise(code);
    } catch (Exception e) {
      err.println("Lỗi: " + e.getMessage());
      return;
    }

    out.println("Bài tập: " + exercise.code() + " · " + exercise.protocolDisplayName());
    out.println("Mô tả:   " + exercise.task());
    out.println("Số testcase: " + exercise.tests().size());

    JudgeConfig cfg = new JudgeConfig();
    cfg.questionCode = exercise.code();
    cfg.failedOnly = failedOnlyMode;

    String srcPath = prompt(reader, out, "Nhập đường dẫn Client.java (hoặc để trống nếu dùng --classpath)", prefs.lastSourcePath);
    if (!srcPath.isBlank()) {
      cfg.sourceFile = Path.of(stripQuotes(srcPath));
      String mainOverride = prompt(reader, out, "Tên Main Class (Enter để tự nhận diện)", "");
      if (!mainOverride.isBlank()) cfg.mainClass = mainOverride;
    } else {
      String cp = prompt(reader, out, "Nhập đường dẫn classpath (VD: build\\classes)", prefs.lastClasspath);
      if (cp.isBlank()) {
        out.println("Đã hủy vì thiếu client.");
        return;
      }
      cfg.classpath = stripQuotes(cp);
      String mc = prompt(reader, out, "Nhập tên Main Class đầy đủ (VD: tcp.Bai08)", prefs.lastMainClass);
      if (mc.isBlank()) {
        out.println("Đã hủy vì thiếu Main Class.");
        return;
      }
      cfg.mainClass = mc;
    }

    if (singleTestMode) {
      String tcStr = prompt(reader, out, "Nhập số testcase (1.." + exercise.tests().size() + ")", "1");
      try {
        cfg.singleTest = Integer.parseInt(tcStr);
      } catch (NumberFormatException e) {
        err.println("Số testcase không hợp lệ.");
        return;
      }
    }

    String confirm = prompt(reader, out, "Bắt đầu chấm bài? [Y/n]", "Y");
    if (confirm.equalsIgnoreCase("n") || confirm.equalsIgnoreCase("no")) {
      out.println("Đã hủy.");
      return;
    }

    try {
      runSingleSession(cfg, serverFactory, out, err);
    } catch (Exception e) {
      err.println("Lỗi: " + e.getMessage());
    }
  }

  private static void interactiveListExercises(
      BufferedReader reader, TestcaseManager manager, PrintStream out) throws IOException {
    List<TestcaseManager.ExerciseSummary> all = manager.listExercises();
    out.println();
    out.println("Tổng số bài tập: " + all.size());
    out.printf("%-10s %-20s %5s  %s%n", "MÃ BÀI", "GIAO THỨC", "TESTS", "MÔ TẢ");
    out.println("-".repeat(78));
    int page = 25;
    for (int i = 0; i < all.size(); i++) {
      var e = all.get(i);
      out.printf(
          "%-10s %-20s %5d  %s%n",
          e.code(), e.protocol(), e.testCount(), truncate(e.task(), 48));
      if ((i + 1) % page == 0 && i + 1 < all.size()) {
        out.print("-- Nhấn Enter để xem tiếp, hoặc q để dừng -- ");
        String line = reader.readLine();
        if (line != null && line.trim().equalsIgnoreCase("q")) break;
      }
    }
  }

  private static void interactiveSearchExercises(
      BufferedReader reader, TestcaseManager manager, PrintStream out) throws IOException {
    String kw = prompt(reader, out, "Nhập từ khóa (mã bài, TCP/UDP/RMI/SOAP hoặc nội dung)", "");
    List<TestcaseManager.ExerciseSummary> found = manager.searchExercises(kw);
    out.println("Tìm thấy " + found.size() + " bài tập:");
    out.printf("%-10s %-20s %5s  %s%n", "MÃ BÀI", "GIAO THỨC", "TESTS", "MÔ TẢ");
    out.println("-".repeat(78));
    for (var e : found) {
      out.printf(
          "%-10s %-20s %5d  %s%n",
          e.code(), e.protocol(), e.testCount(), truncate(e.task(), 48));
    }
  }

  private static void interactiveShowHistory(HistoryManager history, PrintStream out)
      throws IOException {
    List<HistoryManager.HistoryEntry> entries = history.listRecentHistory(20);
    if (entries.isEmpty()) {
      out.println("Chưa có lịch sử chấm bài nào trong thư mục reports/.");
      return;
    }
    out.println();
    out.printf(
        "%-10s %-20s %-20s %-8s %7s  %s%n",
        "MÃ BÀI", "THỜI GIAN", "GIAO THỨC", "PASSED", "SCORE", "KẾT QUẢ");
    out.println("-".repeat(82));
    for (var e : entries) {
      out.printf(
          Locale.ROOT,
          "%-10s %-20s %-20s %2d/%-5d %6.2f  %s%n",
          e.questionCode(),
          e.runId(),
          truncate(e.protocol(), 20),
          e.passed(),
          e.total(),
          e.score(),
          e.finalVerdict());
    }
  }

  private static void saveLocalPreferences(JudgeConfig config) {
    JudgeConfig.LocalPreferences prefs =
        JudgeConfig.LocalPreferences.load(JudgeConfig.DEFAULT_LOCAL_CONFIG);
    prefs.lastQuestionCode = config.questionCode;
    if (config.sourceFile != null) {
      prefs.lastSourcePath = config.sourceFile.toAbsolutePath().toString();
    }
    if (config.classpath != null && !config.classpath.isBlank()) {
      prefs.lastClasspath = config.classpath;
    }
    if (config.mainClass != null && !config.mainClass.isBlank()) {
      prefs.lastMainClass = config.mainClass;
    }
    if (config.sourceRoot != null) {
      prefs.lastSourceRoot = config.sourceRoot.toAbsolutePath().toString();
    }
    if (config.libDir != null) {
      prefs.lastLibDir = config.libDir.toAbsolutePath().toString();
    }
    prefs.lastTimeoutMs = config.timeoutMs;
    prefs.save(JudgeConfig.DEFAULT_LOCAL_CONFIG);
  }

  private static String prompt(
      BufferedReader reader, PrintStream out, String label, String defaultValue)
      throws IOException {
    if (defaultValue != null && !defaultValue.isBlank()) {
      out.print(label + " [" + defaultValue + "]: ");
    } else {
      out.print(label + ": ");
    }
    String line = reader.readLine();
    if (line == null) return "";
    String trimmed = line.replace("\uFEFF", "").trim();
    return trimmed.isEmpty() && defaultValue != null ? defaultValue : trimmed;
  }

  private static String stripQuotes(String s) {
    if (s.length() >= 2 && ((s.startsWith("\"") && s.endsWith("\"")) || (s.startsWith("'") && s.endsWith("'")))) {
      return s.substring(1, s.length() - 1);
    }
    return s;
  }

  private static String requireValue(String[] args, int index, String flag) {
    if (index >= args.length) {
      throw new IllegalArgumentException("Thiếu giá trị cho tham số " + flag);
    }
    return args[index];
  }

  private static int parseInt(String value, String flag) {
    try {
      return Integer.parseInt(value);
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("Giá trị của " + flag + " phải là số nguyên: " + value);
    }
  }

  private static String truncate(String s, int max) {
    if (s == null) return "";
    return s.length() <= max ? s : s.substring(0, max - 3) + "...";
  }

  /**
   * Pushes live 20-case grading progress to an open local JudgeWebServer (if running on
   * 127.0.0.1:8765) so running from NetBeans/IntelliJ updates both IDE terminal and Web UI.
   */
  private static final class WebUiSyncListener implements JudgeController.Listener {
    private final java.net.URI endpoint;
    private final java.net.http.HttpClient http;
    private volatile boolean enabled = true;

    WebUiSyncListener() {
      int port = Integer.getInteger("judge.ui.port", JudgeWebServer.DEFAULT_UI_PORT);
      this.endpoint = java.net.URI.create("http://127.0.0.1:" + port + "/api/external/event");
      this.http =
          java.net.http.HttpClient.newBuilder()
              .connectTimeout(java.time.Duration.ofMillis(150))
              .build();
    }

    @Override
    public void onSessionStart(
        TestcaseManager.ExerciseSpec exercise,
        String serverEndpoint,
        String clientLabel,
        int selectedTests,
        int timeoutMs,
        Integer portOverride) {
      var data = new com.google.gson.JsonObject();
      data.addProperty("questionCode", exercise.code());
      data.addProperty("task", exercise.task());
      data.addProperty("protocol", exercise.protocol());
      data.addProperty("protocolDisplayName", exercise.protocolDisplayName());
      data.addProperty("serverEndpoint", serverEndpoint);
      data.addProperty("clientLabel", clientLabel);
      data.addProperty("totalTests", selectedTests);
      send("start", data);
    }

    @Override
    public void onCompileDone(
        String clientLabel,
        boolean success,
        boolean precompiled,
        long compileTimeMs,
        String diagnostics) {
      var data = new com.google.gson.JsonObject();
      data.addProperty("success", success);
      data.addProperty("diagnostics", diagnostics != null ? diagnostics : "");
      send("compile", data);
    }

    @Override
    public void onServerError(String message) {
      var data = new com.google.gson.JsonObject();
      data.addProperty("message", message != null ? message : "");
      send("server_error", data);
    }

    @Override
    public void onTestDone(TestResult result) {
      send("test", JudgeWebServer.testResultToJson(result));
    }

    void onDone(JudgeResult result) {
      var data = new com.google.gson.JsonObject();
      data.addProperty("finalVerdict", result.finalVerdictLabel());
      data.addProperty("totalRuntimeMs", result.totalRuntimeMs());
      send("done", data);
    }

    private void send(String type, com.google.gson.JsonObject data) {
      if (!enabled) return;
      try {
        var payload = new com.google.gson.JsonObject();
        payload.addProperty("type", type);
        payload.add("data", data);
        var req =
            java.net.http.HttpRequest.newBuilder(endpoint)
                .timeout(java.time.Duration.ofMillis(400))
                .header("Content-Type", "application/json")
                .POST(
                    java.net.http.HttpRequest.BodyPublishers.ofString(
                        payload.toString(), StandardCharsets.UTF_8))
                .build();
        http.send(req, java.net.http.HttpResponse.BodyHandlers.discarding());
      } catch (Exception e) {
        // Web UI is not open; disable silently with zero overhead for remaining tests
        enabled = false;
      }
    }
  }

  public static void printHelp(PrintStream out) {
    out.println(
        """
        ==================================================================
                     PTIT NETWORK LAB - AUTO JUDGE
        ==================================================================

        Cú pháp:
          Windows:      .\\judge.cmd <MÃ_BÀI> [TÙY_CHỌN]
          Linux/macOS:  sh judge.sh <MÃ_BÀI> [TÙY_CHỌN]
          Tương tác:    .\\judge.cmd

        Các tùy chọn chính:
          --source <file.java>        Biên dịch & chấm một file Java độc lập
          --source-root <dir>         Biên dịch nhiều file Java trong thư mục nguồn
          --classpath <path>          Sử dụng class đã biên dịch (NetBeans/IntelliJ/Maven)
          --lib <dir>                 Thêm toàn bộ file .jar trong thư mục vào classpath
          --main <pkg.ClassName>      Chỉ định Main Class đầy đủ (tự nhận diện nếu dùng --source)
          --test <N>                  Chỉ chấm testcase thứ N (1-based)
          --from <A> --to <B>         Chấm khoảng testcase từ A đến B
          --failed-only               Chỉ chấm lại các testcase sai ở phiên chấm gần nhất
          --timeout <ms>              Giới hạn thời gian giao tiếp mỗi testcase (mặc định: 5000)
          --startup-timeout <ms>      Thời gian chờ khởi động JVM bổ sung (RMI/SOAP)
          --port <port>               Đổi cổng server (Client cũng phải dùng cổng này)
          --no-color                  Tắt màu ANSI trên terminal
          --no-report                 Không lưu thư mục báo cáo reports/
          --rebuild                   Biên dịch lại server trước khi chấm
          --help, -h                  Hiển thị hướng dẫn này

        Ví dụ sử dụng:
          1) File Java độc lập:
             .\\judge.cmd C89DAB45 --source "D:\\Java\\Client.java"

          2) File Java có khai báo package:
             .\\judge.cmd C89DAB45 --source "D:\\Java\\src\\tcp\\Bai08.java" --main tcp.Bai08

          3) Project NetBeans (Ant) đã biên dịch:
             .\\judge.cmd C89DAB45 --classpath "D:\\Project\\build\\classes" --main tcp.Bai08

          4) Project Maven đã biên dịch:
             .\\judge.cmd C89DAB45 --classpath "D:\\Project\\target\\classes" --main tcp.Bai08

          5) Chấm một testcase hoặc khoảng testcase:
             .\\judge.cmd C89DAB45 --source "D:\\Java\\Client.java" --test 5
             .\\judge.cmd C89DAB45 --source "D:\\Java\\Client.java" --from 5 --to 15

          6) Chạy lại các testcase sai ở lần chấm trước:
             .\\judge.cmd C89DAB45 --source "D:\\Java\\Client.java" --failed-only

          7) Đổi timeout và cổng:
             .\\judge.cmd C89DAB45 --source "D:\\Java\\Client.java" --timeout 3000 --port 2206

        Lưu ý bảo mật:
          Auto Judge chạy client trong JVM riêng để cô lập trạng thái và xử lý timeout,
          KHÔNG phải sandbox bảo mật. Chỉ sử dụng với mã nguồn do chính bạn viết hoặc tin cậy.
        """);
  }
}
