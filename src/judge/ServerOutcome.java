package judge;

import com.google.gson.JsonElement;

public record ServerOutcome(
    Verdict verdict,
    boolean connected,
    boolean requested,
    boolean submitted,
    boolean explicitProtocolError,
    JsonElement submittedJson,
    String submittedType,
    String errorMessage) {

  public static ServerOutcome accepted(JsonElement submittedJson, String submittedType) {
    return new ServerOutcome(
        Verdict.AC, true, true, true, false, submittedJson, submittedType, null);
  }

  public static ServerOutcome wrongAnswer(JsonElement submittedJson, String submittedType) {
    return new ServerOutcome(
        Verdict.WA, true, true, true, false, submittedJson, submittedType, null);
  }

  public static ServerOutcome explicitProtocolError(
      String message, boolean requested, JsonElement submittedJson) {
    return new ServerOutcome(
        Verdict.PE, true, requested, false, true, submittedJson, null, message);
  }

  public static ServerOutcome connectionDrop(String message, boolean requested) {
    return new ServerOutcome(Verdict.PE, true, requested, false, false, null, null, message);
  }

  public static ServerOutcome timeout(String message, boolean connected, boolean requested) {
    return new ServerOutcome(Verdict.TLE, connected, requested, false, false, null, null, message);
  }

  public static ServerOutcome internalError(String message) {
    return new ServerOutcome(
        Verdict.INTERNAL_ERROR, false, false, false, false, null, null, message);
  }
}
