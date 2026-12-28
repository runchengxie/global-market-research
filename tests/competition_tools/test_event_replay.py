from copy import deepcopy
import json
import subprocess
import sys

import pytest
from competition_tools.evaluation.event_replay import scenarios as prepare, ns

DAY = 86400 * 10**9
START = 1735781400000000000
SAMPLE = dict(
    id="one",
    version=1,
    issuer="AAA",
    sha256="a" * 64,
    disputed=False,
    known_at="2025-01-01T01:30:00Z",
    session="2025-01-02T01:30:00Z",
)
CALENDAR = dict(
    market="SSE",
    expected=["one"],
    calendar_start="2025-01-01T00:00:00Z",
    opens=[f"2025-01-0{day}T09:30:00+08:00" for day in (2, 3, 6)],
)
# Generated independently by the offline R3 provider on the synthetic calendar.
LOCK = dict(
    schema="replay-inputs.v1",
    market="SSE",
    expected_count=1,
    expected_sha256="79b2a602ceb42ef0c50814dc8e90274ab9c06e8fc8fab32355703f1dd6ccb452",
    calendar_start="2025-01-01T00:00:00+00:00",
    open_count=3,
    opens_sha256="6e1bb2d4a8bd89665a7b19f288b05305294ee255d890e9cfb21376453d6f0b0b",
    history_sha256="b" * 64,
)
REPORT = dict(
    schema="event-study.v1",
    as_of="2025-01-07T00:00Z",
    market="SSE",
    expected=1,
    samples=[SAMPLE],
    input_lock=LOCK,
    history_sha256=LOCK["history_sha256"],
    lock_verified=True,
)
PLAN = dict(
    market="SSE",
    id="one",
    version=1,
    sha256="a" * 64,
    issuer="AAA",
    symbol="AAA",
    quantity="100",
    decision_ns=START - 10,
    observations=[
        dict(
            kind=k,
            series=k,
            vintage="first",
            released_ns=START - 100,
            seen_ns=START - 50,
        )
        for k in ("macro", "overseas", "cross_asset")
    ],
)
TEMPLATE = dict(
    schema_version="engine_request.v2",
    currency="CNY",
    fee_bps="10",
    instruments=[dict(symbol="AAA")],
    sessions=[
        dict(
            open_ts_ns=START + d * DAY,
            valuation_ts_ns=START + d * DAY + 100,
            quotes=[dict(symbol="AAA", tradable=d != 0)],
            orders=[],
        )
        for d in (0, 1, 4)
    ],
)


def scenarios(report, plan, template, calendar=CALENDAR, lock=LOCK):
    return prepare(report, plan, template, calendar=calendar, lock=lock)


def test_timestamped_controls_skip_holiday_and_leave_halt_to_engine():
    controls = scenarios(REPORT, PLAN, TEMPLATE)
    assert ns(SAMPLE["session"]) == START
    assert (
        controls["base"]["sessions"][0]["orders"][0]["information_ts_ns"] == START - 10
    )
    assert not controls["base"]["sessions"][0]["quotes"][0]["tradable"]
    assert controls["zero_cost"]["fee_bps"] == "0"
    delayed = controls["delayed"]["sessions"]
    assert not delayed[0]["orders"]
    assert delayed[1]["orders"][0]["information_ts_ns"] == START + DAY - 1
    assert not TEMPLATE["sessions"][0]["orders"]


def test_no_lookahead_or_embedded_orders():
    for field in ("released_ns", "seen_ns"):
        plan = deepcopy(PLAN)
        plan["observations"][0][field] = START
        with pytest.raises(ValueError):
            scenarios(REPORT, plan, TEMPLATE)
    with pytest.raises(ValueError):
        scenarios(REPORT, dict(PLAN, decision_ns=START), TEMPLATE)
    with pytest.raises(ValueError):
        scenarios(REPORT, dict(PLAN, sha256="b" * 64), TEMPLATE)
    with pytest.raises(ValueError):
        scenarios(dict(REPORT, samples=[dict(SAMPLE, disputed=True)]), PLAN, TEMPLATE)
    template = deepcopy(TEMPLATE)
    template["sessions"][1]["orders"].append({})
    with pytest.raises(ValueError):
        scenarios(REPORT, PLAN, template)


def test_delayed_case_advances_by_local_session_across_market_closure():
    template = deepcopy(TEMPLATE)
    del template["sessions"][1]
    with pytest.raises(ValueError):
        scenarios(REPORT, PLAN, template)
    calendar = dict(CALENDAR, opens=CALENDAR["opens"][::2])
    lock = dict(
        LOCK,
        open_count=2,
        opens_sha256="c9da42e37ac8d72e235f38a4774d8a000fb580d3b294435d7ed55e163de4319d",
    )
    delayed = scenarios(dict(REPORT, input_lock=lock), PLAN, template, calendar, lock)[
        "delayed"
    ]
    assert (
        delayed["sessions"][1]["orders"][0]["information_ts_ns"] == START + 4 * DAY - 1
    )
    plan = deepcopy(PLAN)
    plan["observations"][0]["vintage"] = "revised"
    with pytest.raises(ValueError):
        scenarios(REPORT, plan, TEMPLATE)


@pytest.mark.parametrize(
    "change",
    [
        dict(lock_verified=False),
        dict(lock_verified=1),
        dict(history_sha256="c" * 64),
        dict(expected=True),
        dict(input_lock=dict(LOCK, expected_count=True)),
        dict(as_of=None),
        dict(as_of="2025-01-02T01:30:00Z"),
        dict(as_of="2025-01-06T01:30:00Z"),
        dict(samples=[dict(SAMPLE, version=True)]),
        dict(samples=[SAMPLE, dict(SAMPLE, sha256="e" * 64)]),
        dict(samples=[dict(SAMPLE, known_at="2024-12-30T01:30:00Z")]),
    ],
)
def test_only_elapsed_controls_from_a_single_locked_version(change):
    with pytest.raises(ValueError):
        scenarios(dict(REPORT, **change), PLAN, TEMPLATE)


def test_calendar_and_history_are_bound_to_the_separate_manifest():
    for calendar in (
        dict(CALENDAR, expected=["another"]),
        dict(CALENDAR, market="SZSE"),
        dict(CALENDAR, opens=CALENDAR["opens"][::2]),
        dict(CALENDAR, opens=CALENDAR["opens"][::-1]),
        dict(CALENDAR, history_sha256="a" * 64),
    ):
        with pytest.raises(ValueError):
            scenarios(REPORT, PLAN, TEMPLATE, calendar)
    with pytest.raises(ValueError):
        scenarios(REPORT, PLAN, TEMPLATE, lock=dict(LOCK, history_sha256="c" * 64))
    with pytest.raises(ValueError):
        scenarios(REPORT, dict(PLAN, version=True), TEMPLATE)
    with pytest.raises(ValueError):
        scenarios(REPORT, PLAN, TEMPLATE, lock=None)


def test_contiguous_subset_keeps_exact_session_and_explicit_cutoff():
    template = dict(TEMPLATE, sessions=TEMPLATE["sessions"][:2])
    equivalent = dict(CALENDAR, opens=[SAMPLE["session"], *CALENDAR["opens"][1:]])
    report = dict(REPORT, as_of="2025-01-03T01:30:00.000001Z")
    assert scenarios(report, PLAN, template, equivalent)["base"]["sessions"][0][
        "orders"
    ]
    shifted = deepcopy(template)
    shifted["sessions"][1]["open_ts_ns"] += 1
    with pytest.raises(ValueError):
        scenarios(REPORT, PLAN, shifted)
    # A hand-edited sample cannot skip the first open after it became known.
    later = dict(SAMPLE, session="2025-01-03T01:30:00Z")
    with pytest.raises(ValueError):
        scenarios(
            dict(REPORT, samples=[later]),
            dict(PLAN, decision_ns=START + DAY - 10),
            TEMPLATE,
        )


def test_observation_at_open_uses_the_next_open_and_a_later_window():
    at_open = dict(
        SAMPLE, known_at=SAMPLE["session"], session="2025-01-03T09:30:00+08:00"
    )
    plan = dict(PLAN, decision_ns=START + DAY - 10)
    window = dict(TEMPLATE, sessions=TEMPLATE["sessions"][1:])
    cases = scenarios(dict(REPORT, samples=[at_open]), plan, window)
    assert (
        cases["base"]["sessions"][0]["orders"][0]["information_ts_ns"]
        == plan["decision_ns"]
    )
    assert (
        cases["delayed"]["sessions"][1]["orders"][0]["information_ts_ns"]
        == START + 4 * DAY - 1
    )
    with pytest.raises(ValueError):
        scenarios(
            dict(REPORT, samples=[dict(at_open, session=SAMPLE["session"])]),
            plan,
            window,
        )


def test_cli_rejects_duplicate_keys_without_echoing_input(tmp_path):
    def write(name, item):
        path = tmp_path / name
        path.write_text(json.dumps(item), encoding="utf-8")
        return str(path)

    call = [
        sys.executable,
        "-B",
        "-m",
        "competition_tools.evaluation.event_replay",
        write("report.json", REPORT),
        write("plan.json", PLAN),
        write("template.json", TEMPLATE),
        "--calendar",
        write("calendar.json", CALENDAR),
        "--lock",
        write("lock.json", LOCK),
        "--case",
        "delayed",
    ]
    assert (
        json.loads(subprocess.check_output(call))
        == scenarios(REPORT, PLAN, TEMPLATE)["delayed"]
    )
    (tmp_path / "plan.json").write_text(
        '{"id":"hidden-private-id",' + json.dumps(PLAN)[1:]
    )
    bad = subprocess.run(call, capture_output=True)
    assert bad.returncode == 2 and not bad.stdout
    for text in (b"hidden-private-id", b"Traceback", str(tmp_path).encode()):
        assert text not in bad.stderr
