package lab;

import org.junit.jupiter.api.extension.*;

/** Local fixtures only. Loaded by Jupiter in the replay JVM. */
public class Fault implements BeforeTestExecutionCallback {
  public void beforeTestExecution(ExtensionContext context) throws Exception {
    switch (System.getProperty("lab.condition", "clean")) {
      case "network" -> throw new java.net.SocketTimeoutException("Simulated network timeout");
      case "database" ->
          throw new java.sql.SQLTransientConnectionException("Simulated database unavailable");
      case "slow" -> {
        Thread.sleep(60);
        throw new java.util.concurrent.TimeoutException("Simulated response exceeded 50 ms");
      }
      case "fixture" -> throw new java.io.FileNotFoundException("Simulated missing fixture");
      case "order" -> {
        var queue = new java.util.ArrayDeque<String>();
        queue.add("fixture");
        queue.clear();
        queue.remove();
      }
      case "resource" ->
          throw new java.util.concurrent.RejectedExecutionException(
              "Simulated resource unavailable");
      case "external", "shared" -> throw new java.io.IOException("Simulated service unavailable");
      case "flaky", "combined" ->
          throw new IllegalStateException("Simulated intermittent prerequisite");
      case "clean" -> {}
      default -> throw new IllegalArgumentException("Unknown condition");
    }
  }
}
