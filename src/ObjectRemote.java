public class ObjectRemote implements RMI.ObjectService {
  public java.io.Serializable requestObject(String studentCode, String qCode)
      throws java.rmi.RemoteException {
    Lab.request(studentCode, qCode, "requestObject");
    return (java.io.Serializable) Lab.gson.fromJson(Lab.input, RMI.TicketSla.class);
  }

  public void submitObject(String studentCode, String qCode, java.io.Serializable data)
      throws java.rmi.RemoteException {
    Lab.submit(studentCode, qCode, "submitObject", data);
  }
}
