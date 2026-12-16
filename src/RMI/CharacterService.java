package RMI;

public interface CharacterService extends java.rmi.Remote {
  String requestCharacter(String studentCode, String qCode) throws java.rmi.RemoteException;

  void submitCharacter(String studentCode, String qCode, String data)
      throws java.rmi.RemoteException;
}
