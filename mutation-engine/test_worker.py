import pytest
from worker import Job, baseline, killing_test
from replay import schedule, fingerprint


def test_schedule():
    a = list(schedule(33, "network", 30, 10))
    assert a == list(schedule(33, "network", 30, 10))
    assert (
        a[0][1] == list(reversed(a[1][1])) and [x[0] for x in a].count("network") == 2
    )


def test_selector():
    assert (
        killing_test({"killingTest": "abc.[class:a.Tests]/[method:boundary()]"})
        == "a.Tests#boundary"
    )


def test_fingerprint():
    def f(tmp, v):
        return fingerprint(
            dict(
                message="Error in /tmp/" + tmp,
                exception="AssertionError",
                expected=str(v),
            ),
            "t",
        )["hash"]

    assert f("tmp1", 1) == f("tmp2", 1) != f("tmp2", 2)


def test_unsafe_input():
    for args in [
        dict(sample="../"),
        dict(sample="grade", repetitions=101),
        dict(sample="grade", operators=["-Dcustom"]),
    ]:
        with pytest.raises(ValueError):
            Job(**args)


def test_baseline(tmp_path):
    dir = tmp_path / "target/surefire-reports"
    dir.mkdir(parents=True)
    (dir / "TEST-x.xml").write_text(
        '<testsuite><testcase name="t" classname="X"><failure type="Error">trace</failure></testcase></testsuite>'
    )
    assert baseline(tmp_path)[0]["outcome"] == "FAILURE"
