import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Example AC client for BANK2201 (UDP Character, port 808): most frequent char & 1-based positions. */
public class UdpCharacterClient {
  public static void main(String[] args) throws Exception {
    try (DatagramSocket socket = new DatagramSocket()) {
      InetAddress host = InetAddress.getByName("127.0.0.1");
      byte[] req = ";B22DCCN001;BANK2201".getBytes(StandardCharsets.UTF_8);
      socket.send(new DatagramPacket(req, req.length, host, 808));

      byte[] buf = new byte[65535];
      DatagramPacket resp = new DatagramPacket(buf, buf.length);
      socket.receive(resp);
      String received = new String(resp.getData(), 0, resp.getLength(), StandardCharsets.UTF_8);

      int sep = received.indexOf(';');
      String requestId = received.substring(0, sep);
      String text = received.substring(sep + 1);

      Map<Character, List<Integer>> positions = new LinkedHashMap<>();
      for (int i = 0; i < text.length(); i++) {
        positions.computeIfAbsent(text.charAt(i), k -> new ArrayList<>()).add(i + 1);
      }

      char bestChar = 0;
      List<Integer> bestPos = List.of();
      for (Map.Entry<Character, List<Integer>> entry : positions.entrySet()) {
        if (entry.getValue().size() > bestPos.size()) {
          bestChar = entry.getKey();
          bestPos = entry.getValue();
        }
      }

      StringBuilder ans = new StringBuilder();
      ans.append(bestChar).append(':');
      for (int p : bestPos) {
        ans.append(p).append(',');
      }

      byte[] reply = (requestId + ";" + ans).getBytes(StandardCharsets.UTF_8);
      socket.send(new DatagramPacket(reply, reply.length, host, 808));
    }
  }
}
