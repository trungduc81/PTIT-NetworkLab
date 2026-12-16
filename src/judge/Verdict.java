package judge;

public enum Verdict {
  AC("Accepted", "AC", "\u001B[32m", "ac"),
  WA("Wrong Answer", "WA", "\u001B[31m", "wa"),
  TLE("Time Limit Exceeded", "TLE", "\u001B[33m", "tle"),
  RE("Runtime Error", "RE", "\u001B[35m", "re"),
  CE("Compilation Error", "CE", "\u001B[31;1m", "ce"),
  PE("Protocol Error", "PE", "\u001B[38;5;208m", "pe"),
  NO_CONNECTION("No Connection", "NO_CONN", "\u001B[36m", "no-conn"),
  INTERNAL_ERROR("Internal Error", "IE", "\u001B[41;37m", "ie");

  private final String displayName;
  private final String shortCode;
  private final String ansiColor;
  private final String cssClass;

  Verdict(String displayName, String shortCode, String ansiColor, String cssClass) {
    this.displayName = displayName;
    this.shortCode = shortCode;
    this.ansiColor = ansiColor;
    this.cssClass = cssClass;
  }

  public String displayName() {
    return displayName;
  }

  public String shortCode() {
    return shortCode;
  }

  public String ansiColor() {
    return ansiColor;
  }

  public String cssClass() {
    return cssClass;
  }
}
