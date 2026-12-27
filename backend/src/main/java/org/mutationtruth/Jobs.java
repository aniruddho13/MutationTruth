package org.mutationtruth;

import static org.springframework.http.HttpStatus.*;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
class Jobs {
  final EvidenceStore s;
  static final Logger log = LoggerFactory.getLogger(Jobs.class);
  final HttpClient client =
      HttpClient.newBuilder()
          .version(HttpClient.Version.HTTP_1_1)
          .connectTimeout(Duration.ofSeconds(4))
          .build();

  @Value("${mt.worker}")
  String worker;

  @Value("${mt.analysis}")
  String analysis;

  final ExecutorService queue = Executors.newSingleThreadExecutor();

  Jobs(EvidenceStore store) {
    s = store;
  }

  @EventListener(ApplicationReadyEvent.class)
  void recover() {
    s.jdbc()
        .update(
            "update experiments set state='INTERRUPTED',stage='Service restarted during"
                + " execution',ended=current_timestamp(3) where state in"
                + " ('RUNNING','QUEUED','STOPPING')");
  }

  JsonNode call(String url, Object input) {
    try {
      var b = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30));
      if (input != null)
        b.header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(s.mapper().writeValueAsString(input)));
      var res = client.send(b.build(), HttpResponse.BodyHandlers.ofString());
      if (res.statusCode() != 200) throw new IOException("HTTP " + res.statusCode());
      return s.parse(res.body());
    } catch (Exception e) {
      throw new ResponseStatusException(BAD_GATEWAY, "Service unavailable or invalid input", e);
    }
  }

  synchronized long enqueue(long projectId, JsonNode config) {
    if (s.jdbc()
            .queryForObject(
                "select count(*) from experiments where state in ('QUEUED','RUNNING','STOPPING')",
                Integer.class)
        >= 8) throw new ResponseStatusException(TOO_MANY_REQUESTS, "Queue full");
    long id =
        s.insert(
            "insert into experiments(project_id,config,state,stage) values(?,?,'QUEUED','Waiting"
                + " for worker')",
            projectId,
            config.toString());
    s.jdbc().update("update projects set settings=? where id=?", config.toString(), projectId);
    queue.submit(() -> execute(id, config));
    return id;
  }

  void cancel(long id) {
    if (s.jdbc()
            .update(
                "update experiments set"
                    + " state='CANCELLED',ended=current_timestamp(3),stage='Cancelled before start'"
                    + " where id=? and state='QUEUED'",
                id)
        > 0) return;
    if (s.jdbc()
            .update("update experiments set state='STOPPING' where id=? and state='RUNNING'", id)
        > 0) {
      client.sendAsync(
          HttpRequest.newBuilder(URI.create(worker + "/jobs/" + id)).DELETE().build(),
          HttpResponse.BodyHandlers.discarding());
    }
  }

  void execute(long id, JsonNode cfg) {
    if (s.jdbc().update("update experiments set state='RUNNING' where id=? and state='QUEUED'", id)
        == 0) return;
    log.info("Starting experiment {}", id);
    String failure = "Worker stream interrupted";
    try {
      var request =
          HttpRequest.newBuilder(URI.create(worker + "/jobs/" + id))
              .header("Content-Type", "application/json")
              .timeout(Duration.ofSeconds(30))
              .POST(HttpRequest.BodyPublishers.ofString(cfg.toString()))
              .build();
      var res = client.send(request, HttpResponse.BodyHandlers.ofLines());
      try (var lines = res.body()) {
        if (res.statusCode() != 200) {
          failure = "Worker rejected configuration or is busy";
          throw new IOException(failure);
        }
        var it = lines.iterator();
        while (it.hasNext()) {
          var e = s.parse(it.next());
          if (!"RUNNING"
              .equals(
                  s.jdbc()
                      .queryForObject(
                          "select state from experiments where id=?", String.class, id)))
            throw new CancellationException();
          switch (e.path("type").asText()) {
            case "done" -> {
              failure = "Statistical analysis failed";
              assess(id, cfg);
              return;
            }
            case "error" -> {
              failure = e.get("message").asText();
              throw new IOException(failure);
            }
            default -> s.record(id, e);
          }
        }
      }
    } catch (Exception e) {
      log.warn("Experiment {} ended: {}", id, e.toString());
    }
    s.jdbc()
        .update(
            "update experiments set"
                + " stage=if(state='STOPPING','Cancelled',?),state=if(state='STOPPING','CANCELLED','FAILED'),ended=current_timestamp(3)"
                + " where id=?",
            failure,
            id);
  }

  static void addCounts(ObjectNode summary, JsonNode population) {
    for (var m : population) {
      String status = m.path("status").asText(), assessment = m.path("classification").asText();
      summary.put(status, 1 + summary.path(status).asInt());
      if (!status.equals(assessment)) summary.put(assessment, 1 + summary.path(assessment).asInt());
    }
  }

  void assess(long id, JsonNode cfg) {
    s.stage(id, "Comparing paired outcomes and failure fingerprints");
    var mutants = s.mutants(id);
    var pairs = s.pairs(id);
    var groups = s.mapper().createArrayNode();
    var failures = s.mapper().createArrayNode();
    for (var p : pairs)
      for (var side : List.of("original", "mutant")) {
        var r = p.path(side);
        if (r.has("fingerprint")) {
          var f = (ObjectNode) r.get("fingerprint").deepCopy();
          f.set("wallMs", r.get("wallMs"));
          failures.add(f);
        }
      }
    for (var m : mutants) {
      var g = groups.addObject();
      g.put("status", m.get("status").asText())
          .put("minimum", cfg.path("minimum").asInt(5))
          .put("available", m.has("mutantHash") && !m.path("test").asText().isBlank());
      var rows = g.putArray("pairs");
      pairs.stream()
          .filter(p -> m.get("key").equals(p.get("key")))
          .forEach(
              p -> {
                var row = rows.addObject();
                for (String side : List.of("original", "mutant")) row.set(side, p.get(side));
              });
    }
    var results = call(analysis + "/compare-experiments", groups);
    var pop = s.mapper().createArrayNode();
    for (int i = 0; i < mutants.size(); i++) {
      var m = mutants.get(i);
      var a = results.get(i);
      pop.addObject()
          .put("status", m.path("status").asText())
          .put("classification", a.path("classification").asText())
          .put("verified", a.path("n").asInt() > 0);
    }
    var summary = (ObjectNode) call(analysis + "/reliability", pop);
    summary.put("total", mutants.size()).put("pairs", pairs.size());
    addCounts(summary, pop);
    s.finish(id, mutants, results, summary, call(analysis + "/cluster-failures", failures));
  }
}
