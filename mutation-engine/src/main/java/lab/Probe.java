package lab;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.*;
import java.nio.file.Path;
import java.util.*;
import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.launcher.core.*;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.opentest4j.AssertionFailedError;

public class Probe {
  public static void main(String[] args) throws Exception {
    var request =
        LauncherDiscoveryRequestBuilder.request()
            .selectors(DiscoverySelectors.selectMethod(args[0]))
            .configurationParameter("junit.jupiter.extensions.autodetection.enabled", "true")
            .build();
    var listener = new SummaryGeneratingListener();
    var row = new LinkedHashMap<String, Object>();
    long start = System.nanoTime();
    LauncherFactory.create().execute(request, listener);
    var summary = listener.getSummary();
    row.put("duration", (System.nanoTime() - start) / 1000000);
    row.put("loaded", Witness.loaded);
    boolean valid =
        args[1].equals(Witness.loaded)
            && summary.getTestsFoundCount() == 1
            && summary.getContainersFailedCount() == 0;
    row.put(
        "outcome",
        !valid
            ? "ERROR"
            : summary.getTestsSucceededCount() == 1
                ? "PASS"
                : summary.getTestsFailedCount() == 1 ? "FAIL" : "ABORTED");
    if (!summary.getFailures().isEmpty()) {
      var e = summary.getFailures().getFirst().getException();
      row.put("exception", e.getClass().getName());
      row.put("message", Objects.toString(e.getMessage(), ""));
      if (e instanceof AssertionFailedError a) {
        if (a.isExpectedDefined()) row.put("expected", a.getExpected().getStringRepresentation());
        if (a.isActualDefined()) row.put("actual", a.getActual().getStringRepresentation());
      }
      var trace = new StringWriter();
      e.printStackTrace(new PrintWriter(trace));
      row.put("trace", trace.toString().substring(0, Math.min(5000, trace.getBuffer().length())));
    }
    new ObjectMapper().writeValue(Path.of("result.json").toFile(), row);
  }
}
