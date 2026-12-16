import static java.nio.charset.StandardCharsets.UTF_8;

import com.google.gson.*;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.rmi.*;
import java.rmi.registry.*;
import java.rmi.server.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;

public class Lab {
  static final String HOST = "127.0.0.1";
  static final Gson gson =
      new GsonBuilder().setDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX").disableHtmlEscaping().create();
  static String code, protocol, task;
  static int number;
  static JsonElement input, expected;
  static final Set<String> sessions = ConcurrentHashMap.newKeySet();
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
    if (student == null
        || student.isBlank()
        || !code.equals(question)
        || (allowed.containsKey(code)
            && !Arrays.asList(allowed.get(code).split(" ")).contains(method))) {
      report("Protocol Error", method + " / " + question);
      throw new IllegalArgumentException("Sai mã bài hoặc phương thức");
    }
  }

  static void request(String student, String question, String method) {
    validate(student, question, method);
    sessions.add(student);
  }

  static String submit(String student, String question, String method, Object value) {
    validate(student, question, method);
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

  static String grade(Object value) {
    JsonElement actual = gson.toJsonTree(value);
    if (value instanceof ProductY p
        && Math.abs(p.getFinalPrice() - expected.getAsJsonObject().get("finalPrice").getAsDouble())
            < 1e-6) {
      actual.getAsJsonObject().add("finalPrice", expected.getAsJsonObject().get("finalPrice"));
    }
    boolean ok = expected.equals(actual);
    report(ok ? "Accepted" : "Wrong Answer", value);
    return ok ? "AC" : "WA";
  }

  static void check(String header) throws IOException {
    if (header == null || !header.matches("[^;]+;" + code))
      throw new IOException("Cần studentCode;" + code);
  }

  static Object objectValue() {
    return switch (code) {
      case "tvOzGEql" -> gson.fromJson(input, TCP.Laptop.class);
      case "P7XKUXuh" -> gson.fromJson(input, TCP.Customer.class);
      case "pIcOvU0k" -> gson.fromJson(input, UDP.Customer.class);
      default -> gson.fromJson(input, UDP.Student.class);
    };
  }

  static ObjectInputStream objects(InputStream stream) throws IOException {
    var in = new ObjectInputStream(stream);
    in.setObjectInputFilter(
        ObjectInputFilter.Config.createFilter(
            "maxdepth=5;maxrefs=50;maxbytes=65536;TCP.Laptop;TCP.Customer;UDP.Student;UDP.Customer;!*"));
    return in;
  }

  static Object readObject(ObjectInputStream in) throws Exception {
    Object got = in.readObject();
    if (!objectValue().getClass().isInstance(got)) throw new IOException("Sai class");
    return got;
  }

  static String frame(DataInputStream in) throws IOException {
    int size = in.readInt();
    if (size < 0 || size > 65536) throw new IOException("Sai độ dài frame");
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
            if (b == -1 || name.size() > 128) throw new IOException("Thiếu mã");
            name.write(b);
          }
          in.readFully(header, 1, code.length());
          check(name.toString(UTF_8) + ";" + new String(header, 1, code.length(), UTF_8));
          out.write(input.getAsString().getBytes(UTF_8));
          out.flush();
          // A raw byte exercise sends one prompt. EOF delimits it without adding a newline.
          s.shutdownOutput();
          return new String(in.readNBytes(65536), UTF_8);
        }
      case "TCP2207":
        {
          check(in.readUTF());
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
      case "TCP2209":
        {
          var objOut = new ObjectOutputStream(out);
          objOut.flush();
          var objIn = objects(raw);
          check((String) objIn.readObject());
          objOut.writeObject(objectValue());
          objOut.flush();
          return readObject(objIn);
        }
      case "TCP2211":
        {
          check(frame(in));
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
          writer.write((input.getAsString() + "\n").getBytes(UTF_8));
          if (gzip) ((GZIPOutputStream) writer).finish();
          writer.flush();
          String line = readLine(reader);
          return line;
        }
    }
  }

  static void tcp(int port) throws IOException {
    try (var server = new ServerSocket(port, 20, InetAddress.getByName(HOST))) {
      System.out.println("TCP " + HOST + ":" + port);
      while (true) {
        Socket s = server.accept();
        Thread.startVirtualThread(
            () -> {
              try (s) {
                s.setSoTimeout(5000);
                grade(exchange(s));
              } catch (SocketTimeoutException e) {
                report("Timeout", "5s");
              } catch (Exception e) {
                report("Protocol Error", e.toString());
              }
            });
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
        boolean object = port == 2209;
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
    code = args[0];
    if (!code.matches("[a-zA-Z0-9]{8}")) throw new IllegalArgumentException("Mã gồm 8 ký tự");
    var exercise =
        JsonParser.parseString(Files.readString(Path.of("cases", code + ".json")))
            .getAsJsonObject();
    protocol = exercise.get("protocol").getAsString();
    if (args.length > 2) {
      if (args.length != 3 || !Set.of("TCP806", "TCP2206").contains(protocol)
          || !Set.of("806", "2206").contains(args[2])) {
        throw new IllegalArgumentException("Chỉ TCP Byte Stream hỗ trợ chọn cổng 806 hoặc 2206");
      }
      protocol = "TCP" + args[2];
    }
    task = exercise.get("task").getAsString();
    var tests = exercise.getAsJsonArray("tests");
    number = args.length > 1 ? Integer.parseInt(args[1]) : 1;
    if (number < 1 || number > tests.size())
      throw new IllegalArgumentException("Chọn ca 1.." + tests.size());
    var test = tests.get(number - 1).getAsJsonObject();
    input = test.get("input");
    expected = test.get("expected");
    System.out.println(code + " #" + number + "/" + tests.size() + " " + task);
    if (protocol.startsWith("TCP")) tcp(Integer.parseInt(protocol.substring(3)));
    else if (protocol.startsWith("UDP")) udp(Integer.parseInt(protocol.substring(3)));
    else if (protocol.startsWith("RMI")) rmi();
    else {
      Object service =
          switch (protocol) {
            case "DataService" -> new DataService();
            case "CharacterService" -> new CharacterService();
            default -> new ObjectService();
          };
      String url = "http://" + HOST + ":2221/" + protocol;
      jakarta.xml.ws.Endpoint.publish(url, service);
      System.out.println(url + "?wsdl");
    }
  }
}
