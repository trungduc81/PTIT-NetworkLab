package judge;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Launches each student client testcase in an isolated child JVM using ProcessBuilder.
 * Note: A separate JVM provides state isolation and timeout control, not a security sandbox.
 */
public final class ClientRunner {
  private static final int MAX_CAPTURED_BYTES = 64 * 1024;
  private static final byte[] TRUNCATED_NOTICE =
      "\n... [output truncated at 64 KB]".getBytes(StandardCharsets.UTF_8);

  private static final Set<Process> ACTIVE_PROCESSES = ConcurrentHashMap.newKeySet();

  static {
    Runtime.getRuntime()
        .addShutdownHook(
            new Thread(ClientRunner::destroyAllActiveProcesses, "judge-process-cleanup"));
  }

  public record RunResult(
      int exitCode, boolean timedOut, long durationMs, String stdout, String stderr) {}

  public static void destroyAllActiveProcesses() {
    for (Process process : ACTIVE_PROCESSES) {
      destroyTreeForcibly(process);
    }
    ACTIVE_PROCESSES.clear();
  }

  public RunResult run(
      String runtimeClasspath,
      String mainClass,
      TestContext context,
      int timeoutMs,
      int startupGraceMs)
      throws IOException {
    List<String> command = new ArrayList<>();
    command.add(resolveJavaExecutable());
    command.add("-Dfile.encoding=UTF-8");
    command.add("-Dstdout.encoding=UTF-8");
    command.add("-Dstderr.encoding=UTF-8");
    if (runtimeClasspath != null && !runtimeClasspath.isBlank()) {
      command.add("-cp");
      command.add(runtimeClasspath);
    }
    command.add(mainClass);
    return runCommand(command, null, context, timeoutMs, startupGraceMs);
  }

  public RunResult runCommand(
      List<String> command,
      Path workingDir,
      TestContext context,
      int timeoutMs,
      int startupGraceMs)
      throws IOException {
    ProcessBuilder pb = new ProcessBuilder(command);
    if (workingDir != null && Files.isDirectory(workingDir)) {
      pb.directory(workingDir.toFile());
    }
    pb.redirectErrorStream(false);

    long startNanos = System.nanoTime();
    Process process = pb.start();
    ACTIVE_PROCESSES.add(process);

    BoundedOutputReader stdoutReader = new BoundedOutputReader(process.getInputStream());
    BoundedOutputReader stderrReader = new BoundedOutputReader(process.getErrorStream());
    Thread tOut = Thread.startVirtualThread(stdoutReader);
    Thread tErr = Thread.startVirtualThread(stderrReader);

    boolean timedOut = false;
    long timeoutNanos = Math.max(100L, timeoutMs) * 1_000_000L;
    long totalLimitNanos = (Math.max(100L, (long) timeoutMs) + Math.max(0L, startupGraceMs)) * 1_000_000L;

    try {
      while (true) {
        if (process.waitFor(20, TimeUnit.MILLISECONDS)) {
          break;
        }
        long now = System.nanoTime();
        long deadline = startNanos + totalLimitNanos;
        long connNanos = context.connectedNanos();
        if (connNanos > 0) {
          long commDeadline = connNanos + timeoutNanos;
          if (commDeadline < deadline) {
            deadline = commDeadline;
          }
        }
        if (now >= deadline) {
          timedOut = true;
          context.closeResources();
          destroyTreeForcibly(process);
          process.waitFor(3, TimeUnit.SECONDS);
          break;
        }
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      context.closeResources();
      destroyTreeForcibly(process);
      try {
        process.waitFor(2, TimeUnit.SECONDS);
      } catch (InterruptedException ignored) {
        Thread.currentThread().interrupt();
      }
    } finally {
      ACTIVE_PROCESSES.remove(process);
    }

    long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
    if (timedOut && durationMs > timeoutMs + startupGraceMs + 250) {
      durationMs = timeoutMs;
    }

    joinQuietly(tOut, 500);
    joinQuietly(tErr, 500);

    int exitCode = timedOut ? -1 : process.exitValue();
    return new RunResult(exitCode, timedOut, durationMs, stdoutReader.text(), stderrReader.text());
  }

  private static void destroyTreeForcibly(Process process) {
    if (process == null) return;
    try {
      process
          .toHandle()
          .descendants()
          .forEach(
              child -> {
                try {
                  child.destroyForcibly();
                } catch (Exception ignored) {
                }
              });
    } catch (Exception ignored) {
    }
    try {
      process.destroyForcibly();
    } catch (Exception ignored) {
    }
  }

  private static String resolveJavaExecutable() {
    String javaHome = System.getProperty("java.home");
    boolean isWindows =
        System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    Path candidate = Path.of(javaHome, "bin", isWindows ? "java.exe" : "java");
    if (Files.isRegularFile(candidate)) {
      return candidate.toAbsolutePath().toString();
    }
    return "java";
  }

  private static void joinQuietly(Thread t, long timeoutMs) {
    try {
      t.join(timeoutMs);
    } catch (InterruptedException ignored) {
      Thread.currentThread().interrupt();
    }
  }

  private static final class BoundedOutputReader implements Runnable {
    private final InputStream in;
    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private boolean truncated = false;

    BoundedOutputReader(InputStream in) {
      this.in = in;
    }

    @Override
    public void run() {
      byte[] chunk = new byte[4096];
      try (in) {
        int read;
        while ((read = in.read(chunk)) != -1) {
          int remaining = MAX_CAPTURED_BYTES - buffer.size();
          if (remaining > 0) {
            buffer.write(chunk, 0, Math.min(read, remaining));
          }
          if (read > remaining && !truncated) {
            truncated = true;
          }
        }
        if (truncated) {
          buffer.write(TRUNCATED_NOTICE);
        }
      } catch (IOException ignored) {
      }
    }

    String text() {
      return buffer.toString(StandardCharsets.UTF_8);
    }
  }
}
