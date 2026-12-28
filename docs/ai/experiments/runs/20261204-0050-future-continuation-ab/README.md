# 20261204-0050-future-continuation-ab

**Kind:** ab

**Question:** Does weighing next-round values by the chance the game continues, instead of the 50% step, make seats score more?

**Verdict:** Neutral, not pushed. 23 pairs: -0.04 ± 0.13 VP, win share 0.52 ± 0.07. One game LOOPED (seed 20261127, round 4, same game that looped in scoring-windows-ab), pair excluded. Calibration: estimates of 0.6+ ended 86% of the time and estimates below 0.5 ended 8-38%, so the forecast is directionally right but seat-round samples are correlated (6 seats share a round). The flip log (20261204-1210) shows the rule changes about 12% of decisions it touches, mostly fracture production and future-score terms at low chances (0-0.4), not near 0.5.

**Update 2026-12-14:** Only the records were merged. The code (f42cc92566, flag FUTURE_CONTINUATION_WEIGHT) stays on the local branch `claude/ai-endgame-smooth`. The LOOPED game was a stack overflow through `GameHorizon.lastRoundChance`, already fixed in 4261ef8834, which this run predates; `GameHorizonTest` now covers it.

## Code

- Commit `f42cc925662ed775102298c037e3f7f5b3185b90` on `HEAD`: Weigh next-round values by the chance the game goes on
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 48 on 4 threads, base seed 20261121
- Tested: [FUTURE_CONTINUATION_WEIGHT]
- Properties: `{ai.selfplay.ab=FUTURE_CONTINUATION_WEIGHT, ai.selfplay.full=true, ai.selfplay.games=48, ai.selfplay.queue.id=20261203-010710-future-continuation-ab, ai.selfplay.record.dir=C:/Users/willh/OneDrive/Documents/GitHub/TI4_map_generator_bot/.claude/worktrees/ai-endgame-smooth/docs/ai/experiments, ai.selfplay.record.label=future-continuation-ab, ai.selfplay.record.question=Does weighing next-round values by the chance the game continues, instead of the 50% step, make seats score more?, ai.selfplay.seed=20261121, ai.selfplay.threads=4}`

## Results

- Endings: {LOOPED=1, VICTORY_POINTS=47}
- Average final round 6.188, leader points 10.021, table points 45.542
- Batch wall time 40666 s, 598.503 ms per tick
- Styx: in 36 games, held at end in 21 (58%), holder won 6 (29%); holders by faction: hacan 3, letnev 7, nekro 1, sardakk 8, sol 1, xxcha 1
- Treatment minus control points: -0.043 ± 0.126 (t -0.34) over 23 complete pairs
- Treatment win share: 0.522 ± 0.067 (t 0.33) (null 0.500)
- Unfinished games (their pairs excluded): 1

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261203-010710-future-continuation-ab` from ai-endgame-smooth-session, failed (exit 1)
- Waited 23.69 h after approval, ran 11.33 h including the build (estimate 10 h)
- Load over 136 samples: CPU 58% average, 94% max; other Maven builds in 13 samples (c:/users/willh/onedrive/documents/github/ti4_map_generator_bot, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-win-forecast, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/l10n-0b, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/l10n-0c, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/l10n-p1, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/l10n-phase0a, unknown)
