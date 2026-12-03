# 20261202-1026-capacity-use

**Kind:** ab

**Question:** Does CAPACITY_USE (every ship's capacity in transport, pickup, combat guarding, production and research; Sol carrier/Genesis/Bellum Gloriosum) make capacity-heavy factions score more?

**Verdict:** Inconclusive; kept on for now, L1Z1X to check. Table -0.14 ± 0.15 VP (t -0.94), win share 0.50. Sol +0.83 ± 0.37 (t 2.24, wins 7/1) and L1Z1X -1.17 ± 0.57 (t -2.04, wins 1/3). The seat split always put Sol, Naalu, Nekro and Sardakk on one side and L1Z1X, Letnev, Hacan and Jol-Nar on the other, so a treated Sol always faced a control L1Z1X: the two lines may be one effect. Muaat, Saar, Arborec and Titans could not be seated (no AI support), so war sun factions, the Floating Factory and Titans cruisers were not tested; an earlier submission with them failed at setup (20261202-100929).

## Code

- Commit `ae0da43ed3912f5249983cbe4e206f9c4b8241ff` on `HEAD`: Keep one transport per claimable system when CAPACITY_USE sizes expansion carriers by room
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 48 on 4 threads, base seed 20261121
- Tested: [CAPACITY_USE]
- Properties: `{ai.selfplay.ab=CAPACITY_USE, ai.selfplay.factionpool=sol,l1z1x,naalu,letnev,nekro,hacan,sardakk,jolnar, ai.selfplay.full=true, ai.selfplay.games=48, ai.selfplay.queue.id=20261202-102455-capacity-use, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-faction-usage\docs\ai\experiments, ai.selfplay.record.label=capacity-use, ai.selfplay.record.question=Does CAPACITY_USE (every ship's capacity in transport, pickup, combat guarding, production and research; Sol carrier/Genesis/Bellum Gloriosum) make capacity-heavy factions score more?, ai.selfplay.seed=20261121, ai.selfplay.threads=4}`

## Results

- Endings: {VICTORY_POINTS=48}
- Average final round 5.854, leader points 10.063, table points 44.958
- Batch wall time 38287 s, 604.088 ms per tick
- Styx: in 39 games, held at end in 24 (62%), holder won 5 (21%); holders by faction: jolnar 1, l1z1x 5, letnev 7, nekro 2, sardakk 1, sol 8
- Treatment minus control points: -0.139 ± 0.147 (t -0.94) over 24 complete pairs
- Treatment win share: 0.500 ± 0.060 (t 0.00) (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261202-102455-capacity-use` from ai-faction-usage-session, done (exit 0)
- Waited 0 h after approval, ran 10.67 h including the build (estimate 10 h)
- Load over 128 samples: CPU 59% average, 85% max; other Maven builds in 23 samples (c:/users/willh/appdata/local/temp/claude/fa2baf9ae77ecee5/17671daa-1038-4d4a-bc8b-bbf69e3a08da/scratchpad/wt9922, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/ai-styx, c:/users/willh/onedrive/documents/github/ti4_map_generator_bot/.claude/worktrees/styx-rp2-aiab9921a)
