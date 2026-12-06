# 20261129-1244-styx-take-ab-long

**Kind:** ab

**Question:** Does STYX_TAKE gain points? (20 pairs, Fracture in every game, seed 9910, Styx probe on)

**Verdict:** inconclusive on points (-0.03 ± 0.20 VP, win share 0.50), kept. Styx was taken in only 14 of 40 games (35%), far from the 80% goal; 9 first takes by flag-on seats, 5 by flag-off seats through the plain neutral strike (Letnev 3, Sol 1, Hacan 1). Follow-up: make the march win the turn ranking and find what cuts every route to Styx.

## Styx takes

| Flag on | Games taken | First takes by flag-on seats |
| --- | --- | --- |
| Sardakk, Letnev, Xxcha (slot a) | 9 / 20 | 7 (Sardakk 4, Letnev 3) |
| Nekro, Hacan, Sol (slot b) | 5 / 20 | 2 (Nekro 1, Sol 1); flag-off Letnev took 3 |

Xxcha and Hacan never took it with the flag on. Takes came late: round 3 once, otherwise rounds 4 to 6.

## Why Styx stays untaken (Styx probe)

Scored on each flag-on seat's first action turn of rounds 2+ while Styx was unheld (507 turns):

- **March built but outranked, 38%** (stage=ok). The march scores about 1 to 6 TG against 10 to 21 TG for the top move (mostly round 2 EXPAND, later ATTACK/PRODUCE). Median march/top ratio 0.28; it ranked first in only 15 turns.
- **No ship can reach Styx, 34%** (stage=feas, feasibility 0). Fleets are free and unmoved, yet nothing reaches Styx even within 4 rounds. It lasts whole rounds for some seats (9910b Sardakk rounds 4 to 6, 9918a Hacan rounds 3 to 6), so a route is being cut, likely rival ships on the egress or void systems. Not yet confirmed.
- **March below the minimum, 25%** (stage=belowMin, stage score -8 to 0.8).
- Direct strike: the in-range ships win the space combat with chance 0 to 0.1 in nearly every probe (Styx has 2 dreadnoughts and a destroyer), so the take depends on the multi-round march.

## Code

- Commit `c197d57ce423a83db58b4a74661616509e19feaf` on `HEAD`: Test: take the Trade holder's strategy tokens so Trade is its only action
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 40 on 12 threads, base seed 9910
- Tested: [STYX_TAKE]
- Properties: `{ai.selfplay.ab=STYX_TAKE, ai.selfplay.fracture=true, ai.selfplay.full=true, ai.selfplay.games=40, ai.selfplay.queue.id=20261129-115233-styx-take-ab-long, ai.selfplay.record=true, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-styx\docs\ai\experiments, ai.selfplay.record.label=styx-take-ab-long, ai.selfplay.record.question=Does STYX_TAKE gain points? (20 pairs, Fracture in every game, seed 9910, Styx probe on), ai.selfplay.seed=9910, ai.selfplay.styxprobe=true, ai.selfplay.threads=12}`

## Results

- Endings: {VICTORY_POINTS=40}
- Average final round 5.7, leader points 10.075, table points 45.65
- Batch wall time 16321 s, 718.962 ms per tick
- Treatment minus control points: -0.033 ± 0.203 (t -0.16) over 20 complete pairs
- Treatment win share: 0.500 ± 0.073 (t 0.00) (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261129-115233-styx-take-ab-long` from ai-styx-session, done (exit 0)
- Waited 0.83 h after approval, ran 4.57 h including the build (estimate 7.5 h)
- Load over 55 samples: CPU 79% average, 100% max; other Maven builds in 6 samples (c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-faction-usage, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-turn-ranking, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/wf_fa1d1562-91a-1, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/wf_fa1d1562-91a-2, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/wf_fa1d1562-91a-3, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/wf_fa1d1562-91a-4, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/wf_fa1d1562-91a-5)
