package RMI;

public interface DataService extends java.rmi.Remote {
  Object requestData(String studentCode, String qCode) throws java.rmi.RemoteException;

  void submitData(String studentCode, String qCode, Object data) throws java.rmi.RemoteException;
}
