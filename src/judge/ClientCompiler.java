package judge;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

public final class ClientCompiler {
  private static final Pattern PACKAGE_PATTERN =
      Pattern.compile("(?m)^\\s*package\\s+([a-zA-Z_][a-zA-Z0-9_.]*)\\s*;");
  private static final Pattern PUBLIC_CLASS_PATTERN =
      Pattern.compile("\\bpublic\\s+(?:final\\s+)?class\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\b");
  private static final Pattern ANY_CLASS_PATTERN =
      Pattern.compile("\\bclass\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\b");

  public record CompileResult(
      boolean success,
      boolean precompiled,
      String mainClass,
      String runtimeClasspath,
      long compileTimeMs,
      String diagnostics,
      List<Path> tempDirs)
      implements AutoCloseable {

    @Override
    public void close() {
      if (tempDirs == null) return;
      for (Path dir : tempDirs) {
        deleteRecursively(dir);
      }
    }
  }

  public CompileResult prepare(JudgeConfig config, TestcaseManager.ExerciseSpec exercise)
      throws IOException {
    List<Path> tempDirs = new ArrayList<>();
    Path sharedModelsDir = null;
    if (exercise.needsSharedModels()) {
      sharedModelsDir = createIsolatedSharedModelsDir(config.projectRoot);
      if (sharedModelsDir != null) {
        tempDirs.add(sharedModelsDir);
      }
    }

    List<String> extraClasspathEntries = new ArrayList<>();
    if (config.classpath != null && !config.classpath.isBlank()) {
      for (String entry : splitClasspath(config.classpath)) {
        extraClasspathEntries.add(entry);
      }
    }
    if (config.libDir != null) {
      if (!Files.isDirectory(config.libDir)) {
        cleanupTempDirs(tempDirs);
        throw new IllegalArgumentException("Không tìm thấy thư mục --lib: " + config.libDir);
      }
      try (var stream = Files.list(config.libDir)) {
        stream
            .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
            .sorted()
            .forEach(p -> extraClasspathEntries.add(p.toAbsolutePath().toString()));
      }
    }
    if (exercise.isSoap()) {
      Path depDir = config.projectRoot.resolve("target").resolve("dependency");
      if (Files.isDirectory(depDir)) {
        try (var stream = Files.list(depDir)) {
          stream
              .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
              .sorted()
              .forEach(p -> extraClasspathEntries.add(p.toAbsolutePath().toString()));
        }
      }
    }
    if (sharedModelsDir != null) {
      // Added AFTER user classpath so student's own TCP/UDP/RMI classes take precedence,
      // and NEVER exposes server classes (Lab, BankData, Remote impls, cases).
      extraClasspathEntries.add(sharedModelsDir.toAbsolutePath().toString());
    }

    // Precompiled mode (--classpath + --main, no --source)
    if (config.sourceFile == null && config.sourceRoot == null) {
      if (config.classpath == null || config.classpath.isBlank()) {
        cleanupTempDirs(tempDirs);
        throw new IllegalArgumentException("Cần chỉ định --source hoặc --classpath.");
      }
      if (config.mainClass == null || config.mainClass.isBlank()) {
        cleanupTempDirs(tempDirs);
        throw new IllegalArgumentException("Khi dùng --classpath cần chỉ định --main <MainClass>.");
      }
      String runtimeCp = String.join(File.pathSeparator, extraClasspathEntries);
      return new CompileResult(true, true, config.mainClass.trim(), runtimeCp, 0L, "", tempDirs);
    }

    // Source compilation mode
    List<Path> sourceFiles = new ArrayList<>();
    Set<Path> seen = new LinkedHashSet<>();

    if (config.sourceRoot != null) {
      Path root = config.sourceRoot.toAbsolutePath().normalize();
      if (!Files.isDirectory(root)) {
        cleanupTempDirs(tempDirs);
        throw new IllegalArgumentException("Không tìm thấy thư mục --source-root: " + root);
      }
      try (var stream = Files.walk(root)) {
        stream
            .filter(Files::isRegularFile)
            .filter(p -> p.getFileName().toString().endsWith(".java"))
            .sorted()
            .forEach(
                p -> {
                  Path norm = p.toAbsolutePath().normalize();
                  if (seen.add(norm)) sourceFiles.add(norm);
                });
      }
    }

    Path primarySource = null;
    if (config.sourceFile != null) {
      primarySource = config.sourceFile.toAbsolutePath().normalize();
      if (!Files.isRegularFile(primarySource)) {
        cleanupTempDirs(tempDirs);
        throw new IllegalArgumentException("Không tìm thấy file Java: " + primarySource);
      }
      if (!primarySource.getFileName().toString().endsWith(".java")) {
        cleanupTempDirs(tempDirs);
        throw new IllegalArgumentException("File client phải có đuôi .java: " + primarySource);
      }
      if (seen.add(primarySource)) {
        sourceFiles.add(primarySource);
      }
    }

    if (sourceFiles.isEmpty()) {
      cleanupTempDirs(tempDirs);
      throw new IllegalArgumentException("Không tìm thấy file .java nào để biên dịch.");
    }

    String resolvedMainClass = config.mainClass;
    if (resolvedMainClass == null || resolvedMainClass.isBlank()) {
      Path targetForDetection = primarySource != null ? primarySource : sourceFiles.get(0);
      resolvedMainClass = detectMainClass(targetForDetection);
    }

    Path outDir = Files.createTempDirectory("ptit-judge-classes-");
    tempDirs.add(outDir);

    long startNanos = System.nanoTime();
    JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    if (compiler == null) {
      cleanupTempDirs(tempDirs);
      throw new IllegalStateException(
          "Không tìm thấy Java Compiler (ToolProvider.getSystemJavaCompiler() == null). Hãy dùng JDK 21 đầy đủ.");
    }

    DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
    boolean compiled;
    try (StandardJavaFileManager fileManager =
        compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8)) {
      Iterable<? extends JavaFileObject> compilationUnits =
          fileManager.getJavaFileObjectsFromPaths(sourceFiles);
      List<String> options = new ArrayList<>();
      options.add("-encoding");
      options.add("UTF-8");
      options.add("-d");
      options.add(outDir.toAbsolutePath().toString());
      if (!extraClasspathEntries.isEmpty()) {
        options.add("-cp");
        options.add(String.join(File.pathSeparator, extraClasspathEntries));
      }
      if (config.sourceRoot != null) {
        options.add("-sourcepath");
        options.add(config.sourceRoot.toAbsolutePath().normalize().toString());
      }
      JavaCompiler.CompilationTask task =
          compiler.getTask(null, fileManager, diagnostics, options, null, compilationUnits);
      compiled = Boolean.TRUE.equals(task.call());
    }
    long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;

    String diagText = formatDiagnostics(diagnostics.getDiagnostics());
    if (!compiled) {
      cleanupTempDirs(tempDirs);
      return new CompileResult(
          false, false, resolvedMainClass, "", elapsedMs, diagText, List.of());
    }

    List<String> runtimeEntries = new ArrayList<>();
    runtimeEntries.add(outDir.toAbsolutePath().toString());
    runtimeEntries.addAll(extraClasspathEntries);
    String runtimeCp = String.join(File.pathSeparator, runtimeEntries);
    return new CompileResult(
        true, false, resolvedMainClass, runtimeCp, elapsedMs, diagText, tempDirs);
  }

  public static String detectMainClass(Path sourceFile) throws IOException {
    String raw = Files.readString(sourceFile, StandardCharsets.UTF_8);
    String code = stripCommentsAndStrings(raw);
    String pkg = "";
    Matcher pkgMatcher = PACKAGE_PATTERN.matcher(code);
    if (pkgMatcher.find()) {
      pkg = pkgMatcher.group(1);
    }
    String className = null;
    Matcher pubMatcher = PUBLIC_CLASS_PATTERN.matcher(code);
    if (pubMatcher.find()) {
      className = pubMatcher.group(1);
    } else {
      String fileName = sourceFile.getFileName().toString();
      String stem = fileName.substring(0, fileName.length() - 5);
      Matcher anyMatcher = ANY_CLASS_PATTERN.matcher(code);
      String firstClass = null;
      while (anyMatcher.find()) {
        String found = anyMatcher.group(1);
        if (firstClass == null) firstClass = found;
        if (found.equals(stem)) {
          className = found;
          break;
        }
      }
      if (className == null) {
        className = firstClass != null ? firstClass : stem;
      }
    }
    return pkg.isEmpty() ? className : pkg + "." + className;
  }

  private static String stripCommentsAndStrings(String src) {
    StringBuilder out = new StringBuilder(src.length());
    int i = 0;
    int n = src.length();
    while (i < n) {
      char c = src.charAt(i);
      if (c == '/' && i + 1 < n && src.charAt(i + 1) == '/') {
        while (i < n && src.charAt(i) != '\n') i++;
      } else if (c == '/' && i + 1 < n && src.charAt(i + 1) == '*') {
        i += 2;
        while (i + 1 < n && !(src.charAt(i) == '*' && src.charAt(i + 1) == '/')) {
          if (src.charAt(i) == '\n') out.append('\n');
          i++;
        }
        i += 2;
      } else if (c == '"' || c == '\'') {
        char quote = c;
        out.append(' ');
        i++;
        while (i < n) {
          if (src.charAt(i) == '\\') {
            i += 2;
          } else if (src.charAt(i) == quote) {
            i++;
            break;
          } else {
            if (src.charAt(i) == '\n') out.append('\n');
            i++;
          }
        }
      } else {
        out.append(c);
        i++;
      }
    }
    return out.toString();
  }

  private static String formatDiagnostics(List<Diagnostic<? extends JavaFileObject>> diagnostics) {
    StringBuilder sb = new StringBuilder();
    for (Diagnostic<? extends JavaFileObject> d : diagnostics) {
      if (d.getKind() == Diagnostic.Kind.ERROR || d.getKind() == Diagnostic.Kind.MANDATORY_WARNING) {
        String fileName =
            d.getSource() != null ? d.getSource().getName() : "<unknown>";
        long line = d.getLineNumber();
        long col = d.getColumnNumber();
        sb.append(d.getKind())
            .append(": ")
            .append(fileName);
        if (line > 0) {
          sb.append(":").append(line);
          if (col > 0) sb.append(":").append(col);
        }
        sb.append("\n  ").append(d.getMessage(Locale.ROOT)).append("\n");
        if (d.getSource() != null && line > 0) {
          try {
            CharSequence content = d.getSource().getCharContent(true);
            String[] lines = content.toString().split("\\R", -1);
            if (line <= lines.length) {
              sb.append("  > ").append(lines[(int) line - 1]).append("\n");
            }
          } catch (Exception ignored) {
          }
        }
      }
    }
    return sb.toString().trim();
  }

  /**
   * Copies ONLY the shared protocol model/interface classes (TCP/*, UDP/*, RMI/*) into a temp dir.
   * Never copies server implementation classes (Lab, BankData, Remote impls, Services) or JSON cases.
   */
  private static Path createIsolatedSharedModelsDir(Path projectRoot) throws IOException {
    Path classesRoot = projectRoot.resolve("target").resolve("classes");
    if (!Files.isDirectory(classesRoot)) {
      return null;
    }
    Path tempDir = Files.createTempDirectory("ptit-judge-models-");
    boolean copiedAny = false;
    for (String pkg : List.of("TCP", "UDP", "RMI")) {
      Path pkgSrc = classesRoot.resolve(pkg);
      if (Files.isDirectory(pkgSrc)) {
        Path pkgDst = tempDir.resolve(pkg);
        Files.createDirectories(pkgDst);
        try (var stream = Files.list(pkgSrc)) {
          for (Path cls : stream.filter(p -> p.getFileName().toString().endsWith(".class")).toList()) {
            Files.copy(cls, pkgDst.resolve(cls.getFileName()));
            copiedAny = true;
          }
        }
      }
    }
    if (!copiedAny) {
      deleteRecursively(tempDir);
      return null;
    }
    return tempDir;
  }

  private static List<String> splitClasspath(String cp) {
    List<String> entries = new ArrayList<>();
    String sep = File.pathSeparator;
    for (String part : cp.split(Pattern.quote(sep))) {
      String trimmed = part.trim();
      if (!trimmed.isEmpty()) {
        entries.add(trimmed);
      }
    }
    return entries;
  }

  private static void cleanupTempDirs(List<Path> dirs) {
    for (Path d : dirs) {
      deleteRecursively(d);
    }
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
}
