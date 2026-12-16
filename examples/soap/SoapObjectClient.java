import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebService;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.ws.Service;
import java.net.URI;
import javax.xml.namespace.QName;

/** Example AC client for BANK4301 (SOAP ObjectService, port 2221): compute ProductY.finalPrice. */
public class SoapObjectClient {
  @XmlType(name = "productY", namespace = "http://lab.local/")
  public static class ProductY {
    private String name;
    private double price;
    private double taxRate;
    private double discount;
    private double finalPrice;

    public String getName() {
      return name;
    }

    public void setName(String name) {
      this.name = name;
    }

    public double getPrice() {
      return price;
    }

    public void setPrice(double price) {
      this.price = price;
    }

    public double getTaxRate() {
      return taxRate;
    }

    public void setTaxRate(double taxRate) {
      this.taxRate = taxRate;
    }

    public double getDiscount() {
      return discount;
    }

    public void setDiscount(double discount) {
      this.discount = discount;
    }

    public double getFinalPrice() {
      return finalPrice;
    }

    public void setFinalPrice(double finalPrice) {
      this.finalPrice = finalPrice;
    }
  }

  @WebService(targetNamespace = "http://lab.local/", name = "ObjectService")
  public interface ObjectServicePort {
    @WebMethod
    ProductY requestProductY(
        @WebParam(name = "studentCode") String studentCode,
        @WebParam(name = "qCode") String qCode);

    @WebMethod
    String submitProductY(
        @WebParam(name = "studentCode") String studentCode,
        @WebParam(name = "qCode") String qCode,
        @WebParam(name = "data") ProductY data);
  }

  public static void main(String[] args) throws Exception {
    Service service =
        Service.create(
            URI.create("http://127.0.0.1:2221/ObjectService?wsdl").toURL(),
            new QName("http://lab.local/", "ObjectService"));
    ObjectServicePort port = service.getPort(ObjectServicePort.class);

    ProductY p = port.requestProductY("B22DCCN001", "BANK4301");
    double finalPrice = p.getPrice() * (1.0 + p.getTaxRate() / 100.0) * (1.0 - p.getDiscount() / 100.0);
    p.setFinalPrice(finalPrice);

    port.submitProductY("B22DCCN001", "BANK4301", p);
  }
}
