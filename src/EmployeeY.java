public class EmployeeY implements java.io.Serializable {
  private static final long serialVersionUID = 0L;

  public EmployeeY() {}

  public EmployeeY(String name, java.util.Date startDate) {
    this.name = name;
    this.startDate = startDate;
  }

  private String name;

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  private java.util.Date startDate;

  public java.util.Date getStartDate() {
    return startDate;
  }

  public void setStartDate(java.util.Date startDate) {
    this.startDate = startDate;
  }
}
