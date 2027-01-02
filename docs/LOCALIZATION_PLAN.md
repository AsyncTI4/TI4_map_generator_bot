# Localization Plan: Russian First

Status: proposal. Target file: `docs/LOCALIZATION_PLAN.md`.

Sources: six read-only surveys of `master` (message pipeline, components, slash commands, game data, image rendering, locale storage), three design proposals (incremental, clean architecture, risk-first), and a critic's spot-check of the current branch. Every count comes from those. A count marked "est." is a grep upper bound, and the grep is named. Different surveys used different regexes, so some counts differ slightly (for example 9,700 vs 9,835 MessageHelper sends). All paths are under `src/main/java/ti4/` unless stated otherwise.

---

## 1. Goal and scope

**Goal.** A table can play a full AsyncTI4 game in Russian. That covers the shared channels, the buttons, each player's private surfaces, the slash-command picker, `/help` and the map labels. Anything not yet translated falls back to English, never to broken output. A second language later needs new files only, with no Java changes.

**In scope for v1 (Russian):**
- Cyrillic names, descriptions and choice labels for player-facing slash commands and game creation.
- The `/help` text files.
- Whole-sentence message templates and button labels for the high-traffic flows: turn, strategy cards, tactical action and production, combat, action cards and Sabotage, exploration, status and scoring, agenda, transactions, cards-info headers, and cron auto-pings.
- Russian plural handling and Russian number formatting.
- A Cyrillic-capable font for images, plus about 60-80 drawn image labels.
- Names and short names of official components, through an id-keyed overlay. See §7 for the recorded approval and sources.
- Search and autocomplete that accept Cyrillic input.

**Out of v1, possibly for good:**
- All other homebrew content: about 6,460 of about 8,062 data entries (about 80%), and about 1.07M characters of rules text. Homebrew authors can opt in later with their own overlay files. Exception (2026-12-26): Discordant Stars, Uncharted Space and Absol's agendas have published Russian print files. Their names and rules text live in `homebrew_*.json` overlays next to the official `component-names.json`. A Russian name shared with an official component always resolves to the official one. Where the printed Russian card has different rules than the bot's component, only the name is translated. Absol's relics, technologies and units have no Russian print file: they reuse the official Russian name and keep English rules text. Action Card Deck 2 has no Russian print file: its overlay (`homebrew_rework_action_deck_2.json`, 2027-01-02) is a best effort built from the wording of the official and Discordant Stars cards, open to correction by Russian-speaking players. Character names in its flavour text follow the official Russian cards and lore. Homebrew message flows stay English.
- Our own translations of lore, quotes and flavour text (about 239k official characters). It adds nothing to play. The official Russian lore is included since 2026-12-28: the translator gave the project the official translations, and they come from the Russian reference workbook. Card, planet and event texts are in the overlays' `flavorText` fields, faction lore and quotes in `lore` and `quotes`. The workbook has no Russian lore for the Council Keleres, Last Bastion, Deepwrought Scholarate, Firmament and Ral Nel, and only a short one for the Crimson Rebellion. Nothing displays faction lore, quotes or event flavour text yet, so the website export leaves them out.
- Channel and thread names (§3.9).
- Admin, bothelper, developer and testbed output, `BotLogger` output and bot presence strings.
- Pre-rendered art with English baked in: tiles, `strat_cards`, `hover_images`, `quick_reference`, and the 1,208 `imageURL` card scans.
- Localized website (asyncti4.com) payloads. The web data carries ids and the game's language, and the site translates itself from `translationsRu.ts` ([WEBSITE_INTEGRATION.md](../WEBSITE_INTEGRATION.md#translated-game-data)).
- Games with AI seats. These stay English until the AI branch stops matching English labels.
- Typed text commands (whisper `to<color> `, `endofround`, `[DELETE]`). These stay English and `/help` says so (§3.9).

---

## 2. Current state

There is no i18n infrastructure. `grep -rlE "setNameLocalization|setDescriptionLocalization|LocalizationFunction|ResourceBundle|MessageSource" src/main/java` returns 0 hits. `pom.xml` has no ICU4J, and JDA is 6.7.0 (`pom.xml:19`). `DiscordLocale` appears only in the testbed stub (`service/testbed/TestBedPress.java:28,424`). Neither `Game` nor `Player` has a language field. Every player-facing string is an English literal built where it is sent. No code uses `Collator`.

| Surface | Scale (est., source grep) | Key files |
|---|---|---|
| Message sends | about 9,700-9,835 `MessageHelper.(send\|reply\|edit)` calls in about 1,465 files. Top methods: `sendMessageToChannel` 4,984, `sendMessageToChannelWithButtons` 2,699, `sendMessageToEventChannel` 638, `sendEphemeralMessageToEventChannel` 379. Direct JDA sends that bypass the funnel: `.sendMessage(` 137, `.reply(` 38, `.editOriginal(` 34 | `message/MessageHelper.java` (funnel `splitAndSentWithAction` :705-768), `message/componentsV2/*` |
| Prose literals | 90,034 string literals. 26,039 look like prose, 20,820 of them unique. About 12-18k unique strings likely reach Discord | all of `ti4` |
| Fragment assembly | 1,460 `getRepresentation*(...) + " literal"`, 364 `msg += "..."`, 1,783 `.append("literal")`, 884 `new StringBuilder`, 334 `String.format` | e.g. `helpers/ActionCardHelper.java:926-945` |
| Plurals | 188 `StringHelper.pluralize`, 317 hand-written `== 1 ? "" : "s"`, 75 `"(s)"`. `ordinal()` handles English only | `helpers/StringHelper.java:46-58` |
| Buttons | 5,642 `Buttons.(green\|red\|blue\|gray\|rgToggle)(` calls in 818 files. 877 references to about 70 static constants. 2,664 calls have a purely literal label (1,877 unique, mean 18.9 chars). About 1,205 labels embed names from data | `discord/interactions/buttons/Buttons.java` (constants :35-128, `makeButton` :261-279 truncates at 80) |
| Selects / modals | 29 `StringSelectMenu.create`, 73 `setPlaceholder`, 58 `Modal.create` in 33 files, 60 `TextInput.create`, 96 `Label.of` | `MatchmakingButtonHandler.java:805-830`, `ListSetting.java:185`, `ComponentPanel.java:169` |
| Slash commands | about 70 parent commands, about 604 subcommands, 1,111 `new OptionData(`, about 74 static choice calls, 434 autocomplete options. About 1,900 short strings, about 50 KB | `ParentCommand.java` (register :70-75), `SlashCommandManager.java`, `ContextCommandManager.java`, `discord/JdaService.java:408-427`, `AutoCompleteProvider.java` |
| /help | 13 files, 31,539 bytes. About 201 `/word word` command references in them, plus about 197 in Java literals | `src/main/resources/help/*.txt`, `HelpCommand.java:47` |
| Game data | 1,602 official entries (base, pok, codex1-4, thunders_edge, twilights_fall). About 213k chars of rules text and names (about 132k of that for base, PoK and the codices), and about 239k chars of flavour text. 6,460 homebrew entries. 559 `Mapper.getX(..).getName/getText/getRepresentation*`, 334 `getRepresentationEmbed(` | `model/Mapper.java:132-221`, `model/*Model.java`, `src/main/resources/data/**`, `resources/alias/*.properties` (19 files, 1,171 lines) |
| Images | 47 raw `drawString(` calls in 22 files (`grep -rnoE "drawString\(" src/main/java/ti4`), all in `ti4.image`. 94 `OutlinedText.draw*`. `Fonts.ti(` has 165 references in 66 files. 40 `stringWidth`. About 60-80 drawn literal labels. `Slider_TI4.ttf` has **0 of 64** basic Cyrillic letters | `image/io/Fonts.java`, `image/draw/OutlinedText.java`, `image/draw/VerticalText.java`, `image/map/*`, `image/playerarea/*` |
| Destinations | `getCorrectChannel()` 3,492, `event.getMessageChannel()` 2,263, `getCardsInfoThread()` 896, `getMainGameChannel()` 461, `getPrivateChannel()` 134, about 478 ephemeral | |
| Text read back as logic | 21 `getContent(Raw\|Display\|Stripped)().…(contains\|startsWith\|equals\|endsWith)` checks (`grep -rnE "getContent(Raw\|Display\|Stripped)\(\)\.(toLowerCase\(\)\.)?(contains\|startsWith\|equals\|endsWith)"`). 80 `getLabel()` uses, 25-28 of which drive behaviour. 232 literal `"deleteButtons"` occurrences (`grep -rnoE "\"deleteButtons\""`), told apart by label. About 26 literal card-name comparisons. 19 `getText()/getWindow()/getTarget()` text checks. Names of channels, threads and embed titles are used as lookup keys (§3.9) | `MessageHelper.java:795` `isTurnButtonMessage`, `DeleteButtonsButtonHandler.java:85-236,476-565`, `AgendaHelper.java:239-241`, `ButtonHelperSCs.java:1710,1907,1979`, `ActionCardButtonHandler.java:70-72`, `IdentityBlock.java:86-88` |
| Locale-sensitive formatting | 860 `.toLowerCase()/.toUpperCase()` calls with no Locale (`grep -rnoE "\.to(Lower\|Upper)Case\(\)"`). 334 `String.format`. 54 `%.Nf` or DecimalFormat. 14 `TimeFormat` or `<t:` timestamps. 56 `compareToIgnoreCase` or `Comparator.comparing(...getLabel\|getName)` sorts | all of `ti4` |
| Search | `FindService` strips `[^a-z0-9]+` from queries (`discord/interactions/commands/search/FindService.java:26,200-207`). `*Model.search` uses English `toLowerCase` matching (e.g. `AbilityModel.java:135`). 324 `AliasHandler.resolve*` call sites, English aliases only | |
| Cron | 26 cron classes. `AutoPingCron`, `FastScFollowCron` and `TechSummaryCron` send through MessageHelper. `EndOldGamesCron` and the autoping service also post. None has an event or user | `cron/*` |
| AI player (branch `claude/ai-player-nekro-72bbce`, not re-verified) | 67 English label constants in 23 files, 51 label references, 47 `prompt.content()` text matches. Re-measure when Phase 1 starts | `ai/perception/PromptButton.java:19` and others |
| Preference storage | `UserSettings` is a JSON blob, so a new field needs no DDL. Per-game settings follow the `injectRulesLinks` path through 6 files | `UserSettings.java`, `GameProperties.java:109`, `GameSaveService.java:643`, `GameLoadService.java:660`, `ManagedGameState.java`, `GameEntity.java:119`, `spring/service/persistence/GameEntityMapper.java:20` (`MAPPING_VERSION = 2`) |

---

## 3. Key decisions

### 3.1 Recommended design and why

The plan takes its **ordering and safety model from the risk-first proposal**. Logic is decoupled from text first, games default to English and can opt into Russian on any server, and shared channels never use a per-user language. It takes its **core abstractions from the clean-architecture proposal**: a typed `Msg`/`Arg` value rendered late at the destination, a single `Lang` resolver, an id-keyed data overlay, and a `SupportedLanguage` enum, so language 2 needs files only. It takes its **first visible deliverable and contributor workflow from the incremental proposal**. Slash-command descriptions and `/help` ship early, English fallback is always on, and coverage grows under a ratchet, so no contributor ever has to write Russian.

Alternatives considered and rejected:
- **Translate in the MessageHelper funnel.** Text that reaches `splitAndSentWithAction` is already a finished English sentence built from fragments, so it cannot be translated reliably. About 209 direct JDA sends also bypass the funnel.
- **Per-user language everywhere (from `getUserLocale()`).** Most output goes to shared channels with 3-8 readers, and several players press the same buttons there. Output would switch language depending on who clicked.
- **`java.util.ResourceBundle` with `java.text.MessageFormat`, or Spring `MessageSource` on its own.** Both format with `java.text.MessageFormat`, whose only plural tool is `ChoiceFormat`. It matches number ranges, but Russian picks the form by the last digits (1, 21, 101 → one; 2-4, 22-24 → few; 5-20, 25-30 → many), so plurals could not live in the bundle files. It also has no `select`. Spring is kept for loading and lookup, with ICU doing the formatting (§3.3).
- **ICU4J with its own bundle loading and a static registry.** This was the first draft. It works, but it sits outside the Spring setup the rest of the bot uses. The `getBean()` lookups that Spring needs are already the codebase's standard pattern (AGENTS.md), so they cost little.
- **Fluent.** Its Java implementations are immature, translation platforms support it less well, and it would add a second syntax beside the JDA command bundles.
- **A ThreadLocal locale.** It is lost across 1,084 `.queue(` callbacks, cron jobs, AI turns and the render pipeline, which runs on a `GameSnapshots` copy on another thread. Cut from v1 (see §4).
- **Translating the data JSON in place.** English names act as keys in saves (custom public objectives), stats, button ids, aliases and autocomplete.

### 3.2 Locale model

| Tier | Stored where | Who sets it | Used for |
|---|---|---|---|
| **Game language** | `GameProperties.language`, a BCP-47 tag, default `"en"` | The creator during game creation or the table through Game Options before the first strategy card pick in round 1 | All game messages, including private replies, cards-info threads, Fog of War channels, buttons, reminders and maps |
| **Discord client locale** | Not stored | Discord | Discord command descriptions and choices, plus localized responses outside a game |

`ti4.i18n.Lang` resolves the language once for each destination.

- `Lang.of(Game)` and `Lang.of(ManagedGame)` read the game language and default to English.
- `Lang.of(Player)` uses the player's game.
- `Lang.of(event, game)` uses the supplied game. Without one, it checks the channel for a game before falling back to the Discord locale and then English.

Rules:
- All players use the same language for game content. Language resolution never reads user settings.
- Games with AI seats resolve to `en` until the AI branch perceives buttons by id.
- Admin, bothelper, developer, testbed and log output is always `en`.
- Cron jobs and other code with no event resolve `Lang.of(game)` explicitly.
- There is no guild default in v1. No guild config entity exists today. Add `guild_settings(guild_id, default_language)` only if a Russian community server asks for it.

### 3.3 Library and file format

**Spring `MessageSource` for loading and lookup, ICU4J for formatting.**

- **Spring does the bundle handling.** `IcuMessageSource` extends Spring's `ResourceBundleMessageSource`. One factory method, `IcuMessageSources.create()`, builds it with:
  - the one list of basenames (below);
  - `setDefaultEncoding("UTF-8")`;
  - `setFallbackToSystemLocale(false)` and no `setDefaultLocale`. A lookup then goes requested locale, then the unsuffixed base file, which holds English. A server whose JVM locale is Russian still falls back to English. English must therefore live only in the unsuffixed files (no `_en` files);
  - `setBundleClassLoader(IcuMessageSource.class.getClassLoader())`, so the Spring bean and the no-context fallback load bundles the same way;
  - the default cache setting (bundles cached forever).

  A `@Configuration` class declares it as a bean named `icuMessageSource`. It is deliberately **not** named `messageSource`: that name would make it the `ApplicationContext`'s own message source, and framework code calling `getMessage` would route into the bot's bundles. Spring Boot's `MessageSourceAutoConfiguration` does not activate here anyway, because the repo has no `messages.properties`. Bot code reaches the bundles through the existing static pattern, `Texts.getBean()`.
- **ICU4J does the formatting** (`com.ibm.icu:icu4j`, pinned to an exact version). `IcuMessageSource.format(code, namedArgs, locale)` reads the raw pattern through Spring's `resolveCodeWithoutArguments(code, locale)` (protected, returns null when no bundle has the key). It formats the pattern with `com.ibm.icu.text.MessageFormat` and a `Map` of named arguments. ICU provides CLDR plural rules, `plural`, `select` and `selectordinal`, locale number formatting and `Collator`. Crowdin and Weblate validate the same ICU syntax.
- **A missing key** makes `format` log once per key and return the key itself, never throw. `UsedKeysTest` makes this unreachable for keys written in code (§6).
- **Thread safety.** ICU `MessageFormat` is not thread-safe: it builds its number formatters and plural selectors lazily in mutable fields. `IcuMessageSource` caches one compiled `MessageFormat` per language and key, so ICU parsing stays off hot paths, but never formats on the cached instance. Each call formats on `cached.clone()`, which copies the parsed pattern without re-parsing it. A concurrency test renders plural and number messages from many threads and compares the results with single-threaded output.
- **Spring's own `getMessage(...)` is not used for bot text.** It formats positional `Object[]` arguments with `java.text.MessageFormat`. All bot text goes through `IcuMessageSource.format`. `MessageSourceUsageTest` fails on any call in `src/main/java` to `MessageSource.getMessage`, `ApplicationContext.getMessage` or `MessageSourceAccessor`.
- **No Spring locale.** Spring's `LocaleContextHolder` (a ThreadLocal) is not used. `format` always receives the `Locale` of the resolved `SupportedLanguage` (§3.2, §4).
- **Works without a Spring context.** Plain JUnit tests, static initializers and early startup run before the context exists (`SpringContext.getBean` throws `ApplicationContext not initialized`). `Texts.getBean()` returns the Spring `Texts` bean when `SpringContext.isInitialized()`. Otherwise it returns a single lazily built `Texts` around a source from `IcuMessageSources.create()`, the same factory the bean uses, so the two cannot drift apart. `TextsFallbackParityTest` checks that both render the same text. Tests need no Spring.
- **The ICU4J jar is about 14 MB** (icu4j 74.2 is 14.3 MB; open question 9).
- **Bundle files.** All are UTF-8 `.properties` files. Spring reads the message bundles with `setDefaultEncoding("UTF-8")`; JDA reads `commands*.properties` through `java.util.ResourceBundle`, which is UTF-8 by default on Java 9+.
  - `src/main/resources/i18n/messages/<area>.properties` and `<area>_ru.properties`, one pair per area: `common`, `turn`, `scs`, `tactical`, `combat`, `ac`, `explore`, `status`, `agenda`, `transaction`, `setup`, `fow`, `cron`, `cardsinfo`, `faction`, `leader`, `tech`, `planet`, `map`, `game`, `tf`, `homebrew`, `stats`, `command`. Each area is one basename (`i18n/messages/ac`, ...).
  - `src/main/resources/i18n/image.properties` and `image_ru.properties` hold drawn labels (basename `i18n/image`).
  - `src/main/resources/i18n/data_vocab.properties` and `data_vocab_ru.properties` hold the phase, window, target and type vocabulary (basename `i18n/data_vocab`).
  - `src/main/resources/i18n/commands.properties` and `commands_ru.properties` hold slash-command metadata. JDA reads them directly (§3.8). They are **not** a `MessageSource` basename.
- **Every key lives in exactly one area.** Spring checks the basenames in order, and each falls back to its own English base file. A key defined in two areas could therefore return English from the first area before the second area's Russian is checked. `BundleIntegrityTest` fails on a key that appears in more than one base file, or whose prefix does not match its area.
- **ICU escaping is the most common migration bug.** In ICU patterns a single `'` starts a quote, so a literal apostrophe must be written `''`, and literal `{` `}` must be quoted. English text is full of apostrophes ("Dok 'N Pic's", "player's"). `BundleIntegrityTest` checks that every pattern with an apostrophe renders back to the intended text (§6), and the migration guide shows the rule.

### 3.4 Key naming

- Keys follow `<area>.<flow>.<sentence>`, for example `ac.played`, `ac.purged.salvageYard`, `turn.start.header`, `combat.hits.assigned`.
- One key holds one whole sentence, never a fragment. Review rejects fragment keys.
- English text is never a key.
- A key's suffix decides which length limit the CI check applies (§6):

| Suffix | Limit |
|---|---|
| `.button` | 80 |
| `.select` | 100 |
| `.placeholder` | 150 |
| `.modalTitle`, `.modalLabel` | 45 |
| `.embedField` | 1024 |
| `.embedTitle` | 256 |
| none | message body, split at 2000 by MessageHelper |

- If an English edit changes a key's meaning, rename the key so its translation goes visibly stale. A pure wording tweak keeps the key.
- Translator context goes in `# ` comments in the `.properties` files. These are resources, not production Java, so the AGENTS.md no-comments rule does not apply.

### 3.5 Plurals, grammar and formatting

- `Plural.count(lang, n, nounKey)` is a thin static helper over `Texts.getBean()`; it formats the key's ICU pattern through `IcuMessageSource.format`, e.g. `{count, plural, one{# карта} few{# карты} many{# карт} other{# карты}}`. As each flow migrates, it replaces `StringHelper.pluralize` (188 calls), the 317 hand-written ternaries and the 75 `"(s)"` literals. `pluralize(int, String)` keeps its signature for English callers that have not migrated. `ordinal()` gets an ICU `selectordinal` counterpart.
- **Gender-neutral subjects.** A player mention or faction emoji has no grammatical gender, so Russian templates use colon or passive forms: `{player}: сыграна карта действия «{card}».`, not `сыграл/сыграла`.
- **Names stay nominative.** Card, planet and leader names sit in apposition, in quotes (`карта действия «Саботаж»`), so no declension engine is needed. An optional overlay field `nameAcc` or `gender` is a later extension, not v1.
- Markdown markers (`_x_`, `**x**`, `-#`) and emoji placeholders live inside the templates, so each language owns its emphasis. Emoji names and ids are never translated.
- Russian buttons use sentence case, not Title Case.
- **Numbers.** Russian output uses a decimal comma (`1,5`). Decimals in migrated templates go through ICU number formatting (`{n, number}`), not `%.1f`. This touches the 54 `%.Nf`/DecimalFormat sites as they migrate.
- **Times.** Prefer Discord `<t:...>` timestamps (14 sites today), which each client already localizes. Durations in stats and cron output go through a template.
- **Case conversion.** Never call `Locale.setDefault`. The 860 bare `toLowerCase/toUpperCase` calls stay safe because the JVM locale never changes. New code that changes the case of output text passes `Locale.ROOT` or the target `Locale`.

### 3.6 Game-data overlay

- Location: `src/main/resources/data/i18n/ru/<folder>/<file>.json`, mirroring the data folders. Shape: `{ "<id>": { "name": "...", "shortName": "...", "text": "..." } }`.
- The schema is validated per model type, because field names differ: `text`/`text1`/`text2`/`ability`/`abilityText`/`primaryTexts`, and both `flavorText` and `flavourText` exist.
- `Mapper.loadData` loads the overlay into a `DataTranslations` registry: `Map<Lang, Map<ModelType, Map<id, Map<field,String>>>>`.
- Promissory notes and secret objectives are copied once per colour (`withCopiesForAllColors`), so lookups resolve through the base id.
- Models are never mutated. Getters without a language keep returning English, so logic, saves, stats, aliases, button ids and the website are unchanged.
- Localized display goes through `LocalizedText.name(model, lang)`, `shortName(...)` and `field(model, "text", lang)`, each falling back to English per field. The models' `getRepresentation*` and `getRepresentationEmbed` methods get `Lang` overloads.
- English text hard-coded in model Java moves to bundle keys: the Starflare override at `ActionCardModel.java:75`, and the `**Type:** *Target*` format in `AgendaModel`.
- Semi-enum values (`phase`, `window`, `target`, `type`) have only a few dozen distinct values (`For/Against` 284 times, `Elect Player` 139), so `data_vocab` translates each once.
- Order: names and short names first, then rules text, then vocab. Lore comes last, and only from the official translation.
- Full translated names come directly from the overlays when they identify a single component. Russian nicknames go in a new `alias/ru/*.properties`, never in the English alias files.
- **Faction names** get a localized display name in messages and images, like any other component. They stay English wherever they are part of a channel name, a colour, a stats key or a ping lookup (open question 15).

### 3.7 Rendering and fonts

- Bundle an OFL font that covers Cyrillic and is close to Slider's geometric style. Candidates: Exo 2, Russo One, Noto Sans Display (open question 7).
- Fall back per text run with `AttributedString` and `TextAttribute.FONT`, inside one new `ImageText` helper that `OutlinedText` and `VerticalText` delegate to. Slider stays wherever `canDisplayUpTo(text) == -1`.
- This also fixes Cyrillic Discord display names, which the surveys judge are probably drawn as boxes today in `PlayerAreaHeader`, `AnchorStats` and `HexTileStats`.
- The renderer reads the language from `Game` into `RenderContext` and `PlayerAreaContext`.
- Persisted English used as render logic moves to structured data: `FoWHelper.java:521` saves the fog label `"Rnd " + round`, and `image/tile/FogOverlay.java:40` checks `label.startsWith("Rnd")`. Store the round number and translate at render time only (Phase 0A).

### 3.8 Slash-command localization

- `ResourceBundleLocalizationFunction.fromBundles("i18n/commands", DiscordLocale.RUSSIAN).build()` (JDA 6.7.0) is applied as the last call in `ParentCommand.register`, after `addSubcommands`, `addSubcommandGroups` and `addOptions`. `ContextCommandManager` applies it too.
- JDA uses the full command path. For example, `game.setup.name` translates the subcommand and `game.setup.options.faction.name` translates the option.
- Discord displays translated command, subcommand, group and option names according to the client locale. The bot receives the original English routing names and unchanged choice values. The game language controls game messages independently.
- A test-scope dumper generates the English base `commands.properties`, so none of the about 600 Subcommand constructors change.
- **Registration failure is mostly server-side.** `commands.queue(...)` (`JdaService.java:420`) is one asynchronous bulk overwrite, and `guilds.add(guild)` runs before Discord answers. If Discord rejects a localized string (length, an invalid localized name, or the payload budget), nothing throws. The whole bulk PUT fails through `BotLogger::catchRestError`, and the guild silently keeps its old command set, or has none if it is new. So the plan needs all of these:
  1. client-side validation that mirrors Discord's rules (§6);
  2. a failure callback on the queue that alerts the maintainers;
  3. an automatic retry of that guild's registration without localizations when the localized PUT fails;
  4. a try around each `command.register(commands)`, which covers only JDA's client-side throws (such as the 26th subcommand).
- [Discord counts the longest translation of each field](https://docs.discord.com/developers/interactions/application-commands), including the default. The total must stay within 8,000 characters per command.

### 3.9 Names that act as keys (new rule: they stay English)

Several Discord object names are lookup keys today. Localizing them would break lookups, and a mid-game language change would break them twice.

- Channel lookups by name: `Game.java:1252` (`getName()+"-actions"`) and `Game.java:1297` (`"-bot-map-updates"`).
- Thread lookups by name: `ThreadGetter.java:76,100,110`, `MessageHelper.java:640`, `ButtonHelper.java:4241,4248`, `BagDraft.java:296,307`, `UndoButtonHandler.java:90` (`-undo-log`), and `ServerLimitStats.java:68` matching `CARDS_INFO_THREAD_PREFIX = "Cards Info-"` (`Constants.java:1156`).
- **SC threads embed the SC name.** `ButtonHelper.java:9773` `getRightStratThread` builds `"-round-N-" + stratName.toLowerCase()`, and the thread is created the same way. If a localized SC name reaches either side, follow-ups will not find the thread.
- Combat threads: `StartCombatService.java:267,321,414` `combatThreadName`.
- Embed titles: `RevealPublicObjectiveService.java:59-69` unpins by matching `embed.getTitle().contains("__**"+englishName+"**__")`.

Decision for v1:
- The first version kept all channel and thread names English. Since 2026-12-27 the actions channel (`<game>-действия`) and the game threads follow the game's language: bot map, cards info, draft bag, drafted components, undo log, new players, strategy cards, combat and the fog threads. Their words live in `DiscordLanguageConstants`.
- `GameThreadNames`, `CombatThreadNames`, `StrategyCardThreads` and `ActionsChannelNames` are the only places that build or recognise these names. Lookups for one game use its language. Checks that only see a name accept every language, because games in different languages share the bot.
- Still English: other channels, the `-private` ending (the fog checks read it), colors in fog thread names, homebrew names without a translation, and staff threads such as "Stack Trace".
- Callers still pass an English strategy card key; `StrategyCardThreads` finds the card and uses its localized name.
- The objective unpin matches on a stored message id (or a footer id) instead of the title. This is in Phase 0A.

Other fixed text that stays language-neutral:
- Markers embedded in message content and read back later: the reaction marker `LAZAX_MINIGAME_SUBSCRIPTION_MARKER` (`LazaxMinigameReactionListener.java:54`, one of about 120 reaction-related call sites), `USER_SUMMARY_PREFIX` (`AndcatReferenceCardsMessageHelper.java:233`), and `CONTENT_PREFIX` (`MegagameTradablesPanel.java:316`). These move into a language-neutral marker or into stored message ids.
- Typed text commands in `MessageListener.java`: whisper prefix `to<color> ` (:320), `endofround` (:277), `[DELETE]` (:93), easter eggs (:229, :239). These stay English in v1, and the Russian `/help` says so (open question 14).

### 3.10 Persisted text and mid-game changes

- **Stored text is frozen in the language it was written in.** Saved and managed messages, custom PO names, `PlayerTitleService` titles and stats tables keep what they were written with. Messages edited later by appending keep their original language. New stored data records ids, not display names, where the model allows (custom public objectives by id, Phase 0A).
- **Changing the language mid-game.** Once logic is id-based, old buttons with old-language labels are harmless. Until Phase 0A and §3.9 are done, the language can be set only at creation and in Game Options before round 1. After that, any change is allowed and announced in the actions channel.

---

## 4. Architecture sketch

Package `ti4.i18n`:

```java
public enum SupportedLanguage { EN("en"), RU("ru"), PSEUDO("en-XA"); /* tag, Locale */ }

public final class Lang {
    public static SupportedLanguage of(Game game) { ... }
    public static SupportedLanguage of(Player player) { ... }
    public static SupportedLanguage of(GenericInteractionCreateEvent e, Game game) { ... }
}

public record Msg(String key, Map<String, Object> args) {
    public static Msg of(String key) { return new Msg(key, Map.of()); }
    public Msg with(String name, Object value) { ... }                  // returns a copy
}

public final class Arg {
    public static Object player(Player p) { ... }                       // rendered fog-safe via FoWHelper
    public static Object model(ModelType type, String id) { ... }       // overlay name, English fallback
    public static Object count(int n) { ... }
    public static Object number(double d) { ... }                       // ICU, decimal comma in ru
    public static Object emoji(Emoji e) { ... }
    public static Object raw(String preEscaped) { ... }
}

public class IcuMessageSource extends ResourceBundleMessageSource {
    public String format(String code, Map<String, Object> args, Locale locale) {
        String pattern = resolveCodeWithoutArguments(code, locale);     // Spring: locale bundle, then English base; null if missing
        if (pattern == null) {
            return missingKey(code);                                    // logs once per key, returns the key
        }
        return cachedFormat(pattern, locale).clone().format(args);      // ICU on a per-call copy: not thread-safe
    }
}

@Configuration
class I18nConfiguration {
    @Bean
    IcuMessageSource icuMessageSource() { return IcuMessageSources.create(); }  // not "messageSource"; same factory as the fallback
}

@Service
public class Texts {
    public static Texts getBean() { ... }                               // Spring bean, or the fallback without a context
    public String build(Msg msg, SupportedLanguage lang) { ... }
}
```

Call sites use `msg.build(game)`, `msg.build(player)` or `msg.build(lang)` (which call `Texts`) or, more often, the `MessageHelper` and `Buttons` overloads below, which do that call themselves.

`Arg.player` and `Arg.model` are the only ways to put a player or a component into a template. The renderer owns fog safety (`FoWHelper.actorOrAnon`, with the placeholder becoming the key `fow.someone`) and name localization. A call site therefore cannot leak identity in Fog of War or forget to localize a name.

**Call site, before** (`ActionCardHelper.java:926-930`):

```java
String message = pingGame + FoWHelper.actorOrAnon(game, player, "someone");
message += fromGarbozia ? " purged " : " played ";
message += "the action card _" + actionCardTitle + "_";
message += fromGarbozia ? " using _Dok 'N Pic's Salvage Yard_." : ".";
MessageHelper.sendMessageToChannel(channel, message);
```

**After:**

```java
Msg msg = Msg.of(fromGarbozia ? "ac.purged.salvageYard" : "ac.played")
    .with("player", Arg.player(player))
    .with("card", Arg.model(ModelType.ACTION_CARD, acId));
MessageHelper.sendMessageToChannel(channel, msg, game);
```

```properties
# ac.properties  (note the doubled apostrophes ICU requires)
ac.played={player} played the action card _{card}_.
ac.purged.salvageYard={player} purged the action card _{card}_ using _Dok ''N Pic''s Salvage Yard_.
# ac_ru.properties
ac.played={player}: сыграна карта действия «{card}».
```

**MessageHelper changes are additive.** New overloads such as `sendMessageToChannel(MessageChannel, Msg, Game)` and `sendMessageToPlayerCardsInfoThread(Player, Msg)` render the message, then call the existing String path. The 2000-character split, permission handling and managed-message tracking all stay in the one funnel. The String overloads remain for code that has not migrated. `shouldInjectRules` (`MessageHelper.java:1532`) returns false when the resolved language is not `en`.

**Buttons:**

```java
// before
Buttons.red("sabotage_ac_" + actionCardTitle + "_" + faction, "Cancel Action Card With Sabotage", MiscEmojis.Sabotage);
// after: the id carries the model id, never the title; the label is a key
Buttons.red("sabotage_ac_" + acId + "_" + faction, Msg.of("ac.sabotage.cancelWithSabotage.button"), game, MiscEmojis.Sabotage);
```

Static constants become factory methods: `Buttons.DONE_DELETE_BUTTONS` becomes `Buttons.doneDeleteButtons(lang)`. The old constant is `@Deprecated` until nothing uses it. When `makeButton` truncates, it logs the key and the language.

**Plurals:**

```java
// before
player.getRepresentationUnfogged() + ", you drew " + StringHelper.pluralize(n, "card")
// after
Msg.of("ac.drew").with("player", Arg.player(player)).with("count", n)
// ac.drew={player}, you drew {count, plural, one{# card} other{# cards}}.
// ac.drew (ru)={player}: взято {count, plural, one{# карта} few{# карты} many{# карт} other{# карты}}.
```

**No ThreadLocal locale in v1.** The draft's optional `LocaleContext` is cut. Wired into five entry points, contributors would come to rely on it inside `.queue()` callbacks, where it is lost. The explicit Game/Player/event API is the only contract. If a real need appears later, add it with a propagation test through `ExecutorServiceManager.TimedRunnable`. Spring's `LocaleContextHolder` is not used either, so adopting Spring brings in no thread-bound locale.

---

## 5. Phased rollout

Phases 0A and 0B can run in parallel. Phase 1 depends on both. Phase 0C uses neither ICU nor the `MessageSource`: slash-command text goes through JDA's own `ResourceBundle` (§3.8). From 0B it needs only `SupportedLanguage` and `Lang` for `/help`.

### 5.0 PR map

Each row is one PR. Every PR leaves English output unchanged unless its row says otherwise. "After" lists the PRs it must follow. The phase sections below hold the detailed tasks and exit criteria.

**Phase 0A: logic stops reading display text.** No visible change. Old buttons, messages and saves keep working through `legacy…` fallbacks.

| PR | Contents | After |
|---|---|---|
| 0A-1 | Done buttons carry their kind in the id (`DoneButtonKind`, `deleteButtons~<token>_<context>`); `DeleteButtonsButtonHandler` reads the id, label as fallback | — |
| 0A-2 | Data read out of button labels moves into custom ids: the retreat damaged flag, the different-destination origin, the AI Development Algorithm spend mode, the ring number and the production-button filters; the SC follow number is parsed in one helper. Old buttons fall back to the label | 0A-1 |
| 0A-3 | `GameMessageService` reads an unknown `GameMessageType` as null and skips the row (deploy before any PR that adds a type); bot messages (turn prompts, Visionaria, Mantis tile picks, Megagame tradables, Franken drafted header, Andcat summary) tagged with `GameMessageType` instead of matched by text, old text kept as a legacy fallback; the command-token change is stored, not parsed back | 0A-1 |
| 0A-4 | Card and leader ids instead of display names in custom ids (`sabotage_ac_`, Reverse Engineer, Twinning, move-along, Toldar hero, VotC envoy rider); handlers still accept old name-based ids. Once the Toldar hero id is stored, its scoring draw (which never fired on master) would start firing, so that dead block is removed to keep behaviour as on master; the fix is https://github.com/AsyncTI4/TI4_map_generator_bot/pull/6286, and whichever merges second keeps its `isToldarHeroObjective` call. Unused `declineAndEdit`/`declineAndNotify` factories removed | — |
| 0A-5 | Data logic keyed on ids and named model checks (`isComponentAction`, `returnsAtStartOfStatusPhase`); matchmaking select values become stable keys | — |
| 0A-6 | SC and combat thread names built in one place each; revealed objectives unpinned by stored message id | 0A-3 |
| 0A-7 | Fog of War round stored as a neutral marker (old "Rnd N" saves still render); player status label from an enum | — |
| 0A-8 | `TextAsLogicGuardTest` with a shrink-only allowlist; AGENTS.md rule | 0A-1…7 |
| 0A-9 | Deferred sites, one small PR each, each lowering its allowlist entry: agenda votes out of the `exhaust_` label plus the 'Exhaust stuff'/'Readied' vote-tally checks; custom public objectives saved by id (dual-read); troop-landing and placement content checks in `ButtonHelperModifyUnits`; the "You have available to you" lookup; rider keys in `play_after_`; `resolvePreassignment_<English>` ids; the "Mutated" plot-name check in `PlotCards`; 'Please choose the' in `ButtonHelperRelics`; draft message lookups in `PublicDraftInfoService` and `MiltyDraftDisplayService`; `SavedBotMessagesService` notices; ToldarTech homebrew assignment; remaining `getStrategyCardModelByName` callers to scIDs | 0A-8 |

0A-1 to 0A-8 ship together as one PR, with this plan: https://github.com/AsyncTI4/TI4_map_generator_bot/pull/6285. Each row is one commit there, plus review commit ad478357ac, whose parts belong to 0A-3, 0A-4 and 0A-8. Later phases follow the map row by row.

0A-9 status. Done on the phase 1 branch: the edited prompts (`exhaust_` handler removed, the Readied tally and 'Please choose the' tracked by message id with `EDITED_PROMPT`, the PlotCards alias check), the production and landing checks (`SPEND_SUMMARY` tag, place and landing prompts by id; the Xan Quantum Fabrication prompt now sends `place_construction_` ids too, so the 'construction' text check is only a legacy fallback for buttons posted before 1-4c), the `SavedBotMessagesService` notices (cached by message id when they are sent; only the fixed ` ```sus ` code-fence marker of the slash-command log is still matched) and the ToldarTech button-label fallback (now decided by button id; the player-representation match stays, homebrew). Deferred on purpose, with no allowlist change:
- **Custom public objectives by id.** About 50 `Game.addCustomPO(String name, int vp)` producers. The names are the keys of `Game.customPublicVP`, stored in saves and read by name in logic (Political Censure, `Constants.CUSTODIAN`, `IMPERIAL_RIDER`, `VOICE_OF_THE_COUNCIL_PO`, `SOVEREIGN_CROWN`, Styx Win and others), in stats and on the website. Decided 2026-12-08: dual-read, no save migration for now (one can follow later). Its own PR series, before row 1-8:
  1. Registry and id storage, done in #6353: `ti4.service.objectives.CustomObjective` lists the fixed official objectives with a stable id and the legacy English name. Producers and readers go through it. New games store the id (`custodians`, `shard_of_the_throne (2)`), and `Game` reads either key and reuses a legacy key already in the game, so one objective never ends up under two keys. Everything shown to players, the website and stats maps keys back to English with `CustomObjective.englishName`.
  2. Dynamic names (secret objectives made public, Plotted, Unravel, Mutiny, Monuments, Total War and other `customPONameFor` labels, Book of Latvinia, Silver Flame, A Song Like Marrow, lore effects, `/status po_add_custom`) get ids or stay literal, case by case.
- **Draft message lookups** in `PublicDraftInfoService` (`SUMMARY_START`, `getSectionHeader`, 'is up to draft') and `MiltyDraftDisplayService`. They find long-lived draft messages in the channel history by their text. Draft and setup output is not in Phase 1, so this waits until setup migrates. That PR tags those messages with `TaggedMessages` and keeps a text fallback for old drafts (the `MantisTileDraftable` precedent).
- **`getStrategyCardModelByName` callers** (`Game`, `StrategyCardSetModel`, `MegagameGroupService.strategyCardByName` with its 10 uses in `ButtonHelperSCs`, `ButtonHelperFactionSpecific`, `Helper`, `ListTechService`). They compare with the model's `getName()`, which stays English (§3.6: models are never changed), so localization does not break them. Moving them to scIDs would change homebrew SC sets that reuse names. Optional cleanup, not blocking.
- **`play_after_<rider>` ids** (`AgendaWhensAftersHelper`, `CryypterHelper`). They are internal English constants kept in the agenda vote map (`AgendaHelper` checks `specificVote.contains("Keleres Rider")`). Envoy riders already use `EnvoyRiderIds`. The ids stay. Only the 'playing ' + rider name echo moves to a `Msg`, in row 1-9.
- **`resolvePreassignment_<name>` suffixes.** They are game stored-value keys (`ButtonHelper.resolvePreAssignment` stores them; they are read back as 'Pre Pass <faction>', 'Puppets On A String', 'Pass On Shenanigans' and others), so renaming them would need a save migration. The ids stay. The 'successfully preset ' + key echo maps each key to a `Msg` in its flow PR.

**Phase 0B: translation infrastructure, all English.** English stays the default on every server.

| PR | Contents | After |
|---|---|---|
| 0B-1a | `icu4j` dependency; `SupportedLanguage` (with `PSEUDO`), `IcuMessageSource`, `IcuMessageSources`, `I18nConfiguration`, `Texts` with the no-context fallback; empty English bundles; `BundleIntegrityTest`, `MessageSourceUsageTest`, `TextsFallbackParityTest`, `IcuFormatConcurrencyTest`, `TranslationCoverageReport` | — |
| 0B-1b | `Msg`, `Arg`, `Plural`; `UsedKeysTest`; §6 i18n rules added to AGENTS.md and the contributor guide (ICU `''` rule) | 0B-1a |
| 0B-2 | `Game.language` end to end: `GameProperties`, save and load, `ManagedGame`, new Postgres column `language_tag`, `MAPPING_VERSION` 3; `Lang.of(Game)` (AI-seat games resolve to `en`); `GameLanguagePersistenceTest` | 0B-1a |
| 0B-3 | Language selection on all servers: game-creation option, Game Options button (in round 1 before the first strategy card pick, changes announced in the actions channel); `Lang.of(Player)` and `Lang.of(event, game)` | 0B-2 |
| 0B-4 | `Msg` overloads on `MessageHelper` and `Buttons` (truncation logs key and language), `DiscordLimits` guards, `DiscordLimitsI18nTest`; golden test that about 20 sends stay byte-identical; `RulesLinkInjector` runs only for English games | 0B-1b, 0B-2 |
| 0B-5 | Sorting and paging through an ICU `Collator` for the resolved language (56 label and name sorts, the ` (A - M)` paging) | 0B-2 |
| 0B-6 | Image text: Cyrillic fallback font, `ImageText` helper used by `OutlinedText` and `VerticalText`, the 47 raw `drawString` calls routed through it, explicit `Locale` on case changes; `ImageTextGlyphTest` | — |
| 0B-7 | Image layout: language passed from `Game` into `RenderContext` and `PlayerAreaContext`; measured widths instead of hard-coded offsets, pixel trimming instead of character cuts; golden fixture render | 0B-6, 0B-2 |
| 0B-8 | `PSEUDO` locale end to end and the `I18nRatchetTest` baseline | 0B-4 |

**Phase 0C: slash commands and /help, the first Russian players see.**

| PR | Contents | After |
|---|---|---|
| 0C-1 | Command registration hardening in `JdaService.startBot`: try per command, alert on a failed bulk update, retry the guild without localizations. Useful on its own | — |
| 0C-2 | English `commands.properties` generated by a test-scope dumper; localization function attached in `ParentCommand.register` and `ContextCommandManager`; extended `SlashCommandLimitsTest` | 0C-1 |
| 0C-3 | Russian names, descriptions and choice labels for player commands in `commands_ru.properties`, one translator PR per group (`/game`+`/player`; `/ac`, `/pn`, `/so`; `/status`, `/tech`, `/planet`; `/help`, `/search`, `/user`); the first one adds CODEOWNERS for `i18n/**/*_ru*`, `help/ru/**`, `data/i18n/ru/**`, `alias/ru/**` | 0C-2 |
| 0C-4 | `/help` looks for `help/<lang>/` first; Russian `NewPlayerIntro`, `HowToPlayTI4` and `help.txt` | 0B-3 |

0C-3 starts with Russian descriptions for all 129 metadata keys under `/ac`, `/pn` and `/so`. All servers register localized descriptions.

**Phase 1: core game flows, closed Russian beta.** For each flow, a developer PR moves the call sites onto English keys (no visible change), then a translator PR adds the Russian file, reviewed by a Russian reviewer.

| PR | Contents | After |
|---|---|---|
| 1-0 | Shared keys: `common.*` (Done, Decline, Yes/No, paging, errors), `image.*` labels, localized Fog of War placeholder; static `Buttons` constants become factory methods | 0B-4, 0B-7 |
| 1-0-ru | Russian `common.*` and `image.*` | 1-0, 1-12 |
| 1-1 … 1-11 | One flow each, split into one PR per file once a flow passes about 100 keys, in this order: turn start, end and pass; cron auto-pings and reminders; strategy card play and follow; tactical action, movement and production; combat; action cards and Sabotage; exploration; status phase and scoring; agenda voting; transactions; cards-info thread headers. Each lowers its package's ratchet floor | 1-0, 0B-8, 0A-8, and the 0A-9 item for that flow (agenda votes before 1-9, `ButtonHelperModifyUnits` checks before 1-4) |
| 1-1-ru … 1-11-ru | Russian translations for each flow | its flow PR, 1-12 |
| 1-12 | Russian style appendix to `BOT_MESSAGE_STYLING.md` and `docs/i18n/GLOSSARY_ru.md` | — |
| 1-13 | Beta switch-on: AI-branch label dependencies re-measured, optional Russian on all servers, games with AI seats forced to English, the "English leak" counter | 1-1…1-11, 1-0-ru, 1-1-ru…1-11-ru, 0A-9, 0B-3 |

1-12 introduces the [Russian style appendix](../BOT_MESSAGE_STYLING.md#russian-localization) and the [Russian glossary](i18n/GLOSSARY_ru.md) for translator and reviewer feedback.

1-0-ru adds Russian overlays for the shared labels in `common`, `image`, and `fow`. Untranslated keys fall back to English.

1-1-ru translates all 101 turn, pass, and end-of-turn templates. Existing stored summaries and English component names are passed through as written.

1-2-ru translates all 71 scheduled messages, including the rotating turn reminders, phase prompts, strategy card deadlines, and tech summaries.

1-3-ru translates all 133 strategy card play and follow templates, with the strategy card ability wording of the Russian reference sheet. Strategy card, card, faction and leader names stay in English inside «» until the licensing decision.

1-4-ru translates all 197 tactical action, movement, landing and production templates. Unit types written into the templates use the Hobby World terms from the cheat sheet (солнце войны, дредноут, транспортник, крейсер, эсминец, истребитель, пехота, мех, ПСО, база); unit, card, planet and leader names passed as arguments stay English.

1-5-ru translates all 310 combat templates, from the combat thread steps and dice roll lines to hit assignment, retreats and bombardment, using the Hobby World terms for unit abilities (ПОГЛОЩЕНИЕ УРОНА, ЗАГРАДИТЕЛЬНЫЙ ОГОНЬ, КОСМИЧЕСКАЯ ПУШКА, БОМБАРДИРОВКА).

1-6-ru translates all 406 action card templates: playing, drawing and discarding, the Sabotage window, targeting reminders and the resolution of the base, Prophecy of Kings, Thunder's Edge and Twilight's Fall cards. Effects use the Hobby World action card and exploration wording (перевернуть карту планеты, продукция, фрагмент реликвии, провести разведку, база, ПСО), and card names stay English.

1-7-ru translates all 193 exploration and relic templates, using the exploration terms of the cheat sheet (разведать, карта разведки, фрагмент реликвии, прикрепление, жетон пограничья, изгнать for purge). Card, relic, attachment, planet and trait-as-argument names stay English; the English article arguments render nothing.

1-9-ru translates all 381 agenda templates, from the vote buttons and tally to the «когда»/«после» queue, pre-votes, riders and the resolution messages. Votes use «за»/«против», a rider is «поправка», and agenda, law, rider and card names stay English inside «» until the licensing decision.

1-10-ru translates all 234 transaction and promissory note templates, from offer building and acceptance to sent-item notices and promissory note play prompts. Trade goods are «товары», commodities are counted as «единицы продукции», a deal is «сделка», and promissory note names stay English in «ёлочки».

1-11-ru translates all 33 cards-info thread templates. The thread is «ветка с картами», and the whisper prefixes (`to[color]`, `tofutureme`, `tofuture[faction]`) stay literal.

The Phase 1 follow-up adds Russian text for the remaining 74 keys in these gameplay bundles, including scoring and Secrets Only, agenda votes, Fog of War transaction notices, shared buttons, exploration and reactions. The Russian autoping reminders now refer to the next phase so players can find the readiness button in either language.

Phase 1 status. 1-0 and 1-1 shipped in the pilot (https://github.com/AsyncTI4/TI4_map_generator_bot/pull/6289). 1-2 moves every send in `ti4.cron` onto `cron.*` keys (ratchet floor 0): the autoping reminders, including the 42 rotating ping lines (`cron.autoping.ping.<n>`), the status and agenda phase reminders, the strategy card follow deadlines and the tech summary. `EndOldGamesCron` sends no player text. The `PASS_ON_WHENS`, `PASS_ON_AFTERS` and pre-vote buttons on the agenda reminders stay shared English constants until 1-9. 1-3a moves `PlayStrategyCardService` onto `scs.*` keys: the play header (its verb is a `select` over `StrategyCardPlayKind`), follow and not-following buttons, auto-not-following notices, follow offers, the Politics, Trade and Twilight's Fall notes and the official card buttons. Homebrew labels stay literal (ratchet floor 66); `ButtonHelperSCs` is 1-3b. 1-3b moves the official texts of `ButtonHelperSCs` onto `scs.*` keys: following and not following, the strategy token spend (now a `FollowTokenSpend` outcome, so `scFollow` and the Trade wash no longer read its text), pre-declining, the Leadership, Diplomacy, Politics, Technology, Imperial and Trade follow-ups and the Construction and Warfare production prompts. `I18nRatchetTest` now also takes a class line, since `ti4.helpers` is too big to floor; `ti4.helpers.ButtonHelperSCs 69` covers the homebrew sets left literal. Row 1-4 is split in four: 1-4a (`ti4.service.tactical` and its button subpackages, `TacticalActionButtonHandlers`), 1-4b (`ButtonHelperTacticalAction`), 1-4c (`ButtonHelperModifyUnits`, with the Xan Quantum Fabrication check) and 1-4d (production and the `Done*` buttons). 1-4a moves the movement buttons and prompts, the landing buttons and notices, the movement summary (its distance line is an ICU plural) and the official ability buttons onto `tactical.*` keys. Unit type names inside the landing labels stay English until game data is localized. The Land and Un-land labels carry five short names, so `DiscordLimitsI18nTest` checks them with 12-character samples; a long planet name is still cut by `Buttons.of`, as before. Homebrew buttons stay literal (floors: `ti4.service.tactical` 5, `.movement` 19, `.planet` 1, `.postmovement` 20, `TacticalActionButtonHandlers` 0). 1-4b moves the official texts of `ButtonHelperTacticalAction` onto `tactical.*` keys: starting a tactical action and choosing the system, the activation notices (Space Cannon range with ICU plural dice), the Space Cannon Offence prompts in Fog of War, Voidwatch, the after-movement and end-of-action offers, the build prompt (reusing the `scs.production.*` lines) and the unit buttons for a system. Base, PoK, Thunder's Edge and Twilight's Fall texts moved; homebrew stays literal (`ti4.helpers.ButtonHelperTacticalAction 56`). 1-4c takes the movement side of `ButtonHelperModifyUnits`: removing and capturing units, Infiltrate, retreat buttons and notices (ICU plurals for mechs, PDS and space docks), the after-landing prompts (combat or coexistence, the Keleres mech, returning fighters) and the Xan Quantum Fabrication id. Its unit placement handlers (`place_`, `placeOneNDone_`) are production and move to 1-4d; its hit assignment texts are combat and move to 1-5 (`ti4.helpers.ButtonHelperModifyUnits 88`). The remove, capture and infantry retreat labels join the Land labels on 12-character samples in `DiscordLimitsI18nTest`. 1-4d moves production onto `tactical.production.*` keys: the produce buttons of `Helper.getPlaceUnitButtons`, the running production summary (ICU plurals for units and resources, the PRODUCTION and _Bellum Gloriosum_ limits), the `place_` and `placeOneNDone_` notices (one select over placed or produced), the Construction token and Mahact agent prompts, the payment prompt with its official cost reducers, and the follow-ups (_Bellum Gloriosum_, Rally the Horde, Orbital Drop, _Planetary Defense Nexus_). The Done handler's command token notices move to `tactical.done.*`. `DoneButtonKind` labels come from `common.done*.button` keys through `red`/`bareRed`/`bareBlue` overloads that take a language; the English label stays for the legacy label lookup. `Buttons.doneExhaustingPlanets(lang)` and its two siblings replace the `DONE_EXHAUSTING_PLANETS_*` constants, which stay `@Deprecated` until their other 46 callers move. The spend summary (`Helper.buildSpentThingsMessage`) and the stored action summary stay English for now. Floors: `ti4.helpers.Helper 34`, `DeleteButtonsButtonHandler 6`, `ButtonHelperModifyUnits 80`. 1-5 is split by flow: 1-5a moves the start of a combat in `StartCombatService` onto `combat.*` keys: the coexist-or-fight and remove-structures prompts, the combat thread (starter, intro with the step lists, the no-action-cards, [0.0.1], Quietus and X89 reminders, automation offer), the Fog of War spectator thread, Space Cannon Offence and ANTI-FIGHTER BARRAGE buttons, the start-of-space-combat buttons, the Breach and Ahk Siever follow-ups and the official cards-info reminders (secret objectives, Mahact, N'orr Supremacy, Nekro, The Reaping, Salvage Operations, the Mentak commander). The thread, Space Cannon texts and cards-info reminders use the game language. `rollForDummyButton` is replaced by `spaceCannonForDummyButton(dummy, id, lang)`. Homebrew stays literal (`ti4.service.combat.StartCombatService 210`). 1-5b moves the official labels of `getGeneralCombatButtons` onto `combat.buttons.*` keys: hit assignment, repair, refresh, the retreat and ready-for-dice buttons, the roll buttons (space, ground, BOMBARDMENT, Space Cannon Defence, each with its dummy variant), the official agents and genomes (one `select` for Clever Clever, agent names stay English), and the official faction, technology and hero buttons (Supercharge, War Funding, Exotrireme II, Gravleash Maneuvers, Devotion, Munitions Reserves, Foresight, the Ral Nel commander and mech, the Sol commander, Indoctrinate, Magen Defense Grid, Stealth Corps, Dunlain Reaper, Assimilate, the Keleres, Rebellion and Bastion heroes). The buttons use the game language. Homebrew stays literal (`StartCombatService 170`). 1-5c stops logic reading the combat roll message, which `TextAsLogicGuardTest` did not catch: `CombatRollResult` keeps the modifier lines, body, total line and after-total notes apart, so roll notes and the Mass Hypnosis and Leviathan totals no longer splice or regex-replace "With modifiers:" and "**Total hits N**"; the Thalnos offer is a flag; Fog of War mirroring takes the roll subject and hit count from `CombatMessageHelper.rollHeading` instead of regex-reading "rolls for" and "Total hits"; the four `substringAfter(message, "Total hits ")` callers read `totalHits()`, and the replay roll header takes `RollHeading.name()` instead of cutting it out of the summary line. English output is unchanged. 1-5d moves the roll output of `CombatMessageHelper` onto `combat.roll.*` keys: the heading (combat names with their round, the Crown of Thalnos reroll, BOMBARDMENT targets and Space Cannon Offence systems), the unit roll lines (ICU plurals for rolls, dice and hits, one `select` for always-hits), the modifier lines and extra-dice notices, the `With modifiers:` header, the total line and the duplicate and missing unit notices. 1-5e moves the hit assignment that follows a roll in `CombatRollService` onto `combat.hits.*` keys: the suffered-hits lines, the auto-assign, manual, cancel and next-round buttons (one wording for every dummy button), the SPACE CANNON, AFB, ground and BOMBARDMENT assignment prompts, the Fog of War relay notices, Duranium Armor repair and the Crown of Thalnos prompt; homebrew texts stay English. 1-5f moves the hit assignment results in `ButtonHelperModifyUnits` onto `combat.assign.*` keys: the assigned, would-be-assigned and no-hits headers, the sustained, destroyed, removed and Duranium Armor lines (each with its would-be form for the summary), the AFB, ground and Valkyrie Exoskeleton lines, the end of an automated ground combat, the remove-structures, Dacxive Animators and claim-or-fight prompts, and the opponent-finished notice. 1-5g moves the official roll notes of `CombatRollService` onto `combat.notes.*` keys: the bombardment-target, missing-planet, Space Cannon Defence planet and no-units notices, the _Articles of War_ mech skips, the Twilight's Fall Dragon BOMBARDMENT prompts, the Arc Secundus and Eidolon Maximum repairs, Supercharge and Gravleash Maneuvers, the Ta Zern and Munitions Reserve rerolls, the Crown of Thalnos losses and offer, Strike Wing Alpha II and X-89 Bacterial Weapon. Homebrew notes stay English (`CombatRollService 23`). 1-5h moves the remaining official texts of `ButtonHelperModifyUnits` onto `combat.*` keys: Yin _Devotion_, the opposing-unit hit buttons and hit notices (space and ground), _Magen Defense Grid_, the _Wild, Wild Galaxy_ retreat note, the Crimson Rebellion hero capture prompts, _Gravleash Maneuvers_, _Assault Cannon_, _Dimensional Splicer_ and _Exotrireme II_; the Fog of War combat thread mirror lines (`combat.mirror.*`) now render in each recipient's language through a `Msg` overload of `FOWCombatThreadMirroring.mirrorMessage`. Homebrew (Discordant Stars, Blue Reverie, Monuments, Theodisi, Twilight Kart, Absol) stays literal (`ButtonHelperModifyUnits 56`, `FOWCombatThreadMirroring 1`). 1-5i moves the combat button handlers onto `combat.*` keys: the retreat prompts and notices in `RetreatButtonHandler` and `CombatButtonHandler` (Foresight, choosing a system and ground forces, the gravity rift, Avernus and Twilight's Fall flagship offers, announcing a retreat and the command token limit), automating a ground combat, declining SPACE CANNON (with the Fog of War notice to the target), the temporary combat modifier and Supercharge notices, ready for dice, the four cancel-a-hit handlers (their buttons now come from `CombatHitButtons`, shared with `CombatRollService` and `SpaceCannonDefenceHitButtons`), the BOMBARDMENT assignment buttons and summary, and the per-unit results of `AssignHitsButtonHandlers` (destroyed, removed, repaired, sustained, with the two-hit SUSTAIN DAMAGE note). The bombardment buttons are de-duplicated by unit, planet and galvanized state instead of by label. Their Fog of War mirror lines render in each recipient's language; `mirrorMessage` now also takes a per-recipient function. Homebrew (Cargo Raiders, Ghemina, Nokar, Last Stand, Kryxos) stays literal (`handlers.combat 8`, `AssignHitsButtonHandlers 0`). 1-5j moves the per-unit pick buttons of `ButtonHelper` onto keys: move and un-move (`tactical.unitPick.*`), and repair, sustain, destroy and remove (`combat.unitPick.*`), one key per action with ICU `select`s for the dummy prefix, the planet and an ally's colour; the Remove All Ships, Remove All Units, Done Removing/Sustaining and Done Repairing buttons; and `Buttons.cancelTheHit(lang)`, which replaces the `CANCEL_THE_HIT` constant for official callers (it stays `@Deprecated` for the homebrew Monuments caller). Unit type names stay English. The labels join the Land labels on 12-character samples in `DiscordLimitsI18nTest`. Floor: `ti4.helpers.ButtonHelper 436`, the rest of the class being later rows. Row 1-6 is split in three: 1-6a (the play flow and Sabotage), 1-6b (the per-card target prompts of `ActionCardHelper.resolveActionCard`) and 1-6c (`ButtonHelperActionCards`). 1-6a moves the action card play flow onto `ac.*` keys: the hand's play, discard and pre-assign buttons (one `({value}) {card}` label), the Thunder's Edge plot buttons, discarding (ICU plural for random discards), drawing (ICU plural, one `select` for the extra **Scheming** card), the play errors, the play announcement, the Sabotage window (the Sabotage, Watcher, Triune and _Instinct Training_ cancel buttons and offers, No Sabotage or Shatter, Pause Timer, the no-Sabotage reasons of `SabotageService`, which now take a language), the cancel announcement (one `select` over the cancel method), the after-play prompts (predicting an outcome, _Hack Election_, Suffi An, the Fog of War ping), _Manipulate Investments_, _Reverse Engineer_, _Twinning_ and Counterstroke, taking, giving and showing action cards, the discard pile, _Rise of a Messiah_, _Fighter Conscription_, _Lie in Wait_, _Disable_, the Fog of War target ping prompts of `ActionCardPingButtonHandler` and the error replies of the `/ac` commands. Card names stay English. Messages follow the channel they go to: the cards-info thread its owner, the main channel the game. Homebrew stays literal: ACD2 (_Amendment_, _Corruption_, _Oracle_), Garbozia, Hydromorphic, _Unyielding Will_, Wild, Wild Galaxy, Stellar Atomics, Hidden Agenda, Cymiae, Scrap Metal, Autonetic Memory, Astromantic Cloak, Ghost Protocol, Shameix's Bane and the Twilight Kart Riposte and Incubate. The ping handler's per-target relay lines, built from an actor line, stay English for now. The hand and numbered strategy card labels join the 30-character samples in `DiscordLimitsI18nTest`. Floors: `ti4.service.actioncard 3`, `handlers.actioncards 13`, `commands.cardsac 1`. 1-6b moves the per-card prompts of `ActionCardHelper` that follow an official action card being played onto `ac.target.*` and `ac.resolve.*` keys, through a new `ActionCardResolvePrompts`: the resolve prompt (one `select` for the "after checking for Sabos" reminder), the declare-your-target reminder (a `select` over a `Target` enum, so each sentence stays whole with its noun), the player-addressed form for _Silence of Space_, _Direct Hit_, _Courageous to the End_, _Parley_ and _Ghost Squad_, the researching, _Skilled Retreat_, _Infiltrate_, _Graviton Laser System_ and _Lash_ notes, the no-active-system notice, _Diplomatic Pressure_, the _Bribery_ and _Investments_ reminders, the strategy card target prompt (_Deflection_ and _Tartarus_), _Archaeological Expedition_ and the resolve buttons, Twilight's Fall ones included. Prompts follow the playing player's channel language. Homebrew prompts (ACD2, Discordant Stars, Blue Reverie, Theodisi, Monuments, deprecated cards) stay literal, and the homebrew, Thunder's Edge, Twilight Kart and 30k handlers still get the English intro. The strategy card label joins the 12-character samples. Floor: `ti4.helpers.ActionCardHelper 36`. 1-6c moves the official action card resolutions of `ButtonHelperActionCards` onto `ac.resolve.*` keys: the target prompts with their Fog of War planet and system variants, the actor, target and public result notices (_Lucky Shot_, _Direct Hit_, _Scuttle_, _Salvage_, _Plague_, _Cripple Defenses_, _Unstable Planet_, _Uprising_, _Reactor Meltdown_, _Signal Jamming_, _Seize Artifact_ and the rest), the pre-play and pre-assign offers in the cards-info thread (one `select` over the timing window), the _Assassinate Representative_ jokes (`ac.resolve.assassinateReps.joke.<n>`) and the Initiative, Research, Propagation and Exploration Rider labels. Commodities, trade goods, hits, fighters, PDS and infantry are ICU plurals. _Mining Initiative_ no longer reads its own text to detect a tie. Notices follow the actor's language; a message aimed at a target follows the target's. The Disaster Watch lines, the numbered strategy card fallbacks and homebrew (Compose) stay English. Five labels built from short game names join the 12-character samples. Floor: `ti4.helpers.ButtonHelperActionCards 4`. 1-6d moves the Thunder's Edge and Twilight's Fall action cards of `TeHelperActionCards` onto `ac.resolve.te.*` keys: the start buttons (_Crash Landing_, _Exchange Program_, _Puppets on a String_, _Rescue_, _Overrule_), which now follow the localized intro of `ActionCardResolvePrompts` instead of 1-6b's English string; the _Crisis_, _Stasis_ and _Extreme Duress_ prompts and the Extreme Duress target, concede and give-in texts (ICU plurals for action cards, trade goods and secret objectives); _Lie in Wait_, the Crash Landing buttons and notice, the Exchange Program prompts and coexistence notice, Overrule, the _Strategize_ secondary buttons and token notices, Mercenary Contract, Rescue, the pirate prompts (one `select` over the free, cannot-deduct and deducted notes), the Pirate Contract, Pirate Fleet and Mercenary Captains notices and the _Brilliance_ buttons. Text follows the acting player's channel; the Extreme Duress target and the Exchange Program partner get theirs in their own language. Homebrew stays literal: the Black Market Dealing and Blue Reverie Overrule labels and the homebrew strategy card fallback label (`ti4.helpers.thundersedge.TeHelperActionCards 4`). 1-7 is split into 1-7a (`ExploreService`) and 1-7b (explore handlers, relics and the `/explore` and `/relic` commands). 1-7a moves the official texts of `ExploreService` onto `explore.*` keys: planet and frontier exploration, the _Distant Suns_ and _Deep Mining_ choices, the "found" report, attachments and tokens, the Demilitarized Zone, Ion Storm and Mirage, each official card's resolution (_Merchant Station_, _Functioning Base_, _Abandoned Warehouses_, _Mercenary Outfit_, _Local Fabricators_, _Expedition_, _Freelancers_, _Core Mine_, _Volatile Fuel Source_, _Enigmatic Device_), relic fragments, the awaken sleeper buttons and the exploration deck headings. Card, planet and trait names stay English. Three labels that carry a planet name join the 30-character samples in `DiscordLimitsI18nTest`. Homebrew stays literal, as do the deck info Discard Top and Shuffle buttons and the Fog of War action card draw ping (`ti4.service.explore 93`). 1-7b moves the explore button handlers onto `explore.*` keys (_Local Fabricators_, _Volatile Fuel Source_, _Expedition_, _Core Mine_, _Functioning Base_, the look-at-all and decline texts and the `/explore` replies) and the relic flows onto `explore.relic.*` keys (gaining and losing relics, _Obsidian_, _The Obsidian Shard_, _The Triad_, sending and purging fragments, the remaining-deck list, _Book of Latvinia_, _Silver Flame_, _Heart of Ixth_, _Neuraloop_, _Stellar Converter_, sending relics, _Juen JR_, _Prophet's Tears_, the _Nano-Forge_ and _Geoform_ prompts and the `/relic` replies), through a small `RelicExploreTexts`. Homebrew explores and relics stay literal. The disaster-watch posts, the `ReactionService` fragments and the unit fragment `ExploreHelper` splices into explore prompts and bombardment labels are later rows. The `contains("fragment")` checks in the Volatile Fuel Source handlers never matched the message they read, so they behave the same in every language. Floors: `handlers.explore 14`, `ti4.service.relic 22`, `commands.explore 1`, `commands.relic 2`, `ti4.helpers.RelicHelper 5`, `ti4.helpers.ButtonHelperRelics 1`. Row 1-9 is split in three: 1-9a (`AgendaHelper`), 1-9b (whens and afters, riders, `ti4.service.agenda`, `/agenda`) and 1-9c (agenda button handlers and resolvers). 1-9a moves the official texts of `AgendaHelper` onto `agenda.*` keys: the debt reminder and payment buttons (ICU plurals for trade goods and commodities), the Genetic Recombination pre-assignment, pre-votes (Zeal, the waiting count), the vote prompts with their Choose To Vote, Abstain (one `select` for Future Sight and the two capitalisations) and forced-abstain buttons, the skipped-voter notices, ties and the speaker's tie-break, the current-winner announcement and resolve buttons, the shenanigans window (_Bribery_, _Deadly Plot_, _Confusing Legal Text_, _Confounding Legal Text_), the planet and ability vote buttons and the finalise step, the vote count tally (header, total, per-player count, _Representative Government_, the can't-vote strike-through, additional-vote sources), the official rider rewards, _Committee Formation_, _Political Secret_, the agenda reveal (no-law and no-secret discards, _Covert Legislation_, the Politics order, the third-law and _Dictate Policy_ reminders), drawing, top and bottom placement, looking at the top agenda, _Wormhole Research_, _Swords to Plowshares_, _Minister of War_, _Minister of Industry_, _Hack Election_ and erasing a vote. Stored votes, `play_after_` ids and `resolvePreassignment_` keys are unchanged. Messages follow the channel they go to; the vote prompt follows the next voter. Homebrew (ACD2 riders, Veylor, Xin, Atokera, Edyn, Florzen, Kyro, Xan, absol, Blue Reverie) stays literal. The planet vote label joins the 30-character samples in `DiscordLimitsI18nTest`. Floor: `ti4.helpers.AgendaHelper 40`. 1-9b moves the "when" and "after" queue of `AgendaWhensAftersHelper` onto `agenda.whens.*` and `agenda.afters.*` keys: the pass-on-everything offer and undo, the possible "when" and "after" lists (an ICU plural header), queuing and locking an "after", the queue explanation, the nudges and waiting notices, the all-passed posts (one `select` for pre-abstain), the reminder ping, the agenda shenanigans pre-pass, the Play When and No Whens/Afters buttons, the official after buttons (Keleres Rider, Galactic Threat, the Keleres (Xxcha) hero, _Committee Formation_) and the pre-vote offers with their Omega Phase and Hidden Agenda variants. It moves rider placement, reversal, erasing and the outcome labels of `AgendaRiderHelper` onto `agenda.rider.*`, the _Ixthian Artifact_ roll and Heart of Ixth offer onto `agenda.ixthian.*`, the look-at-agendas header, and the `/agenda` replies onto `agenda.command.*`. `Buttons.passOnWhens`, `passOnAfters`, `playAWhen`, `preVote`, `preAbstain` and `dontDoAnything` take a language; the cron agenda reminders and `VoteButtonHandler` use them, and the old English constants stay `@Deprecated` with no callers. Rider names, `play_after_` ids, `resolvePreassignment_` keys and the vote map stay English. The Ixthian watch-party posts stay English, since that channel is shared across games. Homebrew stays literal (Hydromorphic, Conspirators, Tarrock, Inner Sanctum, Atokera, Edyn, Kyro, Unity Algorithm, Kleptocratic Politics, Monuments). Floors: `ti4.helpers.AgendaWhensAftersHelper 27`, `ti4.helpers.AgendaRiderHelper 1`, `ti4.service.agenda 2`, `ti4.discord.interactions.commands.agenda 0`. 1-9c moves the agenda button handlers and the official agenda resolvers onto `agenda.*` keys: the resolution flow (the double-press guard, the _Covert Legislation_ reveal, _Predictive Intelligence_, the law-added notices, the secret objective made public, the _Future Sight_ pings, the Flip Agenda and Proceed to Strategy Phase buttons, the next-steps prompt and the _Executive Order_ hand-off), the vote prompts and their planet variants, the erased pre-vote, closed-window and tie-break prompts, _Checks and Balances_, _Colonial Redistribution_, drawing agendas, and each official resolver's notices and buttons (_Arms Reduction_ and _Disarmament_ with ICU plurals, the custom objective lines shared by _Mutiny_, _Political Censure_ and _Seed of an Empire_, _Elect Secret_, _Execution Directive_, _Grant Reallocation_, _Regulations_, _Standardization_, _Redistribution_ and the rest). Public posts and private prompts use the game language. Objective, law, planet and strategy card names, the `AgendaSummaryHelper` vote summary and the watch-party and Disaster Watch posts stay English. Homebrew stays literal: docket bidding, Voice of Arvid, Veylor, Omega Phase, Discordant Stars, _Machinations_ and the Theodisi, Absol and Monuments resolvers. Floors: `handlers.agenda 41`, `handlers.agenda.resolver 74`. Row 1-10 is split in two: 1-10a (`TransactionHelper`) and 1-10b (promissory notes, the transaction services, `/pn` and `/transaction`). 1-10a moves the official texts of `TransactionHelper` onto `transaction.*` keys: the offer summaries (with the hidden Fog of War categories and the "Someone gives:" line), the shortfall list and the refusal when an offer cannot be covered (now a `Msg`, so the accepter and the offerer each read their own language), the item prompts, buttons and deal-details modal, the legacy `transact_` prompts and count buttons, posting an offer (the sent notice, the table-talk offer, the rescind, accept, reject and counter buttons, the Fog of War pointer), the pillage surcharge notice, the sent-item lines (trade goods, commodities, the wash, debt, action cards, secret objectives, fragments, technologies), the go-again buttons, returning a play-area note, the rescind, reject, old-offer and demand notices, the start prompt and the neighbour reminder. Each message follows the channel it goes to; the public offer follows the game. Card, note, planet, technology and relic names, stored values, button ids and the joke lists stay English. Homebrew stays literal: Hydromorphic, Entanglement, Axis Orders, Star Charts, Mowshir Freeport, Black Market Dealing and the Olradin policy reminder. Floor: `ti4.helpers.TransactionHelper 19`. 1-10b moves promissory notes and the transaction services onto `transaction.*` keys: the cards-info note list (hand and play-area headers, the none and no-owner lines, the play buttons with a coloured form for generic notes in Fog of War), the played and owner notices, the official note resolutions (_Military Support_, _Political Favor_, _Political Secret_, _Trade Agreement_ with ICU plurals, _Fires of the Gashlai_, _Black Ops_, _Black Market Forgery_, _Ragh's Call_, _Scepter of Dominion_, the Keleres Rider, the Creuss IFF, _Sever_, _Greyfire Mutagen_), showing all notes, random sends, the lost and gained headers, the sent, returned and _Support for the Throne_ reports of `SendPromissoryService` (in Fog of War the sender's copy names the receiver by colour, rendered rather than string-replaced), the Hubris _Alliance_ refusal and the `/pn` and `/transaction change_debt_icon` replies. Text follows the channel it goes to; the Fog of War played ping follows the game. Note names, ids, stored values, the `FoWHelper.pingPlayersTransaction` fragments and the stored action summary stay English. Homebrew stays literal (Discordant Stars, Promises Promises, Theodisi, Xin, Arms Brokerage and others). The coloured play label and the frontier fragment label join the short samples in `DiscordLimitsI18nTest`. Floors: `ti4.helpers.PromissoryNoteHelper 23`, `ti4.service.transaction 2`, `commands.cardspn 1`, `commands.transaction 0`. 1-11 moves the cards-info thread texts onto a new `cardsinfo` message area: the refresh header (one `select` over a slash command, a button or neither), the whisper and `tofuture` help, the button prompt and the official buttons (Modify Units, the Naalu commander, space station conversion, _Minister of Peace_, Galvanize, the Titans sleeper token, the official agents, the Experimental Genome, the Yssaril breakthrough, Void Tether, the Pillage ping toggles, Law's Order, releasing captured units, _Psychoarcheology_, the Creuss mech, Pass On Whens, _Heart of Ixth_, Player Settings, List My Games, Scoring Info, Map Features, Pass on Next Turn, Refresh and Show Known Card Hands), the Twilight's Fall Fog of War genome reminder, the known-hands header and the `/cards_info` errors. The thread follows its owner's language. The button prompt is rendered before the previous copy is compared and deleted, so that text check keeps working. Thread names (§3.9), faction and leader names, the shared Transaction, Refresh, Summary and Notepad buttons and the admin reply stay English. Homebrew stays literal (Discordant Stars, Blue Reverie, Theodisi, Pharadn, Twilight DS, Refracture, Veiled Heart, absol, Monuments). Floors: `ti4.service.info.CardsInfoService 64`, `CardsInfoButtonHandler 0`, `CardsInfoCommand 0`. 1-8a moves the status phase in `StatusHelper` and `StatusPhaseButtonHandler` onto `status.*` keys: all-passed, the pre-scoring queue offers and the sandbag preference prompts, the Ral Nel hero preset (reusing `turn.start.ralNelHero.preset.button`), the start-of-status gains and choices for official technologies (_Genetic Research_, _Radical Advancement_), the forced scoring order notices, the per-player public and secret objective reminders, the not-scoring notices and their megagame summary, the scoring prompt and its buttons (the edited "Please score objectives." header now comes from one `StatusHelper.scoringPromptWithSummary`), the status phase middle reminders (returned promissory notes, Twilight's Fall _Sentient Datapool_, _The Crown of Emphidia_, end-of-round thoughts, Breaches, Neural Parasite, Mitosis, Yin clones, Entropic Scar, the Genesis), the secret objective queue notice, the reveal handler (missing secrets, already revealed, Omega Phase end-of-round info and proceed button), the no-scoring buttons, the pre-score queue replies and the forced-order confirm. Cards-info texts follow the owner's language, correct-channel texts follow `Lang.forCorrectChannel`, the scoring prompt follows the game. Homebrew stays literal (Vaden, Hydrothermal Mining, Eerie Predictions, Ignorant Discoveries, the Kyro hero, the Edyn commander, the Discordant Stars _Sentient Datapool_ and Psychographics, Monument to the Ages), as do the GM activity log lines and the public objective queue fragment that `ReactionService` appends after the player name. Floors: `ti4.helpers.StatusHelper 28`, `StatusPhaseButtonHandler 0`. 1-8b moves objective scoring and the secret objective deck onto `status.*` keys: the public objective score notice and its requirement and not-found errors, the spend-to-score objectives (the planet exhaust prompt with the Xxcha hero note, _Negotiate Trade Routes_, _Centralize Galactic Trade_, _Galvanize the People_, _Lead from the Front_ with one plural-aware sentence and the redistribute offer), Twilight's Fall _Yin Ascendant_, the public objective reveal notices (stage 1, stage 2, two at once, all at once, secret objectives made public, the Liberation scenario's Ordinian notices, the cleanup run and the fog progress line), drawing, dealing, discarding and retrieving secret objectives, the deal-blocked list and its Deal Anyway button, and the round-one survey prompt. The objective embeds and their names stay English. Homebrew stays literal (the Pharadn Dark Purpose ability, the Tnelis Plausible Deniability and Syndicate commander notes, the Lunarium offers), and the Secrets Only mode is left for later. Floors: `ScorePublicObjectiveService 9`, `RevealPublicObjectiveService 11`, `DrawSecretService 1`, `DiscardSecretService 0`, `SecretObjectiveButtonHandler 1`. 1-8c moves the `/status` command replies onto `status.command.*` keys: the `YES` confirmation for both cleanups, the personal cleanup notice, mark followed, the custom public objective errors and confirmation, the shuffle back, unreveal, unscore and deck shuffle replies, the strategy card trade good errors and the fog private channel refusal. Command replies follow the game's language. The dice luck, spends, turn stats and objective info reports stay English. Floor: `ti4.discord.interactions.commands.status 0`. Roll output follows the roller's channel language; `RollHeading.name()` stays English for the replay header. Homebrew callers and the replay renderer keep the English overloads. The roll body notes in `CombatRollService` and hit assignment follow (`CombatRollService`, `CombatMessageHelper`) and hit assignment in `ButtonHelperModifyUnits` follow. Leftovers a moves the agenda vote summary (`agenda.summary.*`) and the Fog of War transaction notice to other players (`transaction.fow.*`, rendered per viewer) onto keys, and replaces the shared Transaction, Other Info, Edit Summaries, Post Notes and Edit Notes buttons with `Buttons` factories that take a language (the old constants are deprecated; GM panels, the round summary notice and the player info menu still use them). Floors: `ti4.helpers.AgendaSummaryHelper 0`, `ti4.helpers.FoWHelper 0`. Leftovers b moves the hazardous exploration unit fragment (`explore.units.*`), the status phase scoring summary and the Fog of War personal scoring status (`status.summary.*`), Secrets Only mode (`status.secretsOnly.*`), the Fog of War "(You)" reaction prefix and the all-players-reacted replies for afters, whens, strategy cards and Sabotage onto keys. The disaster and Silver Flame watch-party posts stay English: they go to shared community channels, not to a game. Floors: `ExploreHelper`, `FowScoringStatusService`, `SecretsOnlyService`, `SecretsOnlyButtonHandler` and `ReactionService` at 0.

**Phase 2: official component names, Cyrillic search.** Component names are approved for use (§7).

| PR | Contents | After |
|---|---|---|
| 2-1 | Overlay loader: `DataTranslations`, `LocalizedText`, `DataOverlayTest`, `data_vocab` bundle; no Russian content yet | 0B-1a |
| 2-2 | Russian `name`/`shortName` overlays and `data_vocab_ru.properties` for official components and shared vocabulary | 2-1, 1-12 |
| 2-3 | Names shown through the overlay: `Arg.model`, `getRepresentation*(Lang)`, embeds, image card strips with shrink-to-fit and two-line split; model Java English (Starflare override, `AgendaModel` type/target format) moved to bundle keys | 2-1, 0B-7 |
| 2-4 | Cyrillic search: `FindService` normalization, autocomplete and model search and exact aliases from the translated names, `CyrillicSearchTest` | 2-2 |
| 2-5 | Remaining help files in Russian | 0C-4 |
| 2-6 | Language setting opened to all games (still opt-in, English default) | 1-13, 2-3, 2-4 |

**Phase 3: the long tail, ongoing.** One PR per item, in order of the leak counter: official rules-text overlays (licensing permitting); remaining packages (faction handlers, draft and setup, Components V2 panels, other cron messages, modals, ephemerals); Russian term lists for `RulesLinkInjector`; website exports by id; localized image assets if a licensed set exists; Russian in games with AI seats once the AI matches only on ids.

**Separate from localization:** https://github.com/AsyncTI4/TI4_map_generator_bot/pull/6286 fixes the Toldar hero's secret draw, found during 0A.

### Phase 0A: Decouple logic from display text (no visible change)

This phase is worth doing even if localization stops, because it removes fragile string matching. It also covers homebrew handlers (ToldarTech, Aeterna, XinTech): homebrew is not translated, but the guard has to cover all code.

Tasks:
1. **`deleteButtons`** (232 literal occurrences). Give each meaning its own id suffix: `deleteButtons_doneProducing`, `_doneExhausting`, `_doneGainingCC`, `_doneRedistributingCC`, `_doneLosingCC`, `_doneLosingFleet`, and so on. Switch `DeleteButtonsButtonHandler.java:85-236,476-565` to branch on the id. Make the same change in `MonumentsPoKButtonHandler.java:448-452`, `XinTechHandler:119-120`, `AeternaUnitsHandler:397-399` and `ToldarTechHandler:317-319`. Expect this alone to touch many builders across the code base. Split it into one PR per meaning.
2. **Move data parsed out of labels into custom_ids:**
   - votes in `(...)` at `AgendaHelper.java:239-241`;
   - the SC number via `StringUtils.right(label, 2)` at `ButtonHelperSCs.java:1710,1907,1979`;
   - the damaged flag at `ButtonHelperModifyUnits.java:2008-2020`;
   - inf+mech at `TradeGoodButtonHandler.java:23-25`;
   - ring at `TacticalActionButtonHandlers.java:156`;
   - `(` at `PlayerTechService.java:521`;
   - `Ring #` at `FOWPlusService.java:229`;
   - the label checks at `ButtonHelperFactionSpecific.java:2488` and `YssarilButtonHandler.java:25`.
3. **Remove message-text checks.** `GameMessageType` already exists (`message/GameMessageType.java`, persisted by `GameMessageService`). Extend that enum and tag messages at send time. Then replace `MessageHelper.isTurnButtonMessage` (:795-802) and the Visionaria header `contains`. Replace the 21 content checks, among them:
   - `ExploreButtonHandler.java:101,132`;
   - `ButtonHelperStats.java:43`;
   - `ButtonHelperModifyUnits.java:1513` and `:2360` (`contains("construction")`);
   - `DeleteButtonsButtonHandler.java:99,256`;
   - `ToldarTechHandler.java:314`;
   - `NewStuffHelper.java:184`;
   - `MessageListener.java:315` (`contains("used /fow whisper")`, which matches the bot's own text).
   Bot-authored prefixes that are read back also move to a tag or a language-neutral marker (§3.9):
   - `MantisTileDraftable.java:287` `startsWith("You picked the tiles: ")`;
   - `AuctionFrankenDraftService.java:958` `equals(game.getPing() + " Drafted Components")`;
   - `AndcatReferenceCardsMessageHelper.java:233` `USER_SUMMARY_PREFIX`;
   - `MegagameTradablesPanel.java:316` `CONTENT_PREFIX`.
4. **Take display names out of custom_ids:**
   - `sabotage_ac_` + title at `ActionCardHelper.java:941,957` and `BeansMonumentHandler.java:215`, parsed at `ActionCardButtonHandler.java:70-72,201-209`;
   - `play_after_<Name>` at `AgendaWhensAftersHelper.java:1114-1168,1229`;
   - `resolvePreassignment_<English>`;
   - `declineAndEdit` and `declineAndNotify`, which put message text into the id.
5. **Select values.** `MatchmakingButtonHandler.java:813,825` uses `SelectOption.of(option, option)`. Switch to stable keys and migrate any stored English values.
6. **Data logic:**
   - `StrategyCardSetModel.getStrategyCardModelByName` (15 callers) moves to scIDs;
   - about 26 literal name comparisons (`AgendaHelper.java:2882,2920` and others) move to id comparisons;
   - `getText().contains("ACTION:"/"return this card"/"cannot be canceled")` (`ComponentActionHelper.java:173,407`, `StatusHelper.java:583`, `ButtonHelper.java:2314`, `ActionCardHelper.java:563,2539,2591`) becomes JSON flags, or reads the English field explicitly;
   - new games store custom public objectives by id, and old English-name saves are still read (dual-read).
7. **Names as keys (§3.9).** Make the SC and combat thread builders take the English model name explicitly. Unpin revealed objectives by stored message id, not by embed title (`RevealPublicObjectiveService.java:59-69`).
8. **Persisted render logic.** Store the fog round as a number, not `"Rnd " + round` (`FoWHelper.java:521`, `FogOverlay.java:40`), with dual-read for existing saves. `IdentityBlock.statusLabel` (:79-100) returns an enum.
9. **Guard test.** Add `TextAsLogicGuardTest` in the `AgentSegregationTest` style. It fails on any new:
   - `getContent(Raw|Display|Stripped)().(contains|startsWith|equals|endsWith)("`;
   - `getLabel()` in a condition, or concatenated into message text (such as `ReactionButtonHandler.java:22`, `" is " + getLabel().toLowerCase() + "."`);
   - `get(Name|Title|Representation)` concatenated into a `Buttons.*` id argument;
   - `embed.getTitle()` in a condition.
   Its allowlist can only shrink.

Exit criteria:
- The guard test is green, and its allowlist contains only logging or echo sites.
- The full Maven build passes.
- English behaviour is unchanged. Suggest a testbed check of production, status and agenda flows to the developer; do not create one.

### Phase 0B: Infrastructure, English by default

Tasks:
1. Add `icu4j` to `pom.xml`. Create the `ti4.i18n` package: `SupportedLanguage`, `Lang`, `Msg`, `Arg`, `Texts` (Spring bean with `getBean()`), `IcuMessageSource`, `IcuMessageSources` (the one factory and basename list), `I18nConfiguration`, `Plural`, `DataTranslations`, `LocalizedText`, `DiscordLimits`. The bean is named `icuMessageSource`, not `messageSource`, and no `spring.messages.*` properties are used. Add `TextsFallbackParityTest`, `MessageSourceUsageTest` and the concurrency test (§6).
2. Add `Game.language` end to end:
   - in `GameProperties.java`, next to `injectRulesLinks` and `outputVerbosity`;
   - a new `Constants` key, written in `GameSaveService` (about :643) and read in `GameLoadService` (about :660), where a missing key means `en`;
   - `ManagedGameState.of`, then `ManagedGame`;
   - `GameEntity`, on a **new** column `language_tag VARCHAR(16) DEFAULT 'en'` (Postgres runs ddl-auto with no Flyway, so never reuse an old column name);
   - `GameEntityMapper.MAPPING_VERSION` from 2 to 3, and `PersistedGameState`;
   - `GameSnapshots.copy` round-trips through save and load (`game/persistence/GameSnapshots.java:13-20`), so the field is copied for free. Verify this in a test, and do not add it to `copyTransientState`.
3. Add a language option to `CreateGameService` and a language button in `GameOptionService`. These options are available on every server.
4. Add the `Msg` overloads on MessageHelper and Buttons, plus `DiscordLimits` guards. Overlong modal titles and labels fail in tests and are truncated with a log at runtime.
5. Sorting and paging. Switch the 56 label and name sorts (`compareToIgnoreCase` and `Comparator.comparing(...getLabel|getName)`) to an ICU `Collator` for the resolved language, starting with those that build paged menus. Do the same for the ` (A - M)` paging (`MessageHelper.java:599-604`, `ComponentPanel.java:169-170`, `ListSetting.java:185-186`).
6. Make `RulesLinkInjector` run only for English games.
7. Images:
   - add the Cyrillic fallback font in `src/main/resources/font/` and route text through `ImageText`;
   - route the 47 raw `drawString` calls (22 files) through the helper;
   - give the 32 bare `toUpperCase()` calls in `ti4.image` an explicit Locale;
   - replace hard-coded offsets with measured widths: `TurnOrderTracker.java:85` x+112, `AnchorStats.java:215` x+124, `FollowAndNeighboursLine.java:42` xSpacer 165, `PlayerAreaHeader.java:33` 115, `PriorityTrackSection` `LABEL_WIDTH` 360;
   - replace the character cuts at `AnchorStats.java:103` (11) and `HexTileStats.java:122` (15) with pixel trimming.
8. Add a `PSEUDO` locale (`en-XA`). It stretches every string by about 35-40%, uses accented and Cyrillic characters, and wraps each string in brackets, so unmigrated literals and length overflows stand out.
9. Add the CI suite from §6.

Exit criteria:
- With all bundles English, output is byte-identical to today. A golden test covers about 20 representative sends (including several with apostrophes and braces) and one fixture map render.
- A `PSEUDO` game runs with no failures.
- A map with Cyrillic player names renders real glyphs (`canDisplayUpTo == -1`).
- `Game.language` survives save, load, Postgres reconciliation and snapshot copy.
- Games default to English.

### Phase 0C: Slash-command descriptions and /help (first Russian-visible ship)

Tasks:
1. Generate `i18n/commands.properties` with a test-scope dumper that walks `SlashCommandManager.getCommands()`. Attach the localization function in `ParentCommand.register` and `ContextCommandManager`.
2. Harden `JdaService.startBot` (:408-427), as in §3.8:
   - wrap each `command.register(commands)` in its own try, so a client-side throw skips one command, not the guild;
   - add a failure callback on `commands.queue(...)` that alerts the maintainers (open question 16 names the owner);
   - when a localized bulk update fails, retry that guild without localizations.
3. Check the longest localized field lengths with `SlashCommandLimitsTest` (§6).
4. Translate player-facing slash names, descriptions and choice labels. Include the `/bothelper` parent and `create_game_channels`. Leave other bothelper subcommands and admin, developer and testbed commands in English.
5. `HelpCommand.showHelpText` (:47) looks for `help/<lang>/<file>` first, using `Lang.of(event, game)`. Translate `NewPlayerIntro.txt`, `HowToPlayTI4.txt` and the live `/help documentation` reply first. The documentation reply uses `Documentation.txt`. Command paths inside the files stay English. The Russian help states that typed text commands (whisper, `endofround`) are English.

Exit criteria:
- A Russian-locale client shows Russian names and descriptions.
- A deliberately overlong Russian description fails the build.
- In a staging guild, a forced server-side rejection triggers the alert and the unlocalized re-registration.
- Every guild registers even if one command throws.
- English clients see no change.

### Phase 1: Core gameplay flows (closed Russian beta)

Sizing: the six files named below hold about 1,091 button calls (282+250+182+142+124+111), many with dynamic labels. Expect **about 1,500-3,000 keys** and many dozens of PRs. A single Russian reviewer will be the bottleneck, so recruit at least two (§7).

Tasks:
1. Migrate whole-sentence templates and button labels one flow per PR, under the ratchet. Order:
   1. turn start, end and pass, plus the TURN header;
   2. cron auto-pings and reminders (`AutoPingCron`, the autoping service, `FastScFollowCron`, `TechSummaryCron`, `EndOldGamesCron`), resolving `Lang.of(game)` explicitly, because these are among the most frequent game-channel messages;
   3. strategy card play and follow (`PlayStrategyCardService`, `ButtonHelperSCs`);
   4. tactical action, movement and production, plus the `Done*` buttons;
   5. combat (`StartCombatService` and the `displayUnitRoll`, `displayHitResults` and `displayCombatSummary` family);
   6. action card play and Sabotage (`ActionCardHelper`);
   7. exploration;
   8. status phase and scoring;
   9. agenda voting (За/Против, Elect Player);
   10. transactions (`TransactionHelper`);
   11. cards-info thread headers (for the thread names see §3.9).
2. Start with the files that build the most buttons: `ButtonHelper.java` 282, `ActionCardHelper.java` 250, `StartCombatService.java` 182, `ButtonHelperFactionSpecific.java` 142, `PlayStrategyCardService.java` 124, `TransactionHelper.java` 111.
3. Turn the static `Buttons` constants these flows use into factory methods. Replace `pluralize` with `Plural`, and pass `%.Nf` values as plain numbers, in migrated files. Add a localized FoW placeholder.
4. Translate the `common.*` keys (Done, Decline, Yes/No, pagination, errors) and the `image.*` labels.
5. Add a Russian appendix to `BOT_MESSAGE_STYLING.md` and `docs/i18n/GLOSSARY_ru.md` (§7).
6. Re-measure the AI branch's English label dependencies. Players can select Russian on any server. Games with AI seats are forced to `en`.

Exit criteria:
- Beta tables finish at least 3 full games in Russian with no logic regressions.
- Runtime truncation warnings for Russian keys are 0.
- An "English leak" debug counter (String-overload sends in Russian games, grouped by caller package) is below a threshold the maintainer sets.
- The migrated packages are at their ratchet floor.
- A Russian reviewer has signed off on the glossary.

### Phase 2: Official data names, images and Cyrillic search (open opt-in)

Use the supplied English and Russian references to match component names to stable model IDs. See §7 for the recorded approval and source links.

The 2-1 loader accepts `name` and model-specific `shortName` fields. It validates locale folders, canonical model IDs and values before replacing the display registry. Rule text fields can be added when their display callers are ready.

The first 2-3 change connects `Arg.model` to the name overlay and uses translated short names on planet and technology strips in player-area images. Long localized labels fit into two columns when space permits. Missing fields fall back to English.

Action card play and private hand views, and agenda reveals and private previews, use the same name overlays. The agenda type and common voting targets and the Twilight Kart Starflare override use message bundles.

Relic and promissory note views use the overlays for names in Discord and short names on text-rendered player-area strips. Attached planet labels use the planet's short-name overlay where available.

Leader and ability names use overlays in Discord info views and text-rendered player-area strips. Leaders with Twilight's Fall variants can supply separate `tfName` and `tfShortName` fields, alongside the standard `name` and `shortName` fields. Franken views keep their alternate rules text.

The first production overlays cover factions, planets, standard Strategy Cards, general technologies and generic units. Strategy Card selection, queues and play, technology views, and planet info use the translated names. The faction tabs also supply leader, ability, promissory note, faction technology and faction unit names. Generic promissory note variants share the base translation across colors. The public and secret objective tabs supply 80 objective names for reveals, cards-info, map scoring displays, and search. The action card, agenda, exploration, and relic tabs add another 308 IDs. The import matches cards by their English IDs or names and checks their effects to resolve rows ordered differently in the Russian workbook.

The `/find` command matches translated names and short names, folds ё and е together, and keeps component IDs as autocomplete values. It renders results in the game language or, outside games, the Discord locale where the component view supports it. The older component search commands also match Cyrillic and use localized result and choice names when Russian is selected. The search category and source menus, search feedback, and the Discord descriptions for help, search and user settings also have Russian translations. The two sheets also supply 136 tile labels and all 20 Galactic Event titles. Twilight’s Fall Strategy Card titles use the names from the existing localized artwork. The search results and Players’ Choice event menus use those names. The planet tab supplies 15 legendary ability titles for planet info and ability reveals. The shared component vocabulary covers planet status and attachments, tile and planet descriptions, technology requirements, and Strategy Card ability headings. Map and tile catalogue renders use the existing localized tile artwork where a file is available. Shared maps select the game language and private Fog of War maps select the viewer’s language. Some existing tile labels use a different spelling from the component overlays. Search accepts 39 of those artwork spellings as aliases, including «Жорд» for «Земра». Display names come from the supplied sheet. Unit upgrade variants share the names of their matching technology cards. The Keleres systems and locked Nexus use the translated names of their component planets.

Tasks:
1. Add Russian overlays for `name` and `shortName` in every official folder (1,602 entries), plus the `data_vocab` bundle.
2. Wire `LocalizedText` into `Arg.model`, the `getRepresentation*(Lang)` and `getRepresentationEmbed(..., Lang)` methods, and the image card strips. Those strips are 100-150 px wide, so they need shrink-to-fit and a two-line split for long one-word Russian names.
3. Search and autocomplete:
   - `FindService` normalizes with `[^\p{L}\p{N}]+` instead of `[^a-z0-9]+` (`FindService.java:26,200-207`), lowercases with `Locale.ROOT`, and folds ё to е;
   - `AutoCompleteProvider` (:313, 324, 417, 606), `EmbeddableModel.search` and the `*Model.search` methods index the English name, the Russian name and Russian `searchTags`;
   - `AliasHandler.resolve*` resolves exact Russian overlay names when unique within the component type. Additional nicknames can go in `alias/ru/*.properties`;
   - `Choice` values stay ids or aliases, and one helper caps choice names at 100 characters;
   - transliteration ("sabotazh") is a later option (open question 17).
4. Russian help ships for the active text help commands and Fog of War onboarding. Legacy reference files remain available in English.
5. Open the language setting to all games. It stays opt-in, with `en` as the default.

Exit criteria:
- `DataOverlayTest` is green, and name coverage for official sources is 100%.
- A golden Russian map render shows no missing glyphs and logs no overflows.
- Typing a Cyrillic name returns every official faction, planet, action card and tech.

### Phase 3: Rules text and the long tail, by ratchet (ongoing)

Tasks:
1. Official rules-text overlays (base, PoK and codices, about 132k characters). Permission recorded 2026-12-18; the text is imported from the Russian reference workbook into the overlays' text fields, matched by Russian name. Done: action cards (window and effect), public and secret objectives, agendas, promissory notes, exploration and relics, generic and unit upgrade technologies, strategy cards, and faction text (abilities, leaders, faction technologies, unit abilities, breakthroughs; Twilight's Fall leader text has no row and stays English).
2. Migrate packages in order of the measured leak counter: faction handlers, draft and setup, Components V2 panels, the remaining cron messages, modals, and the remaining ephemerals.
3. Optional per-language term lists for `RulesLinkInjector`.
4. Website: `website/AsyncTi4WebsiteHelper.java` and `spring/api/webdata/FogWebDataService.java` export ids alongside or instead of names, and localized payloads follow.
5. A locale-aware asset lookup, if a licensed Russian image set exists.
6. Allow Russian in games with AI seats once the AI matches only on `handlerId` and custom_id.

Exit criteria:
- The ratchet baseline shrinks every release.
- The leak metric stays below the agreed level, for example 10% of sends.
- A trial second language (for example de or pt-BR) needs only a `SupportedLanguage` entry, bundles and an overlay folder.

---

## 6. Contributor workflow and CI checks

### For developers who don't translate (most contributors)

1. Add the English sentence to the area bundle, e.g. `i18n/messages/ac.properties`: `ac.played={player} played the action card _{card}_.` Use named arguments and ICU plurals for counts. **Write apostrophes as `''`.**
2. Send it with `MessageHelper.sendMessageToChannel(channel, Msg.of("ac.played").with(...), game)`. Use `Msg` with a `Player` destination for private surfaces.
3. Pass players only as `Arg.player(...)`, components only as `Arg.model(...)`, and decimals as plain numbers.
4. **Do not edit `*_ru.properties`.** A missing Russian key falls back to English and appears in the coverage report. It does not fail the build.
5. Outside migrated packages, plain English literals are still allowed. Inside a migrated package (listed in `src/test/resources/i18n-ratchet.txt`), the ratchet fails if you add a literal argument to `MessageHelper.send*` or `Buttons.*`.
6. Rules for everyone, to be added to AGENTS.md:
   - never put display text in a custom_id or select value;
   - never branch on `getLabel()`, `getContentRaw()` or an embed title;
   - game thread names come only from the name classes in §3.9;
   - keep `Constants` and default option names stable;
   - pass Game or Player explicitly inside `.queue()` callbacks and cron jobs;
   - use `Plural` for counts in migrated code;
   - never call `Locale.setDefault`.
7. Run with the `PSEUDO` locale locally to spot unmigrated text and overflow.

### CI tests

All tests live in `src/test/java` and need no Spring context, like `SlashCommandLimitsTest` and `AgentSegregationTest`. They reach the bundles through the `Texts.getBean()` fallback (§3.3).

| Test | Enforces | Fails build? |
|---|---|---|
| `BundleIntegrityTest` | Every pattern parses as ICU. Every ru key exists in en (no stale or typo keys). Placeholder names match per key. Russian `plural` blocks contain `one`, `few` and `many`. No empty values. **Apostrophes and braces**: a lone `'` next to a letter is flagged, and each pattern rendered with sample args must contain no stray quote characters or lost text. **One area per key**: no key in more than one `MessageSource` base file, and each key's prefix matches its area. `commands*` keys are checked separately | yes |
| `MessageKeyHygieneTest` | The same English text appears under one key per kind (label, sentence, modal title and so on) unless listed in `duplicate_text_allowlist.txt`; no key section is named after a Java class or a catch-all | every PR |
| `TranslationIntegrityTest` | The translation half of the bundle checks: every ru key exists in en, placeholder names match, Russian plurals have every form. `BundleIntegrityTest` only prints these | only with `-Plocalization-tests` |
| `UsedKeysTest` | Scans source for literal keys in `Msg.of`. Each must exist in the en bundle. Unused en keys are reported | yes for missing, report for unused |
| `MessageSourceUsageTest` | No call in `src/main/java` to `MessageSource.getMessage`, `ApplicationContext.getMessage` or `MessageSourceAccessor`. All bot text goes through `IcuMessageSource.format` | yes |
| `TextsFallbackParityTest` | The Spring `Texts` bean and the no-context `Texts.getBean()` fallback use the same basenames and settings, and render the same output for sample keys in every language | yes |
| `IcuFormatConcurrencyTest` | Plural and number messages rendered from many threads match single-threaded output (each call formats on a clone of the cached `MessageFormat`) | yes |
| `DiscordLimitsI18nTest` | Renders every suffixed key in every language with long sample arguments (e.g. 40-character names) and checks the §3.4 limits | yes |
| `SlashCommandLimitsTest` (extended) | Builds every command the way startup does, with the localization function attached. Mirrors Discord's server-side rules: localized descriptions and choice names 100 chars or fewer; any localized name matches `^[-_\p{L}\p{N}]{1,32}$` and is lowercase. Every `commands_ru` key maps to a real command path. Per-command payload stays under 8,000 characters counting the longest version of each field, reported for `/game`, `/player` and `/special` | yes |
| `DataOverlayTest` | Each overlay id exists in Mapper with an official source. Fields belong to that model type. Formatted values fit embed field 1024, button 80 and select 100. Reports coverage per folder | yes, plus a coverage report |
| `TextAsLogicGuardTest` | No new content, label or embed-title conditions, no labels echoed into messages, no display names in ids | yes |
| `I18nRatchetTest` | Per-package count of String-literal arguments to `MessageHelper.send*` and `Buttons.*`, against a checked-in baseline. Migrated packages cannot regress | yes |
| `ImageTextGlyphTest` | A PSEUDO and a Russian fixture render have no missing glyphs | yes |
| `GameLanguagePersistenceTest` | The language survives save, load, `GameSnapshots.copy` and `GameEntityMapper` | yes |
| `CyrillicSearchTest` (Phase 2) | `FindService` and autocomplete return results for Cyrillic and ё/е queries | yes |
| `TranslationCoverageReport` | Percentage translated per area | never fails, prints only |

---

## 7. Translation sourcing and QA

- **Terminology.** Use the official Russian edition by Hobby World ("Сумерки Империи", including Prophecy of Kings) for component names and game terms, so players recognise their physical cards. Hobby Games lists the Russian Thunder's Edge expansion with Twilight's Fall and Codex components. [Russian product contents](https://hobbygames.ru/sumerki-imperii-chetvjortaja-redakcija-grozovoj-rubezh)
- **Glossary.** Create `docs/i18n/GLOSSARY_ru.md`: a table of English term, `GLOSSARY.md` anchor, Russian term, source (Hobby World / community / bot) and notes. It covers abbreviations used in labels and images, such as TG, VP, CC, SC and AC (candidates ТГ, ПО, СК, to be agreed with the community). Add Russian terms only when players actually use them, matching the existing glossary rule.
- **Licensing decision.** On 2026-12-09, the project requester confirmed permission to use the Russian localization. The English and Russian spreadsheets supplied for this work are the matching references for the component-name overlays. [English reference](https://docs.google.com/spreadsheets/d/11sQx8tPPItgQyUE4kyaM1SleYNOTSiPTSTwDJ1XKTxQ/edit) · [Russian reference](https://docs.google.com/spreadsheets/d/1Qid8xI1j6Z1GIlJ4jqOq0J-F16nTj4nRjTvBIPdbF-g/edit)
  - The Russian workbook has an empty Breakthrough tab and lacks separate Twilight’s Fall tabs. Publisher examples verify the Last Bastion breakthrough and fourteen Twilight’s Fall component titles. For 33 more Twilight’s Fall abilities, the bot reuses a Russian ability or promissory note title where both the faction and English title match. These reused titles still need comparison with the printed cards. Other Twilight’s Fall technology names that duplicate an existing Russian technology need disambiguation for typed commands. [Thunder’s Edge rules, p. 8](https://hobbygames.ru/download/rules/sumerki-imperii-grozovoj-rubezh-rules.pdf#page=8) · [Twilight’s Fall rules, pp. 6 and 9](https://hobbygames.ru/download/rules/sumerki-imperii-grozovoj-rubezh-dop-rezhim.pdf#page=6)
  - Four additional leader titles come from community faction references. [The Nomad](https://twilight-imperium.fandom.com/ru/wiki/Кочевник) · [The Naalu Collective](https://twilight-imperium.fandom.com/ru/wiki/Клубок_Наалу) · [The Emirates of Hacan](https://twilight-imperium.fandom.com/ru/wiki/Хаканские_Эмираты)
  - Names only is lower risk than full rules text. Lore is never translated by the bot's own translators.
  - Without permission, ship the bot's own translations of rules text, with recorded provenance.
- **Style.** A Russian appendix to `BOT_MESSAGE_STYLING.md` covers:
  - gender-neutral subjects (`{player}: ...`, passive forms);
  - nominative names in «»;
  - sentence-case buttons;
  - how the English emphasis conventions map (`_card_`, `**SC**`, ALL-CAPS unit abilities);
  - the leader naming form that replaces "Name, the Faction rank";
  - За/Против for agenda votes;
  - decimal comma, and `<t:>` timestamps for times.
- **People and tooling.**
  - Name 2-3 volunteer translators and **at least two** Russian reviewers, so Phase 1's dozens of PRs do not queue behind one person. Set CODEOWNERS on `src/main/resources/i18n/**/*_ru*`, `help/ru/**`, `data/i18n/ru/**` and `alias/ru/**`.
  - Start with plain PRs. Move to Weblate or Crowdin (both free for open source, both validate ICU) once the volume justifies it.
  - A small sync tool writes a hash of the English text as a comment next to each Russian key, so stale translations are flagged.
- **Length QA.**
  - Russian text is typically 15-30% longer than English. Discord counts characters, not bytes, so each Cyrillic letter counts as one.
  - Shorten in advance the 13 `Label.of` literals of 30-43 characters (e.g. "Slice String (pipe-separated, 3 tiles each)" at 43), and the 37-character modal title "Import (replaces only what you paste)", which reaches about 45-48 at +30% against a limit of 45.
  - Four literal labels are 62 characters or longer, e.g. "Proceed to Strategy Phase (will refresh all cards and ping the priority player)" at 79.
  - The bigger risk is the about 1,205 dynamic labels that concatenate long Russian names. Silent truncation could make two buttons look identical. Use short labels, move detail into the message body or a select description, and rely on the limit test.
- **Beta QA.**
  - Volunteers play beta games and report issues in a dedicated channel.
  - Every flow PR gets a Russian reviewer's sign-off.
  - Testbed: `TestBedPress` stubs `getUserLocale` to ENGLISH_US, presses buttons by label, and `TestBedScriptRunner.java:368` matches `CARDS_INFO_LAST_TEXT` content. A Russian testbed run therefore needs id-based pressing first, and any testbed change needs the developer's explicit permission.

---

## 8. Risks and mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Text used as logic: deleteButtons labels, votes or SC number parsed from labels, the damaged-retreat flag, `isTurnButtonMessage`, 21 content checks | Russian games silently skip production finalisation, command-token summaries and payments, retreat the wrong units, or leave stale TURN messages | Phase 0A lands before any translated string ships. A guard test keeps it fixed |
| Names as keys: SC, combat and undo threads, `-actions` channel, objective unpin by embed title | Follow-up threads not found, objectives never unpinned | Names built and recognised in one place (§3.9). Unpin by message id. Language locked after round 1 until 0A is done |
| Server-side rejection of localized commands | The bulk PUT fails silently and the guild keeps stale commands, or has none if new | Client-side rule mirror in the test, failure-callback alert, unlocalized retry, try per command |
| Client-side throw during registration | The guild drops off the whitelist and the bot leaves, as in the 2026-09-20 incident | Try per command, extended `SlashCommandLimitsTest`, names stay English |
| ICU apostrophe and brace escaping | English text loses apostrophes or text after a quote, breaking "byte-identical" output | `''` rule in the guide, `BundleIntegrityTest` apostrophe check, golden sends with apostrophes |
| Mixed-language tables | Confusing shared output | Use the game language for every game message, including private replies |
| Fragment translation gives broken Russian (gender, case) | Low-quality text | Whole-sentence keys, neutral phrasing, nominative names, style appendix, reviewers |
| Discord limits: 80-char labels truncated silently, 45-char modal titles and labels throw | Buttons that look identical, failed interactions | Suffix-based limit tests with long arguments, truncation logs with key and language, shortening in advance |
| Locale lost in `.queue()` callbacks, crons and render threads | English output in Russian games | No ThreadLocal. Explicit Game/Player API, cron resolves `Lang.of(game)` |
| Fog of War leaks through templates | Identity revealed | `Arg.player` is the only player argument and renders through FoWHelper with a localized placeholder |
| No Cyrillic in the Slider font | Map text drawn as boxes | Per-run fallback font (Phase 0B), glyph test, golden renders |
| Fallback font changes look and metrics | Layout regressions | Measured widths, shrink-to-fit, golden images |
| Cyrillic search returns nothing | Players cannot find cards by their Russian names | `\p{L}\p{N}` normalization, ё/е folding, Russian aliases and search tags (Phase 2) |
| Persisted English (fog labels, custom PO names, stats) | Render logic breaks, or mixed old and new text | Store ids and numbers, render at display time, stored prose frozen at write time (§3.10) |
| Persistence: Postgres uses ddl-auto with no Flyway | Columns that break or go stale | Fresh column name with a DEFAULT, MAPPING_VERSION bump, load path that tolerates a missing key |
| AI branch matches English labels and content (counts unverified, drifting) | AI seats stall in Russian games | Pin games with AI seats to `en`. Re-measure at Phase 1 |
| Licensing of Hobby World and FFG text | Legal exposure in an open-source repo | Recorded decision first, names before text, official translations supplied by their translator |
| Translation drift and volunteer churn | Stale or missing Russian | English fallback, key rename on meaning change, hash staleness flags, coverage report, CODEOWNERS |
| Phase 1 volume (1,500-3,000 keys) and a reviewer bottleneck | Beta stalls | Two or more reviewers, flow-by-flow PRs, ratchet so English keeps working meanwhile |
| Partial translation feels broken | Bug reports, lost trust | Closed beta, high-traffic flows first, the leak metric, documented limitations (English art, homebrew, typed commands, long tail) |
| Migration scale (about 9.8k sends, about 5.6k buttons) while contributors keep adding English | Effort stalls with mixed patterns | Per-package ratchet, no forced Russian, long tail accepted as English |
| ICU4J size (about 14 MB) and parse cost | Larger jar, slower hot paths | Compiled pattern cache, formatted on per-call clones. Measure startup time |
| Text rendered before the Spring context exists (tests, static initializers, startup) | `ApplicationContext not initialized` exceptions, or a second differently configured source | `Texts.getBean()` falls back to one lazily built source from the same factory as the bean; a test compares the two |
| Someone calls Spring's `getMessage(...)` | Text formatted by `java.text.MessageFormat`, with broken plurals and quoting | All bot text goes through `IcuMessageSource.format`. The bean is not the context `messageSource`. `MessageSourceUsageTest` fails on `MessageSource`/`ApplicationContext` `getMessage` and `MessageSourceAccessor` use |
| Shared ICU `MessageFormat` used from many threads | Corrupted text or exceptions under load | Format on a clone of the cached instance; `IcuFormatConcurrencyTest` |

---

## 9. Open questions for the maintainer

1. Do Russian players use the official Hobby World Russian component names at the table, or the English ones? This decides whether Phase 2 name overlays are wanted and how much pressure there is on label length.
2. Component-name permission was recorded on 2026-12-09 (§7), rules-text permission on 2026-12-18 (Phase 3), and on 2026-12-28 the project requester confirmed that the translator gave the project the official translations, flavour text included.
3. Who are the first translators and the (at least two) reviewers? Is there a Russian community Discord server, and if so, is a guild default language wanted?
4. Do official Russian editions of Thunder's Edge, Twilight's Fall and the codices exist? If not, where does that terminology come from?
5. Who may set a game's language, and when? The proposal: the creator at setup, or anyone with game-options rights before round 1. After round 1, changes are only allowed once Phase 0A is done, and are announced. Is a permanent lock after round 1 preferred instead?
6. The game language applies to private and public messages alike (§3.2).
7. Which Cyrillic fallback font fits the style (Exo 2, Russo One, Noto Sans Display)? Is commissioning a Cyrillic Slider extension worth it?
8. Should Russian be blocked in games with AI seats until the AI branch is label-independent, or should the AI read a parallel English rendering?
9. Is ICU4J acceptable as a dependency at about 14 MB? Decided: Spring `MessageSource` for loading and lookup, ICU4J for formatting (§3.3). The size is the only open part. The alternative is plain Spring with a hand-written Russian plural helper in Java, which takes plurals out of the bundle files.
10. Translation tooling: plain PRs, or Weblate or Crowdin? Who owns the sync?
11. Should Phase 0A ship now as a standalone refactor series, whether or not localization goes ahead?
12. Discord localizes slash names for Russian clients. Keep default names and all internal identifiers stable.
13. Channel and thread names: answered on 2026-12-27, game threads and the actions channel follow the game's language (§3.9).
14. Should typed text commands (whisper `to<color> `, `endofround`) accept Russian aliases such as `кому`, or stay English?
15. Should faction names stay English everywhere, even when other component names are localized? They appear in colours, stats and pings.
16. Who receives the alert when Discord rejects a localized bulk command update, and through which channel?
17. Cyrillic search: is ё/е folding enough, or is transliteration ("sabotazh") wanted too?
18. ~~Should custom public objective saves migrate from English names to ids, or should dual-read stay for good?~~ Decided 2026-12-08: dual-read, migration deferred. Is all stored prose frozen in the language it was written in (the proposal), or should any of it be re-rendered?
19. Number format: decimal comma in Russian output (the proposal)? Should all times move to Discord `<t:>` timestamps?
20. What leak or coverage threshold opens Russian beyond the closed beta? The website has its own Russian version.
