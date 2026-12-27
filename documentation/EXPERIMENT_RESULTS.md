# Controlled pilot results

The study followed one bytecode mutant and two inputs through six scheduled conditions. The strict rule missed genuine differences when a shared failure masked some comparisons. These data provide no estimate of how often real PIT kills are false.

## Conventional run

All 60 original tests passed, ten in each Maven project. These are the full default PIT runs. Counts from later selective replays have different denominators.

| Project | Generated | Killed | Survived | No coverage |
| --- | ---: | ---: | ---: | ---: |
| Calculator | 12 | 10 | 0 | 2 |
| Grades | 15 | 15 | 0 | 0 |
| Bank | 13 | 13 | 0 | 0 |
| Shop | 15 | 14 | 1 | 0 |
| Inventory | 12 | 12 | 0 | 0 |
| Registration | 14 | 14 | 0 | 0 |
| **Total** | **81** | **78** | **1** | **2** |

On the grade sample, PIT reported 15/15 detected and JaCoCo covered 6/6 executable lines. PIT attributed the `isPassed(I)Z` boundary edit at instruction 5 to `testPassBoundary`. Its verified regenerated class had SHA-256 `1c887be17063a4824b126e0120dfc5eeba746d851d412c19d52cdece63aa3195` in the Cloud build.

## Comparison on the evaluation split

The 12 cases consist of six modes crossed with two test methods. Only the method at 40 has an expected difference. For one trial, A counts as a positive. For repeated trials, only STRONGLY_SUPPORTED_KILL counts as a positive. Therefore an unresolved decision can also be a false negative under this strict scoring policy. Each row uses a prefix of the same observations. Do not sum rows.

| Pairs per case | JVM executions | TP | TN | FP | FN | Unresolved | Precision | Recall | F1 | Wall time (s) | Extra time vs one pair |
| ---:| ---:| ---:| ---:| ---:| ---:| ---:| ---:| ---:| ---:| ---:| ---:|
| 1 | 24 | 6 | 6 | 0 | 0 | 0 | 100% | 100% | 100% | 23.366 | 0% |
| 5 | 120 | 3 | 6 | 0 | 3 | 4 | 100% | 50% | 66.7% | 107.575 | 360.4% |
| 10 | 240 | 2 | 6 | 0 | 4 | 7 | 100% | 33.3% | 50% | 219.032 | 837.4% |
| 20 | 480 | 2 | 6 | 0 | 4 | 8 | 100% | 33.3% | 50% | 432.782 | 1752.2% |
| 30 | 720 | 2 | 6 | 0 | 4 | 8 | 100% | 33.3% | 50% | 635.740 | 2620.8% |

![Measured execution times](images/runtime.svg)

The one-pair result benefited from the chosen first draws. Six cases exhibited at least one mutant-only failure at each horizon. No reported kill met the suspected-false-kill rule. At 30 pairs the unresolved share was 8/12. A single missed positive would change recall by 16.7 percentage points. The tiny related sample cannot validate a predictive model or rank techniques in general.

| Mode | Seed at 40 | A / B at 40 | Seed at 41 | B / C at 41 |
| --- | ---: | ---: | ---: | ---: |
| Stable | 9001 | 30 / 0 | 9002 | 0 / 30 |
| Flaky | 9003 | 23 / 7 | 9004 | 12 / 18 |
| Network | 9005 | 23 / 7 | 9006 | 4 / 26 |
| Database | 9007 | 21 / 9 | 9008 | 9 / 21 |
| Genuine | 9009 | 30 / 0 | 9010 | 0 / 30 |
| Combined | 9011 | 21 / 9 | 9012 | 10 / 20 |

No D or excluded pair occurred. All 840 class loads across 60 calibration and 360 evaluation pairs matched their expected hashes. Timings include JVM startup and process I/O. Shared CPU load varied. Stable and genuine use the same clean condition, and combined and flaky use the same fixture with different seeds.

## End-to-end application check

The separate interactive stable run recorded 10 A, an exact two-sided p of 0.001953125 and a 95% Wilson interval of 72.247–100% for A. The network run with seed 33 and 30% injection recorded 8 A and 2 B. Both shared failures matched exactly. The mutant-only interval was 49.016–94.332%, raw p was 0.0078125, and Bonferroni p was 0.1171875 across the 15 candidates. The assessment flagged varying originals alongside a consistent mutant-only signature. Fourteen mutants in each run remained unreplayed.
