import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebService;
import jakarta.xml.ws.Service;
import java.net.URI;
import java.util.List;
import javax.xml.namespace.QName;

/** Example AC client for BANK4101 (SOAP DataService, port 2221): sum of integers. */
public class SoapDataClient {
  @WebService(targetNamespace = "http://lab.local/", name = "DataService")
  public interface DataServicePort {
    @WebMethod
    List<Integer> getData(
        @WebParam(name = "studentCode") String studentCode,
        @WebParam(name = "qCode") String qCode);

    @WebMethod
    String submitDataInt(
        @WebParam(name = "studentCode") String studentCode,
        @WebParam(name = "qCode") String qCode,
        @WebParam(name = "data") int data);
  }

  public static void main(String[] args) throws Exception {
    Service service =
        Service.create(
            URI.create("http://127.0.0.1:2221/DataService?wsdl").toURL(),
            new QName("http://lab.local/", "DataService"));
    DataServicePort port = service.getPort(DataServicePort.class);

    List<Integer> numbers = port.getData("B22DCCN001", "BANK4101");
    int sum = 0;
    for (int v : numbers) {
      sum += v;
    }

    port.submitDataInt("B22DCCN001", "BANK4101", sum);
  }
}
