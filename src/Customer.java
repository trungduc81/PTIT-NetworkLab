public class Customer implements java.io.Serializable {
  private static final long serialVersionUID = 0L;

  public Customer() {}

  public Customer(String customerId, String location, int purchaseCount, float totalSpent) {
    this.customerId = customerId;
    this.location = location;
    this.purchaseCount = purchaseCount;
    this.totalSpent = totalSpent;
  }

  private String customerId;

  public String getCustomerId() {
    return customerId;
  }

  public void setCustomerId(String customerId) {
    this.customerId = customerId;
  }

  private String location;

  public String getLocation() {
    return location;
  }

  public void setLocation(String location) {
    this.location = location;
  }

  private int purchaseCount;

  public int getPurchaseCount() {
    return purchaseCount;
  }

  public void setPurchaseCount(int purchaseCount) {
    this.purchaseCount = purchaseCount;
  }

  private float totalSpent;

  public float getTotalSpent() {
    return totalSpent;
  }

  public void setTotalSpent(float totalSpent) {
    this.totalSpent = totalSpent;
  }
}
