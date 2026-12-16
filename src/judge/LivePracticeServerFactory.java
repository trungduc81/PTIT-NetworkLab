package judge;

public interface LivePracticeServerFactory {
  LivePracticeServer create(
      TestcaseManager.ExerciseSpec exercise,
      Integer portOverride,
      LivePracticeServer.EventSink sink);
}
