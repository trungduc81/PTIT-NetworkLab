import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** Connects, receives input, prints answer to stdout, but closes socket without sending (PE). */
public class CloseEarlyClient {
  public static void main(String[] args) throws Exception {
    try (Socket socket = new Socket("127.0.0.1", 806)) {
      InputStream is = socket.getInputStream();
      OutputStream os = socket.getOutputStream();

      os.write("B22DCCN001;C89DAB45".getBytes(StandardCharsets.UTF_8));
      os.flush();

      String data = new String(is.readAllBytes(), StandardCharsets.UTF_8);
      System.out.println("Read data but closing without sending: " + data);
    }
  }
}
