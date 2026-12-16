import jakarta.jws.*;
import java.util.List;

@WebService(targetNamespace = "http://lab.local/", serviceName = "ObjectService")
public class ObjectService {
  public List<Customer> requestListCustomer(
      @WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode) {
    Lab.request(studentCode, qCode, "requestListCustomer");
    return Lab.gson.fromJson(
        Lab.input, new com.google.gson.reflect.TypeToken<List<Customer>>() {}.getType());
  }

  public ProductY requestProductY(
      @WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode) {
    Lab.request(studentCode, qCode, "requestProductY");
    return Lab.gson.fromJson(
        Lab.input, new com.google.gson.reflect.TypeToken<ProductY>() {}.getType());
  }

  public List<EmployeeY> requestListEmployeeY(
      @WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode) {
    Lab.request(studentCode, qCode, "requestListEmployeeY");
    return Lab.gson.fromJson(
        Lab.input, new com.google.gson.reflect.TypeToken<List<EmployeeY>>() {}.getType());
  }

  public String submitListCustomer(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") List<Customer> data) {
    return Lab.submit(studentCode, qCode, "submitListCustomer", data);
  }

  public String submitProductY(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") ProductY data) {
    return Lab.submit(studentCode, qCode, "submitProductY", data);
  }

  public String submitListEmployeeY(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") List<EmployeeY> data) {
    return Lab.submit(studentCode, qCode, "submitListEmployeeY", data);
  }
}
