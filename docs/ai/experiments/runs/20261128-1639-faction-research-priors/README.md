# 20261128-1639-faction-research-priors

**Kind:** ab

**Question:** Do the research tables from human games for Nekro, L1Z1X, Naalu, Jol-Nar, Yin and Winnu change how those factions score? (rerun after merging the latest AI PR, 11-28)

**Verdict:** kept. Table neutral (-0.10 ± 0.17). Per faction Yin, Winnu +0.38, Nekro +0.21, Jol-Nar 0, L1Z1X -0.67, Naalu -0.88 (t -2.21, only line past 2 of six). Watch Naalu.

## Code

- Commit `d7d07b0c6a425b0eb02c0aacdfa74f83d8037ff9` on `HEAD`: Merge branch 'claude/ai-player-nekro-72bbce' of https://github.com/AsyncTI4/TI4_map_generator_bot into claude/ai-faction-usage
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 48 on 4 threads, base seed 20261121
- Tested: [FACTION_RESEARCH_PRIORS]
- Properties: `{ai.selfplay.ab=FACTION_RESEARCH_PRIORS, ai.selfplay.factionpool=nekro,l1z1x,naalu,jolnar,yin,winnu, ai.selfplay.full=true, ai.selfplay.games=48, ai.selfplay.queue.id=20261128-134517-faction-research-priors, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-faction-usage\docs\ai\experiments, ai.selfplay.record.label=faction-research-priors, ai.selfplay.record.question=Do the research tables from human games for Nekro, L1Z1X, Naalu, Jol-Nar, Yin and Winnu change how those factions score? (rerun after merging the latest AI PR, 11-28), ai.selfplay.seed=20261121, ai.selfplay.threads=4}`

## Results

- Endings: {VICTORY_POINTS=48}
- Average final round 5.979, leader points 10.083, table points 45.563
- Batch wall time 30074 s, 508.864 ms per tick
- Treatment minus control points: -0.104 ± 0.167 (t -0.63) over 24 complete pairs
- Treatment win share: 0.521 ± 0.064 (t 0.33) (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261128-134517-faction-research-priors` from ai-faction-usage-session, done (exit 0)
- Waited 2.88 h after approval, ran 8.38 h including the build (estimate 19 h)
- Load over 101 samples: CPU 58% average, 76% max; other Maven builds in 0 samples (none)
