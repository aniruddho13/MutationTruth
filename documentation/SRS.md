# Software requirements and acceptance criteria

The intended user is a researcher running a local trusted lab. The administrator chooses the host ports, available fixture catalog and infrastructure. The default release excludes arbitrary user uploads.

| Capability | Acceptance condition | Verification |
| --- | --- | --- |
| Authentication | New account, login, persistent password hash, logout and session isolation | API integration and browser |
| Projects | Create, inspect Java and tests, archive, restore and delete with matching name | Projects and project API |
| Job control | Asynchronous start, progress stream and terminal state even after cancellation | Live monitor, e2e.py |
| Baseline | Retain skips and failures, reject failed suites before analysis | Surefire parser and worker guard |
| Mutation | Keep the PIT result and XML location fields, detect missing coverage | Maven sample runs |
| Replay | Original and mutant JVM hashes match the selected variants | Probe agent and API tests |
| Analysis | Missing measurements cannot create kill evidence, empty denominators yield null | Pytest |
| Export | PDF, XLSX, CSV and JSON originate from the selected account's experiment | Endpoint and POI tests |

Interactive limits are 1–100 pairs, 1–20 candidate mutants and 1–60 seconds per replay process. One worker executes at a time. The backend admits at most eight waiting or running jobs. Research on larger codebases and shared deployments remains outside the tested envelope.
