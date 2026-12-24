# 20261222-0720-pair-seeding-aa

**Kind:** aa

**Question:** With no experiment under test, are both games of a pair the same game, tick for tick?

**Verdict:** pairing holds. Both games took the same 12,063 recorded steps (the trajectory files are identical apart from the a/b label) and ended with the same scores. One pair on one seed.

## Code

- Commit `69ffc8aa4284549de397f52150ec48edffc302ed` on `HEAD`: Play both games of an A/B pair from identical inputs
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 2 on 1 threads, base seed 20261121
- Tested: A/A
- Properties: `{ai.selfplay.ab=none, ai.selfplay.full=true, ai.selfplay.games=2, ai.selfplay.queue.id=20261222-071551-pair-seeding-aa, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-ab-pairing\docs\ai\experiments, ai.selfplay.record.label=pair-seeding-aa, ai.selfplay.record.question=With no experiment under test, are both games of a pair the same game, tick for tick?, ai.selfplay.seed=20261121, ai.selfplay.threads=1, ai.selfplay.trajectories=C:/Users/willh/AppData/Local/Temp/claude/s/911658445105/scratchpad/traj}`

## Results

- Endings: {VICTORY_POINTS=2}
- Average final round 7.0, leader points 10.0, table points 48.0
- Batch wall time 4827 s, 338.382 ms per tick
- Treatment minus control points: 0.000 over 1 complete pairs
- Treatment win share: 0.500 (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261222-071551-pair-seeding-aa` from pair-seeding-session, done (exit 0)
- Waited 0 h after approval, ran 1.42 h including the build (estimate 1.5 h)
- Load over 18 samples: CPU 61% average, 90% max; other Maven builds in 9 samples (c:/users/willh/onedrive/documents/github/ti4_map_generator_bot, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-objective-durability, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/card-send-cleanup, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/l10n-shared-keys)
