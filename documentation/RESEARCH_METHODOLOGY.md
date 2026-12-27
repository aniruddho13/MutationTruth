# Pilot protocol

Use JDK 21, Python 3.12, the Python dependencies from both services and Maven. From the project root run the following.

```sh
./mvnw -B -f mutation-engine package
./mvnw -B -f sample-projects/grade test org.pitest:pitest-maven:mutationCoverage
python3 experiment-runner/collect.py
python3 experiment-runner/summarize.py
```

Collection regenerates the verified PIT boundary mutant. It writes a private manifest and JSON Lines per mode, split and test under `reports/`. Full matching files are reused. Start with a new output directory by moving that folder elsewhere for fresh timing measurements. The summarizer verifies the population and loaded hashes, then creates comparison.csv, strata.csv and runtime.svg. Research trials are standalone and stay outside the application database and dashboard.

1. Use stable PIT as a population reference. The compile and XML phase records one status per mutant. PIT identifies the failing test at 40. It supplies no paired decision for the negative control at 41.
2. Run five calibration pairs per mode and test with seeds 1009–1020. Keep the minimum at five. Use distinct seeds 9001–9012 for 30 evaluation pairs each. Hold injection probability at 30% for fault modes. Both members use the same condition and alternate order.
3. Compare the first pair with the first 5, 10, 20 and 30 pairs. Score the ability to establish a difference for a specific test. Positive ground truth follows directly from comparing >= and > at 40. At 41 both return true. These oracle labels are used after classification. The control carries UNREPORTED to prevent attribution of a PIT kill to a different test.
4. Count unresolved decisions explicitly. The binary analysis treats any decision without strong support as negative. Precision = TP/(TP+FP), recall = TP/(TP+FN), F1 = 2TP/(2TP+FP+FN). Empty denominators are undefined.

The study cannot measure false-kill detection sensitivity without independently known false PIT kills. It measures sensitivity to genuine test-specific changes in the presence of synthetic interference. Trial prefixes overlap and the conditions share code and fixtures.
