import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** Intentionally hangs forever after connecting (tests TLE verdict & process termination). */
public class TimeoutClient {
  public static void main(String[] args) throws Exception {
    try (Socket socket = new Socket("127.0.0.1", 806)) {
      InputStream is = socket.getInputStream();
      OutputStream os = socket.getOutputStream();

      os.write("B22DCCN001;C89DAB45".getBytes(StandardCharsets.UTF_8));
      os.flush();
      is.readAllBytes();

      while (true) {
        Thread.sleep(500);
      }
    }
  }
}
