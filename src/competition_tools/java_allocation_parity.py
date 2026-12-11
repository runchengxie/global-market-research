"""Compare offline SGD allocation calculations and described IOC stages only."""

from __future__ import annotations

import argparse
import hashlib
import json
import re
import subprocess
from dataclasses import asdict, fields
from datetime import date, datetime
from decimal import Decimal, DecimalException, localcontext, Context, ROUND_HALF_EVEN
from pathlib import Path

from apps.execution_runner.paper_allocation import LimitCommand
from packages.execution_policies.paper_allocation import (
    AllocationPolicy,
    Quote,
    Snapshot,
    aware,
    compute_allocation,
)


def _decimal(value):
    if not isinstance(value, str) or not re.fullmatch(
        r"[+-]?(?:[0-9]+(?:\.[0-9]*)?|\.[0-9]+)(?:[eE][+-]?[0-9]+)?", value
    ):
        raise ValueError("decimal string required")
    result = Decimal(value)
    if not result.is_finite():
        raise ValueError("finite decimal required")
    return result


def _time(value):
    if not isinstance(value, str):
        raise ValueError("time string required")
    return aware(datetime.fromisoformat(value.replace("Z", "+00:00")))


def _object(value, names):
    if not isinstance(value, dict) or set(value) != set(names):
        raise ValueError("exact fields required")
    return value.copy()


def _python_plan(policy_bytes, snapshot_bytes, at):
    policy = _object(
        json.loads(policy_bytes), [f.name for f in fields(AllocationPolicy)]
    )
    for key in policy.keys() - {"max_shares", "reference_date"}:
        policy[key] = _decimal(policy[key])
    if type(policy["max_shares"]) is not int:
        raise ValueError("integer share cap required")
    policy["reference_date"] = date.fromisoformat(policy["reference_date"])
    snapshot = _object(json.loads(snapshot_bytes), [f.name for f in fields(Snapshot)])
    for key in (
        "nav_sgd",
        "gross_sgd",
        "sgd_cash",
        "usd_cash",
        "sgd_settled",
        "usd_settled",
    ):
        snapshot[key] = _decimal(snapshot[key])
    for key in ("stock", "fx"):
        quote = _object(snapshot[key], ("bid", "ask", "at", "live"))
        if type(quote["live"]) is not bool:
            raise ValueError("boolean quote flag required")
        snapshot[key] = Quote(
            _decimal(quote["bid"]),
            _decimal(quote["ask"]),
            _time(quote["at"]),
            quote["live"],
        )
    with localcontext(Context(prec=28, rounding=ROUND_HALF_EVEN)):
        plan = compute_allocation(
            AllocationPolicy(**policy), Snapshot(**snapshot), _time(at)
        )
    return asdict(plan), LimitCommand.__dataclass_fields__["tif"].default


def _output(stdout):
    values = []
    for line in stdout.splitlines():
        try:
            value = json.loads(line)
        except ValueError:
            continue
        if isinstance(value, dict) and "plan" in value:
            values.append(value)
    if len(values) != 1:
        raise ValueError("single result required")
    value = values[0]
    if (
        value.get("schema_version") != "paper.allocation.plan.v1"
        or value.get("execution") != "disabled"
        or value.get("broker") != "not_connected"
        or value.get("ordersEnabled") is not False
        or value.get("cutoverReady") is not False
    ):
        raise ValueError("offline result required")
    return value


def compare_allocation(java, jar, policy, snapshot, at):
    """Run the actual Python policy and packaged Java CLI on immutable inputs."""
    paths = {"policy": Path(policy), "snapshot": Path(snapshot)}
    receipt = {}

    def result(status, reason=None):
        value = {
            "status": status,
            "cutoverReady": False,
            "comparison_scope": "allocation_calculation_and_described_ioc_stages_only",
            "input_sha256": receipt,
            "evaluation_time": str(at),
            "unverified_fields": [
                "ioc_transport",
                "durable_stage_orchestration",
                "live_recovery",
            ],
        }
        if reason:
            value["reason"] = reason
        return value

    try:
        original = {name: path.read_bytes() for name, path in paths.items()}
    except OSError:
        return result("not_comparable", "input_unreadable")
    receipt.update(
        {name: hashlib.sha256(data).hexdigest() for name, data in original.items()}
    )

    def unchanged():
        try:
            return all(
                path.read_bytes() == original[name] for name, path in paths.items()
            )
        except OSError:
            return False

    try:
        expected, tif = _python_plan(original["policy"], original["snapshot"], at)
    except (ValueError, TypeError, KeyError, DecimalException):
        return result("not_comparable", "python_input_or_plan_rejected")
    if not unchanged():
        return result("not_comparable", "input_changed_during_comparison")
    try:
        process = subprocess.run(
            [
                str(java),
                "-jar",
                str(jar),
                "allocation-plan",
                str(policy),
                str(snapshot),
                str(at),
            ],
            capture_output=True,
            text=True,
            check=False,
            timeout=60,
        )
    except (OSError, subprocess.SubprocessError):
        return result("not_comparable", "java_invocation_failed")
    if not unchanged():
        return result("not_comparable", "input_changed_during_comparison")
    if process.returncode != 0:
        return result("not_comparable", "java_plan_rejected_or_failed")
    try:
        output = _output(process.stdout)
        if any(
            output.get(name + "_sha256") != digest for name, digest in receipt.items()
        ):
            return result("not_comparable", "java_input_hash_mismatch")
        plan = _object(output["plan"], expected)
        if type(plan["shares"]) is not int:
            raise ValueError("integer shares required")
        for key in plan.keys() - {"shares"}:
            plan[key] = _decimal(plan[key])
        legs = output["legs"]
        if not isinstance(legs, list) or not all(isinstance(leg, dict) for leg in legs):
            raise ValueError("leg list required")
        stages = ["fx", "stock"] if expected["usd_to_buy"] > 0 else ["stock"]
        descriptors_match = True
        for leg in legs:
            descriptors_match = descriptors_match and leg.get("side") == "BUY"
            if leg.get("stage") == "fx":
                descriptors_match = (
                    descriptors_match
                    and leg.get("pair") == "USD/SGD"
                    and _decimal(leg.get("quantity")) == expected["usd_to_buy"]
                    and _decimal(leg.get("limit_price")) == expected["fx_limit"]
                )
            elif leg.get("stage") == "stock":
                descriptors_match = (
                    descriptors_match
                    and type(leg.get("quantity")) is int
                    and leg["quantity"] == expected["shares"]
                    and _decimal(leg.get("limit_price")) == expected["stock_limit"]
                )
            else:
                descriptors_match = False
        match = (
            descriptors_match
            and plan == expected
            and tif == "IOC"
            and [leg.get("stage") for leg in legs] == stages
            and all(
                leg.get("time_in_force") == tif
                and leg.get("requires_fresh_checks") is True
                for leg in legs
            )
            and legs[-1].get("requires_confirmed_fx_fill")
            is (expected["usd_to_buy"] > 0)
        )
    except (ValueError, TypeError, KeyError, IndexError, DecimalException):
        return result("not_comparable", "invalid_offline_java_output")
    return result("allocation_plan_match" if match else "difference")


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--java", default="java")
    for key in ("jar", "policy", "snapshot", "at"):
        parser.add_argument("--" + key, required=True)
    args = parser.parse_args(argv)
    result = compare_allocation(
        args.java, args.jar, args.policy, args.snapshot, args.at
    )
    print(json.dumps(result, sort_keys=True))
    return 0 if result["status"] == "allocation_plan_match" else 1


if __name__ == "__main__":
    raise SystemExit(main())
