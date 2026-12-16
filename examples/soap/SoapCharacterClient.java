import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebService;
import jakarta.xml.ws.Service;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.xml.namespace.QName;

/** Example AC client for BANK4201 (SOAP CharacterService, port 2221): sort character codes. */
public class SoapCharacterClient {
  @WebService(targetNamespace = "http://lab.local/", name = "CharacterService")
  public interface CharacterServicePort {
    @WebMethod
    List<Integer> requestCharacter(
        @WebParam(name = "studentCode") String studentCode,
        @WebParam(name = "qCode") String qCode);

    @WebMethod
    String submitCharacterCharArray(
        @WebParam(name = "studentCode") String studentCode,
        @WebParam(name = "qCode") String qCode,
        @WebParam(name = "data") List<Integer> data);
  }

  public static void main(String[] args) throws Exception {
    Service service =
        Service.create(
            URI.create("http://127.0.0.1:2221/CharacterService?wsdl").toURL(),
            new QName("http://lab.local/", "CharacterService"));
    CharacterServicePort port = service.getPort(CharacterServicePort.class);

    List<Integer> chars = new ArrayList<>(port.requestCharacter("B22DCCN001", "BANK4201"));
    Collections.sort(chars);

    port.submitCharacterCharArray("B22DCCN001", "BANK4201", chars);
  }
}
