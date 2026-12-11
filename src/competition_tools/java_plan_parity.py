"""Offline comparison of explicit quantity deltas, not execution equivalence."""

from __future__ import annotations

import argparse
import hashlib
import json
import subprocess
from decimal import Decimal, InvalidOperation
from pathlib import Path

from apps.execution_runner.runner import ExecutionCandidate
from packages.execution_policies.rebalance import plan_rebalance
from strategies.nira.handoff import load_target_artifact

UNVERIFIED_FIELDS = [
    "weight_derivation",
    "risk",
    "limits",
    "time_in_force",
    "funding",
    "execution_safety",
    "broker_readiness",
]


def _result(status, reason=None):
    result = {
        "status": status,
        "cutoverReady": False,
        "comparison_scope": "explicit_quantity_deltas_only",
        "unverified_fields": UNVERIFIED_FIELDS.copy(),
    }
    if reason:
        result["reason"] = reason
    return result


def _java_output(stdout):
    # Spring may print logs before the CLI's single JSON result line.
    values = []
    for line in stdout.splitlines():
        try:
            value = json.loads(line)
        except (ValueError, TypeError):
            continue
        if isinstance(value, dict) and "orders" in value:
            values.append(value)
    if len(values) != 1:
        raise ValueError("ambiguous output")
    value = values[0]
    if value.get("execution") != "disabled" or value.get("broker") != "not_connected":
        raise ValueError("not offline")
    if not isinstance(value["orders"], list):
        raise ValueError("orders required")
    orders = []
    for order in value["orders"]:
        quantity = Decimal(str(order["quantity"]))
        if (
            not quantity.is_finite()
            or quantity <= 0
            or order["side"] not in {"BUY", "SELL"}
        ):
            raise ValueError("invalid order")
        orders.append((order["symbol"], order["side"], quantity))
    return orders, value.get("target_sha256"), value.get("lineage_sha256")


def compare_plans(java, jar, targets, lineage, facts, at):
    """Invoke the real Python planner and Java offline CLI on common inputs."""
    paths = {"targets": Path(targets), "lineage": Path(lineage), "facts": Path(facts)}
    try:
        original = {name: path.read_bytes() for name, path in paths.items()}
    except OSError:
        return _result("not_comparable", "input_unreadable")
    hashes = {name: hashlib.sha256(data).hexdigest() for name, data in original.items()}

    def result(status, reason=None):
        value = _result(status, reason)
        value["input_sha256"] = hashes
        return value

    def unchanged():
        try:
            return all(
                path.read_bytes() == original[name] for name, path in paths.items()
            )
        except OSError:
            return False

    try:
        handoff = load_target_artifact(targets, lineage_path=lineage)
        values = json.loads(Path(facts).read_text(encoding="utf-8"))
        candidates = tuple(
            ExecutionCandidate(t.symbol, t.weight, t.quantity)
            for t in handoff.target_set.targets
        )
        if any(t.quantity is None for t in candidates):
            return result("not_comparable", "explicit_quantity_required")
        # Require the same position facts Java consumes; do not fabricate them.
        positions = {
            t.symbol: Decimal(str(values["instruments"][t.symbol]["position"]))
            for t in candidates
        }
        python_orders = [
            (o.symbol, o.side, o.quantity)
            for o in plan_rebalance(candidates, positions)
        ]
    except (ValueError, TypeError, KeyError, OSError, InvalidOperation):
        return result("not_comparable", "python_input_or_plan_rejected")
    if not unchanged():
        return result("not_comparable", "input_changed_during_comparison")
    try:
        process = subprocess.run(
            [
                str(java),
                "-jar",
                str(jar),
                "plan",
                str(targets),
                str(lineage),
                str(facts),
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
        java_orders, target_hash, lineage_hash = _java_output(process.stdout)
    except (ValueError, TypeError, KeyError, InvalidOperation):
        return result("not_comparable", "invalid_offline_java_output")
    if target_hash != hashes["targets"] or lineage_hash != hashes["lineage"]:
        return result("not_comparable", "java_input_hash_mismatch")
    return result(
        "quantity_delta_match" if python_orders == java_orders else "difference"
    )


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--java", default="java")
    for name in ("jar", "targets", "lineage", "facts", "at"):
        parser.add_argument("--" + name, required=True)
    args = parser.parse_args(argv)
    result = compare_plans(
        args.java, args.jar, args.targets, args.lineage, args.facts, args.at
    )
    print(json.dumps(result, sort_keys=True))
    return 0 if result["status"] == "quantity_delta_match" else 1


if __name__ == "__main__":
    raise SystemExit(main())
