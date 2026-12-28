"""Build offline session replay requests. Never submit targets or run a broker."""

import argparse
from bisect import bisect_right
from copy import deepcopy
from datetime import datetime, timezone
from hashlib import sha256
import json
from pathlib import Path
import re


def instant(value):
    if not isinstance(value, str) or not re.fullmatch(
        r"[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}"
        r"(?::[0-9]{2}(?:\.[0-9]{1,6})?)?(?:Z|[+-][0-9]{2}:[0-5][0-9])",
        value,
    ):
        raise ValueError("expected an offset timestamp through microseconds")
    return datetime.fromisoformat(value).astimezone(timezone.utc)


def ns(value):
    return timestamp_ns(instant(value))


def timestamp_ns(value):
    delta = value - datetime(1970, 1, 1, tzinfo=timezone.utc)
    return ((delta.days * 86400 + delta.seconds) * 1000000 + delta.microseconds) * 1000


def clock(value):
    if type(value) is not int or not 0 < value < 2**63:
        raise ValueError("expected UTC nanoseconds")
    return value


def canonical(value):
    # Match the producer's replay-inputs.v1 serialization, including JSON types.
    return json.dumps(
        value, sort_keys=True, separators=(",", ":"), allow_nan=False
    ).encode()


def verified_opens(report, calendar, lock, row):
    expected = calendar["expected"]
    history = report.get("history_sha256")
    if (
        report.get("lock_verified") is not True
        or not isinstance(history, str)
        or not re.fullmatch(r"[0-9a-f]{64}", history)
        or calendar.get("history_sha256", history) != history
        or calendar["market"] != report["market"]
        or not isinstance(expected, list)
        or not all(isinstance(i, str) and i and i == i.strip() for i in expected)
        or len(set(expected)) != len(expected)
        or type(report.get("expected")) is not int
        or report["expected"] != len(expected)
        or row["id"] not in expected
        or not isinstance(calendar["opens"], list)
    ):
        raise ValueError("unverified event study or membership")
    start = instant(calendar["calendar_start"])
    dates = [instant(value) for value in calendar["opens"]]
    if not dates or dates[0] < start or dates != sorted(set(dates)):
        raise ValueError("invalid exchange calendar")
    manifest = dict(
        schema="replay-inputs.v1",
        market=report["market"],
        expected_count=len(expected),
        expected_sha256=sha256(canonical(sorted(expected))).hexdigest(),
        calendar_start=start.isoformat(),
        open_count=len(dates),
        opens_sha256=sha256(canonical([d.isoformat() for d in dates])).hexdigest(),
        history_sha256=history,
    )
    verified = canonical(manifest)
    if canonical(lock) != verified or canonical(report.get("input_lock")) != verified:
        raise ValueError("calendar or history differs from the reviewed manifest")
    known = instant(row["known_at"])
    target = bisect_right(dates, known)
    if (
        known < start
        or target >= len(dates)
        or dates[target] != instant(row["session"])
    ):
        raise ValueError("sample must use the first open after observation")
    return [timestamp_ns(d) for d in dates]


def scenarios(report, plan, template, *, calendar, lock):
    if report["schema"] != "event-study.v1" or plan["market"] != report["market"]:
        raise ValueError("wrong study")
    currency = {
        "SSE": "CNY",
        "SZSE": "CNY",
        "BSE": "CNY",
        "NYSE": "USD",
        "NASDAQ": "USD",
    }.get(plan["market"])
    if (
        not currency
        or template["schema_version"] != "engine_request.v2"
        or template["currency"] != currency
    ):
        raise ValueError("wrong market or engine contract")
    rows = [
        r
        for r in report["samples"]
        if r["id"] == plan["id"] and r["version"] == plan["version"]
    ]
    if (
        len(rows) != 1
        or rows[0]["disputed"] is not False
        or type(plan["version"]) is not int
        or type(rows[0]["version"]) is not int
        or plan["version"] < 1
        or not re.fullmatch(r"[0-9a-f]{64}", plan["sha256"])
        or rows[0]["issuer"] != plan["issuer"]
        or rows[0]["sha256"] != plan["sha256"]
    ):
        raise ValueError("require one undisputed version")
    row = rows[0]
    opens = verified_opens(report, calendar, lock, row)
    cutoff = ns(report.get("as_of"))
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
    offset = None
    target = None
    for i, session in enumerate(sessions):
        start = clock(session["open_ts_ns"])
        if (
            session["orders"] != []
            or not previous < start < clock(session["valuation_ts_ns"]) < cutoff
        ):
            raise ValueError("need elapsed ordered sessions without orders")
        # A template can cover a shorter window. It cannot drop the session
        # between the base case and its one-session delay, even during a halt.
        if offset is None:
            offset = opens.index(start)
        if offset + i >= len(opens) or opens[offset + i] != start:
            raise ValueError("sessions must be consecutive in the reviewed calendar")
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


def read_json(path):
    def unique(pairs):
        fields = dict(pairs)
        if len(fields) != len(pairs):
            raise ValueError("duplicate JSON key")
        return fields

    value = json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=unique)
    canonical(value)
    return value


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("report", "plan", "template"):
        parser.add_argument(name, type=Path)
    parser.add_argument(
        "--calendar", type=Path, required=True, help="R3 membership and ordered opens"
    )
    parser.add_argument(
        "--lock",
        type=Path,
        required=True,
        help="separately saved event-study --freeze manifest",
    )
    parser.add_argument(
        "--case", choices=("base", "zero_cost", "delayed"), required=True
    )
    args = parser.parse_args()
    try:
        runs = scenarios(
            read_json(args.report),
            read_json(args.plan),
            read_json(args.template),
            calendar=read_json(args.calendar),
            lock=read_json(args.lock),
        )
        output = json.dumps(runs[args.case], allow_nan=False)
    except (ValueError, TypeError, AttributeError, KeyError, OSError, OverflowError):
        parser.error(
            "Check the verified R3 report, saved lock, calendar, plan, cutoff and sessions."
        )
    print(output)
