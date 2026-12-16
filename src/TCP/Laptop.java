package TCP;

public class Laptop implements java.io.Serializable {
  private static final long serialVersionUID = 20150711L;

  public Laptop() {}

  public Laptop(int id, String code, String name, int quantity) {
    this.id = id;
    this.code = code;
    this.name = name;
    this.quantity = quantity;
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

  private String name;

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  private int quantity;

  public int getQuantity() {
    return quantity;
  }

  public void setQuantity(int quantity) {
    this.quantity = quantity;
  }
}
