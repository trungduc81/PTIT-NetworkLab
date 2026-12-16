package RMI;

public class Employee implements java.io.Serializable {
  private static final long serialVersionUID = 20241119L;

  public Employee() {}

  public Employee(int id, String name, double baseSalary, int experienceYears) {
    this.id = String.valueOf(id);
    this.name = name;
    this.baseSalary = baseSalary;
    this.experienceYears = experienceYears;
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

  private double baseSalary;

  public double getBaseSalary() {
    return baseSalary;
  }

  public void setBaseSalary(double baseSalary) {
    this.baseSalary = baseSalary;
  }

  private int experienceYears;

  public int getExperienceYears() {
    return experienceYears;
  }

  public void setExperienceYears(int experienceYears) {
    this.experienceYears = experienceYears;
  }

  private double finalSalary;

  public double getFinalSalary() {
    return finalSalary;
  }

  public void setFinalSalary(double finalSalary) {
    this.finalSalary = finalSalary;
  }
}
