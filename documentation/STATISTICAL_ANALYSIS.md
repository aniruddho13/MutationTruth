# Statistical analysis

Use one mutant record per experiment for population metrics. The same bytecode tested in two experiments contributes two run-specific observations. Distinct test counts are scoped to a project. Completed runs feed the dashboard. A zero denominator returns null and displays as N/A.

| Quantity | Definition |
| --- | --- |
| PIT mutation coverage | Percentage printed by PIT 1.17.4, detected mutants over all generated mutants, including uncovered candidates in the denominator |
| Observed kill percentage | KILLED / (KILLED + SURVIVED) |
| Evidence-supported percentage | Strongly supported eligible mutants / (KILLED + SURVIVED) |
| Kill reliability | Strongly supported PIT kills / conclusively assessed PIT kills |
| False-kill suspicion rate | Suspected false kills / conclusively assessed PIT kills |
| Replay coverage | PIT kills with at least one valid verified pair / PIT kills |
| Original and mutant failure rates | Failed verified outcomes / conclusive verified outcomes on each side |
| Overhead | (Time for all pairs minus time for first pair) / time for first pair |

Ratios display as percentages. Conclusive assessment for the reliability denominator means strong support, suspected false kill or no observed kill. Always inspect the denominator and replay coverage. A high reliability score may rest on a tiny subset.

For n = A+B+C+D, the paired effect in percentage points is 100(A−D)/n. A/n measures mutant-only failures and B/n measures shared failures. Report 95% Wilson score intervals on paired marginal rates and A/n. The exact two-sided McNemar calculation treats A as binomial with A+D trials and probability 0.5 under the null. The implementation uses p=1 when valid pairs exist without discordance. Empty samples have no p-value. Bonferroni adjustment multiplies by the supplied family size, capped at one. The application conservatively includes unreplayed candidates in the family.

A p-value describes incompatibility with a specified null model. It cannot establish causality or assign a probability to a real kill. Shared fixtures and repeated use of one method threaten independence. The standard deviation displayed for original wall time uses the observed population. Reproducibility is the largest matching A-signature count over n. Overhead includes JVM startup, omits compilation and compares against one pair.

The exploratory clusterer uses TF-IDF of exception type, normalized text, location, frames, test identity and a log-duration bucket. DBSCAN uses cosine distance, radius 0.32 and at least two records. It omits noise. Its groups are leads for trace inspection. No accuracy claim is made.
