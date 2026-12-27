"""Black-box checks against the live stack. Uses separate random accounts."""

import json, os, secrets, time, urllib.request, urllib.error, http.cookiejar, pathlib, zipfile, io

base = os.getenv("MT_API", "http://127.0.0.1:8080/api")


def connection():
    return urllib.request.build_opener(
        urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar())
    )


user = connection()


def call(path, body=None, client=user, method=None, expected=200):
    req = urllib.request.Request(
        base + path,
        None if body is None else json.dumps(body).encode(),
        {"X-MutationTruth": "1", "Content-Type": "application/json"},
        method=method,
    )
    try:
        res = client.open(req, timeout=45)
    except urllib.error.HTTPError as e:
        res = e
    raw = res.read()
    assert res.status == expected, (path, res.status, raw[:300])
    if raw and res.headers.get_content_type() == "application/json":
        return json.loads(raw)
    return raw


def wait(run):
    for _ in range(240):
        result = call("/experiments/" + str(run))
        if result["ended"]:
            print(
                run, result["state"], result["stage"], result["completed"], flush=True
            )
            return result
        time.sleep(2)
    raise TimeoutError(run)


def launch(**kwargs):
    config = dict(
        projectId=project,
        seed=33,
        mode="stable",
        repetitions=5,
        budget=1,
        minimum=5,
        timeout=15,
    )
    config.update(kwargs)
    return call("/experiments", config)["id"]


def account():
    return dict(
        username="check_" + secrets.token_hex(5), password=secrets.token_hex(12)
    )


if __name__ == "__main__":
    assert call("/health")["worker"]["ready"]
    credentials = account()
    call("/projects", expected=401)
    call("/auth/register", credentials)
    call("/auth/logout", {})
    call("/auth/login", credentials)
    project = call("/projects", dict(name="Boundary study", sample="grade"))["id"]
    call("/settings", dict(repetitions=5), method="PUT")
    assert call("/settings")["repetitions"] == 5
    first = wait(launch())
    assert first["state"] == "COMPLETE" and len(first["tests"]) == 10
    m = first["mutants"][0]
    assert m["status"] == "KILLED" and m["analysis"]["cells"]["A"] == 5
    assert m["analysis"]["classification"] == "STRONGLY_SUPPORTED_KILL"
    assert all(
        p[v]["loaded"] == m[v + "Hash"]
        for p in first["pairs"]
        for v in ["original", "mutant"]
    )
    assert m["originalHash"] != m["mutantHash"]
    second = wait(
        launch(
            keys=[m["key"]],
            replayOf=first["id"],
            mode="network",
            repetitions=10,
            probability=30,
        )
    )
    a = second["mutants"][0]["analysis"]
    assert a["flaky"] and a["shared"] == 2 and a["differenceFlag"]
    assert a["pValue"] == 0.0078125 and a["originalRate"] == 20
    summary = call("/dashboard")
    assert (
        summary["total"] == len(first["mutants"]) + len(second["mutants"])
        and summary["strong"] == 1
    )
    print(
        "Dashboard",
        summary["total"],
        "mutants",
        summary["killed"],
        "kills",
        summary["flaky"],
        "unstable tests",
        flush=True,
    )
    other = connection()
    call("/auth/register", account(), other)
    path = "/experiments/" + str(first["id"])
    call(path, client=other, expected=404)
    report = "/reports/" + str(first["id"]) + "/"
    call(report + "json", client=other, expected=404)
    assert call(report + "pdf").startswith(b"%PDF")
    assert len(zipfile.ZipFile(io.BytesIO(call(report + "xlsx"))).namelist()) >= 10
    assert len(call(report + "csv").splitlines()) == 6
    assert len(call(report + "json")["pairs"]) == 5
    job = launch(repetitions=100)
    time.sleep(3)
    call("/experiments/" + str(job) + "/cancel", {})
    assert wait(job)["state"] == "CANCELLED"
    call("/projects/" + str(project) + "?archived=true", method="PATCH")
    assert call("/projects")[0]["archived"]
    print(
        "Verified account",
        credentials["username"],
        "experiment IDs",
        first["id"],
        second["id"],
        flush=True,
    )
    if os.getenv("MT_CLEANUP") == "1":
        call("/projects/" + str(project) + "?confirm=Boundary%20study", method="DELETE")
        assert not call("/projects")
