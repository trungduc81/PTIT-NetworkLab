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
import java.util.TimeZone;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Pure zero-config DB-PTIT-style Web UI server.
 * No file selection on server — student simply picks an exercise on the Web UI and presses Run
 * ONCE in NetBeans/IntelliJ. The server grades test #1 live, automatically replays tests #2..#N,
 * and broadcasts the full Passed/Failed scoreboard and error details via SSE.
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
      return (LivePracticeServerFactory) cls.getDeclaredConstructor().newInstance();
    } catch (Exception e) {
      throw new IllegalStateException("Không thể nạp LabLiveServer: " + e.getMessage(), e);
    }
  }

  public static void main(String[] args) throws Exception {
    HistoryManager.setReportZone(ZoneId.systemDefault());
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

    // Cleanly stop any previous JudgeWebServer instance so double-clicking judge-ui.cmd
    // never leaves stale background instances holding ports 806..2221.
    shutdownPreviousInstances(requestedPort);

    JudgeWebServer ui = new JudgeWebServer(Path.of(""), factory);
    ui.start(requestedPort);

    String url = ui.url();
    System.out.println("==================================================");
    System.out.println("       PTIT NETWORK LAB - LOCAL SERVER UI");
    System.out.println("==================================================");
    System.out.println("Mở trình duyệt tại: " + url);
    System.out.println("Chọn bài trên web -> bấm Run 1 lần trong NetBeans/IntelliJ -> chấm đủ 20 ca!");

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
    srv.createContext("/api/server/reset", this::handleServerReset);
    srv.createContext("/api/server/stop-run", this::handleStopRun);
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
        o.addProperty("section", s.section());
        o.addProperty("questionNumber", s.questionNumber());
        o.addProperty("group", protocolGroup(s.protocol()));
        o.addProperty("defaultPort", TestcaseManager.resolveDefaultPort(s.protocol()));
        o.addProperty("task", s.task());
        o.addProperty("testCount", s.testCount());
        o.addProperty("hasStatement", s.hasStatement());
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

      TestcaseManager tm = new TestcaseManager(casesDir);
      TestcaseManager.ExerciseSpec exercise = tm.loadExercise(code);

      stopActiveServerInternal();
      LivePracticeServer srv =
          liveFactory.create(exercise, portOverride, snapshot -> broadcastState());
      srv.start();
      this.activeServer = srv;

      JsonObject st = buildStateJson();
      broadcastState();
      sendJson(ex, 200, st);
    } catch (java.net.BindException be) {
      sendError(
          ex,
          400,
          "Cổng đang bị tiến trình khác sử dụng ("
              + be.getMessage()
              + "). Hãy tắt server cũ (run.cmd) hoặc nhập cổng khác ở ô Đổi cổng (VD: 2206).");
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
    JsonObject st = buildStateJson();
    broadcastState();
    sendJson(ex, 200, st);
  }

  private void handleServerReset(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    LivePracticeServer srv = this.activeServer;
    if (srv != null) srv.resetResults();
    sendJson(ex, 200, buildStateJson());
  }

  private void handleStopRun(HttpExchange ex) throws IOException {
    if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
      sendError(ex, 405, "Method Not Allowed");
      return;
    }
    LivePracticeServer srv = this.activeServer;
    if (srv != null) srv.stopActiveReplay();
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
                Thread.sleep(150);
              } catch (InterruptedException ignored) {
              }
              close();
            });
  }

  private synchronized void stopActiveServerInternal() {
    LivePracticeServer srv = this.activeServer;
    this.activeServer = null;
    if (srv != null) srv.close();
  }

  private JsonObject buildStateJson() {
    JsonObject root = new JsonObject();
    root.addProperty("javaVersion", "Java " + Runtime.version().feature());
    LivePracticeServer srv = this.activeServer;
    if (srv == null) {
      root.addProperty("serverOnline", false);
      return root;
    }
    LivePracticeServer.RunSnapshot snap = srv.snapshot();
    root.addProperty("serverOnline", true);
    root.addProperty("status", snap.status());
    root.addProperty("questionCode", snap.questionCode());
    root.addProperty("section", snap.section());
    root.addProperty("task", snap.task());
    root.addProperty("statement", snap.statement());
    root.addProperty("protocol", snap.protocol());
    root.addProperty("protocolDisplayName", snap.protocolDisplayName());
    root.addProperty("endpoint", snap.endpoint());
    root.addProperty("port", snap.port());
    root.addProperty("defaultPort", snap.defaultPort());
    root.addProperty("clientLabel", snap.clientLabel());
    root.addProperty("studentCode", snap.studentCode());
    root.addProperty("totalTests", snap.totalTests());
    root.addProperty("completedTests", snap.completedTests());
    root.addProperty("passedCount", snap.passedCount());
    root.addProperty("failedCount", snap.failedCount());
    root.addProperty("score", snap.score());
    root.addProperty("finalVerdict", snap.finalVerdict());
    root.addProperty("totalRuntimeMs", snap.totalRuntimeMs());
    root.addProperty("infoNotice", snap.infoNotice());

    JsonArray arr = new JsonArray();
    for (TestResult tr : snap.results()) {
      arr.add(testResultToJson(tr));
    }
    root.add("results", arr);
    return root;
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

  private void broadcastState() {
    SseEvent ev = new SseEvent("state", buildStateJson());
    for (BlockingQueue<SseEvent> q : subscribers) {
      q.offer(ev);
    }
  }

  private static void shutdownPreviousInstances(int basePort) {
    var client =
        java.net.http.HttpClient.newBuilder()
            .connectTimeout(java.time.Duration.ofMillis(120))
            .build();
    boolean stoppedAny = false;
    for (int p = basePort; p < basePort + 10; p++) {
      try {
        var req =
            java.net.http.HttpRequest.newBuilder(
                    URI.create("http://" + HOST + ":" + p + "/api/shutdown"))
                .timeout(java.time.Duration.ofMillis(250))
                .POST(java.net.http.HttpRequest.BodyPublishers.noBody())
                .build();
        var resp = client.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() == 200 && resp.body().contains("shutting_down")) {
          stoppedAny = true;
        }
      } catch (Exception ignored) {
      }
    }
    if (stoppedAny) {
      try {
        Thread.sleep(350);
      } catch (InterruptedException ignored) {
        Thread.currentThread().interrupt();
      }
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
