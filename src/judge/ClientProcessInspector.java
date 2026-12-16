package judge;

import com.sun.tools.attach.VirtualMachine;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

/**
 * Inspects a live localhost client JVM connected via TCP/UDP/RMI/SOAP so the server can
 * automatically replay testcases #2..#N without requiring the student to select files in the UI
 * or modify their IDE client code.
 */
public final class ClientProcessInspector {
  private ClientProcessInspector() {}

  public record CapturedClient(
      long pid,
      String javaExecutable,
      String classpath,
      String mainTarget,
      List<String> programArgs,
      String workingDir) {

    public List<String> buildCommand() {
      List<String> cmd = new ArrayList<>();
      cmd.add(javaExecutable);
      cmd.add("-Dfile.encoding=UTF-8");
      cmd.add("-Dstdout.encoding=UTF-8");
      cmd.add("-Dstderr.encoding=UTF-8");
      if (classpath != null && !classpath.isBlank()) {
        cmd.add("-cp");
        cmd.add(classpath);
      }
      cmd.add(mainTarget);
      cmd.addAll(programArgs);
      return cmd;
    }

    public String displayLabel() {
      if (mainTarget == null || mainTarget.isBlank()) return "Client";
      Path p = Path.of(mainTarget);
      if (mainTarget.endsWith(".java")) {
        return p.getFileName().toString();
      }
      return mainTarget;
    }
  }

  public static CapturedClient captureForTcp(int clientPort, int serverPort) {
    long pid = findTcpClientPid(clientPort, serverPort);
    if (pid <= 0 || pid == ProcessHandle.current().pid()) {
      return null;
    }
    return inspectJvm(pid);
  }

  public static CapturedClient captureForUdp(int clientPort) {
    long pid = findUdpClientPid(clientPort);
    if (pid <= 0 || pid == ProcessHandle.current().pid()) {
      return null;
    }
    return inspectJvm(pid);
  }

  public static CapturedClient captureForServerPort(int serverPort) {
    long pid = findAnyTcpClientPidForServerPort(serverPort);
    if (pid <= 0 || pid == ProcessHandle.current().pid()) {
      return null;
    }
    return inspectJvm(pid);
  }

  private static CapturedClient inspectJvm(long pid) {
    try {
      VirtualMachine vm = VirtualMachine.attach(String.valueOf(pid));
      Properties sp;
      try {
        sp = vm.getSystemProperties();
      } finally {
        try {
          vm.detach();
        } catch (Exception ignored) {
        }
      }

      String rawCmd = sp.getProperty("sun.java.command", "").trim();
      if (rawCmd.isEmpty()) return null;

      // Strip IntelliJ's AppMainV2 wrapper if present
      if (rawCmd.startsWith("com.intellij.rt.execution.application.AppMainV2 ")) {
        rawCmd = rawCmd.substring("com.intellij.rt.execution.application.AppMainV2 ".length()).trim();
      }

      String javaHome = sp.getProperty("java.home", System.getProperty("java.home"));
      String javaExe = resolveJavaExe(javaHome);
      String classpath = sp.getProperty("java.class.path", "");
      String workingDir = sp.getProperty("user.dir", "");

      String mainTarget;
      List<String> programArgs = new ArrayList<>();

      // Handle JDK 11+ single-file source launch (path may contain spaces)
      if (rawCmd.endsWith(".java") && Files.isRegularFile(Path.of(rawCmd))) {
        mainTarget = rawCmd;
      } else {
        List<String> tokens = splitCommandTokens(rawCmd);
        if (tokens.isEmpty()) return null;
        mainTarget = tokens.get(0);
        for (int i = 1; i < tokens.size(); i++) {
          programArgs.add(tokens.get(i));
        }
      }

      return new CapturedClient(pid, javaExe, classpath, mainTarget, List.copyOf(programArgs), workingDir);
    } catch (Exception e) {
      return null;
    }
  }

  private static long findTcpClientPid(int clientPort, int serverPort) {
    if (isWindows()) {
      String out = runQuick("netstat", "-ano", "-p", "tcp");
      if (out == null) return -1;
      String cSuffix = ":" + clientPort;
      String sSuffix = ":" + serverPort;
      long myPid = ProcessHandle.current().pid();
      for (String line : out.split("\\R")) {
        String[] parts = line.trim().split("\\s+");
        if (parts.length >= 5
            && parts[1].endsWith(cSuffix)
            && parts[2].endsWith(sSuffix)) {
          long pid = parsePid(parts[4]);
          if (pid > 0 && pid != myPid) return pid;
        }
      }
    } else {
      String out = runQuick("lsof", "-nP", "-iTCP:" + clientPort, "-sTCP:ESTABLISHED", "-t");
      if (out != null) {
        long myPid = ProcessHandle.current().pid();
        for (String line : out.split("\\R")) {
          long pid = parsePid(line.trim());
          if (pid > 0 && pid != myPid) return pid;
        }
      }
    }
    return -1;
  }

  private static long findAnyTcpClientPidForServerPort(int serverPort) {
    if (isWindows()) {
      String out = runQuick("netstat", "-ano", "-p", "tcp");
      if (out == null) return -1;
      String sSuffix = ":" + serverPort;
      long myPid = ProcessHandle.current().pid();
      for (String line : out.split("\\R")) {
        String[] parts = line.trim().split("\\s+");
        if (parts.length >= 5
            && "ESTABLISHED".equalsIgnoreCase(parts[3])
            && parts[2].endsWith(sSuffix)) {
          long pid = parsePid(parts[4]);
          if (pid > 0 && pid != myPid) return pid;
        }
      }
    } else {
      String out = runQuick("lsof", "-nP", "-iTCP:" + serverPort, "-sTCP:ESTABLISHED", "-t");
      if (out != null) {
        long myPid = ProcessHandle.current().pid();
        for (String line : out.split("\\R")) {
          long pid = parsePid(line.trim());
          if (pid > 0 && pid != myPid) return pid;
        }
      }
    }
    return -1;
  }

  private static long findUdpClientPid(int clientPort) {
    if (isWindows()) {
      String out = runQuick("netstat", "-ano", "-p", "udp");
      if (out == null) return -1;
      String cSuffix = ":" + clientPort;
      long myPid = ProcessHandle.current().pid();
      for (String line : out.split("\\R")) {
        String[] parts = line.trim().split("\\s+");
        if (parts.length >= 4 && parts[1].endsWith(cSuffix)) {
          long pid = parsePid(parts[parts.length - 1]);
          if (pid > 0 && pid != myPid) return pid;
        }
      }
    } else {
      String out = runQuick("lsof", "-nP", "-iUDP:" + clientPort, "-t");
      if (out != null) {
        long myPid = ProcessHandle.current().pid();
        for (String line : out.split("\\R")) {
          long pid = parsePid(line.trim());
          if (pid > 0 && pid != myPid) return pid;
        }
      }
    }
    return -1;
  }

  private static String runQuick(String... cmd) {
    try {
      Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
      byte[] bytes = p.getInputStream().readAllBytes();
      p.waitFor(2, TimeUnit.SECONDS);
      return new String(bytes, StandardCharsets.UTF_8);
    } catch (IOException | InterruptedException e) {
      if (e instanceof InterruptedException) Thread.currentThread().interrupt();
      return null;
    }
  }

  private static long parsePid(String s) {
    try {
      return Long.parseLong(s);
    } catch (NumberFormatException e) {
      return -1;
    }
  }

  private static String resolveJavaExe(String javaHome) {
    Path candidate = Path.of(javaHome, "bin", isWindows() ? "java.exe" : "java");
    if (Files.isRegularFile(candidate)) {
      return candidate.toAbsolutePath().toString();
    }
    return "java";
  }

  private static boolean isWindows() {
    return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
  }

  private static List<String> splitCommandTokens(String cmd) {
    List<String> tokens = new ArrayList<>();
    StringBuilder cur = new StringBuilder();
    boolean inQuotes = false;
    for (int i = 0; i < cmd.length(); i++) {
      char c = cmd.charAt(i);
      if (c == '"') {
        inQuotes = !inQuotes;
      } else if (Character.isWhitespace(c) && !inQuotes) {
        if (!cur.isEmpty()) {
          tokens.add(cur.toString());
          cur.setLength(0);
        }
      } else {
        cur.append(c);
      }
    }
    if (!cur.isEmpty()) tokens.add(cur.toString());
    return tokens;
  }
}
