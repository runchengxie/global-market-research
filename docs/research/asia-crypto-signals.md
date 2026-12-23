# Can Japan, Korea and crypto improve pre-open screening in China?

[简体中文](asia-crypto-signals.zh-CN.md) · [Dataset preparation](datasets.md)

Test whether early trading in Japan and Korea improves A-share industry rankings after accounting for overnight US returns. Separately, test whether weekend BTC and ETH returns help predict broad market direction after a break. These are research questions. This project has no A-share predictive results for them yet.

Use an 08:45 Beijing cutoff. Regular trading in Tokyo and Korea starts at 09:00 local time, or 08:00 Beijing time. On normal trading days this leaves about 45 minutes to observe. Hong Kong continuous trading starts at 09:30, so use only previously published closes for that market.

| Input | Candidate signal | Comparison |
| --- | --- | --- |
| Japan | Morning return of semiconductor equipment stocks relative to the local index | Separate the overnight gap from the move since the open |
| Korea | Morning return of memory chip stocks relative to the local index | Control for Japanese peers and measure the change in industry rankings |
| BTC and ETH | Return and volatility since the previous A-share close | Separate ordinary nights, weekends and long holidays and account for window length when comparing volatility |

## First test

1. Use industry mappings known at the time. Record session dates, bar ends and availability times. Use only complete bars received by the cutoff. With daily data, use the last published close and mark same-day Japanese and Korean morning returns as missing. Flag local holidays separately.
2. Start with overnight US returns and historical A-share prices. Add Japan, Korea and crypto separately. On matched dates, measure rolling rank correlations between industry scores and same-day A-share industry returns from open to close. Test broad index direction separately with and without crypto to distinguish market moves from industry differences.
3. Report sample dates, coverage and out-of-sample changes. Existing daily crypto bars provide a benchmark. Exact weekend and morning windows require additional timestamped data. This note adds no subscriptions or trading interfaces.

See trading hours for [Tokyo](https://www.jpx.co.jp/equities/trading/domestic/01.html), [Korea](https://global.krx.co.kr/contents/GLB/06/0602/0602010201/GLB0602010201T1.jsp) and [Hong Kong](https://www.hkex.com.hk/global/exchange/faq/securities-market/trading/pre_opening-session?sc_lang=en).
