# 20261204-1919-capacity-transport

**Kind:** ab

**Question:** Do the transport and combat capacity fixes alone (CAPACITY_TRANSPORT: any capacity ship ferries, damaged and light transports, cargo guarding, dock allowances) help, without the production changes?

**Verdict:** Positive, not significant. +0.19 ± 0.18 VP (t 1.02), win share 0.54, all 48 games ended on points. The transport and combat half of the capacity bundle, without the production changes, leans the other way from both CAPACITY_USE runs (-0.14, -0.15), which points at the production half for those losses. Sol +0.89 (t 1.70), Sardakk +0.56, Hacan +0.50, Naalu +0.39, Letnev +0.11, Jol-Nar 0.00, Nekro -0.33, L1Z1X -0.61 (t -1.31). Same fixed sides as the earlier runs (Sol, Naalu, Nekro, Sardakk vs L1Z1X, Letnev, Hacan, Jol-Nar), so a treated Sol still always met a control L1Z1X. Left off by default pending the developer's call.

## Code

- Commit `0f43fdd463ae6efc9ac5b2fce897d17156268694` on `HEAD`: Split CAPACITY_USE into CAPACITY_TRANSPORT and CAPACITY_PRODUCTION
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 48 on 4 threads, base seed 20261121
- Tested: [CAPACITY_TRANSPORT]
- Properties: `{ai.selfplay.ab=CAPACITY_TRANSPORT, ai.selfplay.factionpool=sol,l1z1x,naalu,letnev,nekro,hacan,sardakk,jolnar, ai.selfplay.full=true, ai.selfplay.games=48, ai.selfplay.queue.id=20261203-181051-capacity-transport, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-faction-usage\docs\ai\experiments, ai.selfplay.record.label=capacity-transport, ai.selfplay.record.question=Do the transport and combat capacity fixes alone (CAPACITY_TRANSPORT: any capacity ship ferries, damaged and light transports, cargo guarding, dock allowances) help, without the production changes?, ai.selfplay.seed=20261121, ai.selfplay.threads=4}`

## Results

- Endings: {VICTORY_POINTS=48}
- Average final round 6.167, leader points 10.125, table points 46.313
- Batch wall time 42971 s, 634.773 ms per tick
- Styx: in 38 games, held at end in 24 (63%), holder won 4 (17%); holders by faction: l1z1x 9, letnev 5, naalu 1, nekro 1, sardakk 3, sol 5
- Treatment minus control points: 0.188 ± 0.183 (t 1.02) over 24 complete pairs
- Treatment win share: 0.542 ± 0.067 (t 0.62) (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261203-181051-capacity-transport` from ai-faction-usage-session, done (exit 0)
- Waited 25.12 h after approval, ran 11.97 h including the build (estimate 11 h)
- Load over 144 samples: CPU 61% average, 84% max; other Maven builds in 0 samples (none)
