# 20261206-2341-yin-styx-fixes

**Kind:** ab

**Question:** Do DANNEL_POINT_STAKES, SPINNER_STYX and DANNEL_STRUCTURE_LANDINGS (Dannel values the rival's lost Styx point and winning points, Yin Spinner garrisons and stages for Styx, Dannel lands on structure-only planets) gain VP and Styx holds for Yin, Fracture in every game?

**Verdict:** Inconclusive, kept on. The table is flat (0.00 ± 0.13 VP, win share 0.50). Yin leans up: 7.50 VP and 3 wins in 18 treatment seats vs 7.28 VP and 2 wins in 18 control seats; treatment Yin held Styx at the end in 9 games vs 7 for control Yin. Styx holders overall: treatment seats 19 (7 won), control seats 22 (7 won). The three flags are bundled and sides are fixed by faction, so no single flag or faction line is significant. The job shows failed only because one game (seed 20261212, no Yin seated) looped in round 6; its pair is excluded. Follow-ups: look at that loop; Dannel landed on structure-only planets (49 structure removals in the log) and the Spinner placed on Styx or staging areas 11 times across both sides.

## Code

- Commit `cb0ecace4ede0327568d4e2f45c1c814ba9860f6` on `HEAD`: Value Yin's Styx plays and garrison Styx with Yin Spinner
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 48 on 4 threads, base seed 20261206
- Tested: [DANNEL_POINT_STAKES, SPINNER_STYX, DANNEL_STRUCTURE_LANDINGS]
- Properties: `{ai.selfplay.ab=DANNEL_POINT_STAKES,SPINNER_STYX,DANNEL_STRUCTURE_LANDINGS, ai.selfplay.factionpool=yin,letnev,sardakk,hacan,sol,xxcha,nekro,l1z1x, ai.selfplay.fracture=true, ai.selfplay.full=true, ai.selfplay.games=48, ai.selfplay.queue.id=20261206-234001-yin-styx-fixes, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-faction-usage\docs\ai\experiments, ai.selfplay.record.label=yin-styx-fixes, ai.selfplay.record.question=Do DANNEL_POINT_STAKES, SPINNER_STYX and DANNEL_STRUCTURE_LANDINGS (Dannel values the rival's lost Styx point and winning points, Yin Spinner garrisons and stages for Styx, Dannel lands on structure-only planets) gain VP and Styx holds for Yin, Fracture in every game?, ai.selfplay.seed=20261206, ai.selfplay.threads=4}`

## Results

- Endings: {LOOPED=1, VICTORY_POINTS=47}
- Average final round 5.896, leader points 10.104, table points 45.063
- Batch wall time 34317 s, 552.617 ms per tick
- Styx: in 48 games, held at end in 42 (88%), holder won 14 (33%); holders by faction: hacan 2, l1z1x 4, letnev 5, nekro 1, sardakk 5, sol 7, xxcha 2, yin 16
- Treatment minus control points: 0.000 ± 0.127 (t 0.00) over 23 complete pairs
- Treatment win share: 0.500 ± 0.063 (t 0.00) (null 0.500)
- Unfinished games (their pairs excluded): 1

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261206-234001-yin-styx-fixes` from ai-faction-usage-session, failed (exit 1)
- Waited 0 h after approval, ran 9.56 h including the build (estimate 12 h)
- Load over 115 samples: CPU 56% average, 94% max; other Maven builds in 17 samples (c:/users/willh/.codex/worktrees/fix-action-card-placement/ti4_map_generator_bot, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/agent-a28a4b17c0d378914, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/agent-a72ba89bf96493cbb, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/agent-adcbbbf290a9edc27, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-styx-recursion, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/l10n-combat, unknown)
