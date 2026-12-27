"""Build offline session replay requests. Never submit targets or run a broker."""

import argparse
from copy import deepcopy
from datetime import datetime, timezone
import json
from pathlib import Path
import re


def ns(value):
    if not re.fullmatch(
        r"\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d{1,6})?(?:Z|[+-]\d{2}:\d{2})", value
    ):
        raise ValueError("expected an offset timestamp through microseconds")
    delta = datetime.fromisoformat(value) - datetime(1970, 1, 1, tzinfo=timezone.utc)
    return ((delta.days * 86400 + delta.seconds) * 1000000 + delta.microseconds) * 1000


def clock(value):
    if type(value) is not int or not 0 < value < 2**63:
        raise ValueError("expected UTC nanoseconds")
    return value


def scenarios(report, plan, template):
    if report["schema"] != "event-study.v1" or plan["market"] != report["market"]:
        raise ValueError("wrong study")
    if template["schema_version"] != "engine_request.v2" or template["currency"] != {
        "SSE": "CNY",
        "SZSE": "CNY",
        "BSE": "CNY",
        "NYSE": "USD",
        "NASDAQ": "USD",
    }.get(plan["market"]):
        raise ValueError("wrong market or engine contract")
    rows = [
        r
        for r in report["samples"]
        if all(r[k] == plan[k] for k in ("id", "issuer", "version", "sha256"))
    ]
    if len(rows) != 1 or rows[0]["disputed"] is not False:
        raise ValueError("require one undisputed version")
    row = rows[0]
    decision = clock(plan["decision_ns"])
    opening = ns(row["session"])
    if not ns(row["known_at"]) <= decision < opening:
        raise ValueError("decision outside observation window")
    # Each external series stays with its provider. Never synthesize a release
    # time from the period label, the reference session or the close.
    kinds = set()
    for obs in plan["observations"]:
        kind = obs["kind"]
        if (
            not obs["series"]
            or not obs["vintage"]
            or (kind == "macro" and obs["vintage"] != "first")
        ):
            raise ValueError("missing series or unsupported vintage")
        if not clock(obs["released_ns"]) <= clock(obs["seen_ns"]) <= decision:
            raise ValueError("future observation")
        kinds.add(kind)
    if kinds != {"macro", "overseas", "cross_asset"}:
        raise ValueError("missing or unknown observation type")
    sessions = template["sessions"]
    previous = 0
    target = None
    for i, session in enumerate(sessions):
        start = clock(session["open_ts_ns"])
        if session["orders"] != [] or not previous < start < clock(
            session["valuation_ts_ns"]
        ):
            raise ValueError("need ordered sessions without orders")
        if start == opening:
            if decision < previous:
                raise ValueError("decision predates previous valuation")
            target = i
        previous = session["valuation_ts_ns"]
    if target is None or target + 1 >= len(sessions):
        raise ValueError("missing control session")
    if plan["symbol"] not in {
        i["symbol"] for i in template["instruments"]
    } or not re.fullmatch(r"[1-9]\d*", plan["quantity"]):
        raise ValueError("invalid research instruction")
    outputs = {}
    for label in ("base", "zero_cost", "delayed"):
        request = deepcopy(template)
        if label == "zero_cost":
            request["fee_bps"] = "0"
        delayed = label == "delayed"
        session = request["sessions"][target + int(delayed)]
        session["orders"].append(
            dict(
                id="event-buy",
                symbol=plan["symbol"],
                side="buy",
                quantity=plan["quantity"],
                information_ts_ns=session["open_ts_ns"] - 1 if delayed else decision,
            )
        )
        outputs[label] = request
    return outputs


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("report", "plan", "template"):
        parser.add_argument(name, type=Path)
    parser.add_argument(
        "--case", choices=("base", "zero_cost", "delayed"), required=True
    )
    args = parser.parse_args()
    runs = scenarios(
        *(json.loads(p.read_text()) for p in (args.report, args.plan, args.template))
    )
    print(json.dumps(runs[args.case], allow_nan=False))
