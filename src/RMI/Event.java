package RMI;

public class Event implements java.io.Serializable {
  private static final long serialVersionUID = 20241131L;

  public Event() {}

  public Event(int id, String eventName, String eventDate, int expectedAttendance) {
    this.id = String.valueOf(id);
    this.eventName = eventName;
    this.eventDate = eventDate;
    this.expectedAttendance = expectedAttendance;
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

  private String eventDate;

  public String getEventDate() {
    return eventDate;
  }

  public void setEventDate(String eventDate) {
    this.eventDate = eventDate;
  }

  private int expectedAttendance;

  public int getExpectedAttendance() {
    return expectedAttendance;
  }

  public void setExpectedAttendance(int expectedAttendance) {
    this.expectedAttendance = expectedAttendance;
  }

  private String eventCode;

  public String getEventCode() {
    return eventCode;
  }

  public void setEventCode(String eventCode) {
    this.eventCode = eventCode;
  }
}
