import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Example AC client for BANK2101 (UDP Data, port 807): missing integers in 1..n. */
public class UdpDataClient {
  public static void main(String[] args) throws Exception {
    try (DatagramSocket socket = new DatagramSocket()) {
      InetAddress host = InetAddress.getByName("127.0.0.1");
      byte[] req = ";B22DCCN001;BANK2101".getBytes(StandardCharsets.UTF_8);
      socket.send(new DatagramPacket(req, req.length, host, 807));

      byte[] buf = new byte[65535];
      DatagramPacket resp = new DatagramPacket(buf, buf.length);
      socket.receive(resp);
      String received = new String(resp.getData(), 0, resp.getLength(), StandardCharsets.UTF_8);

      String[] parts = received.split(";", 3);
      String requestId = parts[0];
      int n = Integer.parseInt(parts[1].trim());
      Set<Integer> present = new HashSet<>();
      if (parts.length == 3 && !parts[2].isBlank()) {
        for (String num : parts[2].split(",")) {
          if (!num.isBlank()) {
            present.add(Integer.parseInt(num.trim()));
          }
        }
      }

      List<String> missing = new ArrayList<>();
      for (int i = 1; i <= n; i++) {
        if (!present.contains(i)) {
          missing.add(String.valueOf(i));
        }
      }

      String reply = requestId + ";" + String.join(",", missing);
      byte[] replyBytes = reply.getBytes(StandardCharsets.UTF_8);
      socket.send(new DatagramPacket(replyBytes, replyBytes.length, host, 807));
    }
  }
}
