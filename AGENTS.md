# AGENTS.md

Reference notes for agents working on this Discord bot. Keep Discord's API limits in
mind whenever generating message content, embeds, buttons, select menus, or modals —
exceeding them causes the message send to fail (or, for button labels, silent truncation).

## Comments

**Do not write comments in production code.** Code under `src/main/java` should be
self-documenting: express intent through method and variable names, small focused
methods, and early returns rather than through prose explaining what the code does.

- If a block of code needs a comment to be understood, extract it into a
  well-named method instead.
- Do not add Javadoc, inline `//` notes, section banners, or "explain the change"
  comments to production code.
- Do not add comments to code you are only touching incidentally, and leave
  existing comments alone unless the code they describe is being removed.

**Exceptions**:
- test code (`src/test/java`), where comments explaining scenario
  setup, non-obvious assertions, or the reason a case exists are welcome.
- Clear To-Do cases. Where there is a non critical bug or the suspicion of one.
  So it can be found at a later moment, or when someone wants to use similar code or wants to modify code touching the suspected code. Keep this information compact and condense.

## Tests

**Do not widen a method's visibility just so a test can call it.** A `private` method made package-private
(or `public`) for a test is a smell: it exposes an implementation detail and ties the test to it.

- Test through the entry point production code uses, such as the `@ButtonHandler` method, and assert on what it
  does: game state, or the messages and buttons it sends (`mockStatic(MessageHelper.class)`).
- If that is too awkward, the logic probably belongs in its own class with a real interface. Extract it and test that.

## Discord limits

### Slash commands
| Thing | Limit |
| --- | --- |
| Slash commands per app (per guild, and globally) | 100 |
| Subcommands per command, or per subcommand group | 25 |
| Subcommand groups per command | 25 |
| Options per command or subcommand | 25 |
| Choices per option | 25 |
| Autocomplete suggestions per response | 25 |
| Command name | 32 |
| Command description | 100 |
| Option name | 32 |
| Option description | 100 |

Subcommands, subcommand groups and top-level options all share the **same 25 slots** on a
command — in Discord's model they are one list, not three separate budgets.

### Messages
| Thing | Limit |
| --- | --- |
| Message content | 2000 characters (4000 with Nitro) |
| Embeds per message | 10 |
| Total embed characters (all embeds combined) | 6000 |
| Files / attachments per message | 10 |

### Embeds
| Thing | Limit |
| --- | --- |
| Title | 256 |
| Description | 4096 |
| Fields | 25 |
| Field name | 256 |
| Field value | 1024 |
| Footer text | 2048 |
| Author name | 256 |

### Buttons & action rows
| Thing | Limit |
| --- | --- |
| Buttons per action row | 5 |
| Action rows per message | 5 |
| Total buttons per message | 25 (5 rows × 5) |
| Button label | 80 characters |
| Button `custom_id` | 100 characters |

### Select menus
- A select menu takes up an **entire action row** (1 per row, so max 5 per message).

| Thing | Limit |
| --- | --- |
| Options per select menu | 25 |
| Select menu `custom_id` | 100 |
| Placeholder | 150 |
| Option label | 100 |
| Option value | 100 |
| Option description | 100 |

### Modals
| Thing | Limit |
| --- | --- |
| Title | 45 |
| Components (action rows) per modal | 5 |
| Text input label | 45 |
| Text input value (max length setting) | 4000 |
| Text input placeholder | 100 |
| Modal `custom_id` | 100 |

### Mixing note
A single action row can hold **either** up to 5 buttons **or** one select menu — not both.

## Codebase notes

- **Button labels are auto-truncated.** `Buttons.of(...)` in
  [Buttons.java](src/main/java/ti4/discord/interactions/buttons/Buttons.java) logs a
  warning and truncates any label longer than **80** chars to `77 chars + "..."`. Don't
  rely on this for intentional shortening — prefer concise labels, and keep the
  `custom_id` (the `id` argument) within the **100**-char limit yourself, since that is
  not auto-truncated and an over-length id will fail the send.
- **Parent commands are capped at 25 subcommands, and several sit exactly at the cap.**
  Adding a 26th makes JDA throw `Cannot have more than 25 subcommands for a command!` from
  [ParentCommand.buildCommandData](src/main/java/ti4/discord/interactions/commands/ParentCommand.java)
  — client-side, while building the command, before any request reaches Discord. On
  2026-09-20 that throw aborted registration of every command and skipped `guilds.add(guild)`,
  which emptied the whitelist, and the bot left every server it was in. Registration now runs
  through [GuildCommandRegistration](src/main/java/ti4/discord/GuildCommandRegistration.java):
  a command that fails to build is skipped with a critical alert, the others still register,
  a rejected bulk update alerts too, and `JdaService.startBot` always keeps the guild
  whitelisted. The skipped command still vanishes from Discord, so `SlashCommandLimitsTest`
  keeps failing the build first. Before adding a subcommand, check
  the parent's current count — if it is full, put the command under a different parent
  rather than freeing a slot.
- **Regenerate the command catalogue after changing slash-command text.** After adding, removing or renaming a
  slash command, subcommand or option, or changing any description or choice name, regenerate
  `src/main/resources/i18n/commands.properties` with
  `mvn -q -B test -Dtest=CommandsBundleDumper -Dcommands.bundle.write=true -Dsurefire.failIfNoSpecifiedTests=false`;
  `CommandsBundleDriftTest` fails the build until you do.
- **Reach Spring beans through a static `getBean()` on the bean's own class.** Non-Spring
  code (static helpers, listeners, commands) should call `MyService.getBean()`, not
  `SpringContext.getBean(MyService.class)` directly. Give the service
  `public static MyService getBean() { return SpringContext.getBean(MyService.class); }`
  (see `SavedBotMessagesService.getBean()` or `GameMessageService.getBean()`). Use this for
  new code and when touching existing call sites.
- **The AI player is segregated in `ti4.ai`.** Everything for the bot-controlled seat
  (see [AI_PLAYER.md](AI_PLAYER.md)) lives under `src/main/java/ti4/ai/**`, including its
  `/ai` command and `@ButtonHandler`s. Code outside that package may reference it only at
  the seams listed in `AiSegregationTest`, which fails the build otherwise. Prefer solving
  AI needs from inside `ti4.ai` (polling `ManagedGame`, diffing game state, pressing the
  real buttons) over adding hooks to engine code; if a seam is truly needed, keep it a
  one-liner or a small generic improvement and add it to the test's list in the same change.
- **Draw game randomness from `RandomHelper.current()`.** Dice, deck shuffles, random picks
  and every other random outcome go through
  [RandomHelper](src/main/java/ti4/helpers/RandomHelper.java): `RandomHelper.current()`
  (e.g. `Collections.shuffle(deck, RandomHelper.current())`, `RandomHelper.current().nextInt(1, 11)`),
  `isOneInX` or `pickRandomFromList`. Never call `ThreadLocalRandom.current()`, `new Random()`
  or `Math.random()`, or shuffle without a `Random`. A thread can be seeded so a game replays
  the same; unseeded, `current()` is `ThreadLocalRandom`, so nothing changes in production.
  Map rendering is the one exception: it uses `RenderRandom`. Move old call sites over when
  you touch them.
- **Read game time from `GameClock.currentTimeMillis()`** ([GameClock](src/main/java/ti4/helpers/GameClock.java))
  when the time is stored in the game or decides what happens (save stamps, game creation, turn changes, agenda
  flips, the AI's own time windows). It is the wall clock unless a thread sets its own clock: self-play sets its virtual clock, so a seed
  replays the same game however fast the machine runs. Logging and timing measurements can stay on the wall clock.
- **Agents, genomes and homebrew agents live apart.** Official agents are modules under
  `ti4.service.leader.agent.modules`. The agent core in `ti4.service.leader.agent` and those modules never name
  Twilight's Fall, genomes or homebrew. Genomes (Twilight's Fall and TK Nova) live in
  `ti4.service.leader.genome` and lean on agent modules. Homebrew agents live in
  `ti4.service.leader.agent.modules.homebrew`. `ti4.service.leader.LeaderAgents` is the only place that lists all
  the catalogs, and `AgentSegregationTest` fails the build when the core or an official module mentions them.
- **Keep new features fog safe.** Fog of War games must not leak factions, identities or hidden state
  to other players. Before writing new messages or buttons, make some effort to use the fog-safe
  helpers in [FoWHelper.java](src/main/java/ti4/helpers/FoWHelper.java) (`actorOrAnon`,
  `fogSafeTargetButton`, `identityOrColorIfCanSeeStats`, `notifyPlayerAndAffectedInFog`, …) and
  `Player.fogSafeEmoji()` / `getFactionEmojiOrColor()`. If none of them fits, suggest a cheap best-effort
  fix (e.g. `game.isFowMode() ? player.getCorrectChannel() : event.getMessageChannel()`). If even that
  isn't feasible, leave a compact TODO in the method saying what leaks, so it can be made fog safe later.
  [FOG_AGENT_GUIDE.md](FOG_AGENT_GUIDE.md) has the full fog and FoW+ API, recipes, and the action, agenda,
  trade and communication workflows.
- **Ask adjacency through `ti4.helpers.adjacency.Adjacency`, in the direction of whoever acts.**
  `Adjacency.of(game, player).forMovement() / forVision() / forEffects()`, then `from(pos)` (what pos reaches),
  `into(pos)` (what reaches pos) or `either(pos)` (communication only). Links can be one-way, so the acting side
  needs access: a PDS covers T when `into(T)` holds its system, ships move along `from(origin)`. Abilities that say
  "neighbor" use `Player.getAbilityNeighbours()`. The `FoWHelper.getAdjacentTiles*` overloads are deprecated.
- **Never ping other players into a private cards-info thread.** A player's `#cards-info` thread
  (`getCardsInfoThread()`) is private: it shows their hand and secrets, and pinging someone in it adds them
  to the thread. Buttons pressed there reply there by default, so when a message is for another player
  (or is something everyone should see, like an agent being exhausted), send it to
  that player's `getCorrectChannel()` instead (the actions channel, or their private channel in Fog of War). Agent
  modules get this from `AgentLifecycle.deliver`; elsewhere, check
  `event.getMessageChannel().getType() == ChannelType.GUILD_PRIVATE_THREAD`.
- **Logic never reads display text.** The bot is being localized, so button labels, message content,
  embed titles and display names put in custom ids will not stay English. Decide behaviour from a
  custom_id marker, a `GameMessageType` tag or a stored value, never from the text a player sees. When
  you change an existing text check, keep the old one only as a small named legacy fallback for buttons and
  messages already posted in live games. `TextAsLogicGuardTest` fails the build when a file gains a new
  label, message-content or embed-title comparison; its allowlist is
  `src/test/resources/text_as_logic_allowlist.txt`.
- **Domain vocabulary lives in [GLOSSARY.md](GLOSSARY.md).** Use its terms in code, messages and
  PR text, and check it for TI4 rules, table slang (wash, plastic, guac, X-1) and Discord surface
  names. Add new terms there when you introduce a domain concept.
- **The published TI4 rules live in [docs/rules/](docs/rules/README.md).** Living Rules Reference
  text by topic, rulings per card type and per faction (files named by bot faction alias), setup,
  Thunder's Edge rules and the designer FAQ. Grep it before implementing or changing rules logic,
  and cite rule numbers as "LRR 41.2". Its README lists which source wins when they disagree.
- **Component-specific rules live in [COMPONENT_RULES.md](COMPONENT_RULES.md).** Open it only
  when your change touches a component listed below; otherwise skip it.
  - Border anomalies: any file or class named `BorderAnomaly*` or `border_anomal*`.
  - 30k Content Lab cards: source `thirtyk`, files or classes named `thirtyk` / `ThirtyK*`, card ids
    ending in `30k` or `jmsc`.
  - Wormholes: `WormholeModel`, wormhole tokens or attachments, `Tile.getWormholes`, `WormholeRule`
    in `ti4.helpers.adjacency`.
- **Charts: draw them with `ti4.image.chart`, never with hand-drawn Graphics2D.** Build a `BarChart`, `ScatterChart`
  or `LineChart` (or an `IconTable` for a faction table) and render it with `Charts.render` / `IconTableRenderer.draw`;
  encode with `ImageEncoder.forDiscord`, since a starfield PNG is ~2 MB and a WebP ~150 KB.
- **New player-area blocks: add them to `CardStrip.BLOCKS` or the `RightBlocks` rows as usual, as a method reference.**
  The opt-in V2 player area (fog view styles) reads those lists and shows every block it does not redraw itself as a
  small tile of the classic drawing, captioned from the method name (`HallowedTokens::draw` → "Hallowed tokens").
  Nothing else needs touching. Optional: a nicer caption in `ClassicBlocks.CAPTIONS`, or a method name in
  `ClassicBlocks.REDRAWN_BY_V2` when V2 gets its own look for it. Renaming a method listed there fails
  `ClassicBlocksTest`. Things drawn outside those lists (header line, planet cards, unit sheet) do not reach V2.
- **Localization (i18n).** The translation layer in `ti4.i18n` is dark (English only) until a flow is migrated.
  - Bot text for a migrated flow goes in `src/main/resources/i18n/messages/<area>.properties`, keyed
    `<area>.<flow>.<sentence>`: one whole sentence per key, never a fragment, and English text is never a key.
    An optional clause goes inside its message (`{moved, select, yes{ (from {origin})} other{}}`), not in a key of its own.
    Pick the branch with `Arg.yesNo(moved)`, `Arg.spaceOrPlanet(inSpace)` or a plain code (`"queue"`): codes that players never see
    and that stay the same in every language.
    `common` is only for text used in several areas; homebrew text goes in `homebrew`. Search the bundles for the English
    text first and reuse its key. Name the flow after the feature or component, never a Java class or a catch-all like
    `game`, and end button labels with `.button`. Put the player inside the sentence (`{player}, please choose ...` with
    `withPlayer`, or `Arg.player(p2, PlayerForm.X)` for other names) instead of joining text onto `getRepresentation()`.
    `MessageKeyHygieneTest` fails the build on duplicates, such names, half sentences and raw player text.
  - Build text through `Msg` / `Arg` (`msg.build(game)`, `msg.build(player)` or `msg.build(lang)`), never Spring `getMessage`. Pass a `Msg` as an argument of another `Msg` instead of building it first; it is built in the same language. Use `Msg.EMPTY` for an optional part that is absent.
    Do not add private `text` / `build` / `withPlayer` wrappers: use `msg.build(...)`, `msg.withPlayer(player, form)`
    for a `{player}` argument, `Buttons.green(id, msg, game)` (or a `Player`), and
    `MessageHelper.sendMessageToPlayerCardsInfoThread(player, msg, buttons)`.
    Use `Plural` for counts in migrated code; `#` groups digits (1,000), so counts that can reach 1000 need
    `{count, number, ::group-off}`.
  - In patterns write a literal apostrophe as `''` and quote literal braces (`'{'`); a leading space needs `\u0020`.
  - Never edit `*_ru` or any other non-English bundle: missing keys fall back to English. The maintainer supplies
    translations.
  - `BundleIntegrityTest`, `UsedKeysTest` and `DiscordLimitsI18nTest` fail the build on a broken pattern, a missing key
    or an over-long label. Checks of translated text run only with `-Plocalization-tests`.
  - Never put display text in a `custom_id` or select value. The actions channel and the
    game threads (map, cards info, draft bag, combat, strategy cards, undo, fog) are named in the game's language. Their
    words live in `DiscordLanguageConstants`; build and recognise names only through `ActionsChannelNames`,
    `GameThreadNames`, `CombatThreadNames` and `StrategyCardThreads`. The `-private` ending never changes: fog checks
    read it. Fog names use English colors. Other channel names stay English. Never localize `Constants` or slash option names.
  - Show a color with `Arg.color(player.getColor())` in a `Msg`, or `Player.getColorDisplayName()` / `getColorEmojiWithName()`.
    `getColor()` is the English id: use it for logic, custom ids and stored values, never as text. Translated names live in
    `data/i18n/<lang>/colors` and must be one word, since players type them in whispers.
  - Pass `Game`/`Player` explicitly, also inside `.queue()` callbacks and cron jobs; there is no ThreadLocal locale.
  - Never call `Locale.setDefault`; pass `Locale.ROOT` (or the target `Locale`) to case changes of output text.

### Testing of new functionality and/or bug fixes
The repo includes a testbed: a developer-only feature for testing on a live Discord dev bot
run by the developer. It sets up games with virtual seats and drives them through JSON
scripts, presets and shortcuts under `src/main/resources/data/testbed/`. See
[DEVELOPER_TESTBED.md](DEVELOPER_TESTBED.md) and [TESTBED_AGENT_GUIDE.md](TESTBED_AGENT_GUIDE.md).

- Do not create or edit testbed scripts, presets or shortcuts unless the developer explicitly
  asks for it, or a private instruction set from the developer allows it.
- You may suggest that a change would benefit from a testbed check.
- This rule covers only the testbed. Writing JUnit tests in `src/test/java` and running the
  normal Maven build (including `TestBedDataTest`) are always allowed and encouraged.

