# 20261204-1210-future-continuation-flips

**Kind:** ab

**Question:** Which decisions flip between the step and continuation rules for next-round values, and do the games match the A/B's first 8 slots?

**Verdict:** Diagnostic run. 1415 decisions priced a next-round value differently; 95 pressed another button, 78 kept the button with another plan; 0 replays failed. Most changes come from ProductionPlanner fracture terms and TacticalPlanner.futureScore, spread over chances 0-0.6. Caveat: only 1 of the 8 games matches its A/B slot (seed 20261122, 4973 ticks); the others drift by a few to a few hundred ticks, so the replay leaks some state (likely a tick or search cache filled under the forced rule). The counts describe real decisions but the games are not the A/B games.

**Update 2026-12-14:** The log now replays on a copy of the game (`ShadowReplay`), which should stop the drift. No run with flips has confirmed that yet.

## Code

- Commit `f42cc925662ed775102298c037e3f7f5b3185b90` on `HEAD`: Weigh next-round values by the chance the game goes on
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 8 on 4 threads, base seed 20261121
- Tested: [FUTURE_CONTINUATION_WEIGHT]
- Properties: `{ai.selfplay.ab=FUTURE_CONTINUATION_WEIGHT, ai.selfplay.full=true, ai.selfplay.futureflips=true, ai.selfplay.games=8, ai.selfplay.queue.id=20261203-010711-future-continuation-flips, ai.selfplay.record.dir=C:/Users/willh/OneDrive/Documents/GitHub/TI4_map_generator_bot/.claude/worktrees/ai-endgame-smooth/docs/ai/experiments, ai.selfplay.record.label=future-continuation-flips, ai.selfplay.record.question=Which decisions flip between the step and continuation rules for next-round values, and do the games match the A/B's first 8 slots?, ai.selfplay.seed=20261121, ai.selfplay.threads=4}`

## Results

- Endings: {VICTORY_POINTS=8}
- Average final round 6.0, leader points 10.0, table points 46.875
- Batch wall time 6138 s, 532.325 ms per tick
- Styx: in 8 games, held at end in 4 (50%), holder won 2 (50%); holders by faction: letnev 2, sardakk 2
- Treatment minus control points: 0.042 ± 0.158 (t 0.26) over 4 complete pairs
- Treatment win share: 0.500 ± 0.204 (t 0.00) (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261203-010711-future-continuation-flips` from ai-endgame-smooth-session, done (exit 0)
- Waited 35.02 h after approval, ran 1.73 h including the build (estimate 3 h)
- Load over 21 samples: CPU 61% average, 80% max; other Maven builds in 0 samples (none)
