package judge;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;

/**
 * Manages a reusable Warm Worker JVM across a batch of testcases.
 *
 * Isolates only WarmClientWorker*.class (never exposes Lab/server classes), keeps JDK/RMI/JAX-WS
 * warm across testcases, and automatically kills & respawns the worker on TLE or System.exit().
 */
public final class WarmClientSession implements AutoCloseable {
  private static final Set<Process> ACTIVE_WORKERS = ConcurrentHashMap.newKeySet();

  static {
    Runtime.getRuntime()
        .addShutdownHook(
            new Thread(WarmClientSession::destroyAllWorkers, "judge-warm-worker-cleanup"));
  }

  private final String javaExe;
  private final String mainClass;
  private final List<String> programArgs;
  private final Path workingDir;
  private final String systemClasspath;
  private final String studentClasspath;
  private final Path workerClassesTempDir;

  private ServerSocket controlServer;
  private Socket controlSocket;
  private DataInputStream controlIn;
  private DataOutputStream controlOut;
  private Process workerProcess;

  public WarmClientSession(
      Path projectRoot,
      String javaExe,
      String fullClasspath,
      String mainClass,
      List<String> programArgs,
      Path workingDir)
      throws IOException {
    this.javaExe = javaExe != null && !javaExe.isBlank() ? javaExe : resolveJavaExecutable();
    this.mainClass = mainClass;
    this.programArgs = programArgs != null ? List.copyOf(programArgs) : List.of();
    this.workingDir = workingDir;
    this.workerClassesTempDir = stageWorkerClassesOnly(projectRoot);

    // Split classpath:
    // - JARs go onto System ClassLoader so JAX-WS / JAXB / external libraries load ONCE & stay warm.
    // - Class directories go into studentClasspath so ChildFirstClassLoader resets static fields every test.
    List<String> sysEntries = new ArrayList<>();
    sysEntries.add(workerClassesTempDir.toAbsolutePath().toString());
    List<String> studentEntries = new ArrayList<>();

    if (fullClasspath != null && !fullClasspath.isBlank()) {
      for (String raw : fullClasspath.split(Pattern.quote(File.pathSeparator))) {
        String entry = raw.trim();
        if (entry.isEmpty()) continue;
        String lower = entry.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".jar") || lower.endsWith("*")) {
          sysEntries.add(entry);
        } else {
          studentEntries.add(entry);
        }
      }
    }

    this.systemClasspath = String.join(File.pathSeparator, sysEntries);
    this.studentClasspath = String.join(File.pathSeparator, studentEntries);
  }

  public static void destroyAllWorkers() {
    for (Process p : ACTIVE_WORKERS) {
      destroyTreeForcibly(p);
    }
    ACTIVE_WORKERS.clear();
  }

  public ClientRunner.RunResult runTest(
      TestContext context, int timeoutMs, int startupGraceMs) throws IOException {
    ensureWorkerStarted(Math.max(5000, timeoutMs + startupGraceMs));

    long startNanos = System.nanoTime();
    try {
      controlOut.writeUTF("RUN");
      controlOut.flush();
    } catch (IOException e) {
      // Worker died before RUN; respawn once and retry
      killWorker();
      ensureWorkerStarted(Math.max(5000, timeoutMs + startupGraceMs));
      startNanos = System.nanoTime();
      controlOut.writeUTF("RUN");
      controlOut.flush();
    }

    CompletableFuture<WorkerReply> replyFuture =
        CompletableFuture.supplyAsync(this::readWorkerReply, r -> Thread.ofVirtual().start(r));

    long timeoutNanos = Math.max(100L, timeoutMs) * 1_000_000L;
    long totalLimitNanos =
        (Math.max(100L, (long) timeoutMs) + Math.max(0L, startupGraceMs)) * 1_000_000L;

    while (true) {
      try {
        WorkerReply reply = replyFuture.get(20, TimeUnit.MILLISECONDS);
        if (reply.workerDied) {
          int exitCode = awaitExitCode(workerProcess);
          killWorker();
          long dur = (System.nanoTime() - startNanos) / 1_000_000L;
          return new ClientRunner.RunResult(exitCode, false, dur, "", "");
        }
        return new ClientRunner.RunResult(
            reply.exitCode, false, reply.durationMs, reply.stdout, reply.stderr);
      } catch (TimeoutException ignored) {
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
          context.closeResources();
          killWorker();
          long dur = (System.nanoTime() - startNanos) / 1_000_000L;
          if (dur > timeoutMs + startupGraceMs + 250) dur = timeoutMs;
          return new ClientRunner.RunResult(-1, true, dur, "", "");
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        context.closeResources();
        killWorker();
        return new ClientRunner.RunResult(-1, true, timeoutMs, "", "");
      } catch (ExecutionException e) {
        killWorker();
        long dur = (System.nanoTime() - startNanos) / 1_000_000L;
        return new ClientRunner.RunResult(1, false, dur, "", String.valueOf(e.getCause()));
      }
    }
  }

  private void ensureWorkerStarted(int readyTimeoutMs) throws IOException {
    if (workerProcess != null && workerProcess.isAlive() && controlSocket != null && !controlSocket.isClosed()) {
      return;
    }
    killWorker();

    if (controlServer == null || controlServer.isClosed()) {
      controlServer = new ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"));
    }
    int controlPort = controlServer.getLocalPort();

    List<String> cmd = new ArrayList<>();
    cmd.add(javaExe);
    cmd.add("-Dfile.encoding=UTF-8");
    cmd.add("-Dstdout.encoding=UTF-8");
    cmd.add("-Dstderr.encoding=UTF-8");
    cmd.add("-cp");
    cmd.add(systemClasspath);
    cmd.add("judge.WarmClientWorker");
    cmd.add(String.valueOf(controlPort));
    cmd.add(mainClass);
    cmd.add(studentClasspath);
    cmd.addAll(programArgs);

    ProcessBuilder pb = new ProcessBuilder(cmd);
    if (workingDir != null && Files.isDirectory(workingDir)) {
      pb.directory(workingDir.toFile());
    }
    pb.redirectErrorStream(true);

    Process proc = pb.start();
    ACTIVE_WORKERS.add(proc);
    this.workerProcess = proc;

    // Drain any stray process-level output so worker never blocks on OS pipe buffers
    Thread.ofVirtual()
        .name("warm-worker-drain")
        .start(
            () -> {
              try (var is = proc.getInputStream()) {
                is.transferTo(java.io.OutputStream.nullOutputStream());
              } catch (IOException ignored) {
              }
            });

    controlServer.setSoTimeout(Math.max(3000, readyTimeoutMs));
    try {
      Socket sock = controlServer.accept();
      sock.setTcpNoDelay(true);
      sock.setSoTimeout(Math.max(3000, readyTimeoutMs));
      DataInputStream in = new DataInputStream(sock.getInputStream());
      DataOutputStream out = new DataOutputStream(sock.getOutputStream());
      String hello = in.readUTF();
      if (!"READY".equals(hello)) {
        throw new IOException("Unexpected worker handshake: " + hello);
      }
      sock.setSoTimeout(0); // Per-test deadline handled by caller
      this.controlSocket = sock;
      this.controlIn = in;
      this.controlOut = out;
    } catch (IOException e) {
      killWorker();
      throw new IOException("Không thể khởi động Warm Worker JVM: " + e.getMessage(), e);
    }
  }

  private WorkerReply readWorkerReply() {
    try {
      String tag = controlIn.readUTF();
      if (!"DONE".equals(tag)) {
        return WorkerReply.died();
      }
      int exitCode = controlIn.readInt();
      long durationMs = controlIn.readLong();
      int outLen = controlIn.readInt();
      byte[] outBytes = new byte[Math.max(0, outLen)];
      controlIn.readFully(outBytes);
      int errLen = controlIn.readInt();
      byte[] errBytes = new byte[Math.max(0, errLen)];
      controlIn.readFully(errBytes);
      return new WorkerReply(
          false,
          exitCode,
          durationMs,
          new String(outBytes, StandardCharsets.UTF_8),
          new String(errBytes, StandardCharsets.UTF_8));
    } catch (IOException e) {
      return WorkerReply.died();
    }
  }

  private void killWorker() {
    if (controlOut != null) {
      try {
        controlOut.writeUTF("EXIT");
        controlOut.flush();
      } catch (Exception ignored) {
      }
      controlOut = null;
    }
    if (controlSocket != null) {
      try {
        controlSocket.close();
      } catch (Exception ignored) {
      }
      controlSocket = null;
    }
    controlIn = null;

    Process proc = this.workerProcess;
    this.workerProcess = null;
    if (proc != null) {
      ACTIVE_WORKERS.remove(proc);
      if (proc.isAlive()) {
        try {
          if (!proc.waitFor(150, TimeUnit.MILLISECONDS)) {
            destroyTreeForcibly(proc);
            proc.waitFor(2, TimeUnit.SECONDS);
          }
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          destroyTreeForcibly(proc);
        }
      }
    }
  }

  @Override
  public void close() {
    killWorker();
    if (controlServer != null) {
      try {
        controlServer.close();
      } catch (Exception ignored) {
      }
      controlServer = null;
    }
    deleteRecursively(workerClassesTempDir);
  }

  private static int awaitExitCode(Process proc) {
    if (proc == null) return 1;
    try {
      proc.waitFor(500, TimeUnit.MILLISECONDS);
      return proc.isAlive() ? 1 : proc.exitValue();
    } catch (Exception e) {
      return 1;
    }
  }

  private static Path stageWorkerClassesOnly(Path projectRoot) throws IOException {
    Path classesDir = projectRoot.resolve("target").resolve("classes").resolve("judge");
    Path tempRoot = Files.createTempDirectory("ptit-warm-worker-");
    Path dstJudge = tempRoot.resolve("judge");
    Files.createDirectories(dstJudge);
    if (Files.isDirectory(classesDir)) {
      try (var stream = Files.list(classesDir)) {
        for (Path cls :
            stream
                .filter(p -> p.getFileName().toString().startsWith("WarmClientWorker"))
                .filter(p -> p.getFileName().toString().endsWith(".class"))
                .toList()) {
          Files.copy(cls, dstJudge.resolve(cls.getFileName()));
        }
      }
    }
    return tempRoot;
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
    return Files.isRegularFile(candidate) ? candidate.toAbsolutePath().toString() : "java";
  }

  private static void deleteRecursively(Path dir) {
    if (dir == null || !Files.exists(dir)) return;
    try (var stream = Files.walk(dir)) {
      stream
          .sorted((a, b) -> b.compareTo(a))
          .forEach(
              p -> {
                try {
                  Files.deleteIfExists(p);
                } catch (IOException ignored) {
                }
              });
    } catch (IOException ignored) {
    }
  }

  private record WorkerReply(
      boolean workerDied, int exitCode, long durationMs, String stdout, String stderr) {
    static WorkerReply died() {
      return new WorkerReply(true, 1, 0L, "", "");
    }
  }
}
