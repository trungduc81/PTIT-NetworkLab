package judge;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Compares expected and submitted JSON values using the exact matching semantics of Lab.java
 * (including epsilon tolerance) and produces detailed human-readable diagnostics for Wrong Answer.
 */
public final class ResultComparator {
  private ResultComparator() {}

  public static boolean matches(JsonElement target, JsonElement actual, double epsilon) {
    if (target == null || actual == null) return target == actual;
    if (target.equals(actual)) return true;
    if (epsilon <= 0) return false;
    if (target.isJsonPrimitive() && actual.isJsonPrimitive()) {
      return target.getAsJsonPrimitive().isNumber()
          && actual.getAsJsonPrimitive().isNumber()
          && Math.abs(target.getAsDouble() - actual.getAsDouble()) <= epsilon;
    }
    if (target.isJsonArray() && actual.isJsonArray()) {
      JsonArray a = target.getAsJsonArray();
      JsonArray b = actual.getAsJsonArray();
      if (a.size() != b.size()) return false;
      for (int i = 0; i < a.size(); i++) {
        if (!matches(a.get(i), b.get(i), epsilon)) return false;
      }
      return true;
    }
    if (target.isJsonObject() && actual.isJsonObject()) {
      JsonObject a = target.getAsJsonObject();
      JsonObject b = actual.getAsJsonObject();
      return a.keySet().equals(b.keySet())
          && a.keySet().stream().allMatch(k -> matches(a.get(k), b.get(k), epsilon));
    }
    return false;
  }

  public static String describeDifference(
      JsonElement expected, JsonElement submitted, double epsilon, String objectType) {
    if (expected == null || submitted == null) {
      return "Expected: " + expected + "\nSubmitted: " + submitted;
    }
    if (expected.isJsonPrimitive()
        && submitted.isJsonPrimitive()
        && expected.getAsJsonPrimitive().isString()
        && submitted.getAsJsonPrimitive().isString()) {
      return describeStringDiff(expected.getAsString(), submitted.getAsString());
    }
    if (expected.isJsonPrimitive()
        && submitted.isJsonPrimitive()
        && expected.getAsJsonPrimitive().isNumber()
        && submitted.getAsJsonPrimitive().isNumber()) {
      double exp = expected.getAsDouble();
      double sub = submitted.getAsDouble();
      double delta = Math.abs(exp - sub);
      StringBuilder sb = new StringBuilder();
      sb.append("Numeric mismatch: expected ").append(expected).append(", submitted ").append(submitted);
      if (epsilon > 0) {
        sb.append(String.format(" (|diff| = %.8g > epsilon %.8g)", delta, epsilon));
      }
      return sb.toString();
    }
    if (expected.isJsonObject() && submitted.isJsonObject()) {
      return describeObjectDiff(
          expected.getAsJsonObject(), submitted.getAsJsonObject(), epsilon, objectType);
    }
    if (expected.isJsonArray() && submitted.isJsonArray()) {
      return describeArrayDiff(expected.getAsJsonArray(), submitted.getAsJsonArray(), epsilon);
    }
    return "Type mismatch: expected " + typeOf(expected) + ", submitted " + typeOf(submitted);
  }

  public static String describeStringDiff(String expected, String submitted) {
    StringBuilder sb = new StringBuilder();
    sb.append("Expected:  \"").append(escapeVisible(expected)).append("\"\n");
    sb.append("Submitted: \"").append(escapeVisible(submitted)).append("\"\n");

    int firstDiff = findFirstDifferenceIndex(expected, submitted);
    if (firstDiff >= 0) {
      sb.append("First difference at index ").append(firstDiff);
      String expChar = firstDiff < expected.length() ? charDesc(expected.charAt(firstDiff)) : "END";
      String subChar = firstDiff < submitted.length() ? charDesc(submitted.charAt(firstDiff)) : "END";
      sb.append(" (expected ").append(expChar).append(", got ").append(subChar).append(").\n");
    }

    List<String> hints = detectStringHints(expected, submitted);
    if (!hints.isEmpty()) {
      sb.append("Hints:\n");
      for (String hint : hints) {
        sb.append("  - ").append(hint).append("\n");
      }
    }
    return sb.toString().trim();
  }

  private static List<String> detectStringHints(String expected, String submitted) {
    List<String> hints = new ArrayList<>();

    if (expected.equalsIgnoreCase(submitted) && !expected.equals(submitted)) {
      hints.add("Khác chữ hoa và chữ thường (case mismatch).");
    }

    String expLf = expected.replace("\r\n", "\n").replace("\r", "\n");
    String subLf = submitted.replace("\r\n", "\n").replace("\r", "\n");
    if (expLf.equals(subLf) && !expected.equals(submitted)) {
      hints.add("Sai ký tự xuống dòng (CRLF vs LF).");
    } else if (expected.stripTrailing().equals(submitted.stripTrailing())
        && !expected.equals(submitted)) {
      if (submitted.length() > expected.length()) {
        hints.add("Thừa khoảng trắng hoặc ký tự xuống dòng ở cuối chuỗi.");
      } else {
        hints.add("Thiếu khoảng trắng hoặc ký tự xuống dòng ở cuối chuỗi.");
      }
    } else if (expected.trim().equals(submitted.trim()) && !expected.equals(submitted)) {
      hints.add("Thừa hoặc thiếu dấu cách ở đầu/cuối chuỗi.");
    } else if (expected.replace(" ", "").equals(submitted.replace(" ", ""))
        && !expected.equals(submitted)) {
      if (countChar(submitted, ' ') > countChar(expected, ' ')) {
        hints.add("Thừa dấu cách trong chuỗi.");
      } else {
        hints.add("Thiếu dấu cách trong chuỗi.");
      }
    }

    int expCommas = countChar(expected, ',');
    int subCommas = countChar(submitted, ',');
    if (expCommas != subCommas) {
      if (subCommas > expCommas) {
        hints.add("Thừa dấu phẩy (expected " + expCommas + ", submitted " + subCommas + ").");
      } else {
        hints.add("Thiếu dấu phẩy (expected " + expCommas + ", submitted " + subCommas + ").");
      }
    }

    if (hints.isEmpty()) {
      String sep = expected.contains(",") ? "," : (expected.contains(";") ? ";" : " ");
      if (expected.contains(sep) && submitted.contains(sep)) {
        String[] expParts = expected.split(java.util.regex.Pattern.quote(sep), -1);
        String[] subParts = submitted.split(java.util.regex.Pattern.quote(sep), -1);
        if (expParts.length == subParts.length) {
          String[] a = Arrays.stream(expParts).map(String::trim).sorted().toArray(String[]::new);
          String[] b = Arrays.stream(subParts).map(String::trim).sorted().toArray(String[]::new);
          if (Arrays.equals(a, b)) {
            hints.add("Các phần tử giống nhau nhưng sai thứ tự (hoặc sai dấu cách quanh dấu phân cách).");
          }
        }
      }
    }

    if (expected.length() != submitted.length()) {
      hints.add("Độ dài khác nhau: expected " + expected.length() + ", submitted " + submitted.length() + ".");
    }
    return hints;
  }

  private static String describeObjectDiff(
      JsonObject expected, JsonObject submitted, double epsilon, String objectType) {
    StringBuilder sb = new StringBuilder();
    if (objectType != null && !objectType.isBlank()) {
      sb.append("Object: ").append(objectType).append("\n\n");
    }
    Set<String> keys = new LinkedHashSet<>();
    keys.addAll(expected.keySet());
    keys.addAll(submitted.keySet());

    List<String[]> rows = new ArrayList<>();
    for (String key : keys) {
      JsonElement expVal = expected.get(key);
      JsonElement subVal = submitted.get(key);
      if (!matches(expVal, subVal, epsilon)) {
        rows.add(new String[] {key, formatCompact(expVal), formatCompact(subVal)});
      }
    }
    if (rows.isEmpty()) {
      return "Object values differ.";
    }
    int wField = Math.max(12, rows.stream().mapToInt(r -> r[0].length()).max().orElse(12) + 2);
    int wExp = Math.max(14, Math.min(40, rows.stream().mapToInt(r -> r[1].length()).max().orElse(14) + 2));
    sb.append(String.format("%-" + wField + "s%-" + wExp + "s%s%n", "Field", "Expected", "Submitted"));
    sb.append("-".repeat(Math.min(80, wField + wExp + 16))).append("\n");
    for (String[] row : rows) {
      sb.append(String.format("%-" + wField + "s%-" + wExp + "s%s%n", row[0], row[1], row[2]));
    }
    return sb.toString().trim();
  }

  private static String describeArrayDiff(
      JsonArray expected, JsonArray submitted, double epsilon) {
    StringBuilder sb = new StringBuilder();
    if (expected.size() != submitted.size()) {
      sb.append("Array size mismatch: expected ")
          .append(expected.size())
          .append(", submitted ")
          .append(submitted.size())
          .append("\n");
    }
    int max = Math.max(expected.size(), submitted.size());
    int shown = 0;
    for (int i = 0; i < max; i++) {
      JsonElement expItem = i < expected.size() ? expected.get(i) : null;
      JsonElement subItem = i < submitted.size() ? submitted.get(i) : null;
      if (!matches(expItem, subItem, epsilon)) {
        sb.append("Index [")
            .append(i)
            .append("]: expected ")
            .append(formatCompact(expItem))
            .append(", submitted ")
            .append(formatCompact(subItem))
            .append("\n");
        shown++;
        if (shown >= 10) {
          sb.append("... (more differences omitted)\n");
          break;
        }
      }
    }
    return sb.toString().trim();
  }

  public static int findFirstDifferenceIndex(String a, String b) {
    int min = Math.min(a.length(), b.length());
    for (int i = 0; i < min; i++) {
      if (a.charAt(i) != b.charAt(i)) {
        return i;
      }
    }
    return a.length() == b.length() ? -1 : min;
  }

  public static String formatElement(JsonElement el) {
    if (el == null || el.isJsonNull()) return "<null>";
    if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isString()) {
      return el.getAsString();
    }
    return el.toString();
  }

  private static String formatCompact(JsonElement el) {
    if (el == null) return "<missing>";
    if (el.isJsonNull()) return "null";
    if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isString()) {
      return el.getAsString();
    }
    return el.toString();
  }

  private static String escapeVisible(String s) {
    return s.replace("\\", "\\\\")
        .replace("\r", "\\r")
        .replace("\n", "\\n")
        .replace("\t", "\\t");
  }

  private static String charDesc(char c) {
    return switch (c) {
      case ' ' -> "' ' (space)";
      case '\t' -> "'\\t' (tab)";
      case '\n' -> "'\\n' (LF)";
      case '\r' -> "'\\r' (CR)";
      default -> "'" + c + "'";
    };
  }

  private static int countChar(String s, char target) {
    int count = 0;
    for (int i = 0; i < s.length(); i++) {
      if (s.charAt(i) == target) count++;
    }
    return count;
  }

  private static String typeOf(JsonElement el) {
    if (el.isJsonArray()) return "array";
    if (el.isJsonObject()) return "object";
    if (el.isJsonNull()) return "null";
    var p = el.getAsJsonPrimitive();
    if (p.isString()) return "string";
    if (p.isNumber()) return "number";
    return "boolean";
  }
}
