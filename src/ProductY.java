public class ProductY implements java.io.Serializable {
  private static final long serialVersionUID = 0L;

  public ProductY() {}

  public ProductY(String name, double price, double taxRate, double discount, double finalPrice) {
    this.name = name;
    this.price = price;
    this.taxRate = taxRate;
    this.discount = discount;
    this.finalPrice = finalPrice;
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

  private double taxRate;

  public double getTaxRate() {
    return taxRate;
  }

  public void setTaxRate(double taxRate) {
    this.taxRate = taxRate;
  }

  private double discount;

  public double getDiscount() {
    return discount;
  }

  public void setDiscount(double discount) {
    this.discount = discount;
  }

  private double finalPrice;

  public double getFinalPrice() {
    return finalPrice;
  }

  public void setFinalPrice(double finalPrice) {
    this.finalPrice = finalPrice;
  }
}
