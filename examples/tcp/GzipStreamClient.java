import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Example AC client for 1rsBqGCK (TCP GZIP Stream, port 2210): reverse + '|' + Base64. */
public class GzipStreamClient {
  public static void main(String[] args) throws Exception {
    try (Socket socket = new Socket("127.0.0.1", 2210)) {
      GZIPOutputStream gzOut = new GZIPOutputStream(socket.getOutputStream(), true);
      gzOut.write("B22DCCN001;1rsBqGCK\n".getBytes(StandardCharsets.UTF_8));
      gzOut.flush();

      BufferedReader reader =
          new BufferedReader(
              new InputStreamReader(new GZIPInputStream(socket.getInputStream()), StandardCharsets.UTF_8));
      String input = reader.readLine();
      String reversed = new StringBuilder(input).reverse().toString();
      String b64 = Base64.getEncoder().encodeToString(reversed.getBytes(StandardCharsets.UTF_8));
      String answer = reversed + "|" + b64 + "\n";

      gzOut.write(answer.getBytes(StandardCharsets.UTF_8));
      gzOut.finish();
      gzOut.flush();
    }
  }
}
