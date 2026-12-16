package RMI;

public class TicketSla implements java.io.Serializable {
  private static final long serialVersionUID = 20260517L;

  public TicketSla() {}

  public TicketSla(String ticketId, String priority, int openedHoursAgo) {
    this.ticketId = ticketId;
    this.priority = priority;
    this.openedHoursAgo = openedHoursAgo;
  }

  private String ticketId;

  public String getTicketId() {
    return ticketId;
  }

  public void setTicketId(String ticketId) {
    this.ticketId = ticketId;
  }

  private String priority;

  public String getPriority() {
    return priority;
  }

  public void setPriority(String priority) {
    this.priority = priority;
  }

  private int openedHoursAgo;

  public int getOpenedHoursAgo() {
    return openedHoursAgo;
  }

  public void setOpenedHoursAgo(int openedHoursAgo) {
    this.openedHoursAgo = openedHoursAgo;
  }

  private boolean breached;

  public boolean isBreached() {
    return breached;
  }

  public void setBreached(boolean breached) {
    this.breached = breached;
  }

  private String action;

  public String getAction() {
    return action;
  }

  public void setAction(String action) {
    this.action = action;
  }
}
