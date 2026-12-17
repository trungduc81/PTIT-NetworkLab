package judge;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class TestcaseManager {
  public record TestcaseSpec(int index, JsonElement input, JsonElement expected) {}

  public record ExerciseSpec(
      String code,
      String protocol,
      String section,
      String task,
      String statement,
      int defaultPort,
      JsonObject meta,
      List<TestcaseSpec> tests) {

    public double epsilon() {
      return meta != null && meta.has("epsilon") ? meta.get("epsilon").getAsDouble() : 0.0;
    }

    public String protocolDisplayName() {
      return TestcaseManager.protocolDisplayName(protocol);
    }

    public boolean isTcp() {
      return protocol.startsWith("TCP");
    }

    public boolean isUdp() {
      return protocol.startsWith("UDP");
    }

    public boolean isRmi() {
      return protocol.startsWith("RMI");
    }

    public boolean isSoap() {
      return !isTcp() && !isUdp() && !isRmi();
    }

    public boolean needsSharedModels() {
      return protocol.equals("TCP809")
          || protocol.equals("TCP2209")
          || protocol.equals("UDP809")
          || protocol.equals("UDP2209")
          || isRmi();
    }

    public String expectedObjectType() {
      if (meta != null && meta.has("objectType")) {
        return meta.get("objectType").getAsString();
      }
      if (meta != null && meta.has("inputType")) {
        return meta.get("inputType").getAsString();
      }
      return switch (code) {
        case "tvOzGEql" -> "TCP.Laptop";
        case "P7XKUXuh" -> "TCP.Customer";
        case "pIcOvU0k" -> "UDP.Customer";
        case "cMK9oPqs" -> "UDP.Student";
        case "dFxfPTjT" -> "ProductY";
        default -> null;
      };
    }
  }

  public record ExerciseSummary(
      String code,
      String protocol,
      String section,
      int questionNumber,
      String task,
      int testCount,
      boolean hasStatement) {}

  private final Path casesDir;

  public TestcaseManager(Path casesDir) {
    this.casesDir = casesDir;
  }

  public ExerciseSpec loadExercise(String code) throws IOException {
    if (code == null || !code.matches("[a-zA-Z0-9]{8}")) {
      throw new IllegalArgumentException(
          "Mã bài tập không hợp lệ (cần đúng 8 ký tự chữ/số): " + code);
    }
    Path file = casesDir.resolve(code + ".json");
    if (!Files.isRegularFile(file)) {
      throw new IllegalArgumentException(
          "Không tìm thấy bài tập '" + code + "' trong thư mục " + casesDir);
    }
    JsonObject obj =
        JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
    String protocol = obj.get("protocol").getAsString();
    String section = obj.has("section") && !obj.get("section").isJsonNull() ? obj.get("section").getAsString() : "";
    String task = obj.get("task").getAsString();
    String statement = obj.has("statement") && !obj.get("statement").isJsonNull() ? obj.get("statement").getAsString() : "";
    JsonObject meta = obj.has("meta") ? obj.getAsJsonObject("meta") : new JsonObject();
    JsonArray testsArray = obj.getAsJsonArray("tests");
    List<TestcaseSpec> tests = new ArrayList<>(testsArray.size());
    for (int i = 0; i < testsArray.size(); i++) {
      JsonObject t = testsArray.get(i).getAsJsonObject();
      tests.add(new TestcaseSpec(i + 1, t.get("input"), t.get("expected")));
    }
    int defaultPort = resolveDefaultPort(protocol);
    return new ExerciseSpec(code, protocol, section, task, statement, defaultPort, meta, List.copyOf(tests));
  }

  public List<ExerciseSummary> listExercises() throws IOException {
    List<ExerciseSummary> result = new ArrayList<>();
    if (!Files.isDirectory(casesDir)) return result;
    try (var stream = Files.list(casesDir)) {
      List<Path> files =
          stream
              .filter(p -> p.getFileName().toString().endsWith(".json"))
              .sorted(Comparator.comparing(p -> p.getFileName().toString()))
              .toList();
      for (Path file : files) {
        JsonObject obj =
            JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                .getAsJsonObject();
        String sec = obj.has("section") && !obj.get("section").isJsonNull() ? obj.get("section").getAsString() : "";
        int qNum = obj.has("questionNumber") && !obj.get("questionNumber").isJsonNull() ? obj.get("questionNumber").getAsInt() : 0;
        boolean hasStmt = obj.has("statement") && !obj.get("statement").isJsonNull() && !obj.get("statement").getAsString().isBlank();
        result.add(
            new ExerciseSummary(
                obj.get("code").getAsString(),
                obj.get("protocol").getAsString(),
                sec,
                qNum,
                obj.get("task").getAsString(),
                obj.getAsJsonArray("tests").size(),
                hasStmt));
      }
    }
    result.sort(
        Comparator.comparing(ExerciseSummary::section)
            .thenComparingInt(ExerciseSummary::questionNumber)
            .thenComparing(ExerciseSummary::code));
    return result;
  }

  public List<ExerciseSummary> searchExercises(String keyword) throws IOException {
    String q = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
    return listExercises().stream()
        .filter(
            e ->
                q.isEmpty()
                    || e.code().toLowerCase(Locale.ROOT).contains(q)
                    || e.protocol().toLowerCase(Locale.ROOT).contains(q)
                    || protocolDisplayName(e.protocol()).toLowerCase(Locale.ROOT).contains(q)
                    || e.task().toLowerCase(Locale.ROOT).contains(q))
        .toList();
  }

  public List<TestcaseSpec> selectTestcases(
      ExerciseSpec exercise,
      Integer singleTest,
      Integer fromTest,
      Integer toTest,
      List<Integer> failedOnlyIndices) {
    int total = exercise.tests().size();
    if (failedOnlyIndices != null) {
      List<TestcaseSpec> selected = new ArrayList<>();
      for (int idx : failedOnlyIndices) {
        if (idx >= 1 && idx <= total) {
          selected.add(exercise.tests().get(idx - 1));
        }
      }
      return selected;
    }
    if (singleTest != null) {
      if (singleTest < 1 || singleTest > total) {
        throw new IllegalArgumentException(
            "Số testcase phải nằm trong khoảng 1.." + total + " (nhận: " + singleTest + ")");
      }
      return List.of(exercise.tests().get(singleTest - 1));
    }
    if (fromTest != null || toTest != null) {
      int start = fromTest != null ? fromTest : 1;
      int end = toTest != null ? toTest : total;
      if (start < 1 || end > total || start > end) {
        throw new IllegalArgumentException(
            "Khoảng testcase không hợp lệ: --from "
                + start
                + " --to "
                + end
                + " (hợp lệ: 1.."
                + total
                + ")");
      }
      return exercise.tests().subList(start - 1, end);
    }
    return exercise.tests();
  }

  public static int resolveDefaultPort(String protocol) {
    if (protocol.startsWith("TCP") || protocol.startsWith("UDP")) {
      return Integer.parseInt(protocol.substring(3));
    }
    if (protocol.startsWith("RMI")) {
      return 1099;
    }
    return 2221;
  }

  public static String protocolDisplayName(String protocol) {
    return switch (protocol) {
      case "TCP806", "TCP2206" -> "TCP Byte Stream";
      case "TCP807", "TCP2207" -> "TCP Data Stream";
      case "TCP808", "TCP2208" -> "TCP Character Stream";
      case "TCP809", "TCP2209" -> "TCP Object Stream";
      case "TCP2210" -> "TCP GZIP Stream";
      case "TCP2211" -> "TCP NIO / Frame";
      case "UDP807", "UDP2207" -> "UDP Data";
      case "UDP808", "UDP2208" -> "UDP Character";
      case "UDP809", "UDP2209" -> "UDP Object";
      case "RMIByteService" -> "RMI Byte Service";
      case "RMIDataService" -> "RMI Data Service";
      case "RMICharacterService" -> "RMI Character Service";
      case "RMIObjectService" -> "RMI Object Service";
      case "DataService" -> "SOAP DataService";
      case "CharacterService" -> "SOAP CharacterService";
      case "ObjectService" -> "SOAP ObjectService";
      default -> protocol;
    };
  }
}
