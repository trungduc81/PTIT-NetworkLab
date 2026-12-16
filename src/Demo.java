import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.stream.Collectors;

public class Demo {
  public static void main(String[] args) throws IOException {
    try (Socket s = new Socket("127.0.0.1", 2208)) {
      var in =
          new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
      var out = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8);
      out.println("SV01;2Erk4uHa");
      String domains = in.readLine();
      String answer =
          Arrays.stream(domains.split(", "))
              .filter(d -> d.endsWith(".edu"))
              .collect(Collectors.joining(", "));
      System.out.println(domains + " -> " + answer);
      out.println(answer);
    }
  }
}
