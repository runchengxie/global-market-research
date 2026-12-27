# 离线事件回放对照

[English](event-replay.md) · [架构](../architecture.zh-CN.md)

输入为 [R3 可用时间报告](https://github.com/runchengxie/quant-alternative-data/blob/main/docs/event-study.zh-CN.md)、冻结的本地研究方案和订单为空的 [engine_request.v2 交易日模板](https://github.com/runchengxie/quant-backtest-engine/blob/main/docs/sessions.zh-CN.md)。实验仅模拟单一证券的一次指定数量买入。不会生成执行目标。生成请求无需券商、下载器、引擎安装或相邻仓库。

```sh
python -m competition_tools.evaluation.event_replay report.json plan.json template.json --case base
```

将各组结果分别保存到私有文件，用固定版本引擎运行 `run FILE`。比较 base、zero_cost（仅取消佣金）和 delayed（下个列出的交易日，跨假期顺延）。保留报价、涨跌停和停牌。停牌可能无法成交。资金和持仓由引擎计算。

沿用研究报告的 market、issuer、id、version、sha256，另给映射后的 symbol、正整数字符串 quantity 和 decision_ns。observations 需包含 macro、overseas 和 cross_asset 三类，各项填写 kind、series、vintage、released_ns 和 seen_ns。宏观初值用 first。以 _ns 结尾的时间是 UTC 整数纳秒。各数据版本独立保存。决策时各项观察均须已经发布并入库。决策不能早于主张可用时间，必须早于所选开盘。证券映射和日历完整性另行核对。参见[合成方案](../../tests/competition_tools/test_event_replay.py)。这些检查不证明收益、实盘效果或真实历史覆盖。
