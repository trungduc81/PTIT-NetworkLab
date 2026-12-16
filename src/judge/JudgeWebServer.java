package judge;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.awt.Desktop;
import java.awt.EventQueue;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Localhost-only Web GUI server for PTIT NetworkLab Auto Judge. Uses JDK 21's built-in HttpServer
 * (zero external web dependencies) and streams live grading progress via Server-Sent Events (SSE).
 */
public final class JudgeWebServer implements AutoCloseable {
  public static final int DEFAULT_UI_PORT = 8765;
  private static final String HOST = "127.0.0.1";
  private static final Gson GSON =
      new GsonBuilder().disableHtmlEscaping().create();

  private final Path projectRoot;
  private final Path casesDir;
  private final Path reportsDir;
  private final NetworkServerFactory serverFactory;

  private HttpServer httpServer;
  private int boundPort;

  private final Map<String, JudgeJob> jobs = new ConcurrentHashMap<>();
  private final AtomicReference<JudgeJob> activeJob = new AtomicReference<>();

  public JudgeWebServer(Path projectRoot, NetworkServerFactory serverFactory) {
    this.projectRoot = projectRoot.toAbsolutePath().normalize();
    this.casesDir = this.projectRoot.resolve("cases");
    this.reportsDir = this.projectRoot.resolve("reports");
    this.serverFactory = serverFactory;
  }

  public static void main(String[] args) throws Exception {
    HistoryManager.setReportZone(java.time.ZoneId.systemDefault());
    TimeZone.setDefault(TimeZone.getTimeZone("UTC"));

    int requestedPort = DEFAULT_UI_PORT;
    boolean openBrowser = true;
    for (int i = 0; i < args.length; i++) {
      if ("--port".equals(args[i]) && i + 1 < args.length) {
        requestedPort = Integer.parseInt(args[++i]);
      } else if ("--no-browser".equals(args[i])) {
        openBrowser = false;
      }
    }

    NetworkServerFactory factory = AutoJudge.loadServerFactory();
    JudgeWebServer ui = new JudgeWebServer(Path.of(""), factory);
    ui.start(requestedPort);

    String url = ui.url();
    System.out.println("==================================================");
    System.out.println("       PTIT NETWORK LAB - AUTO JUDGE GUI");
    System.out.println("==================================================");
    System.out.println("Mở trình duyệt tại: " + url);
    System.out.println("Nhấn nút 'Tắt Server' trên web hoặc Ctrl+C để dừng.");

    if (openBrowser) {
      openInBrowser(url);
    }

    // Keep main thread alive until server stops
    synchronized (ui) {
      try {
        ui.wait();
      } catch (InterruptedException ignored) {
        Thread.currentThread().interrupt();
      }
    }
  }

  public void start(int preferredPort) throws IOException {
    IOException lastErr = null;
    for (int p = preferredPort; p < preferredPort + 20; p++) {
      try {
        HttpServer srv = HttpServer.create(new InetSocketAddress(InetAddress.getByName(HOST), p), 32);
        srv.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        registerRoutes(srv);
        srv.start();
        this.httpServer = srv;
        this.boundPort = p;
        return;
      } catch (IOException e) {
        lastErr = e;
      }
    }
    throw new IOException(
        "Không thể mở cổng giao diện web từ " + preferredPort + " đến " + (preferredPort + 19),
        lastErr);
  }

  public int getPort() {
    return boundPort;
  }

  public String url() {
    return "http://" + HOST + ":" + boundPort;
  }

  @Override
  public void close() {
    stopActiveJob();
    if (httpServer != null) {
      httpServer.stop(0);
      httpServer = null;
    }
    synchronized (this) {
      this.notifyAll();
    }
  }

  private void registerRoutes(HttpServer srv) {
    srv.createContext("/", this::handleRoot);
    srv.createContext("/api/health", this::handleHealth);
    srv.createContext("/api/exercises", this::handleExercises);
    srv.createContext("/api/examples", this::handleExamples);
    srv.createContext("/api/prefs", this::handlePrefs);
    srv.createContext("/api/browse", this::handleBrowse);
    srv.createContext("/api/judge/start", this::handleJudgeStart);
    srv.createContext("/api/judge/stream", this::handleJudgeStream);
    srv.createContext("/api/judge/stop", this::handleJudgeStop);
    srv.createContext("/api/history", this::handleHistory);
    srv.createContext("/api/open-report", this::handleOpenReport);
    srv.createContext("/api/shutdown", this::handleShutdown);
  }

  private void handleRoot(HttpExchange ex) throws IOException {
    if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
      sendText(ex, 405, "text/plain", "Method Not Allowed");
      return;
    }
    sendText(ex, 200, "text/html; charset=UTF-8", JudgeWebUiPage.html());
  }

  private void handleHealth(HttpExchange ex) throws IOException {
    JsonObject obj = new JsonObject();
    obj.addProperty("status", "ok");
    obj.addProperty("port", boundPort);
    obj.addProperty("javaVersion", "Java " + Runtime.version().feature());
    obj.addProperty("projectRoot", projectRoot.toString());
    obj.addProperty("busy", activeJob.get() != null && !activeJob.get().finished);
    sendJson(ex, 200, obj);
  }

  private void handleExercises(HttpExchange ex) throws IOException {
    if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    try {
      String path = ex.getRequestURI().getPath();
      TestcaseManager tm = new TestcaseManager(casesDir);
      if (path.equals("/api/exercises") || path.equals("/api/exercises/")) {
        JsonArray arr = new JsonArray();
        for (TestcaseManager.ExerciseSummary s : tm.listExercises()) {
          JsonObject o = new JsonObject();
          o.addProperty("code", s.code());
          o.addProperty("protocol", s.protocol());
          o.addProperty("protocolDisplayName", TestcaseManager.protocolDisplayName(s.protocol()));
          o.addProperty("group", protocolGroup(s.protocol()));
          o.addProperty("defaultPort", TestcaseManager.resolveDefaultPort(s.protocol()));
          o.addProperty("task", s.task());
          o.addProperty("testCount", s.testCount());
          arr.add(o);
        }
        sendJson(ex, 200, arr);
        return;
      }

      String code = path.substring("/api/exercises/".length()).trim();
      TestcaseManager.ExerciseSpec spec = tm.loadExercise(code);
      JsonObject o = new JsonObject();
      o.addProperty("code", spec.code());
      o.addProperty("protocol", spec.protocol());
      o.addProperty("protocolDisplayName", spec.protocolDisplayName());
      o.addProperty("group", protocolGroup(spec.protocol()));
      o.addProperty("defaultPort", spec.defaultPort());
      o.addProperty("task", spec.task());
      o.addProperty("testCount", spec.tests().size());
      o.add("meta", spec.meta());
      if (!spec.tests().isEmpty()) {
        JsonObject sample = new JsonObject();
        sample.add("input", spec.tests().get(0).input());
        sample.add("expected", spec.tests().get(0).expected());
        o.add("sampleTest", sample);
      }
      List<Integer> lastFailed = new HistoryManager(reportsDir).loadLastFailedTestIds(spec.code());
      o.addProperty("lastFailedCount", lastFailed == null ? 0 : lastFailed.size());
      sendJson(ex, 200, o);
    } catch (Exception e) {
      sendError(ex, 400, e.getMessage());
    }
  }

  private void handleExamples(HttpExchange ex) throws IOException {
    JsonArray arr = new JsonArray();
    List<String[]> known =
        List.of(
            new String[] {"C89DAB45", "examples/tcp/PrimeSumClient.java", "TCP Byte · AC (20/20)"},
            new String[] {"C89DAB45", "examples/tcp/WrongAnswerClient.java", "TCP Byte · Demo Wrong Answer"},
            new String[] {"C89DAB45", "examples/tcp/RuntimeErrorClient.java", "TCP Byte · Demo Runtime Error"},
            new String[] {"C89DAB45", "examples/tcp/TimeoutClient.java", "TCP Byte · Demo Timeout (TLE)"},
            new String[] {"C89DAB45", "examples/tcp/WrongCodeClient.java", "TCP Byte · Demo Protocol Error"},
            new String[] {"C89DAB45", "examples/tcp/CloseEarlyClient.java", "TCP Byte · Demo Đóng kết nối sớm"},
            new String[] {"C89DAB45", "examples/tcp/NoConnectionClient.java", "TCP Byte · Demo Không kết nối"},
            new String[] {"BANK1201", "examples/tcp/DataStreamClient.java", "TCP Data · AC"},
            new String[] {"BANK1301", "examples/tcp/CharacterStreamClient.java", "TCP Character · AC"},
            new String[] {"BANK1401", "examples/tcp/ObjectStreamClient.java", "TCP Object · AC"},
            new String[] {"1rsBqGCK", "examples/tcp/GzipStreamClient.java", "TCP GZIP · AC"},
            new String[] {"SvjNDZXg", "examples/tcp/NioFrameClient.java", "TCP NIO/Frame · AC"},
            new String[] {"BANK2101", "examples/udp/UdpDataClient.java", "UDP Data · AC"},
            new String[] {"BANK2201", "examples/udp/UdpCharacterClient.java", "UDP Character · AC"},
            new String[] {"BANK2301", "examples/udp/UdpObjectClient.java", "UDP Object · AC"},
            new String[] {"BANK3101", "examples/rmi/RmiByteClient.java", "RMI Byte · AC"},
            new String[] {"BANK3201", "examples/rmi/RmiDataClient.java", "RMI Data · AC"},
            new String[] {"BANK3301", "examples/rmi/RmiCharacterClient.java", "RMI Character · AC"},
            new String[] {"BANK3401", "examples/rmi/RmiObjectClient.java", "RMI Object · AC"},
            new String[] {"BANK4101", "examples/soap/SoapDataClient.java", "SOAP Data · AC"},
            new String[] {"BANK4201", "examples/soap/SoapCharacterClient.java", "SOAP Character · AC"},
            new String[] {"BANK4301", "examples/soap/SoapObjectClient.java", "SOAP Object · AC"});
    for (String[] item : known) {
      Path p = projectRoot.resolve(item[1]);
      if (Files.isRegularFile(p)) {
        JsonObject o = new JsonObject();
        o.addProperty("code", item[0]);
        o.addProperty("path", p.toAbsolutePath().toString());
        o.addProperty("label", item[2]);
        arr.add(o);
      }
    }
    sendJson(ex, 200, arr);
  }

  private void handlePrefs(HttpExchange ex) throws IOException {
    JudgeConfig.LocalPreferences prefs =
        JudgeConfig.LocalPreferences.load(projectRoot.resolve(JudgeConfig.DEFAULT_LOCAL_CONFIG));
    sendJson(ex, 200, GSON.toJsonTree(prefs));
  }

  private void handleBrowse(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    JsonObject req = readJsonBody(ex);
    String mode = req.has("mode") ? req.get("mode").getAsString() : "file";
    String initial = req.has("initial") && !req.get("initial").isJsonNull() ? req.get("initial").getAsString() : "";

    try {
      String selected = openNativeDialog(mode, initial);
      JsonObject resp = new JsonObject();
      if (selected != null) {
        resp.addProperty("path", selected);
        resp.addProperty("cancelled", false);
      } else {
        resp.addProperty("cancelled", true);
      }
      sendJson(ex, 200, resp);
    } catch (Exception e) {
      sendError(ex, 500, "Không mở được hộp thoại chọn file: " + e.getMessage());
    }
  }

  private void handleJudgeStart(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    JudgeJob running = activeJob.get();
    if (running != null && !running.finished) {
      sendError(ex, 409, "Đang có một phiên chấm khác chạy. Hãy chờ hoàn tất hoặc nhấn Dừng chấm.");
      return;
    }

    try {
      JsonObject req = readJsonBody(ex);
      JudgeConfig cfg = buildConfigFromRequest(req);
      String jobId = UUID.randomUUID().toString().substring(0, 12);
      JudgeJob job = new JudgeJob(jobId);
      jobs.put(jobId, job);
      activeJob.set(job);

      Thread worker =
          Thread.ofVirtual()
              .name("judge-web-job-" + jobId)
              .start(() -> runJudgeJob(job, cfg));
      job.workerThread = worker;

      JsonObject resp = new JsonObject();
      resp.addProperty("jobId", jobId);
      sendJson(ex, 200, resp);
    } catch (Exception e) {
      sendError(ex, 400, e.getMessage());
    }
  }

  private void handleJudgeStream(HttpExchange ex) throws IOException {
    if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    String jobId = queryParam(ex.getRequestURI(), "jobId");
    JudgeJob job = jobId != null ? jobs.get(jobId) : null;
    if (job == null) {
      sendError(ex, 404, "Không tìm thấy phiên chấm: " + jobId);
      return;
    }

    ex.getResponseHeaders().set("Content-Type", "text/event-stream; charset=UTF-8");
    ex.getResponseHeaders().set("Cache-Control", "no-cache");
    ex.getResponseHeaders().set("Connection", "keep-alive");
    ex.sendResponseHeaders(200, 0);

    BlockingQueue<SseEvent> queue = new LinkedBlockingQueue<>();
    List<SseEvent> backlog = job.subscribe(queue);

    try (OutputStream out = ex.getResponseBody()) {
      for (SseEvent ev : backlog) {
        writeSse(out, ev);
        if (ev.terminal) return;
      }
      while (true) {
        SseEvent ev = queue.poll(15, TimeUnit.SECONDS);
        if (ev == null) {
          out.write(": ping\n\n".getBytes(StandardCharsets.UTF_8));
          out.flush();
          if (job.finished && queue.isEmpty()) break;
          continue;
        }
        writeSse(out, ev);
        if (ev.terminal) break;
      }
    } catch (IOException | InterruptedException ignored) {
      Thread.currentThread().interrupt();
    } finally {
      job.unsubscribe(queue);
    }
  }

  private void handleJudgeStop(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    boolean stopped = stopActiveJob();
    JsonObject resp = new JsonObject();
    resp.addProperty("stopped", stopped);
    sendJson(ex, 200, resp);
  }

  private void handleHistory(HttpExchange ex) throws IOException {
    if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    try {
      String path = ex.getRequestURI().getPath();
      if (path.endsWith("/detail")) {
        String code = queryParam(ex.getRequestURI(), "code");
        String runId = queryParam(ex.getRequestURI(), "runId");
        if (code == null || runId == null || !code.matches("[a-zA-Z0-9]{8}") || !runId.matches("[0-9A-Za-z_-]+")) {
          sendError(ex, 400, "Tham số lịch sử không hợp lệ.");
          return;
        }
        Path summaryFile = reportsDir.resolve(code).resolve(runId).resolve("summary.json");
        if (!Files.isRegularFile(summaryFile)) {
          sendError(ex, 404, "Không tìm thấy file summary.json.");
          return;
        }
        JsonObject summary =
            JsonParser.parseString(Files.readString(summaryFile, StandardCharsets.UTF_8))
                .getAsJsonObject();
        summary.addProperty("reportDir", summaryFile.getParent().toAbsolutePath().toString());
        sendJson(ex, 200, summary);
        return;
      }

      HistoryManager hm = new HistoryManager(reportsDir);
      List<HistoryManager.HistoryEntry> entries = hm.listRecentHistory(50);
      JsonArray arr = new JsonArray();
      for (HistoryManager.HistoryEntry e : entries) {
        JsonObject o = new JsonObject();
        o.addProperty("questionCode", e.questionCode());
        o.addProperty("runId", e.runId());
        o.addProperty("protocol", e.protocol());
        o.addProperty("passed", e.passed());
        o.addProperty("total", e.total());
        o.addProperty("score", e.score());
        o.addProperty("finalVerdict", e.finalVerdict());
        o.addProperty("reportDir", e.reportDir().toAbsolutePath().toString());
        arr.add(o);
      }
      sendJson(ex, 200, arr);
    } catch (Exception e) {
      sendError(ex, 500, e.getMessage());
    }
  }

  private void handleOpenReport(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    JsonObject req = readJsonBody(ex);
    String reportDirStr = req.has("reportDir") ? req.get("reportDir").getAsString() : "";
    if (reportDirStr.isBlank()) {
      sendError(ex, 400, "Thiếu đường dẫn reportDir.");
      return;
    }
    Path dir = Path.of(reportDirStr).toAbsolutePath().normalize();
    if (!dir.startsWith(reportsDir.toAbsolutePath().normalize())) {
      sendError(ex, 403, "Đường dẫn báo cáo không hợp lệ.");
      return;
    }
    Path html = dir.resolve("report.html");
    Path target = Files.isRegularFile(html) ? html : dir;
    try {
      if (Desktop.isDesktopSupported()) {
        Desktop.getDesktop().open(target.toFile());
      }
      JsonObject resp = new JsonObject();
      resp.addProperty("opened", target.toString());
      sendJson(ex, 200, resp);
    } catch (Exception e) {
      sendError(ex, 500, "Không thể mở báo cáo: " + e.getMessage());
    }
  }

  private void handleShutdown(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    JsonObject resp = new JsonObject();
    resp.addProperty("status", "shutting_down");
    sendJson(ex, 200, resp);
    Thread.ofVirtual()
        .start(
            () -> {
              try {
                Thread.sleep(200);
              } catch (InterruptedException ignored) {
              }
              close();
            });
  }

  private void runJudgeJob(JudgeJob job, JudgeConfig cfg) {
    try {
      savePreferences(cfg);
      JudgeController controller = new JudgeController(serverFactory);
      JudgeResult result =
          controller.execute(
              cfg,
              new JudgeController.Listener() {
                @Override
                public void onSessionStart(
                    TestcaseManager.ExerciseSpec exercise,
                    String serverEndpoint,
                    String clientLabel,
                    int selectedTests,
                    int timeoutMs,
                    Integer portOverride) {
                  JsonObject d = new JsonObject();
                  d.addProperty("questionCode", exercise.code());
                  d.addProperty("task", exercise.task());
                  d.addProperty("protocol", exercise.protocol());
                  d.addProperty("protocolDisplayName", exercise.protocolDisplayName());
                  d.addProperty("serverEndpoint", serverEndpoint);
                  d.addProperty("clientLabel", clientLabel);
                  d.addProperty("totalTests", selectedTests);
                  d.addProperty("timeoutMs", timeoutMs);
                  if (portOverride != null && portOverride != exercise.defaultPort()) {
                    d.addProperty("portNotice", "Đang dùng cổng " + portOverride + " (mặc định " + exercise.defaultPort() + ").");
                  }
                  job.emit("start", d, false);
                }

                @Override
                public void onCompileDone(
                    String clientLabel,
                    boolean success,
                    boolean precompiled,
                    long compileTimeMs,
                    String diagnostics) {
                  JsonObject d = new JsonObject();
                  d.addProperty("clientLabel", clientLabel);
                  d.addProperty("success", success);
                  d.addProperty("precompiled", precompiled);
                  d.addProperty("compileTimeMs", compileTimeMs);
                  d.addProperty("diagnostics", diagnostics);
                  job.emit("compile", d, false);
                }

                @Override
                public void onServerReady(String protocolName, String endpoint, long startTimeMs) {
                  JsonObject d = new JsonObject();
                  d.addProperty("protocolName", protocolName);
                  d.addProperty("endpoint", endpoint);
                  d.addProperty("startTimeMs", startTimeMs);
                  job.emit("server_ready", d, false);
                }

                @Override
                public void onServerError(String message) {
                  JsonObject d = new JsonObject();
                  d.addProperty("message", message);
                  job.emit("server_error", d, false);
                }

                @Override
                public void onTestDone(TestResult tr) {
                  job.emit("test", testResultToJson(tr), false);
                }
              });

      Path savedDir = null;
      if (!job.cancelled && !cfg.noReport && result.systemError() == null) {
        savedDir = new HistoryManager(reportsDir).saveReport(result);
      }

      JsonObject summary = JsonParser.parseString(HistoryManager.toSummaryJson(result)).getAsJsonObject();
      summary.addProperty("cancelled", job.cancelled);
      if (savedDir != null) {
        summary.addProperty("reportDir", savedDir.toAbsolutePath().toString());
        summary.addProperty("reportHtml", savedDir.resolve("report.html").toAbsolutePath().toString());
      }
      job.emit(job.cancelled ? "cancelled" : "done", summary, true);
    } catch (Exception e) {
      JsonObject err = new JsonObject();
      err.addProperty("message", e.getMessage() != null ? e.getMessage() : e.toString());
      job.emit("error", err, true);
    } finally {
      job.finished = true;
      activeJob.compareAndSet(job, null);
    }
  }

  private boolean stopActiveJob() {
    JudgeJob job = activeJob.get();
    if (job == null || job.finished) return false;
    job.cancelled = true;
    ClientRunner.destroyAllActiveProcesses();
    if (job.workerThread != null) {
      job.workerThread.interrupt();
    }
    return true;
  }

  private JudgeConfig buildConfigFromRequest(JsonObject req) {
    JudgeConfig cfg = new JudgeConfig();
    cfg.projectRoot = projectRoot;
    cfg.casesDir = casesDir;
    cfg.reportsDir = reportsDir;
    cfg.noColor = true;

    cfg.questionCode = getStr(req, "questionCode");
    if (cfg.questionCode.isBlank()) {
      throw new IllegalArgumentException("Vui lòng chọn mã bài tập.");
    }

    String clientMode = getStr(req, "clientMode");
    if ("compiled".equalsIgnoreCase(clientMode)) {
      cfg.classpath = getStr(req, "classpath");
      cfg.mainClass = getStr(req, "mainClass");
      if (cfg.classpath.isBlank()) {
        throw new IllegalArgumentException("Vui lòng chọn thư mục classpath (VD: build\\classes hoặc target\\classes).");
      }
      if (cfg.mainClass.isBlank()) {
        throw new IllegalArgumentException("Vui lòng nhập tên Main Class đầy đủ (VD: tcp.Bai08).");
      }
    } else {
      String src = getStr(req, "sourceFile");
      String srcRoot = getStr(req, "sourceRoot");
      if (src.isBlank() && srcRoot.isBlank()) {
        throw new IllegalArgumentException("Vui lòng chọn file Client.java (hoặc thư mục nguồn).");
      }
      if (!src.isBlank()) cfg.sourceFile = Path.of(src);
      if (!srcRoot.isBlank()) cfg.sourceRoot = Path.of(srcRoot);
      String mc = getStr(req, "mainClass");
      if (!mc.isBlank()) cfg.mainClass = mc;
      String cp = getStr(req, "classpath");
      if (!cp.isBlank()) cfg.classpath = cp;
    }

    String lib = getStr(req, "libDir");
    if (!lib.isBlank()) cfg.libDir = Path.of(lib);

    String runMode = getStr(req, "runMode");
    if ("single".equalsIgnoreCase(runMode)) {
      cfg.singleTest = getInt(req, "singleTest", 1);
    } else if ("range".equalsIgnoreCase(runMode)) {
      cfg.fromTest = getInt(req, "fromTest", 1);
      cfg.toTest = getInt(req, "toTest", 1);
    } else if ("failed".equalsIgnoreCase(runMode)) {
      cfg.failedOnly = true;
    }

    cfg.timeoutMs = Math.max(200, getInt(req, "timeoutMs", JudgeConfig.DEFAULT_TIMEOUT_MS));
    Integer port = getOptionalInt(req, "portOverride");
    if (port != null) {
      if (port < 1 || port > 65535) {
        throw new IllegalArgumentException("Cổng phải nằm trong khoảng 1..65535.");
      }
      cfg.portOverride = port;
    }
    if (req.has("noReport") && req.get("noReport").getAsBoolean()) {
      cfg.noReport = true;
    }
    return cfg;
  }

  private void savePreferences(JudgeConfig cfg) {
    Path prefPath = projectRoot.resolve(JudgeConfig.DEFAULT_LOCAL_CONFIG);
    JudgeConfig.LocalPreferences prefs = JudgeConfig.LocalPreferences.load(prefPath);
    prefs.lastQuestionCode = cfg.questionCode;
    if (cfg.sourceFile != null) prefs.lastSourcePath = cfg.sourceFile.toAbsolutePath().toString();
    if (cfg.classpath != null && !cfg.classpath.isBlank()) prefs.lastClasspath = cfg.classpath;
    if (cfg.mainClass != null && !cfg.mainClass.isBlank()) prefs.lastMainClass = cfg.mainClass;
    if (cfg.sourceRoot != null) prefs.lastSourceRoot = cfg.sourceRoot.toAbsolutePath().toString();
    if (cfg.libDir != null) prefs.lastLibDir = cfg.libDir.toAbsolutePath().toString();
    prefs.lastTimeoutMs = cfg.timeoutMs;
    prefs.save(prefPath);
  }

  private static String openNativeDialog(String mode, String initial) throws Exception {
    AtomicReference<String> chosen = new AtomicReference<>();
    EventQueue.invokeAndWait(
        () -> {
          try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
          } catch (Exception ignored) {
          }
          JFrame owner = new JFrame();
          owner.setAlwaysOnTop(true);
          owner.setUndecorated(true);
          owner.setLocationRelativeTo(null);
          owner.setVisible(true);
          owner.toFront();
          try {
            JFileChooser fc = new JFileChooser();
            if (initial != null && !initial.isBlank()) {
              File f = new File(initial);
              if (f.isDirectory()) fc.setCurrentDirectory(f);
              else if (f.getParentFile() != null && f.getParentFile().isDirectory()) {
                fc.setCurrentDirectory(f.getParentFile());
              }
            }
            if ("dir".equalsIgnoreCase(mode)) {
              fc.setDialogTitle("Chọn thư mục");
              fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
              fc.setAcceptAllFileFilterUsed(false);
            } else {
              fc.setDialogTitle("Chọn file Java Client (.java)");
              fc.setFileSelectionMode(JFileChooser.FILES_ONLY);
              fc.setFileFilter(new FileNameExtensionFilter("Java Source Files (*.java)", "java"));
            }
            int res = fc.showOpenDialog(owner);
            if (res == JFileChooser.APPROVE_OPTION && fc.getSelectedFile() != null) {
              chosen.set(fc.getSelectedFile().getAbsolutePath());
            }
          } finally {
            owner.dispose();
          }
        });
    return chosen.get();
  }

  private static void openInBrowser(String url) {
    try {
      if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
        Desktop.getDesktop().browse(URI.create(url));
        return;
      }
      String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
      if (os.contains("win")) {
        new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start();
      } else if (os.contains("mac")) {
        new ProcessBuilder("open", url).start();
      } else {
        new ProcessBuilder("xdg-open", url).start();
      }
    } catch (Exception ignored) {
    }
  }

  private static JsonObject testResultToJson(TestResult tr) {
    JsonObject t = new JsonObject();
    t.addProperty("testId", tr.testId());
    t.addProperty("verdict", tr.verdict().name());
    t.addProperty("verdictLabel", tr.verdict().displayName());
    t.addProperty("cssClass", tr.verdict().cssClass());
    t.addProperty("executionTimeMs", tr.executionTimeMs());
    t.addProperty("exitCode", tr.exitCode());
    t.add("input", tr.input());
    t.add("expected", tr.expected());
    if (tr.submitted() != null) t.add("submitted", tr.submitted());
    if (tr.diffDetails() != null && !tr.diffDetails().isBlank()) {
      t.addProperty("diffDetails", tr.diffDetails());
    }
    if (tr.errorMessage() != null && !tr.errorMessage().isBlank()) {
      t.addProperty("errorMessage", tr.errorMessage());
    }
    if (tr.clientStdout() != null && !tr.clientStdout().isBlank()) {
      t.addProperty("clientStdout", tr.clientStdout());
    }
    if (tr.clientStderr() != null && !tr.clientStderr().isBlank()) {
      t.addProperty("clientStderr", tr.clientStderr());
    }
    return t;
  }

  private static String protocolGroup(String protocol) {
    if (protocol.startsWith("TCP")) return "TCP";
    if (protocol.startsWith("UDP")) return "UDP";
    if (protocol.startsWith("RMI")) return "RMI";
    return "SOAP";
  }

  private static JsonObject readJsonBody(HttpExchange ex) throws IOException {
    String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8).trim();
    if (body.isEmpty()) return new JsonObject();
    return JsonParser.parseString(body).getAsJsonObject();
  }

  private static String getStr(JsonObject o, String key) {
    if (!o.has(key) || o.get(key).isJsonNull()) return "";
    return o.get(key).getAsString().trim();
  }

  private static int getInt(JsonObject o, String key, int def) {
    Integer v = getOptionalInt(o, key);
    return v != null ? v : def;
  }

  private static Integer getOptionalInt(JsonObject o, String key) {
    if (!o.has(key) || o.get(key).isJsonNull()) return null;
    String s = o.get(key).getAsString().trim();
    if (s.isEmpty()) return null;
    try {
      return Integer.parseInt(s);
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("Trường " + key + " phải là số nguyên hợp lệ.");
    }
  }

  private static String queryParam(URI uri, String name) {
    String q = uri.getRawQuery();
    if (q == null) return null;
    for (String pair : q.split("&")) {
      int idx = pair.indexOf('=');
      if (idx > 0 && pair.substring(0, idx).equals(name)) {
        return java.net.URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
      }
    }
    return null;
  }

  private static void writeSse(OutputStream out, SseEvent ev) throws IOException {
    String payload = "event: " + ev.type + "\ndata: " + GSON.toJson(ev.data) + "\n\n";
    out.write(payload.getBytes(StandardCharsets.UTF_8));
    out.flush();
  }

  private static void sendJson(HttpExchange ex, int status, JsonElement el) throws IOException {
    sendText(ex, status, "application/json; charset=UTF-8", GSON.toJson(el));
  }

  private static void sendError(HttpExchange ex, int status, String message) throws IOException {
    JsonObject obj = new JsonObject();
    obj.addProperty("error", message != null ? message : "Lỗi không xác định");
    sendJson(ex, status, obj);
  }

  private static void sendText(HttpExchange ex, int status, String contentType, String body)
      throws IOException {
    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
    ex.getResponseHeaders().set("Content-Type", contentType);
    ex.getResponseHeaders().set("Cache-Control", "no-store");
    ex.sendResponseHeaders(status, bytes.length);
    try (OutputStream out = ex.getResponseBody()) {
      out.write(bytes);
    }
  }

  private record SseEvent(String type, JsonElement data, boolean terminal) {}

  private static final class JudgeJob {
    final String jobId;
    volatile boolean finished = false;
    volatile boolean cancelled = false;
    volatile Thread workerThread;
    private final List<SseEvent> history = new ArrayList<>();
    private final List<BlockingQueue<SseEvent>> subscribers = new CopyOnWriteArrayList<>();

    JudgeJob(String jobId) {
      this.jobId = jobId;
    }

    synchronized void emit(String type, JsonElement data, boolean terminal) {
      SseEvent ev = new SseEvent(type, data, terminal);
      history.add(ev);
      for (BlockingQueue<SseEvent> q : subscribers) {
        q.offer(ev);
      }
    }

    synchronized List<SseEvent> subscribe(BlockingQueue<SseEvent> q) {
      subscribers.add(q);
      return List.copyOf(history);
    }

    void unsubscribe(BlockingQueue<SseEvent> q) {
      subscribers.remove(q);
    }
  }
}
