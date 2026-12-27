# MutationTruth project status

**Published on [main](https://github.com/aniruddho13/MutationTruth)**. The supplied history contained only the project name at aa0de90. No earlier source, migrations, local edits or verification artifacts were available. The original commit remains in the history.

## Verified checkpoints

| Area | Evidence |
| --- | --- |
| Engine | Java 21, JUnit 5.11.4, PIT 1.17.4 and JUnit plugin 1.2.2. Six Maven projects and 60 passing fixture tests. Full default PIT population of 81 with 78 KILLED, 1 SURVIVED and 2 NO_COVERAGE. |
| Replay | Recreated the isPassed boundary from class, method, descriptor, indexes and operator. A Java agent measured the actual loaded bytes. Replayed individual selections in new experiments. Added a prior-run hash and test check. |
| Controlled execution | Alternating order, reproducible conditions, disposable directories, fresh JVMs and stored pair records. Exercised all 12 fixture modes against both verified variants. |
| Analysis | A/B/C/D/X, normalized traces, exact matching, token and frame comparison, independent instability and difference flags, Wilson intervals, exact McNemar-style p-values, Bonferroni correction, DBSCAN and all ten assessment labels. |
| Persistence | MySQL 8.4 with Spring Data JPA and JDBC. V1 created the schema. V2 fixed a duplicated NO_COVERAGE count by querying the underlying PIT records. Verified one uncovered row against a corrected count of one. Earlier results survived restart. |
| Backend | Session registration, login, logout, password changes, owner isolation, project creation, archive and restore, confirmation, retention, asynchronous monitoring, cancellation and downloads checked through real API calls. |
| Frontend | React and TypeScript build, ESLint, 4 Vitest checks. Chromium exercised the public demo, authentication, all workspace sections, filtering, Monaco, matrix selection, report download, light mode and desktop/mobile overview. |
| Reports | Whole-run and selected-mutant PDF, XLSX, JSON and CSV returned HTTP 200. Rendered PDF pages and examined all ten worksheet previews. Compared exported rows with actual trials. |
| Research | 420 measured pairs, 840 JVM executions including calibration. Pilot used nested horizons and two test controls. See [results](documentation/EXPERIMENT_RESULTS.md). |
| Startup | [GitHub Actions](https://github.com/aniruddho13/MutationTruth/actions/runs/52111287502) passed five jobs for source fb2e6d7. Linux Compose built images, started services and completed the end-to-end script. Windows parsed the PowerShell scripts and ran the grade fixture with PIT. |
| Publication | Code, CI and project documentation target the public repository. The integration returned HTTP 403 when setting repository description and topics. These optional settings remain unchanged. |

## Commands and results

- Maven package/verify for backend and mutation-engine passed 3 tests per module. The test run exposed a missing-order export edge case. The report now writes N/A for missing order.
- Maven test and org.pitest:pitest-maven:mutationCoverage completed on all sample-projects. Surefire, JaCoCo and PIT generated actual reports.
- python -m pytest -q analysis-service mutation-engine passed 19 tests. npm run lint, npm test and npm run build passed. The local preinstalled FastAPI stack emitted a TestClient deprecation warning. CI verified the pinned dependencies.
- python tests/e2e.py passed twice locally and under Compose CI. Checks include cross-account denial, stable and network runs, loaded hashes, matching failures, exports and cancellation.
- python experiment-runner/collect.py and python experiment-runner/summarize.py produced the private trial ledger and comparison. The reported strict-rule recall at 30 pairs was 2/6. No suspected false kill was established in this pilot.
- A direct MySQL query matched the demo dashboard across seven application runs. The account had six projects, 60 distinct project tests, 61 run-specific candidates, 59 kills, one survivor, one uncovered, three strong results and four variable tests. These jobs used selected operators and separate replay budgets. The full default PIT fixture run is a different population.

## Cloud verification and next work

Cloud localhost returned 200 for React on 5173, Spring /api/health and Swagger on 8090, FastAPI /health and /docs on 8100 and worker /health on 8091. MySQL accepted an authenticated query on port 3306. Cloud uses alternate API ports because the standard ports are reserved. Local scripts use the defaults in .env.example. Cloud sessions and data are temporary. New installations start with no synthetic result records.

See [limitations](documentation/LIMITATIONS.md) and [future work](documentation/FUTURE_WORK.md). Full startup on a physical Windows machine with Docker Desktop remains unverified. Administrator-approved external projects are limited to the documented fixture conventions. Long-term evaluation needs independent projects and labelled false kills. The repository includes a copyright notice pending the owner's choice of redistribution license.

## Publication checks

The application and documentation at 1c35102 passed [all five CI jobs](https://github.com/aniruddho13/MutationTruth/actions/runs/52111952351). The subsequent verification update refreshes the GitHub setup actions and adds tests/fixtures.py. Locally this test ran all 12 modes on both class variants and rejected a mismatched expected digest. A second Chromium flow registered a new user, created a project, started a five-pair job, selected two mutants and verified ten further pairs against both hashes. The temporary project and its records were deleted through the UI.
