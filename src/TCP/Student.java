package TCP;

public class Student implements java.io.Serializable {
  private static final long serialVersionUID = 20151107L;

  public Student() {}

  public Student(int id, String code, float gpa, String gpaLetter) {
    this.id = id;
    this.code = code;
    this.gpa = gpa;
    this.gpaLetter = gpaLetter;
  }

  private int id;

  public int getId() {
    return id;
  }

  public void setId(int id) {
    this.id = id;
  }

  private String code;

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  private float gpa;

  public float getGpa() {
    return gpa;
  }

  public void setGpa(float gpa) {
    this.gpa = gpa;
  }

  private String gpaLetter;

  public String getGpaLetter() {
    return gpaLetter;
  }

  public void setGpaLetter(String gpaLetter) {
    this.gpaLetter = gpaLetter;
  }
}
