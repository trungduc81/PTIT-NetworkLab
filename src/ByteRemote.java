public class ByteRemote implements RMI.ByteService {
  public byte[] requestData(String studentCode, String qCode) throws java.rmi.RemoteException {
    Lab.request(studentCode, qCode, "requestData");
    return (byte[]) Lab.gson.fromJson(Lab.input, byte[].class);
  }

  public void submitData(String studentCode, String qCode, byte[] data)
      throws java.rmi.RemoteException {
    Lab.submit(studentCode, qCode, "submitData", data);
  }
}
