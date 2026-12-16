import com.google.gson.JsonElement;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** TCP Data Stream exercises. The field order in each fixture is from the client's perspective. */
final class BankData {
  private BankData() {}

  private static void send(DataOutputStream out, String type, JsonElement value)
      throws IOException {
    switch (type) {
      case "UTF" -> out.writeUTF(value.getAsString());
      case "int" -> out.writeInt(value.getAsInt());
      case "ints" -> {
        var numbers = value.getAsJsonArray();
        out.writeInt(numbers.size());
        for (var number : numbers) out.writeInt(number.getAsInt());
      }
      default -> throw new IOException("Kiểu dữ liệu đầu vào không hợp lệ " + type);
    }
  }

  static Object exchange(DataInputStream in, DataOutputStream out) throws IOException {
    String[] input = Lab.meta.get("dataIn").getAsString().split(" ");
    for (int i = 0; i < input.length; i++) {
      var value = input.length == 1 ? Lab.input : Lab.input.getAsJsonArray().get(i);
      send(out, input[i], value);
    }
    out.flush();

    String[] output = Lab.meta.get("dataOut").getAsString().split(" ");
    Object[] answer = new Object[output.length];
    for (int i = 0; i < output.length; i++) {
      answer[i] =
          switch (output[i]) {
            case "UTF" -> in.readUTF();
            case "int" -> in.readInt();
            case "float" -> in.readFloat();
            default -> throw new IOException("Kiểu dữ liệu đầu ra không hợp lệ " + output[i]);
          };
    }
    return answer.length == 1 ? answer[0] : answer;
  }
}
