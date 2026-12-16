package UDP;

public class Customer implements java.io.Serializable {
  private static final long serialVersionUID = 20151107L;

  public Customer() {}

  public Customer(String id, String code, String name, String dayOfBirth, String userName) {
    this.id = id;
    this.code = code;
    this.name = name;
    this.dayOfBirth = dayOfBirth;
    this.userName = userName;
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

  private String dayOfBirth;

  public String getDayOfBirth() {
    return dayOfBirth;
  }

  public void setDayOfBirth(String dayOfBirth) {
    this.dayOfBirth = dayOfBirth;
  }

  private String userName;

  public String getUserName() {
    return userName;
  }

  public void setUserName(String userName) {
    this.userName = userName;
  }
}
