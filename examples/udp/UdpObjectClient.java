import UDP.Student;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Example AC client for BANK2301 (UDP Object, port 809): normalize Student name & generate email. */
public class UdpObjectClient {
  public static void main(String[] args) throws Exception {
    try (DatagramSocket socket = new DatagramSocket()) {
      InetAddress host = InetAddress.getByName("127.0.0.1");
      byte[] req = ";B22DCCN001;BANK2301".getBytes(StandardCharsets.UTF_8);
      socket.send(new DatagramPacket(req, req.length, host, 809));

      byte[] buf = new byte[65535];
      DatagramPacket resp = new DatagramPacket(buf, buf.length);
      socket.receive(resp);

      byte[] requestId = new byte[8];
      System.arraycopy(resp.getData(), 0, requestId, 0, 8);

      Student student;
      try (ObjectInputStream ois =
          new ObjectInputStream(new ByteArrayInputStream(resp.getData(), 8, resp.getLength() - 8))) {
        student = (Student) ois.readObject();
      }

      String[] words = student.getName().trim().split("\\s+");
      StringBuilder normalized = new StringBuilder();
      for (int i = 0; i < words.length; i++) {
        if (i > 0) normalized.append(' ');
        String w = words[i].toLowerCase(Locale.ROOT);
        normalized.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
      }
      student.setName(normalized.toString());

      StringBuilder email = new StringBuilder(words[words.length - 1].toLowerCase(Locale.ROOT));
      for (int i = 0; i < words.length - 1; i++) {
        email.append(Character.toLowerCase(words[i].charAt(0)));
      }
      email.append("@ptit.edu.vn");
      student.setEmail(email.toString());

      ByteArrayOutputStream baos = new ByteArrayOutputStream();
      baos.write(requestId);
      try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
        oos.writeObject(student);
      }
      byte[] reply = baos.toByteArray();
      socket.send(new DatagramPacket(reply, reply.length, host, 809));
    }
  }
}
