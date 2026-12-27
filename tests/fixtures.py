"""Integration test against the compiled grade fixture and its real PIT report."""

import json
import os
from pathlib import Path
import subprocess
import sys

repo = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(repo / "mutation-engine"))
import replay

grade = repo / "sample-projects/grade"
subprocess.run(
    [
        "java",
        "-cp",
        str(replay.jar) + os.pathsep + "target/classes",
        "lab.Generate",
        "DEFAULTS",
    ],
    cwd=grade,
    check=True,
)
mutant = next(
    row
    for row in json.loads((grade / "manifest.json").read_text())
    if row["mutatedMethod"] == "isPassed" and "Boundary" in row["mutator"]
)
assert "testPassBoundary()" in mutant["killingTest"]
assert mutant["originalHash"] != mutant["mutantHash"]


def run(m, side, injected):
    return replay.probe(
        grade,
        m,
        "examples.GradeCalculatorTest#testPassBoundary",
        side,
        injected,
        20,
        lambda: False,
    )


for mode in replay.conditions:
    # Force the fixture to fire here. Schedule probability is tested separately.
    condition = "clean" if mode in ("stable", "genuine") else mode
    original, changed = (
        run(mutant, side, condition) for side in ("original", "mutant")
    )
    assert original["verified"] and changed["verified"]
    if condition == "clean":
        assert original["outcome"] == "PASS" and changed["outcome"] == "FAIL"
        assert changed["expected"] == "true" and changed["actual"] == "false"
    else:
        assert original["outcome"] == changed["outcome"] == "FAIL"
        assert original["fingerprint"] == changed["fingerprint"]
    print(
        mode, original["outcome"], changed["outcome"], changed["exception"], flush=True
    )

wrong_identity = dict(mutant, mutantHash=mutant["originalHash"])
rejected = run(wrong_identity, "mutant", "clean")
assert rejected["outcome"] == "ERROR" and not rejected["verified"]
print("Rejected a deliberately mismatched expected class hash")
