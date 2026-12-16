package judge;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class HistoryManager {
  private static volatile ZoneId reportZone = ZoneId.systemDefault();

  public static void setReportZone(ZoneId zone) {
    if (zone != null) {
      reportZone = zone;
    }
  }

  private static String formatRunTimestamp(java.time.Instant instant) {
    return DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")
        .withZone(reportZone)
        .format(instant);
  }
  private static final Gson GSON =
      new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

  public record HistoryEntry(
      String questionCode,
      String runId,
      String protocol,
      int passed,
      int total,
      double score,
      String finalVerdict,
      Path reportDir) {}

  private final Path reportsRoot;

  public HistoryManager(Path reportsRoot) {
    this.reportsRoot = reportsRoot;
  }

  public Path saveReport(JudgeResult result) throws IOException {
    Path questionDir = reportsRoot.resolve(result.questionCode());
    Files.createDirectories(questionDir);

    String baseName = formatRunTimestamp(result.startedAt());
    Path runDir = createUniqueRunDirectory(questionDir, baseName);

    String summaryJson = toSummaryJson(result);
    Files.writeString(runDir.resolve("summary.json"), summaryJson, StandardCharsets.UTF_8);

    String detailsTxt = ConsoleReporter.buildPlainTextDetails(result);
    Files.writeString(runDir.resolve("details.txt"), detailsTxt, StandardCharsets.UTF_8);

    String html = HtmlReporter.generate(result);
    Files.writeString(runDir.resolve("report.html"), html, StandardCharsets.UTF_8);

    return runDir;
  }

  public List<Integer> loadLastFailedTestIds(String questionCode) throws IOException {
    Path questionDir = reportsRoot.resolve(questionCode);
    if (!Files.isDirectory(questionDir)) return null;

    List<Path> runDirs;
    try (var stream = Files.list(questionDir)) {
      runDirs =
          stream
              .filter(Files::isDirectory)
              .filter(d -> Files.isRegularFile(d.resolve("summary.json")))
              .sorted(Comparator.comparing((Path p) -> p.getFileName().toString()).reversed())
              .toList();
    }
    for (Path dir : runDirs) {
      JsonObject obj =
          JsonParser.parseString(
                  Files.readString(dir.resolve("summary.json"), StandardCharsets.UTF_8))
              .getAsJsonObject();
      if (!obj.has("tests") || obj.getAsJsonArray("tests").isEmpty()) {
        continue;
      }
      List<Integer> failed = new ArrayList<>();
      for (var el : obj.getAsJsonArray("tests")) {
        JsonObject t = el.getAsJsonObject();
        String v = t.get("verdict").getAsString();
        if (!"AC".equals(v)) {
          failed.add(t.get("testId").getAsInt());
        }
      }
      return failed;
    }
    return null;
  }

  public List<HistoryEntry> listRecentHistory(int limit) throws IOException {
    List<HistoryEntry> entries = new ArrayList<>();
    if (!Files.isDirectory(reportsRoot)) return entries;

    try (var qStream = Files.list(reportsRoot)) {
      for (Path qDir : qStream.filter(Files::isDirectory).toList()) {
        try (var rStream = Files.list(qDir)) {
          for (Path runDir : rStream.filter(Files::isDirectory).toList()) {
            Path summary = runDir.resolve("summary.json");
            if (!Files.isRegularFile(summary)) continue;
            try {
              JsonObject obj =
                  JsonParser.parseString(Files.readString(summary, StandardCharsets.UTF_8))
                      .getAsJsonObject();
              entries.add(
                  new HistoryEntry(
                      obj.get("questionCode").getAsString(),
                      runDir.getFileName().toString(),
                      obj.get("protocolDisplayName").getAsString(),
                      obj.get("passed").getAsInt(),
                      obj.get("totalTests").getAsInt(),
                      obj.get("score").getAsDouble(),
                      obj.get("finalVerdict").getAsString(),
                      runDir));
            } catch (Exception ignored) {
            }
          }
        }
      }
    }
    entries.sort(Comparator.comparing(HistoryEntry::runId).reversed());
    if (entries.size() > limit) {
      return entries.subList(0, limit);
    }
    return entries;
  }

  private static Path createUniqueRunDirectory(Path parent, String baseName) throws IOException {
    Path candidate = parent.resolve(baseName);
    int suffix = 1;
    while (Files.exists(candidate)) {
      candidate = parent.resolve(String.format("%s_%02d", baseName, suffix++));
    }
    return Files.createDirectory(candidate);
  }

  public static String toSummaryJson(JudgeResult result) {
    JsonObject root = new JsonObject();
    root.addProperty("questionCode", result.questionCode());
    root.addProperty("task", result.task());
    root.addProperty("protocol", result.protocol());
    root.addProperty("protocolDisplayName", result.protocolDisplayName());
    root.addProperty("serverEndpoint", result.serverEndpoint());
    root.addProperty("client", result.clientLabel());
    root.addProperty("javaVersion", result.javaVersion());
    root.addProperty("startedAt", result.startedAt().toString());
    root.addProperty("finishedAt", result.finishedAt().toString());
    root.addProperty("compileSuccess", result.compileSuccess());
    root.addProperty("compileTimeMs", result.compileTimeMs());
    root.addProperty("serverStartTimeMs", result.serverStartTimeMs());
    root.addProperty("totalRuntimeMs", result.totalRuntimeMs());
    root.addProperty("timeoutMs", result.timeoutMs());
    root.addProperty("totalTests", result.totalTests());
    root.addProperty("passed", result.passedCount());
    root.addProperty("failed", result.failedCount());
    root.addProperty("score", Math.round(result.score() * 100.0) / 100.0);
    root.addProperty("finalVerdict", result.finalVerdictLabel());
    if (result.compileDiagnostics() != null && !result.compileDiagnostics().isBlank()) {
      root.addProperty("compileDiagnostics", result.compileDiagnostics());
    }
    if (result.systemError() != null) {
      root.addProperty("systemError", result.systemError());
    }

    JsonObject countsObj = new JsonObject();
    for (Map.Entry<Verdict, Integer> e : result.verdictCounts().entrySet()) {
      countsObj.addProperty(e.getKey().name(), e.getValue());
    }
    root.add("verdictCounts", countsObj);

    JsonArray testsArr = new JsonArray();
    for (TestResult tr : result.results()) {
      JsonObject t = new JsonObject();
      t.addProperty("testId", tr.testId());
      t.addProperty("verdict", tr.verdict().name());
      t.addProperty("verdictLabel", tr.verdict().displayName());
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
      testsArr.add(t);
    }
    root.add("tests", testsArr);
    return GSON.toJson(root);
  }
}
