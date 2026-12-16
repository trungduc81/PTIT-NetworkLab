package judge;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.Socket;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight child-JVM worker that stays warm across testcases while loading the student's
 * classes through a fresh URLClassLoader on every testcase to reset all static state.
 *
 * Keeps JDK, RMI, and Jakarta JAX-WS/JAXB libraries warm in the parent System ClassLoader so
 * 20 testcases run 6x-10x faster than cold-starting 20 separate JVMs.
 */
public final class WarmClientWorker {
  private static final int MAX_CAPTURED_BYTES = 64 * 1024;
  private static final byte[] TRUNCATED_NOTICE =
      "\n... [output truncated at 64 KB]".getBytes(StandardCharsets.UTF_8);

  private WarmClientWorker() {}

  public static void main(String[] args) throws Exception {
    if (args.length < 3) {
      System.err.println("Usage: WarmClientWorker <controlPort> <mainClass> <studentCp> [args...]");
      System.exit(2);
    }
    int controlPort = Integer.parseInt(args[0]);
    String mainClass = args[1];
    String studentCp = args[2];
    String[] programArgs = new String[Math.max(0, args.length - 3)];
    System.arraycopy(args, 3, programArgs, 0, programArgs.length);

    URL[] studentUrls = parseUrls(studentCp);
    PrintStream origOut = System.out;
    PrintStream origErr = System.err;

    try (Socket control = new Socket("127.0.0.1", controlPort)) {
      control.setTcpNoDelay(true);
      DataInputStream in = new DataInputStream(control.getInputStream());
      DataOutputStream out = new DataOutputStream(control.getOutputStream());

      out.writeUTF("READY");
      out.flush();

      while (true) {
        String cmd;
        try {
          cmd = in.readUTF();
        } catch (IOException e) {
          break;
        }
        if ("EXIT".equals(cmd)) {
          break;
        }
        if (!"RUN".equals(cmd)) {
          continue;
        }

        BoundedByteStream capOut = new BoundedByteStream(MAX_CAPTURED_BYTES);
        BoundedByteStream capErr = new BoundedByteStream(MAX_CAPTURED_BYTES);
        PrintStream psOut = new PrintStream(capOut, true, StandardCharsets.UTF_8);
        PrintStream psErr = new PrintStream(capErr, true, StandardCharsets.UTF_8);

        int exitCode = 0;
        long t0 = System.nanoTime();
        ClassLoader prevCl = Thread.currentThread().getContextClassLoader();
        System.setOut(psOut);
        System.setErr(psErr);

        try (ChildFirstClassLoader loader =
            new ChildFirstClassLoader(studentUrls, ClassLoader.getSystemClassLoader())) {
          Thread.currentThread().setContextClassLoader(loader);
          Class<?> cls = loader.loadClass(mainClass);
          Method main = cls.getMethod("main", String[].class);
          main.setAccessible(true);
          main.invoke(null, (Object) programArgs);
        } catch (InvocationTargetException ite) {
          exitCode = 1;
          Throwable cause = ite.getTargetException() != null ? ite.getTargetException() : ite;
          cause.printStackTrace(psErr);
        } catch (Throwable t) {
          exitCode = 1;
          t.printStackTrace(psErr);
        } finally {
          psOut.flush();
          psErr.flush();
          System.setOut(origOut);
          System.setErr(origErr);
          Thread.currentThread().setContextClassLoader(prevCl);
        }

        long durationMs = (System.nanoTime() - t0) / 1_000_000L;
        byte[] stdoutBytes = capOut.toBytes();
        byte[] stderrBytes = capErr.toBytes();

        out.writeUTF("DONE");
        out.writeInt(exitCode);
        out.writeLong(durationMs);
        out.writeInt(stdoutBytes.length);
        out.write(stdoutBytes);
        out.writeInt(stderrBytes.length);
        out.write(stderrBytes);
        out.flush();
      }
    }
  }

  private static URL[] parseUrls(String cp) throws Exception {
    if (cp == null || cp.isBlank()) return new URL[0];
    List<URL> urls = new ArrayList<>();
    for (String entry : cp.split(java.util.regex.Pattern.quote(File.pathSeparator))) {
      String trimmed = entry.trim();
      if (trimmed.isEmpty()) continue;
      urls.add(Path.of(trimmed).toAbsolutePath().normalize().toUri().toURL());
    }
    return urls.toArray(URL[]::new);
  }

  /**
   * Child-first ClassLoader for student classes so static fields reset cleanly on every testcase,
   * while delegating JDK, Jakarta/JAX-WS/JAXB, and judge worker classes to the warm parent loader.
   */
  private static final class ChildFirstClassLoader extends URLClassLoader {
    ChildFirstClassLoader(URL[] urls, ClassLoader parent) {
      super(urls, parent);
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
      synchronized (getClassLoadingLock(name)) {
        Class<?> loaded = findLoadedClass(name);
        if (loaded != null) {
          if (resolve) resolveClass(loaded);
          return loaded;
        }
        if (mustDelegateToParent(name)) {
          return super.loadClass(name, resolve);
        }
        try {
          Class<?> c = findClass(name);
          if (resolve) resolveClass(c);
          return c;
        } catch (ClassNotFoundException e) {
          return super.loadClass(name, resolve);
        }
      }
    }

    private static boolean mustDelegateToParent(String name) {
      return name.startsWith("java.")
          || name.startsWith("javax.")
          || name.startsWith("jdk.")
          || name.startsWith("sun.")
          || name.startsWith("com.sun.")
          || name.startsWith("jakarta.")
          || name.startsWith("org.w3c.")
          || name.startsWith("org.xml.")
          || name.startsWith("org.glassfish.")
          || name.startsWith("com.ctc.wstx.")
          || name.startsWith("org.codehaus.stax2.")
          || name.startsWith("judge.WarmClientWorker");
    }
  }

  private static final class BoundedByteStream extends OutputStream {
    private final int maxBytes;
    private final ByteArrayOutputStream buf = new ByteArrayOutputStream();
    private boolean truncated = false;

    BoundedByteStream(int maxBytes) {
      this.maxBytes = maxBytes;
    }

    @Override
    public synchronized void write(int b) {
      if (buf.size() < maxBytes) {
        buf.write(b);
      } else {
        truncated = true;
      }
    }

    @Override
    public synchronized void write(byte[] b, int off, int len) {
      int rem = maxBytes - buf.size();
      if (rem > 0) {
        buf.write(b, off, Math.min(len, rem));
      }
      if (len > rem) {
        truncated = true;
      }
    }

    synchronized byte[] toBytes() {
      if (truncated) {
        buf.writeBytes(TRUNCATED_NOTICE);
      }
      return buf.toByteArray();
    }
  }
}
