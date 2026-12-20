# Russian recruitment and support

This optional configuration supports one Russian Discord server. Keep the English primary and existing positional guild list unchanged. Invite the bot and create the following resources before enabling the hub. Use a dedicated staff role whose members are trusted with game access.

| Repository variable or environment variable | Discord ID |
| --- | --- |
| `TI4_RU_GUILD_ID` | Russian server, distinct from the primary and satellite servers |
| `TI4_RU_FORUM_ID` | Standard recruitment forum, for example #создание-игр |
| `TI4_RU_BOTHELPER_ROLE_ID` | Local support role, for example @Помощник |
| `TI4_RU_BOTHELPER_LOG_ID` | Staff-only text channel on that server |

Use decimal IDs copied with Discord developer mode. Leaving the guild ID blank disables registration. The deployment, start and restart workflows pass the variables to Compose. Restart with the new settings and check startup warnings. A missing local role or log has no English fallback.

## Permissions and privacy

- Let players mention the role. Give the bot permission to manage game roles, categories, channels and threads, read messages, post buttons and mention the role in the staff log.
- The role gets the existing Bothelper game visibility and non-player thread management overrides on new games. This can expose private game information. Membership is managed locally and does not grant privileged bot commands. Escalate repairs to an authorized Bothelper.
- The local log receives a link and a resolution button. For private threads the bot pings the role in the log. The link requires access to the original thread. If helpers cannot open it, ask the player to share a safe summary. The bot does not copy the original message or add helpers to the thread.
- Changing the configured role does not rewrite old Discord permission overrides. Review them separately.

## Smoke check

1. Create a forum post with an English Discord client. Verify the Russian buttons and the absence of matchmaking controls. Rename the forum and repeat.
2. Add players, set a Cyrillic game name and launch. Confirm the PBD channels stay local, the game language is `ru` and the recruitment thread closes.
3. Mention the local role from a game and a private thread. Verify local logging and resolution, with no copy in the English ping log. Verify the role alone cannot run privileged commands.
4. Confirm an English recruitment post still offers matchmaking and launches on an English host.

The standard launch flow uses existing translations and English fallback. New keys in setup, common and cron await maintainer translations. The existing roster format, including the game name marker, remains English. Separate matchmaking, satellite servers, local privileged commands, Fog of War and TIGL recruitment are outside this rollout.
