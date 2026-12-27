package ti4.discord.interactions.listeners;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javax.annotation.Nonnull;
import net.dv8tion.jda.api.audit.ActionType;
import net.dv8tion.jda.api.audit.AuditLogEntry;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.guild.GenericGuildEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRemoveEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import ti4.discord.DiscordLanguageConstants;
import ti4.discord.JdaService;
import ti4.executors.ExecutorServiceManager;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.game.persistence.ManagedPlayer;
import ti4.helpers.Helper;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.async.BanCleanupService;
import ti4.service.emoji.MiscEmojis;
import ti4.settings.users.UserSettingsManager;
import ti4.spring.service.deploy.ActiveLeaseService;

class UserLeaveServerListener extends ListenerAdapter {

    @Override
    public void onGuildMemberRemove(@Nonnull GuildMemberRemoveEvent event) {
        if (!ActiveLeaseService.shouldHandleCurrentProcessInteraction()) return;
        if (!validateEvent(event)) return;
        ExecutorServiceManager.runAsync("UserLeaveServerListener task", () -> handleGuildMemberRemove(event));
    }

    private void handleGuildMemberRemove(GuildMemberRemoveEvent event) {
        try {
            event.getGuild()
                    .retrieveAuditLogs()
                    .queueAfter(
                            1,
                            TimeUnit.SECONDS,
                            (logs) -> {
                                boolean voluntary = true;
                                for (AuditLogEntry log : logs) {
                                    if (log.getTargetIdLong() == event.getUser().getIdLong()) {
                                        if (log.getType() == ActionType.BAN || log.getType() == ActionType.KICK) {
                                            voluntary = false;
                                            if (log.getType() == ActionType.BAN) {
                                                BanCleanupService.cleanupBotQuestionChannels(event.getUser());
                                            }
                                            break;
                                        }
                                    }
                                }

                                checkIfUserLeftActiveGames(event.getGuild(), event.getUser(), voluntary);
                            },
                            BotLogger::catchRestError);
        } catch (Exception e) {
            BotLogger.error("Error in `UserJoinServerListener.onGuildMemberRemove`", e);
        }
    }

    private static boolean validateEvent(GenericGuildEvent event) {
        if (!JdaService.isReadyToReceiveCommands()) {
            return false;
        }
        String eventGuild = event.getGuild().getId();
        return JdaService.isValidGuild(eventGuild);
    }

    private static int getInProgressGamesCount(ManagedPlayer user) {
        return (int) user.getGames().stream()
                .filter(mg -> !mg.isHasEnded() && !mg.isHasWinner() && !mg.isVpGoalReached())
                .count();
    }

    private static Game gameWasReallyLeft(Guild guild, ManagedPlayer mPlayer, ManagedGame mGame) {
        Guild gameGuild = mGame.getGuild();
        // trivial checks first
        if (mGame.isHasEnded() || mGame.isVpGoalReached()) return null;
        if (gameGuild == null || !gameGuild.getId().equals(guild.getId())) return null;

        // and then checks that require loading the game
        Game game = mGame.getGame();
        Player player = game.getPlayer(mPlayer.getId());
        if (player.isEliminated() || player.isDummy() || player.isNpc()) return null;
        if (game.isHasHadAStatusPhase() && !player.isRealPlayer()) return null;
        return game;
    }

    private void checkIfUserLeftActiveGames(Guild guild, User user, boolean voluntary) {
        List<Game> gamesQuit = new ArrayList<>();

        ManagedPlayer player = GameManager.getManagedPlayer(user.getId());
        for (ManagedGame game : player.getGames()) {
            Game realGame = gameWasReallyLeft(guild, player, game);
            if (realGame != null) gamesQuit.add(realGame);
        }

        List<Game> russianGames = gamesQuit.stream()
                .filter(DiscordLanguageConstants.RUSSIAN::supports)
                .toList();
        if (!russianGames.isEmpty()) {
            reportLocalDeparture(guild, user, player, russianGames, voluntary);
            gamesQuit.removeAll(russianGames);
        }
        if (!gamesQuit.isEmpty()) {
            for (Game game : gamesQuit) {
                String gameMessage = "Attention " + game.getPing() + ": " + player.getName();
                if (voluntary) gameMessage += " has left the server.\n> If this was not a mistake, you may make ";
                if (!voluntary) gameMessage += " was removed from the server.\n> Make ";
                gameMessage +=
                        "a post in https://discord.com/channels/943410040369479690/1176191865188536500 to get a replacement player."
                                + " You may also use `/player stats` to set them to an NPC"
                                + " (the bot will choose the lowest possible strategy card, play it, and then pass for them every round).";
                MessageHelper.sendMessageToChannel(game.getTableTalkChannel(), gameMessage);
            }
            reportUserLeftServer(guild, player, gamesQuit);

            if (voluntary) {
                String inviteBack = Helper.getGuildInviteURL(guild, 1);
                String primaryInvite = Helper.getGuildInviteURL(JdaService.guildPrimary, 1, true);
                String usermsg = "It looks like you left a server while playing in `" + gamesQuit.size() + "` games.";
                usermsg +=
                        " Please consider making a post in https://discord.com/channels/943410040369479690/1176191865188536500 to get a replacement player.\n\n";
                usermsg += "If this was a mistake, here is an invite back to the server you just left: " + inviteBack
                        + "\n";
                usermsg +=
                        "If you are just taking a break, here is an invite to the HUB server that will last until you're ready to come back: "
                                + primaryInvite + "\n\n";
                usermsg += "Take care!\n> - Async TI4 Admin Team";
                MessageHelper.sendMessageToUser(usermsg, user);
            }
        }
    }

    private static void reportLocalDeparture(
            Guild guild, User user, ManagedPlayer player, List<Game> games, boolean voluntary) {
        var hub = DiscordLanguageConstants.RUSSIAN;
        for (Game game : games) {
            Msg notice = voluntary ? Msg.of("common.support.left") : Msg.of("common.support.removed");
            MessageHelper.sendMessageToChannel(
                    game.getTableTalkChannel(),
                    notice.with("game", game.getPing())
                            .with("player", player.getName())
                            .with("role", hub.helperLabel(guild))
                            .with("channel", hub.replacementLink())
                            .build(game));
            hub.reportGame(Msg.of("common.support.departure")
                    .with("player", player.getName())
                    .with("game", game.getName()));
        }
        if (games.stream().anyMatch(game -> countsAsDrop(player, game))) {
            recordDrops(player, games);
        }
        if (voluntary) {
            MessageHelper.sendMessageToUser(
                    Msg.of("common.support.invite")
                            .with("invite", Helper.getGuildInviteURL(guild, 1))
                            .with("role", hub.helperLabel(guild))
                            .with("channel", hub.replacementLink())
                            .build(hub.language()),
                    user);
        }
    }

    private static String recordDrops(ManagedPlayer player, List<Game> games) {
        var userSettings = UserSettingsManager.get(player.getId());
        String prevRecord = userSettings.getTrackRecord();
        for (Game game : games) {
            userSettings.setTrackRecord(userSettings.getTrackRecord() + "Dropped out of " + game.getName() + ". ");
        }
        UserSettingsManager.save(userSettings);
        return prevRecord;
    }

    private static String generateSingleGameReport(ManagedPlayer user, Game game) {
        Player player = game.getPlayer(user.getId());

        // HEADER
        String websiteLink = String.format("[__[%s](https://asyncti4.com/game/%s)__]", game.getName(), game.getName());
        String faction = player.getFactionEmoji();
        TextChannel channel = game.getTableTalkChannel();
        String tabletalkLink = String.format("[__[" + channel.getName() + "](%s)__]", channel.getJumpUrl());
        String actionsLink =
                String.format("[__[Actions](%s)__]", game.getActionsChannel().getJumpUrl());
        String round = "(Round " + game.getRound() + ")";
        String header = String.format("> %s %s %s %s", faction, tabletalkLink, actionsLink, round);

        // Last player turn start
        game.getLastActivePlayerChange().getTime();
        String lastTurnStart =
                "> -- Last turn started <t:" + (game.getLastActivePlayerChange().getTime() / 1000) + ":R>";

        // Some other player stats to show...
        float value = player.getTotalResourceValueOfUnits("space") + player.getTotalResourceValueOfUnits("ground");
        String valueString = "> -- `" + value + "`" + MiscEmojis.resources + " of units, `"
                + player.getPlanets().size() + "` planets.";

        int mostVPs = game.getRealPlayers().stream()
                .map(Player::getTotalVictoryPoints)
                .max(Integer::compare)
                .orElse(0);
        String vpsStr = "> -- `" + player.getTotalVictoryPoints() + "` VPs -- leader has `" + mostVPs + "`";

        return String.join("\n", header, lastTurnStart, valueString, vpsStr);
    }

    private static boolean countsAsDrop(ManagedPlayer player, Game game) {
        Player seat = game.getPlayer(player.getId());
        if (seat == null || game.getLastActivePlayerChange() == null) return false;
        return seat.getTotalResourceValueOfUnits("space") + seat.getTotalResourceValueOfUnits("ground") > 0
                && Helper.getDateDifference(
                                Helper.getDateRepresentation(
                                        game.getLastActivePlayerChange().getTime()),
                                Helper.getDateRepresentation(System.currentTimeMillis()))
                        < 15;
    }

    private static String generateBothelperReport(Guild guild, ManagedPlayer player, List<Game> games) {
        StringBuilder msg = new StringBuilder(
                "### __" + player.getName() + "__ left " + guild.getName() + " with in-progress games:");
        String separator = "\n-# > --------------------------------------------------";
        msg.append(separator);
        boolean foundOne = false;
        for (Game g : games) {
            foundOne |= countsAsDrop(player, g);
            msg.append('\n').append(generateSingleGameReport(player, g));
            msg.append(separator);
        }
        msg.append("\nUser has **__")
                .append(getInProgressGamesCount(player))
                .append("__** in-progress games and **__")
                .append(player.getGames().size())
                .append("__** lifetime games across all servers.");
        if (!foundOne) {
            return "dud";
        }
        return msg.toString();
    }

    private static void reportUserLeftServer(Guild guild, ManagedPlayer player, List<Game> games) {
        TextChannel moderationLogChannel =
                JdaService.guildPrimary.getTextChannelsByName("moderation-log", true).stream()
                        .findFirst()
                        .orElse(null);
        if (moderationLogChannel == null) return;

        try {
            String msg = generateBothelperReport(guild, player, games);
            if (!"dud".equalsIgnoreCase(msg)) {
                String prevRecord = recordDrops(player, games);
                if (!prevRecord.isEmpty()) {
                    msg += "\nUser had a previous track record of the following: " + prevRecord;
                }
                MessageHelper.sendMessageToChannel(moderationLogChannel, msg);
            }
        } catch (Exception e) {
            MessageHelper.sendMessageToChannel(
                    moderationLogChannel, "reportUserLeftServer method hit the following error: " + e.getMessage());
        }
    }
}
