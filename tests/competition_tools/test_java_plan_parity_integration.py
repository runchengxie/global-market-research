"""Real cross-language checks, required by the independent Java CI job."""

import json
import os

import pytest

from competition_tools.java_plan_parity import compare_plans


@pytest.mark.skipif(
    not os.environ.get("PAPER_PARITY_JAR"), reason="Java CI supplies packaged planner"
)
@pytest.mark.parametrize(
    "case,expected",
    [
        ("us_buy", "quantity_delta_match"),
        ("us_sell", "quantity_delta_match"),
        ("no_change", "quantity_delta_match"),
        ("jp_stock", "quantity_delta_match"),
        ("jp_etf", "quantity_delta_match"),
        ("weight_only", "not_comparable"),
        ("stale", "not_comparable"),
        ("cash", "not_comparable"),
        ("kill", "not_comparable"),
        ("budget", "not_comparable"),
    ],
)
def test_real_planners_on_shared_inputs(tmp_path, case, expected):
    symbol = (
        "7203.T" if case == "jp_stock" else "1306.T" if case == "jp_etf" else "AAPL.US"
    )
    jp = symbol.endswith(".T")
    quantity = "100" if case == "jp_stock" else "2"
    position = "3" if case == "us_sell" else quantity if case == "no_change" else "0"
    at = "2026-12-11T00:00:01Z"
    target = {
        "schema_version": "1.0",
        "strategy_id": "synthetic",
        "market": "JP" if jp else "US",
        "as_of": "2026-12-11T00:00:00Z",
        "targets": [{"symbol": symbol, "weight": "0.5", "quantity": quantity}],
    }
    if case == "weight_only":
        del target["targets"][0]["quantity"]
    if case == "budget":
        target["targets"][0]["weight"] = "0.0001"
    facts = {
        "account": "DU_SYNTHETIC",
        "nav": "100000",
        "settledCash": "0" if case == "cash" else "100000",
        "baseCurrency": "JPY" if jp else "USD",
        "at": at,
        "maxOrderNotional": "100000",
        "killSwitch": case == "kill",
        "instruments": {
            symbol: {
                "conId": 1001,
                "currency": "JPY" if jp else "USD",
                "lot": 100 if case == "jp_stock" else 1,
                "bid": "100",
                "ask": "100.25",
                "at": "2026-12-10T00:00:00Z" if case == "stale" else at,
                "live": True,
                "qualified": True,
                "sessionOpen": True,
                "fxToBase": "1",
                "position": position,
                "priceTick": "0.01",
                "sessionClosesAt": "2026-12-11T01:00:00Z",
            }
        },
    }
    paths = [tmp_path / name for name in ("targets.json", "lineage.json", "facts.json")]
    for path, value in zip(paths, (target, {"strategy_id": "synthetic"}, facts)):
        path.write_text(json.dumps(value))
    result = compare_plans(
        os.environ.get("PAPER_PARITY_JAVA", "java"),
        os.environ["PAPER_PARITY_JAR"],
        *paths,
        at,
    )
    assert result["status"] == expected, result
    assert result["cutoverReady"] is False
    assert set(result["input_sha256"]) == {"targets", "lineage", "facts"}
    if case in {"stale", "cash", "kill", "budget"}:
        assert result["reason"] == "java_plan_rejected_or_failed"
