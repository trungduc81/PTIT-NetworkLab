import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** Intentionally throws ArithmeticException after reading data from server (tests RE verdict). */
public class RuntimeErrorClient {
  public static void main(String[] args) throws Exception {
    try (Socket socket = new Socket("127.0.0.1", 806)) {
      InputStream is = socket.getInputStream();
      OutputStream os = socket.getOutputStream();

      os.write("B22DCCN001;C89DAB45".getBytes(StandardCharsets.UTF_8));
      os.flush();

      String data = new String(is.readAllBytes(), StandardCharsets.UTF_8);
      System.out.println("Received: " + data);
      int divisor = data.length() - data.length();
      int boom = 100 / divisor; // Triggers ArithmeticException: / by zero
      os.write(String.valueOf(boom).getBytes(StandardCharsets.UTF_8));
      os.flush();
    }
  }
}
