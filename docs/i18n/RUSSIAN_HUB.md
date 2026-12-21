# Russian recruitment and support

This optional configuration supports one Russian Discord server. Keep the English primary and existing positional guild list unchanged. Invite the bot and create the following resources before enabling the hub. Use a dedicated staff role whose members are trusted with game access.

| Repository variable or environment variable | Discord ID |
| --- | --- |
| `TI4_RU_GUILD_ID` | Russian server, distinct from the primary and satellite servers |
| `TI4_RU_FORUM_ID` | Standard recruitment forum, for example #создание-игр |
| `TI4_RU_BOTHELPER_ROLE_ID` | Trusted local staff role, for example @Помощник |
| `TI4_RU_BOTHELPER_LOG_ID` | Private staff text channel for support, moderation and game events |
| `TI4_RU_ARCHIVE_CATEGORY_ID` | Dedicated category for ended games, for example Архив партий |
| `TI4_RU_CHRONICLES_ID` | Text channel for published summaries and maps, for example #летопись-партий |

Create one dedicated text or forum channel named `#поиск-замены` on the Russian server. This is the local equivalent of `#finding-replacements`. The bot finds it by name. A missing or duplicate channel blocks recruitment.

Copy the six distinct decimal IDs using Discord developer mode. All resources must belong to the configured guild. The deploy, start and restart workflows pass the variables to Compose. An empty guild ID disables registration. Missing, duplicate or unresolved IDs prevent registration at startup. Forum posting and launch check the resources again, so deleting a configured channel can suspend recruitment until it is restored. After changing IDs, restart and check startup warnings.

## Permissions and privacy

- Allow players to mention the helper role. Give the bot access to the forum, staff log, archive, chronicles and replacement channel. It needs permission to manage game roles, categories, channels and threads, read messages, view the audit log, create invites, attach maps, post controls and mention staff. Verify permissions manually. Startup checks resource identity and type.
- Helpers can launch local games, repair local game channel permissions with `/bothelper fix_channel_permissions` and replace players with `/game replace`. On a Russian client, the repair command is `/помощник восстановить_доступ`. The helper role alone grants no global administration, impersonation, user limit overrides or access to another guild’s games.
- Helpers receive game visibility and non-player thread management overrides on new games. This can expose private information. Review old Discord permission overrides when changing roles.
- Restrict the staff log to trusted moderators. Support pings create a link and a resolution button. A private thread ping mentions the role in the log without copying the request or adding helpers to the thread. Other moderation events can contain command details and deleted messages.
- Staff receive game starts, endings and departures locally. Published standard game summaries and maps go to the configured chronicles channel. Only use the archive for finished games. At 45 channels the bot can delete up to three old channels belonging to ended games to make room.

## Smoke check

1. Withhold one ID and confirm registration is skipped. Configure all six and restart. Rename the forum, archive and role in Cyrillic and verify recruitment still works.
2. Create a post using an English Discord client. Check Russian launch instructions, buttons and modals. Add players, set a Cyrillic game name, launch and verify the game language is `ru`.
3. Test pings from a game and a private thread. As a local helper, repair a test game and replace a player. Verify that global commands and repairs targeting another guild are denied.
4. Confirm departures, staff reports and published summaries stay local. End a game, check the archive and start a rematch after the channel move settles. Verify its language and onboarding messages.
5. Queue compatible players in both languages. Check each queue view and let the matchmaker run. Verify complete and partially filled matches stay in their own forum. Check that a Russian post looking for players only draws from the Russian queue, including after a restart.
6. Check the replacement link after a departure, a switch to NPC and a stalled game. It should open the Russian replacement channel.

## Matchmaking

Players choose a language by using the controls on that hub, regardless of the Discord client language. Use **Найти партию** to queue alone or after **Создать группу**. Use **Найти игроков** to fill an existing roster. **Прекратить поиск** stops that post's search. **Выйти из очереди** leaves the player's own queue or group. An account can be in one group or queue at a time and must leave it on the original hub before switching languages.

Existing queue parties and recruitment searches default to English. The database stores the language of new entries and the game name for Russian rosters. Keep database persistence enabled for these features. Satellite hosting, Fog of War and TIGL recruitment remain outside the Russian rollout.
