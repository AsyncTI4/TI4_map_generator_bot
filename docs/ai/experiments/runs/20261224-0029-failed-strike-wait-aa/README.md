# 20261224-0029-failed-strike-wait-aa

**Kind:** aa

**Question:** No-change check for failed-strike-wait-paired-48: with nothing under test, are both games of a pair the same game on this code?

**Verdict:** passed: both games of the pair were identical, so the shared-name pairing fix works on this code (one pair only)

## Code

- Commit `fcee0609f3238b3e854e098ba2bc8f3b886d8a46` on `HEAD`: A/B snapshot, not for merging: attack now or wait, with identical pairs
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 2 on 1 threads, base seed 20261121
- Tested: A/A
- Properties: `{ai.selfplay.ab=none, ai.selfplay.factionpool=sol,l1z1x,naalu,letnev,nekro,hacan,sardakk,jolnar, ai.selfplay.full=true, ai.selfplay.games=2, ai.selfplay.queue.id=20261223-205002-failed-strike-wait-aa, ai.selfplay.record.dir=C:/Users/willh/OneDrive/Documents/GitHub/TI4_map_generator_bot/.claude/worktrees/ai-objective-durability/docs/ai/experiments, ai.selfplay.record.label=failed-strike-wait-aa, ai.selfplay.record.question=No-change check for failed-strike-wait-paired-48: with nothing under test, are both games of a pair the same game on this code?, ai.selfplay.seed=20261121, ai.selfplay.threads=1}`

## Results

- Endings: {VICTORY_POINTS=2}
- Average final round 6.0, leader points 10.0, table points 45.0
- Batch wall time 3661 s, 306.122 ms per tick
- Treatment minus control points: 0.000 over 1 complete pairs
- Treatment win share: 0.500 (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261223-205002-failed-strike-wait-aa` from claude-transport-risk, done (exit 0)
- Waited 3.63 h after approval, ran 1.05 h including the build (estimate 1.5 h)
- Load over 13 samples: CPU 32% average, 49% max; other Maven builds in 0 samples (none)
