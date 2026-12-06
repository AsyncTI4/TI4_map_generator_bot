# 20261205-0718-scoring-windows-flips

**Kind:** ab

**Question:** How often does SCORING_WINDOWS change a forecast or decision, and do the games match the A/B's first 8 slots?

**Verdict:** SCORING_WINDOWS never changed a forecast. 206,865 decisions, 23,219 of them compared a WinRace finish or WinOdds grid (1,581,264 comparisons), 0 differed, so no decision was re-decided. All 8 games match the A/B slots for seeds 20261121-24 tick for tick, so the A/B (20261203-1339) was in effect an A/A run on these seeds and its -0.19 VP / 0.41 win share is seat noise. The rule matters only when a seat holds two or more affordable spend objectives at once, which these games never produced. Because nothing was replayed, this run does not test the ShadowReplay fix itself, only that watching and copying the game before each decision leave the game unchanged.

## Code

- Commit `e5f263f68d0fee48f80061036d369d7884fc8293` on `HEAD`: Replay logged decisions on a copy of the game so the log cannot change the game
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 8 on 4 threads, base seed 20261121
- Tested: [SCORING_WINDOWS]
- Properties: `{ai.selfplay.ab=SCORING_WINDOWS, ai.selfplay.full=true, ai.selfplay.games=8, ai.selfplay.queue.id=20261204-191227-scoring-windows-flips, ai.selfplay.record.dir=C:/Users/willh/OneDrive/Documents/GitHub/TI4_map_generator_bot/.claude/worktrees/ai-win-forecast/docs/ai/experiments, ai.selfplay.record.label=scoring-windows-flips, ai.selfplay.record.question=How often does SCORING_WINDOWS change a forecast or decision, and do the games match the A/B's first 8 slots?, ai.selfplay.seed=20261121, ai.selfplay.threads=4, ai.selfplay.windowsflips=true}`

## Results

- Endings: {VICTORY_POINTS=8}
- Average final round 6.0, leader points 10.125, table points 46.875
- Batch wall time 6476 s, 565.382 ms per tick
- Styx: in 8 games, held at end in 3 (38%), holder won 2 (67%); holders by faction: nekro 1, sardakk 2
- Treatment minus control points: -0.375 ± 0.369 (t -1.02) over 4 complete pairs
- Treatment win share: 0.250 ± 0.144 (t -1.73) (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261204-191227-scoring-windows-flips` from ai-win-forecast-session, done (exit 0)
- Waited 12.07 h after approval, ran 1.83 h including the build (estimate 3 h)
- Load over 22 samples: CPU 57% average, 74% max; other Maven builds in 0 samples (none)
