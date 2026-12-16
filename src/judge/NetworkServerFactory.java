package judge;

public interface NetworkServerFactory {
  NetworkServer create(
      TestcaseManager.ExerciseSpec exercise, Integer portOverride, int timeoutMs);
}
