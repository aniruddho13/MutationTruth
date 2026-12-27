"""Compare nested trial prefixes against independently defined test-input oracles."""

import csv, json, sys
from pathlib import Path
from collections import Counter

root = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(root / "analysis-service"))
from analysis import Evidence, analyze, pct

folder = root / "reports"
m = json.loads((folder / "population.json").read_text())
assert m["status"] == "KILLED" and "testPassBoundary()" in m["killingTest"]
durations = []
rows = []
strata = []
for file in sorted(folder.glob("evaluation-*.jsonl")):
    pairs = [json.loads(l) for l in file.read_text().splitlines()]
    assert len(pairs) == 30
    for pair in pairs:
        assert pair["key"] == m["key"] and all(
            pair[side]["loaded"] == m[side + "Hash"] for side in ["original", "mutant"]
        )
    strata.append((file.stem.split("-")[1], pairs))
assert len(strata) == 12
for n in [1, 5, 10, 20, 30]:
    counts = Counter()
    for mode, pairs in strata:
        # Only the reported killing test can support a suspected false PIT kill.
        reported = pairs[0]["test"].split("#")[1] + "()" in m["killingTest"]
        result = analyze(
            Evidence(status=m["status"] if reported else "UNREPORTED", pairs=pairs[:n])
        )
        label = result["classification"]
        positive = (
            result["cells"]["A"] == 1 if n == 1 else label == "STRONGLY_SUPPORTED_KILL"
        )
        # Attach the oracle only after assessment.
        truth = {"testPassBoundary": True, "abovePass": False}[
            pairs[0]["test"].split("#")[1]
        ]
        counts[("t" if positive == truth else "f") + ("p" if positive else "n")] += 1
        counts["suspected"] += int(label == "SUSPECTED_FALSE_KILL")
        counts["unresolved"] += (
            int(
                label
                not in [
                    "STRONGLY_SUPPORTED_KILL",
                    "SUSPECTED_FALSE_KILL",
                    "NO_KILL_OBSERVED",
                ]
            )
            if n > 1
            else 0
        )
        counts["wallMs"] += int(result["wallMs"])
        counts["observed"] += int(result["cells"]["A"] > 0)
        rows.append(
            dict(
                mode=mode,
                seed=pairs[0]["seed"],
                test=pairs[0]["test"],
                n=n,
                expectedDifference=truth,
                **result["cells"],
                decision=label if n > 1 else pairs[0]["cell"],
                p=result["pValue"],
                wallMs=result["wallMs"],
            )
        )
    t, f, l = counts["tp"], counts["fp"], counts["fn"]
    if n == 1:
        base = counts["wallMs"]
    durations.append(
        dict(
            pairs=n,
            mutants=1,
            testExecutions=n * 24,
            **{
                k: counts[k]
                for k in "observed tp tn fp fn suspected unresolved wallMs".split()
            },
            precision=pct(t, t + f),
            recall=pct(t, t + l),
            f1=pct(2 * t, 2 * t + f + l),
            overhead=pct(counts["wallMs"] - base, base),
        )
    )
for name, values in [("comparison", durations), ("strata", rows)]:
    with (folder / (name + ".csv")).open("w", newline="") as file:
        w = csv.DictWriter(file, fieldnames=list(values[0]))
        w.writeheader()
        w.writerows(values)
bars = []
for i, r in enumerate(durations):
    y = 75 + i * 40
    bars.append(
        f'<text x="26" y="{y+16}">{r["pairs"]}</text><rect x="85" y="{y}" height="23" fill="#236fed" rx="4" width="{r["wallMs"]/durations[-1]["wallMs"]*410:.1f}"/><text x="515" y="{y+17}">{r["wallMs"]/1000:.1f} s</text>'
    )
chart = (
    '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 620 300"><rect width="620" height="300" fill="#0e1628"/><g font-family="sans-serif" fill="#fff" font-size="15"><text x="26" y="35" font-size="19">Pairs per case and total execution time across 12 cases</text>'
    + "".join(bars)
    + "</g></svg>"
)
(folder / "runtime.svg").write_text(chart)
print((folder / "comparison.csv").read_text())
