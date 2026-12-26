# 20261221-2253-failed-strike-token-pairs-19-23

**Kind:** ab

**Question:** Pairs 19-23 of failed-strike-token-48, which was killed after 37 games.

**Verdict:** part of failed-strike-token-48, read the merged result there

## Code

- Commit `8385a5884246b5574b8fa227920bd298d67dcc7c` on `HEAD`: Drop the rebuild cost from failed strikes: keep the wasted token and secrets that can wait
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 10 on 4 threads, base seed 20261121
- Tested: [FAILED_STRIKE_COSTS]
- Properties: `{ai.selfplay.ab=FAILED_STRIKE_COSTS, ai.selfplay.factionpool=sol,l1z1x,naalu,letnev,nekro,hacan,sardakk,jolnar, ai.selfplay.firstslot=38, ai.selfplay.full=true, ai.selfplay.games=10, ai.selfplay.queue.id=20261221-225051-failed-strike-token-pairs-19-23, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-objective-durability\docs\ai\experiments, ai.selfplay.record.label=failed-strike-token-pairs-19-23, ai.selfplay.record.question=Pairs 19-23 of failed-strike-token-48, which was killed after 37 games., ai.selfplay.seed=20261121, ai.selfplay.threads=4}`

## Results

- Endings: {VICTORY_POINTS=10}
- Average final round 6.1, leader points 10.2, table points 45.8
- Batch wall time 9017 s, 597.499 ms per tick
- Styx: in 8 games, held at end in 6 (75%), holder won 3 (50%); holders by faction: l1z1x 2, letnev 2, sol 2
- Treatment minus control points: -0.067 ± 0.407 (t -0.16) over 5 complete pairs
- Treatment win share: 0.400 ± 0.100 (t -1.00) (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261221-225051-failed-strike-token-pairs-19-23` from claude-transport-risk, done (exit 0)
- Waited 0 h after approval, ran 2.54 h including the build (estimate 3 h)
- Load over 31 samples: CPU 73% average, 100% max; other Maven builds in 9 samples (c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/l10n-review, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/l10n-shared-helpers, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/l10n-shared-keys)
