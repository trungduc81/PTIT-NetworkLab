import TCP.Student;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

/** Example AC client for BANK1401 (TCP Object Stream, port 809): compute gpaLetter for Student. */
public class ObjectStreamClient {
  public static void main(String[] args) throws Exception {
    try (Socket socket = new Socket("127.0.0.1", 809)) {
      ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
      out.flush();
      ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

      out.writeObject("B22DCCN001;BANK1401");
      out.flush();

      Student student = (Student) in.readObject();
      float gpa = student.getGpa();
      String letter;
      if (gpa > 3.7f) letter = "A";
      else if (gpa > 3.0f) letter = "B";
      else if (gpa > 2.0f) letter = "C";
      else if (gpa > 1.0f) letter = "D";
      else letter = "F";

      student.setGpaLetter(letter);
      out.writeObject(student);
      out.flush();
    }
  }
}
