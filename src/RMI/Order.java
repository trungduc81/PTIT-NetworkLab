package RMI;

public class Order implements java.io.Serializable {
  private static final long serialVersionUID = 20241132L;

  public Order() {}

  public Order(int id, String customerCode, String orderDate, String shippingType) {
    this.id = String.valueOf(id);
    this.customerCode = customerCode;
    this.orderDate = orderDate;
    this.shippingType = shippingType;
  }

  private String id;

  public String getId() {
    return id;
  }

  public void setId(String id) {
    this.id = id;
  }

  private String customerCode;

  public String getCustomerCode() {
    return customerCode;
  }

  public void setCustomerCode(String customerCode) {
    this.customerCode = customerCode;
  }

  private String orderDate;

  public String getOrderDate() {
    return orderDate;
  }

  public void setOrderDate(String orderDate) {
    this.orderDate = orderDate;
  }

  private String shippingType;

  public String getShippingType() {
    return shippingType;
  }

  public void setShippingType(String shippingType) {
    this.shippingType = shippingType;
  }

  private String orderCode;

  public String getOrderCode() {
    return orderCode;
  }

  public void setOrderCode(String orderCode) {
    this.orderCode = orderCode;
  }
}
