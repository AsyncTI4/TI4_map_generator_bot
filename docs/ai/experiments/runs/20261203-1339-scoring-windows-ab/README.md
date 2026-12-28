# 20261203-1339-scoring-windows-ab

**Kind:** ab

**Question:** Does searching joint spend-objective payments across Imperial and status scoring windows in WinRace and WinOdds make seats score more?

**Verdict:** inconclusive, leaning negative (points t -1.44, win share t -1.45); not pushed to the AI PR. The change only alters a forecast when two spend objectives are payable across two scoring windows (or a Winnu hero), which should be rare, so an effect this size is suspect; no count of changed decisions was taken. One game (slot 12, seed 20261127) looped in round 4 with nobody above 5 points; its pair is excluded and the loop is not obviously tied to the flag. Follow-up: log how often SCORING_WINDOWS changes a forecast or decision before rerunning.

**Update 2026-12-05:** the change-frequency log (20261205-0718-scoring-windows-flips) found 0 changed forecasts in 1.58 million comparisons, with games identical to this run. The difference here is seat noise, not an effect of the rule.

## Code

- Commit `9f69fb316813998200c320c0573ca3e35176456f` on `HEAD`: Gate the scoring window search behind SCORING_WINDOWS for an A/B
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 48 on 4 threads, base seed 20261121
- Tested: [SCORING_WINDOWS]
- Properties: `{ai.selfplay.ab=SCORING_WINDOWS, ai.selfplay.full=true, ai.selfplay.games=48, ai.selfplay.queue.id=20261202-234835-scoring-windows-ab, ai.selfplay.record.dir=C:/Users/willh/OneDrive/Documents/GitHub/TI4_map_generator_bot/.claude/worktrees/ai-win-forecast/docs/ai/experiments, ai.selfplay.record.label=scoring-windows-ab, ai.selfplay.record.question=Does searching joint spend-objective payments across Imperial and status scoring windows in WinRace and WinOdds make seats score more?, ai.selfplay.seed=20261121, ai.selfplay.threads=4}`

## Results

- Endings: {LOOPED=1, VICTORY_POINTS=47}
- Average final round 6.229, leader points 9.979, table points 45.542
- Batch wall time 40090 s, 599.365 ms per tick
- Styx: in 36 games, held at end in 21 (58%), holder won 6 (29%); holders by faction: hacan 3, letnev 6, nekro 2, sardakk 8, sol 1, xxcha 1
- Treatment minus control points: -0.188 ± 0.131 (t -1.44) over 23 complete pairs
- Treatment win share: 0.413 ± 0.060 (t -1.45) (null 0.500)
- Unfinished games (their pairs excluded): 1

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261202-234835-scoring-windows-ab` from ai-win-forecast-session, failed (exit 1)
- Waited 13.83 h after approval, ran 11.17 h including the build (estimate 10 h)
- Load over 134 samples: CPU 63% average, 100% max; other Maven builds in 26 samples (c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-faction-usage, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/l10n-phase0a, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/l10n-phase0b, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/l10n-phase0c, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/l10n-phase1, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/toldar-hero-fix, unknown)
