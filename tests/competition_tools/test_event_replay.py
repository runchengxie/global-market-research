from copy import deepcopy
import pytest
from competition_tools.evaluation.event_replay import scenarios, ns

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
REPORT = dict(schema="event-study.v1", market="SSE", samples=[SAMPLE])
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
    delayed = scenarios(REPORT, PLAN, template)["delayed"]
    assert (
        delayed["sessions"][1]["orders"][0]["information_ts_ns"] == START + 4 * DAY - 1
    )
    plan = deepcopy(PLAN)
    plan["observations"][0]["vintage"] = "revised"
    with pytest.raises(ValueError):
        scenarios(REPORT, plan, TEMPLATE)
