package judge;

import com.google.gson.JsonElement;
import java.io.Closeable;
import java.net.SocketAddress;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Isolated lifecycle state for a single testcase execution. Guarantees that late sockets, stale
 * UDP requestIds, or previous RMI/SOAP sessions cannot leak across testcases.
 */
public final class TestContext {
  public record UdpTurn(String requestId, long createdNanos) {}

  private final int testIndex;
  private final JsonElement input;
  private final JsonElement expected;
  private final double epsilon;
  private final String expectedObjectType;
  private final long createdNanos = System.nanoTime();

  private final AtomicBoolean closed = new AtomicBoolean(false);
  private final AtomicBoolean connected = new AtomicBoolean(false);
  private final AtomicBoolean requested = new AtomicBoolean(false);
  private final AtomicBoolean connectionClaimed = new AtomicBoolean(false);
  private final AtomicLong connectedNanos = new AtomicLong(-1L);

  private final CompletableFuture<ServerOutcome> outcomeFuture = new CompletableFuture<>();
  private final Set<Closeable> openResources = ConcurrentHashMap.newKeySet();
  private final Set<String> rmiSoapSessions = ConcurrentHashMap.newKeySet();
  private final Map<SocketAddress, UdpTurn> udpTurns = new ConcurrentHashMap<>();

  public TestContext(
      int testIndex,
      JsonElement input,
      JsonElement expected,
      double epsilon,
      String expectedObjectType) {
    this.testIndex = testIndex;
    this.input = input;
    this.expected = expected;
    this.epsilon = epsilon;
    this.expectedObjectType = expectedObjectType;
  }

  public int testIndex() {
    return testIndex;
  }

  public JsonElement input() {
    return input;
  }

  public JsonElement expected() {
    return expected;
  }

  public double epsilon() {
    return epsilon;
  }

  public String expectedObjectType() {
    return expectedObjectType;
  }

  public long createdNanos() {
    return createdNanos;
  }

  public boolean isClosed() {
    return closed.get();
  }

  public boolean isConnected() {
    return connected.get();
  }

  public boolean isRequested() {
    return requested.get();
  }

  public long connectedNanos() {
    return connectedNanos.get();
  }

  /**
   * Claims the single TCP connection slot for this testcase so stale/extra connections cannot
   * grade the same testcase twice.
   */
  public boolean tryClaimTcpConnection() {
    if (closed.get() || outcomeFuture.isDone()) {
      return false;
    }
    if (connectionClaimed.compareAndSet(false, true)) {
      markConnected();
      return true;
    }
    return false;
  }

  public void markConnected() {
    if (!closed.get()) {
      connected.set(true);
      connectedNanos.compareAndSet(-1L, System.nanoTime());
    }
  }

  public void markRequested() {
    if (!closed.get()) {
      markConnected();
      requested.set(true);
    }
  }

  public void registerResource(Closeable resource) {
    if (resource == null) return;
    if (closed.get()) {
      closeQuietly(resource);
      return;
    }
    openResources.add(resource);
  }

  public void unregisterResource(Closeable resource) {
    if (resource != null) {
      openResources.remove(resource);
    }
  }

  public Set<String> rmiSoapSessions() {
    return rmiSoapSessions;
  }

  public Map<SocketAddress, UdpTurn> udpTurns() {
    return udpTurns;
  }

  public CompletableFuture<ServerOutcome> outcomeFuture() {
    return outcomeFuture;
  }

  public boolean completeOutcome(ServerOutcome outcome) {
    if (closed.get()) {
      return false;
    }
    return outcomeFuture.complete(outcome);
  }

  public void closeResources() {
    for (Closeable resource : openResources) {
      closeQuietly(resource);
    }
    openResources.clear();
  }

  public void close() {
    if (closed.compareAndSet(false, true)) {
      closeResources();
      rmiSoapSessions.clear();
      udpTurns.clear();
    }
  }

  private static void closeQuietly(Closeable c) {
    try {
      c.close();
    } catch (Exception ignored) {
    }
  }
}
