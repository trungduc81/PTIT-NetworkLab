package judge;

import com.google.gson.JsonElement;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Continuous local practice server (DB-PTIT style) that stays listening for IDE Runs from
 * NetBeans/IntelliJ, tracks per-testcase pass/fail progress, and emits live submission results.
 */
public interface LivePracticeServer extends AutoCloseable {
  record LiveSubmission(
      long id,
      String timestamp,
      String questionCode,
      String task,
      int testId,
      int totalTests,
      String studentCode,
      Verdict verdict,
      long durationMs,
      JsonElement input,
      JsonElement expected,
      JsonElement submitted,
      String diffDetails,
      String errorMessage) {}

  interface EventSink {
    void onSubmission(LiveSubmission submission);

    void onStateChanged();
  }

  void start() throws IOException;

  void selectTest(int testIndex);

  void setAutoAdvance(boolean autoAdvance);

  boolean isAutoAdvance();

  void resetProgress();

  int currentTestIndex();

  int getPort();

  String endpointDescription();

  TestcaseManager.ExerciseSpec exercise();

  Map<Integer, Verdict> testStatuses();

  List<LiveSubmission> submissions();

  void clearSubmissions();

  @Override
  void close();
}
