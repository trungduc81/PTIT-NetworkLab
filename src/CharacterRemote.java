public class CharacterRemote implements RMI.CharacterService {
  public String requestCharacter(String studentCode, String qCode) throws java.rmi.RemoteException {
    Lab.request(studentCode, qCode, "requestCharacter");
    return (String) Lab.gson.fromJson(Lab.input, String.class);
  }

  public void submitCharacter(String studentCode, String qCode, String data)
      throws java.rmi.RemoteException {
    Lab.submit(studentCode, qCode, "submitCharacter", data);
  }
}
