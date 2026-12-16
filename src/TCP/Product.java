package TCP;

public class Product implements java.io.Serializable {
  private static final long serialVersionUID = 20231107L;

  public Product() {}

  public Product(int id, String name, double price, int discount) {
    this.id = id;
    this.name = name;
    this.price = price;
    this.discount = discount;
  }

  private int id;

  public int getId() {
    return id;
  }

  public void setId(int id) {
    this.id = id;
  }

  private String name;

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  private double price;

  public double getPrice() {
    return price;
  }

  public void setPrice(double price) {
    this.price = price;
  }

  private int discount;

  public int getDiscount() {
    return discount;
  }

  public void setDiscount(int discount) {
    this.discount = discount;
  }
}
