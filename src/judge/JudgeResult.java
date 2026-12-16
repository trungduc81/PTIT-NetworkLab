package judge;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public record JudgeResult(
    String questionCode,
    String task,
    String protocol,
    String protocolDisplayName,
    String serverEndpoint,
    String clientLabel,
    String javaVersion,
    Instant startedAt,
    Instant finishedAt,
    long compileTimeMs,
    long serverStartTimeMs,
    long totalRuntimeMs,
    int timeoutMs,
    boolean compileSuccess,
    String compileDiagnostics,
    String systemError,
    List<TestResult> results) {

  public int totalTests() {
    return results.size();
  }

  public int count(Verdict verdict) {
    int c = 0;
    for (TestResult r : results) {
      if (r.verdict() == verdict) c++;
    }
    return c;
  }

  public Map<Verdict, Integer> verdictCounts() {
    Map<Verdict, Integer> counts = new EnumMap<>(Verdict.class);
    for (Verdict v : Verdict.values()) {
      counts.put(v, 0);
    }
    for (TestResult r : results) {
      counts.merge(r.verdict(), 1, Integer::sum);
    }
    return counts;
  }

  public int passedCount() {
    return count(Verdict.AC);
  }

  public int failedCount() {
    return totalTests() - passedCount();
  }

  public double score() {
    if (!compileSuccess || systemError != null || totalTests() == 0) {
      return 0.0;
    }
    return (passedCount() * 100.0) / totalTests();
  }

  public boolean isAccepted() {
    return compileSuccess
        && systemError == null
        && totalTests() > 0
        && passedCount() == totalTests();
  }

  public String finalVerdictLabel() {
    if (!compileSuccess) return "COMPILATION ERROR";
    if (systemError != null) return "INTERNAL ERROR";
    return isAccepted() ? "ACCEPTED" : "FAILED";
  }
}
