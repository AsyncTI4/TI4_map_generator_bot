# 20261215-1405-stall-261125-rerun

**Kind:** ab

**Question:** Does pair 4 (seed 20261125) finish after the Dacxive Animators fix? It stalled in round 8 of durable-objectives-48.

**Verdict:** fixed: both games of pair 4 end in VICTORY_POINTS (rounds 7 and 6), no combat-wait loop; Dacxive still used after won combats (7 and 1 placements)

## Code

- Commit `8f05ae490a741a80ea263da4cbd76b43023755b8` on `HEAD`: Place Dacxive Animators infantry only after Nekro wins the ground combat
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 2 on 2 threads, base seed 20261121
- Tested: [DURABLE_OBJECTIVES_LATER]
- Properties: `{ai.selfplay.ab=DURABLE_OBJECTIVES_LATER, ai.selfplay.factionpool=sol,l1z1x,naalu,letnev,nekro,hacan,sardakk,jolnar, ai.selfplay.firstslot=8, ai.selfplay.full=true, ai.selfplay.games=2, ai.selfplay.queue.id=20261215-140347-stall-261125-rerun, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-objective-durability\docs\ai\experiments, ai.selfplay.record.label=stall-261125-rerun, ai.selfplay.record.question=Does pair 4 (seed 20261125) finish after the Dacxive Animators fix? It stalled in round 8 of durable-objectives-48., ai.selfplay.seed=20261121, ai.selfplay.threads=2}`

## Results

- Endings: {VICTORY_POINTS=2}
- Average final round 6.5, leader points 10.0, table points 44.0
- Batch wall time 3968 s, 578.109 ms per tick
- Treatment minus control points: 1.667 over 1 complete pairs
- Treatment win share: 0.500 (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261215-140347-stall-261125-rerun` from claude-objective-durability, done (exit 0)
- Waited 0 h after approval, ran 1.13 h including the build (estimate 1.5 h)
- Load over 14 samples: CPU 58% average, 96% max; other Maven builds in 7 samples (c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/l10n-buttonhelper, unknown)
