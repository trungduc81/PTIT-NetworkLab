package TCP;

public class Address implements java.io.Serializable {
  private static final long serialVersionUID = 20180801L;

  public Address() {}

  public Address(int id, String code, String addressLine, String city, String postalCode) {
    this.id = id;
    this.code = code;
    this.addressLine = addressLine;
    this.city = city;
    this.postalCode = postalCode;
  }

  private int id;

  public int getId() {
    return id;
  }

  public void setId(int id) {
    this.id = id;
  }

  private String code;

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  private String addressLine;

  public String getAddressLine() {
    return addressLine;
  }

  public void setAddressLine(String addressLine) {
    this.addressLine = addressLine;
  }

  private String city;

  public String getCity() {
    return city;
  }

  public void setCity(String city) {
    this.city = city;
  }

  private String postalCode;

  public String getPostalCode() {
    return postalCode;
  }

  public void setPostalCode(String postalCode) {
    this.postalCode = postalCode;
  }
}
