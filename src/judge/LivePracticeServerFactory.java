package judge;

public interface LivePracticeServerFactory {
  LivePracticeServer create(
      TestcaseManager.ExerciseSpec exercise,
      Integer portOverride,
      boolean autoAdvance,
      LivePracticeServer.EventSink sink);
}
