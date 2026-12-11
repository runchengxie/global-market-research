import hashlib
import json
import subprocess
from unittest.mock import patch

import pytest

from competition_tools.java_allocation_parity import compare_allocation

AT = "2026-12-11T12:00:00Z"


def fixture(tmp_path):
    policy = dict(
        target_weight="0.1",
        max_target_sgd="20000",
        max_shares=1000,
        reference_close="100",
        reference_date="2026-12-10",
        stock_tick="0.01",
        fx_tick="0.0001",
        stock_spread="0.005",
        fx_spread="0.003",
        stock_slippage="0.002",
        fx_slippage="0.0005",
        cash_buffer="0.005",
        reference_band="0.015",
    )
    snapshot = dict(
        nav_sgd="100000",
        gross_sgd="0",
        sgd_cash="20000",
        usd_cash="0",
        sgd_settled="20000",
        usd_settled="0",
        account_currency="SGD",
        stock_currency="USD",
        fx_pair="USD/SGD",
        stock=dict(bid="99.9", ask="100", at=AT, live=True),
        fx=dict(bid="1.349", ask="1.35", at=AT, live=True),
    )
    paths = [tmp_path / "policy.json", tmp_path / "snapshot.json"]
    for path, value in zip(paths, (policy, snapshot)):
        path.write_text(json.dumps(value))
    return paths


def output(paths):
    return dict(
        schema_version="paper.allocation.plan.v1",
        execution="disabled",
        broker="not_connected",
        ordersEnabled=False,
        cutoverReady=False,
        policy_sha256=hashlib.sha256(paths[0].read_bytes()).hexdigest(),
        snapshot_sha256=hashlib.sha256(paths[1].read_bytes()).hexdigest(),
        plan=dict(
            shares=73,
            stock_limit="100.20",
            fx_limit="1.3507",
            stock_notional_usd="7314.60",
            usd_to_buy="7352",
            sgd_required="9930.3464",
            target_sgd="10000.0",
        ),
        legs=[
            dict(
                stage="fx",
                pair="USD/SGD",
                side="BUY",
                quantity="7352",
                limit_price="1.3507",
                time_in_force="IOC",
                requires_fresh_checks=True,
            ),
            dict(
                stage="stock",
                side="BUY",
                quantity=73,
                limit_price="100.20",
                time_in_force="IOC",
                requires_fresh_checks=True,
                requires_confirmed_fx_fill=True,
            ),
        ],
    )


def compare(paths, value):
    with patch(
        "competition_tools.java_allocation_parity.subprocess.run",
        return_value=subprocess.CompletedProcess(
            [], 0, "log\n" + json.dumps(value), "private"
        ),
    ):
        return compare_allocation("java", "test.jar", *paths, AT)


def test_actual_policy_matches_all_fields_and_ioc(tmp_path):
    paths = fixture(tmp_path)
    result = compare(paths, output(paths))
    assert result["status"] == "allocation_plan_match"
    assert result["cutoverReady"] is False
    assert result["input_sha256"]["policy"] == output(paths)["policy_sha256"]


def test_day_is_difference(tmp_path):
    paths = fixture(tmp_path)
    value = output(paths)
    value["legs"][0]["time_in_force"] = "DAY"
    assert compare(paths, value)["status"] == "difference"


def test_hash_mismatch(tmp_path):
    paths = fixture(tmp_path)
    value = output(paths)
    value["snapshot_sha256"] = "0" * 64
    assert compare(paths, value)["reason"] == "java_input_hash_mismatch"


def test_numeric_input_instead_of_decimal_string_rejected(tmp_path):
    paths = fixture(tmp_path)
    value = json.loads(paths[0].read_text())
    value["target_weight"] = 0.1
    paths[0].write_text(json.dumps(value))
    assert compare(paths, output(paths))["reason"] == "python_input_or_plan_rejected"


def test_input_mutation_blocks_comparison(tmp_path):
    paths = fixture(tmp_path)
    value = output(paths)

    def mutate(*args, **kwargs):
        paths[1].write_text("{}")
        return subprocess.CompletedProcess([], 0, json.dumps(value), "private")

    with patch(
        "competition_tools.java_allocation_parity.subprocess.run", side_effect=mutate
    ):
        result = compare_allocation("java", "test.jar", *paths, AT)
    assert result["reason"] == "input_changed_during_comparison"


def test_unknown_policy_field_rejected(tmp_path):
    paths = fixture(tmp_path)
    value = json.loads(paths[0].read_text())
    value["unknown"] = "private"
    paths[0].write_text(json.dumps(value))
    assert compare(paths, output(paths))["reason"] == "python_input_or_plan_rejected"


def test_boolean_share_cap_rejected(tmp_path):
    paths = fixture(tmp_path)
    value = json.loads(paths[0].read_text())
    value["max_shares"] = True
    paths[0].write_text(json.dumps(value))
    assert compare(paths, output(paths))["reason"] == "python_input_or_plan_rejected"


def test_plan_decimal_difference(tmp_path):
    paths = fixture(tmp_path)
    value = output(paths)
    value["plan"]["stock_limit"] = "100.21"
    assert compare(paths, value)["status"] == "difference"


def test_stock_requires_fx_fill_flag(tmp_path):
    paths = fixture(tmp_path)
    value = output(paths)
    value["legs"][-1]["requires_confirmed_fx_fill"] = False
    assert compare(paths, value)["status"] == "difference"


def test_java_failure_does_not_disclose_output(tmp_path):
    paths = fixture(tmp_path)
    with patch(
        "competition_tools.java_allocation_parity.subprocess.run",
        return_value=subprocess.CompletedProcess([], 1, "private", "private"),
    ):
        result = compare_allocation("java", "test.jar", *paths, AT)
    assert result["reason"] == "java_plan_rejected_or_failed"
    assert "private" not in json.dumps(result)


def test_existing_settled_usd_omits_fx_stage(tmp_path):
    paths = fixture(tmp_path)
    snapshot = json.loads(paths[1].read_text())
    snapshot.update(usd_cash="10000", usd_settled="10000")
    paths[1].write_text(json.dumps(snapshot))
    value = output(paths)
    value["plan"].update(usd_to_buy="0", sgd_required="0")
    value["legs"] = [value["legs"][-1]]
    value["legs"][0]["requires_confirmed_fx_fill"] = False
    assert compare(paths, value)["status"] == "allocation_plan_match"


def test_decimal_string_with_underscore_rejected(tmp_path):
    paths = fixture(tmp_path)
    policy = json.loads(paths[0].read_text())
    policy["max_target_sgd"] = "20_000"
    paths[0].write_text(json.dumps(policy))
    assert compare(paths, output(paths))["reason"] == "python_input_or_plan_rejected"


@pytest.mark.parametrize(
    "index,field,value",
    [
        (0, "quantity", "7353"),
        (0, "limit_price", "1.3508"),
        (0, "pair", "SGD/USD"),
        (0, "side", "SELL"),
        (1, "quantity", 74),
        (1, "limit_price", "100.21"),
        (1, "side", "SELL"),
        (1, "quantity", True),
    ],
)
def test_wrong_leg_descriptor_never_matches(tmp_path, index, field, value):
    paths = fixture(tmp_path)
    output_value = output(paths)
    output_value["legs"][index][field] = value
    assert compare(paths, output_value)["status"] != "allocation_plan_match"
