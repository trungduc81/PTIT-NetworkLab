import RMI.CharacterService;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

/** Example AC client for BANK3301 (RMICharacterService, port 1099): Caesar decode shift len % 7. */
public class RmiCharacterClient {
  public static void main(String[] args) throws Exception {
    Registry registry = LocateRegistry.getRegistry("127.0.0.1", 1099);
    CharacterService service = (CharacterService) registry.lookup("RMICharacterService");

    String text = service.requestCharacter("B22DCCN001", "BANK3301");
    int shift = text.length() % 7;
    StringBuilder out = new StringBuilder(text.length());
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      if (c >= 'A' && c <= 'Z') {
        out.append((char) ('A' + (c - 'A' - shift + 26) % 26));
      } else if (c >= 'a' && c <= 'z') {
        out.append((char) ('a' + (c - 'a' - shift + 26) % 26));
      } else {
        out.append(c);
      }
    }

    service.submitCharacter("B22DCCN001", "BANK3301", out.toString());
  }
}
