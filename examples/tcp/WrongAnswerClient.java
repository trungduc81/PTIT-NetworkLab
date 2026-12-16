import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Intentionally buggy client for C89DAB45: treats 2 as non-prime so some testcases pass (AC)
 * and testcases containing 2 fail (WA).
 */
public class WrongAnswerClient {
  private static boolean buggyIsPrime(int n) {
    if (n <= 2) return false; // Bug: skips prime number 2
    for (int i = 2; (long) i * i <= n; i++) {
      if (n % i == 0) return false;
    }
    return true;
  }

  public static void main(String[] args) throws Exception {
    try (Socket socket = new Socket("127.0.0.1", 806)) {
      InputStream is = socket.getInputStream();
      OutputStream os = socket.getOutputStream();

      os.write("B22DCCN001;C89DAB45".getBytes(StandardCharsets.UTF_8));
      os.flush();

      String data = new String(is.readAllBytes(), StandardCharsets.UTF_8);
      long sum = 0;
      for (String s : data.split(",")) {
        int n = Integer.parseInt(s.trim());
        if (buggyIsPrime(n)) {
          sum += n;
        }
      }
      System.out.println("Input: " + data + " -> Sum: " + sum);
      os.write(String.valueOf(sum).getBytes(StandardCharsets.UTF_8));
      os.flush();
    }
  }
}
