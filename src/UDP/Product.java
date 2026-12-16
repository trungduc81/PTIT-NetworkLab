package UDP;

public class Product implements java.io.Serializable {
  private static final long serialVersionUID = 20161107L;

  public Product() {}

  public Product(String id, String code, String name, int quantity) {
    this.id = id;
    this.code = code;
    this.name = name;
    this.quantity = quantity;
  }

  private String id;

  public String getId() {
    return id;
  }

  public void setId(String id) {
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
