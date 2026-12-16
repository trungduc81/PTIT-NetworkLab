package judge;

import java.io.IOException;
import java.util.List;

/**
 * Continuous DB-PTIT-style practice server. Waits for the student to press Run ONCE in
 * NetBeans/IntelliJ, grades testcase #1 live (so IDE terminal shows normal output), and
 * automatically replays testcases #2..#N in isolated JVMs to report total Passed / Failed counts.
 */
public interface LivePracticeServer extends AutoCloseable {
  record RunSnapshot(
      String status, // WAITING, RUNNING, DONE, STOPPED
      String questionCode,
      String section,
      String task,
      String statement,
      String protocol,
      String protocolDisplayName,
      String endpoint,
      int port,
      int defaultPort,
      String clientLabel,
      String studentCode,
      int totalTests,
      int completedTests,
      int passedCount,
      int failedCount,
      double score,
      String finalVerdict,
      long totalRuntimeMs,
      String infoNotice,
      List<TestResult> results) {}

  interface EventSink {
    void onUpdate(RunSnapshot snapshot);
  }

  void start() throws IOException;

  RunSnapshot snapshot();

  void resetResults();

  void stopActiveReplay();

  int getPort();

  String endpointDescription();

  TestcaseManager.ExerciseSpec exercise();

  @Override
  void close();
}
