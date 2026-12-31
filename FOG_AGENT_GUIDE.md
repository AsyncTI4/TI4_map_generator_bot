# Fog of War agent guide

How to write code that stays safe under Fog of War (fog) and FoW+. It is for agents and developers adding or
changing components: action cards, agents, abilities, techs, promissory notes, explores, relics, agendas,
homebrew factions. It covers the fog API that already exists, how to use it, and the four base workflows (action,
agenda, trade, communication) and where fog plugs into each.

The general rules in [AGENTS.md](AGENTS.md) still apply (no production comments, Discord limits, logic never
reads display text, i18n). Terms follow [GLOSSARY.md](GLOSSARY.md). Paths below are under
`src/main/java/ti4/` unless they start with `src/`. Method names are given rather than line numbers, because
line numbers drift.

---

## 1. What a fog leak is

In a fog game each player sees only what their units, planets and vision tokens show them. Anything the bot
says, draws or lets a player type must not tell them more. A leak is any of these:

| Kind | Examples |
| --- | --- |
| Identity | A faction name, faction emoji, Discord name or ping of another player where only a color should appear. |
| Stats | Another player's planets, trade goods, commodities, cards, techs, leaders or score, shown to someone who cannot see that player's stats. |
| Map | Whether a system exists, where it sits, the ring count, units in a system out of view, the result of activating or targeting it. |
| Events | Who did what where: "Red played X on Mecatol", combat in a system nobody else sees. |
| Oracle | A yes/no answer about hidden state: a target rejected as illegal, a button missing from a list, a different failure wording. |
| Order and timing | Voting order, who has already reacted, who is next. |
| Hidden carriers | Thread names, custom_ids (clients can read them), select values, autocomplete, map renders, the web API. |

Ask one question for every message, button and list you add: **who will see this, and could they already
know it?** If the answer depends on the viewer, the code must decide per viewer.

---

## 2. Fog modes and how to test for them

| Check | Meaning | Use it for |
| --- | --- | --- |
| `game.isFowMode()` | Any fog game. | The base gate for every fog branch. |
| `game.getFowOption(FOWOption.X)` | One GM-chosen fog option. Defined in `service/option/FOWOptionService.FOWOption`. | Behaviour a GM can turn on or off. |
| `FOWPlusService.isActive(game)` | FoW+ is on. | Only FoW+-specific mechanics (its explore deck, its explores). |
| `FOWPlusService.blindActivationActive(game)` | FoW+ **or** `BLIND_ACTIVATION`. | Activation limits, The Void, command token removal. |
| `FoWHelper.isFogQol01(game)` | Fog plus `FOG_QOL_01`. | New fog quality-of-life helpers (pre-decline, private reminders, turn summaries). |
| `TacticalFogService.isActive(game)` / `isChartedOnly(...)` | Charted systems: known layout without live vision. | Treat charted-only like remembered, not like visible. |
| `game.isLightFogMode()` | Light fog: remembered systems count as unfogged in `Tile.hasFog`. | Note that `visibleSystems`, `hasHomeSystemInView` and therefore `canSeeStatsOfPlayer` then include remembered systems; `getTilePositionsToShow` does not. |
| `game.isHasEnded()` | The game is over; fog is lifted. | `FoWHelper.canSeeWholeMap` already includes it. |
| `FoWHelper.isGameMaster(userId, game)`, `isGmRoom(game, channel)`, `isGameMasterInGmRoom(game, event)`, `canSeeWholeMap(game, event)` | GM access. | GM tools and unfogged views. |
| `FoWHelper.isPrivateGame(game)` | With no channel this is just `game.isFowMode()`. | What `Player.getRepresentation()` uses, so representations never depend on where they are posted. |
| `FoWHelper.isPrivateGame(game, event)` | True when the event's channel name ends in `-private`, **in any game** (not fog-gated). | Avoid for fog decisions; use `game.isFowMode()`. |

**FoW+** (`service/fow/FOWPlusService`) is not a separate code path. `FOWPlusService.enable` turns on
`FORCED_FOWPLUS_OPTIONS`: `ALLOW_AGENDA_COMMS` off, `HIDE_TOTAL_VOTES`, `HIDE_VOTE_ORDER`,
`STATS_FROM_HS_ONLY`, the four `HIDE_STATS_VIA_*` options, `HIDE_EXPLORES`, `HIDE_MAP`, `HIDE_PLAYER_INFOS` and
`BLIND_ACTIVATION`. It also swaps in the `explores_fowplus` deck. So:

- **Gate on the specific option, not on FoW+.** A GM can turn each option on without FoW+. Check
  `getFowOption(HIDE_EXPLORES)`, `blindActivationActive(game)`, and so on, unless the behaviour exists only in
  FoW+.
- **Never reimplement stat visibility.** `FoWHelper.canSeeStatsOfPlayer` already applies `STATS_FROM_HS_ONLY`, the
  `HIDE_STATS_VIA_*` options and alliances. Do not check "has their promissory note in play area" yourself.
- FoW+ helpers you can call: `canActivatePosition`, `filterRingButtons`, `isVoid` / `voidTile` /
  `resolveVoidActivation`, `preventRemovingCCFromTile`, `deckInfoAvailable` (explore and relic deck peeks),
  `shouldTraverseAdjacency`, `hideFogTile`.

A new fog behaviour that changes play goes behind a `FOWOption` (new ones need a title and description, and
renaming one needs a save migration). Quality-of-life additions go behind `FOG_QOL_01`. Bug fixes and leak fixes
are not gated.

---

## 3. Where a message goes

| Surface | Fog game | Non-fog game | Get it with |
| --- | --- | --- | --- |
| Main game channel | Shared announcements; **everyone** reads it. | The normal public channel. | `game.getMainGameChannel()`; `game.getActionsChannel()` returns the same channel. |
| Player private channel | The player's own channel (name ends in `-private`). All their turn buttons live here. | Usually absent. | `player.getPrivateChannel()` |
| "Correct" channel | Private channel; without one, `GMService.channelForFogPlayerWithoutPrivateChannel`: the GM room, or the **main channel** (logged once per seat) when there is no GM room either. | Main game channel, for every player. | `player.getCorrectChannel()` |
| Cards-info thread | Private thread: hand, secrets, promissory notes. | Same. | `player.getCardsInfoThread()` |
| GM room | `<game>-gm-room`. Falls back to the **main channel** when missing. | Usually absent. | `GMService.getGMChannel(game)`, `gmRoomOrNull(game)` |
| GM activity log | Thread for GM-only, unfogged logs. Does nothing outside fog. | No-op. | `GMService.logPlayerActivity`, `postToActivityThread` |
| Comms threads | Managed or anonymous comms between two colors. | Not used. | `FowCommunicationThreadService`, `AnonymousCommsService` |
| Combat threads | One per combatant under their private channel, plus spectator threads. | One thread in the main channel. | `StartCombatService` |
| Event channel | Wherever the button was pressed. Usually a private channel, **but** buttons on the strategy card message and other main-channel posts reply publicly. | Wherever pressed. | `event.getMessageChannel()` |

Rules:

1. **A message about one player goes to that player's `getCorrectChannel()`** (or cards-info thread for card
   content). This is also right in non-fog games, where it is the main channel.
2. **Never reply into the event channel blindly in fog.** If the button might sit in the main channel, use
   `game.isFowMode() ? player.getCorrectChannel() : event.getMessageChannel()`.
3. **A message for another player never goes to the presser's cards-info thread** (it would ping them into a
   private thread). Agent modules get this from `AgentLifecycle.deliver`; elsewhere check
   `event.getMessageChannel().getType() == ChannelType.GUILD_PRIVATE_THREAD`.
4. **Keep the non-fog recipient exactly as it was when refactoring.** Outside fog `getCorrectChannel()` is the
   main channel for every player, so the actor's and the affected player's "correct" channels are the same. A
   helper that sends to `getCorrectChannel()` therefore changes behaviour when the old non-fog code sent to the
   event channel, a cards-info thread or a thread. Keep explicit routing in those cases.
5. **Unfogged truth for the GM** goes to `GMService.logPlayerActivity(game, player, text)`, never to the main
   channel.

---

## 4. The fog API

### 4.1 Naming a player

| Call | Fog output | Non-fog output | Safe where |
| --- | --- | --- | --- |
| `getRepresentation()` | Color emoji and name only; **never pings**. | Faction emoji, ping, color. | Anywhere. |
| `getRepresentationNoPing()` | Color emoji and name (same as above). | Faction emoji, name, color. | Anywhere. |
| `getRepresentationUnfogged()` | **Faction, ping, color.** | Same. | Only that player's own channel, their cards-info thread, or the GM. |
| `getRepresentationUnfoggedNoPing()` | Faction, name, color. | Same. | Same as above. |
| `fogSafeEmoji()` | Color chip. | Faction emoji. | Anywhere (button icons). |
| `getFactionEmojiOrColor()` | Color emoji and name. | Faction emoji. | Anywhere. |
| `getFactionNameOrColor()` | Capitalized color. | Faction name. | Anywhere (button labels). |
| `getFogSafeDisplayName()` | Capitalized color. | Custom display name, or the capitalized faction id. | Anywhere. |
| `getColorIfCanSeeStats(viewer)` | Color, or `???` if the viewer cannot see their stats. | Color. | Per-viewer text. |
| `FoWHelper.actorOrAnon(game, p, "someone")` | The phrase you pass. | `getRepresentationNoPing()`. | Hiding the actor entirely. |
| `FoWHelper.factionEmojiOrAnon(game, p, phrase)` | The phrase. | Faction emoji or color. | Compact lines. |
| `FoWHelper.identityOrColorIfCanSeeStats(game, target, viewer, unfogged)` | Color or `???` for this viewer. | What you pass. | Per-viewer text. |

"Anywhere" means the output never reveals a faction. The color still says who acted; to hide the actor too, use
`actorOrAnon`. To ping a player in their own channel you need `getRepresentationUnfogged()`, because the fogged
forms never ping.

In migrated (i18n) code pass the form instead: `Arg.player(p, PlayerForm.X)`, with `PlayerForm` one of
`ACTOR_OR_ANON`, `REPRESENTATION`, `REPRESENTATION_NO_PING`, `UNFOGGED`, `UNFOGGED_NO_PING`, `FACTION_EMOJI`,
`FACTION_EMOJI_OR_COLOR`. All of them except `UNFOGGED*` are fog-safe: `FACTION_EMOJI` renders `fogSafeEmoji()`
(the color chip in fog), `FACTION_EMOJI_OR_COLOR` renders `getFactionEmojiOrColor()` (chip and color name in fog).
Write fog variants in the bundle as `{fog, select, yes{…} other{…}}` or as a separate
`…Fog` key. Card, leader and tech names that belong to one faction (a faction tech, a named leader) identify the
faction too: do not put them in public text in fog.

### 4.2 Asking what a player can see

All in `helpers/FoWHelper` unless noted.

| Call | Answers |
| --- | --- |
| `canSeeStatsOfPlayer(game, target, viewer)` | May the viewer see the target's sheet? In order: self; alliance-mode team members (always, even in FoW+); the target's promissory note in the viewer's play area or a Mahact token, unless FoW+ or `STATS_FROM_HS_ONLY` is on, each subject to its own `HIDE_STATS_VIA_*` option; otherwise the target's home system is in view. Sets up the viewer's fog only if it was never set up; it does not refresh stale fog. |
| `canSeeStatsOfPlayerInCurrentFog(...)` | Same, but never sets fog up. Call `updateFog(game, viewer)` first when the board just changed. |
| `updateFog(game, player)` / `ensureFogInitialized(game, player)` | Force a recompute / set up once. |
| `getTilePositionsToShow(game, player)` | Positions in view **right now** (units, planets, adjacency, sweep tokens, vision tokens). Walks the map: compute once per call, not per item. |
| `getKnownTilePositions(game, player)` | Visible now plus every position the player has ever seen (fog memory). |
| `knowsTile(game, player, pos)` | Could the player know this system exists? |
| `knowsPlanetExists(game, player, planetId)` | The system is known, or the owner's stats are visible. |
| `hasEverSeenTile(player, pos)` | Remembered only. |
| `isKnownAnomaly(game, player, tile, visiblePositions)` | Is this system an anomaly as far as the player knows? Live state for visible systems (and outside fog), the remembered tile (`player.getFogTiles()`) for systems seen before. Pass the visible set from `getTilePositionsToShow`, computed once. |
| `service/fow/FOWPlusService.canActivatePosition(pos, player, game, visibleOrNull)` | May the player pick this position under blind activation? True when blind activation is off. Pair it with `knowsTile` for "a system you could activate" effects. |
| `hasHomeSystemInView(target, viewer)` | The viewer sees the target's home system. |
| `fowFilter(game, player)` / `visibleSystems(game, player)` | Update and return the visible set. |
| `service/fow/FogViewer.resolve(game, event, viewer)` | A viewer record for renders: `canSeeStats`, `visibleSystems`, `positionsInReach`, `seesHomeSystem`. `FogViewer.unfogged(game)` for GM views. |

**Visible now vs known.** A live fact (units present, ships to fight, empty system) may only be offered for
positions visible now. A static fact (the planet exists, its trait) may be offered for known positions.
Seeing a player's stats discloses which planets they control, not what units sit there.

### 4.3 Sending to the right people

| Call | Does |
| --- | --- |
| `MessageHelper.sendPrivateMessageToPlayer(player, game, text)` | Private channel in fog, cards-info thread otherwise. A fog player without a private channel gets a DM prefixed with the game name (no GM fallback). Does nothing for bot users outside community mode. Has a `Msg` overload. |
| `MessageHelper.sendMessageToCorrectChannel(player, msg)` and `…WithButtons` | `getCorrectChannel()` rendered in the player's language. `Msg` only; for plain strings use `sendMessageToChannel(player.getCorrectChannel(), …)`. |
| `MessageHelper.privatelyPingPlayerList(players, game, text)` | Private ping to each. |
| `FoWHelper.notifyPlayerAndAffectedInFog(game, actor, affected, text)` | Actor always; affected too in fog only. Two-text overload: `(game, actor, actorText, affected, affectedText)`. The actor's text goes to `actor.getCorrectChannel()`, so use it only where the old non-fog text went there too. |
| `FoWHelper.notifyAffectedInFog(game, affected, text)` | Fog only: text to the affected player's `getCorrectChannel()`, with their ping in front; null-safe, and skips dummy and neutral seats. Keep the existing send as it was and add this after it, when the old text went to the event channel or a thread. The text is built even outside fog, so don't dereference a player who can be null in it; put the call under `game.isFowMode()` when the text is costly or can throw. |
| `FoWHelper.notifyActorAndAffectedElsePublic(game, actor, actorFog, affected, affectedFog, publicText)` | Fog: two private texts. Non-fog: one text to the actor's channel. Only when the old non-fog target was the actor's channel. |
| `FoWHelper.sendButtonsToAffected(game, actorChannel, affected, text, buttons)` | Non-fog: buttons in the actor's channel. Fog: text to the actor, buttons to the affected player's `getCorrectChannel()` with a ping. Overload `(game, actorChannel, affected, text, affectedFogText, buttons)` gives the affected player their own text in fog, e.g. with the card name masked. |
| `FoWHelper.actionsChannelOrLocal(game, event)` / `announcePublicOrLocal(game, event, pub, local)` | Public announcement in non-fog; stays local in fog. |
| `FoWHelper.pingSystem(game, pos, text)` | Tells every player who can see the position that something happened there, in their private channel. Skips any player named in the text (`isNamedInPing`: the color as a whole word, case-insensitive, so "Red moved in." and `<:red:123>` skip red, "scored" does not). Use when something visible changes in a system. `AddUnitService` already pings once per tile per turn; `RemoveUnitService` does not. |
| `FoWHelper.pingAllPlayersWithFullStats(game, event, player, text)` | Tells everyone who can see the player's stats that they changed. |
| `FoWHelper.pingPlayersDifferentMessages(game, event, player, full, anon)` | Full text to viewers with stats, anonymous text to the rest. |
| `FoWHelper.pingPlayersTransaction(game, event, sender, receiver, what, fallback)` | Third parties learn what they could see of a transfer; `null` fallback means "tell nobody who saw neither side". |
| `GMService.logPlayerActivity(game, player, text)` | Unfogged log for the GM. Silently dropped outside fog or when there is no GM room. |

**The `ping*` helpers do nothing outside fog.** `pingSystem`, `pingAllPlayersWithFullStats`,
`pingPlayersDifferentMessages` and `pingPlayersTransaction` return early in a normal game, so you can call them
without a fog check. An `if (game.isFowMode())` around a call is still fine when it also guards building the text.

### 4.4 Choosing targets

**Another player's planet: always `service/fow/PlanetTargetService`.** It filters the list to planets the actor
could know about, adds a Blind Target button, paginates at 25, sorts by label (order carries no signal) and
gives one shared failure message so that "illegal" and "legal but nothing happened" look the same.
`PlanetTargetLeakGuardTest` fails the build on a hand-written `for (String p : p2.getPlanets())` loop that builds
buttons.

```java
private static final String TARGET = "myCardTarget_";

// One factory, used by both the builder and the handler, so they always agree.
// TBD_FACTION: the owner is looked up at press time, so no faction or color sits in the custom_id.
private static PlanetTargetSpec targetSpec(Player player) {
    return PlanetTargetSpec.of(player.factionButtonChecker() + TARGET + BlindSelectionService.TBD_FACTION)
            .excludingSelf()            // or selfOnly(), ownership(ANY)
            .requiringController()      // optional
            .where(planet -> true);     // optional public legality: only facts visible on the map
            // also: visibleNowOnly(), withAlwaysInclude(set), withPageNavPrefix(prefix)
}

static void offerTargets(Game game, Player player) {
    PlanetTargetSpec spec = targetSpec(player);
    List<Button> legacy = new ArrayList<>(); // the non-fog list, ids from spec.targetButtonId(planetId)
    List<Button> buttons = PlanetTargetService.targetButtons(game, player, spec, legacy);
    MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), "Choose a planet.", buttons);
}

@ButtonHandler(TARGET)
public static void resolveTarget(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
    PlanetTargetSpec spec = targetSpec(player);
    if (PlanetTargetService.handlePlanetPage(event, game, player, buttonID, spec)) return;
    ResolvedTarget target = PlanetTargetService.resolve(game, player, buttonID, spec,
            t -> true); // hidden-state legality: readied, units present, tokens
    if (target == null) {
        PlanetTargetService.fizzle(event, player);
        return;
    }
    // apply the effect to target.planetId(), target.owner(), target.tile()
}
```

Worked example: `discord/interactions/buttons/handlers/actioncards/thirtyk/ThirtyKBoardAcButtonHandler.java`
(`distantMapsSpec` and the `DISTANT_MAPS_PLANET` handler).

Key points:
- **Button id shape.** `resolve` splits the id (after the `FFCC_<faction>_` gate is stripped) on `_` and reads
  `[1]` as the owner and `[2]` as the planet. So the prefix after the gate must be exactly
  `<token without underscores>_<owner segment>`. Any other shape fizzles every time.
- **Owner segment.** Use `BlindSelectionService.TBD_FACTION` (owner found at press time) or, if the flow must fix
  the owner, the owner's **color**. Never a faction id: custom_ids are readable, and the prefix is also base64
  inside the Blind Target id, which decodes trivially.
- **Build the spec in one factory method** and call it from the builder and the handler; the handler has no
  other way to get it.
- `where(...)` (the spec's `publicLegality`) may only test facts a fog player could read off the map (trait,
  home system, space station). Hidden facts (owner, readied, units) go into the `resolve` predicate so an
  illegal pick **fizzles** instead of being visibly absent.
- Label with `PlanetTargetService.fogSafeLabeller(game, viewer)`: live numbers for visible systems, static names
  for remembered ones.
- Planets in a unit holder (space dock in space or on a planet): `unitHolderTargetButtons` / `resolveUnitHolder`.
- Ids that are not `prefix_planetId`: apply the same rule with `knownPlanetIds` / `candidatePlanetIds`.
- `PlanetTargetLeakGuardTest` catches `for (String x : y.getPlanets())` loops and `y.getPlanets().stream()` on one
  line (also `getReadiedPlanets`, `getExhaustedPlanets`, `getPlanetsAllianceMode`) when `Buttons.` follows within a
  few lines. It cannot follow a planet list through a variable or a helper, so the rule applies even when the test
  is green. Benign hits go in its `ALLOWED` set with a reason; real leaks not fixed yet sit in `KNOWN_LEAKS`.

**A system position:** build the normal list, then call
`BlindSelectionService.filterForBlindPositionSelection(game, player, buttons, prefix)`. It keeps only positions
visible now and adds Blind Target. (`filterForBlindPlanetSelection` is the older planet variant; new code uses
`PlanetTargetService`.) Blind selection never rejects a typed target up front; enforce legality when the action
resolves.

**Another player:** `FoWHelper.fogSafeTargetButton(id, style, target)` labels by color with a color chip in fog.
For a longer label, such as "Choose <player>", use `FoWHelper.fogSafeTargetName(target)` with `target.fogSafeEmoji()`.
Use the `(…, target, viewer)` overload when the label must respect what that viewer can see. Put a player into a
button id with `FoWHelper.factionOrColorForButtonId(player)` (the color in fog, the faction otherwise, so non-fog
ids stay as they were) and resolve it with `game.getPlayerFromColorOrFaction`, because custom_ids are readable.
A handler that compares the segment to `getFaction()`, or builds a stored-value key from it, must resolve the
player first. Leader and tech ids name their faction too (`stonebornagentdormant`, `xxchacommander`): in fog put an
index into the same list in the id, and map it back in the handler (see `RevenantLeadersHandler` Lich commander,
`ZephyrionBreakthroughHandler` agent choice). List every player whose existence the actor knows, not only "legal" ones, when the
legality itself is hidden (the transaction partner list does this: all players, gray, by color).

**Tokens:** `FogTokenRemovalService` (`startMahactAgent`, `startFlux`) offers visible tokens, a random one, or a
typed position. Removing a command token from a system out of view is refused under blind activation
(`FOWPlusService.preventRemovingCCFromTile`).

### 4.5 Adjacency

Use `helpers/adjacency/Adjacency` in the direction of whoever acts:
`Adjacency.of(game, player).forMovement() / forVision() / forEffects()`, then `from(pos)`, `into(pos)` or
`either(pos)` (communication only). In fog, one-way links are always on: the acting side needs the link. Under
`HIDE_MAP` and FoW+, adjacency stops at the void and at hyperlanes that do not connect
(`FOWPlusService.shouldTraverseAdjacency`). `FoWHelper.getAdjacentPlayers` and `Player.getNeighbouringPlayers` answer
from the truth, not from the asker's knowledge: their results must not be shown to a player who could not see
them. The `FoWHelper.getAdjacentTiles*` overloads are deprecated.

### 4.6 Slash commands, renders and GM tools

- `FoWHelper.refusesNonGmInFog(game, event)`: GM-only in fog, replies ephemerally and returns true.
- `FoWHelper.canSeeWholeMap(game, event)`: not fog, ended, or a GM in the GM room.
- `ShowGameService.mayShowMap(game, event)` and `renderEventFor(game, event)`: access check and the fogged render
  event for any map image. `renderEventFor` is `@Nullable`: it returns `null` for a full unfogged map (a GM
  outside the game's channels), and callers must handle that.
- Autocomplete and slash-command tile lookups must offer and resolve only positions in view, and answer an
  out-of-view lookup with the same text as an empty position.
- `GMService`: `getGMChannel`, `sendMessageToGMRoom`, `logPlayerActivity`, `postToActivityThread`, `gmPing`,
  `addForcePassWhenButtonForFowGM`.

---

## 5. Recipes

**An effect hits another player.**
```java
String actorText = player.getRepresentationUnfogged() + ", you hit " + target.getRepresentationNoPing() + ".";
String targetText = target.getRepresentationUnfogged() + ", " + FoWHelper.actorOrAnon(game, player, "someone")
        + " hit you.";
FoWHelper.notifyPlayerAndAffectedInFog(game, player, actorText, target, targetText);
```

**The affected player must press buttons.** `FoWHelper.sendButtonsToAffected` (non-fog unchanged, fog sends the
buttons to the affected player and pings them), or `MessageHelper.sendMessageToChannelWithButtons(target.getCorrectChannel(), …)`
in a fog branch. Ping them with `target.getRepresentationUnfogged()` there, which is their own channel. If the actor's
text names a faction card, pass a masked `affectedFogText`.

**Something visible happened in a system.** Placing units with `AddUnitService` pings the system already (fog
only, once per tile per turn). Removing units with `RemoveUnitService`, adding tokens or anything else does not:
```java
FoWHelper.pingSystem(game, tile.getPosition(), "Something stirs in this system.");
```
The text must name no faction, and no color you do not mean to skip (see 4.3).

**A stat changed (TG, commodities, planets, a card played face up).** `pingAllPlayersWithFullStats` or
`pingPlayersDifferentMessages`. Both do nothing outside fog.

**A list of systems to choose from.** Decide whether the effect needs live state. A live fact (ships present, no
other units, an empty system) may only be offered for positions visible now; a static fact (the system exists,
it is an anomaly, it sits on the edge) for known positions. Compute the visible set once per list:
```java
Set<String> visible = game.isFowMode() ? FoWHelper.getTilePositionsToShow(game, player) : Set.of();
boolean offer = !game.isFowMode()
        || (FoWHelper.knowsTile(game, player, pos) && FOWPlusService.canActivatePosition(pos, player, game, visible));
```
Use `FoWHelper.isKnownAnomaly` instead of `tile.isAnomaly(...)` when the anomaly test decides what is listed.
Check the same condition again in the handler that receives the pick, so a stale or crafted id is refused too.

**A faction-specific name reaches another player.** A named agent, hero, faction tech or breakthrough identifies the
faction. In text another player reads in fog, mask it, and keep the name for the owner and outside fog:
```java
String name = game.isFowMode() && !reader.hasLeader(ID) ? "an agent" : "_Veyla, the Arcanum agent_";
```
Agent modules get this from `AgentUse.agentNameFor(reader)`.

**A card or ability "reveals" something to one player.** Send it to that player's cards-info thread or
`getCorrectChannel()`, never to the main channel, and log it for the GM.

**A public trigger window ("anyone may play X now").** Do not offer the window only to players who could
legally play; that tells the presser who holds what. Offer it to everyone or to nobody publicly, and send private
prompts to holders.

**A failure.** If the reason depends on hidden state, fail with `PlanetTargetService.fizzle` (or the same
neutral wording), after deleting the prompt and before mutating anything. Never "X has no planets there", "Y
cannot be targeted", "no legal targets".

**A list that could be empty.** In fog, an empty list is itself information. Keep the Blind Target button so the
prompt still appears.

**Something you cannot make safe cheaply.** Use `game.isFowMode() ? player.getCorrectChannel() :
event.getMessageChannel()` as a best effort, or leave a compact `// TODO: fog leak - <what leaks>` in the method.

---

## 6. Base workflows

Many methods named here are private or package-private. They are landmarks to read and follow, not API to call
from a new component; the API is section 4.

### 6.1 Action phase

**Turn start and end** (`service/turn/`).
- `EndTurnService.endTurnAndUpdateMap` → `pingNextPlayer` → `StartTurnService.turnStart(next)`. The next player
  comes from `findNextUnpassedPlayer` over `game.getActionPhaseTurnOrder()`.
- Fog: the end-of-turn header goes to the player's private channel. `FowCommunicationThreadService.checkNewCommPartners`
  runs, and `pingAllPlayersWithFullStats` tells stat viewers. The map is refreshed only in the GM activity
  thread when `GM_TURN_MAP` is on. With `FOG_QOL_01`, `sendFogTurnSummary` posts to the GM and the player.
- Fog `turnStart`: turn text and buttons go to `player.getPrivateChannel()`, optionally after a private map
  render. No "next up is X" line (that is non-fog only). `game.resetListOfTilesPinged()` resets the per-turn
  system pings. With `FOG_QOL_01`, reminders of unfollowed strategy cards go to each player's cards-info thread.
- `PassService.passPlayerForRound`: in fog only the active player may pass; the message goes to `getCorrectChannel()`.

**Tactical action** (`helpers/ButtonHelperTacticalAction`, `service/tactical/TacticalActionService`).
- `tacticalAction` → `selectRingThatActiveSystemIsIn` refuses non-active players in fog. The ring and tile picker
  is `ButtonHelper.getPossibleRings`. Under blind activation it filters with `canActivateTile` →
  `FOWPlusService.canActivatePosition` and `filterRingButtons`, and adds Blind Tile (`blindTileSelection~MDL` →
  `doBlindActivation`). An empty position becomes a Void tile.
- `ringTile_` → `selectActiveSystem`. Non-fog lists the players present and space cannon coverage publicly. Fog
  sends a private activation notice to everyone who sees the position and resolves on-activation abilities
  privately. Never list who is in the system or who has coverage in fog.
- Movement: `getTilesToMoveFrom` → `finishMovement`. `TacticalActionDisplacementService` edits the unit holders
  directly, not through `AddUnitService` / `RemoveUnitService`, so movement itself pings nothing; observers learn
  of it from the activation notice. Code that moves units outside the active system must ping the systems
  itself. Ships moved into The Void: `FOWPlusService.resolveVoidActivation`.
- Space cannon offence: in fog each player with coverage gets buttons in their own `getCorrectChannel()`.
- Combat: `StartCombatService.combatCheck` → `startSpaceCombat` / `startGroundCombat`. Fog creates a thread under
  each combatant's private channel and spectator threads for players who see the tile. Names come from
  `CombatThreadNames.of` (colors, `-private`). `FOWCombatThreadMirroring.mirrorEvent` copies participants'
  messages and rolls between the threads. New combat text must therefore be safe to mirror: use colors.
- Landing and build: `getLandingTroopsButtons`, `getBuildButtons`, `buildWithTacticalAction`;
  `concludeTacticalAction` sends follow-up buttons privately in fog.

**Component action.** `GamePhaseButtonHandler.componentAction` sends
`ComponentActionHelper.getAllPossibleCompButtons` ephemerally. `resolvePressedCompButton` routes to
`getCorrectChannel()`. A new component that targets other players' planets uses `PlanetTargetService` (see the
atomics spec there).

**Strategy cards.** `PlayStrategyCardService.playSC` always posts the card in the main channel, so **buttons on
it reply into a public channel**. In fog no strategy card thread is created; follows go through
`ReactionService.addReaction` as "(You) …" via `sendPrivateMessageToPlayer`, and the GM log gets "ready for".
With `FOG_QOL_01` follow buttons are offered privately and `FowAutoDeclineService.schedule` auto-declines
players without strategy tokens (`FastScFollowCron`). Pre-decline: `ButtonHelperSCs.preDeclineSC`.

### 6.2 Agenda phase

Flow (`helpers/AgendaHelper`, `helpers/AgendaWhensAftersHelper`, `helpers/AgendaRiderHelper`,
`discord/.../handlers/agenda/`):

1. `flip_agenda` → `AgendaHelper.flipAgenda` → `revealAgenda`. Phase `agendawaiting`. On the first agenda,
   `FowCommunicationThreadService.checkAllCommThreads` opens or closes comms.
2. Whens and afters: queued (`queueAWhen`, `queueAnAfter`, `lockAftersIn`, resolved by `resolveWhenQueue` →
   `resolveAfterQueue`) or legacy (`play_when`, `no_when`, `play_after_`, `no_after`). Pass on all:
   `passOnEverythingWhensNAfters`.
3. Voting: `startTheVoting` (phase `agendaVoting`) → `vote` → `outcome_` / `exhaustForVotes_` →
   `proceedToFinalizingVote` → `resolveAgendaVote_`. Order from `getVotingOrder`. Pre-vote: `preVote`.
4. Outcome: `resolveTime` (phase `agendaEnd`), then `AgendaResolveButtonHandler.resolveAgenda` dispatching to the
   agenda's resolver. Riders pay out in `processRiders`.
5. Next: `flip_agenda` again, or `proceed_to_strategy`.

State: `currentAgendaInfo`, `Game.currentAgendaVotes` (outcome → `ident_votes;…`, where `ident` is the **color in
fog**, faction otherwise, on every path that writes votes; parse idents with `game.getPlayerFromColorOrFaction`), plus stored values (`queuedWhens…`, `preVoting<faction>`, `agendaCount`, …).

Fog points:
- Votes, riders and reacts are anonymous: summaries show "Someone-N" (`AgendaSummaryHelper`); riders use
  `agenda.rider.placedFog`; reacts use `fogReaction`. During voting, the summary goes only to the next voter's
  private channel; the main channel gets "voting started / next voter notified". The full result is posted at
  `resolveTime`.
- `HIDE_TOTAL_VOTES` and `HIDE_VOTE_ORDER` are applied in `getVoteCountMessage`. `HIDE_TOTAL_VOTES` hides how many
  votes players have available; the per-outcome totals in the summaries stay visible by design. Elect Planet votes use the
  planet-target rules (`fogPlanetOutcomeButtons`, `PlanetTargetSpec.alwaysInclude` keeps outcomes already voted
  for).
- Comms: `ALLOW_AGENDA_COMMS` opens managed comms to everyone during the agenda phase (forced off by FoW+).
- New agenda text is i18n: keys in `src/main/resources/i18n/messages/agenda.properties`, rendered through the
  helpers in `AgendaHelper` / `handlers/agenda/AgendaTexts`.
- Elect Relic votes list only relics of holders whose stats the voter can see, plus outcomes already voted for
  (`AgendaRiderHelper.getRelicOutcomeButtons(…, viewer)`). If that list is empty, the voter gets an Abstain button.
  Riders and ties still list every relic (`getAgendaButtons` has no viewer yet).
- Ability buttons on the resolve message (Filibustered Legislation, Veiled Networking) stay in the main channel,
  because each Decline edits that message to show the next step. In fog their labels are neutral ("Use Ability"),
  and the text says only "A player may use an ability". Do the same for any new button that must sit in a shared
  chained message: mask the label and text rather than moving the button.
- When you add an agenda resolver or rider: name winners and losers by color in public, send per-player effects
  to `getCorrectChannel()`, and never post faction-specific card names to the main channel.

### 6.3 Trade (transactions)

One code base, `helpers/TransactionHelper`, with two flows selected by `useNewTransactionModel`
(`FOWOption.NEW_TRANSACTIONS` in fog, on in the Standard preset; `game.isNewTransactionMethod()` otherwise).

- Start: `/transaction start` or the `transaction` button → partner picker (`getPlayersToTransact`) →
  `transactWith_` → `startTransaction`.
- Legacy direct-send: `transact_` → `send_` → `resolveSpecificTransButtonPress(…, oldWay=true)` →
  `finishTransaction_` (pillage, Hacan, convoys, Lie in Wait).
- Offer/accept: `newTransact_` → `offerToTransact_` (stores `sending<f>_receiving<f>_<Type>_<detail>` items) →
  `sendOffer_` → `acceptOffer_` → `acceptTransactionOffer`, which replays each item through
  `resolveSpecificTransButtonPress(…, false)`. Also `rescindOffer_`, `rejectOffer_`, `endTransaction_`.
- Direct slash sends: `commands/player/SendTG`, `SendCommodities`, `SendDebt`, `commands/cardsac/SendAC`,
  `commands/cardspn/SendPN` (under `discord/interactions/`); fragments via
  `RelicHelper.sendFrags`; promissory notes via `service/transaction/SendPromissoryService`.
- Who may trade: `canTheseTwoTransact` (neighbours, convoys, Guild Ships, space stations, …).
  Commodities become trade goods unless the two are allied.

Fog points:
- The partner list shows **every** player, by color, all gray, so it does not reveal neighbours; the neighbour
  warning is skipped.
- Pickers for a partner whose sheet the player cannot see (`canSeeSheet`) show a fixed number of blind buttons
  (`BLIND_*`) instead of the real contents. Uncoverable offers are refused at accept time
  (`refuseUncoverableOffer`), not at offer time.
- Offers go to the receiver's cards-info thread plus a pointer in their comms or private channel
  (`postFogOfferPointer`); no public table-talk post. Ratified trades: `announceFogRatification` to the two
  traders, `notifyObserversOfRatifiedTransaction` to each third party who can see at least one trader, with a
  per-viewer summary ("someone", item categories only). Third parties who see neither trader hear nothing.
- The legacy direct-send flow puts the partner in its ids with `factionOrColorForButtonId` (`transact_*`, `send_*`,
  `resolveDMZTrade_`) and tells third parties who can see a trader what was sent, through
  `pingPlayersTransaction`.
- Promissory notes travel "face down" unless they go to a play area (`reportSentProm`).
  `HubrisAllianceRule.refuses` refuses Alliance to a Hubris holder in fog instead of hiding the button.
- Pillage: the prompt goes to the Mentak player privately and names the target by color.
  `OPTIONAL_PILLAGABLE_TG` covers optional trade-good gains from other components, not transactions.
- New tradable item: add it to both pickers (with a blind variant), to `resolveSpecificTransButtonPress`, to the
  observer summary and to `LEGACY_SEND_CATEGORIES_FOR_FOG_OBSERVERS` (the legacy third-party ping); build button
  ids with `factionOrColorForButtonId`.

### 6.4 Communication

- **Managed comms** (`FOWOption.MANAGED_COMMS`, `service/fow/FowCommunicationThreadService`): partners are
  neighbours, space stations and 30k transaction partners; Guild Ships count only under anonymous comms
  (`getCommPartners`). Invite flow `fowComms_` →
  `fowCommsSuggest_` → `fowCommsAccept_` creates a "Color ↔ Color" private thread. `validateCommPartners` marks
  lost partners. Rechecked at strategy-phase start, agenda start, ring spins and system swaps.
- **Anonymous comms** (`ANONYMOUS_COMMS`, `service/fow/AnonymousCommsService`, replaces managed comms): an inbox
  thread and one thread per partner under each player's own private channel. `MessageListener.handleAnonymousComms`
  → `handleMessage` → `relay` checks `canTalk`, strips mentions, posts to the receiver and notifies the inbox
  (rate-limited). Thread names use `CommsColorMarker`.
- **Whispers** (`/fow whisper`, or typing `to<color> message`): `WhisperService.sendWhisper`. In fog the sender is
  shown by color only and delivered privately. The sender's confirmation ends with the same neutral note for every
  target ("whisper only to your neighbours"); the bot never says whether the target is a neighbour, which would be
  an oracle.
- **Bot-to-player**: see sections 3 and 4.3. Bot text that mentions a third player in a comms or private channel
  uses colors; anything a relayed player writes is theirs.
- Code that adds a new way for players to reach each other must respect the comms options: no pings across
  players in fog, no thread whose name or member list reveals a faction, and the agenda lockout.

---

## 7. Known gaps (do not copy these patterns)

- `PlanetTargetLeakGuardTest.KNOWN_LEAKS` lists planet pickers that bypass `PlanetTargetService`. Beans Hand of
  the Emperor still shows the other player's planets in fog. Move one to `PlanetTargetService` and remove its
  entry; Bloom Sporefall, Starter Culture, Netrunners Emotet and Theodisi Minister of Relations are worked examples
  (a per-player spec, owner resolved with `PlanetTargetService.ownerFromSegment`). For "a planet some other player
  controls" without a fixed owner, use `BlindSelectionService.TBD_FACTION` as the owner segment with
  `requiringController()` (Partisans, Nomadic Traders).
- `XxchaAgent`: a copy through Yssaril still lists the target's exhausted planets, because Blind Target ids cannot
  carry the `~cc` copy flag (TODO in the class).
- `XinPnHandler` (Statecraft Mentor) parses its planet id by hand instead of using `resolve` / `fizzle`.
- A fog player with no private channel **and** no GM room gets their `getCorrectChannel()` messages in the main
  channel. The bot logs one warning per seat; the GM has to create the channel.
- `FoWHelper.isPrivateGame(game, event)` is not fog-gated (see section 2); gating it would change normal games.
- Movement through `TacticalActionDisplacementService` pings nothing on its own (see 6.1); changing that is a
  gameplay decision, not a leak fix.
- `grep -rn "TODO.*fog" src/main/java` lists the rest.

---

## 8. Checklist and tests

Before you finish a change that touches a component:

- [ ] Every new message has a deliberate destination (section 3), and the non-fog destination is unchanged.
- [ ] Other players are named with a fog-safe form; `…Unfogged()` appears only in the subject's own channel or
      for the GM.
- [ ] No faction id of another player in a custom_id, select value or thread name in fog
      (`factionOrColorForButtonId`, `TBD_FACTION`).
- [ ] Faction-specific card and leader names are masked in text another player reads in fog.
- [ ] System lists offer live facts only for positions visible now, and the handler checks the pick again.
- [ ] Planet targets go through `PlanetTargetService`; position targets through `BlindSelectionService`; player
      targets through `fogSafeTargetButton`.
- [ ] Hidden-state legality fizzles at resolution; no "no legal target" or "cannot target" text.
- [ ] Lists and trigger windows do not change shape based on hidden state.
- [ ] Visible board changes ping the system; stat changes ping stat viewers; the GM gets the unfogged log.
- [ ] Specific `FOWOption`s are checked rather than FoW+; new optional behaviour is behind an option or
      `FOG_QOL_01`.
- [ ] Handlers that change state keep `save = true` (it picks the write lock).

Tests:
- Fog unit tests live in `src/test/java/ti4/service/fow/`. Copy the setup from `PlanetTargetServiceTest`,
  `BlindSelectionServiceTest` or `FogViewerTest` for a fog game with seats and tiles.
- `PlanetTargetLeakGuardTest` catches hand-rolled planet button loops and streams; add to its `ALLOWED` set only
  with a reason, and to `KNOWN_LEAKS` only for a real leak you are not fixing now.
- `FoWHelperTest` covers `isNamedInPing` and the ping helpers' non-fog no-op; `ArgRenderTest` covers the
  `PlayerForm` fog renders.
- `TextAsLogicGuardTest` catches logic on display text, which fog wording would break.
- Suggest a testbed check for the developer: presets can set `"fog"` (see
  [TESTBED_AGENT_GUIDE.md](TESTBED_AGENT_GUIDE.md)). Do not write testbed files unless asked.
