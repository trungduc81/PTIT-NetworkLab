import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** Intentionally sends wrong question code to trigger Protocol Error (PE). */
public class WrongCodeClient {
  public static void main(String[] args) throws Exception {
    try (Socket socket = new Socket("127.0.0.1", 806)) {
      OutputStream os = socket.getOutputStream();
      os.write("B22DCCN001;WRONGCOD".getBytes(StandardCharsets.UTF_8));
      os.flush();
      socket.getInputStream().readAllBytes();
    }
  }
}
