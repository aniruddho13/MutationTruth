# System architecture

The browser uses a same-origin API proxy. Spring handles accounts, job state, SQL transactions, statistics requests and downloads. A private worker runs allowlisted builds away from credentials. Standalone research scripts reuse the replay and analysis modules.

```mermaid
flowchart LR
  UI[React and Monaco] -->|REST and SSE| API[Spring Boot]
  API --> DB[(MySQL 8.4)]
  API -->|NDJSON| W[Private worker]
  W --> M[Maven and PIT]
  W --> J[JUnit replay JVMs]
  API --> A[FastAPI analysis]
  API --> R[OpenPDF and Apache POI]
```

## Use case flow

```mermaid
flowchart LR
  R[Researcher] --> Login --> Project --> Configure --> Monitor
  Monitor --> Stop[Cancel safely]
  Monitor --> Explore --> Investigate --> Export
  Investigate --> Replay --> Monitor
```

## Component diagram

```mermaid
flowchart TD
  Shell --> Workspace
  Shell --> Evidence
  Workspace --> Client[Axios and Query]
  Evidence --> Client
  Client --> Api
  Api --> Jobs --> Worker
  Jobs --> Statistics
  Jobs --> EvidenceStore
  Reports --> EvidenceStore
  Auth --> Accounts
```

## Class diagram

```mermaid
classDiagram
  Auth --> Accounts
  Accounts --> Account
  Api --> Jobs
  Api --> EvidenceStore
  Jobs --> EvidenceStore
  Reports --> EvidenceStore
  Generate ..> Witness : hash
  Probe ..> Witness : observed bytes
  Probe ..> Fault : Jupiter extension
  class Jobs {
    enqueue()
    cancel()
    execute()
    assess()
  }
  class EvidenceStore {
    record()
    detail()
    finish()
  }
```

## Mutation execution sequence

```mermaid
sequenceDiagram
  participant U as Browser
  participant B as Backend
  participant W as Worker
  participant D as MySQL
  participant S as Analysis
  U->>B: POST experiments
  B->>D: Insert queued configuration
  B-->>U: Experiment ID
  B->>W: Submit allowlisted job
  W->>W: Surefire, JaCoCo, PIT and Gregor
  W-->>B: Baseline and mutation records
  loop Matched trials
    W-->>B: Verified original and mutant
    B->>D: Commit pair atomically
    B-->>U: Progress event
  end
  B->>S: Outcomes and signatures
  S-->>B: Assessments, scores and clusters
  B->>D: Commit final results
  U->>B: Request evidence
```

## Evidence flow

```mermaid
flowchart LR
  XML --> PIT[Original status]
  Agent --> O[Outcomes]
  O --> F[Fingerprints]
  F --> A[Assessment]
  PIT --> A
  Schedule --> Worker --> O
  Schedule --> Audit[Audit export]
  A --> Audit
  Oracle[Input oracle] --> Evaluation
  A --> Evaluation
```

The injection schedule stays outside the classifier input model. The exception and frames may still reveal an injected fixture. The origin of those observable signals matters when interpreting a pilot.
