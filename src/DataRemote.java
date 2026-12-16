public class DataRemote implements RMI.DataService {
  public Object requestData(String studentCode, String qCode) throws java.rmi.RemoteException {
    Lab.request(studentCode, qCode, "requestData");
    if (Lab.input.isJsonArray()) return Lab.gson.fromJson(Lab.input, int[].class);
    if (Lab.input.getAsJsonPrimitive().isNumber()) return Lab.input.getAsInt();
    return Lab.input.getAsString();
  }

  public void submitData(String studentCode, String qCode, Object data)
      throws java.rmi.RemoteException {
    Lab.submit(studentCode, qCode, "submitData", data);
  }
}
