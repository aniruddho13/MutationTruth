# API guide

Open [Swagger UI](http://localhost:8080/swagger-ui/index.html) for the generated Spring schema. The API uses HTTP-only same-site session cookies. Include `X-MutationTruth: 1` on every write, including login. The React client sends it automatically. For the executable request sequence see [e2e.py](../tests/e2e.py).

| Route under /api | Verb | Purpose |
| --- | --- | --- |
| /health | GET | Check database, worker capabilities and analysis readiness |
| /auth/register, /auth/login | POST | JSON username and password, establish a session |
| /auth/me | GET | Current username |
| /auth/password, /auth/logout | POST | Change password with current and replacement, or invalidate session |
| /projects | GET, POST | List owned projects or create with name and sample |
| /projects/{id} | PATCH, DELETE | Use archived=true or confirm=exact-name as query parameter |
| /source-files/{sample} | GET | Approved Java files and test classes |
| /experiments | POST, GET | Start a run or fetch pages of 100 starting at page=0 |
| /experiments/{id} | GET | Full baseline, PIT results, pairs, statistics, clusters and events |
| /experiments/{id}/events | GET | SSE progress until terminal state |
| /experiments/{id}/cancel | POST | Cancel queued work or stop the worker |
| /experiments | DELETE | Explicit retention purge with days parameter |
| /dashboard | GET | Per-account totals and rates |
| /settings | GET, PUT | Account preferences |
| /reports/{id}/{format} | GET | json, pdf, xlsx or csv. Optional mutant and compare IDs |

Example body for a grade project with ID 1

```json
{"projectId":1,"mode":"network","seed":33,"probability":30,"repetitions":10,"minimum":5,"budget":1,"timeout":10,"operators":["DEFAULTS"],"testClass":"examples.GradeCalculatorTest"}
```

For an individual replay add `replayOf` with the previous experiment ID and `keys` containing selected mutation keys. The server resolves expected test and byte hashes against the authenticated account. The worker rejects changed class bytes.

FastAPI lists the statistical contract at [its documentation page](http://localhost:8000/docs). GET /health checks readiness. POST /analyze and /classify accept pairs and a PIT status. POST /compare-experiments processes a family of assessments. POST /reliability consumes one item per mutant. POST /failure-similarity compares two fingerprints. POST /cluster-failures groups observed failures. Never expose the internal worker to the public internet.
