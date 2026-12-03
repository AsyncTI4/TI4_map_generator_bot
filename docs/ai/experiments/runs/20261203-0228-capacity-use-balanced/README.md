# 20261203-0228-capacity-use-balanced

**Kind:** ab

**Question:** With fighters and infantry balanced on undetermined capacity and the dock fighter allowance fixed, does CAPACITY_USE still help Sol and no longer cost L1Z1X?

**Verdict:** Negative-leaning, not significant. Table -0.15 ± 0.17 VP (t -0.89) over 23 pairs, win share 0.46; with the first run (-0.14 ± 0.15) both point the same way. Sol lost its gain (-0.24), L1Z1X improved but stays negative (-0.61), Nekro +1.18 (t 2.79) and Naalu -0.67, with the same fixed sides as before (Sol, Naalu, Nekro, Sardakk vs L1Z1X, Letnev, Hacan, Jol-Nar). Fighters are still well below control (L1Z1X 4.6 vs 8.1, Sol 10.4 vs 23.6) and infantry above, so the balance only partly closed the gap. One game (seed 20261122, slot 2) looped: an infinite recursion WinOdds -> StyxTake -> StrikeEvaluator -> Nekro copy value -> ResearchPolicy.fractureMarchValue -> GameHorizon.lastRoundChance -> WinOdds ran out of stack for every seat; fixed afterwards with a re-entry guard in GameHorizon.lastRoundChance.

## Code

- Commit `275dc9d1278218eddc0963fa5145a562af94e137` on `HEAD`: Let a nearby dock hold its fighters when production counts the room near the dock
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 48 on 4 threads, base seed 20261121
- Tested: [CAPACITY_USE]
- Properties: `{ai.selfplay.ab=CAPACITY_USE, ai.selfplay.factionpool=sol,l1z1x,naalu,letnev,nekro,hacan,sardakk,jolnar, ai.selfplay.full=true, ai.selfplay.games=48, ai.selfplay.queue.id=20261202-225149-capacity-use-balanced, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-faction-usage\docs\ai\experiments, ai.selfplay.record.label=capacity-use-balanced, ai.selfplay.record.question=With fighters and infantry balanced on undetermined capacity and the dock fighter allowance fixed, does CAPACITY_USE still help Sol and no longer cost L1Z1X?, ai.selfplay.seed=20261121, ai.selfplay.threads=4}`

## Results

- Endings: {LOOPED=1, VICTORY_POINTS=47}
- Average final round 5.917, leader points 9.979, table points 45.208
- Batch wall time 40152 s, 629.149 ms per tick
- Styx: in 38 games, held at end in 26 (68%), holder won 7 (27%); holders by faction: l1z1x 10, letnev 8, nekro 2, sol 6
- Treatment minus control points: -0.152 ± 0.171 (t -0.89) over 23 complete pairs
- Treatment win share: 0.457 ± 0.070 (t -0.62) (null 0.500)
- Unfinished games (their pairs excluded): 1

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261202-225149-capacity-use-balanced` from ai-faction-usage-session, failed (exit 1)
- Waited 3.58 h after approval, ran 11.18 h including the build (estimate 11 h)
- Load over 135 samples: CPU 68% average, 94% max; other Maven builds in 5 samples (c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-styx, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/l10n-phase0a, unknown)
