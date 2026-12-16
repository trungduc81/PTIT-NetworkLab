package RMI;

public class Book implements java.io.Serializable {
  private static final long serialVersionUID = 20241123L;

  public Book() {}

  public Book(int id, String title, String author, int yearPublished, int pageCount) {
    this.id = String.valueOf(id);
    this.title = title;
    this.author = author;
    this.yearPublished = yearPublished;
    this.pageCount = pageCount;
  }

  private String id;

  public String getId() {
    return id;
  }

  public void setId(String id) {
    this.id = id;
  }

  private String title;

  public String getTitle() {
    return title;
  }

  public void setTitle(String title) {
    this.title = title;
  }

  private String author;

  public String getAuthor() {
    return author;
  }

  public void setAuthor(String author) {
    this.author = author;
  }

  private int yearPublished;

  public int getYearPublished() {
    return yearPublished;
  }

  public void setYearPublished(int yearPublished) {
    this.yearPublished = yearPublished;
  }

  private int pageCount;

  public int getPageCount() {
    return pageCount;
  }

  public void setPageCount(int pageCount) {
    this.pageCount = pageCount;
  }

  private String code;

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }
}
