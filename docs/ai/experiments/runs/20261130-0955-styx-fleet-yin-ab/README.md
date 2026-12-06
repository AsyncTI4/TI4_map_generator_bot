# 20261130-0955-styx-fleet-yin-ab

**Kind:** ab

**Question:** Do STYX_FLEET_BY_ODDS and YIN_STYX (Styx fleet sized by win odds; Yin Indoctrination in strike odds and rival Dannel as a Styx threat) gain VP and Styx holds, Fracture in every game?

**Verdict:** Inconclusive; kept on for now. -0.08 ± 0.18 VP (t -0.45) over 19 pairs, win share 0.45. No faction past |t| 1. Styx was held at the end of 31 of 40 games (78%) and its holder won 10 (32%). Holders were treatment seats in 14 games and control seats in 17, and Yin held it 4 times as treatment against 7 as control, so neither flag shows a Styx gain. One game stalled (seed 20261130 game b, round 6): Letnev activated a system where Yin had ground forces on Zohbat, the engine asked whether to fight or coexist (`startCombatOn_zohbat` / `deleteButtons`), the AI only answers that prompt in the Dannel flow, so the fallback pressed Tactical Action again and looped. The job exits 1 because of that stall.

## Code

- Commit `9014b06f628a5bc688b39119f7d18184f09d1aff` on `HEAD`: Merge branch 'claude/yin-styx-fix' into claude/ai-faction-usage
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 40 on 4 threads, base seed 20261130
- Tested: [STYX_FLEET_BY_ODDS, YIN_STYX]
- Properties: `{ai.selfplay.ab=STYX_FLEET_BY_ODDS,YIN_STYX, ai.selfplay.factionpool=yin,letnev,sardakk,hacan,sol,xxcha,nekro,l1z1x, ai.selfplay.fracture=true, ai.selfplay.full=true, ai.selfplay.games=40, ai.selfplay.queue.id=20261130-005155-styx-fleet-yin-ab, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-faction-usage\docs\ai\experiments, ai.selfplay.record.label=styx-fleet-yin-ab, ai.selfplay.record.question=Do STYX_FLEET_BY_ODDS and YIN_STYX (Styx fleet sized by win odds; Yin Indoctrination in strike odds and rival Dannel as a Styx threat) gain VP and Styx holds, Fracture in every game?, ai.selfplay.seed=20261130, ai.selfplay.threads=4}`

## Results

- Endings: {STALLED=1, VICTORY_POINTS=39}
- Average final round 5.85, leader points 10.025, table points 44.575
- Batch wall time 27222 s, 519.754 ms per tick
- Styx: in 40 games, held at end in 31 (78%), holder won 10 (32%); holders by faction: l1z1x 5, letnev 9, nekro 2, sol 4, yin 11
- Treatment minus control points: -0.079 ± 0.176 (t -0.45) over 19 complete pairs
- Treatment win share: 0.447 ± 0.065 (t -0.81) (null 0.500)
- Unfinished games (their pairs excluded): 1

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261130-005155-styx-fleet-yin-ab` from ai-faction-usage-session, failed (exit 1)
- Waited 9.04 h after approval, ran 7.59 h including the build (estimate 9 h)
- Load over 91 samples: CPU 65% average, 99% max; other Maven builds in 37 samples (c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-agenda, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-faction-usage, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-styx, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-styx-base, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-styx-base-review, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-styx-passage)
