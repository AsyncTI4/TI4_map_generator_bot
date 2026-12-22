# 20261222-0125-failed-strike-token-pair-17

**Kind:** ab

**Question:** Pair 17 of failed-strike-token-48, which was killed after 37 games.

**Verdict:** part of failed-strike-token-48, read the merged result there

## Code

- Commit `8385a5884246b5574b8fa227920bd298d67dcc7c` on `HEAD`: Drop the rebuild cost from failed strikes: keep the wasted token and secrets that can wait
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 2 on 2 threads, base seed 20261121
- Tested: [FAILED_STRIKE_COSTS]
- Properties: `{ai.selfplay.ab=FAILED_STRIKE_COSTS, ai.selfplay.factionpool=sol,l1z1x,naalu,letnev,nekro,hacan,sardakk,jolnar, ai.selfplay.firstslot=34, ai.selfplay.full=true, ai.selfplay.games=2, ai.selfplay.queue.id=20261221-225053-failed-strike-token-pair-17, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-objective-durability\docs\ai\experiments, ai.selfplay.record.label=failed-strike-token-pair-17, ai.selfplay.record.question=Pair 17 of failed-strike-token-48, which was killed after 37 games., ai.selfplay.seed=20261121, ai.selfplay.threads=4}`

## Results

- Endings: {VICTORY_POINTS=2}
- Average final round 6.0, leader points 10.5, table points 43.5
- Batch wall time 4542 s, 785.307 ms per tick
- Styx: in 1 games, held at end in 1 (100%), holder won 1 (100%); holders by faction: sardakk 1
- Treatment minus control points: -0.500 over 1 complete pairs
- Treatment win share: 0.000 (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261221-225053-failed-strike-token-pair-17` from claude-transport-risk, done (exit 0)
- Waited 2.55 h after approval, ran 1.29 h including the build (estimate 1.5 h)
- Load over 16 samples: CPU 69% average, 96% max; other Maven builds in 0 samples (none)
