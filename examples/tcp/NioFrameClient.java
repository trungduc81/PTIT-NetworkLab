import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Example AC client for SvjNDZXg (TCP NIO / Frame, port 2211): join 2 JSON frames. */
public class NioFrameClient {
  private static String readFrame(DataInputStream in) throws Exception {
    int len = in.readInt();
    byte[] bytes = new byte[len];
    in.readFully(bytes);
    return new String(bytes, StandardCharsets.UTF_8);
  }

  private static void writeFrame(DataOutputStream out, String text) throws Exception {
    byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
    out.writeInt(bytes.length);
    out.write(bytes);
    out.flush();
  }

  private static String extractString(String json, String key) {
    Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
    return m.find() ? m.group(1) : "";
  }

  private static boolean extractBool(String json, String key) {
    Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*(true|false)").matcher(json);
    return m.find() && Boolean.parseBoolean(m.group(1));
  }

  public static void main(String[] args) throws Exception {
    try (Socket socket = new Socket("127.0.0.1", 2211)) {
      DataInputStream in = new DataInputStream(socket.getInputStream());
      DataOutputStream out = new DataOutputStream(socket.getOutputStream());

      writeFrame(out, "B22DCCN001;SvjNDZXg");

      String json = readFrame(in) + readFrame(in);
      String event = extractString(json, "event");
      String user = extractString(json, "user");
      int ok = extractBool(json, "ok") ? 1 : 0;

      writeFrame(out, "event=" + event + ";user=" + user + ";ok=" + ok);
    }
  }
}
