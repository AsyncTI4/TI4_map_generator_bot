# 20261221-0049-failed-strike-costs-48

**Kind:** ab

**Question:** Does pricing failed strikes (rebuild time, wasted token, secrets that can wait) score more points? Includes Codex's Sardakk seed 20261127 (pair 6).

**Verdict:** negative, not significant (-0.26, t -1.3; wins 0.38); too cautious for aggressive factions: Nekro -1.17, L1Z1X -0.89, Letnev -0.44, Sardakk -0.44, Sol +0.94; Sardakk seed 20261127 pair 6 went 6 -> 9 VP; follow-up: lighter cost (secret scaling + token only); its pairs drifted apart on their own (fixed in 69ffc8aa42), so read failed-strike-wait-paired-48 first

## Code

- Commit `246eb38a27f54c494b5b2fcd48ade346ea1572a7` on `HEAD`: Price failed strikes: rebuild time, wasted token, secrets that can wait
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 48 on 4 threads, base seed 20261121
- Tested: [FAILED_STRIKE_COSTS]
- Properties: `{ai.selfplay.ab=FAILED_STRIKE_COSTS, ai.selfplay.factionpool=sol,l1z1x,naalu,letnev,nekro,hacan,sardakk,jolnar, ai.selfplay.full=true, ai.selfplay.games=48, ai.selfplay.queue.id=20261221-004739-failed-strike-costs-48, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-objective-durability\docs\ai\experiments, ai.selfplay.record.label=failed-strike-costs-48, ai.selfplay.record.question=Does pricing failed strikes (rebuild time, wasted token, secrets that can wait) score more points? Includes Codex's Sardakk seed 20261127 (pair 6)., ai.selfplay.seed=20261121, ai.selfplay.threads=4}`

## Results

- Endings: {VICTORY_POINTS=48}
- Average final round 5.854, leader points 10.167, table points 44.896
- Batch wall time 42900 s, 671.502 ms per tick
- Styx: in 29 games, held at end in 27 (93%), holder won 10 (37%); holders by faction: hacan 2, jolnar 1, l1z1x 7, letnev 9, nekro 4, sardakk 1, sol 3
- Treatment minus control points: -0.257 ± 0.202 (t -1.27) over 24 complete pairs
- Treatment win share: 0.375 ± 0.075 (t -1.66) (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261221-004739-failed-strike-costs-48` from claude-transport-risk, done (exit 0)
- Waited 0 h after approval, ran 11.95 h including the build (estimate 11.5 h)
- Load over 144 samples: CPU 63% average, 100% max; other Maven builds in 2 samples (c:/users/willh/onedrive/documents/github/ti4_map_generator_bot, c:/workspace/ruhub)
