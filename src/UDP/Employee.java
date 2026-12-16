package UDP;

public class Employee implements java.io.Serializable {
  private static final long serialVersionUID = 20261107L;

  public Employee() {}

  public Employee(String id, String name, double salary, String hireDate) {
    this.id = id;
    this.name = name;
    this.salary = salary;
    this.hireDate = hireDate;
  }

  private String id;

  public String getId() {
    return id;
  }

  public void setId(String id) {
    this.id = id;
  }

  private String name;

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  private double salary;

  public double getSalary() {
    return salary;
  }

  public void setSalary(double salary) {
    this.salary = salary;
  }

  private String hireDate;

  public String getHireDate() {
    return hireDate;
  }

  public void setHireDate(String hireDate) {
    this.hireDate = hireDate;
  }
}
