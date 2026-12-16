import jakarta.jws.*;
import java.util.Date;
import java.util.List;

@WebService(targetNamespace = "http://lab.local/", serviceName = "ObjectService")
public class ObjectService {
  public static class Employee {
    public Date startDate;
    public Date endDate;
    public int workingDays;
  }

  public static class Student {
    public String name;
    public float score;
  }

  public static class Order {
    public String customerId;
    public float amount;
    public String status;
  }

  public static class OrderY {
    public String orderId;
    public Date orderDate;
    public String status;
    public String customerId;
  }

  public static class StudentY {
    public String studentId;
    public String name;
    public String subject;
    public float score;
  }

  public static class Project {
    public String projectId;
    public String projectName;
    public float completionPercentage;
    public Date dueDate;
  }

  public static class CustomerY {
    public String customerId;
    public Date lastTransactionDate;
  }

  private <T> T fetch(String student, String code, String method, Class<T> type) {
    Lab.request(student, code, method);
    return Lab.gson.fromJson(Lab.input, type);
  }

  private <T> List<T> fetchList(String student, String code, String method, Class<T> type) {
    Lab.request(student, code, method);
    return Lab.input.getAsJsonArray().asList().stream()
        .map(x -> Lab.gson.fromJson(x, type))
        .toList();
  }

  public ProductY requestProductY(
      @WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode) {
    return fetch(studentCode, qCode, "requestProductY", ProductY.class);
  }

  public String submitProductY(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") ProductY data) {
    return Lab.submit(studentCode, qCode, "submitProductY", data);
  }

  public Employee requestEmployee(
      @WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode) {
    return fetch(studentCode, qCode, "requestEmployee", Employee.class);
  }

  public String submitEmployee(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") Employee data) {
    return Lab.submit(studentCode, qCode, "submitEmployee", data);
  }

  public List<EmployeeY> requestListEmployeeY(
      @WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode) {
    return fetchList(studentCode, qCode, "requestListEmployeeY", EmployeeY.class);
  }

  public String submitListEmployeeY(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") List<EmployeeY> data) {
    return Lab.submit(studentCode, qCode, "submitListEmployeeY", data);
  }

  public List<Student> requestListStudent(
      @WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode) {
    return fetchList(studentCode, qCode, "requestListStudent", Student.class);
  }

  public String submitStudentGroups(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") List<String[]> data) {
    return Lab.submit(studentCode, qCode, "submitStudentGroups", data);
  }

  public List<Order> requestListOrder(
      @WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode) {
    return fetchList(studentCode, qCode, "requestListOrder", Order.class);
  }

  public String submitListOrder(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") List<Order> data) {
    return Lab.submit(studentCode, qCode, "submitListOrder", data);
  }

  public List<OrderY> requestListOrderY(
      @WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode) {
    return fetchList(studentCode, qCode, "requestListOrderY", OrderY.class);
  }

  public String submitListOrderY(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") List<OrderY> data) {
    return Lab.submit(studentCode, qCode, "submitListOrderY", data);
  }

  public List<StudentY> requestListStudentY(
      @WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode) {
    return fetchList(studentCode, qCode, "requestListStudentY", StudentY.class);
  }

  public String submitListStudentY(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") List<StudentY> data) {
    return Lab.submit(studentCode, qCode, "submitListStudentY", data);
  }

  public List<Project> requestListProject(
      @WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode) {
    return fetchList(studentCode, qCode, "requestListProject", Project.class);
  }

  public String submitListProject(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") List<Project> data) {
    return Lab.submit(studentCode, qCode, "submitListProject", data);
  }

  public List<Customer> requestListCustomer(
      @WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode) {
    return fetchList(studentCode, qCode, "requestListCustomer", Customer.class);
  }

  public String submitListCustomer(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") List<Customer> data) {
    return Lab.submit(studentCode, qCode, "submitListCustomer", data);
  }

  public List<CustomerY> requestListCustomerY(
      @WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode) {
    return fetchList(studentCode, qCode, "requestListCustomerY", CustomerY.class);
  }

  public String submitListCustomerY(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") List<CustomerY> data) {
    return Lab.submit(studentCode, qCode, "submitListCustomerY", data);
  }
}
