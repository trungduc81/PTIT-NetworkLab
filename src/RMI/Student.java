package RMI;

public class Student implements java.io.Serializable {
  private static final long serialVersionUID = 20241130L;

  public Student() {}

  public Student(int id, String name, int enrollmentYear) {
    this.id = String.valueOf(id);
    this.name = name;
    this.enrollmentYear = enrollmentYear;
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

  private int enrollmentYear;

  public int getEnrollmentYear() {
    return enrollmentYear;
  }

  public void setEnrollmentYear(int enrollmentYear) {
    this.enrollmentYear = enrollmentYear;
  }

  private String code;

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }
}
