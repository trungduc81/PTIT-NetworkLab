package judge;

import com.google.gson.JsonElement;

/** Callback hooks for continuous DB-PTIT-style live practice server mode. */
public interface LiveSubmissionListener {
  void onRequest(String studentCode, String method);

  void onGraded(
      String studentCode,
      int testId,
      boolean accepted,
      JsonElement input,
      JsonElement expected,
      JsonElement submitted,
      String submittedType);

  void onProtocolError(String studentCode, int testId, String message, JsonElement input, JsonElement expected);

  void onTimeout(String studentCode, int testId, String message, JsonElement input, JsonElement expected);
}
