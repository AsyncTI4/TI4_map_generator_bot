# Bot Messages
- Card names should be `_italicised_`;
- Unit abilities should be `ALL CAPS`;
- Strategy cards and faction abilities should be `**bolded**`;
- Leaders should be written as `Name, the Faction rank`;
	- If the player has Ssruu, the leader should be written as `Clever, Clever Name, the Faction/Yssaril rank`;
	- Nomad agents are `Name, a Nomad agent` (indefinite) and Naaz-Rokha leaders are `Name, the Naaz-Rokha Ranks` (plural);
- Flagships should be written as `the Name (the Faction flagship)`;
	- Other faction units should be written as `a Name (Faction unittype)`
- Emphasis and list item text headers should be `__underlined__`;
- Agenda outcomes should be `"For"` and `"Against"`;
- Agenda timing abilities should be `"when"s` and `"after"s`;
- Reminder text should be `-# small text` on a new line;
- Text should be in sentence case;
- Text should read as a proper sentence (including period);
  - Messages that ping a player should usually begin with "@player, [message...]", with the first word of message not being capitalised;
- Abbreviations should be avoided;
	- Use "command token from [their] tactic pool" etc.;
- Bot commands should be ``` `teletext` ```;
- Reference to the cards info thread should be ``` `#cards-info` thread```;
- Avoid "use buttons" in favour of "please choose the [game object] that you with to [whatever]"
# Buttons
- Text should be in Title Case;
- Ability use should be `Use AbilitySource`;
	- Any clarifications (e.g. faction, source type, effect) should be in the message e.g. `you may use the Faction AbilitySource technology to do whatever.`;
- Abbreviations should be used if required for text length reasons;
	- Use "Tactic Token" instead of "Tactic CC" etc.;
- Leader names should be written as `Faction Rank`;
- No text formatting;
- No period;
# Data
- For unit upgrade technologies, attributes on a single line in title case without period, keyword abilities on a single line in all caps without period, text abilities on another line(s)
    - E.g. war sun "Cost 12, Combat 3(x3), Move 2, Capacity 6\nSUSTAIN DAMAGE, BOMBARDMENT 3(x3)\nOther players' units in this system lose PLANETARY SHIELD."
    - E.g. space dock "PRODUCTION X\nThis unit's PRODUCTION value is equal to 4 more than the resource value of this planet.\nUp to 3 fighters in this system do not count against your ships' capacity."
- For unit themselves, no attributes or keyword abilities in ability text field(s) - these are taken from dedicated data fields
    - E.g. war sun "Other players' units in this system lose PLANETARY SHIELD."
    - E.g. space dock "This unit's PRODUCTION value is equal to 4 more than the resource value of this planet.\nUp to 3 fighters in this system do not count against your ships' capacity."
- For technologies and unit abilities, split unrelated abilities by a single newline
# Vocabulary
- Short faction names should be what appears on their promissory notes/unit upgrades;
  - In particular, "N'orr", "Creuss", "Vuil'raith", "Ul";
- "~~want~~ _wish_"
- "~~person~~ _player_"
- "~~refresh~~ _ready_ card"
- "~~tech~~ _technology_";
- "technology ~~skip~~ _specialty_";
- "~~own~~ _control_ a planet";

# Russian localization

Use the [Russian glossary](docs/i18n/GLOSSARY_ru.md) for game terms and the [localization plan](docs/LOCALIZATION_PLAN.md#7-translation-sourcing-and-qa) for translation review and licensing.

- Address players with «вы» and an action they can take. When `{player}` is a mention, emoji, or colour, prefer impersonal phrasing or a passive construction. For example, `{player}: получено 2 жетона приказов.`
- Keep component names in the nominative and put them in «ёлочки» in prose. Use an ordinary noun before the name so that the noun carries the case, as in `разыграйте карту действия «{card}»`. Use the English model name until a localized name is available through the overlay.
- Use sentence case for Russian buttons and omit the final period. Prefer short verbs such as `Выбрать систему` or `Завершить ход`. Use `За` and `Против` on agenda vote buttons and `«За»` and `«Против»` in vote summaries.
- Keep card names italicized, strategy cards and faction abilities bold, and unit ability keywords in capitals. For example, use `_«{card}»_`, `**«{strategyCard}»**`, and `ПРОИЗВОДСТВО`. Keep reminder text on a new line after the Discord `-# ` marker.
- Use the rank first in a leader description, such as `агент фракции «{faction}» — «{name}»`. If a leader has an extra qualifier, keep it in the localized template so that it can be placed next to the rank or name. In a button, use a short action and put the full leader name in the surrounding message.
- Translate the full ICU pattern so that word order, inflection, punctuation, and Markdown can move together. Preserve the argument names. Russian cardinal plurals need `one`, `few`, `many`, and `other`. Check 1, 2, 5, 11, and 21. For example, `{count, plural, one{# жетон приказа} few{# жетона приказа} many{# жетонов приказов} other{# жетона приказа}}`.
- Let ICU format decimal numbers so that Russian output uses a decimal comma. Use Discord `<t:…>` timestamps for times. Keep command paths, typed command prefixes, Discord channel names, and component IDs in their existing form.
- Check the longest rendered button or select label with realistic arguments. For a map label, check the rendered glyphs and the available pixel width at the font size used by that surface.
