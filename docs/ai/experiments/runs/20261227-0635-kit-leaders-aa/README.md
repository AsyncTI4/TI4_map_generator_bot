# 20261227-0635-kit-leaders-aa

**Kind:** aa

**Question:** Do the kit factions finish full games, and are the two games of a pair identical when no experiment differs?

**Verdict:** passed: both games of the pair gave the same turns and the same points (6 rounds, winner Titans), no fallbacks; one pair and 6 of the 11 pool factions only

## Code

- Commit `0a936ba63b3c5dea1f1ef78a2b3ea3b43bd4177c` on `HEAD`: A/B snapshot, not for merging: the remaining kit heroes and agents behind KIT_LEADERS
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 2 on 1 threads, base seed 20261227
- Tested: A/A
- Properties: `{ai.selfplay.ab=none, ai.selfplay.factionpool=argent,nomad,deepwrought,bastion,titans,mahact,crimson,firmament,keleresx,ghost,saar, ai.selfplay.full=true, ai.selfplay.games=2, ai.selfplay.queue.id=20261227-063109-kit-leaders-aa, ai.selfplay.record.dir=C:/Users/willh/OneDrive/Documents/GitHub/TI4_map_generator_bot/.claude/worktrees/baseline-e2127ed157/docs/ai/experiments, ai.selfplay.record.label=kit-leaders-aa, ai.selfplay.record.question=Do the kit factions finish full games, and are the two games of a pair identical when no experiment differs?, ai.selfplay.seed=20261227, ai.selfplay.threads=1}`

## Results

- Endings: {VICTORY_POINTS=2}
- Average final round 6.0, leader points 10.0, table points 47.0
- Batch wall time 5372 s, 460.312 ms per tick
- Styx: in 2 games, held at end in 2 (100%), holder won 0 (0%); holders by faction: argent 2
- Treatment minus control points: 0.000 over 1 complete pairs
- Treatment win share: 0.500 (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261227-063109-kit-leaders-aa` from all-factions-session, done (exit 0)
- Waited 0 h after approval, ran 1.56 h including the build (estimate 1.5 h)
- Load over 19 samples: CPU 41% average, 79% max; other Maven builds in 0 samples (none)
