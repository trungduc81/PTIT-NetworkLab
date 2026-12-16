import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Example AC client for BANK1301 (TCP Character Stream, port 808): filter .edu domains. */
public class CharacterStreamClient {
  public static void main(String[] args) throws Exception {
    try (Socket socket = new Socket("127.0.0.1", 808)) {
      BufferedReader reader =
          new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
      BufferedWriter writer =
          new BufferedWriter(
              new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));

      writer.write("B22DCCN001;BANK1301");
      writer.newLine();
      writer.flush();

      String line = reader.readLine();
      List<String> eduDomains = new ArrayList<>();
      if (line != null && !line.isEmpty()) {
        for (String domain : line.split(", ")) {
          if (domain.endsWith(".edu")) {
            eduDomains.add(domain);
          }
        }
      }

      writer.write(String.join(", ", eduDomains));
      writer.newLine();
      writer.flush();
    }
  }
}
