package judge;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class JudgeConfig {
  public static final int DEFAULT_TIMEOUT_MS = 5000;
  public static final Path DEFAULT_LOCAL_CONFIG = Path.of(".judge-config.json");

  public String questionCode;
  public Path sourceFile;
  public Path sourceRoot;
  public String classpath;
  public Path libDir;
  public String mainClass;
  public Integer singleTest;
  public Integer fromTest;
  public Integer toTest;
  public boolean failedOnly;
  public int timeoutMs = DEFAULT_TIMEOUT_MS;
  public Integer startupGraceMs;
  public Integer portOverride;
  public boolean noColor;
  public boolean verbose;
  public boolean noReport;
  public boolean interactive;
  public boolean showHelp;
  public Path casesDir = Path.of("cases");
  public Path reportsDir = Path.of("reports");
  public Path projectRoot = Path.of("").toAbsolutePath();

  public int effectiveStartupGraceMs(String protocol) {
    if (startupGraceMs != null) {
      return Math.max(0, startupGraceMs);
    }
    if (protocol == null) return 0;
    if (protocol.startsWith("RMI")) return 2500;
    if (!protocol.startsWith("TCP") && !protocol.startsWith("UDP")) {
      // SOAP / JAX-WS initialization in a fresh JVM can take 1.5-4s
      return 6000;
    }
    return 0;
  }

  public static final class LocalPreferences {
    public String lastQuestionCode;
    public String lastSourcePath;
    public String lastClasspath;
    public String lastMainClass;
    public String lastSourceRoot;
    public String lastLibDir;
    public Integer lastTimeoutMs;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static LocalPreferences load(Path path) {
      if (path == null || !Files.isRegularFile(path)) {
        return new LocalPreferences();
      }
      try {
        LocalPreferences prefs =
            GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), LocalPreferences.class);
        return prefs != null ? prefs : new LocalPreferences();
      } catch (Exception e) {
        return new LocalPreferences();
      }
    }

    public void save(Path path) {
      if (path == null) return;
      try {
        Files.writeString(path, GSON.toJson(this), StandardCharsets.UTF_8);
      } catch (IOException ignored) {
      }
    }
  }
}
