# 20261129-1757-styx-march-value-ab

**Kind:** ab

**Question:** Does STYX_MARCH_VALUE raise the Styx take rate without costing points? (20 pairs, Fracture in every game, seed 9910, Styx probe on)

**Verdict:** raises the Styx take rate, points inconclusive (-0.16 ± 0.15 VP, t -1.04; win share 0.50), kept for now. Styx was taken in 20 of 40 games (50%), against 14 of 40 on the same seeds in 20261129-1244-styx-take-ab-long. Flag-on seats made 15 of the first takes, flag-off seats 5. Still well short of the 80% goal. Follow-up: find what cuts every route to Styx; recheck points if a later change keeps this flag.

## Styx takes

| Flag on | Games taken | First takes by flag-on seats |
| --- | --- | --- |
| Sardakk, Letnev, Xxcha (slot a) | 11 / 20 | 9 (Letnev 6, Sardakk 2, Xxcha 1) |
| Nekro, Hacan, Sol (slot b) | 9 / 20 | 6 (Nekro 4, Sol 2) |

STYX_TAKE is on for every seat in this run, so the flag-off seats still march, at the old half-prize value. Hacan never took Styx. Takes came in rounds 3 to 6.

## Styx probe (flag-on seats, first action turn of rounds 2+, Styx unheld; 487 turns)

- March built (stage=ok): 56% of turns, up from 38%. It ranked first in 57 turns, up from 15. The median march/top score ratio rose from 0.28 to about 0.44.
- No ship can reach Styx (feasibility 0): 29%, down from 34%. The value change does not touch this.
- Points by faction, treatment minus control: Sardakk -0.95, Xxcha -0.35, Letnev -0.20, Nekro 0, Sol +0.15, Hacan +0.40. Noise at 20 pairs is about ±0.5 per faction.

## Code

- Commit `3c1695acfdc80cf53dc0f2728fa51669f60b4e93` on `HEAD`: Credit a Styx gathering at the gate with the whole prize behind STYX_MARCH_VALUE
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 40 on 12 threads, base seed 9910
- Tested: [STYX_MARCH_VALUE]
- Properties: `{ai.selfplay.ab=STYX_MARCH_VALUE, ai.selfplay.fracture=true, ai.selfplay.full=true, ai.selfplay.games=40, ai.selfplay.queue.id=20261129-173536-styx-march-value-ab, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-styx\docs\ai\experiments, ai.selfplay.record.label=styx-march-value-ab, ai.selfplay.record.question=Does STYX_MARCH_VALUE raise the Styx take rate without costing points? (20 pairs, Fracture in every game, seed 9910, Styx probe on), ai.selfplay.seed=9910, ai.selfplay.styxprobe=true, ai.selfplay.threads=12}`

## Results

- Endings: {VICTORY_POINTS=40}
- Average final round 5.8, leader points 10.075, table points 45.725
- Batch wall time 16706 s, 868.667 ms per tick
- Treatment minus control points: -0.158 ± 0.152 (t -1.04) over 20 complete pairs
- Treatment win share: 0.500 ± 0.063 (t 0.00) (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261129-173536-styx-march-value-ab` from ai-styx-session, done (exit 0)
- Waited 0.33 h after approval, ran 4.69 h including the build (estimate 5 h)
- Load over 57 samples: CPU 88% average, 100% max; other Maven builds in 23 samples (c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-agenda, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-faction-usage, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-turn-ranking, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/wf_19aeb3f9-eb9-1, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/wf_19aeb3f9-eb9-5, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/wf_19aeb3f9-eb9-8, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/wf_19aeb3f9-eb9-9, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/wf_8cb25863-d17-1, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/wf_8cb25863-d17-2, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/wf_8cb25863-d17-4, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/wf_8cb25863-d17-6, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/wf_c6321796-390-1, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/wf_c6321796-390-4)
