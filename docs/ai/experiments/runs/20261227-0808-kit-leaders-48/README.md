# 20261227-0808-kit-leaders-48

**Kind:** ab

**Question:** Do the 17 kit heroes and agents (KIT_LEADERS) score more points for the factions that own them?

**Verdict:** neutral (+0.04, t 0.2; wins 0.48) over 23 pairs, read together with kit-leaders-48-seed2; pair 20261245 stalled in both games and is excluded: the bot matched the attacker with a lone Floating Factory instead of the neutral destroyer beside it, not caused by KIT_LEADERS (fixed after this run)

## Code

- Commit `0a936ba63b3c5dea1f1ef78a2b3ea3b43bd4177c` on `HEAD`: A/B snapshot, not for merging: the remaining kit heroes and agents behind KIT_LEADERS
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 48 on 12 threads, base seed 20261227
- Tested: [KIT_LEADERS]
- Properties: `{ai.selfplay.ab=KIT_LEADERS, ai.selfplay.factionpool=argent,nomad,deepwrought,bastion,titans,mahact,crimson,firmament,keleresx,ghost,saar, ai.selfplay.full=true, ai.selfplay.games=48, ai.selfplay.queue.id=20261227-063109-kit-leaders-48, ai.selfplay.record.dir=C:/Users/willh/OneDrive/Documents/GitHub/TI4_map_generator_bot/.claude/worktrees/baseline-e2127ed157/docs/ai/experiments, ai.selfplay.record.label=kit-leaders-48, ai.selfplay.record.question=Do the 17 kit heroes and agents (KIT_LEADERS) score more points for the factions that own them?, ai.selfplay.seed=20261227, ai.selfplay.threads=12}`

## Results

- Endings: {STALLED=2, VICTORY_POINTS=46}
- Average final round 5.708, leader points 9.979, table points 44.271
- Batch wall time 16949 s, 743.066 ms per tick
- Styx: in 37 games, held at end in 18 (49%), holder won 5 (28%); holders by faction: argent 1, bastion 2, crimson 5, mahact 2, nomad 3, titans 5
- Treatment minus control points: 0.043 ± 0.220 (t 0.20) over 23 complete pairs
- Treatment win share: 0.478 ± 0.059 (t -0.37) (null 0.500)
- Unfinished games (their pairs excluded): 2

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261227-063109-kit-leaders-48` from all-factions-session, failed (exit 1)
- Waited 1.56 h after approval, ran 4.78 h including the build (estimate 7 h)
- Load over 58 samples: CPU 79% average, 99% max; other Maven builds in 0 samples (none)
