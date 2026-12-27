"""Run after compiling the engine and running PIT on grade. Private evidence stays in reports/."""

import json, sys
from pathlib import Path
from types import SimpleNamespace

root = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(root / "mutation-engine"))
import replay
import subprocess

grade = root / "sample-projects/grade"
subprocess.run(
    [
        "java",
        "-cp",
        str(replay.jar) + replay.os.pathsep + "target/classes",
        "lab.Generate",
        "DEFAULTS",
    ],
    cwd=grade,
    check=True,
)
mutant = next(
    m
    for m in json.loads((grade / "manifest.json").read_text())
    if m["mutatedMethod"] == "isPassed" and "Boundary" in m["mutator"]
)
assert "testPassBoundary()" in mutant["killingTest"] and mutant["status"] == "KILLED"
out = root / "reports"
out.mkdir(exist_ok=True)
(out / "population.json").write_text(json.dumps(mutant))
modes = ["stable", "flaky", "network", "database", "genuine", "combined"]
for split, n, base in [("calibration", 5, 1009), ("evaluation", 30, 9001)]:
    for i, mode in enumerate(modes):
        for method in ["testPassBoundary", "abovePass"]:
            file = out / f"{split}-{mode}-{method}.jsonl"
            if file.exists():
                old = [json.loads(line) for line in file.read_text().splitlines()]
                if len(old) == n and all(
                    r["key"] == mutant["key"]
                    and r["cell"] != "X"
                    and all(
                        r[v]["loaded"] == mutant[v + "Hash"]
                        for v in ("original", "mutant")
                    )
                    for r in old
                ):
                    continue
            cfg = SimpleNamespace(
                mode=mode,
                seed=base + 2 * i + int(method == "abovePass"),
                timeout=12,
                probability=30,
                repetitions=n,
            )
            print(split, mode, method, vars(cfg), flush=True)
            with file.open("w") as f:
                for pair in replay.pairs(
                    grade, mutant, "examples.GradeCalculatorTest#" + method, cfg
                ):
                    print(json.dumps(dict(pair, seed=cfg.seed)), file=f, flush=True)
                    assert pair["cell"] != "X", pair
