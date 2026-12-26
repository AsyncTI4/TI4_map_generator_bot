# Russian section in the central AsyncTI4 hub

Use the existing primary Discord server and game hosts. Keep the English forums in their current categories.

## Discord setup

1. Create a dedicated **Русский** (Russian) category in the primary hub. Create the recruitment forum **создание-игр** (making-new-games) inside it. The bot uses the forum name for new posts and its parent category for Russian controls. Keep English recruitment and matchmaking outside this category. Optionally add the forum **создание-закрытых-игр** (making-private-games) to the same category for groups that already have their players. Its posts get signup and launch buttons but no matchmaking buttons, and close after launch like other signup posts. As in the English private forum, players may go one game over their limit.
2. Add **общение** (general-chat), **помощь-с-ботом** (bot-help), **летопись-партий** (game-chronicles) and a single dedicated text or forum channel named **поиск-замены** (finding-replacements). The replacement channel is resolved by name across the primary server, so name it exactly `поиск-замены`. The English in parentheses throughout this guide is a translation, not part of any name.
   Optionally add the text channel **вопросы-по-правилам** (rules-questions), the Russian counterpart of `ti4-rules`. Questions sent with `/rules ask` go there when the question contains Cyrillic or the player's Discord is in Russian, which is when the command appears as `/правила спросить`. Without exactly one such channel, they go to `ti4-rules`.
3. Create a post such as **Подбор игроков** (Matchmaking) inside the recruitment forum for the matchmaking buttons, like the **Matchmaking - Queue Here!** post in **making-new-games**, and pin it so it does not archive. There is no separate matchmaking channel. Once the bot can see the required channels and role, run `/developer post_matchmaking_buttons` in that post. If the post is created while Russian recruitment is already running, the bot also adds its usual signup message there; delete that message. Recruitment posts use the same layout as the English ones. `/game create_game_button` posts the same signup message in any existing post.
4. Offer English and Русский (Russian) as independent choices in Community Onboarding. Let members select both. Grant the self-selected Русский (Russian) role access to the public Russian category and publish translated rules and instructions. Keep existing English access intact.
5. Create a separate staff role such as **Помощник бота** (Bot helper). Allow players to mention it. Restrict **журнал-обращений** (Support request log) to trusted staff and the bot. If it shares the Russian category, override inherited permissions to keep it private. Never make helper roles self-assignable.
6. Grant the bot permission to read and send messages, manage forum posts, threads and game channels, mention helpers, attach maps and create invites as on existing game hosts.

## Bot configuration

The bot finds **создание-игр** (forum), **журнал-обращений** (private text), **летопись-партий** (public text) and **поиск-замены** (forum or text) by name on the primary hub. Each lookup must have exactly one match. The primary **Помощник бота** role is identified by Discord ID `1585327334129405963`. Recreating it requires updating the ID in the bot. Missing or ambiguous resources block Russian recruitment.

On approved game hosts, only a single unmanaged role named exactly **Помощник бота** (Bot helper) grants local Russian helper access. Create it on every game host. Someone with the primary role can then take it on any host they have joined with `/bothelper manage_roles`, and the Bothelper dashboard lists how many helpers each host has. Restrict role creation, renaming and assignment to trusted staff. On hosts without that role, players can ping the existing Bothelper role. The bot forwards the request to Russian support. Global staff keep their existing authority.

Keep database persistence enabled for queue entries and Cyrillic roster names.

## Routing and permissions

- In **Additional Settings** (Настройки подбора), select **Game languages** (Языки игры). Choose English, Russian or both. Leave both boxes unchecked to use the language of the **Queue for Game** or **Найти партию** (Find a game) button you press. The Discord client language does not affect matching.
- Each group member's choice applies separately. An unset preference uses the queue button's language. A group can play only in a language accepted by every member. The bot declines a queue request when no shared language is available. TIGL requires English.
- One queue entry can appear in both language sections. The confirmation lists the eligible languages. Changes apply the next time you queue. To change an active search, leave and requeue. Existing entries keep the language of the section where they joined. Joining or launching any game removes the player from the queue in both sections.
- **Найти игроков** (Find players) fills a roster in the recruitment post's language. **Прекратить поиск** (Stop searching) stops that roster's search. **Выйти из очереди** (Leave queue) leaves the group or queue. Automatic matches are posted in the forum for the matched language.
- The normal host allocator places games on available servers. The saved game language controls game messages, support routing, replacement links, summaries and rematches. Hosts use the standard game archive. General moderation stays centralized.
- Russian helpers can assist with launches in the Russian section. They skip the 10-minute launch cooldown and the game limit there, as Bothelpers do. On their own host they can repair Russian games with `/bothelper fix_channel_permissions`, replace players with `/game replace` and end games with `/game end`. The role gives visibility to Russian games when they are created, cloned or switched to Russian, and loses it when a game is switched to English. For a game made before the role existed, run `/bothelper fix_channel_permissions` with the game name from any channel on that host. Non-player helpers can also receive thread-management permissions. Review Discord permission overrides when staff change.
- The support log receives a link to the request. The bot does not copy private cards-info messages or add helpers to a private thread.

## Live checks

1. Join with only Русский (Russian), then with both language roles. Confirm translated instructions and buttons in the Russian forum with an English client. Check that neither role grants staff access.
2. Verify blank preferences from each queue button. Select both languages, confirm both views show the same entry, and check that filling a roster in one section removes the entry from both. Try a group with no common language. Check queue views, automatic matches and roster searches, including after a restart. Each post must appear in the corresponding forum.
3. Launch a Russian and an English game on the same satellite. Verify the Russian game keeps its language through invites, game setup, archive and rematch. Test a Cyrillic game name across roster edits.
4. Test public and private support pings. Verify that a Russian helper can repair the Russian game and cannot repair the English game or a game on another host. Verify departures, NPC notices and inactivity prompts link to **поиск-замены** (finding-replacements) and published Russian summaries go to **летопись-партий** (game-chronicles).
5. In a test hub, temporarily rename a required Russian text channel. Confirm English recruitment still works, a Russian group formed earlier can be left from the English section, and the bot does not send Russian matches into the English forum.
