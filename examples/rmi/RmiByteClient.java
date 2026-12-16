import RMI.ByteService;
import java.nio.charset.StandardCharsets;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

/** Example AC client for BANK3101 (RMIByteService, port 1099): XOR bytes with cyclic key "PTIT". */
public class RmiByteClient {
  public static void main(String[] args) throws Exception {
    Registry registry = LocateRegistry.getRegistry("127.0.0.1", 1099);
    ByteService service = (ByteService) registry.lookup("RMIByteService");

    byte[] data = service.requestData("B22DCCN001", "BANK3101");
    byte[] key = "PTIT".getBytes(StandardCharsets.US_ASCII);
    byte[] encoded = new byte[data.length];
    for (int i = 0; i < data.length; i++) {
      encoded[i] = (byte) (data[i] ^ key[i % key.length]);
    }

    service.submitData("B22DCCN001", "BANK3101", encoded);
  }
}
