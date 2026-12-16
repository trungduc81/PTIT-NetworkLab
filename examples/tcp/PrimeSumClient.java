import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** Example AC client for C89DAB45 (TCP Byte Stream, port 806). */
public class PrimeSumClient {
  private static boolean isPrime(int n) {
    if (n < 2) return false;
    if (n == 2) return true;
    if (n % 2 == 0) return false;
    for (int i = 3; (long) i * i <= n; i += 2) {
      if (n % i == 0) return false;
    }
    return true;
  }

  public static void main(String[] args) throws Exception {
    try (Socket socket = new Socket("127.0.0.1", 806)) {
      InputStream is = socket.getInputStream();
      OutputStream os = socket.getOutputStream();

      String request = "B22DCCN001;C89DAB45";
      os.write(request.getBytes(StandardCharsets.UTF_8));
      os.flush();

      String data = new String(is.readAllBytes(), StandardCharsets.UTF_8);
      long sum = 0;
      for (String s : data.split(",")) {
        int n = Integer.parseInt(s.trim());
        if (isPrime(n)) {
          sum += n;
        }
      }

      os.write(String.valueOf(sum).getBytes(StandardCharsets.UTF_8));
      os.flush();
    }
  }
}
