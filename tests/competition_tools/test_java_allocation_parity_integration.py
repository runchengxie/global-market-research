"""Actual SGD policy equivalence checks; Java CI provides the offline JAR."""

import json
import os
import subprocess

import pytest

from competition_tools.java_allocation_parity import compare_allocation


@pytest.mark.skipif(
    not os.environ.get("PAPER_PARITY_JAR"), reason="Java CI supplies packaged planner"
)
@pytest.mark.parametrize(
    "case",
    [
        "funding",
        "usd_funded",
        "partial_gross",
        "partial_usd",
        "less_weight",
        "no_buffer",
        "precision",
        "stale_stock",
        "stale_fx",
        "cash",
        "currency",
        "share_cap",
        "reference",
    ],
)
def test_actual_sgd_policy_and_ioc_descriptions(tmp_path, case):
    policy = {
        "target_weight": ".5",
        "max_target_sgd": "20000",
        "max_shares": 500,
        "reference_close": "100",
        "reference_date": "2026-12-10",
        "stock_tick": ".05",
        "fx_tick": ".0001",
        "stock_spread": ".005",
        "fx_spread": ".003",
        "stock_slippage": ".002",
        "fx_slippage": ".0005",
        "cash_buffer": ".005",
        "reference_band": ".015",
    }
    at = "2026-12-11T15:00:00Z"
    snapshot = {
        "nav_sgd": "10000",
        "gross_sgd": "0",
        "sgd_cash": "10000",
        "usd_cash": "0",
        "sgd_settled": "10000",
        "usd_settled": "0",
        "account_currency": "SGD",
        "stock_currency": "USD",
        "fx_pair": "USD/SGD",
        "stock": {"bid": "99.99", "ask": "100", "at": at, "live": True},
        "fx": {"bid": "1.30", "ask": "1.301", "at": at, "live": True},
    }
    if case == "usd_funded":
        snapshot.update(
            usd_cash="5000", usd_settled="5000", sgd_cash="0", sgd_settled="0"
        )
    elif case == "partial_gross":
        snapshot["gross_sgd"] = "1000"
    elif case == "partial_usd":
        snapshot.update(usd_cash="1000", usd_settled="500")
    elif case == "less_weight":
        policy["target_weight"] = ".2"
    elif case == "no_buffer":
        policy["cash_buffer"] = "0"
    elif case == "precision":
        policy["target_weight"] = ".4999999999999999999999999999"
    elif case.startswith("stale_"):
        snapshot[case.split("_")[1]]["at"] = "2026-12-11T14:59:44Z"
    elif case == "cash":
        snapshot["sgd_settled"] = "1"
    elif case == "currency":
        snapshot["account_currency"] = "USD"
    elif case == "share_cap":
        policy["max_shares"] = 1
    elif case == "reference":
        policy["reference_close"] = "90"
    p, s = tmp_path / "policy.json", tmp_path / "snapshot.json"
    p.write_text(json.dumps(policy))
    s.write_text(json.dumps(snapshot))
    java, jar = (
        os.environ.get("PAPER_PARITY_JAVA", "java"),
        os.environ["PAPER_PARITY_JAR"],
    )
    result = compare_allocation(java, jar, p, s, at)
    invalid = case in {
        "stale_stock",
        "stale_fx",
        "cash",
        "currency",
        "share_cap",
        "reference",
    }
    assert result["status"] == (
        "not_comparable" if invalid else "allocation_plan_match"
    ), result
    assert result["cutoverReady"] is False
    if invalid:
        process = subprocess.run(
            [java, "-jar", jar, "allocation-plan", str(p), str(s), at],
            capture_output=True,
            timeout=30,
        )
        assert process.returncode != 0, (
            "Java must independently reject the unsafe fixture"
        )
