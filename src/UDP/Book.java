package UDP;

public class Book implements java.io.Serializable {
  private static final long serialVersionUID = 20251107L;

  public Book() {}

  public Book(String id, String title, String author, String isbn, String publishDate) {
    this.id = id;
    this.title = title;
    this.author = author;
    this.isbn = isbn;
    this.publishDate = publishDate;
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

  private String isbn;

  public String getIsbn() {
    return isbn;
  }

  public void setIsbn(String isbn) {
    this.isbn = isbn;
  }

  private String publishDate;

  public String getPublishDate() {
    return publishDate;
  }

  public void setPublishDate(String publishDate) {
    this.publishDate = publishDate;
  }
}
