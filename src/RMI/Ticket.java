package RMI;

public class Ticket implements java.io.Serializable {
  private static final long serialVersionUID = 20241133L;

  public Ticket() {}

  public Ticket(int id, String eventName, String saleDate) {
    this.id = String.valueOf(id);
    this.eventName = eventName;
    this.saleDate = saleDate;
  }

  private String id;

  public String getId() {
    return id;
  }

  public void setId(String id) {
    this.id = id;
  }

  private String eventName;

  public String getEventName() {
    return eventName;
  }

  public void setEventName(String eventName) {
    this.eventName = eventName;
  }

  private String saleDate;

  public String getSaleDate() {
    return saleDate;
  }

  public void setSaleDate(String saleDate) {
    this.saleDate = saleDate;
  }

  private String ticketCode;

  public String getTicketCode() {
    return ticketCode;
  }

  public void setTicketCode(String ticketCode) {
    this.ticketCode = ticketCode;
  }
}
