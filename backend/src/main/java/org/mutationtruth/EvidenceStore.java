package org.mutationtruth;

import static org.springframework.http.HttpStatus.*;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import java.sql.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
class EvidenceStore {
  final JdbcTemplate db;
  final ObjectMapper json;

  JdbcTemplate jdbc() {
    return db;
  }

  ObjectMapper mapper() {
    return json;
  }

  EvidenceStore(JdbcTemplate db, ObjectMapper json) {
    this.db = db;
    this.json = json;
  }

  JsonNode parse(String s) {
    if (s == null) return NullNode.instance;
    try {
      return json.readTree(s);
    } catch (Exception ex) {
      throw new IllegalStateException(ex);
    }
  }

  long insert(String sql, Object... values) {
    var k = new GeneratedKeyHolder();
    db.update(
        c -> {
          var ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
          for (int i = 0; i < values.length; i++) ps.setObject(i + 1, values[i]);
          return ps;
        },
        k);
    return Objects.requireNonNull(k.getKey()).longValue();
  }

  List<ObjectNode> query(String sql, Object... values) {
    return db.query(
        sql,
        (rs, i) -> {
          var row = json.createObjectNode();
          for (int col = 1; col <= rs.getMetaData().getColumnCount(); col++) {
            var key = rs.getMetaData().getColumnLabel(col);
            if (Set.of(
                    "config",
                    "settings",
                    "summary",
                    "details",
                    "coverage",
                    "clusters",
                    "statistics",
                    "preferences",
                    "original",
                    "mutant")
                .contains(key)) row.set(key, parse(rs.getString(col)));
            else if (rs.getObject(col) instanceof Timestamp t)
              row.put(key, t.toInstant().toString());
            else row.set(key, json.valueToTree(rs.getObject(col)));
          }
          return row;
        },
        values);
  }

  ObjectNode one(String sql, Object... values) {
    return query(sql, values).stream()
        .findFirst()
        .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Record not found"));
  }

  ObjectNode project(String owner, long id) {
    return one(
        "select id,name,sample,archived,settings from projects where id=? and owner=?", id, owner);
  }

  static final String RUNS =
      """
select e.*,p.name,p.sample,(select count(*) from execution_pairs r join mutants m on m.id=r.mutant_id where m.experiment_id=e.id) completed
from experiments e join projects p on p.id=e.project_id where p.owner=?
""";

  ObjectNode run(String owner, long id) {
    return one(RUNS + " and e.id=?", owner, id);
  }

  List<ObjectNode> pairs(long id) {
    return query(
        """
 select m.identifier as 'key',p.iteration,p.test_name as test,p.cell,p.injected as 'condition',p.original_first,
   o.details as original,v.details as mutant
 from mutants m join execution_pairs p on m.id=p.mutant_id
 join execution_results o on p.id=o.pair_id and o.variant='original'
 join execution_results v on p.id=v.pair_id and v.variant='mutant'
 where m.experiment_id=? order by p.id
""",
        id);
  }

  List<ObjectNode> mutants(long id) {
    return query(
            "select m.id,m.details,a.statistics from mutants m left join assessments a on"
                + " a.mutant_id=m.id where m.experiment_id=? order by m.id",
            id)
        .stream()
        .map(
            r -> {
              var m = (ObjectNode) r.get("details");
              m.set("id", r.get("id"));
              m.set("analysis", r.get("statistics"));
              return m;
            })
        .toList();
  }

  ObjectNode detail(String owner, long id) {
    var row = run(owner, id);
    row.set(
        "tests",
        json.valueToTree(
            query("select details from test_cases where experiment_id=? order by id", id).stream()
                .map(r -> r.get("details"))
                .toList()));
    row.set("mutants", json.valueToTree(mutants(id)));
    row.set("pairs", json.valueToTree(pairs(id)));
    row.set(
        "logs",
        json.valueToTree(
            query("select created,message from events where experiment_id=? order by id", id)));
    return row;
  }

  @Transactional
  public void stage(long id, String message) {
    db.update("update experiments set stage=? where id=?", message, id);
    db.update("insert into events(experiment_id,message) values(?,?)", id, message);
  }

  @Transactional
  public void record(long id, JsonNode e) {
    switch (e.path("type").asText()) {
      case "stage" -> stage(id, e.path("message").asText());
      case "baseline" -> {
        for (var t : e.path("tests"))
          db.update(
              "insert into test_cases(experiment_id,test_name,outcome,details) values(?,?,?,?)",
              id,
              t.path("test").asText(),
              t.path("outcome").asText(),
              t.toString());
        db.update(
            "update experiments set coverage=?,build_ms=? where id=?",
            e.path("coverage").toString(),
            e.path("buildMs").asInt(),
            id);
        stage(id, e.path("tests").size() + " baseline test records received");
      }
      case "pit" -> {
        for (var m : e.path("mutants"))
          db.update(
              "insert into mutants(experiment_id,identifier,pit_status,details) values(?,?,?,?)",
              id,
              m.get("key").asText(),
              m.get("status").asText(),
              m.toString());
        db.update(
            "update experiments set planned=?,pit_score=? where id=?",
            e.get("planned").asInt(),
            e.path("pitScore").isNumber() ? e.get("pitScore").asInt() : null,
            id);
        stage(id, e.path("mutants").size() + " PIT mutants imported");
      }
      case "pair" -> {
        var p = e.get("pair");
        long mid =
            one(
                    "select id from mutants where experiment_id=? and identifier=?",
                    id,
                    p.get("key").asText())
                .path("id")
                .asLong();
        long pid =
            insert(
                "insert into"
                    + " execution_pairs(mutant_id,test_name,iteration,original_first,injected,cell)"
                    + " values(?,?,?,?,?,?)",
                mid,
                p.path("test").asText(),
                p.path("iteration").asInt(),
                p.path("order").get(0).asText().equals("original"),
                p.path("condition").asText(),
                p.path("cell").asText());
        for (String side : List.of("original", "mutant")) {
          var r = p.path(side);
          long rid =
              insert(
                  "insert into execution_results(pair_id,variant,outcome,wall_ms,details)"
                      + " values(?,?,?,?,?)",
                  pid,
                  side,
                  r.path("outcome").asText(),
                  r.path("wallMs").asInt(),
                  r.toString());
          if (r.has("fingerprint"))
            db.update(
                "insert into failure_fingerprints(result_id,signature,evidence) values(?,?,?)",
                rid,
                r.at("/fingerprint/hash").asText(),
                r.get("fingerprint").toString());
        }
      }
    }
  }

  @Transactional
  public void finish(
      long id, List<ObjectNode> mutants, JsonNode analyses, JsonNode summary, JsonNode clusters) {
    for (int i = 0; i < mutants.size(); i++) {
      var a = analyses.get(i);
      db.update(
          "insert into assessments(mutant_id,classification,flaky,statistics) values(?,?,?,?)",
          mutants.get(i).get("id").asLong(),
          a.get("classification").asText(),
          a.get("flaky").asBoolean(),
          a.toString());
    }
    if (db.update(
            "update experiments set"
                + " summary=?,clusters=?,state='COMPLETE',ended=current_timestamp(3) where id=? and"
                + " state='RUNNING'",
            summary.toString(),
            clusters.toString(),
            id)
        == 0) throw new java.util.concurrent.CancellationException();
    stage(id, "Analysis complete");
  }
}
