# 20261202-2117-styx-stage-strike-ab

**Kind:** ab

**Question:** Do the four Styx fixes (STYX_STAGE_BY_STRIKE, STYX_LANDING_FOLLOWUP, STYX_FORFEIT_CARGO, STYX_WALL_BREAK_PLAN) raise the Styx take rate above 25/40 toward 80% without costing points? Earlier 13 Styx flags and the neutral Assault Cannon fix on for every seat. (20 pairs, Fracture in every game, seed 9910, Styx probe on)

**Verdict:** Kept. Styx taken in 32 of 40 games (80%, up from 25/40 with the same seed and setup); first takes treatment 19, control 13. Points +0.49 ± 0.15 (t 3.3) and win share 0.70 ± 0.07 (t 3.0) for the four flags, the first clearly positive Styx A/B. The neutral Assault Cannon/bombardment fix was on for every seat, so part of the rise over 25/40 is that fix.

## Code

- Commit `e1117cffcfd58cb6d6548adbad62bb33b938c6f2` on `HEAD`: Rewrap the header comment in StyxWallBreakPlanTest
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 40 on 12 threads, base seed 9910
- Tested: [STYX_STAGE_BY_STRIKE, STYX_LANDING_FOLLOWUP, STYX_FORFEIT_CARGO, STYX_WALL_BREAK_PLAN]
- Properties: `{ai.selfplay.ab=STYX_STAGE_BY_STRIKE,STYX_LANDING_FOLLOWUP,STYX_FORFEIT_CARGO,STYX_WALL_BREAK_PLAN, ai.selfplay.fracture=true, ai.selfplay.full=true, ai.selfplay.games=40, ai.selfplay.queue.id=20261202-211557-styx-stage-strike-ab, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-styx\docs\ai\experiments, ai.selfplay.record.label=styx-stage-strike-ab, ai.selfplay.record.question=Do the four Styx fixes (STYX_STAGE_BY_STRIKE, STYX_LANDING_FOLLOWUP, STYX_FORFEIT_CARGO, STYX_WALL_BREAK_PLAN) raise the Styx take rate above 25/40 toward 80% without costing points? Earlier 13 Styx flags and the neutral Assault Cannon fix on for every seat. (20 pairs, Fracture in every game, seed 9910, Styx probe on), ai.selfplay.seed=9910, ai.selfplay.styxprobe=true, ai.selfplay.threads=12}`

## Results

- Endings: {VICTORY_POINTS=40}
- Average final round 5.675, leader points 10.2, table points 45.525
- Batch wall time 18545 s, 917.216 ms per tick
- Treatment minus control points: 0.492 ± 0.151 (t 3.26) over 20 complete pairs
- Treatment win share: 0.700 ± 0.067 (t 2.99) (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261202-211557-styx-stage-strike-ab` from ai-styx-session, done (exit 0)
- Waited 0 h after approval, ran 5.18 h including the build (estimate 5 h)
- Load over 63 samples: CPU 88% average, 100% max; other Maven builds in 18 samples (c:/users/willh/appdata/local/packages/openai.codex_2p2nqsd0c76g0/ac/#!sandbox.{7fdec186-855f-43c3-86db-a67f0d57a5bc}/temp/ti4-ai-review-8d3f1ca078ac45079022ce4756b8f5a2, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-endgame-smooth, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-faction-usage, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-win-forecast, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/codex-ai-secondary, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/wf_fed9df5e-c8d-1, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/wf_fed9df5e-c8d-2)
