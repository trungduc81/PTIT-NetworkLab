public class DataRemote implements RMI.DataService {
  public Object requestData(String studentCode, String qCode) throws java.rmi.RemoteException {
    Lab.request(studentCode, qCode, "requestData");
    return (Object)
        Lab.gson.fromJson(Lab.input, Lab.code.equals("IfI5AxFX") ? int[].class : String.class);
  }

  public void submitData(String studentCode, String qCode, Object data)
      throws java.rmi.RemoteException {
    Lab.submit(studentCode, qCode, "submitData", data);
  }
}
