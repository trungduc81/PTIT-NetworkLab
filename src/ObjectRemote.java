import java.io.Serializable;
import java.rmi.RemoteException;

public class ObjectRemote implements RMI.ObjectService {
  private static Class<? extends Serializable> objectType() {
    if (!Lab.meta.has("inputType")) return RMI.TicketSla.class;
    return switch (Lab.meta.get("inputType").getAsString()) {
      case "RMI.Employee" -> RMI.Employee.class;
      case "RMI.Book" -> RMI.Book.class;
      case "RMI.BookX" -> RMI.BookX.class;
      case "RMI.Student" -> RMI.Student.class;
      case "RMI.Event" -> RMI.Event.class;
      case "RMI.Order" -> RMI.Order.class;
      case "RMI.Ticket" -> RMI.Ticket.class;
      default -> throw new IllegalArgumentException("Kiểu RMI Object không được hỗ trợ");
    };
  }

  public Serializable requestObject(String studentCode, String qCode) throws RemoteException {
    Lab.request(studentCode, qCode, "requestObject");
    return Lab.gson.fromJson(Lab.input, objectType());
  }

  public void submitObject(String studentCode, String qCode, Serializable data)
      throws RemoteException {
    if (!objectType().isInstance(data)) {
      String message = "Cần gửi đối tượng " + objectType().getName();
      if (Lab.judgeContext != null) {
        Lab.judgeContext.completeOutcome(
            judge.ServerOutcome.explicitProtocolError(
                message, Lab.judgeContext.isRequested(), null));
      } else if (Lab.liveListener != null) {
        Lab.liveListener.onProtocolError(studentCode, Lab.number, message, Lab.input, Lab.expected);
      } else {
        Lab.report("Protocol Error", message);
      }
      throw new RemoteException(message);
    }
    Lab.submit(studentCode, qCode, "submitObject", data);
  }
}
