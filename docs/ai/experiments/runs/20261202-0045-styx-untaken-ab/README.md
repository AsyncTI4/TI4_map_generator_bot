# 20261202-0045-styx-untaken-ab

**Kind:** ab

**Question:** Do the seven untaken-Styx fixes (STYX_STRIKE_FIRST, LAST_ROUND_SCORING, STYX_STRIKE_FORFEIT, STYX_WEAK_WALL, STYX_WIN_POINT, STYX_MARCH_PROGRESS, STYX_REACH_FLEET) raise the Styx take rate above 27/40 toward 80% without costing points? Earlier six Styx flags on for every seat. (20 pairs, Fracture in every game, seed 9910, Styx probe on; rerun after the lastRoundChance recursion fix)

**Verdict:** Inconclusive. Styx taken in 25 of 40 games (27/40 in the six-flag run, but there control seats had the six flags off; here every seat had them). First takes: treatment 14, control 11. Points -0.10 ± 0.20, win share 0.53, both noise. The seven flags stay on for now; next step is a diagnosis of the 15 untaken games.

## Code

- Commit `4261ef8834fe96d177c684ceae70b3abc4066361` on `HEAD`: Stop lastRoundChance from re-entering itself through win odds
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 40 on 12 threads, base seed 9910
- Tested: [STYX_STRIKE_FIRST, LAST_ROUND_SCORING, STYX_STRIKE_FORFEIT, STYX_WEAK_WALL, STYX_WIN_POINT, STYX_MARCH_PROGRESS, STYX_REACH_FLEET]
- Properties: `{ai.selfplay.ab=STYX_STRIKE_FIRST,LAST_ROUND_SCORING,STYX_STRIKE_FORFEIT,STYX_WEAK_WALL,STYX_WIN_POINT,STYX_MARCH_PROGRESS,STYX_REACH_FLEET, ai.selfplay.fracture=true, ai.selfplay.full=true, ai.selfplay.games=40, ai.selfplay.queue.id=20261202-004419-styx-untaken-ab, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-styx\docs\ai\experiments, ai.selfplay.record.label=styx-untaken-ab, ai.selfplay.record.question=Do the seven untaken-Styx fixes (STYX_STRIKE_FIRST, LAST_ROUND_SCORING, STYX_STRIKE_FORFEIT, STYX_WEAK_WALL, STYX_WIN_POINT, STYX_MARCH_PROGRESS, STYX_REACH_FLEET) raise the Styx take rate above 27/40 toward 80% without costing points? Earlier six Styx flags on for every seat. (20 pairs, Fracture in every game, seed 9910, Styx probe on; rerun after the lastRoundChance recursion fix), ai.selfplay.seed=9910, ai.selfplay.styxprobe=true, ai.selfplay.threads=12}`

## Results

- Endings: {VICTORY_POINTS=40}
- Average final round 5.9, leader points 10.175, table points 45.95
- Batch wall time 15621 s, 832.636 ms per tick
- Treatment minus control points: -0.100 ± 0.205 (t -0.49) over 20 complete pairs
- Treatment win share: 0.525 ± 0.085 (t 0.29) (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261202-004419-styx-untaken-ab` from ai-styx-session, done (exit 0)
- Waited 0 h after approval, ran 4.37 h including the build (estimate 5 h)
- Load over 53 samples: CPU 92% average, 100% max; other Maven builds in 2 samples (c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-turn-ranking)
