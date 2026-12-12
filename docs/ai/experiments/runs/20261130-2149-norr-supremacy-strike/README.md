# 20261130-2149-norr-supremacy-strike

**Kind:** ab

**Question:** Does counting N'orr Supremacy rewards (a unit upgrade or command token per combat won) in the strike value make Sardakk score more?

**Verdict:** Kept. Table +0.04 ± 0.16 VP (t 0.22), win share 0.54: neutral overall. Sardakk, the only seat the flag acts on, gained +0.83 ± 0.46 (t 1.79) and won 5 games to 2. Nekro lost -1.00 ± 0.28 (t -3.54): it was on the same side as Sardakk in all 48 games and has no N'orr Supremacy, so that loss is what the treated Sardakk did to it, not Nekro's own flag. L1Z1X +0.88 (t 1.97) was also on Sardakk's side in every game, so its gain is likewise a side effect.

## Code

- Commit `25c81f22a1bc898db79b4979ba10fa5330e2474b` on `HEAD`: Count N'orr Supremacy rewards in the strike value
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 48 on 4 threads, base seed 20261121
- Tested: [NORR_SUPREMACY_STRIKE]
- Properties: `{ai.selfplay.ab=NORR_SUPREMACY_STRIKE, ai.selfplay.factionpool=sardakk,letnev,l1z1x,sol,nekro,hacan, ai.selfplay.full=true, ai.selfplay.games=48, ai.selfplay.queue.id=20261130-161532-norr-supremacy-strike, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-faction-usage\docs\ai\experiments, ai.selfplay.record.label=norr-supremacy-strike, ai.selfplay.record.question=Does counting N'orr Supremacy rewards (a unit upgrade or command token per combat won) in the strike value make Sardakk score more?, ai.selfplay.seed=20261121, ai.selfplay.threads=4}`

## Results

- Endings: {VICTORY_POINTS=48}
- Average final round 6.125, leader points 10.146, table points 46.188
- Batch wall time 36819 s, 549.94 ms per tick
- Styx: in 21 games, held at end in 8 (38%), holder won 3 (38%); holders by faction: hacan 2, l1z1x 2, letnev 3, sol 1
- Treatment minus control points: 0.035 ± 0.161 (t 0.22) over 24 complete pairs
- Treatment win share: 0.542 ± 0.067 (t 0.62) (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261130-161532-norr-supremacy-strike` from ai-faction-usage-session, done (exit 0)
- Waited 5.54 h after approval, ran 10.26 h including the build (estimate 10 h)
- Load over 124 samples: CPU 59% average, 79% max; other Maven builds in 3 samples (c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-faction-usage)
