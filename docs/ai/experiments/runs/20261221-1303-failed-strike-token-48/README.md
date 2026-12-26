# 20261221-1303-failed-strike-token-48

**Kind:** ab, merged by hand from three jobs

**Question:** Does the lighter failed-strike price (wasted token + secrets that can wait, no rebuild cost) score more points? Same seeds as [failed-strike-costs-48](../20261221-0049-failed-strike-costs-48/README.md).

**Verdict:** neutral (-0.13, t -0.8; wins 0.52); Nekro recovers (+0.33), L1Z1X -1.28 (t -2.5, one of 8 factions); Sardakk seed 20261127 pair 6 again 6 -> 9 VP; keep or switch off: not decided; its pairs drifted apart on their own (fixed in 69ffc8aa42), so read failed-strike-wait-paired-48 first

## How it ran

- Commit `8385a58842`, tested `FAILED_STRIKE_COSTS`, base seed 20261121, 48 games on 4 threads.
- This job was killed from outside after 37 games (exit 143), in the same minute the Claude desktop app updated and restarted.
- The missing pairs ran afterwards on the same commit, seeds and sides:
  [pairs 19-23](../20261221-2253-failed-strike-token-pairs-19-23/README.md) and
  [pair 17](../20261222-0125-failed-strike-token-pair-17/README.md). Slot 34 was played twice and gave the same score.
- `games.csv` holds all 48 games. It was rebuilt from the logs, so it has no tick or Styx columns; `run.json` and
  `console.log.gz` cover only the killed job.

## Results (all 48 games)

- Endings: {VICTORY_POINTS=48}
- Average final round 6.00, leader points 10.23, table points 46.1
- Treatment minus control points: -0.132 ± 0.168 (t -0.79) over 24 complete pairs
- Treatment win share: 0.521 ± 0.064 (t 0.33) (null 0.500)

| Faction | With | Without | Difference (paired, 18 seeds) | Wins |
|---|---|---|---|---|
| Nekro | 8.39 | 8.06 | +0.33 ± 0.57 | 6 vs 4 |
| Letnev | 8.67 | 8.28 | +0.39 ± 0.47 | 8 vs 5 |
| Naalu | 8.00 | 7.83 | +0.17 ± 0.52 | 5 vs 2 |
| Sol | 7.89 | 7.83 | +0.06 ± 0.42 | 3 vs 3 |
| Hacan | 7.50 | 7.61 | -0.11 ± 0.48 | 1 vs 2 |
| Sardakk | 6.83 | 7.11 | -0.28 ± 0.55 | 2 vs 1 |
| Jol-Nar | 7.44 | 7.78 | -0.33 ± 0.44 | 0 vs 3 |
| L1Z1X | 6.22 | 7.50 | -1.28 ± 0.51 | 0 vs 3 |
