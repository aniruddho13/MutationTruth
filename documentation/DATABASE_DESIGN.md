# MySQL evidence model

Flyway applies migrations in [backend resources](../backend/src/main/resources/db/migration). V1 establishes ownership and evidence integrity. V2 recomputes uncovered summaries from immutable PIT rows. User identity uses Spring Data JPA. The event store uses parameterized JDBC and explicit transactions. Authentication passwords use BCrypt.

```mermaid
erDiagram
  USERS ||--o| USER_PREFERENCES : configures
  USERS ||--o{ PROJECTS : owns
  PROJECTS ||--o{ EXPERIMENTS : contains
  EXPERIMENTS ||--o{ EVENTS : logs
  EXPERIMENTS ||--o{ TEST_CASES : measures
  EXPERIMENTS ||--o{ MUTANTS : generates
  EXPERIMENTS ||--o{ REPORTS : exports
  MUTANTS ||--o| ASSESSMENTS : receives
  MUTANTS ||--o{ EXECUTION_PAIRS : repeats
  EXECUTION_PAIRS ||--|{ EXECUTION_RESULTS : contains
  EXECUTION_RESULTS ||--o| FAILURE_FINGERPRINTS : explains
```

The schema stores one configuration snapshot, line coverage and cluster array per experiment. Project defaults, source snapshots, operator information, reported selectors, measurement details and statistics use JSON columns. A pair carries test identity, order, condition, iteration and cell. Each result has a unique pair and side. A transaction inserts both observations and any fingerprints together. Mutant identity is unique within a run. A new replay receives a fresh experiment ID.

Archive preserves all historical evidence. Confirmed deletion cascades to dependent rows. Export records contain metadata only. No generated reports are committed.

Use this query for a direct population check. Substitute the intended account ID.

```sql
SELECT p.owner, COUNT(*) AS mutants, SUM(m.pit_status='KILLED') AS pit_kills,
       SUM(a.classification='STRONGLY_SUPPORTED_KILL') AS supported
FROM projects p JOIN experiments e ON p.id=e.project_id
JOIN mutants m ON e.id=m.experiment_id
JOIN assessments a ON a.mutant_id=m.id
WHERE e.state='COMPLETE' AND p.owner=1
GROUP BY p.owner
```

Joining results before aggregation would count a mutant twice per pair. Flaky tests are distinct project and test-name combinations on the dashboard.
