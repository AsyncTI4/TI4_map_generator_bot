# 20261227-1256-kit-leaders-48-seed2

**Kind:** ab

**Question:** Second seed of kit-leaders-48, to be read together with it

**Verdict:** neutral (-0.09, t -0.5; wins 0.43) over 21 pairs; with kit-leaders-48 about -0.02 over 44 pairs, so the 17 leaders change nothing measurable. Three games stalled and are excluded: twice the dice sent hits to a lone Floating Factory instead of the enemy ships, once an AI waited for a ground combat on a planet where it coexisted (all fixed after this run)

## Code

- Commit `0a936ba63b3c5dea1f1ef78a2b3ea3b43bd4177c` on `HEAD`: A/B snapshot, not for merging: the remaining kit heroes and agents behind KIT_LEADERS
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 48 on 12 threads, base seed 20261228
- Tested: [KIT_LEADERS]
- Properties: `{ai.selfplay.ab=KIT_LEADERS, ai.selfplay.factionpool=argent,nomad,deepwrought,bastion,titans,mahact,crimson,firmament,keleresx,ghost,saar, ai.selfplay.full=true, ai.selfplay.games=48, ai.selfplay.queue.id=20261227-063109-kit-leaders-48-seed2, ai.selfplay.record.dir=C:/Users/willh/OneDrive/Documents/GitHub/TI4_map_generator_bot/.claude/worktrees/baseline-e2127ed157/docs/ai/experiments, ai.selfplay.record.label=kit-leaders-48-seed2, ai.selfplay.record.question=Second seed of kit-leaders-48, to be read together with it, ai.selfplay.seed=20261228, ai.selfplay.threads=12}`

## Results

- Endings: {STALLED=3, VICTORY_POINTS=45}
- Average final round 5.958, leader points 10.0, table points 45.313
- Batch wall time 19529 s, 866.862 ms per tick
- Styx: in 31 games, held at end in 15 (48%), holder won 3 (20%); holders by faction: argent 3, bastion 2, deepwrought 1, ghost 1, keleresx 1, mahact 3, nomad 2, obsidian 1, saar 1
- Treatment minus control points: -0.087 ± 0.162 (t -0.54) over 21 complete pairs
- Treatment win share: 0.429 ± 0.071 (t -1.00) (null 0.500)
- Unfinished games (their pairs excluded): 3

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261227-063109-kit-leaders-48-seed2` from all-factions-session, failed (exit 1)
- Waited 6.34 h after approval, ran 5.5 h including the build (estimate 7 h)
- Load over 66 samples: CPU 90% average, 100% max; other Maven builds in 27 samples (c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/baseline-e2127ed157, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/golden-baseline, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/l10n-draft-slices, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/l10n-setup-titles)
