# MutationTruth status
The supplied repository contained only README.md at aa0de90. Building on main from the master prompt. No earlier migrations, experiments or verification records were present.

## Engine checkpoint
Six Java 21 fixtures passed Surefire and PIT 1.17.4 with JUnit 5.11.4. The grade boundary mutant was regenerated and its loaded bytes verified by an instrumentation agent. Paired calibration and held-out execution started. The worker uses a private HTTP stream and only runs allowlisted fixtures offline.

## Persistence and analysis checkpoint
Flyway applied V1 to MySQL 8.4. Spring registration, session authentication, project creation, job execution and SSE completed locally. Experiment 1 persisted 15 PIT results and ten verified A pairs for isPassed. The exact paired test gave p = 0.001953125 and a Wilson interval of 72.247–100% for mutant-only failures. Analysis is performed by a separate FastAPI process.

## Application checkpoint
React builds and Chromium reached the dashboard, source viewer, live monitor, explorer, investigator, flaky timeline, analytics, reports and settings. Four frontend tests and 19 Python checks passed. The report API returned all four formats and the workbook contained ten sheets. Compose configuration validates. GitHub denied editing repository metadata with HTTP 403.
