# Replay algorithm

The worker copies the approved source tree and POM into a temporary directory. It selects the reported killing test for a killed mutant. For survivors it uses the first passing baseline method as a probe. A survivor probe can miss the changed path. The JVM agent must observe loading of the target class. A missing load yields an error.

```mermaid
flowchart TD
  P[PIT identifier] --> G[Regenerate with Gregor]
  G --> V{Identity and bytes valid?}
  V -- No --> U[Unavailable]
  V -- Yes --> S[Seeded condition for pair]
  S --> X[Run first variant in fresh JVM]
  X --> Y[Run second in fresh JVM]
  Y --> H{Both definitions verified?}
  H -- No --> E[Keep excluded record]
  H -- Yes --> M[Compare outcomes and fingerprints]
  M --> D[Commit pair]
  E --> D
  D --> R{More trials?}
  R -- Yes --> S
  R -- No --> A[Analyze]
```

The parity of seed plus zero-based trial controls which variant goes first. Each JUnit process starts with a fresh working directory. A Java agent records SHA-256 at class definition. The selected variant directory precedes the original class path. The launcher selects exactly one zero-argument method. A cross-run selection uses the prior test and checks both regenerated hashes.

A shared draw from Python's seeded generator selects whether the Jupiter extension runs a bounded local fixture before the test method. Network, SQL, filesystem, resource and service failures throw local exceptions. Slow response sleeps for 60 ms. The order example clears a local queue. Genuine and stable introduce no injected exception. The flaky and combined modes use the same intermittent prerequisite. A simulated timeout is a test failure. A worker deadline is an excluded observation.

A process timeout kills the child process group. Cancellation requests stop queued work or signal the worker. Only fully received pairs enter MySQL. A backend restart marks unfinished experiments interrupted.
