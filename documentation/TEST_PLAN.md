# Verification plan

| Layer | Procedure | Expected evidence |
| --- | --- | --- |
| Java | Run Maven verify in backend and mutation-engine | Workbook reopens, missing values remain explicit, salts differ, matching labels count once, PIT identifiers and class digests are checked |
| Fixtures | Run Maven test and mutationCoverage for each sample | Ten passing baseline tests per sample, JaCoCo counters, XML and HTML reports |
| JVM replay | Run python tests/fixtures.py after building the grade and engine modules | Twelve verified conditions and rejection of a deliberately mismatched expected digest |
| Python | Run python -m pytest analysis-service mutation-engine | Matrix, matching, Wilson bounds, zero denominators, rules, family correction, empty clusters, selectors and fault schedules |
| React | Run npm run lint, npm test and npm run build | Validated form, grade example, filtering and unavailable metrics |
| Integration | Run tests/e2e.py on the running stack | Register, log in, create project, verify byte hashes and repeated evidence, reject cross-account access, download files, cancel and archive |
| Database | Compare dashboard with the SQL in DATABASE_DESIGN.md | Counts agree after restart and V2 reconciliation |
| Browser | Log in and open every workspace section, compare the 40/41 inputs, filter isPassed, inspect cell B and download PDF | Three isPassed mutants under DEFAULTS, two shared failures for the configured network example |
| Desktop and mobile | Check 1440×900 and 390×844, switch theme and navigation | No page-width overflow on the overview, tables can scroll inside panels |
| Deployment | Validate Compose, wait for readiness and run the demo from the host | MySQL, worker, API, analysis and browser proxy communicate |

Exercise error handling with a rejected test class, a missing project, an incorrect project deletion confirmation and cancellation during build. Avoid unsafe uploaded projects. A simulation uses local exceptions only. For CI see [the workflow](../.github/workflows/verify.yml).
