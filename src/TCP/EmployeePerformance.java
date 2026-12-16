package TCP;

import java.util.List;

public class EmployeePerformance implements java.io.Serializable {
  private static final long serialVersionUID = 20220915L;

  public EmployeePerformance() {}

  public EmployeePerformance(
      int id, String name, List<Integer> monthlyScores, float avgScore, String rating) {
    this.id = id;
    this.name = name;
    this.monthlyScores = monthlyScores;
    this.avgScore = avgScore;
    this.rating = rating;
  }

  private int id;

  public int getId() {
    return id;
  }

  public void setId(int id) {
    this.id = id;
  }

  private String name;

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  private List<Integer> monthlyScores;

  public List<Integer> getMonthlyScores() {
    return monthlyScores;
  }

  public void setMonthlyScores(List<Integer> monthlyScores) {
    this.monthlyScores = monthlyScores;
  }

  private float avgScore;

  public float getAvgScore() {
    return avgScore;
  }

  public void setAvgScore(float avgScore) {
    this.avgScore = avgScore;
  }

  private String rating;

  public String getRating() {
    return rating;
  }

  public void setRating(String rating) {
    this.rating = rating;
  }
}
