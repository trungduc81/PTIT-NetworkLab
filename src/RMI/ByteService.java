package RMI;

public interface ByteService extends java.rmi.Remote {
  byte[] requestData(String studentCode, String qCode) throws java.rmi.RemoteException;

  void submitData(String studentCode, String qCode, byte[] data) throws java.rmi.RemoteException;
}
