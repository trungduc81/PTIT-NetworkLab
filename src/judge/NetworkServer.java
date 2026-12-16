package judge;

import java.io.IOException;

public interface NetworkServer extends AutoCloseable {
  void start() throws IOException;

  void activateTest(TestContext context);

  void deactivateTest(TestContext context);

  String endpointDescription();

  int getPort();

  @Override
  void close();
}
