# 20261224-0132-failed-strike-wait-paired-48

**Kind:** ab

**Question:** With pairs that start identical, does the failed-strike price (a third of the lost units, the wasted token and the secret's lost later chance, each weighted by the chance of failing) score more points, and does L1Z1X still lose about 1.3 VP? Rerun of failed-strike-wait-48, whose pairs drifted apart on their own.

**Verdict:** neutral (+0.02, t 0.1; wins 0.52), 95% range about -0.3 to +0.35 VP; L1Z1X -0.50 (t -1.2), not the -1.3 of the earlier runs; Sardakk seed 20261127 pair 9 vs 9 VP; replaces failed-strike-wait-48; keep or switch off: not decided

## Code

- Commit `fcee0609f3238b3e854e098ba2bc8f3b886d8a46` on `HEAD`: A/B snapshot, not for merging: attack now or wait, with identical pairs
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 48 on 8 threads, base seed 20261121
- Tested: [FAILED_STRIKE_COSTS]
- Properties: `{ai.selfplay.ab=FAILED_STRIKE_COSTS, ai.selfplay.factionpool=sol,l1z1x,naalu,letnev,nekro,hacan,sardakk,jolnar, ai.selfplay.full=true, ai.selfplay.games=48, ai.selfplay.queue.id=20261223-205003-failed-strike-wait-paired-48, ai.selfplay.record.dir=C:/Users/willh/OneDrive/Documents/GitHub/TI4_map_generator_bot/.claude/worktrees/ai-objective-durability/docs/ai/experiments, ai.selfplay.record.label=failed-strike-wait-paired-48, ai.selfplay.record.question=With pairs that start identical, does the failed-strike price (a third of the lost units, the wasted token and the secret's lost later chance, each weighted by the chance of failing) score more points, and does L1Z1X still lose about 1.3 VP? Rerun of failed-strike-wait-48, whose pairs drifted apart on their own., ai.selfplay.seed=20261121, ai.selfplay.threads=8}`

## Results

- Endings: {VICTORY_POINTS=48}
- Average final round 6.042, leader points 10.021, table points 45.604
- Batch wall time 26984 s, 688.339 ms per tick
- Styx: in 33 games, held at end in 28 (85%), holder won 10 (36%); holders by faction: l1z1x 7, letnev 12, naalu 2, nekro 3, sardakk 2, sol 2
- Treatment minus control points: 0.021 ± 0.159 (t 0.13) over 24 complete pairs
- Treatment win share: 0.521 ± 0.082 (t 0.25) (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

| Faction | With | Without | Difference (paired, 18 seeds) | Wins |
|---|---|---|---|---|
| Naalu | 8.06 | 7.11 | +0.94 ± 0.48 | 3 vs 1 |
| Hacan | 7.39 | 7.17 | +0.22 ± 0.44 | 3 vs 2 |
| Letnev | 8.11 | 8.00 | +0.11 ± 0.31 | 4 vs 3 |
| Sol | 7.61 | 7.61 | +0.00 ± 0.46 | 2 vs 3 |
| Jol-Nar | 7.17 | 7.33 | -0.17 ± 0.50 | 1 vs 3 |
| Nekro | 8.22 | 8.44 | -0.22 ± 0.50 | 6 vs 6 |
| Sardakk | 7.39 | 7.61 | -0.22 ± 0.52 | 3 vs 2 |
| L1Z1X | 6.94 | 7.44 | -0.50 ± 0.41 | 3 vs 3 |

Every pair differed. The first visible difference came in round 1 in 1 pair, round 2 in 17, round 3 in 5 and round 4 in 1.

## Queue

- Job `20261223-205003-failed-strike-wait-paired-48` from claude-transport-risk, done (exit 0)
- Waited 4.68 h after approval, ran 7.52 h including the build (estimate 8 h)
- Load over 91 samples: CPU 72% average, 99% max; other Maven builds in 7 samples (c:/users/willh/onedrive/documents/github/ti4_map_generator_bot, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/matchmaking-near-match-fixes, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/pr-6471, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/review-pr-6471, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/smuggler-routes-button)
