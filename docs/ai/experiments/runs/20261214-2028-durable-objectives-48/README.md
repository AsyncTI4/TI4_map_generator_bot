# 20261214-2028-durable-objectives-48

**Kind:** ab

**Question:** Does scoring takeable public objectives before tech, token and trade good ones (DURABLE_OBJECTIVES_LATER) improve VP and wins? Includes the Sardakk pair, seed 20261127 (slots 12-13).

**Verdict:** positive, not significant (+0.27 VP, t 1.8; win share 0.61, t 1.6), kept on by default. Gains spread over most factions (Naalu +0.84, Hacan +0.67, Sol +0.44); Sardakk, Nekro and L1Z1X flat. The Sardakk pair (seed 20261127, slots 12-13) did not replay the Codex game at this commit: Sardakk scored 4 on both sides. Pair 4 (slot 8) stalled in round 8 and is excluded; that stall made Maven exit 1.

## Code

- Commit `1d035601a45a1ed4bf3db51084ab308caaaeb385` on `HEAD`: Score takeable public objectives before tech, token and trade good ones
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 48 on 4 threads, base seed 20261121
- Tested: [DURABLE_OBJECTIVES_LATER]
- Properties: `{ai.selfplay.ab=DURABLE_OBJECTIVES_LATER, ai.selfplay.factionpool=sol,l1z1x,naalu,letnev,nekro,hacan,sardakk,jolnar, ai.selfplay.full=true, ai.selfplay.games=48, ai.selfplay.queue.id=20261214-202623-durable-objectives-48, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-objective-durability\docs\ai\experiments, ai.selfplay.record.label=durable-objectives-48, ai.selfplay.record.question=Does scoring takeable public objectives before tech, token and trade good ones (DURABLE_OBJECTIVES_LATER) improve VP and wins? Includes the Sardakk pair, seed 20261127 (slots 12-13)., ai.selfplay.seed=20261121, ai.selfplay.threads=4}`

## Results

- Endings: {STALLED=1, VICTORY_POINTS=47}
- Average final round 6.188, leader points 10.063, table points 46.229
- Batch wall time 40038 s, 579.601 ms per tick
- Styx: in 31 games, held at end in 29 (94%), holder won 9 (31%); holders by faction: hacan 1, jolnar 1, l1z1x 8, letnev 16, naalu 2, sol 1
- Treatment minus control points: 0.268 ± 0.147 (t 1.82) over 23 complete pairs
- Treatment win share: 0.609 ± 0.070 (t 1.55) (null 0.500)
- Unfinished games (their pairs excluded): 1

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261214-202623-durable-objectives-48` from claude-objective-durability, failed (exit 1)
- Waited 0 h after approval, ran 11.16 h including the build (estimate 12 h)
- Load over 134 samples: CPU 62% average, 97% max; other Maven builds in 16 samples (c:/users/willh/appdata/local/temp/claude/s/708974843179/scratchpad/sparse, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/faster-pr-ci, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/jda-6.8.0, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/l10n-buttonhelper, unknown)
