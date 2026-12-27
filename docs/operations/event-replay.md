# Offline event replay controls

[简体中文](event-replay.zh-CN.md) · [Architecture](../architecture.md)

Use the [R3 availability report](https://github.com/runchengxie/quant-alternative-data/blob/main/docs/event-study.md) with a frozen local research plan and an [engine_request.v2 session template](https://github.com/runchengxie/quant-backtest-engine/blob/main/docs/sessions.md) with empty orders. This narrow experiment buys one supplied quantity of one instrument. It generates no execution targets. No broker, data downloader, engine installation or sibling checkout is required to prepare a request.

```sh
python -m competition_tools.evaluation.event_replay report.json plan.json template.json --case base
```

Write each result to a separate private file and run the pinned engine CLI with `run FILE`. Compare base, zero_cost (zero commission only) and delayed (next listed session, even across holidays). Preserve all quotes, limits and suspensions. A halt can prevent a fill. The engine alone computes balances.

Use the exact market, issuer, id, version and sha256 from the study plus the mapped symbol, positive integer quantity as a string and decision_ns. Supply observations for macro, overseas and cross_asset. Each needs kind, series, vintage, released_ns and seen_ns. Use first for the initial macro observation. Times ending in _ns are integer UTC nanoseconds. Retain data vintages independently. Observations must be released and recorded by the decision. The decision must follow or equal claim availability and precede the selected open. Verify the security mapping and supplied calendar separately. See the [synthetic plan](../../tests/competition_tools/test_event_replay.py). No profitability, live trading or point-in-time archive coverage is established.
