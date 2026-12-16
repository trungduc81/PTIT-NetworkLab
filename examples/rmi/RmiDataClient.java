import RMI.DataService;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.ArrayList;
import java.util.List;

/** Example AC client for BANK3201 (RMIDataService, port 1099): primes from 2..N. */
public class RmiDataClient {
  private static boolean isPrime(int n) {
    if (n < 2) return false;
    for (int i = 2; i * i <= n; i++) {
      if (n % i == 0) return false;
    }
    return true;
  }

  public static void main(String[] args) throws Exception {
    Registry registry = LocateRegistry.getRegistry("127.0.0.1", 1099);
    DataService service = (DataService) registry.lookup("RMIDataService");

    int n = (Integer) service.requestData("B22DCCN001", "BANK3201");
    List<Integer> primes = new ArrayList<>();
    for (int i = 2; i <= n; i++) {
      if (isPrime(i)) primes.add(i);
    }

    service.submitData("B22DCCN001", "BANK3201", primes);
  }
}
