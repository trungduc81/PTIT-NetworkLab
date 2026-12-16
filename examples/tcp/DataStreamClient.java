import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.Socket;

/** Example AC client for BANK1201 (TCP Data Stream, port 807): sum and product of two ints. */
public class DataStreamClient {
  public static void main(String[] args) throws Exception {
    try (Socket socket = new Socket("127.0.0.1", 807)) {
      DataInputStream in = new DataInputStream(socket.getInputStream());
      DataOutputStream out = new DataOutputStream(socket.getOutputStream());

      out.writeUTF("B22DCCN001;BANK1201");
      out.flush();

      int a = in.readInt();
      int b = in.readInt();

      out.writeInt(a + b);
      out.writeInt(a * b);
      out.flush();
    }
  }
}
