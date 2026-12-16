package UDP;

public class Student implements java.io.Serializable {
  private static final long serialVersionUID = 20171107L;

  public Student() {}

  public Student(String id, String code, String name, String email) {
    this.id = id;
    this.code = code;
    this.name = name;
    this.email = email;
  }

  public Student(String code) {
    this.code = code;
  }

  private String id;

  public String getId() {
    return id;
  }

  public void setId(String id) {
    this.id = id;
  }

  private String code;

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  private String name;

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  private String email;

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }
}
