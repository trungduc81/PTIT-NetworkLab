import RMI.Employee;
import RMI.ObjectService;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

/** Example AC client for BANK3401 (RMIObjectService, port 1099): compute Employee finalSalary. */
public class RmiObjectClient {
  private static int sumDigits(int n) {
    int s = 0;
    for (int x = Math.abs(n); x > 0; x /= 10) s += x % 10;
    return s;
  }

  private static int countDivisors(int n) {
    if (n <= 0) return 0;
    int count = 0;
    for (int i = 1; i * i <= n; i++) {
      if (n % i == 0) {
        count += (i * i == n) ? 1 : 2;
      }
    }
    return count;
  }

  public static void main(String[] args) throws Exception {
    Registry registry = LocateRegistry.getRegistry("127.0.0.1", 1099);
    ObjectService service = (ObjectService) registry.lookup("RMIObjectService");

    Employee emp = (Employee) service.requestObject("B22DCCN001", "BANK3401");
    int y = emp.getExperienceYears();
    double factor = (y + sumDigits(y) + countDivisors(y)) / 100.0;
    emp.setFinalSalary(emp.getBaseSalary() * (1.0 + factor));

    service.submitObject("B22DCCN001", "BANK3401", emp);
  }
}
