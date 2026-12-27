import pytest
from fastapi.testclient import TestClient
from analysis import app, analyze, Evidence, compare, cluster, metrics

client = TestClient(app)


def p(cell):
    def observation(out):
        return dict(
            outcome=out,
            verified=out != "MISSING",
            wallMs=5,
            fingerprint=(
                {
                    "hash": "signature",
                    "exception": (
                        "java.net.SocketTimeoutException"
                        if cell == "B"
                        else "AssertionError"
                    ),
                }
                if out == "FAIL"
                else None
            ),
        )

    return dict(
        original=observation("FAIL" if cell in "BD" else "PASS"),
        mutant=observation(
            "FAIL" if cell in "AB" else "MISSING" if cell == "X" else "PASS"
        ),
    )


def sample(cells):
    return Evidence(pairs=[p(s) for s in cells])


@pytest.mark.parametrize(
    "cells,verdict",
    [
        ("AAAAA", "STRONGLY_SUPPORTED_KILL"),
        ("BBBCC", "SUSPECTED_FALSE_KILL"),
        ("BBBBB", "SHARED_ENVIRONMENT_FAILURE_SUSPECTED"),
        ("ABAAA", "FLAKY_TEST_SUSPECTED"),
        ("CCCCC", "NO_KILL_OBSERVED"),
        ("AAAA", "INCONCLUSIVE"),
        ("AAAAAX", "INCONCLUSIVE"),
    ],
)
def test_rules(cells, verdict):
    assert analyze(sample(cells))["classification"] == verdict


def test_statistics():
    r = analyze(sample("AAABCD"))
    assert r["cells"] == dict(A=3, B=1, C=1, D=1, X=0)
    assert r["pValue"] == 0.625 and r["difference"] == 33.333 and r["only"] == 50
    assert r["onlyCI"][0] < 50 < r["onlyCI"][1] and r["overhead"] == 500
    assert analyze(sample("BBCC"))["pValue"] == 1


def test_empty():
    assert client.post("/analyze", json={}).json()["originalRate"] is None
    assert metrics([])["reliability"] is None
    assert analyze(sample("X"))["pValue"] is None


def test_matching():
    r = client.post(
        "/failure-similarity",
        json={
            "left": {"hash": "a", "exception": "e", "message": "red x"},
            "right": {"hash": "b", "exception": "e", "message": "blue x"},
        },
    ).json()
    assert not r["exact"] and r["sameClass"] and r["tokens"] == 0.333


def test_clusters():
    assert cluster([{}]) == []
    assert cluster([{"message": "offline"}] * 3)[0]["count"] == 3


def test_multiplicity():
    assert compare([sample("AAAAA")] * 2)[0]["adjustedP"] == 0.125


def test_no_leakage():
    assert analyze(Evidence(pairs=[dict(p("A"), condition="network")] * 6)) == analyze(
        sample("AAAAAA")
    )


def test_population():
    r = metrics(
        [
            dict(
                status="KILLED", verified=True, classification="STRONGLY_SUPPORTED_KILL"
            ),
            dict(status="KILLED"),
            dict(status="NO_COVERAGE"),
            dict(status="SURVIVED"),
        ]
    )
    assert (
        r["reliability"] == 100
        and r["unresolved"] == 1
        and r["replayCoverage"] == 50
        and r["supported"] == 33.333
    )
