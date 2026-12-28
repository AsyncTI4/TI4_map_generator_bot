# 20261130-0215-faction-audit-fixes

**Kind:** ab

**Question:** Do the post-audit faction changes (L1Z1X/Jol-Nar rules, Harrow incl. odds, Assimilate targets, Hylarim, Winnu/Yin heroes, note sales, Cybernetic Enhancements, Sol/Sardakk breakthrough values) make those factions score more?

**Verdict:** Kept. +0.32 ± 0.20 VP (t 1.63), wins 29/19: positive but short of significance. Jol-Nar +1.06 (t 2.41) is the clearest gain; Sardakk -0.72 (t -1.35) is the one to watch (selling Tekklar Legion and the N'orr Supremacy value are its only changes).

## Code

- Commit `80c32a0a82c65d7a8811d7d813bb8e362d92ae97` on `HEAD`: Merge branch 'claude/ai-l1z1x-undefended-structures-fix' into claude/ai-faction-usage
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 48 on 4 threads, base seed 20261121
- Tested: [FACTION_AUDIT_FIXES]
- Properties: `{ai.selfplay.ab=FACTION_AUDIT_FIXES, ai.selfplay.factionpool=l1z1x,jolnar,winnu,yin,letnev,sardakk,sol,nekro, ai.selfplay.full=true, ai.selfplay.games=48, ai.selfplay.queue.id=20261129-204527-faction-audit-fixes, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-faction-usage\docs\ai\experiments, ai.selfplay.record.label=faction-audit-fixes, ai.selfplay.record.question=Do the post-audit faction changes (L1Z1X/Jol-Nar rules, Harrow incl. odds, Assimilate targets, Hylarim, Winnu/Yin heroes, note sales, Cybernetic Enhancements, Sol/Sardakk breakthrough values) make those factions score more?, ai.selfplay.seed=20261121, ai.selfplay.threads=4}`

## Results

- Endings: {VICTORY_POINTS=48}
- Average final round 5.938, leader points 10.083, table points 43.917
- Batch wall time 27499 s, 464.98 ms per tick
- Treatment minus control points: 0.319 ± 0.196 (t 1.63) over 24 complete pairs
- Treatment win share: 0.604 ± 0.074 (t 1.42) (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261129-204527-faction-audit-fixes` from ai-faction-usage-session, done (exit 0)
- Waited 5.48 h after approval, ran 7.67 h including the build (estimate 10 h)
- Load over 92 samples: CPU 59% average, 100% max; other Maven builds in 5 samples (c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-agenda, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-styx, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/styx-replay)
