# Research questions

Can controlled re-execution improve the reliability of mutation testing results?

| Question | Measurement | Remaining threat |
| --- | --- | --- |
| How often do unstable tests produce suspicious kills? | Suspected count divided by conclusively assessed PIT kills, alongside the number of variable originals | A clean PIT run may exclude unstable tests |
| Can we distinguish unrelated failures? | A, B, C and D frequencies, matching signatures and a known boundary control | Matching errors can arise independently |
| What does repetition cost? | Process wall time for equal test populations at successive horizons | Shared CPU and JVM startup variation |
| Can the rules retain genuine kills? | Recall and unresolved share under independently defined test oracles | One mutant cannot represent the operator population |

See the [protocol](RESEARCH_METHODOLOGY.md) before interpreting any percentage.
