package org.mutationtruth;

import static org.springframework.http.HttpStatus.*;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api")
class Api {
  final EvidenceStore s;
  final Jobs jobs;

  Api(EvidenceStore s, Jobs j) {
    this.s = s;
    jobs = j;
  }

  @GetMapping("/health")
  Map<String, Object> health() {
    return Map.of(
        "database",
        s.jdbc().queryForObject("select 1", Integer.class),
        "worker",
        jobs.call(jobs.worker + "/health", null),
        "analysis",
        jobs.call(jobs.analysis + "/health", null));
  }

  @GetMapping("/source-files/{sample:[a-z]+}")
  JsonNode source(@PathVariable String sample) {
    return jobs.call(jobs.worker + "/source/" + sample, null);
  }

  @GetMapping("/projects")
  List<ObjectNode> projects(Principal p) {
    return s.query(
        "select id,name,sample,archived,settings,created from projects where owner=? order by id"
            + " desc",
        p.getName());
  }

  record Project(
      @NotBlank @Size(max = 90) String name,
      @NotNull @Pattern(regexp = "[a-z]{2,30}") String sample) {}

  @PostMapping("/projects")
  ObjectNode create(Principal p, @Valid @RequestBody Project request) {
    source(request.sample);
    return s.project(
        p.getName(),
        s.insert(
            "insert into projects(owner,name,sample) values(?,?,?)",
            p.getName(),
            request.name.strip(),
            request.sample));
  }

  @PatchMapping("/projects/{id}")
  void archive(Principal p, @PathVariable long id, @RequestParam boolean archived) {
    s.project(p.getName(), id);
    s.jdbc().update("update projects set archived=? where id=?", archived, id);
  }

  @DeleteMapping("/projects/{id}")
  void delete(Principal p, @PathVariable long id, @RequestParam String confirm) {
    if (!s.project(p.getName(), id).path("name").asText().equals(confirm))
      throw new ResponseStatusException(BAD_REQUEST, "Confirm project name");
    if (s.jdbc()
            .update(
                "delete from projects where id=? and owner=? and not exists(select id from"
                    + " experiments where project_id=? and state in"
                    + " ('QUEUED','RUNNING','STOPPING'))",
                id,
                p.getName(),
                id)
        == 0) throw new ResponseStatusException(CONFLICT, "Stop active experiments first");
  }

  @GetMapping("/settings")
  JsonNode preferences(Principal p) {
    var r = s.query("select preferences from user_preferences where user_id=?", p.getName());
    return r.isEmpty() ? s.mapper().createObjectNode() : r.getFirst().get("preferences");
  }

  @PutMapping("/settings")
  void settings(Principal p, @RequestBody ObjectNode body) {
    if (body.toString().length() > 4000) throw new IllegalArgumentException();
    s.jdbc()
        .update(
            "insert into user_preferences values(?,?) on duplicate key update preferences=?",
            p.getName(),
            body.toString(),
            body.toString());
  }

  @DeleteMapping("/experiments")
  void prune(Principal p, @RequestParam int days) {
    if (days < 1) throw new IllegalArgumentException();
    s.jdbc()
        .update(
            "delete e from experiments e join projects p on p.id=e.project_id where p.owner=? and"
                + " e.ended < date_sub(current_timestamp,interval ? day)",
            p.getName(),
            days);
  }

  @GetMapping("/experiments")
  List<ObjectNode> history(Principal p, @RequestParam(defaultValue = "0") int page) {
    if (page < 0) throw new IllegalArgumentException();
    return s.query(
        EvidenceStore.RUNS + " order by e.id desc limit 100 offset ?", p.getName(), page * 100);
  }

  @GetMapping("/experiments/{id}")
  ObjectNode detail(Principal p, @PathVariable long id) {
    return s.detail(p.getName(), id);
  }

  @PostMapping("/experiments")
  Map<String, Long> launch(Principal p, @RequestBody ObjectNode config) {
    long projectId = config.path("projectId").asLong();
    var project = s.project(p.getName(), projectId);
    if (project.path("archived").asBoolean())
      throw new ResponseStatusException(CONFLICT, "Restore the project first");
    config.set("sample", project.get("sample"));
    config.remove("expected");
    if (config.toString().length() > 5000
        || config.path("minimum").asInt(5) < 3
        || config.path("minimum").asInt(5) > 100) throw new IllegalArgumentException();
    if (config.hasNonNull("replayOf") && config.path("keys").size() > 0) {
      long previous = config.path("replayOf").asLong();
      if (s.run(p.getName(), previous).path("project_id").asLong() != projectId)
        throw new ResponseStatusException(BAD_REQUEST, "Replay requires the same project");
      var expected = config.putObject("expected");
      var candidates = s.mutants(previous);
      for (var key : config.get("keys")) {
        var row =
            candidates.stream()
                .filter(m -> m.path("key").equals(key))
                .findFirst()
                .orElseThrow(IllegalArgumentException::new);
        expected
            .putObject(key.asText())
            .put("originalHash", row.path("originalHash").asText())
            .put("mutantHash", row.path("mutantHash").asText())
            .put("test", row.path("test").asText());
      }
    }
    jobs.call(jobs.worker + "/validate", config);
    return Map.of("id", jobs.enqueue(projectId, config));
  }

  @PostMapping("/experiments/{id}/cancel")
  void cancel(Principal p, @PathVariable long id) {
    s.run(p.getName(), id);
    jobs.cancel(id);
  }

  @GetMapping(value = "/experiments/{id}/events", produces = "text/event-stream")
  SseEmitter events(Principal p, @PathVariable long id) {
    String owner = p.getName();
    s.run(owner, id);
    var emitter = new SseEmitter(600000L);
    Thread.startVirtualThread(
        () -> {
          try {
            while (true) {
              var r = s.run(owner, id);
              var counts =
                  s.one(
                      """
  select count(*) executions,coalesce(sum(x.outcome='PASS'),0) passed,coalesce(sum(x.outcome='FAIL'),0) failed
  from mutants m join execution_pairs ep on ep.mutant_id=m.id join execution_results x on x.pair_id=ep.id where m.experiment_id=?
""",
                      id);
              r.setAll(counts);
              emitter.send(r);
              if (!r.path("ended").isNull()) break;
              Thread.sleep(800);
            }
            emitter.complete();
          } catch (Exception ex) {
            emitter.completeWithError(ex);
          }
        });
    return emitter;
  }

  @GetMapping("/dashboard")
  ObjectNode dashboard(Principal p) {
    String uid = p.getName();
    var r =
        s.one(
            """
  select count(m.id) total,coalesce(sum(pit_status='KILLED'),0) killed,coalesce(sum(pit_status='SURVIVED'),0) survived,
  coalesce(sum(pit_status='NO_COVERAGE'),0) uncovered,coalesce(sum(classification='STRONGLY_SUPPORTED_KILL'),0) strong,
  coalesce(sum(classification='SUSPECTED_FALSE_KILL'),0) suspected,coalesce(sum(classification='INCONCLUSIVE'),0) inconclusive,
  count(distinct if(a.flaky,concat(p.id,':',json_unquote(json_extract(m.details,'$.test'))),null)) flaky
  from projects p join experiments e on e.project_id=p.id join mutants m on m.experiment_id=e.id left join assessments a on a.mutant_id=m.id
  where p.owner=? and e.state='COMPLETE'
""",
            uid);
    r.setAll(
        s.one(
            """
  select count(distinct p.id) projects,count(distinct if(e.state in ('QUEUED','RUNNING','STOPPING'),e.id,null)) active,
  count(distinct if(e.state='COMPLETE',concat(p.id,':',t.test_name),null)) tests
  from projects p left join experiments e on e.project_id=p.id left join test_cases t on t.experiment_id=e.id where p.owner=?
""",
            uid));
    r.setAll(
        s.one(
            "select round(avg(timestampdiff(microsecond,e.created,e.ended))/1000000,1) seconds from"
                + " experiments e join projects p on p.id=e.project_id where owner=? and"
                + " e.state='COMPLETE'",
            uid));
    var rows =
        s.query(
            """
  select m.pit_status as status,a.classification,exists(select 1 from execution_pairs ep where ep.mutant_id=m.id and ep.cell<>'X') verified
  from projects p join experiments e on e.project_id=p.id join mutants m on m.experiment_id=e.id left join assessments a on a.mutant_id=m.id
  where p.owner=? and e.state='COMPLETE'
""",
            uid);
    r.set("scores", jobs.call(jobs.analysis + "/reliability", rows));
    r.set(
        "flags",
        s.mapper()
            .valueToTree(
                s.query(
                    """
  select e.id,json_unquote(json_extract(m.details,'$.test')) as test,a.classification,a.statistics from experiments e join projects p on p.id=e.project_id
  join mutants m on e.id=m.experiment_id join assessments a on m.id=a.mutant_id where p.owner=? and (a.flaky or a.classification='SUSPECTED_FALSE_KILL') order by e.id desc limit 20
""",
                    uid)));
    return r;
  }
}
