# Evidence rules

Each trial receives one cell. A means original passes and mutant fails. B means both fail. C means both pass. D means only the original fails. X retains exclusions such as aborted tests, worker deadlines and missing or unverified observations.

```mermaid
flowchart TD
  I[Read PIT status and paired outcomes] --> V{Replay usable?}
  V -- No --> E[Uncovered, timeout, execution error or unavailable]
  V -- Yes --> N{Enough evidence and no exclusions?}
  N -- No --> U[Inconclusive]
  N -- Yes --> S{Only A and consistent fingerprint without environmental signal?}
  S -- Yes --> K[Strong support]
  S -- No --> C{Only C?}
  C -- Yes --> Z[No observed kill]
  C -- No --> B{All failures shared and matching?}
  B -- Yes --> F[Check false kill and environmental rules]
  B -- No --> T[Check baseline variation or conflict]
```

1. NO_COVERAGE, TIMEOUT, EXECUTION_ERROR and EXACT_REPLAY_UNAVAILABLE protect against treating measurement problems as kills.
2. The minimum is configurable from 3 to 100, default 5. Insufficient evidence or unresolved trials yield INCONCLUSIVE.
3. STRONGLY_SUPPORTED_KILL requires all A, complete consistent signatures and no apparent environmental explanation. All C yields NO_KILL_OBSERVED.
4. SUSPECTED_FALSE_KILL requires a reported PIT kill, at least two exact matching B observations, at least one C and no A or D. Inspect the earlier killing test before drawing conclusions.
5. For matching failures without A or D, a recognized environmental signal can yield SHARED_ENVIRONMENT_FAILURE_SUSPECTED. A varying original otherwise yields FLAKY_TEST_SUSPECTED. Conflicts remain inconclusive.

The independent variation flag records both passes and failures of the original. With injected conditions it describes observed variation, which may be explained by the schedule. The difference flag records consistent A failures even in a mixed run.

A normalized fingerprint includes exception type, message, assertion API, expected and actual values, test selector, relevant frames and failure location. UUIDs, common temporary paths and timestamps are normalized. Exact matching uses the normalized digest. Jaccard similarities of token sets and stack-frame sets provide additional context. An exception class alone is weak evidence.
