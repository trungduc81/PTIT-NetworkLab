import jakarta.jws.*;
import java.util.List;

@WebService(targetNamespace = "http://lab.local/", serviceName = "DataService")
public class DataService {
  public List<Integer> getData(
      @WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode) {
    Lab.request(studentCode, qCode, "getData");
    return Lab.gson.fromJson(
        Lab.input, new com.google.gson.reflect.TypeToken<List<Integer>>() {}.getType());
  }

  public String submitDataString(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") String data) {
    return Lab.submit(studentCode, qCode, "submitDataString", data);
  }

  public String submitDataInt(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") int data) {
    return Lab.submit(studentCode, qCode, "submitDataInt", data);
  }

  public String submitDataStringArray(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") List<String> data) {
    return Lab.submit(studentCode, qCode, "submitDataStringArray", data);
  }
}
