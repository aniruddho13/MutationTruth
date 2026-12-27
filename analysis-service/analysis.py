"""Analysis of measured outcomes only. Injection metadata is deliberately outside the model."""

import re
from collections import Counter
from fastapi import FastAPI, Body
import numpy as np
import pandas as pd
from pydantic import BaseModel, Field
from scipy.stats import binomtest
from sklearn.cluster import DBSCAN
from sklearn.feature_extraction.text import TfidfVectorizer

app = FastAPI(title="MutationTruth evidence analysis", version="1.0")


class Observation(BaseModel):
    outcome: str = "MISSING"
    wallMs: float = Field(0, ge=0)
    fingerprint: dict | None = None
    verified: bool = False


class Pair(BaseModel):
    original: Observation = Field(default_factory=Observation)
    mutant: Observation = Field(default_factory=Observation)


class Evidence(BaseModel):
    pairs: list[Pair] = Field(default=[], max_length=100)
    status: str = "KILLED"
    minimum: int = Field(5, ge=3, le=100)
    available: bool = True


def pct(x, n):
    return round(100 * x / n, 3) if n else None


def interval(x, n):
    if not n:
        return None
    ci = binomtest(x, n).proportion_ci(method="wilson")
    return [round(100 * v, 3) for v in ci]


@app.get("/health")
def health():
    return {"ready": True}


@app.post("/failure-similarity")
def similarity(left: dict, right: dict):
    def jaccard(a, b):
        a, b = set(a), set(b)
        return round(len(a & b) / len(a | b), 3) if a | b else None

    return dict(
        exact=bool(left.get("hash")) and left.get("hash") == right.get("hash"),
        sameClass=bool(left.get("exception"))
        and left.get("exception") == right.get("exception"),
        tokens=jaccard(
            *[re.findall(r"\w+", x.get("message", "").lower()) for x in (left, right)]
        ),
        frames=jaccard(left.get("frames", []), right.get("frames", [])),
    )


def verdict(e, c, shared, consistent, flaky, environment):
    a, b, d = c["A"], c["B"], c["D"]
    n = a + b + c["C"] + d
    if e.status == "NO_COVERAGE":
        return "NO_COVERAGE", "PIT found no covering test. Add a test before replay."
    if e.status == "TIMED_OUT" or any(
        "TIMEOUT" in (p.original.outcome, p.mutant.outcome) for p in e.pairs
    ):
        return "TIMEOUT", "A timeout interrupted measurement. Review the time budget."
    if e.status not in ("KILLED", "SURVIVED", "UNREPORTED") or any(
        "ERROR" in (p.original.outcome, p.mutant.outcome) for p in e.pairs
    ):
        return (
            "EXECUTION_ERROR",
            "Inspect worker and JVM errors before interpreting this mutant.",
        )
    if not e.available:
        return (
            "EXACT_REPLAY_UNAVAILABLE",
            "No verified replay target. Check the mutation identity and test selector.",
        )
    if n < e.minimum or c["X"]:
        return (
            "INCONCLUSIVE",
            f"Need at least {e.minimum} valid observations and no unresolved trials. Repeat with a larger budget.",
        )
    if a == n and consistent and not environment:
        return (
            "STRONGLY_SUPPORTED_KILL",
            f"All {n} originals passed. Every mutant failed with the same fingerprint. Check the asserted behavior.",
        )
    if c["C"] == n:
        return (
            "NO_KILL_OBSERVED",
            "Both versions passed every pair. Inspect coverage and test inputs.",
        )
    if b == shared and b and not a and not d:
        if e.status == "KILLED" and c["C"] and b >= 2:
            return (
                "SUSPECTED_FALSE_KILL",
                f"{b} matching failures and {c['C']} double passes, with no mutant-only failure. Recheck PIT's killing test in a clean environment.",
            )
        if environment:
            return (
                "SHARED_ENVIRONMENT_FAILURE_SUSPECTED",
                f"{b} matching failures suggest a shared condition. Inspect the failing dependency.",
            )
    if flaky:
        return (
            "FLAKY_TEST_SUSPECTED",
            f"Original outcomes vary. There are {a} mutant-only failures. Isolate the unstable fixture and repeat.",
        )
    return (
        "INCONCLUSIVE",
        "Conflicting or incomplete failure signatures. Review individual traces.",
    )


@app.post("/classify")
@app.post("/analyze")
def analyze(e: Evidence):
    table = {
        ("PASS", "FAIL"): "A",
        ("FAIL", "FAIL"): "B",
        ("PASS", "PASS"): "C",
        ("FAIL", "PASS"): "D",
    }
    cells = Counter(dict.fromkeys("ABCDX", 0))
    signatures = []
    matches = []
    env = False
    for i, p in enumerate(e.pairs, 1):
        cell = (
            table.get((p.original.outcome, p.mutant.outcome), "X")
            if p.original.verified and p.mutant.verified
            else "X"
        )
        cells[cell] += 1
        f = p.mutant.fingerprint or {}
        if cell == "A":
            signatures.append(f.get("hash"))
        if cell == "B":
            matches.append(
                dict(iteration=i, **similarity(p.original.fingerprint or {}, f))
            )
        env |= f.get("exception", "").startswith(
            ("java.sql.", "java.net.", "java.io.", "java.util.concurrent.")
        ) or any("lab.Fault." in s for s in f.get("frames", []))
    a, b, c, d, x = [cells[k] for k in "ABCDX"]
    n = a + b + c + d
    shared = sum(v["exact"] for v in matches)
    consistent = bool(signatures) and all(signatures) and len(set(signatures)) == 1
    flaky = bool((a + c) and (b + d))
    classification, reason = verdict(e, cells, shared, consistent, flaky, env)
    df = pd.DataFrame(
        [(p.original.wallMs, p.mutant.wallMs) for p in e.pairs],
        columns=["original", "mutant"],
    )
    wall = float(df.sum().sum())
    first = float(df.iloc[0].sum()) if len(df) else 0

    def rate(rows):
        valid = [r for r in rows if r.verified and r.outcome in ("FAIL", "PASS")]
        return pct(sum(r.outcome == "FAIL" for r in valid), len(valid))

    return dict(
        cells=cells,
        n=n,
        shared=shared,
        matches=matches,
        classification=classification,
        reason=reason,
        flaky=flaky,
        differenceFlag=bool(a and consistent),
        environmentFlag=env,
        originalRate=rate([p.original for p in e.pairs]),
        mutantRate=rate([p.mutant for p in e.pairs]),
        difference=pct(a - d, n),
        only=pct(a, n),
        both=pct(b, n),
        onlyCI=interval(a, n),
        originalCI=interval(b + d, n),
        mutantCI=interval(a + b, n),
        pValue=float(binomtest(a, a + d).pvalue) if a + d else (1.0 if n else None),
        reproducibility=(
            pct(max(Counter(signatures).values(), default=0), n)
            if all(signatures)
            else None
        ),
        wallMs=wall,
        overhead=pct(wall - first, first),
        originalSD=round(float(np.std(df.original)), 2) if len(df) else None,
        warning="Small sample" if n < 20 else "Dependence can limit inference",
    )


@app.post("/cluster-failures")
def cluster(failures: list[dict] = Body(max_length=4000)):
    if len(failures) < 2:
        return []
    docs = [
        " ".join(
            [str(f.get(k, "")) for k in ("exception", "message", "location", "test")]
            + f.get("frames", [])
            + ["duration" + str(int(np.log2(1 + max(0, f.get("wallMs", 0)))))]
        )
        for f in failures
    ]
    labels = DBSCAN(eps=0.32, min_samples=2, metric="cosine").fit_predict(
        TfidfVectorizer().fit_transform(docs)
    )
    return [
        dict(
            id=int(label),
            count=int(sum(labels == label)),
            representative=docs[list(labels).index(label)][:180],
            members=[i for i, x in enumerate(labels) if x == label],
        )
        for label in sorted(set(labels))
        if label >= 0
    ]


@app.post("/compare-experiments")
def compare(groups: list[Evidence]):
    rows = [analyze(g) for g in groups]
    for r in rows:
        r["adjustedP"] = (
            min(1, r["pValue"] * len(rows)) if r["pValue"] is not None else None
        )
    return rows


@app.post("/reliability")
def metrics(mutants: list[dict]):
    eligible = [m for m in mutants if m["status"] in ("KILLED", "SURVIVED")]
    killed = [m for m in eligible if m["status"] == "KILLED"]
    conclusive = [
        m
        for m in killed
        if m.get("classification")
        in ("STRONGLY_SUPPORTED_KILL", "NO_KILL_OBSERVED", "SUSPECTED_FALSE_KILL")
    ]
    strong = lambda l: sum(
        m.get("classification") == "STRONGLY_SUPPORTED_KILL" for m in l
    )
    return dict(
        eligible=len(eligible),
        observed=pct(len(killed), len(eligible)),
        supported=pct(strong(eligible), len(eligible)),
        reliability=pct(strong(conclusive), len(conclusive)),
        unresolved=len(killed) - len(conclusive),
        suspected=pct(
            sum(m["classification"] == "SUSPECTED_FALSE_KILL" for m in conclusive),
            len(conclusive),
        ),
        replayCoverage=pct(sum(bool(m.get("verified")) for m in killed), len(killed)),
    )
