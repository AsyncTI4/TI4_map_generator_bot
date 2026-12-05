# 20261201-0805-styx-bundle-ab

**Kind:** ab

**Question:** Do the six Styx fixes together (LAST_ROUND_FUTURE, RIFT_PARKING_COST, STYX_LANDING_CARGO, STYX_FIGHT_THROUGH, PIRATE_OWN_ROUTE, SHIP_PASSAGE) raise the Styx take rate above 20/40 without costing points? (20 pairs, Fracture in every game, seed 9910, Styx probe on)

**Verdict:** take rate up, points neutral (-0.02 ± 0.16 VP, t -0.10; win share 0.58 ± 0.08), all six flags kept. Styx was taken in 27 of 40 games (68%), against 20/40 in 20261129-1757-styx-march-value-ab and 14/40 in 20261129-1244-styx-take-ab-long on the same seeds. Flag-on seats made 15 of the first takes, flag-off seats 12. Still short of the 80% goal. Follow-ups: the walled seat-turns in the 13 untaken games (feasibility 0 in 142 of 348 first turns), and why Letnev makes 18 of 27 takes.

## Code

- Commit `a6c9f74dc0a0e4dd7d5341cc7c670684aaf0a103` on `HEAD`: Count departed units once in the Styx breach march and joiners
- Uncommitted changes: none

## Setup

- Harness: `AiSelfPlayTest#sixAiSeatsPlayFullGames`
- Games: 40 on 12 threads, base seed 9910
- Tested: [LAST_ROUND_FUTURE, RIFT_PARKING_COST, STYX_LANDING_CARGO, STYX_FIGHT_THROUGH, PIRATE_OWN_ROUTE, SHIP_PASSAGE]
- Properties: `{ai.selfplay.ab=LAST_ROUND_FUTURE,RIFT_PARKING_COST,STYX_LANDING_CARGO,STYX_FIGHT_THROUGH,PIRATE_OWN_ROUTE,SHIP_PASSAGE, ai.selfplay.fracture=true, ai.selfplay.full=true, ai.selfplay.games=40, ai.selfplay.queue.id=20261130-205046-styx-bundle-ab, ai.selfplay.record.dir=C:\Users\willh\OneDrive\Documents\GitHub\TI4_map_generator_bot\.claude\worktrees\ai-styx\docs\ai\experiments, ai.selfplay.record.label=styx-bundle-ab, ai.selfplay.record.question=Do the six Styx fixes together (LAST_ROUND_FUTURE, RIFT_PARKING_COST, STYX_LANDING_CARGO, STYX_FIGHT_THROUGH, PIRATE_OWN_ROUTE, SHIP_PASSAGE) raise the Styx take rate above 20/40 without costing points? (20 pairs, Fracture in every game, seed 9910, Styx probe on), ai.selfplay.seed=9910, ai.selfplay.styxprobe=true, ai.selfplay.threads=12}`

## Results

- Endings: {VICTORY_POINTS=40}
- Average final round 5.7, leader points 10.05, table points 45.45
- Batch wall time 14510 s, 742.882 ms per tick
- Treatment minus control points: -0.017 ± 0.161 (t -0.10) over 20 complete pairs
- Treatment win share: 0.575 ± 0.075 (t 1.00) (null 0.500)
- Unfinished games (their pairs excluded): 0

The rows are in `games.csv`; the console output is in `console.log.gz`.

## Queue

- Job `20261130-205046-styx-bundle-ab` from ai-styx-session, done (exit 0)
- Waited 11.21 h after approval, ran 4.06 h including the build (estimate 5 h)
- Load over 49 samples: CPU 86% average, 99% max; other Maven builds in 0 samples (none)

## Styx takes

- First takes by faction: Letnev 18 (9 flag on, 9 flag off), Sardakk 4, Nekro 3, Sol 1, Hacan 1. Xxcha never took Styx.
- Takes came in rounds 3 to 6, mostly rounds 4 and 5.

## Fight-through and lanes (Styx probe)

- Of 911 first action turns in rounds 2+ with Styx unheld, 145 listed fight-through targets (the seat was walled).
- First-turn top plans on the Fracture lanes (frac2/3/5/6): ATTACK 20, STAGE 23, POSITION 10. Over all probes: ATTACK@frac2 43, ATTACK@frac6 32.
- In the 13 untaken games the walls persist: feasibility 0 in 142 of 348 first turns (41%), march built (ok) in 154.

## Points by faction (treatment minus control)

Sol +0.60, Sardakk +0.25, Hacan +0.25, Nekro -0.05, Letnev -0.25, Xxcha -0.90. Noise at 20 pairs is about ±0.5 per faction.
