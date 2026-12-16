import jakarta.jws.*;
import java.util.List;

@WebService(targetNamespace = "http://lab.local/", serviceName = "CharacterService")
public class CharacterService {
  public String requestString(
      @WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode) {
    Lab.request(studentCode, qCode, "requestString");
    return Lab.gson.fromJson(
        Lab.input, new com.google.gson.reflect.TypeToken<String>() {}.getType());
  }

  public List<Integer> requestCharacter(
      @WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode) {
    Lab.request(studentCode, qCode, "requestCharacter");
    return Lab.gson.fromJson(
        Lab.input, new com.google.gson.reflect.TypeToken<List<Integer>>() {}.getType());
  }

  public List<String> requestStringArray(
      @WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode) {
    Lab.request(studentCode, qCode, "requestStringArray");
    return Lab.gson.fromJson(
        Lab.input, new com.google.gson.reflect.TypeToken<List<String>>() {}.getType());
  }

  public String submitCharacterCharArray(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") List<Integer> data) {
    return Lab.submit(studentCode, qCode, "submitCharacterCharArray", data);
  }

  public String submitString(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") String data) {
    return Lab.submit(studentCode, qCode, "submitString", data);
  }

  public String submitCharacterStringArray(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") List<String> data) {
    return Lab.submit(studentCode, qCode, "submitCharacterStringArray", data);
  }

  public String submitStringArray(
      @WebParam(name = "studentCode") String studentCode,
      @WebParam(name = "qCode") String qCode,
      @WebParam(name = "data") List<String> data) {
    return Lab.submit(studentCode, qCode, "submitStringArray", data);
  }
}
