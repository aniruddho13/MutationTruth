"""Private single-slot execution service. No upload, path or command parameter."""

from pathlib import Path
import os, json, re, shutil, tempfile, time, threading
import xml.etree.ElementTree as ET
from fastapi import FastAPI, HTTPException
from fastapi.responses import StreamingResponse
from pydantic import BaseModel, Field, model_validator
import replay

app = FastAPI(title="MutationTruth worker")
samples = Path(__file__).resolve().parents[1] / "sample-projects"
catalog = {x.name: x for x in samples.iterdir() if (x / "pom.xml").is_file()}
if os.getenv("MT_APPROVED_PROJECT"):
    catalog["approved"] = Path(os.environ["MT_APPROVED_PROJECT"]).resolve(strict=True)
operators = "DEFAULTS CONDITIONALS_BOUNDARY NEGATE_CONDITIONALS MATH INCREMENTS PRIMITIVE_RETURNS TRUE_RETURNS FALSE_RETURNS VOID_METHOD_CALLS EMPTY_RETURNS INVERT_NEGS NULL_RETURNS".split()
active = {}
lock = threading.Lock()


class Job(BaseModel):
    sample: str
    repetitions: int = Field(10, ge=1, le=100)
    seed: int = Field(42, ge=0, le=2147483647)
    probability: int = Field(20, ge=0, le=50)
    mode: str = "stable"
    operators: list[str] = Field(default=["DEFAULTS"], min_length=1, max_length=12)
    budget: int = Field(1, ge=1, le=20)
    timeout: int = Field(10, ge=1, le=60)
    keys: list[str] = Field(default=[], max_length=20)
    testClass: str = ""
    expected: dict[str, dict[str, str]] = Field(default_factory=dict)

    @model_validator(mode="after")
    def validate_job(self):
        if (
            self.sample not in catalog
            or self.mode not in replay.conditions
            or not set(self.operators) <= set(operators)
        ):
            raise ValueError("Invalid sample, condition or operator")
        if self.testClass and self.testClass not in sources(self.sample)["tests"]:
            raise ValueError("Invalid test class")
        return self


@app.get("/health")
def health():
    return dict(
        ready=replay.jar.is_file(),
        busy=bool(active),
        samples=list(catalog),
        operators=operators,
        modes=replay.conditions,
    )


@app.get("/source/{sample}")
def sources(sample: str):
    if sample not in catalog:
        raise HTTPException(404)
    root = catalog[sample] / "src"
    files = {
        p.relative_to(root).as_posix(): p.read_text()
        for p in root.rglob("*.java")
        if p.resolve().is_relative_to(root.resolve())
    }
    return dict(
        files=files,
        tests=[k[10:-5].replace("/", ".") for k in files if k.startswith("test/java/")],
    )


def baseline(root):
    results = []
    for file in sorted((root / "target/surefire-reports").glob("TEST-*.xml")):
        for case in ET.parse(file).findall("testcase"):
            issue = next(
                (x for x in case if x.tag in ("failure", "error", "skipped")), None
            )
            results.append(
                dict(
                    test=case.get("classname") + "#" + case.get("name"),
                    duration=round(float(case.get("time", "0")) * 1000),
                    outcome="PASS" if issue is None else issue.tag.upper(),
                    exception=issue.get("type") if issue is not None else None,
                    trace=issue.text if issue is not None else None,
                )
            )
    return results


def killing_test(m):
    match = re.search(r"\[class:([\w.$]+)\]/\[method:(\w+)\(\)\]", m["killingTest"])
    return "#".join(match.groups()) if match else ""


def execute(cfg, stop):
    with tempfile.TemporaryDirectory() as folder:
        root = Path(folder).resolve()
        orig = catalog[cfg.sample]
        shutil.copytree(orig / "src", root / "src")
        shutil.copyfile(orig / "pom.xml", root / "pom.xml")

        def call(cmd, seconds=120, maven=False):
            code, log = replay.run(cmd, root, seconds, stop, maven)
            if stop():
                raise replay.Cancelled()
            return code, log

        mvn = [os.getenv("MT_MAVEN", "mvn"), "-B", "-ntp", "-o"]
        if os.getenv("MT_CACHE"):
            mvn.append("-Dmaven.repo.local=" + os.environ["MT_CACHE"])
        if cfg.testClass:
            mvn.extend(["-Dtest=" + cfg.testClass, "-DtargetTests=" + cfg.testClass])
        ops = ",".join(cfg.operators)
        start = time.monotonic()
        yield dict(
            type="stage", message="Compiling and executing original JUnit 5 tests"
        )
        code, log = call(
            mvn
            + ["test", "org.pitest:pitest-maven:mutationCoverage", "-Dmutators=" + ops],
            240,
            True,
        )
        tests = baseline(root)
        coverage = {}
        xml = root / "target/site/jacoco/jacoco.xml"
        if xml.exists():
            for c in ET.parse(xml).findall("counter"):
                if c.get("type") == "LINE":
                    coverage = dict(
                        covered=int(c.get("covered")), missed=int(c.get("missed"))
                    )
        yield dict(
            type="baseline",
            tests=tests,
            coverage=coverage,
            buildMs=round((time.monotonic() - start) * 1000),
        )
        if not tests or any(t["outcome"] in ["FAILURE", "ERROR"] for t in tests):
            raise ValueError(
                "Baseline absent or failing. Check Surefire results and offline Maven cache. No valid PIT report."
            )
        if code or not (root / "target/pit-reports/mutations.xml").exists():
            raise ValueError(
                "PIT failed or produced no report. Verify operator and selected test coverage."
            )
        yield dict(
            type="stage",
            message="Matching PIT XML identifiers and regenerating bytecode",
        )
        cp = str(replay.jar) + os.pathsep + str(root / "target/classes")
        code, _ = call(
            [
                "java",
                "-Xmx256m",
                "-XX:TieredStopAtLevel=1",
                "-cp",
                cp,
                "lab.Generate",
                ops,
            ]
        )
        if code:
            raise ValueError("PIT XML or mutation regeneration failed")
        rows = json.loads((root / "manifest.json").read_text())
        rows.sort(
            key=lambda m: (
                not (m["mutatedMethod"] == "isPassed" and "Boundary" in m["mutator"]),
                m["line"],
                m["key"],
            )
        )
        selectable = []
        for m in rows:
            m["test"] = killing_test(m)
            if m["status"] == "SURVIVED":
                m["test"] = next(
                    (t["test"] for t in tests if t["outcome"] == "PASS"), ""
                )
            if (
                m["status"] in ("KILLED", "SURVIVED")
                and m.get("mutantHash")
                and m["test"]
            ):
                if not cfg.keys or m["key"] in cfg.keys:
                    selectable.append(m)
        selected = selectable[: cfg.budget] if not cfg.keys else selectable
        for m in selected:
            expected = cfg.expected.get(m["key"])
            if expected:
                if any(m.get(k) != expected[k] for k in ("originalHash", "mutantHash")):
                    raise ValueError(
                        "Replay rejected. Class bytes have changed since the selected run."
                    )
                if expected["test"] not in {
                    t["test"] for t in tests if t["outcome"] == "PASS"
                }:
                    raise ValueError(
                        "The requested test is no longer present in the original suite."
                    )
                m["test"] = expected["test"]
            for side, base in [
                ("original", "target/classes"),
                ("mutant", "variants/" + m["key"]),
            ]:
                code, listing = call(
                    ["javap", "-c", "-p", "-classpath", base, m["mutatedClass"]]
                )
                if not code:
                    m[side + "Code"] = listing
        score = re.search(r">> Generated (\d+) mutations Killed (\d+) \((\d+)%\)", log)
        yield dict(
            type="pit",
            mutants=rows,
            planned=len(selected) * cfg.repetitions,
            pitScore=int(score[3]) if score else None,
        )
        if cfg.keys and len(selected) != len(set(cfg.keys)):
            raise ValueError("Selected mutation no longer matches this build")
        for m in selected:
            yield dict(
                type="stage",
                message=f'Replaying {m["mutatedClass"]}.{m["mutatedMethod"]} · {m["key"][:8]} · {m["test"]}',
            )
            for pair in replay.pairs(root, m, m["test"], cfg, stop):
                yield dict(type="pair", pair=pair)
        yield dict(type="done")


@app.delete("/jobs/{job}")
def cancel(job: int):
    if job in active:
        active[job].set()
    return {"stopping": job in active}


@app.post("/jobs/{job}")
def submit(job: int, config: Job):
    if not lock.acquire(False):
        raise HTTPException(409, "Worker busy")
    stop = active[job] = threading.Event()

    def stream():
        try:
            for event in execute(config, stop.is_set):
                yield json.dumps(event) + "\n"
        except Exception as e:
            yield json.dumps(
                dict(
                    type="error",
                    message=str(e) if isinstance(e, ValueError) else type(e).__name__,
                )
            ) + "\n"
        finally:
            active.pop(job, None)
            lock.release()

    return StreamingResponse(stream(), media_type="application/x-ndjson")


@app.post("/validate")
def validate(config: Job):
    return {"valid": True}
