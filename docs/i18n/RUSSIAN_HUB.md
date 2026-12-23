# Russian section in the central AsyncTI4 hub

Use the existing primary Discord server and game hosts. Keep the English forums in their current categories. Leave all Russian variables unset to keep English-only recruitment.

## Discord setup

1. Create a dedicated **Русский** (Russian) category in the primary hub. Create a recruitment forum such as **создание-игр** (making-new-games) inside it. The bot uses this forum ID for new posts and its parent category for Russian controls. Keep English recruitment and matchmaking outside this category.
2. Add **общение** (general-chat), **помощь-бота** (bot-help), **летопись-партий** (game-chronicles) and a single dedicated text or forum channel named **поиск-замены** (finding-replacements). The replacement channel is resolved by name across the primary server, so name it exactly `поиск-замены`. The English in parentheses throughout this guide is a translation, not part of any name.
3. Create a post such as **Подбор игроков** (Matchmaking) inside the recruitment forum for the matchmaking buttons, like the **Matchmaking - Queue Here!** post in **making-new-games**, and pin it so it does not archive. There is no separate matchmaking channel. Once the bot is configured and restarted, run `/developer post_matchmaking_buttons` in that post. If the post is created while Russian recruitment is already running, the bot also adds its usual signup message there; delete that message. Recruitment posts also include queue controls.
4. Offer English and Русский (Russian) as independent choices in Community Onboarding. Let members select both. Grant the self-selected Русский (Russian) role access to the public Russian category and publish translated rules and instructions. Keep existing English access intact.
5. Create a separate staff role such as **Помощник бота** (Bot helper). Allow players to mention it. Restrict the Russian support log to trusted staff and the bot. Keep the log outside the public category. Never make helper roles self-assignable.
6. Grant the bot permission to read and send messages, manage forum posts, threads and game channels, mention helpers, attach maps and create invites as on existing game hosts.

## Bot configuration

Set these four repository variables or environment variables to distinct decimal IDs from the primary hub.

| Variable | Purpose |
| --- | --- |
| `TI4_RU_FORUM_ID` | Russian recruitment forum |
| `TI4_RU_BOTHELPER_ROLE_ID` | Trusted Russian helper role |
| `TI4_RU_BOTHELPER_LOG_ID` | Private Russian support and game event log |
| `TI4_RU_CHRONICLES_ID` | Russian public game summaries |

Discord roles belong to one server. To give Russian helpers access on satellites, create a trusted role on each host, assign it to the appropriate staff and set `TI4_RU_SATELLITE_HELPER_IDS` to a comma-separated list of those role IDs, one per host. On hosts without a Russian role, players can ping the existing Bothelper role. The bot forwards the request to Russian support. Global staff keep their existing authority.

The deploy, start and restart workflows pass these values to Compose. Restart after configuration changes. Check startup warnings. Missing required resources or ambiguous replacement channels block Russian recruitment. While Russian recruitment is unavailable, **Game languages** is hidden, saved Russian choices are ignored, and players can leave a Russian group or queue from the English section. Keep database persistence enabled for queue entries and Cyrillic roster names.

## Routing and permissions

- In **Additional Settings** (Настройки подбора), select **Game languages** (Языки игры). Choose English, Russian or both. Leave both boxes unchecked to use the language of the **Queue for Game** or **Найти партию** (Find a game) button you press. The Discord client language does not affect matching.
- Each group member's choice applies separately. An unset preference uses the queue button's language. A group can play only in a language accepted by every member. The bot declines a queue request when no shared language is available. TIGL requires English.
- One queue entry can appear in both language sections. The confirmation lists the eligible languages. Changes apply the next time you queue. To change an active search, leave and requeue. Existing entries keep the language of the section where they joined. Joining or launching any game removes the player from the queue in both sections.
- **Найти игроков** (Find players) fills a roster in the recruitment post's language. **Прекратить поиск** (Stop searching) stops that roster's search. **Выйти из очереди** (Leave queue) leaves the group or queue. Automatic matches are posted in the forum for the matched language.
- The normal host allocator places games on available servers. The saved game language controls game messages, support routing, replacement links, summaries and rematches. Hosts use the standard game archive. General moderation stays centralized.
- Russian helpers can assist with launches in the Russian section. On their own host they can repair Russian games with `/bothelper fix_channel_permissions` and replace players with `/game replace`. The role gives visibility to newly created Russian games. Non-player helpers can also receive thread-management permissions. Review Discord permission overrides when staff change.
- The support log receives a link to the request. The bot does not copy private cards-info messages or add helpers to a private thread.

## Live checks

1. Join with only Русский (Russian), then with both language roles. Confirm translated instructions and buttons in the Russian forum with an English client. Check that neither role grants staff access.
2. Verify blank preferences from each queue button. Select both languages, confirm both views show the same entry, and check that filling a roster in one section removes the entry from both. Try a group with no common language. Check queue views, automatic matches and roster searches, including after a restart. Each post must appear in the corresponding forum.
3. Launch a Russian and an English game on the same satellite. Verify the Russian game keeps its language through invites, game setup, archive and rematch. Test a Cyrillic game name across roster edits.
4. Test public and private support pings. Verify that a Russian helper can repair the Russian game and cannot repair the English game or a game on another host. Verify departures, NPC notices and inactivity prompts link to **поиск-замены** (finding-replacements) and published Russian summaries go to **летопись-партий** (game-chronicles).
5. Remove a required Russian setting and restart. Confirm English recruitment still works, a Russian group formed earlier can be left from the English section, and the bot does not send Russian matches into the English forum.
