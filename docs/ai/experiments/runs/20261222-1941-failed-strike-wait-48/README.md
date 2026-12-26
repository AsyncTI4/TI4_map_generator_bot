# 20261222-1941-failed-strike-wait-48

**Kind:** ab, interrupted, written up by hand from the log

**Question:** Does the attack-now-or-wait price (a third of the lost units, the wasted token and the secret's lost later chance, each weighted by the chance of failing) score more points?

**Verdict:** interrupted by a computer restart after 45 of 48 games; -0.14 over the 22 complete pairs; its pairs drifted apart on their own (fixed in 69ffc8aa42), so read failed-strike-wait-paired-48 first

- Commit `afc252bbc3`, tested `FAILED_STRIKE_COSTS`, base seed 20261121, 48 games planned.
- `games.csv` holds the 45 finished games, rebuilt from the log, so it has no tick or Styx columns. `run.json` still says
  "running" and `console-full.log.gz` (kept locally, not in git) stops early.
- Over the 22 complete pairs: treatment minus control points -0.14 ± 0.15, treatment win share 0.43, average final round 5.93,
  leader points 10.14, table points 45.7.
- L1Z1X -1.29 ± 0.46, which the clean rerun did not repeat (-0.50 ± 0.41).
- Rerun: [failed-strike-wait-paired-48](../20261224-0132-failed-strike-wait-paired-48/README.md).
