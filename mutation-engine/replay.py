"""Paired execution in disposable working directories with a fresh JVM per observation."""

import datetime as dt
import hashlib
import json
import os
from pathlib import Path
import random
import re
import signal
import subprocess
import tempfile
import time

jar = Path(__file__).resolve().parent / "target/mutation-engine-1.0.0.jar"
conditions = [
    "stable",
    "flaky",
    "network",
    "database",
    "slow",
    "order",
    "fixture",
    "resource",
    "external",
    "genuine",
    "combined",
    "shared",
]


class Cancelled(Exception):
    pass


def run(args, root, seconds, cancelled=lambda: False, maven=False):
    env = {
        k: os.environ[k]
        for k in (
            "PATH",
            "JAVA_HOME",
            "SystemRoot",
            "WINDIR",
            "LANG",
            "HOME",
            "TEMP",
            "TMP",
        )
        if k in os.environ
    }
    if maven:
        env["MAVEN_OPTS"] = "-Xmx384m -XX:TieredStopAtLevel=1"
    start = time.monotonic()
    with tempfile.TemporaryFile() as output:
        p = subprocess.Popen(
            args,
            cwd=root,
            env=env,
            stdout=output,
            stderr=subprocess.STDOUT,
            start_new_session=os.name != "nt",
        )
        while p.poll() is None:
            if cancelled() or time.monotonic() - start > seconds:
                if os.name == "nt":
                    subprocess.run(
                        ["taskkill", "/F", "/T", "/PID", str(p.pid)], check=False
                    )
                else:
                    os.killpg(p.pid, signal.SIGKILL)
                p.wait()
                if cancelled():
                    raise Cancelled()
                raise TimeoutError()
            try:
                p.wait(timeout=0.08)
            except subprocess.TimeoutExpired:
                pass
        output.seek(0)
        return p.returncode, output.read().decode(errors="replace")


def fingerprint(row, test):
    msg = re.sub(
        r"(?i)\b[\da-f]{8}-(?:[\da-f]{4}-){3}[\da-f]{12}\b|\d{4}-\d\d-\d\dT[0-9:.Z+-]+|(?:/tmp/|[A-Za-z]:\\[^\s]+\\Temp\\)\S+",
        "<variable>",
        row.get("message", ""),
    )
    frames = [
        f.strip()
        for f in row.get("trace", "").splitlines()
        if "at examples." in f or "at lab.Fault." in f
    ]
    assertion = re.search(
        r"org.junit.jupiter.api.Assertions\.(\w+)\(", row.get("trace", "")
    )
    details = dict(
        exception=row["exception"],
        message=msg,
        test=test,
        frames=frames[:6],
        location=frames[0] if frames else test,
        assertion=assertion[1] if assertion else None,
        expected=row.get("expected"),
        actual=row.get("actual"),
    )
    return {
        **details,
        "hash": hashlib.sha256(
            json.dumps(details, sort_keys=True).encode()
        ).hexdigest(),
    }


def probe(root, m, test, side, condition, timeout, stop):
    paths = [root / "target/classes", root / "target/test-classes", jar]
    if side == "mutant":
        paths.insert(0, root / "variants" / m["key"])
    target = m["mutatedClass"].replace(".", "/")
    cmd = [
        "java",
        "-XX:TieredStopAtLevel=1",
        "-Xmx96m",
        f"-javaagent:{jar}={target}",
        f"-Dlab.condition={condition}",
        "-cp",
        os.pathsep.join(map(str, paths)),
        "lab.Probe",
        test,
        m[side + "Hash"],
    ]
    stamp = dt.datetime.now(dt.timezone.utc).isoformat()
    start = time.monotonic()
    with tempfile.TemporaryDirectory() as tmp:
        try:
            code, log = run(cmd, tmp, timeout, stop)
            result = Path(tmp, "result.json")
            row = (
                json.loads(result.read_text())
                if not code and result.exists()
                else {
                    "outcome": "ERROR",
                    "message": "Replay JVM exited without evidence",
                }
            )
        except TimeoutError:
            row = {"outcome": "TIMEOUT"}
    row.update(
        timestamp=stamp,
        wallMs=round(1000 * (time.monotonic() - start)),
        verified=row.get("loaded") == m[side + "Hash"],
    )
    if row.get("exception"):
        row["fingerprint"] = fingerprint(row, test)
    return row


def schedule(seed, mode, probability, reps):
    rng = random.Random(seed)
    for i in range(reps):
        injected = (
            mode not in ("stable", "genuine") and rng.random() < probability / 100
        )
        yield mode if injected else "clean", (
            ["original", "mutant"] if (seed + i) % 2 == 0 else ["mutant", "original"]
        )


def pairs(root, m, test, config, stop=lambda: False):
    for i, (condition, order) in enumerate(
        schedule(config.seed, config.mode, config.probability, config.repetitions), 1
    ):
        pair = dict(
            iteration=i, order=order, condition=condition, key=m["key"], test=test
        )
        for side in order:
            if stop():
                raise Cancelled()
            pair[side] = probe(root, m, test, side, condition, config.timeout, stop)
        pair["cell"] = {
            ("PASS", "FAIL"): "A",
            ("FAIL", "FAIL"): "B",
            ("PASS", "PASS"): "C",
            ("FAIL", "PASS"): "D",
        }.get((pair["original"]["outcome"], pair["mutant"]["outcome"]), "X")
        yield pair
