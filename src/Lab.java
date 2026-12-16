import static java.nio.charset.StandardCharsets.UTF_8;

import com.google.gson.*;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.rmi.*;
import java.rmi.registry.*;
import java.rmi.server.*;
import java.util.*;
import java.util.zip.*;

public class Lab {
  static final String HOST = "127.0.0.1";
  static final Gson gson =
      new GsonBuilder().setDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX").disableHtmlEscaping().create();
  static String code, protocol, task;
  static int number;
  static boolean sequential;
  static JsonArray tests;
  static JsonElement input, expected;
  static JsonObject meta = new JsonObject();
  static int port;
  static final Set<String> sessions = new HashSet<>();
  static volatile judge.TestContext judgeContext;
  static volatile judge.LiveSubmissionListener liveListener;
  static final ThreadLocal<String> currentStudent = new ThreadLocal<>();

  static final class ProtocolViolationException extends IOException {
    ProtocolViolationException(String message) {
      super(message);
    }
  }

  static final class ClientClosedException extends IOException {
    ClientClosedException(String message) {
      super(message);
    }
  }
  static final Map<String, String> allowed =
      Map.ofEntries(
          Map.entry("Lbt3ekHk", "getData submitDataString"),
          Map.entry("WM2niYqj", "getData submitDataInt"),
          Map.entry("Fmv2hEo0", "getData submitDataStringArray"),
          Map.entry("ZKqdotNU", "getData submitDataString"),
          Map.entry("Pv5AaqHk", "requestCharacter submitCharacterCharArray"),
          Map.entry("dUNoDXVM", "requestString submitString"),
          Map.entry("qhw0yEFk", "requestStringArray submitCharacterStringArray"),
          Map.entry("wPKHTi1z", "requestStringArray submitStringArray"),
          Map.entry("kKFbOkcs", "requestListEmployeeY submitListEmployeeY"),
          Map.entry("ocRCT9gm", "requestListCustomer submitListCustomer"),
          Map.entry("Gl4xX1Ng", "requestListCustomer submitListCustomer"),
          Map.entry("dFxfPTjT", "requestProductY submitProductY"));

  static void validate(String student, String question, String method) {
    String methods = meta.has("methods") ? meta.get("methods").getAsString() : allowed.get(code);
    if (student == null
        || student.isBlank()
        || !code.equals(question)
        || (methods != null && !Arrays.asList(methods.split(" ")).contains(method))) {
      judge.TestContext ctx = judgeContext;
      judge.LiveSubmissionListener live = liveListener;
      if (ctx != null) {
        ctx.completeOutcome(
            judge.ServerOutcome.explicitProtocolError(
                "Sai mã bài hoặc phương thức (" + method + " / " + question + ")",
                ctx.isRequested(),
                null));
      } else if (live != null) {
        live.onProtocolError(
            student,
            number,
            "Sai mã bài hoặc phương thức (" + method + " / " + question + ")",
            input,
            expected);
      } else {
        report("Protocol Error", method + " / " + question);
      }
      throw new IllegalArgumentException("Sai mã bài hoặc phương thức");
    }
  }

  static synchronized void request(String student, String question, String method) {
    judge.TestContext ctx = judgeContext;
    if (ctx != null) {
      if (ctx.isClosed()) {
        throw new IllegalStateException("Phiên chấm testcase đã đóng");
      }
      ctx.markConnected();
      validate(student, question, method);
      ctx.markRequested();
      ctx.rmiSoapSessions().add(student);
      return;
    }
    validate(student, question, method);
    judge.LiveSubmissionListener live = liveListener;
    if (live != null) {
      live.onRequest(student, method);
      sessions.clear();
      sessions.add(student);
      return;
    }
    // In sequential practice the student has one outstanding prompt at a time.
    if (sequential) sessions.clear();
    sessions.add(student);
  }

  static synchronized String submit(String student, String question, String method, Object value) {
    judge.TestContext ctx = judgeContext;
    if (ctx != null) {
      if (ctx.isClosed()) {
        return "WA";
      }
      ctx.markConnected();
      validate(student, question, method);
      if (!ctx.rmiSoapSessions().remove(student)) {
        ctx.completeOutcome(
            judge.ServerOutcome.explicitProtocolError("Thiếu lượt lấy đề", false, null));
        return "WA";
      }
      return grade(value);
    }
    validate(student, question, method);
    judge.LiveSubmissionListener live = liveListener;
    if (live != null) {
      if (!sessions.remove(student)) {
        live.onProtocolError(
            student, number, "Thiếu lượt lấy đề trước khi nộp bài (" + method + ")", input, expected);
        return "WA";
      }
      currentStudent.set(student);
      try {
        return grade(value);
      } finally {
        currentStudent.remove();
      }
    }
    if (!sessions.remove(student)) {
      report("Protocol Error", "Thiếu lượt lấy đề");
      return "WA";
    }
    return grade(value);
  }

  static synchronized void report(String status, Object value) {
    String row =
        java.time.Instant.now()
            + " "
            + code
            + " #"
            + number
            + " "
            + status
            + "\nInput     "
            + input
            + "\nExpected  "
            + expected
            + "\nSubmitted "
            + gson.toJson(value)
            + "\n";
    System.out.println(row);
    try {
      Files.writeString(
          Path.of("history.log"), row, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    } catch (IOException ex) {
      System.err.println(ex);
    }
  }

  // Floating answers can be nested in arrays or serialized objects. All other fields
  // (including the order of items in arrays) still have to match.
  static boolean matches(JsonElement target, JsonElement actual, double epsilon) {
    if (target.equals(actual)) return true;
    if (epsilon <= 0) return false;
    if (target.isJsonPrimitive() && actual.isJsonPrimitive()) {
      return target.getAsJsonPrimitive().isNumber()
          && actual.getAsJsonPrimitive().isNumber()
          && Math.abs(target.getAsDouble() - actual.getAsDouble()) <= epsilon;
    }
    if (target.isJsonArray() && actual.isJsonArray()) {
      var a = target.getAsJsonArray();
      var b = actual.getAsJsonArray();
      if (a.size() != b.size()) return false;
      for (int i = 0; i < a.size(); i++) {
        if (!matches(a.get(i), b.get(i), epsilon)) return false;
      }
      return true;
    }
    if (target.isJsonObject() && actual.isJsonObject()) {
      var a = target.getAsJsonObject();
      var b = actual.getAsJsonObject();
      return a.keySet().equals(b.keySet())
          && a.keySet().stream().allMatch(k -> matches(a.get(k), b.get(k), epsilon));
    }
    return false;
  }

  static synchronized String grade(Object value) {
    JsonElement actual = gson.toJsonTree(value);
    if (value instanceof ProductY p
        && Math.abs(p.getFinalPrice() - expected.getAsJsonObject().get("finalPrice").getAsDouble())
            < 1e-6) {
      actual.getAsJsonObject().add("finalPrice", expected.getAsJsonObject().get("finalPrice"));
    }
    double epsilon = meta.has("epsilon") ? meta.get("epsilon").getAsDouble() : 0;
    boolean ok = matches(expected, actual, epsilon);
    judge.TestContext ctx = judgeContext;
    if (ctx != null) {
      String submittedType = value != null ? value.getClass().getName() : null;
      ctx.completeOutcome(
          ok
              ? judge.ServerOutcome.accepted(actual, submittedType)
              : judge.ServerOutcome.wrongAnswer(actual, submittedType));
      return ok ? "AC" : "WA";
    }
    judge.LiveSubmissionListener live = liveListener;
    if (live != null) {
      String submittedType = value != null ? value.getClass().getName() : null;
      live.onGraded(currentStudent.get(), number, ok, input, expected, actual, submittedType);
      return ok ? "AC" : "WA";
    }
    report(ok ? "Accepted" : "Wrong Answer", value);
    if (sequential && ok) {
      if (number == tests.size()) {
        System.out.println("Đã vượt qua " + number + "/" + number + " ca. Bắt đầu lượt mới.");
        select(1);
      } else {
        select(number + 1);
      }
    }
    return ok ? "AC" : "WA";
  }

  static void check(String header) throws IOException {
    if (header == null || !header.matches("[^;]+;" + code))
      throw new ProtocolViolationException("Cần studentCode;" + code);
    currentStudent.set(header.substring(0, header.indexOf(';')));
  }

  static Class<?> objectType() {
    if (!meta.has("objectType")) {
      return switch (code) {
        case "tvOzGEql" -> TCP.Laptop.class;
        case "P7XKUXuh" -> TCP.Customer.class;
        case "pIcOvU0k" -> UDP.Customer.class;
        case "cMK9oPqs" -> UDP.Student.class;
        default -> throw new IllegalArgumentException("Thiếu kiểu đối tượng");
      };
    }
    return switch (meta.get("objectType").getAsString()) {
      case "TCP.Student" -> TCP.Student.class;
      case "TCP.Laptop" -> TCP.Laptop.class;
      case "TCP.Product" -> TCP.Product.class;
      case "TCP.Customer" -> TCP.Customer.class;
      case "TCP.Address" -> TCP.Address.class;
      case "TCP.EmployeePerformance" -> TCP.EmployeePerformance.class;
      case "TCP.BankAccount" -> TCP.BankAccount.class;
      case "UDP.Student" -> UDP.Student.class;
      case "UDP.Employee" -> UDP.Employee.class;
      case "UDP.Customer" -> UDP.Customer.class;
      case "UDP.Product" -> UDP.Product.class;
      case "UDP.Book" -> UDP.Book.class;
      default -> throw new IllegalArgumentException("Sai kiểu đối tượng");
    };
  }

  static Object objectValue() {
    return gson.fromJson(input, objectType());
  }

  static ObjectInputStream objects(InputStream stream) throws IOException {
    var in = new ObjectInputStream(stream);
    Class<?> type = objectType();
    String listClasses =
        type == TCP.EmployeePerformance.class || type == TCP.BankAccount.class
            ? "java.util.ArrayList;java.lang.Object;java.lang.Number;java.lang.Integer;java.lang.Double;"
            : "";
    in.setObjectInputFilter(
        ObjectInputFilter.Config.createFilter(
            "maxdepth=6;maxrefs=256;maxarray=256;maxbytes=65536;"
                + type.getName()
                + ";"
                + listClasses
                + "!*"));
    return in;
  }

  static Object readObject(ObjectInputStream in) throws Exception {
    Object got = in.readObject();
    if (!objectType().isInstance(got))
      throw new ProtocolViolationException("Sai class (cần " + objectType().getName() + ")");
    return got;
  }

  static String frame(DataInputStream in) throws IOException {
    int size = in.readInt();
    if (size < 0 || size > 65536) throw new ProtocolViolationException("Sai độ dài frame");
    byte[] bytes = new byte[size];
    in.readFully(bytes);
    return new String(bytes, UTF_8);
  }

  static String readLine(InputStream stream) throws IOException {
    var bytes = new ByteArrayOutputStream();
    while (bytes.size() < 65536) {
      int next = stream.read();
      if (next == -1) throw new EOFException("Thiếu newline");
      if (next == 10) return bytes.toString(UTF_8).replaceFirst("\r$", "");
      bytes.write(next);
    }
    throw new IOException("Dòng quá dài");
  }

  static Object exchange(Socket s) throws Exception {
    var raw = s.getInputStream();
    var out = s.getOutputStream();
    var in = new DataInputStream(raw);
    var data = new DataOutputStream(out);
    switch (protocol) {
      case "TCP806", "TCP2206":
        {
          byte[] header = new byte[code.length() + 1];
          var name = new ByteArrayOutputStream();
          int b;
          while ((b = in.read()) != ';') {
            if (b == -1) {
              if (name.size() == 0) throw new ClientClosedException("Client đóng kết nối trước khi gửi mã bài");
              throw new ProtocolViolationException("Thiếu mã");
            }
            if (name.size() > 128) throw new ProtocolViolationException("Thiếu mã");
            name.write(b);
          }
          in.readFully(header, 1, code.length());
          check(name.toString(UTF_8) + ";" + new String(header, 1, code.length(), UTF_8));
          if (judgeContext != null) judgeContext.markRequested();
          out.write(input.getAsString().getBytes(UTF_8));
          out.flush();
          // A raw byte exercise sends one prompt. EOF delimits it without adding a newline.
          s.shutdownOutput();
          byte[] responseBytes = in.readNBytes(65536);
          if ((judgeContext != null || liveListener != null)
              && responseBytes.length == 0
              && !(expected.isJsonPrimitive() && expected.getAsString().isEmpty())) {
            throw new ClientClosedException("Client đóng kết nối trước khi gửi đáp án");
          }
          return new String(responseBytes, UTF_8);
        }
      case "TCP807":
        check(in.readUTF());
        if (judgeContext != null) judgeContext.markRequested();
        return BankData.exchange(in, data);
      case "TCP2207":
        {
          check(in.readUTF());
          if (judgeContext != null) judgeContext.markRequested();
          var pair = input.getAsJsonArray();
          if (code.equals("0raOHJkT")) {
            data.writeInt(pair.get(0).getAsInt());
            data.writeInt(pair.get(1).getAsInt());
            data.flush();
            return new int[] {in.readInt(), in.readInt()};
          }
          data.writeUTF(pair.get(0).getAsString());
          data.writeInt(pair.get(1).getAsInt());
          data.flush();
          return in.readUTF();
        }
      case "TCP809", "TCP2209":
        {
          var objOut = new ObjectOutputStream(out);
          objOut.flush();
          var objIn = objects(raw);
          Object headerObj = objIn.readObject();
          if (!(headerObj instanceof String headerStr)) {
            throw new ProtocolViolationException("Header phải là chuỗi studentCode;" + code);
          }
          check(headerStr);
          if (judgeContext != null) judgeContext.markRequested();
          objOut.writeObject(objectValue());
          objOut.flush();
          return readObject(objIn);
        }
      case "TCP2211":
        {
          check(frame(in));
          if (judgeContext != null) judgeContext.markRequested();
          String text = input.getAsString();
          int count = code.equals("oyXg5cVh") ? 3 : 2;
          for (int i = 0; i < count; i++) {
            byte[] part =
                text.substring(i * text.length() / count, (i + 1) * text.length() / count)
                    .getBytes(UTF_8);
            data.writeInt(part.length);
            for (int j = 0; j < part.length; j += 5) {
              data.write(part, j, Math.min(5, part.length - j));
              data.flush();
              Thread.sleep(3);
            }
          }
          return frame(in);
        }
      default:
        {
          boolean gzip = protocol.equals("TCP2210");
          OutputStream writer = gzip ? new GZIPOutputStream(out, true) : out;
          writer.flush();
          InputStream reader = gzip ? new GZIPInputStream(raw) : raw;
          check(readLine(reader));
          if (judgeContext != null) judgeContext.markRequested();
          if (meta.has("inputLines")) {
            for (var line : input.getAsJsonArray())
              writer.write((line.getAsString() + "\n").getBytes(UTF_8));
          } else {
            writer.write((input.getAsString() + "\n").getBytes(UTF_8));
          }
          if (gzip) ((GZIPOutputStream) writer).finish();
          writer.flush();
          if (meta.has("answerLines")) {
            var lines = new String[meta.get("answerLines").getAsInt()];
            for (int i = 0; i < lines.length; i++) lines[i] = readLine(reader);
            return lines;
          }
          return readLine(reader);
        }
    }
  }

  static void tcp(int port) throws IOException {
    try (var server = new ServerSocket(port, 20, InetAddress.getByName(HOST))) {
      System.out.println("TCP " + HOST + ":" + port);
      while (true) {
        Socket s = server.accept();
        Runnable handle =
            () -> {
              try (s) {
                s.setSoTimeout(5000);
                grade(exchange(s));
              } catch (SocketTimeoutException e) {
                report("Timeout", "5s");
              } catch (Exception e) {
                report("Protocol Error", e.toString());
              }
            };
        if (sequential) handle.run();
        else Thread.startVirtualThread(handle);
      }
    }
  }

  static void udp(int port) throws Exception {
    record Turn(String id, long time) {}
    Map<SocketAddress, Turn> turns = new HashMap<>();
    try (var socket = new DatagramSocket(port, InetAddress.getByName(HOST))) {
      socket.setSoTimeout(300);
      System.out.println("UDP " + HOST + ":" + port);
      while (true) {
        turns
            .values()
            .removeIf(
                t -> {
                  if (System.nanoTime() - t.time() > 5_000_000_000L) {
                    report("Timeout", t.id());
                    return true;
                  }
                  return false;
                });
        var packet = new DatagramPacket(new byte[65535], 65535);
        try {
          socket.receive(packet);
        } catch (SocketTimeoutException e) {
          continue;
        }
        var peer = packet.getSocketAddress();
        byte[] bytes = Arrays.copyOf(packet.getData(), packet.getLength());
        String text = new String(bytes, UTF_8);
        boolean object = protocol.equals("UDP809") || protocol.equals("UDP2209");
        try {
          if (text.startsWith(";")) {
            check(text.substring(1));
            String id = UUID.randomUUID().toString().substring(0, 8);
            var buffer = new ByteArrayOutputStream();
            buffer.write(id.getBytes(UTF_8));
            if (object) {
              try (var out = new ObjectOutputStream(buffer)) {
                out.writeObject(objectValue());
              }
            } else buffer.write((";" + input.getAsString()).getBytes(UTF_8));
            socket.send(new DatagramPacket(buffer.toByteArray(), buffer.size(), peer));
            if (sequential) turns.clear();
            turns.put(peer, new Turn(id, System.nanoTime()));
          } else {
            var turn = turns.get(peer);
            if (turn == null || !text.startsWith(turn.id() + (object ? "" : ";")))
              throw new IOException("Sai requestId hoặc socket");
            turns.remove(peer);
            grade(
                object
                    ? readObject(objects(new ByteArrayInputStream(bytes, 8, bytes.length - 8)))
                    : text.substring(9));
          }
        } catch (Exception e) {
          report("Protocol Error", e.toString());
        }
      }
    }
  }

  static Registry registry;
  static Remote remote;

  static void rmi() throws Exception {
    System.setProperty("java.rmi.server.hostname", HOST);
    RMIServerSocketFactory local = port -> new ServerSocket(port, 20, InetAddress.getByName(HOST));
    registry = LocateRegistry.createRegistry(1099, null, local);
    remote =
        switch (protocol) {
          case "RMIDataService" -> new DataRemote();
          case "RMICharacterService" -> new CharacterRemote();
          case "RMIByteService" -> new ByteRemote();
          default -> new ObjectRemote();
        };
    registry.rebind(protocol, UnicastRemoteObject.exportObject(remote, 0, null, local));
    System.out.println("RMI " + HOST + ":1099 / " + protocol);
  }

  public static void main(String[] args) throws Exception {
    TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    if (args.length == 0) {
      try (var files = Files.list(Path.of("cases"))) {
        for (Path f : files.sorted().toList()) {
          var o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
          System.out.println(o.get("code") + " " + o.get("protocol") + " " + o.get("task"));
        }
      }
      return;
    }
    load(args);
    if (protocol.startsWith("TCP")) tcp(port);
    else if (protocol.startsWith("UDP")) udp(port);
    else if (protocol.startsWith("RMI")) rmi();
    else {
      Object service = soapService();
      String url = "http://" + HOST + ":2221/" + protocol;
      jakarta.xml.ws.Endpoint.publish(url, service);
      System.out.println(url + "?wsdl");
    }
  }

  static Object soapService() {
    return switch (protocol) {
      case "DataService" -> new DataService();
      case "CharacterService" -> new CharacterService();
      case "ObjectService" -> new ObjectService();
      default -> throw new IllegalArgumentException("Sai dịch vụ");
    };
  }

  static void load(String[] args) throws IOException {
    code = args[0];
    if (!code.matches("[a-zA-Z0-9]{8}")) throw new IllegalArgumentException("Mã gồm 8 ký tự");
    var exercise =
        JsonParser.parseString(Files.readString(Path.of("cases", code + ".json")))
            .getAsJsonObject();
    protocol = exercise.get("protocol").getAsString();
    meta = exercise.has("meta") ? exercise.getAsJsonObject("meta") : new JsonObject();
    boolean socket = protocol.startsWith("TCP") || protocol.startsWith("UDP");
    port = socket ? Integer.parseInt(protocol.substring(3)) : 0;
    if (args.length > 2) {
      if (args.length != 3 || !socket || port > 2209)
        throw new IllegalArgumentException("Chỉ TCP và UDP từ 806 đến 809 hỗ trợ đổi cổng");
      int low = 800 + port % 100;
      int high = low + 1400;
      port = Integer.parseInt(args[2]);
      if (port != low && port != high)
        throw new IllegalArgumentException("Chọn cổng " + low + " hoặc " + high);
    }
    task = exercise.get("task").getAsString();
    tests = exercise.getAsJsonArray("tests");
    sessions.clear();
    sequential = args.length > 1 && args[1].equalsIgnoreCase("all");
    select(args.length == 1 || sequential ? 1 : Integer.parseInt(args[1]));
  }

  static void select(int index) {
    number = index;
    if (number < 1 || number > tests.size())
      throw new IllegalArgumentException("Chọn ca 1.." + tests.size());
    var test = tests.get(number - 1).getAsJsonObject();
    input = test.get("input");
    expected = test.get("expected");
    System.out.println(code + " #" + number + "/" + tests.size() + " " + task);
  }
}
