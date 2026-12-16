package judge;

import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ConsoleReporter implements JudgeController.Listener {
  private static final String RESET = "\u001B[0m";
  private static final String BOLD = "\u001B[1m";
  private static final String BLUE = "\u001B[34m";
  private static final String CYAN = "\u001B[36m";
  private static final String GREEN = "\u001B[32m";
  private static final String RED = "\u001B[31m";
  private static final String YELLOW = "\u001B[33m";
  private static final String DIM = "\u001B[2m";

  private static final String LINE_DOUBLE = "==================================================";
  private static final String LINE_SINGLE = "--------------------------------------------------";

  private final PrintStream out;
  private final boolean useColor;

  public ConsoleReporter(PrintStream out, boolean useColor) {
    this.out = out;
    this.useColor = useColor && detectColorSupport();
  }

  private static boolean detectColorSupport() {
    if (System.getenv("NO_COLOR") != null) return false;
    String term = System.getenv("TERM");
    if ("dumb".equalsIgnoreCase(term)) return false;
    return true;
  }

  @Override
  public void onSessionStart(
      TestcaseManager.ExerciseSpec exercise,
      String serverEndpoint,
      String clientLabel,
      int selectedTests,
      int timeoutMs,
      Integer portOverride) {
    out.println(color(CYAN + BOLD, LINE_DOUBLE));
    out.println(color(CYAN + BOLD, "              PTIT NETWORK LAB"));
    out.println(color(CYAN + BOLD, "                AUTO JUDGE"));
    out.println(color(CYAN + BOLD, LINE_DOUBLE));
    out.println();
    out.printf("%-13s%s%n", "Question", exercise.code());
    out.printf("%-13s%s%n", "Protocol", exercise.protocolDisplayName() + " (" + exercise.protocol() + ")");
    out.printf("%-13s%s%n", "Server", serverEndpoint);
    out.printf("%-13s%s%n", "Client", clientLabel);
    out.printf("%-13sJava %d%n", "Language", Runtime.version().feature());
    out.printf("%-13s%d%n", "Testcases", selectedTests);
    out.printf("%-13s%d ms%n", "Time limit", timeoutMs);
    if (portOverride != null && portOverride != exercise.defaultPort()) {
      out.println();
      out.println(
          color(
              YELLOW,
              "[NOTICE] Đã đổi cổng sang "
                  + portOverride
                  + " (mặc định: "
                  + exercise.defaultPort()
                  + "). Hãy chắc chắn Client cũng kết nối đúng cổng "
                  + portOverride
                  + "!"));
    }
    out.println();
    out.println(LINE_SINGLE);
    out.println();
  }

  @Override
  public void onCompileDone(
      String clientLabel,
      boolean success,
      boolean precompiled,
      long compileTimeMs,
      String diagnostics) {
    if (precompiled) {
      out.printf("%-10s%-28s%s%n", color(BLUE, "[COMPILE]"), clientLabel, color(CYAN, "PRECOMPILED"));
      return;
    }
    if (success) {
      out.printf(
          "%-10s%-28s%s%n",
          color(BLUE, "[COMPILE]"),
          truncate(clientLabel, 26),
          color(GREEN + BOLD, "SUCCESS") + color(DIM, " (" + compileTimeMs + " ms)"));
    } else {
      out.printf(
          "%-10s%-28s%s%n",
          color(BLUE, "[COMPILE]"),
          truncate(clientLabel, 26),
          color(RED + BOLD, "FAILED"));
      out.println();
      out.println(color(RED + BOLD, "COMPILATION ERROR:"));
      out.println(diagnostics);
    }
  }

  @Override
  public void onServerReady(String protocolName, String endpoint, long startTimeMs) {
    out.printf(
        "%-10s%-28s%s%n",
        color(BLUE, "[SERVER]"),
        truncate(protocolName, 26),
        color(GREEN + BOLD, "READY") + color(DIM, " (" + startTimeMs + " ms)"));
    out.println();
    out.println(LINE_SINGLE);
    out.println();
    out.printf("%-10s%-24s%s%n", "TEST", "VERDICT", "TIME");
  }

  @Override
  public void onServerError(String message) {
    out.printf(
        "%-10s%-28s%s%n",
        color(BLUE, "[SERVER]"),
        "Startup",
        color(RED + BOLD, "ERROR"));
    out.println(color(RED, message));
  }

  @Override
  public void onTestDone(TestResult result) {
    String id = String.format("%02d", result.testId());
    String verdictCol = formatVerdictPadded(result.verdict(), 24);
    out.printf("%-10s%s%d ms%n", id, verdictCol, result.executionTimeMs());
  }

  public void printFinalSummary(JudgeResult result, Path reportDir) {
    out.println();
    out.println(color(CYAN + BOLD, LINE_DOUBLE));
    out.println(color(CYAN + BOLD, "                  FINAL RESULT"));
    out.println(color(CYAN + BOLD, LINE_DOUBLE));
    out.println();

    if (!result.compileSuccess()) {
      out.printf("%-21s%s%n", "FINAL VERDICT", color(RED + BOLD, "COMPILATION ERROR"));
      out.println();
      out.println(color(CYAN + BOLD, LINE_DOUBLE));
      printReportPaths(reportDir);
      return;
    }

    if (result.systemError() != null) {
      out.printf("%-21s%s%n", "System error", result.systemError());
      out.printf("%-21s%s%n", "FINAL VERDICT", color(RED + BOLD, "INTERNAL ERROR"));
      out.println();
      out.println(color(CYAN + BOLD, LINE_DOUBLE));
      return;
    }

    Map<Verdict, Integer> counts = result.verdictCounts();
    out.printf("%-21s%3d%n", "Total tests", result.totalTests());
    out.printf("%-21s%3d%n", "Accepted", counts.get(Verdict.AC));
    out.printf("%-21s%3d%n", "Wrong Answer", counts.get(Verdict.WA));
    out.printf("%-21s%3d%n", "Time Limit Exceeded", counts.get(Verdict.TLE));
    out.printf("%-21s%3d%n", "Runtime Error", counts.get(Verdict.RE));
    out.printf("%-21s%3d%n", "Protocol Error", counts.get(Verdict.PE));
    if (counts.get(Verdict.NO_CONNECTION) > 0) {
      out.printf("%-21s%3d%n", "No Connection", counts.get(Verdict.NO_CONNECTION));
    }
    if (counts.get(Verdict.INTERNAL_ERROR) > 0) {
      out.printf("%-21s%3d%n", "Internal Error", counts.get(Verdict.INTERNAL_ERROR));
    }
    out.println();
    out.printf("%-21s%d/%d%n", "Passed", result.passedCount(), result.totalTests());
    out.printf(Locale.ROOT, "%-21s%.2f/100%n", "Score", result.score());
    out.printf(Locale.ROOT, "%-21s%.2f seconds%n", "Total runtime", result.totalRuntimeMs() / 1000.0);
    out.println();
    String finalLabel = result.finalVerdictLabel();
    out.printf(
        "%-21s%s%n",
        "FINAL VERDICT",
        result.isAccepted() ? color(GREEN + BOLD, finalLabel) : color(RED + BOLD, finalLabel));
    out.println();
    out.println(color(CYAN + BOLD, LINE_DOUBLE));

    List<TestResult> failed =
        result.results().stream().filter(r -> r.verdict() != Verdict.AC).toList();
    if (!failed.isEmpty()) {
      out.println();
      for (TestResult tr : failed) {
        printFailedTestDetail(tr);
      }
    }

    printReportPaths(reportDir);
  }

  private void printFailedTestDetail(TestResult tr) {
    out.println(LINE_DOUBLE);
    out.println(
        color(
            tr.verdict().ansiColor() + BOLD,
            String.format(
                "TESTCASE %02d - %s", tr.testId(), tr.verdict().displayName().toUpperCase(Locale.ROOT))));
    out.println(LINE_DOUBLE);
    out.println();

    out.println(color(BLUE, "Input:"));
    out.println(ResultComparator.formatElement(tr.input()));
    out.println();

    out.println(color(BLUE, "Expected:"));
    out.println(ResultComparator.formatElement(tr.expected()));
    out.println();

    if (tr.submitted() != null) {
      out.println(color(BLUE, "Submitted:"));
      out.println(ResultComparator.formatElement(tr.submitted()));
      out.println();
    }

    if (tr.diffDetails() != null && !tr.diffDetails().isBlank()) {
      out.println(color(YELLOW, "Difference Analysis:"));
      out.println(tr.diffDetails());
      out.println();
    }

    if (tr.errorMessage() != null && !tr.errorMessage().isBlank()) {
      out.println(color(RED, "Reason:"));
      out.println(tr.errorMessage());
      out.println();
    }

    if (tr.clientStdout() != null && !tr.clientStdout().isBlank()) {
      out.println(color(BLUE, "Client stdout:"));
      out.println(tr.clientStdout().stripTrailing());
      out.println();
    }

    if (tr.clientStderr() != null && !tr.clientStderr().isBlank()) {
      out.println(color(RED, "Client stderr:"));
      out.println(tr.clientStderr().stripTrailing());
      out.println();
    }

    out.println(color(BLUE, "Execution time:"));
    out.println(tr.executionTimeMs() + " ms");
    out.println();
  }

  private void printReportPaths(Path reportDir) {
    if (reportDir == null) return;
    out.println();
    out.println(color(BLUE, "Report saved to: ") + reportDir.toAbsolutePath());
    out.println(color(DIM, "  HTML:    " + reportDir.resolve("report.html").toAbsolutePath()));
    out.println(color(DIM, "  JSON:    " + reportDir.resolve("summary.json").toAbsolutePath()));
    out.println(color(DIM, "  Details: " + reportDir.resolve("details.txt").toAbsolutePath()));
  }

  public static String buildPlainTextDetails(JudgeResult result) {
    var baos = new java.io.ByteArrayOutputStream();
    var ps = new PrintStream(baos, true, java.nio.charset.StandardCharsets.UTF_8);
    ConsoleReporter plain = new ConsoleReporter(ps, false);
    ps.println(LINE_DOUBLE);
    ps.println("              PTIT NETWORK LAB");
    ps.println("                AUTO JUDGE");
    ps.println(LINE_DOUBLE);
    ps.println();
    ps.printf("%-13s%s%n", "Question", result.questionCode());
    ps.printf("%-13s%s%n", "Task", result.task());
    ps.printf("%-13s%s%n", "Protocol", result.protocolDisplayName() + " (" + result.protocol() + ")");
    ps.printf("%-13s%s%n", "Server", result.serverEndpoint());
    ps.printf("%-13s%s%n", "Client", result.clientLabel());
    ps.printf("%-13s%s%n", "Language", result.javaVersion());
    ps.printf("%-13s%d%n", "Testcases", result.totalTests());
    ps.printf("%-13s%d ms%n", "Time limit", result.timeoutMs());
    ps.println();
    if (!result.compileSuccess()) {
      ps.println("COMPILATION ERROR:");
      ps.println(result.compileDiagnostics());
      ps.println();
    } else {
      ps.printf("%-10s%-24s%s%n", "TEST", "VERDICT", "TIME");
      for (TestResult tr : result.results()) {
        plain.onTestDone(tr);
      }
    }
    plain.printFinalSummary(result, null);
    ps.flush();
    return baos.toString(java.nio.charset.StandardCharsets.UTF_8);
  }

  private String formatVerdictPadded(Verdict verdict, int width) {
    String label = verdict.displayName();
    int pad = Math.max(1, width - label.length());
    return color(verdict.ansiColor(), label) + " ".repeat(pad);
  }

  private String color(String ansi, String text) {
    if (!useColor) return text;
    return ansi + text + RESET;
  }

  private static String truncate(String s, int max) {
    if (s == null) return "";
    if (s.length() <= max) return s;
    return s.substring(0, max - 3) + "...";
  }
}
