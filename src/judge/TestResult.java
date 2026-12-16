package judge;

import com.google.gson.JsonElement;

public record TestResult(
    int testId,
    Verdict verdict,
    long executionTimeMs,
    JsonElement input,
    JsonElement expected,
    JsonElement submitted,
    String diffDetails,
    String errorMessage,
    String clientStdout,
    String clientStderr,
    int exitCode) {}
