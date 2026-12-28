# AI players and faction components: what each faction uses, and what to improve

A running record of how the AI uses each faction's own components (abilities, leaders, faction techs, units,
promissory notes, breakthroughs). Every batch adds a dated section; the review notes record the developer's
verdicts so later batches can check them.

## How it is measured

`FactionComponentTracker` (test code, `src/test/java/ti4/ai/runtime`) runs in every self-play game. Per seat it
lists the faction's components and counts:

* **offers**: bot buttons whose id or label names the component (heuristic; generic info-panel buttons such as
  `naaluCommander` count too),
* **AI presses** and **AI reasons** naming it,
* **state uses**: changes only a use explains (leader exhausted/purged, tech exhausted, a note in another seat's
  hand or play area, a flagship or mech placed).

A component counts as **used** when the AI pressed a button for it or a state use happened. Passive abilities
(Telepathic, Unrelenting, Armada, Versatile, Arbiters, Blood Ties, Reclamation) and abilities resolved through
another card (Peace Accords, Propagation) show 0 even when they work: check them in the game log instead. For
faction techs a press is the research.

Run a batch over all nine factions (each faction sits in 8 of 12 games):

```
mvn -o test -Dspotless.skip=true -Dtest='AiSelfPlayTest#sixAiSeatsPlayFullGames' -Dai.selfplay.full=true \
  -Dai.selfplay.games=12 -Dai.selfplay.threads=8 \
  -Dai.selfplay.factionpool=nekro,sardakk,hacan,letnev,sol,xxcha,naalu,winnu,yin \
  -Dsurefire.failIfNoSpecifiedTests=false
```

The log has a `FACTION COMPONENTS` block (`FACTIONCOMP` lines) and one `FACTIONUSE <game> ...` line per event.

## Batch 1 (2026-11-16, AI PR head 558a023148)

12 games, all ended on victory points, no stalls. Leader 10.2 VP, table total 44.7, final round 5.8 on average.

| Faction | Avg VP | Wins (ties count) |
| --- | --- | --- |
| Sol | 8.6 | 3 |
| Sardakk | 8.1 | 2 |
| Letnev | 8.0 | 2 |
| Winnu (WIP) | 8.0 | 1 |
| Hacan | 7.8 | 2 |
| Nekro | 7.3 | 1 |
| Naalu (WIP) | 7.3 | 1 |
| Yin (WIP) | 6.5 | 0 |
| Xxcha | 5.5 | 0 |

### Used well

* Agents: Hacan, Letnev, Nekro, Winnu, Xxcha 8/8 and every round; Naalu Z'eu and Sardakk T'ro 8/8.
* Heroes: Hacan, Nekro, Naalu, Winnu 7/8, in rounds 3 to 4.
* Every faction built its mech (Hacan 7/8).
* Sol Military Support given 30 times, Advanced Carrier II and Non-Euclidean Shielding researched 8/8.
* Acquiescence and Greyfire Mutagen given in 7/8; Sardakk commander and N'orr Supremacy 6/8.

### Gaps

| Component | Batch 1 | Note |
| --- | --- | --- |
| Xxcha hero Xxekir Grom (TE) | ready 7, played 0 | |
| Sardakk hero Sh'val | ready 8, played 0 | |
| Sol hero Jace X | 2/8, round 5.5 | |
| Yin hero Dannel | 3/8 | |
| Letnev hero Darktalon Treilla | 4/8, round 4.8 | |
| Yin agent Brother Milor | 3/8, round 5.3 | combat buttons offered often |
| Sol agent Evelyn | 4/8, round 4.3 | |
| Yin Devotion | 1/8 | offered in 6 |
| Sol Orbital Drop | 0 presses | 3 reasons |
| Xxcha Quash / Letnev Munitions Reserves | 1/8 / 2/8 | |
| Faction techs never researched | L4 Disruptors, Neuroglaive, Hybrid Crystal Fighter II, Hegemonic Trade Policy, Lazax Gate Folding, Instinct Training, Nullification Field, Yin Spinner Omega, Quantum Datahub Node | Spec Ops II and Impulse Core 1/8, Exotrireme II and Valkyrie Particle Weave 3/8 |
| Notes never or rarely given | Political Favor 0/8, Antivirus 0/8, War Funding 1/8 | Gift of Prescience 0/8 is intended (1 VP minimum) |
| Breakthroughs | Mindsieve 1/8, Imperator 1/8 | |
| Flagships | Sardakk 1/8, Naalu and Letnev about half | |

### Review notes (developer, 2026-11-16)

* **Passive abilities**: check in the game logs whether they were used correctly.
* **Xxcha hero**: fix it never being played.
* **Yin hero Dannel**: use it every game. The usual play takes Styx: drop 1 infantry there with 3 infantry ready, and
  indoctrinate one of the neutral infantry into a mech. The other 2 infantry go to planets that score a point, block a
  point, or to neutral Fracture planets that still have a relic. With Imperial or Overrule it can take Mecatol Rex the
  same way (1 infantry, indoctrinate into a mech), and it can do both Styx and Mecatol. With Fleet Logistics it can
  score Imperial right after taking Mecatol, which is better still.
* **Sol hero Jace X**: use it whenever Sol needs it to score a public or status-phase secret (higher desperation).
  Otherwise use it at least to take Styx or Mecatol Rex (move everything in range, pick up the token with the hero,
  activate Styx or Mecatol); Mecatol mostly matters for Imperial. If someone else is about to win, move on that
  player's home system instead (pick up the token, strike), or take Mecatol from the Imperial holder when that sets
  them up to win and Sol can get there in time (hero, then Fleet Logistics).
* **Letnev hero Darktalon Treilla**: if someone looks likely to win this round and the hero is unused, play it as a
  stall.
* **Sardakk hero Sh'val**: it loses the cost of the ships, but play it when desperation is high: take Mecatol from a
  leader with Imperial, take Styx (especially if its holder will win), take planets for publics or secrets it would not
  otherwise score, take the home of a player who might win. The planner should consider a "with my hero" alternative
  for each tactical action that costs more but skips the space combat (only the ground combat must be won).

### Passive and indirect abilities (audit of the batch 1 log, 2026-11-16)

| Ability | Engine | In the games | AI |
| --- | --- | --- | --- |
| Naalu Telepathic | zero token gives initiative 0 | turn order not in the log | `InitiativeRace` ignores initiative for the zero holder |
| Sardakk Unrelenting | +1 on every combat roll | 7 of 7 Sardakk combat rolls list it; none on space cannon (correct) | combat odds include always-on modifiers |
| Letnev Armada | fleet supply +2 | no fleet-supply violations | `FleetLimit` counts it |
| Sol Versatile | 3 command tokens in the status phase | per-seat counts not in the log | `CommandTokenPolicy` counts it |
| Hacan Guild Ships | trades with non-neighbours | 119 of 180 transactions involve Hacan | `TradeLegality` allows it |
| Hacan Masters of Trade | **no engine code**: the Trade "Spend A Strategy Token" button spends a token | the AI uses the free replenish button instead | correct; only humans are affected |
| Hacan Arbiters | action cards tradable | **0 action-card trades in 12 games** | the card-sale proposer ran 571 to 930 times a game and never made a deal |
| Winnu Blood Ties | no custodians payment | Mecatol taken without paying | custodians cost 0 |
| Winnu Reclamation | PDS and space dock placed on Mecatol | message not in the log | `Reclamation.captureBonus` |
| Xxcha Peace Accords | Diplomacy claims a neighbouring planet | 22 claims | `PeaceAccords` |
| Nekro Propagation / Singularity | tokens instead of tech; steals tech on kills | 21 Technology follows with tokens, 36 tech steals | handled |

Open issues: the AI never trades action cards (Arbiters, `ai/trade/CardSales.java`); the engine ignores Masters of
Trade on the "Spend A Strategy Token" button (`ButtonHelperSCs.followTrade`); Peace Accords buttons show the source
planet's owner emoji (`ButtonHelperAbilities` around line 2595). The tracker should count AI reasons as use so these
abilities stop reading 0/8.

### Changes after batch 1 (2026-11-16)

* **Xxcha Xxekir Grom (TE)** had no rule. `XxekirGromRules` plays it before passing, or earlier when the 4 planets it
  readies are worth 4 TG or more; it places mechs (PDS first when a structure objective is near) on the exhausted
  planets worth most to ready.
* **Yin Dannel**: `DannelPlan` now values Styx's point and an unclaimed relic on every Fracture planet, counts neutral
  defenders, plans an Indoctrination conversion (mech when one is in reinforcements) on its point landings, and makes
  Mecatol Rex worth a point with Imperial or Overrule (more with Fleet Logistics). Keeping the hero costs a quarter
  point, and nothing when a landing takes a point.
* **Sol Jace X** plays whenever the freed tokens bring a point (objectives, custodians or Imperial on Mecatol, Styx,
  or denying a winning rival), not only in the final round.
* **Letnev Darktalon Treilla** is played before passing as a stall while a rival can win this round.
* **Sardakk Sh'val**: before each tactical action the planner ranks the plans again with the space combat skipped
  (`SkippedSpaceCombat`: only the ground combat counts, every ship in the system is lost). The hero plan is taken
  when it is worth a point after those ships and beats the plan without the hero by half a point.

## Batch 2 (2026-11-17, hero changes, not yet committed)

8 games with Sardakk, Xxcha, Yin, Sol, Letnev and Naalu at every table. All ended on victory points, no stalls. Leader
10.0 VP, table total 45.4, final round 6.1 on average. Wins: Yin 4, Letnev, Naalu, Sardakk and Sol 1 each, Xxcha 0.

| Hero | Batch 1 | Batch 2 | Note |
| --- | --- | --- | --- |
| Xxcha Xxekir Grom (TE) | 0 of 7 ready | 7/8, round 4.7 | mostly before passing in round 5 |
| Yin Dannel | 3/8 | 6/8, round 4.5 | landed on Styx in 2 games; Indoctrination on a hero landing rarely seen |
| Sol Jace X | 2/8, round 5.5 | 3/8, round 5.0 | offered in only 4 games |
| Letnev Darktalon Treilla | 4/8, round 4.8 | 5/8, round 5.4 | 1 played as the new stall |
| Sardakk Sh'val | 0/8 | 3/8, round 6.0 | all 3 through the skip-the-space-combat plan |
| Naalu The Oracle | 7/8 | 8/8, round 3.8 | unchanged, control |

Still open: Yin is not yet "every game" (2 games without it); Styx was the target in only 2 of 6 plays. Sol is
offered the hero in only half its games. Sardakk plays it late (rounds 5 to 7). Xxcha is still the weakest faction.

### Review notes on batch 2 (developer, 2026-11-17)

* **Xxcha Xxekir Grom**: treat it like Diplomacy. It readies planets to spend, so playing it just before passing is
  wasted unless those planets pay for a public objective. Changed: before passing only when the readied planets unlock
  a spend objective; mid-round when they unlock one, or when spending is still ahead and they are worth 4 TG or more.
* **Peace Accords** buttons showed the emoji of the Xxcha planet they started from; they now show the target planet's
  owner (neutral when unowned).

## Batch 3 (2026-11-20, AI PR head ef0b816624, 4 games)

Same six factions. All ended on victory points, no stalls. Leader 10.0 VP, table total 44.8, final round 5.5. Wins:
Naalu, Sol, Xxcha and Yin 1 each.

Xxekir Grom with the Diplomacy-style timing: played in 1 of 4 games (round 5, mid-round, "ready planets worth 4 for
its next actions"), down from 7/8. It was never played before passing, so no game had 4 exhausted planets that
unlocked a spend objective. Other heroes: Naalu 4/4, Yin 3/4, Letnev 3/4, Sol 2/4, Sardakk 1/4.

### Review notes on batch 3 (developer, 2026-11-20) and changes

Xxcha should plan around its spending: Archon's Gift spends the higher of a planet's resources or influence, and the
agent and hero ready planets. Spend everything on Leadership (keeping what a Technology follow needs), then ready the
planets to build; spend on the Technology primary so there is time to ready for a later build or objective; follow
Construction for docks (two at home, forward docks) so there are bigger builds and more spends to ready.

Changed:
* `ExpectedReadying` counts Ggrocuto Rinn (1 planet) and Xxekir Grom (4) next to Diplomacy (2) while the seat has not
  passed. Reserves for spend objectives, custodians and builds are kept only from what will be ready again, so the
  Leadership purchase and every reserved payment spend planets the seat will ready (Technology follow kept unspent).
* A second Technology research paid with planets that come back counts as cheap, like idle trade goods.
* Space docks: dock sites, the second home dock and "rich" planets use the pooled value (Archon's Gift counts
  influence), and the round's spending counts the readied planets again, so Xxcha wants a second home dock sooner.

Not changed: forward docks still go one per system planet; whether Xxcha follows Construction more is not yet
measured (the self-play log has no per-seat dock count).

## Batch 4 (2026-11-20, ef0b816624 + uncommitted spending changes, 4 games)

Same six factions as batch 3 (Sardakk, Xxcha, Yin, Sol, Letnev, Naalu), after the Xxcha spending changes.

* Leader 10.0 VP, table total 44.8, average final round 6.0 (batch 3: 10.0 / 44.8 / 5.5). All 4 games ended on points.
* Wins: Yin 2, Xxcha 1, Naalu 1 (batch 3: Naalu, Sol, Xxcha, Yin 1 each).
* Xxekir Grom: played in 2 of 4 (batch 3: 1), both in round 5 "to ready the planets it spends on a public objective";
  it was offered in 3 games.
* Ggrocuto Rinn: 22 uses over 4 games, every round 1 to 4 in all games (batch 3: 19 uses).
* Other heroes: Letnev 4/4, Naalu 4/4, Yin 3/4, Sol 2/4 (offered in 2), Sardakk 1/4 (round 6).
* Not measured: Leadership tokens bought and Construction follows per seat; the log has no per-seat count for either.
  Four games is too few to tell a win-rate change from noise.

### Batch 4 correction (found 2026-11-20)

Ggrocuto Rinn never readied a planet in batches 1 to 4: the engine posts its planet buttons with Xxcha's owner prefix
and `XxchaAgentRules` only matched unowned buttons, so each "use" exhausted the agent and readied nothing. The tracker
counted the exhaust as a use. Peace Accords, Orbital Drop and Mindsieve were in fact used; the tracker missed their
camelCase button ids. Both are fixed, and the tracker now prints a follow-through count for the agent.

## Batch 5 (2026-11-21, 4b2988f8f6 + agent, tracker, Quash, Munitions Reserves fixes, 4 games)

Same six factions. First batch with the new SPENDING counts (averages per game).

* Leader 10.5 VP, table total 44.8, average final round 6.5. All 4 games ended on points.
* Wins: Sol 2, Letnev 2. Average VP: Sol 8.75, Letnev 8.5, Naalu 8.25, Yin 7.75, Sardakk 6.75, Xxcha 4.75
  (Xxcha 6.75 in batches 3 and 4, 7.0 in batch 2). Xxcha finished last or second to last in every game.
* Ggrocuto Rinn: 24 of 24 uses readied a planet (6 per game); 5 per game of those planets were spent again the same
  round.
* Xxcha Leadership: 5 secondaries per game buying 11.5 tokens for 28 influence (35 pooled), against 2.5 to 3.5
  secondaries and 6.5 to 8 tokens for every other faction.
* Xxcha Construction: 2.3 follows per game (others 0.5 to 1.5); docks 0.3 home and 1.5 forward per game.
* Xxekir Grom: never played (unlocked in 3 games, offered in 2).
* Now visible: Peace Accords 11 presses in 4/4 games, Orbital Drop 4/4, Munitions Reserves 2/4 (0/4 before the fix),
  Quash 1/4.

## A/B: XXCHA_READYING_SPEND (2026-11-22, 48 games, 24 pairs, base seed 20261121)

Same six factions, paired seating. Both arms have the hero rework (XxekirGromPlan), the partial build reserve, the
approved strategy values (Instinct Training 2.0, Nullification Field 2.5, Mindsieve priority, Sh'val keep
max(0, 4 - round)) and the Political Secret / Quash fixes. The flag gates only the readying spend planning
(leader readies in ExpectedReadying, the readied branch in ScoringReserve, the Technology-follow keep in
TokenPurchase, readiedAgainCovers, and pooled dock values in StructurePolicy).

* Leader 10.1 VP, table total 45.4, average final round 6.2. All 48 games ended on points.
* Table: treatment minus control -0.35 +- 0.18 VP (t -1.93); treatment win share 0.46.
* Xxcha: +0.38 +- 0.52 VP (t 0.72), win share 0.21 as treatment vs 0.29 as control. Not significant.
* Other factions as treatment: Letnev -0.88 (t -2.18), Sardakk -0.88 (t -1.63), Sol -0.63, Yin -0.42, Naalu +0.29.
  The parts that reach every faction (Technology-follow keep, Diplomacy readied branch) look harmful.
* Wins over both arms: Sol 12, Xxcha 12, Yin 7, Letnev 6, Naalu 6, Sardakk 4. Average VP: Letnev 7.90, Xxcha 7.85,
  Sol 7.77, Yin 7.50, Naalu 7.48, Sardakk 6.94 (Xxcha 4.75 in batch 5, before the hero rework).
* Xxekir Grom played in 36/48 games (first use round 4.6); Sh'val 23/48 (round 4.7); Mindsieve used in 48/48;
  Instinct Training researched once, Nullification Field never.
* The flag was then split into `TECH_FOLLOW_KEEP`, `DIPLOMACY_READIED_PLANNING` and `XXCHA_LEADER_READIES` for one-at-a-time A/B tests.

## A/B: TECH_FOLLOW_KEEP (2026-11-23, 48 games, 24 pairs, base seed 20261121)

Leadership purchases keep the 4-resource Technology follow payable (every faction). Other two split flags on.

* Leader 10.1 VP, table total 45.4, average final round 6.2. All 48 games ended on points.
* Table: treatment minus control -0.12 +- 0.17 VP (t -0.70); treatment win share 0.44. Neutral.
* Per faction (treatment minus control): Naalu +0.46, Xxcha +0.25, Letnev +0.21, Sol -0.38, Yin -0.50,
  Sardakk -0.75 (t -1.96). None clear.
* Wins over both arms: Letnev 11, Yin 11, Sol 8, Naalu 6, Sardakk 6, Xxcha 5.

## A/B: DIPLOMACY_READIED_PLANNING (2026-11-23, 48 games, 24 pairs, base seed 20261121)

The Diplomacy holder plans spending (scoring reserve, Technology follow, structures) on the planets its own
Diplomacy will ready. Other two split flags on.

* Leader 10.2 VP, table total 46.2, average final round 6.3. All 48 games ended on points.
* Table: treatment minus control -0.10 +- 0.17 VP (t -0.57); treatment win share 0.46. Neutral.
* Per faction (treatment minus control): Sardakk +0.54, Naalu +0.38, Xxcha +0.25, Letnev -0.21, Yin -0.58,
  Sol -0.96 (t -1.94). None clear.
* Wins over both arms: Letnev 11, Yin 11, Xxcha 10, Naalu 7, Sol 7, Sardakk 2.

## A/B: XXCHA_LEADER_READIES (2026-11-24, 48 games, 24 pairs, base seed 20261121)

Xxcha plans spending on the planets its agent and Xxekir Grom will ready, and pools resources and influence by
its unlocks. Only Xxcha seats are affected. Other two split flags on.

* Leader 10.1 VP, table total 45.8, average final round 6.3. All 48 games ended on points.
* Table: treatment minus control +0.18 +- 0.20 VP (t 0.93); treatment win share 0.52. Neutral.
* Per faction (treatment minus control): Naalu +0.67, Letnev +0.58, Yin +0.13, Xxcha +0.08, Sardakk 0.00,
  Sol -0.38. None clear.
* Wins over both arms: Letnev 14, Naalu 10, Yin 10, Sol 6, Xxcha 5, Sardakk 3.

### Split summary

None of the three flags moves the table on its own (-0.12, -0.10, +0.18; all |t| < 1). The combined run's
-0.35 (t -1.93) reads as noise at this sample size, or as a small interaction. All three are kept on.

## A/B: FACTION_RESEARCH_PRIORS (2026-11-28, d7d07b0c6a, 48 games, 24 pairs, base seed 20261121)

Research tables from human games for Nekro (techs held at game end), L1Z1X, Naalu, Jol-Nar, Yin and Winnu. The
table is exactly those six factions; control seats drop only these six tables (Sol, Hacan, Xxcha, Sardakk and
Letnev keep theirs on both sides). Run after merging the AI PR at 11-28.

* Leader 10.1 VP, table total 45.6, average final round 6.0. All 48 games ended on points.
* Table: treatment minus control -0.10 +- 0.17 VP (t -0.63); treatment win share 0.52. Neutral.
* Per faction (treatment minus control, paired): Yin +0.38, Winnu +0.38, Nekro +0.21, Jol-Nar -0.04,
  L1Z1X -0.67 (t -1.38), Naalu -0.88 (t -2.21).
* Wins (treatment / control): L1Z1X 3/7, Naalu 4/7, Nekro 5/4, Winnu 6/3, Yin 4/1, Jol-Nar 3/1. 25 / 23 overall.
* Naalu is the only faction past |t| 2, and with six factions tested one such line is expected about a quarter of
  the time by chance. The flag stays on; Naalu's table (Hybrid Crystal Fighter II and Neuroglaive pushed hard) is
  the one to watch.

## Audit: all 11 factions (2026-11-29)

From the tracker blocks of the two latest batches, no new games:

* Nekro, L1Z1X, Naalu, Jol-Nar, Yin and Winnu: run `20261128-1639-faction-research-priors` (d7d07b0c6a, 48 games;
  half the seats had their research table off).
* Sol, Hacan, Xxcha, Sardakk and Letnev: run `20261126-2149-styx-batch-tracker-memo` (92289cc6a4, 32 games).

Cells are games used / games seated (unlocked first where a leader must unlock). Passive components show 0 even when
they work; they are marked (p).

### Leaders

| Faction | Agent | Commander (unlocked, used) | Hero (unlocked, used) |
| --- | --- | --- | --- |
| Nekro | 48/48 | 47, (p) | 47, 46 |
| Naalu | 48/48 | 47, (p) | 45, 43 |
| Hacan | 32/32 | 32, 4 | 32, 28 |
| Xxcha | 32/32 | 28, (p) | 31, 23 |
| Sardakk | 32/32 | 32, 23 | 32, 19 |
| Letnev | 31/32 | 20, (p) | 32, 18 |
| Sol | 23/32 | 28, 20 | 32, 20 |
| Yin | 34/48 | 43, 6 | 48, 28 |
| Winnu | 48/48 | 17, (p) | 47, 20 |
| Jol-Nar | **0/48** (offered 1910 times) | 28, (p) | 48, **0** |
| L1Z1X | **0/48** (offered 1866 times) | 22, (p) | 47, **0** |

### Promissory note given to another seat

| Good | Low | Never |
| --- | --- | --- |
| Sol Military Support 32/32, Winnu Acquiescence 43/48, Yin Greyfire Mutagen 39/48, Jol-Nar Research Agreement 37/48 | Nekro Antivirus 13/48, Hacan Trade Convoys 9/32, L1Z1X Cybernetic Enhancements 7/48 | Naalu Gift of Prescience 1/48, Sardakk Tekklar Legion 1/32, Letnev War Funding 0/32, Xxcha Political Favor 0/32 |

### Faction techs researched (AI games / human games)

| Faction | Tech | AI | Human |
| --- | --- | --- | --- |
| Sol | Advanced Carrier II | 94% | 94% |
| Sol | Spec Ops II | 13% | 42% |
| Letnev | Non-Euclidean Shielding | 81% | 86% |
| Letnev | L4 Disruptors | 9% | 10% |
| L1Z1X | Super Dreadnought II | 27% | 85% |
| L1Z1X | Inheritance Systems | 2% | 15% |
| Jol-Nar | E-Res Siphons | 21% | 85% |
| Jol-Nar | Spatial Conduit Cylinder | 8% | 17% |
| Naalu | Hybrid Crystal Fighter II | 17% | 89% |
| Naalu | Neuroglaive | 8% | 63% |
| Yin | Yin Spinner | 19% | 87% |
| Yin | Impulse Core | 21% | 15% |
| Sardakk | Exotrireme II | 16% | 82% |
| Sardakk | Valkyrie Particle Weave | 6% | 60% |
| Hacan | Quantum Datahub Node | 0% | 69% |
| Hacan | Production Biomes | 3% | 17% |
| Winnu | Hegemonic Trade Policy | 0% | 18% |
| Winnu | Lazax Gate Folding | 0% | 16% |
| Xxcha | Instinct Training / Nullification Field | 6% / 3% | rare |

Only Sol and Letnev, whose faction techs have their own rules, research them at human rates. The research-table
nudge (at most 0.5 TG) does not lift the rest. Use after research is mostly passive; Instinct Training was exhausted
once.

### Faction abilities with a decision

* Used: Nekro Galactic Threat 48/48, Xxcha Peace Accords 32/32, Yin Indoctrination 43/48, Naalu Foresight 32/48.
* Low: Xxcha Quash 14/32, Yin Devotion 12/48, Sol Orbital Drop 7/32, Letnev Munitions Reserves 5/32.
* Never: L1Z1X Assimilate 0/48 (offered in 18 games).
* Passive (not measured): Jol-Nar Analytical, Brilliant, Fragile; L1Z1X Harrow; Naalu Telepathic; Hacan's three;
  Sardakk Unrelenting; Sol Versatile; Letnev Armada; Winnu's two; Nekro Propagation and Technological Singularity.

### Expeditions and breakthroughs

| Faction | Breakthrough gained | Slices per game | Used (active ones) |
| --- | --- | --- | --- |
| Naalu | 48/48 | 1.8 | Mindsieve 48/48 |
| Letnev | 32/32 | 1.5 | (p) Gravleash 29 presses |
| Hacan | 31/32 | 1.3 | Auto-Factories 20/31 |
| Yin | 45/48 | 1.2 | (p) Yin Ascendant 25 |
| Xxcha | 29/32 | 1.7 | (p) Archon's Gift 19 |
| L1Z1X | 39/48 | 0.8 | (p) Fealty Uplink 15 |
| Winnu | 39/48 | 1.1 | (p) Imperator 21 |
| Jol-Nar | 33/48 | 0.7 | Specialized Compounds 13/33 |
| Sol | 20/32 | 0.5 | Bellum Gloriosum 9/20 |
| Sardakk | 18/32 | 0.6 | N'orr Supremacy 17/18 |
| Nekro | 22/48 | 0.3 | Valefar Assimilator Z 6/22 |

### Gaps, biggest first

1. **Jol-Nar and L1Z1X have no faction rules.** Agents and heroes are never used, and Assimilate is never pressed.
   They need packages like the other nine (FACTIONS.md, "Supported factions without a package").
2. **Faction techs are under-researched** for nine of eleven factions, by 50 to 70 points against human games
   (Naalu, Yin, Jol-Nar, Sardakk, Hacan, L1Z1X worst). Needs a faction-tech value, not just the table nudge.
3. **Four notes are never traded**: War Funding, Political Favor, Tekklar Legion and Gift of Prescience.
4. **Late breakthroughs**: Nekro, Sardakk and Sol gain theirs in 46 to 63% of games, against 90%+ for most others.
5. **Lower leader use**: Winnu hero 20/47, Yin hero 28/48 and commander 6/43, Hacan commander 4/32, Sol agent 23/32.

### Changes after the audit (2026-11-29, not yet measured in self-play)

From the developer's review of the gaps above:

* **L1Z1X** (new `ti4.ai.l1z1x`): I48S swaps an infantry for a mech in the activated system (always, it readies every
  round); Assimilate is pressed once the planet is won, and AI defenders hold `removeAllStructures` for up to 2 min so it
  can resolve; The Helmsman stages the flagship and dreadnoughts beside Styx, Mecatol, a rival home or a scoring system,
  picked by running the tactical planner on a copied board for each candidate.
* **Jol-Nar** (new `ti4.ai.jolnar`): Doctor Sucaban spends spare infantry on research; Rin swaps techs late (gain >= 2
  TG with <= 2 rounds left, or >= 6 earlier); Analytical waives one prerequisite; Brilliant makes the Technology follow
  free everywhere the AI prices it.
* **Winnu hero**: Imperial valued as what it scores right now; played before passing at the last chance (leader within
  3 VP, the late round, or Winnu itself in reach), so it is used every game.
* **Yin hero**: plans Styx (1 infantry plus an Indoctrination mech), holds the Indoctrination influence while waiting
  (only what Yin can pay), and plays from round 5 or 6+ VP whatever the target.
* **Notes**: Cybernetic Enhancements sold for 2 TG (not in the likely last round); War Funding sold by Letnev for 1 TG to
  the active player after both sides rolled and the buyer has misses, and played at once; Tekklar Legion sold by Sardakk
  to the active player at the start of an invasion it doesn't care about. Both obey the transaction rules and are never
  given away outside that window.
* **Research**: Yin Spinner routed toward,
  with Yin Ascendant's synergy and Brother Omar's skip shortening the route.
* **Breakthroughs**: Bellum Gloriosum and N'orr Supremacy valued from their card text (about 11 and 9 TG with 5 rounds
  left); Valefar Assimilator Z lowered to the minimum.

An assimilated space dock now produces in the same tactical action: the bot already re-offered the build button in
the combat thread after the swap; the AI concluded too early and now waits for Assimilate and that button.

* **Follow-up (developer, 2026-11-29)**: Quantum Datahub Node is not forced: back to the expert list value 1.0 with no
  route (Auto-Factories' red-yellow synergy counts toward its prerequisites). Exotrireme II and Hybrid Crystal Fighter II
  stay at their list values, not routed. Harrow is used once per finished ground-combat round (`HarrowRules`; 2RAM
  ignores Planetary Shield). J.N.S. Hylarim's extra hits on natural 9-10 are in the combat odds, and it is rated A tier.
  Tactical builds wait for the place prompt after pressing build (for every faction).

* **Harrow odds**: Harrow dice are in the planners' ground-combat odds (`HarrowOdds` → `CombatOdds` hits after each
  round: strike planner, landing forecast, garrison hold, rival invasions, live ground-combat duels), gated on the
  attacker's `FACTION_AUDIT_FIXES` flag, and only on the planet the engine bombards (the first defended one).
* **Assimilate targets**: an undefended rival dock and PDS beside the L1Z1X home were not invaded because the planner
  counted the structures only as the rival's loss. The strike value now adds the dock and PDS L1Z1X gains (4 and 3 TG)
  when Assimilate can take them, so the invasion outranks a planet grab.

Still open: `Extortion` can still sell the rival a "no attack this round" deal that delays such an invasion a round; the
same-action production from an assimilated dock is not valued by the planner.

## A/B: FACTION_AUDIT_FIXES (2026-11-30, 80c32a0a82, 48 games, 24 pairs, base seed 20261121)

Everything in "Changes after the audit" above, behind one flag. Faction pool L1Z1X, Jol-Nar, Winnu, Yin, Letnev,
Sardakk, Sol, Nekro. Record: `docs/ai/experiments/runs/20261130-0215-faction-audit-fixes`.

* Leader 10.1 VP, table total 43.9, average final round 5.9. All 48 games ended on points.
* Table: treatment minus control +0.32 +- 0.20 VP (t 1.63); treatment win share 0.60 (wins 29 / 19). Positive, not
  significant.
* Per faction (treatment minus control, paired, 18 pairs each): Jol-Nar +1.06 (t 2.41), Sol +0.67, Winnu +0.50,
  Yin +0.50, L1Z1X +0.44, Letnev +0.28, Nekro -0.17, Sardakk -0.72 (t -1.35).
* Wins (treatment / control): Letnev 9/6, Jol-Nar 5/1, Yin 4/1, Sol 3/2, L1Z1X 2/2, Winnu 2/1, Sardakk 2/1, Nekro 2/5.
* The flag stays on. Jol-Nar's gain (Sucaban, Rin, Analytical, Brilliant, Hylarim odds) is the only line past |t| 2.
  Sardakk is the one to watch: its only changes are selling Tekklar Legion and the N'orr Supremacy breakthrough value.

## A/B: STYX_FLEET_BY_ODDS + YIN_STYX (2026-11-30, 9014b06f62, 40 games, 19 complete pairs, base seed 20261130)

The Styx fleet sized by win odds, and Yin's Indoctrination in the strike odds with a rival Dannel counted as a Styx
threat, tested together. The Fracture is in every game. Faction pool Yin, Letnev, Sardakk, Hacan, Sol, Xxcha, Nekro,
L1Z1X. Record: `docs/ai/experiments/runs/20261130-0955-styx-fleet-yin-ab`.

* Leader 10.0 VP, table total 44.6, average final round 5.85. 39 games ended on points, 1 stalled (its pair excluded).
* Table: treatment minus control -0.08 +- 0.18 VP (t -0.45); treatment win share 0.45. Neutral.
* Per faction (treatment minus control, paired): Letnev +0.36, Xxcha +0.43, Yin +0.07, Sardakk -0.07, Nekro -0.13,
  Hacan -0.33, Sol -0.43, L1Z1X -0.50. None past |t| 1.
* Styx: held at the end in 31 of 40 games (78%); the holder won 10 (32%; human games 43%). Holders: Yin 11, Letnev 9,
  L1Z1X 5, Sol 4, Nekro 2. Treatment seats held it in 14 games, control seats in 17; Yin 4 as treatment, 7 as control.
* Both flags stay on for now, but neither shows a Styx or point gain. Yin holding Styx less often with YIN_STYX is the
  line to check with more games, or by splitting the two flags.
* The stall: Letnev activated a system where Yin had ground forces on Zohbat, and the engine asked whether to fight
  or coexist. The AI answers that prompt only in the Dannel flow, so the fallback pressed Tactical Action again and
  looped.

## A/B: NORR_SUPREMACY_STRIKE (2026-12-01, 25c81f22a1, 48 games, 24 pairs, base seed 20261121)

The strike value counts one N'orr Supremacy reward (the better of a unit upgrade and a command token) per combat the
attack expects to win, once the breakthrough is unlocked. The same six factions in every game: Sardakk, Letnev, L1Z1X,
Sol, Nekro, Hacan. Record: `docs/ai/experiments/runs/20261130-2149-norr-supremacy-strike`.

* Leader 10.1 VP, table total 46.2, average final round 6.1. All 48 games ended on points.
* Table: treatment minus control +0.04 +- 0.16 VP (t 0.22); treatment win share 0.54. Neutral.
* Per faction (paired, 24 each): Sardakk +0.83 (t 1.79), L1Z1X +0.88 (t 1.97), Hacan +0.04, Letnev -0.21, Sol -0.33,
  Nekro -1.00 (t -3.54).
* Wins (treatment / control): Letnev 7/6, Sardakk 5/2, Hacan 5/3, L1Z1X 4/1, Sol 3/4, Nekro 2/6.
* Only Sardakk can hold N'orr Supremacy, so the other lines are side effects. With a fixed six-faction table the seat
  split always put Sardakk, L1Z1X and Nekro on one side and Letnev, Sol and Hacan on the other, so Nekro's loss and
  L1Z1X's gain are what a treated Sardakk did to its neighbours, not their own flags. A future run should mix the
  table or rotate seats so each faction meets the treatment from both sides. Sardakk scores 7.4 as treatment against 6.6 as control.
* The flag stays on.

## A/B: CAPACITY_USE (2026-12-02, ae0da43ed3, 48 games, 24 pairs, base seed 20261121)

Every ship's capacity in transport, pickup, combat guarding, production and research (Sol's Advanced Carrier, Genesis
and Bellum Gloriosum; war suns, flagships, L1Z1X dreadnoughts, damaged ships). Faction pool Sol, L1Z1X, Naalu, Letnev,
Nekro, Hacan, Sardakk, Jol-Nar; six seated per game. Record: `docs/ai/experiments/runs/20261202-1026-capacity-use`.

* Leader 10.1 VP, table total 45.0, average final round 5.85. All 48 games ended on points.
* Table: treatment minus control -0.14 +- 0.15 VP (t -0.94); treatment win share 0.50. Neutral.
* Per faction (paired, 18 each): Sol +0.83 (t 2.24), Jol-Nar +0.61 (t 1.45), Sardakk 0.00, Hacan -0.17, Nekro -0.28,
  Naalu -0.44, Letnev -0.50, L1Z1X -1.17 (t -2.04).
* Wins (treatment / control): Sol 7/1, Letnev 7/4, Jol-Nar 4/2, Sardakk 3/3, Hacan 0/3, Nekro 1/4, Naalu 1/4,
  L1Z1X 1/3.
* The seat split again fixed the sides: Sol, Naalu, Nekro and Sardakk were always on one side, L1Z1X, Letnev, Hacan
  and Jol-Nar on the other. A treated Sol therefore always met a control L1Z1X, so Sol's gain and L1Z1X's loss may be
  the same effect. L1Z1X's own dreadnoughts (capacity 2) now count as transports, so its loss could also be its own.
* Muaat, Saar, Arborec and Titans have no AI seat yet, so war-sun factions, the Floating Factory and Titans cruisers
  were not exercised.
* Kept on for now; L1Z1X's play with the flag is the thing to check before trusting it.

## A/B: CAPACITY_USE with balanced capacity (2026-12-03, 275dc9d127, 48 games, 23 complete pairs, base seed 20261121)

Same table and seed as the first CAPACITY_USE run, after undetermined capacity was split about half and half between
fighters and ground forces and the space dock fighter allowance was applied everywhere. Record:
`docs/ai/experiments/runs/20261203-0228-capacity-use-balanced`.

* Leader 10.0 VP, table total 45.2, average final round 5.9. 47 games ended on points, 1 looped (its pair excluded).
* Table: treatment minus control -0.15 +- 0.17 VP (t -0.89); treatment win share 0.46. Together with the first run
  (-0.14 +- 0.15) the flag leans negative, though neither run is significant.
* Per faction (paired): Nekro +1.18 (t 2.79), Sardakk +0.18, Jol-Nar -0.12, Sol -0.24, Letnev -0.35, Hacan -0.53,
  L1Z1X -0.61, Naalu -0.67. Sol's gain from the first run is gone; L1Z1X lost less than before (-1.17).
* Builds per game, flag on vs off: L1Z1X fighters 4.6 vs 8.1, infantry 19.8 vs 14.8; Sol fighters 10.4 vs 23.6,
  infantry 30.9 vs 19.1. The balance narrowed the fighter gap only a little.
* The same fixed sides as run 1 (Sol, Naalu, Nekro, Sardakk vs L1Z1X, Letnev, Hacan, Jol-Nar).
* The looped game was an infinite recursion (win odds -> Styx take -> combat estimate -> Nekro's copied-tech value ->
  the Fracture march research term -> "likely last round" -> win odds). It is fixed with a re-entry guard in
  `GameHorizon.lastRoundChance`.

## A/B: CAPACITY_TRANSPORT alone (2026-12-05, 0f43fdd463, 48 games, 24 pairs, base seed 20261121)

The transport and combat half of the split capacity flag: any capacity ship ferries ground forces, damaged ships and
cruisers/destroyers with capacity are transports, the fewest hulls carry a load, ships with cargo are guarded in combat,
and the dock fighter allowance applies in movement and threat estimates. Production is unchanged. Same table and seed
as the two CAPACITY_USE runs. Record: `docs/ai/experiments/runs/20261204-1919-capacity-transport`.

* Leader 10.1 VP, table total 46.3, average final round 6.2. All 48 games ended on points.
* Table: treatment minus control +0.19 +- 0.18 VP (t 1.02); treatment win share 0.54. Positive, not significant.
* Per faction (paired, 18 each): Sol +0.89 (t 1.70), Sardakk +0.56, Hacan +0.50, Naalu +0.39, Letnev +0.11,
  Jol-Nar 0.00, Nekro -0.33, L1Z1X -0.61 (t -1.31).
* Wins (treatment / control): Sol 8/4, Hacan 4/2, Letnev 4/2, Naalu 3/4, Nekro 3/4, Jol-Nar 3/4, Sardakk 1/1,
  L1Z1X 0/1.
* Compared with the whole bundle (-0.14 and -0.15), the transport half alone leans positive, so the production half
  is the likely source of those losses. The sides were fixed as before, so Sol's gain and L1Z1X's loss still come
  together.

## A/B: Yin Styx fixes (2026-12-07, cb0ecace4e, 48 games, 23 complete pairs, base seed 20261206)

DANNEL_POINT_STAKES, SPINNER_STYX and DANNEL_STRUCTURE_LANDINGS together: Dannel counts the rival's lost Styx point and
values a winning point as a win, the Yin Spinner garrisons a held Styx and stages infantry on ships heading for it, and
Dannel lands on planets that hold only enemy structures. Fracture in every game, same eight-faction pool as the
STYX_FLEET_BY_ODDS + YIN_STYX run. Record: `docs/ai/experiments/runs/20261206-2341-yin-styx-fixes`.

* Leader 10.1 VP, table total 45.1, average final round 5.9. 47 games ended on points, 1 looped (seed 20261212, no Yin
  seated; its pair excluded, and it is why the queue marks the job failed).
* Table: treatment minus control 0.00 +- 0.13 VP (t 0.00); treatment win share 0.50.
* Yin: 7.50 VP and 3 wins in 18 treatment seats vs 7.28 VP and 2 wins in 18 control seats. Styx held at game end by
  Yin in 9 of the treatment-Yin games vs 7 of the control-Yin games.
* Styx held at the end in 41 of 47 games; by a treatment seat 19 times (holder won 7), by a control seat 22 (won 7).
* Other factions (average VP treatment / control): Letnev 8.72 / 8.61, Sol 8.12 / 7.89, Hacan 7.61 / 7.71,
  Xxcha 7.44 / 7.12, Nekro 7.06 / 7.44, L1Z1X 6.94 / 6.88, Sardakk 6.82 / 7.11.
* Verdict: inconclusive, kept on. Yin's lean is small and the sides are fixed by faction.

## Audit: the factions added in December (2026-12-27)

* **Human numbers:** `node scripts/human-faction-stats.mjs <maps folder> <out.json>` over the bot's own saves: 4,495
  finished 6-player, 10-point Thunder's Edge games without homebrew. Techs are those owned at the end of the game, so
  starting techs are included. The research part is kept in `src/main/resources/data/ai/human_research.json`.
* **AI numbers:** run `20261227-0808-kit-leaders-48`, 48 games, 24 to 28 per faction. It had Argent, Last Bastion,
  Crimson, Deepwrought, Firmament, Creuss, Keleres (Xxcha), Mahact, Nomad, Saar and Titans in its pool. The other new
  factions have no AI numbers yet.

### Human play, all factions without an older table (% of games)

| Faction | Games | Won | Commander unlocked | Hero used | Breakthrough | Docks / PDS at the end | Most owned techs |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Arborec | 887 | 15 | 99 | 55 | 89 | 1.3 / 2.2 | md 100, st 65, lw2 49, x89c4 47, gd 45, cv2 31, amd 28, hm 21, det 21, aida 21 |
| Argent | 665 | 7 | 99 | 33 | 68 | 1.9 / 2.8 | st 93, swa2 89, ps 86, ah 58, pds2 57, gd 47, md 44, aida 38, amd 26, nm 26 |
| Last Bastion | 950 | 14 | 82 | 28 | 79 | 2.5 / 0.8 | helios2 84, gd 79, dn2 47, det 45, st 44, amd 44, aida 39, cv2 39, proxima 35, sdn 30 |
| Vuil'raith | 1007 | 15 | 95 | 70 | 85 | 2.5 / 0.6 | sar 96, vtx 81, dn2 56, x89c4 44, cv2 40, asc 32, gd 23, amd 22, da 21, bs 20 |
| Crimson Rebellion | 1114 | 22 | 99 | 46 | 89 | 2.1 / 1.6 | exile2 92, gd 78, det 77, lwd 63, cv2 54, sr 45, asc 39, fl 34, aida 32, amd 32 |
| Deepwrought | 992 | 25 | 99 | 67 | 86 | 2.1 / 1.0 | gd 98, lwd 81, x89c4 74, sr 73, fl 66, dn2 65, hm 64, cv2 63, det 62, amd 59 |
| Empyrean | 881 | 17 | 97 | 90 | 83 | 2.0 / 0.8 | det 97, as 84, gd 80, lwd 72, cv2 53, vw 46, x89c4 43, amd 41, ff2 40, sr 32 |
| Creuss | 894 | 17 | 87 | 53 | 88 | 1.9 / 0.7 | gd 100, wg 73, sr 71, cv2 61, lwd 56, det 46, dn2 43, ds 35, fl 30, aida 21 |
| Keleres (Xxcha) | 110 | 13 | 75 | 65 | 87 | 2.3 / 0.7 | asn 87, executiveorder 82, gd 81, st 74, amd 48, bs 47, x89c4 46, dn2 41, cv2 41, det 35 |
| Keleres (Mentak) | 568 | 18 | 80 | 85 | 90 | 2.3 / 0.7 | asn 86, executiveorder 84, gd 82, st 75, x89c4 56, bs 51, amd 48, cv2 48, dn2 44, det 33 |
| Keleres (Argent) | 70 | 9 | 83 | 27 | 87 | 2.5 / 0.7 | st 86, asn 84, gd 81, executiveorder 79, bs 49, x89c4 47, amd 44, cv2 40, dn2 33, det 23 |
| Mahact | 969 | 24 | 87 | 55 | 89 | 2.1 / 1.0 | pi 99, bs 98, gd 80, det 51, cl2 49, x89c4 46, dn2 40, amd 38, cv2 37, hm 32 |
| Mentak | 723 | 16 | 99 | 39 | 84 | 1.9 / 1.6 | cr2 98, st 97, ps 97, mc 93, so 65, ws 40, x89c4 40, aida 37, gd 34, amd 28 |
| Muaat | 997 | 19 | 96 | 37 | 89 | 1.9 / 0.8 | ps 99, pws2 95, gd 56, aida 51, mr 47, det 34, dd2 34, lwd 32, amd 31, asc 31 |
| Naaz-Rokha | 1094 | 17 | 92 | 87 | 74 | 2.3 / 0.9 | aida 98, pa 97, pfa 72, gd 71, sdn 62, cv2 50, lwd 44, x89c4 43, dn2 32, cr2 30 |
| Nomad | 816 | 13 | 93 | 17 | 81 | 2.0 / 0.8 | sr 99, gd 91, m2 83, dn2 46, lwd 44, cv2 41, tcs 36, fl 29, bs 28, x89c4 26 |
| Obsidian (flipped) | 652 | 10 | 47 | 66 | 67 | 2.2 / 0.8 | gd 85, parasite-obs 57, x89c4 53, lwd 47, dn2 47, st 47, cv2 46, planesplitter-obs 45, sr 40, amd 37 |
| Firmament (not flipped) | 43 | 2 | 91 | 40 | 63 | 2.2 / 0.6 | parasite-firm 53, gd 51, nm 44, sdn 37, det 37, pa 35, st 33, planesplitter-firm 30, cv2 28, hm 26 |
| Ral Nel | 920 | 20 | 94 | 56 | 83 | 2.1 / 4.8 | nanomachines 94, linkship2 86, pds2 67, gd 65, aida 58, ps 42, amd 34, md 32, det 27, gls 27 |
| Saar | 955 | 16 | 87 | 43 | 66 | 2.3 / 0.5 | amd 99, cm 93, gd 65, lwd 50, cv2 49, ffac2 33, st 32, dn2 26, det 25, asc 23 |
| Titans | 1044 | 18 | 95 | 92 | 69 | 1.5 / 4.4 | sdn 99, amd 98, se2 95, ht2 78, aida 59, gd 43, md 36, lwd 29, ps 27, x89c4 25 |
| Yssaril | 811 | 25 | 99 | 86 | 64 | 2.1 / 1.6 | nm 94, mi 93, bs 83, gd 65, x89c4 46, tp 38, det 36, cv2 35, amd 31, hm 30 |

### Leaders: AI against people

| Faction | Commander unlocked, AI | People | Hero used, AI | People | Agent used, AI |
| --- | --- | --- | --- | --- | --- |
| Argent | 21/26 | 99% | 4/26 | 33% | 26/26 |
| Last Bastion | **1/28** | 82% | **1/28** | 28% | 12/28 |
| Crimson | 25/26 | 99% | **0/26** | 46% | 5/26 |
| Deepwrought | 19/26 | 99% | 13/26 | 67% | **0/26** |
| Firmament, Obsidian | 25/26, 4/25 | 91%, 47% | 14/26, 25/25 | 40%, 66% | 2/26, **0/25** |
| Creuss | **1/24** | 87% | 8/24 | 53% | 11/24 |
| Keleres (Xxcha) | 20/26 | 75% | 13/26 | 65% | 6/26 |
| Mahact | 22/28 | 87% | 26/28 | 55% | 14/28 |
| Nomad | 25/26 | 93% | 3/26 | 17% | Artuno 20/26, Mercer 19/26, Thundarian 11/26 |
| Saar | **4/24** | 87% | 8/24 | 43% | 6/24 |
| Titans | 17/28 | 95% | 27/28 | 92% | 11/28 |

### Faction techs owned: AI games against people

| Faction | Tech | AI | People |
| --- | --- | --- | --- |
| Argent | Strike Wing Alpha II / Aerie Hololattice | 0/26, 2/26 | 89%, 58% |
| Last Bastion | 4X41C "Helios" V2 / Proxima Targeting VI | 7/28, 2/28 | 84%, 35% |
| Crimson | Exile II / Subatomic Splicer | 8/26, 0/26 | 92%, 26% |
| Deepwrought | Hydrothermal Mining / Radical Advancement | 1/26, 0/26 | 51%, 30% |
| Creuss | Wormhole Generator / Dimensional Splicer | 2/24, 1/24 | 73%, 35% |
| Keleres | Agency Supply Network / Executive Order | 0/26, 0/26 | 87%, 82% |
| Mahact | Crimson Legionnaire II / Genetic Recombination | 3/28, 2/28 | 49%, 27% |
| Nomad | Memoria II / Temporal Command Suite | 2/26, 3/26 | 83%, 36% |
| Saar | Chaos Mapping / Floating Factory II | 1/24, 1/24 | 93%, 33% |
| Titans | Saturn Engine II / Hel-Titan II | 2/28, 1/28 | 95%, 78% |
| Obsidian | Neural Parasite / Planesplitter | 3/25, 1/25 | 57%, 45% |

### Why, and what changed

Everything here is behind `FACTION_GOALS` or `HUMAN_RESEARCH` (both on by default). **Not measured in self-play yet.**

| Component | Use case | What was wrong | Now |
| --- | --- | --- | --- |
| Phoenix Standard (Last Bastion) | After every combat a surviving unit is galvanized: one more die, and three on the board unlock Nip and Tuck | The bot only sent a text reminder, with no button | The reminder has a Galvanize button (people too). The AI presses it once per combat, after the enemy is gone, up to 7 tokens. Combat odds count the extra die |
| Rowl Sarrig, Floating Factory (Saar) | Docks produce 5 on any planet and can move; three unlock the commander | The AI refused docks on Construction's secondary and wanted a rich planet on the primary | Every system without a factory is a site, one per system, worth more until the commander is unlocked |
| Tungstantus (Titans) | 1 trade good for each production, from the fifth structure on | Structures were priced without the commander | Docks and PDS are worth more the closer the fifth is |
| Sai Seravus (Creuss) | Free fighters on wormhole moves, from units in three alpha or beta systems | The planner did not know the condition | Entering a new alpha or beta system is worth a share of the unlock |
| Homesick Phantom (Crimson) | Hold new warships, then drop them all into one battle | The AI never stored a ship, so the hero was never offered. Once offered, it would have used it in the first combat | Stores destroyers, cruisers, dreadnoughts and war suns while another ship stays behind, up to a cost of 12; releases them where they raise the chance to win by 25 points |
| Signature techs | The techs people own in 70% of games or more | Priced at 1 to 3 TG with no route, below Gravity Drive | Worth at least 4 TG, with a planned route like Yin Spinner |
| Other research | | No table for these factions | `human_research.json`, same nudge as the older tables |
| Agency Supply Network (Keleres) | A second production in another system each action | No rule | Produces in the other system with the most valuable build plan, or declines |

### Gaps left, biggest first

1. **Executive Order** (Keleres, 82% of people) and **Aetherstream** (Empyrean, 84%) have no rule of their own, so they
   are deliberately not routed.
2. **Deepwrought and Obsidian agents** are never used. Doctor Carrina is only asked for by AI researchers who are one
   prerequisite short; Vos Hollow needs a lost ship type the enemy also has.
3. **Notes.** People leave Terraform with another player in 87% of Titans games, Malevolency in 66%, Raise the Standard,
   Ambuscade and Sever in about 30%, Share Knowledge and The Cavalry in 29%. The AI gave none of them.
4. **Argent and Nomad heroes** are used half as often as by people.
5. **Obsidian's commander** needs units in The Fracture (AI 4/25, people 47%).
