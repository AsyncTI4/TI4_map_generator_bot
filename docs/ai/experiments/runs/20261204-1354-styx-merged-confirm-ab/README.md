# 20261204-1354-styx-merged-confirm-ab

**Kind:** ab

**Question:** After merging the AI PR (STYX_FLEET_BY_ODDS, YIN_STYX, FACTION_AUDIT_FIXES, NORR_SUPREMACY_STRIKE on for every seat), do the four Styx flags (STYX_STAGE_BY_STRIKE, STYX_LANDING_FOLLOWUP, STYX_FORFEIT_CARGO, STYX_WALL_BREAK_PLAN) still give about 32/40 Styx takes and +0.49 points? (20 pairs, Fracture in every game, seed 9910, Styx probe on; repeats 20261202-2117 on the merged code)

**Verdict:** Kept. On the merged code (STYX_FLEET_BY_ODDS, YIN_STYX, FACTION_AUDIT_FIXES and NORR_SUPREMACY_STRIKE on for every seat) Styx is still taken in 32 of 40 games (80%), the goal. The treatment edge of 20261202-2117 did not repeat: first takes 16 vs 16, points +0.09 ± 0.21, win share 0.55. Most likely the odds-sized Styx fleet now gets control seats there too, so the four flags add little on top; they are kept since they cost nothing.

## Code

- Commit `aa74449036b022cf719b3b310ee3103de8a89cf9` on `HEAD`: Merge the AI PR branch into the Styx work
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 40 on 12 threads, base seed 9910
- Tested: [STYX_STAGE_BY_STRIKE, STYX_LANDING_FOLLOWUP, STYX_FORFEIT_CARGO, STYX_WALL_BREAK_PLAN]
- Properties: `{ai.selfplay.ab=STYX_STAGE_BY_STRIKE,STYX_LANDING_FOLLOWUP,STYX_FORFEIT_CARGO,STYX_WALL_BREAK_PLAN, ai.selfplay.fracture=true, ai.selfplay.full=true, ai.selfplay.games=40, ai.selfplay.queue.id=20261203-115647-styx-merged-confirm-ab, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-styx\docs\ai\experiments, ai.selfplay.record.label=styx-merged-confirm-ab, ai.selfplay.record.question=After merging the AI PR (STYX_FLEET_BY_ODDS, YIN_STYX, FACTION_AUDIT_FIXES, NORR_SUPREMACY_STRIKE on for every seat), do the four Styx flags (STYX_STAGE_BY_STRIKE, STYX_LANDING_FOLLOWUP, STYX_FORFEIT_CARGO, STYX_WALL_BREAK_PLAN) still give about 32/40 Styx takes and +0.49 points? (20 pairs, Fracture in every game, seed 9910, Styx probe on; repeats 20261202-2117 on the merged code), ai.selfplay.seed=9910, ai.selfplay.styxprobe=true, ai.selfplay.threads=12}`

## Results

- Endings: {VICTORY_POINTS=40}
- Average final round 5.875, leader points 10.05, table points 46.375
- Batch wall time 18348 s, 960.817 ms per tick
- Styx: in 40 games, held at end in 32 (80%), holder won 9 (28%); holders by faction: hacan 1, letnev 16, nekro 6, sardakk 5, sol 2, xxcha 2
- Treatment minus control points: 0.092 ± 0.206 (t 0.44) over 20 complete pairs
- Treatment win share: 0.550 ± 0.080 (t 0.62) (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261203-115647-styx-merged-confirm-ab` from ai-styx-session, done (exit 0)
- Waited 25.94 h after approval, ran 5.13 h including the build (estimate 5.5 h)
- Load over 62 samples: CPU 86% average, 100% max; other Maven builds in 0 samples (none)
