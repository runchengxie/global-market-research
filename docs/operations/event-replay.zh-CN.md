# 离线事件回放对照

[English](event-replay.md) · [架构](../architecture.zh-CN.md)

输入为 [R3 可用时间报告](https://github.com/runchengxie/quant-alternative-data/blob/main/docs/event-study.zh-CN.md)、冻结的本地研究方案和订单为空的 [engine_request.v2 交易日模板](https://github.com/runchengxie/quant-backtest-engine/blob/main/docs/sessions.zh-CN.md)。实验仅模拟单一证券的一次指定数量买入。不会生成执行目标。生成请求无需券商、下载器、引擎安装或相邻仓库。

保留 R3 原始日历和用 `event-study --freeze` 单独保存的清单。生成报告时用 `--lock` 核对这份清单，并用 `--as-of` 指定不含边界的截止时间。旧报告缺少核对结果时，保留旧文件，用原先审核过的输入重新导出。业绩公告覆盖率清单不能替代企业事件清单。

```sh
python -m competition_tools.evaluation.event_replay report.json plan.json template.json \
  --calendar calendar.json --lock study.lock.json --case base
```

程序用独立保存的清单核对报告中的历史校验值、市场、预期编号和各次开盘时间。同一时刻可以用不同的时区偏移表示。模板可截取日历中的连续一段，至少包含主张可用后的首次开盘和下次开盘。估值时刻必须全部早于截止时间。模板中漏掉一个交易日会导致核查失败，不能把延迟一个交易日变成延迟两个交易日。节假日空档应以冻结的日历为准。证券停牌时仍保留该交易日。

清单只能核对输入是否一致，无法证明原日历完整或报告已获独立复核。请将未修改的报告和上游依据一起保存。核对失败或 JSON 键名重复时，命令会停止，标准输出不会写入回放请求。

将各组结果分别保存到私有文件，用固定版本引擎运行 `run FILE`。比较 base、zero_cost（仅取消佣金）和 delayed（下个列出的交易日，跨假期顺延）。保留报价、涨跌停和停牌。停牌可能无法成交。资金和持仓由引擎计算。

沿用研究报告的 market、issuer、id、version、sha256，另给映射后的 symbol、正整数字符串 quantity 和 decision_ns。observations 需包含 macro、overseas 和 cross_asset 三类，各项填写 kind、series、vintage、released_ns 和 seen_ns。宏观初值用 first。以 _ns 结尾的时间是 UTC 整数纳秒。各数据版本独立保存。决策时各项观察均须已经发布并入库。决策不能早于主张可用时间，必须早于所选开盘。证券映射和日历完整性另行核对。参见[合成方案](../../tests/competition_tools/test_event_replay.py)。这些检查不证明收益、实盘效果或真实历史覆盖。
