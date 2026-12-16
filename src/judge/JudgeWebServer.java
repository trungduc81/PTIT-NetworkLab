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
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Localhost-only Web UI server (DB-PTIT style) for PTIT NetworkLab. Keeps the selected exercise's
 * real network server running so students simply press Run in NetBeans/IntelliJ and watch live
 * testcase pass/fail progress, results, and error diagnostics appear instantly on the Web UI.
 */
public final class JudgeWebServer implements AutoCloseable {
  public static final int DEFAULT_UI_PORT = 8765;
  private static final String HOST = "127.0.0.1";
  private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

  private final Path casesDir;
  private final LivePracticeServerFactory liveFactory;
  private final List<BlockingQueue<SseEvent>> subscribers = new CopyOnWriteArrayList<>();

  private HttpServer httpServer;
  private int boundPort;
  private volatile LivePracticeServer activeServer;

  public JudgeWebServer(Path projectRoot, LivePracticeServerFactory liveFactory) {
    this.casesDir = projectRoot.toAbsolutePath().normalize().resolve("cases");
    this.liveFactory = liveFactory;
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
    LivePracticeServerFactory factory = loadLiveServerFactory();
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

    JudgeWebServer ui = new JudgeWebServer(Path.of(""), factory);
    ui.start(requestedPort);

    String url = ui.url();
    System.out.println("==================================================");
    System.out.println("       PTIT NETWORK LAB - LOCAL SERVER UI");
    System.out.println("==================================================");
    System.out.println("Mở trình duyệt tại: " + url);
    System.out.println("Chỉ cần bật bài trên web rồi bấm Run trong NetBeans / IntelliJ!");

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
    stopActiveServerInternal();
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
    srv.createContext("/api/server/start", this::handleServerStart);
    srv.createContext("/api/server/stop", this::handleServerStop);
    srv.createContext("/api/server/select-test", this::handleSelectTest);
    srv.createContext("/api/server/auto-advance", this::handleAutoAdvance);
    srv.createContext("/api/server/reset", this::handleReset);
    srv.createContext("/api/submissions/clear", this::handleClearSubmissions);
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
      while (httpServer != null) {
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

  private synchronized void handleServerStart(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    try {
      JsonObject req = readJsonBody(ex);
      String code = getStr(req, "questionCode");
      Integer portOverride = getOptionalInt(req, "portOverride");
      boolean autoAdvance = !req.has("autoAdvance") || req.get("autoAdvance").getAsBoolean();

      TestcaseManager tm = new TestcaseManager(casesDir);
      TestcaseManager.ExerciseSpec exercise = tm.loadExercise(code);

      stopActiveServerInternal();

      LivePracticeServer srv =
          liveFactory.create(
              exercise,
              portOverride,
              autoAdvance,
              new LivePracticeServer.EventSink() {
                @Override
                public void onSubmission(LivePracticeServer.LiveSubmission submission) {
                  broadcast("submission", submissionToJson(submission));
                }

                @Override
                public void onStateChanged() {
                  broadcast("state", buildStateJson());
                }
              });
      srv.start();
      this.activeServer = srv;

      JsonObject state = buildStateJson();
      broadcast("state", state);
      sendJson(ex, 200, state);
    } catch (Exception e) {
      sendError(ex, 400, e.getMessage());
    }
  }

  private synchronized void handleServerStop(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    stopActiveServerInternal();
    JsonObject state = buildStateJson();
    broadcast("state", state);
    sendJson(ex, 200, state);
  }

  private void handleSelectTest(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    LivePracticeServer srv = activeServer;
    if (srv == null) {
      sendError(ex, 400, "Chưa bật server cho bài nào.");
      return;
    }
    JsonObject req = readJsonBody(ex);
    Integer idx = getOptionalInt(req, "testIndex");
    if (idx == null || idx < 1 || idx > srv.exercise().tests().size()) {
      sendError(ex, 400, "Số testcase không hợp lệ.");
      return;
    }
    srv.selectTest(idx);
    sendJson(ex, 200, buildStateJson());
  }

  private void handleAutoAdvance(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    LivePracticeServer srv = activeServer;
    if (srv == null) {
      sendError(ex, 400, "Chưa bật server cho bài nào.");
      return;
    }
    JsonObject req = readJsonBody(ex);
    boolean auto = !req.has("autoAdvance") || req.get("autoAdvance").getAsBoolean();
    srv.setAutoAdvance(auto);
    sendJson(ex, 200, buildStateJson());
  }

  private void handleReset(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    LivePracticeServer srv = activeServer;
    if (srv == null) {
      sendError(ex, 400, "Chưa bật server cho bài nào.");
      return;
    }
    srv.resetProgress();
    sendJson(ex, 200, buildStateJson());
  }

  private void handleClearSubmissions(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    LivePracticeServer srv = activeServer;
    if (srv != null) {
      srv.clearSubmissions();
    }
    sendJson(ex, 200, buildStateJson());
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
                Thread.sleep(180);
              } catch (InterruptedException ignored) {
              }
              close();
            });
  }

  private synchronized void stopActiveServerInternal() {
    LivePracticeServer srv = this.activeServer;
    this.activeServer = null;
    if (srv != null) {
      srv.close();
    }
  }

  private JsonObject buildStateJson() {
    JsonObject obj = new JsonObject();
    obj.addProperty("javaVersion", "Java " + Runtime.version().feature());
    LivePracticeServer srv = this.activeServer;
    if (srv == null) {
      obj.addProperty("running", false);
      return obj;
    }

    TestcaseManager.ExerciseSpec ex = srv.exercise();
    int total = ex.tests().size();
    int cur = srv.currentTestIndex();
    Map<Integer, Verdict> statuses = srv.testStatuses();

    int passed = 0;
    JsonObject stObj = new JsonObject();
    for (Map.Entry<Integer, Verdict> e : statuses.entrySet()) {
      stObj.addProperty(String.valueOf(e.getKey()), e.getValue().name());
      if (e.getValue() == Verdict.AC) passed++;
    }

    obj.addProperty("running", true);
    obj.addProperty("questionCode", ex.code());
    obj.addProperty("task", ex.task());
    obj.addProperty("protocol", ex.protocol());
    obj.addProperty("protocolDisplayName", ex.protocolDisplayName());
    obj.addProperty("group", protocolGroup(ex.protocol()));
    obj.addProperty("port", srv.getPort());
    obj.addProperty("defaultPort", ex.defaultPort());
    obj.addProperty("endpoint", srv.endpointDescription());
    obj.addProperty("currentTestIndex", cur);
    obj.addProperty("totalTests", total);
    obj.addProperty("passedCount", passed);
    obj.addProperty("autoAdvance", srv.isAutoAdvance());
    obj.add("statuses", stObj);

    if (cur >= 1 && cur <= total) {
      TestcaseManager.TestcaseSpec spec = ex.tests().get(cur - 1);
      JsonObject sample = new JsonObject();
      sample.add("input", spec.input());
      sample.add("expected", spec.expected());
      obj.add("currentTest", sample);
    }

    JsonArray subs = new JsonArray();
    for (LivePracticeServer.LiveSubmission s : srv.submissions()) {
      subs.add(submissionToJson(s));
    }
    obj.add("submissions", subs);
    return obj;
  }

  private static JsonObject submissionToJson(LivePracticeServer.LiveSubmission s) {
    JsonObject o = new JsonObject();
    o.addProperty("id", s.id());
    o.addProperty("timestamp", s.timestamp());
    o.addProperty("questionCode", s.questionCode());
    o.addProperty("task", s.task());
    o.addProperty("testId", s.testId());
    o.addProperty("totalTests", s.totalTests());
    o.addProperty("studentCode", s.studentCode());
    o.addProperty("verdict", s.verdict().name());
    o.addProperty("verdictLabel", s.verdict().displayName());
    o.addProperty("cssClass", s.verdict().cssClass());
    o.addProperty("durationMs", s.durationMs());
    if (s.input() != null) o.add("input", s.input());
    if (s.expected() != null) o.add("expected", s.expected());
    if (s.submitted() != null) o.add("submitted", s.submitted());
    if (s.diffDetails() != null && !s.diffDetails().isBlank()) {
      o.addProperty("diffDetails", s.diffDetails());
    }
    if (s.errorMessage() != null && !s.errorMessage().isBlank()) {
      o.addProperty("errorMessage", s.errorMessage());
    }
    return o;
  }

  private void broadcast(String eventType, JsonElement data) {
    SseEvent ev = new SseEvent(eventType, data);
    for (BlockingQueue<SseEvent> q : subscribers) {
      q.offer(ev);
    }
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
