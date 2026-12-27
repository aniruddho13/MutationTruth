<p align="center"><img alt="MutationTruth code branch" src="frontend/public/logo.svg" width="72"></p>

# MutationTruth

**An Evidence-Based Framework for Detecting False Mutation Kills Through Controlled Test Re-Execution**

[![Verification](https://github.com/aniruddho13/MutationTruth/actions/workflows/verify.yml/badge.svg)](https://github.com/aniruddho13/MutationTruth/actions/workflows/verify.yml)
![Java 21](https://img.shields.io/badge/Java-21-2274eb)
![PIT](https://img.shields.io/badge/PIT-1.17.4-284f9e)
![JUnit](https://img.shields.io/badge/JUnit-5.11-11875b)
![MySQL](https://img.shields.io/badge/MySQL-8.4-16659a)

A test fails after a program changes. Would the same test fail on the original program under the same conditions? MutationTruth replays both variants, verifies the class bytes that reached the JVM, and compares failure signatures and uncertainty. PIT's verdict stays visible alongside the independent assessment.

![MutationTruth on the grade boundary example](documentation/images/home.png)

## Try it locally

Use Docker Desktop with Linux containers or Docker Engine with Compose v2. Clone this repository and enter its root. The first build downloads dependencies.

```sh
git clone https://github.com/aniruddho13/MutationTruth.git
cd MutationTruth
```

On Windows, run the following in PowerShell.

```powershell
.\scripts\setup.ps1
.\scripts\start.ps1
# When finished
.\scripts\stop.ps1
```

On Linux or macOS with Python 3, use `./scripts/start.sh` and `./scripts/stop.sh`. For direct Compose use, run `python3 scripts/init.py` once and then `docker compose up --build`. Keep .env private. Setup creates separate random database passwords. The MySQL volume survives shutdown.

| Service | Local default | Configuration |
| --- | --- | --- |
| Web app | http://localhost:5173 | FRONTEND_PORT |
| Spring API | http://localhost:8080/api/health | BACKEND_PORT |
| Swagger | http://localhost:8080/swagger-ui/index.html | BACKEND_PORT |
| Python statistics | http://localhost:8000/docs | ANALYSIS_PORT |
| MySQL | 127.0.0.1 port 3306 | MYSQL_PORT, MYSQL_DATABASE, MYSQL_USER, MYSQL_PASSWORD, MYSQL_ROOT_PASSWORD |
| Execution worker | Internal Compose network, port 8091 | WORKER_URL for native development |

[Installation and native setup](documentation/INSTALLATION.md) · [User manual](documentation/USER_MANUAL.md) · [API contract](documentation/API_DOCUMENTATION.md)

## Run the boundary example

Register at the web app. Choose **Learning guide → Run stable pairs**, or create a Student Grade Calculator project yourself. Set the budget to one mutant and choose ten pairs. A test at 40 passes with `marks >= 40` and fails with `marks > 40`. Open the investigator to see the actual instruction change, hashes, assertions and trial order.

Repeat with seed 33 and the network condition at 30%. The controlled example uses a local timeout fixture. In the verified run, eight pairs failed only on the mutant and two failed on both variants. The report flagged baseline variation and retained evidence of a mutation-specific difference.

![Investigation of the network condition](documentation/images/investigate.png)

## What the lab measures

- Six trusted Maven fixtures, 60 original JUnit tests, line coverage and PIT XML/HTML output.
- Individual and bulk replay in separate JVMs with class-load verification and alternating trial order. The investigator includes an [instruction diff](documentation/images/diff.png).
- Four paired outcomes plus exclusions, normalized fingerprints, a flaky-test timeline, exploratory clusters and a full trial ledger.
- A live progress stream, cancellation, saved configurations, ownership checks and MySQL persistence.
- Wilson intervals, exact paired comparisons, Bonferroni adjustment, replay coverage and explicitly unresolved kills.
- Downloadable PDF, ten-sheet Excel workbook, CSV and JSON, plus a reproducible [pilot comparison](documentation/EXPERIMENT_RESULTS.md).

![Dashboard with measured results](documentation/images/dashboard.png)

The screenshot shows seven application experiments with different operator selections. The separate full-suite verification produced **81 PIT mutants, 78 killed, one survivor and two uncovered**. A 100% reliability reading with low replay coverage applies only to the conclusive subset. Check the unresolved count.

## Architecture and stack

```mermaid
flowchart LR
  UI[React and TypeScript] -->|REST and SSE| API[Spring Boot]
  API --> DB[(MySQL)]
  API --> Worker[Private worker]
  Worker --> Engine[Maven, JUnit, PIT and Java agent]
  API --> Analysis[FastAPI statistics]
  API --> Exports[POI and OpenPDF]
```

| Module | Implementation |
| --- | --- |
| [Frontend](frontend) | React, TypeScript, Vite, Tailwind, React Router, TanStack Query, Axios, Recharts, Framer Motion, Lucide, Monaco, React Hook Form, Zod |
| [Backend](backend) | Java 21, Spring Web, Security, Data JPA, JDBC, Flyway, OpenAPI, MySQL, Apache POI, OpenPDF |
| [Engine](mutation-engine) | Java instrumentation, JavaParser, PIT Gregor, JUnit Platform, Surefire, JaCoCo, Python worker orchestration |
| [Analysis](analysis-service) | FastAPI, Pydantic, Uvicorn, Pandas, NumPy, SciPy, Scikit-learn |
| [Research](experiment-runner) | Independent seed sets, test-specific controls and nested replay horizons |

## Verification

Run `./scripts/run-demo.sh` or `.\scripts\run-demo.ps1` against a running stack. This creates isolated test accounts and real experiments. Use `MT_CLEANUP=1` to delete the temporary verification project after the check.

For native test suites install the prerequisites in the installation guide, then use `./scripts/run-tests.sh` or `.\scripts\run-tests.ps1`. GitHub Actions verifies the Java projects, Python analysis, React build and tests, Windows fixture and Compose integration.

## Research scope

The pilot used **one** boundary mutant, two test oracles and six conditions. The strict all-trials rule withheld strong support for four of six genuine boundary cases after 30 pairs. Read the [methodology](documentation/RESEARCH_METHODOLOGY.md), [rules](documentation/CLASSIFICATION_RULES.md) and [limitations](documentation/LIMITATIONS.md). The study does not establish real-world false-kill prevalence. Run only trusted projects.

[Architecture](documentation/SYSTEM_ARCHITECTURE.md) · [Database](documentation/DATABASE_DESIGN.md) · [Replay](documentation/REPLAY_ALGORITHM.md) · [Statistics](documentation/STATISTICAL_ANALYSIS.md) · [Bangla guide](STUDENT_GUIDE_BANGLA.md) · [Viva questions](documentation/VIVA_QUESTIONS.md) · [Project status](PROJECT_STATUS.md)

Developed by **Aniruddho Saha**, Department of Software Engineering, Daffodil International University. [GitHub](https://github.com/aniruddho13) · [References](documentation/REFERENCES.md) · [License notice](LICENSE)
