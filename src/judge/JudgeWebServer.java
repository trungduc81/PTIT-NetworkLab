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
import java.nio.file.attribute.FileTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Localhost-only DB-PTIT-style Web UI server supporting:
 * 1) 1-shot full-batch grading (runs all 20 testcases at once and reports passed/failed counts),
 * 2) Auto-watch on Ctrl+S in NetBeans/IntelliJ (re-runs all testcases automatically on file save),
 * 3) Live sync from IDE Run Configuration / judge.cmd (POST /api/external/event),
 * 4) Optional Live Practice Server mode for stepping/debugging directly from IDE Run.
 */
public final class JudgeWebServer implements AutoCloseable {
  public static final int DEFAULT_UI_PORT = 8765;
  private static final String HOST = "127.0.0.1";
  private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

  private final Path projectRoot;
  private final Path casesDir;
  private final Path reportsDir;
  private final NetworkServerFactory batchFactory;
  private final LivePracticeServerFactory liveFactory;
  private final List<BlockingQueue<SseEvent>> subscribers = new CopyOnWriteArrayList<>();

  private HttpServer httpServer;
  private int boundPort;

  // Current selected exercise & client path
  private volatile String selectedCode = "C89DAB45";
  private volatile String clientPath = "";
  private volatile String clientMainClass = "";
  private volatile boolean watchEnabled = false;

  // Batch 20-case run state
  private final AtomicBoolean batchRunning = new AtomicBoolean(false);
  private final AtomicReference<Thread> batchThread = new AtomicReference<>();
  private volatile JsonObject lastBatchState = new JsonObject();

  // Optional IDE live practice server
  private volatile LivePracticeServer liveServer;

  // Auto-watch worker
  private volatile boolean closed = false;
  private Thread watchThread;

  public JudgeWebServer(
      Path projectRoot,
      NetworkServerFactory batchFactory,
      LivePracticeServerFactory liveFactory) {
    this.projectRoot = projectRoot.toAbsolutePath().normalize();
    this.casesDir = this.projectRoot.resolve("cases");
    this.reportsDir = this.projectRoot.resolve("reports");
    this.batchFactory = batchFactory;
    this.liveFactory = liveFactory;

    JudgeConfig.LocalPreferences prefs =
        JudgeConfig.LocalPreferences.load(this.projectRoot.resolve(JudgeConfig.DEFAULT_LOCAL_CONFIG));
    if (prefs.lastQuestionCode != null && !prefs.lastQuestionCode.isBlank()) {
      this.selectedCode = prefs.lastQuestionCode;
    }
    if (prefs.lastSourcePath != null && !prefs.lastSourcePath.isBlank()) {
      this.clientPath = prefs.lastSourcePath;
    }
    if (prefs.lastMainClass != null && !prefs.lastMainClass.isBlank()) {
      this.clientMainClass = prefs.lastMainClass;
    }
  }

  public static LivePracticeServerFactory loadLiveServerFactory() {
    try {
      Class<?> cls = Class.forName("LabLiveServer");
      try {
        cls.getMethod("setDisplayZone", ZoneId.class).invoke(null, ZoneId.systemDefault());
      } catch (Exception ignored) {
      }
      return (LivePracticeServerFactory) cls.getDeclaredConstructor().newInstance();
    } catch (Exception e) {
      throw new IllegalStateException("Không thể nạp LabLiveServer: " + e.getMessage(), e);
    }
  }

  public static void main(String[] args) throws Exception {
    ZoneId localZone = ZoneId.systemDefault();
    HistoryManager.setReportZone(localZone);
    NetworkServerFactory batchFactory = AutoJudge.loadServerFactory();
    LivePracticeServerFactory liveFactory = loadLiveServerFactory();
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

    JudgeWebServer ui = new JudgeWebServer(Path.of(""), batchFactory, liveFactory);
    ui.start(requestedPort);

    String url = ui.url();
    System.out.println("==================================================");
    System.out.println("       PTIT NETWORK LAB - LOCAL JUDGE UI");
    System.out.println("==================================================");
    System.out.println("Mở trình duyệt tại: " + url);

    if (openBrowser) {
      openInBrowser(url);
    }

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
        HttpServer srv =
            HttpServer.create(new InetSocketAddress(InetAddress.getByName(HOST), p), 32);
        srv.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        registerRoutes(srv);
        srv.start();
        this.httpServer = srv;
        this.boundPort = p;
        startWatchLoop();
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
    closed = true;
    stopBatchInternal();
    stopLiveServerInternal();
    if (watchThread != null) {
      watchThread.interrupt();
    }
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
    srv.createContext("/api/exercises", this::handleExercises);
    srv.createContext("/api/state", this::handleState);
    srv.createContext("/api/events", this::handleEvents);
    srv.createContext("/api/browse", this::handleBrowse);
    srv.createContext("/api/select", this::handleSelect);
    srv.createContext("/api/watch", this::handleWatch);
    srv.createContext("/api/batch/run", this::handleBatchRun);
    srv.createContext("/api/batch/stop", this::handleBatchStop);
    srv.createContext("/api/live/start", this::handleLiveStart);
    srv.createContext("/api/live/stop", this::handleLiveStop);
    srv.createContext("/api/live/select-test", this::handleLiveSelectTest);
    srv.createContext("/api/live/reset", this::handleLiveReset);
    srv.createContext("/api/external/event", this::handleExternalEvent);
    srv.createContext("/api/shutdown", this::handleShutdown);
  }

  private void handleRoot(HttpExchange ex) throws IOException {
    if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
      sendText(ex, 405, "text/plain", "Method Not Allowed");
      return;
    }
    sendText(ex, 200, "text/html; charset=UTF-8", JudgeWebUiPage.html());
  }

  private void handleExercises(HttpExchange ex) throws IOException {
    if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    try {
      TestcaseManager tm = new TestcaseManager(casesDir);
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
    } catch (Exception e) {
      sendError(ex, 500, e.getMessage());
    }
  }

  private void handleState(HttpExchange ex) throws IOException {
    sendJson(ex, 200, buildStateJson());
  }

  private void handleEvents(HttpExchange ex) throws IOException {
    if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    ex.getResponseHeaders().set("Content-Type", "text/event-stream; charset=UTF-8");
    ex.getResponseHeaders().set("Cache-Control", "no-cache");
    ex.getResponseHeaders().set("Connection", "keep-alive");
    ex.sendResponseHeaders(200, 0);

    BlockingQueue<SseEvent> queue = new LinkedBlockingQueue<>();
    subscribers.add(queue);

    try (OutputStream out = ex.getResponseBody()) {
      writeSse(out, new SseEvent("state", buildStateJson()));
      while (!closed && httpServer != null) {
        SseEvent ev = queue.poll(15, TimeUnit.SECONDS);
        if (ev == null) {
          out.write(": ping\n\n".getBytes(StandardCharsets.UTF_8));
          out.flush();
          continue;
        }
        writeSse(out, ev);
      }
    } catch (IOException | InterruptedException ignored) {
      Thread.currentThread().interrupt();
    } finally {
      subscribers.remove(queue);
    }
  }

  private void handleBrowse(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    JsonObject req = readJsonBody(ex);
    String mode = getStr(req, "mode");
    String initial = getStr(req, "initial");
    try {
      String picked = openNativeDialog(mode.isEmpty() ? "file" : mode, initial);
      JsonObject resp = new JsonObject();
      if (picked != null) {
        resp.addProperty("path", picked);
        resp.addProperty("cancelled", false);
      } else {
        resp.addProperty("cancelled", true);
      }
      sendJson(ex, 200, resp);
    } catch (Exception e) {
      sendError(ex, 500, "Không mở được hộp thoại chọn file: " + e.getMessage());
    }
  }

  private void handleSelect(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    JsonObject req = readJsonBody(ex);
    String code = getStr(req, "questionCode");
    if (!code.isEmpty()) {
      this.selectedCode = code;
    }
    if (req.has("clientPath")) {
      this.clientPath = getStr(req, "clientPath");
    }
    if (req.has("mainClass")) {
      this.clientMainClass = getStr(req, "mainClass");
    }
    savePrefs();
    broadcastState();
    sendJson(ex, 200, buildStateJson());
  }

  private void handleWatch(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    JsonObject req = readJsonBody(ex);
    this.watchEnabled = req.has("enabled") && req.get("enabled").getAsBoolean();
    if (req.has("questionCode") && !getStr(req, "questionCode").isEmpty()) {
      this.selectedCode = getStr(req, "questionCode");
    }
    if (req.has("clientPath")) {
      this.clientPath = getStr(req, "clientPath");
    }
    if (req.has("mainClass")) {
      this.clientMainClass = getStr(req, "mainClass");
    }
    savePrefs();
    broadcastState();
    sendJson(ex, 200, buildStateJson());
  }

  private void handleBatchRun(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    try {
      JsonObject req = readJsonBody(ex);
      String code = getStr(req, "questionCode");
      String path = getStr(req, "clientPath");
      String mainClass = getStr(req, "mainClass");
      Integer portOverride = getOptionalInt(req, "portOverride");
      boolean noReport = req.has("noReport") && req.get("noReport").getAsBoolean();

      if (code.isEmpty()) code = this.selectedCode;
      if (path.isEmpty()) path = this.clientPath;
      if (code.isEmpty()) throw new IllegalArgumentException("Vui lòng chọn bài tập.");
      if (path.isEmpty()) throw new IllegalArgumentException("Vui lòng chọn file Client.java (hoặc thư mục build\\classes).");

      this.selectedCode = code;
      this.clientPath = path;
      this.clientMainClass = mainClass;
      savePrefs();

      startBatchJob(code, path, mainClass, portOverride, noReport);
      sendJson(ex, 200, buildStateJson());
    } catch (Exception e) {
      sendError(ex, 400, e.getMessage());
    }
  }

  private void handleBatchStop(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    stopBatchInternal();
    broadcastState();
    sendJson(ex, 200, buildStateJson());
  }

  private synchronized void handleLiveStart(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    try {
      stopBatchInternal();
      JsonObject req = readJsonBody(ex);
      String code = getStr(req, "questionCode");
      if (code.isEmpty()) code = this.selectedCode;
      Integer portOverride = getOptionalInt(req, "portOverride");

      TestcaseManager tm = new TestcaseManager(casesDir);
      TestcaseManager.ExerciseSpec exercise = tm.loadExercise(code);
      this.selectedCode = exercise.code();

      stopLiveServerInternal();
      LivePracticeServer srv =
          liveFactory.create(
              exercise,
              portOverride,
              true,
              new LivePracticeServer.EventSink() {
                @Override
                public void onSubmission(LivePracticeServer.LiveSubmission submission) {
                  broadcastState();
                }

                @Override
                public void onStateChanged() {
                  broadcastState();
                }
              });
      srv.start();
      this.liveServer = srv;
      broadcastState();
      sendJson(ex, 200, buildStateJson());
    } catch (Exception e) {
      sendError(ex, 400, e.getMessage());
    }
  }

  private synchronized void handleLiveStop(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    stopLiveServerInternal();
    broadcastState();
    sendJson(ex, 200, buildStateJson());
  }

  private void handleLiveSelectTest(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    LivePracticeServer srv = this.liveServer;
    if (srv == null) {
      sendError(ex, 400, "Server lắng nghe IDE chưa bật.");
      return;
    }
    JsonObject req = readJsonBody(ex);
    Integer idx = getOptionalInt(req, "testIndex");
    if (idx != null) srv.selectTest(idx);
    sendJson(ex, 200, buildStateJson());
  }

  private void handleLiveReset(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    LivePracticeServer srv = this.liveServer;
    if (srv != null) srv.resetProgress();
    sendJson(ex, 200, buildStateJson());
  }

  /**
   * Receives live progress events pushed from judge.cmd (e.g. triggered from NetBeans/IntelliJ
   * Run Configuration) so the IDE terminal AND Web UI display all 20 testcases simultaneously!
   */
  private synchronized void handleExternalEvent(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    try {
      JsonObject req = readJsonBody(ex);
      String type = getStr(req, "type");
      JsonObject data = req.has("data") && req.get("data").isJsonObject()
          ? req.getAsJsonObject("data") : new JsonObject();

      switch (type) {
        case "start" -> {
          String code = getStr(data, "questionCode");
          if (!code.isEmpty()) this.selectedCode = code;
          JsonObject st = new JsonObject();
          st.addProperty("source", "IDE");
          st.addProperty("running", true);
          st.addProperty("questionCode", code);
          st.addProperty("task", getStr(data, "task"));
          st.addProperty("protocol", getStr(data, "protocol"));
          st.addProperty("protocolDisplayName", getStr(data, "protocolDisplayName"));
          st.addProperty("serverEndpoint", getStr(data, "serverEndpoint"));
          st.addProperty("clientLabel", getStr(data, "clientLabel"));
          st.addProperty("totalTests", data.has("totalTests") ? data.get("totalTests").getAsInt() : 0);
          st.addProperty("passed", 0);
          st.addProperty("failed", 0);
          st.addProperty("score", 0.0);
          st.addProperty("finalVerdict", "RUNNING");
          st.add("tests", new JsonArray());
          this.lastBatchState = st;
        }
        case "compile" -> {
          JsonObject st = this.lastBatchState.deepCopy();
          boolean ok = data.has("success") && data.get("success").getAsBoolean();
          st.addProperty("compileSuccess", ok);
          st.addProperty("compileDiagnostics", getStr(data, "diagnostics"));
          if (!ok) {
            st.addProperty("running", false);
            st.addProperty("finalVerdict", "COMPILATION ERROR");
          }
          this.lastBatchState = st;
        }
        case "server_error" -> {
          JsonObject st = this.lastBatchState.deepCopy();
          st.addProperty("running", false);
          st.addProperty("systemError", getStr(data, "message"));
          st.addProperty("finalVerdict", "INTERNAL ERROR");
          this.lastBatchState = st;
        }
        case "test" -> {
          JsonObject st = this.lastBatchState.deepCopy();
          JsonArray tests = st.has("tests") ? st.getAsJsonArray("tests") : new JsonArray();
          tests.add(data);
          st.add("tests", tests);
          recomputeBatchCounts(st);
          this.lastBatchState = st;
        }
        case "done" -> {
          JsonObject st = this.lastBatchState.deepCopy();
          st.addProperty("running", false);
          if (data.has("finalVerdict")) st.addProperty("finalVerdict", data.get("finalVerdict").getAsString());
          if (data.has("totalRuntimeMs")) st.addProperty("totalRuntimeMs", data.get("totalRuntimeMs").getAsLong());
          recomputeBatchCounts(st);
          this.lastBatchState = st;
        }
        default -> {
          // ignore
        }
      }
      broadcastState();
      JsonObject okResp = new JsonObject();
      okResp.addProperty("ok", true);
      sendJson(ex, 200, okResp);
    } catch (Exception e) {
      sendError(ex, 400, e.getMessage());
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
                Thread.sleep(150);
              } catch (InterruptedException ignored) {
              }
              close();
            });
  }

  private synchronized void startBatchJob(
      String code, String pathStr, String mainClass, Integer portOverride, boolean noReport) {
    if (!batchRunning.compareAndSet(false, true)) {
      throw new IllegalStateException("Đang chấm bài, vui lòng chờ hoặc nhấn Dừng.");
    }
    stopLiveServerInternal();

    Path p = Path.of(pathStr);
    JudgeConfig cfg = new JudgeConfig();
    cfg.projectRoot = projectRoot;
    cfg.casesDir = casesDir;
    cfg.reportsDir = reportsDir;
    cfg.questionCode = code;
    cfg.noColor = true;
    cfg.noReport = noReport;
    cfg.portOverride = portOverride;
    if (Files.isDirectory(p)) {
      cfg.classpath = p.toAbsolutePath().toString();
      cfg.mainClass = mainClass;
    } else {
      cfg.sourceFile = p;
      if (mainClass != null && !mainClass.isBlank()) cfg.mainClass = mainClass;
    }

    Thread worker =
        Thread.ofVirtual()
            .name("web-batch-judge-" + code)
            .start(
                () -> {
                  try {
                    runBatchInternal(cfg);
                  } finally {
                    batchRunning.set(false);
                    batchThread.set(null);
                    broadcastState();
                  }
                });
    batchThread.set(worker);
  }

  private void runBatchInternal(JudgeConfig cfg) {
    try {
      JudgeController controller = new JudgeController(batchFactory);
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
                  JsonObject st = new JsonObject();
                  st.addProperty("source", "UI");
                  st.addProperty("running", true);
                  st.addProperty("questionCode", exercise.code());
                  st.addProperty("task", exercise.task());
                  st.addProperty("protocol", exercise.protocol());
                  st.addProperty("protocolDisplayName", exercise.protocolDisplayName());
                  st.addProperty("serverEndpoint", serverEndpoint);
                  st.addProperty("clientLabel", clientLabel);
                  st.addProperty("totalTests", selectedTests);
                  st.addProperty("passed", 0);
                  st.addProperty("failed", 0);
                  st.addProperty("score", 0.0);
                  st.addProperty("finalVerdict", "RUNNING");
                  st.add("tests", new JsonArray());
                  lastBatchState = st;
                  broadcastState();
                }

                @Override
                public void onCompileDone(
                    String clientLabel,
                    boolean success,
                    boolean precompiled,
                    long compileTimeMs,
                    String diagnostics) {
                  JsonObject st = lastBatchState.deepCopy();
                  st.addProperty("compileSuccess", success);
                  st.addProperty("compileTimeMs", compileTimeMs);
                  st.addProperty("compileDiagnostics", diagnostics);
                  if (!success) {
                    st.addProperty("running", false);
                    st.addProperty("finalVerdict", "COMPILATION ERROR");
                  }
                  lastBatchState = st;
                  broadcastState();
                }

                @Override
                public void onServerError(String message) {
                  JsonObject st = lastBatchState.deepCopy();
                  st.addProperty("running", false);
                  st.addProperty("systemError", message);
                  st.addProperty("finalVerdict", "INTERNAL ERROR");
                  lastBatchState = st;
                  broadcastState();
                }

                @Override
                public void onTestDone(TestResult tr) {
                  JsonObject st = lastBatchState.deepCopy();
                  JsonArray tests = st.has("tests") ? st.getAsJsonArray("tests") : new JsonArray();
                  tests.add(testResultToJson(tr));
                  st.add("tests", tests);
                  recomputeBatchCounts(st);
                  lastBatchState = st;
                  broadcastState();
                }
              });

      if (!Thread.currentThread().isInterrupted() && !cfg.noReport && result.systemError() == null) {
        new HistoryManager(reportsDir).saveReport(result);
      }

      JsonObject st = lastBatchState.deepCopy();
      st.addProperty("running", false);
      st.addProperty("totalRuntimeMs", result.totalRuntimeMs());
      st.addProperty("finalVerdict", Thread.currentThread().isInterrupted() ? "STOPPED" : result.finalVerdictLabel());
      recomputeBatchCounts(st);
      lastBatchState = st;
      broadcastState();
    } catch (Exception e) {
      JsonObject st = lastBatchState.deepCopy();
      st.addProperty("running", false);
      st.addProperty("systemError", e.getMessage() != null ? e.getMessage() : e.toString());
      st.addProperty("finalVerdict", "ERROR");
      lastBatchState = st;
      broadcastState();
    }
  }

  private void startWatchLoop() {
    this.watchThread =
        Thread.ofVirtual()
            .name("judge-file-watcher")
            .start(
                () -> {
                  String trackedPath = "";
                  FileTime lastTime = null;
                  while (!closed) {
                    try {
                      Thread.sleep(500);
                      if (!watchEnabled || batchRunning.get()) continue;
                      String curPath = clientPath;
                      if (curPath == null || curPath.isBlank()) continue;
                      Path p = Path.of(curPath);
                      if (!Files.isRegularFile(p)) continue;

                      FileTime mtime = Files.getLastModifiedTime(p);
                      if (!curPath.equals(trackedPath)) {
                        trackedPath = curPath;
                        lastTime = mtime;
                        continue;
                      }
                      if (lastTime != null && mtime.compareTo(lastTime) > 0) {
                        lastTime = mtime;
                        Thread.sleep(250); // debounce IDE save
                        if (watchEnabled && !batchRunning.get() && selectedCode != null && !selectedCode.isBlank()) {
                          try {
                            startBatchJob(selectedCode, curPath, clientMainClass, null, false);
                          } catch (Exception ignored) {
                          }
                        }
                      }
                    } catch (InterruptedException e) {
                      break;
                    } catch (Exception ignored) {
                    }
                  }
                });
  }

  private void stopBatchInternal() {
    Thread t = batchThread.get();
    if (t != null) {
      ClientRunner.destroyAllActiveProcesses();
      t.interrupt();
    }
  }

  private synchronized void stopLiveServerInternal() {
    LivePracticeServer srv = this.liveServer;
    this.liveServer = null;
    if (srv != null) {
      srv.close();
    }
  }

  private void savePrefs() {
    Path prefPath = projectRoot.resolve(JudgeConfig.DEFAULT_LOCAL_CONFIG);
    JudgeConfig.LocalPreferences prefs = JudgeConfig.LocalPreferences.load(prefPath);
    prefs.lastQuestionCode = selectedCode;
    prefs.lastSourcePath = clientPath;
    prefs.lastMainClass = clientMainClass;
    prefs.save(prefPath);
  }

  private JsonObject buildStateJson() {
    JsonObject root = new JsonObject();
    root.addProperty("javaVersion", "Java " + Runtime.version().feature());
    root.addProperty("selectedCode", selectedCode != null ? selectedCode : "");
    root.addProperty("clientPath", clientPath != null ? clientPath : "");
    root.addProperty("mainClass", clientMainClass != null ? clientMainClass : "");
    root.addProperty("watchEnabled", watchEnabled);
    root.addProperty("batchRunning", batchRunning.get());

    // Current selected exercise metadata
    if (selectedCode != null && !selectedCode.isBlank()) {
      try {
        TestcaseManager.ExerciseSpec ex = new TestcaseManager(casesDir).loadExercise(selectedCode);
        JsonObject exObj = new JsonObject();
        exObj.addProperty("code", ex.code());
        exObj.addProperty("task", ex.task());
        exObj.addProperty("protocol", ex.protocol());
        exObj.addProperty("protocolDisplayName", ex.protocolDisplayName());
        exObj.addProperty("defaultPort", ex.defaultPort());
        exObj.addProperty("testCount", ex.tests().size());
        root.add("exercise", exObj);
      } catch (Exception ignored) {
      }
    }

    root.add("batch", lastBatchState);

    LivePracticeServer srv = this.liveServer;
    JsonObject liveObj = new JsonObject();
    if (srv != null) {
      TestcaseManager.ExerciseSpec ex = srv.exercise();
      int total = ex.tests().size();
      int cur = srv.currentTestIndex();
      int passed = 0;
      int failed = 0;
      JsonObject statuses = new JsonObject();
      for (Map.Entry<Integer, Verdict> e : srv.testStatuses().entrySet()) {
        statuses.addProperty(String.valueOf(e.getKey()), e.getValue().name());
        if (e.getValue() == Verdict.AC) passed++;
        else failed++;
      }
      liveObj.addProperty("running", true);
      liveObj.addProperty("questionCode", ex.code());
      liveObj.addProperty("endpoint", srv.endpointDescription());
      liveObj.addProperty("port", srv.getPort());
      liveObj.addProperty("currentTestIndex", cur);
      liveObj.addProperty("totalTests", total);
      liveObj.addProperty("passed", passed);
      liveObj.addProperty("failed", failed);
      liveObj.add("statuses", statuses);
      JsonArray subs = new JsonArray();
      for (LivePracticeServer.LiveSubmission s : srv.submissions()) {
        subs.add(liveSubmissionToJson(s));
      }
      liveObj.add("submissions", subs);
    } else {
      liveObj.addProperty("running", false);
    }
    root.add("live", liveObj);
    return root;
  }

  private static void recomputeBatchCounts(JsonObject st) {
    JsonArray tests = st.has("tests") ? st.getAsJsonArray("tests") : new JsonArray();
    int ac = 0;
    int fail = 0;
    for (JsonElement el : tests) {
      String v = el.getAsJsonObject().get("verdict").getAsString();
      if ("AC".equals(v)) ac++;
      else fail++;
    }
    int total = st.has("totalTests") ? st.get("totalTests").getAsInt() : tests.size();
    st.addProperty("passed", ac);
    st.addProperty("failed", fail);
    st.addProperty("score", total > 0 ? Math.round((ac * 10000.0) / total) / 100.0 : 0.0);
  }

  public static JsonObject testResultToJson(TestResult tr) {
    JsonObject t = new JsonObject();
    t.addProperty("testId", tr.testId());
    t.addProperty("verdict", tr.verdict().name());
    t.addProperty("verdictLabel", tr.verdict().displayName());
    t.addProperty("cssClass", tr.verdict().cssClass());
    t.addProperty("executionTimeMs", tr.executionTimeMs());
    if (tr.input() != null) t.add("input", tr.input());
    if (tr.expected() != null) t.add("expected", tr.expected());
    if (tr.submitted() != null) t.add("submitted", tr.submitted());
    if (tr.diffDetails() != null && !tr.diffDetails().isBlank()) t.addProperty("diffDetails", tr.diffDetails());
    if (tr.errorMessage() != null && !tr.errorMessage().isBlank()) t.addProperty("errorMessage", tr.errorMessage());
    if (tr.clientStdout() != null && !tr.clientStdout().isBlank()) t.addProperty("clientStdout", tr.clientStdout());
    if (tr.clientStderr() != null && !tr.clientStderr().isBlank()) t.addProperty("clientStderr", tr.clientStderr());
    return t;
  }

  private static JsonObject liveSubmissionToJson(LivePracticeServer.LiveSubmission s) {
    JsonObject o = new JsonObject();
    o.addProperty("id", s.id());
    o.addProperty("timestamp", s.timestamp());
    o.addProperty("questionCode", s.questionCode());
    o.addProperty("testId", s.testId());
    o.addProperty("totalTests", s.totalTests());
    o.addProperty("studentCode", s.studentCode());
    o.addProperty("verdict", s.verdict().name());
    o.addProperty("verdictLabel", s.verdict().displayName());
    o.addProperty("cssClass", s.verdict().cssClass());
    o.addProperty("executionTimeMs", s.durationMs());
    if (s.input() != null) o.add("input", s.input());
    if (s.expected() != null) o.add("expected", s.expected());
    if (s.submitted() != null) o.add("submitted", s.submitted());
    if (s.diffDetails() != null && !s.diffDetails().isBlank()) o.addProperty("diffDetails", s.diffDetails());
    if (s.errorMessage() != null && !s.errorMessage().isBlank()) o.addProperty("errorMessage", s.errorMessage());
    return o;
  }

  private void broadcastState() {
    SseEvent ev = new SseEvent("state", buildStateJson());
    for (BlockingQueue<SseEvent> q : subscribers) {
      q.offer(ev);
    }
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
              fc.setDialogTitle("Chọn thư mục build/classes hoặc target/classes");
              fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
              fc.setAcceptAllFileFilterUsed(false);
            } else {
              fc.setDialogTitle("Chọn file Client.java");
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

  private static Integer getOptionalInt(JsonObject o, String key) {
    if (!o.has(key) || o.get(key).isJsonNull()) return null;
    String s = o.get(key).getAsString().trim();
    if (s.isEmpty()) return null;
    return Integer.parseInt(s);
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

  private record SseEvent(String type, JsonElement data) {}
}
