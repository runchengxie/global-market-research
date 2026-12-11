import hashlib
import json
from unittest.mock import patch

from competition_tools.java_plan_parity import compare_plans


def inputs(tmp_path, quantity="2"):
    target = {
        "schema_version": "1.0",
        "strategy_id": "test",
        "market": "US",
        "as_of": "2026-12-11T00:00:00Z",
        "targets": [{"symbol": "AAPL.US", "weight": "1"}],
    }
    if quantity is not None:
        target["targets"][0]["quantity"] = quantity
    paths = [tmp_path / name for name in ("targets.json", "lineage.json", "facts.json")]
    for path, value in zip(
        paths, (target, {}, {"instruments": {"AAPL.US": {"position": "1"}}})
    ):
        path.write_text(json.dumps(value))
    return paths


def run(tmp_path, output, quantity="2", returncode=0):
    paths = inputs(tmp_path, quantity)
    # Attach the hashes the actual Java CLI emits to otherwise realistic output.
    lines = output.splitlines()
    for index, line in enumerate(lines):
        try:
            value = json.loads(line)
        except ValueError:
            continue
        if isinstance(value, dict) and "orders" in value:
            value["target_sha256"] = hashlib.sha256(paths[0].read_bytes()).hexdigest()
            value["lineage_sha256"] = hashlib.sha256(paths[1].read_bytes()).hexdigest()
            lines[index] = json.dumps(value)
    output = "\n".join(lines)
    with patch("competition_tools.java_plan_parity.subprocess.run") as process:
        process.return_value.returncode = returncode
        process.return_value.stdout = output
        process.return_value.stderr = "private account detail"
        result = compare_plans("java", "offline.jar", *paths, "2026-12-11T00:00:00Z")
    return result, process


def test_actual_python_quantity_delta_matches_java_with_logs(tmp_path):
    result, process = run(
        tmp_path,
        "Spring log\n"
        + json.dumps(
            {
                "execution": "disabled",
                "broker": "not_connected",
                "orders": [{"symbol": "AAPL.US", "side": "BUY", "quantity": "1.0"}],
            }
        ),
    )
    assert result["status"] == "quantity_delta_match"
    assert result["cutoverReady"] is False
    assert "risk" in result["unverified_fields"]
    assert process.call_args.args[0][2:4] == ["offline.jar", "plan"]


def test_quantity_difference(tmp_path):
    result, _ = run(
        tmp_path,
        json.dumps({"execution": "disabled", "broker": "not_connected", "orders": []}),
    )
    assert result["status"] == "difference"


def test_weight_only_is_not_comparable(tmp_path):
    result, _ = run(tmp_path, "", quantity=None)
    assert result["status"] == "not_comparable"
    assert result["reason"] == "explicit_quantity_required"


def test_java_failure_does_not_disclose_private_output(tmp_path):
    result, _ = run(tmp_path, "private account detail", returncode=1)
    assert result["status"] == "not_comparable"
    assert result["reason"] == "java_plan_rejected_or_failed"
    assert "private" not in json.dumps(result)


def test_connected_output_is_rejected(tmp_path):
    result, _ = run(
        tmp_path,
        json.dumps({"execution": "enabled", "broker": "connected", "orders": []}),
    )
    assert result["reason"] == "invalid_offline_java_output"


def test_actual_python_no_change_omits_intent(tmp_path):
    result, _ = run(
        tmp_path,
        json.dumps({"execution": "disabled", "broker": "not_connected", "orders": []}),
        quantity="1",
    )
    assert result["status"] == "quantity_delta_match"


def test_zero_target_is_rejected_by_actual_python_contract(tmp_path):
    result, _ = run(tmp_path, "", quantity="0")
    assert result["status"] == "not_comparable"
    assert result["reason"] == "python_input_or_plan_rejected"


def test_java_hash_mismatch_is_not_comparable(tmp_path):
    paths = inputs(tmp_path)
    output = {
        "execution": "disabled",
        "broker": "not_connected",
        "orders": [],
        "target_sha256": "0" * 64,
        "lineage_sha256": "0" * 64,
    }
    with patch("competition_tools.java_plan_parity.subprocess.run") as process:
        process.return_value.returncode = 0
        process.return_value.stdout = json.dumps(output)
        result = compare_plans("java", "offline.jar", *paths, "2026-12-11T00:00:00Z")
    assert result["reason"] == "java_input_hash_mismatch"
    assert (
        result["input_sha256"]["targets"]
        == hashlib.sha256(paths[0].read_bytes()).hexdigest()
    )


def test_changed_input_during_java_is_not_comparable(tmp_path):
    paths = inputs(tmp_path)
    original_hash = hashlib.sha256(paths[2].read_bytes()).hexdigest()

    def mutate(*args, **kwargs):
        paths[2].write_text("{}")
        from subprocess import CompletedProcess

        return CompletedProcess(args[0], 0, stdout="", stderr="private")

    with patch("competition_tools.java_plan_parity.subprocess.run", side_effect=mutate):
        result = compare_plans("java", "offline.jar", *paths, "2026-12-11T00:00:00Z")
    assert result["reason"] == "input_changed_during_comparison"
    assert result["input_sha256"]["facts"] == original_hash
