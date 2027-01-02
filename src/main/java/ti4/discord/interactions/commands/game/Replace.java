package ti4.discord.interactions.commands.game;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.DiscordLanguageConstants;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.statistics.StatsTrackingButtonHandler;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.discord.utility.DiscordThreadUtility;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.TIGLHelper;
import ti4.helpers.TIGLHelper.TIGLRank;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.draft.DraftManager;
import ti4.service.fow.LoreService;
import ti4.service.milty.MiltyDraftDisplayService;
import ti4.service.milty.MiltyDraftManager;
import ti4.settings.users.UserSettingsManager;

class Replace extends GameStateSubcommand {

    private static final Pattern EDGE_HYPHEN_PATTERN = Pattern.compile("^-|-$");

    Replace() {
        super(Constants.REPLACE, "Replace player in game", true, false);
        addOptions(new OptionData(OptionType.STRING, Constants.PLAYER_FACTION, "Player being replaced")
                .setAutoComplete(true)
                .setRequired(true));
        addOptions(
                new OptionData(OptionType.USER, Constants.PLAYER, "Replacement player @playerName").setRequired(true));
        addOptions(new OptionData(OptionType.STRING, Constants.GAME_NAME, "Game name").setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        boolean isBotHelper = CommandHelper.hasRole(event, JdaService.bothelperRoles)
                || DiscordLanguageConstants.RUSSIAN.canRepair(event.getMember(), game.getGuild(), Lang.of(game));
        if (game.getPlayer(event.getUser().getId()) == null && !isBotHelper) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), Msg.of("game.replace.permission").build(game));
            return;
        }

        Player replacedPlayer = CommandHelper.getPlayerFromReplaceEvent(game, event);
        if (replacedPlayer == null) {
            MessageHelper.replyToMessage(
                    event,
                    Msg.of("common.support.missing")
                            .with(
                                    "role",
                                    DiscordLanguageConstants.RUSSIAN.supports(game)
                                            ? DiscordLanguageConstants.RUSSIAN.helperLabel(event.getGuild())
                                            : "@Bothelper")
                            .build(game));
            return;
        }
        if (replacedPlayer.isEliminated()) {
            MessageHelper.replyToMessage(
                    event,
                    Msg.of("common.support.eliminated")
                            .with(
                                    "role",
                                    DiscordLanguageConstants.RUSSIAN.supports(game)
                                            ? DiscordLanguageConstants.RUSSIAN.helperLabel(event.getGuild())
                                            : "@Bothelper")
                            .build(game));
            return;
        }

        OptionMapping replacementPlayerOption = event.getOption(Constants.PLAYER);
        if (replacementPlayerOption == null) {
            MessageHelper.replyToMessage(event, Msg.of("common.support.specify").build(game));
            return;
        }

        User replacementUser = replacementPlayerOption.getAsUser();
        Player alreadyInGame = game.getPlayer(replacementUser.getId());
        if (alreadyInGame != null && !isSpectator(alreadyInGame)) {
            MessageHelper.replyToMessage(
                    event, Msg.of("common.support.alreadyPlaying").build(game));
            return;
        }

        Guild guild = game.getGuild();
        if (guild == null) {
            guild = event.getGuild();
        }
        Member newMember = guild.getMemberById(replacementUser.getId());
        if (newMember == null) {
            MessageHelper.replyToMessage(
                    event, Msg.of("setup.replaceRank.addedPlayerMustBeGame").build(game));
            return;
        }

        if (game.isCompetitiveTIGLGame()) {
            TIGLRank incomingRank = TIGLHelper.rankAtGameStartFor(game, replacementUser.getId());
            if (incomingRank == null) {
                ReplaceRankButtonHandler.warnRankUnverified(event.getChannel(), game, replacementUser);
            } else if (TIGLHelper.isBelowGameRank(game, incomingRank)) {
                ReplaceRankButtonHandler.askToLowerGameRank(
                        event.getChannel(), game, replacedPlayer, replacementUser, incomingRank);
                return;
            }
        }

        performReplacement(game, replacedPlayer, replacementUser, guild, newMember, event.getChannel());
        if (game.isCompetitiveTIGLGame()) {
            TIGLHelper.initializeRanksAsync(game, event.getChannel());
        }
    }

    static void performReplacement(
            Game game,
            Player replacedPlayer,
            User replacementUser,
            Guild guild,
            Member newMember,
            MessageChannel feedbackChannel) {
        Player spectatorToRemove = game.getPlayer(replacementUser.getId());
        if (isSpectator(spectatorToRemove)) {
            game.removePlayer(spectatorToRemove.getUserID());
        }

        // REMOVE ROLE
        Member oldMember = guild.getMemberById(replacedPlayer.getUserID());
        List<Role> roles = guild.getRolesByName(game.getName(), true);
        if (oldMember != null && roles.size() == 1) {
            guild.removeRoleFromMember(oldMember, roles.getFirst()).queue(Consumers.nop(), BotLogger::catchRestError);
        }

        var userSettings = UserSettingsManager.get(replacedPlayer.getUserID());
        userSettings.setTrackRecord(userSettings.getTrackRecord() + "Got replaced in game " + game.getName() + ". ");
        UserSettingsManager.save(userSettings);

        // ADD ROLE
        if (roles.size() == 1) {
            guild.addRoleToMember(newMember, roles.getFirst()).queue(Consumers.nop(), BotLogger::catchRestError);
        }

        Map<String, List<String>> scoredPublicObjectives = game.getScoredPublicObjectives();
        for (Map.Entry<String, List<String>> poEntry : scoredPublicObjectives.entrySet()) {
            List<String> value = poEntry.getValue();
            boolean removed = value.remove(replacedPlayer.getUserID());
            if (removed) {
                value.add(replacementUser.getId());
            }
            // for custodians
            removed = value.remove(replacedPlayer.getUserID());
            if (removed) {
                value.add(replacementUser.getId());
            }
            removed = value.remove(replacedPlayer.getUserID());
            if (removed) {
                value.add(replacementUser.getId());
            }
            removed = value.remove(replacedPlayer.getUserID());
            if (removed) {
                value.add(replacementUser.getId());
            }
        }

        String oldPlayerUserId = replacedPlayer.getUserID();
        String oldPlayerUserName = replacedPlayer.getUserName();
        LoreService.onPlayerReplaced(game, oldPlayerUserId, replacementUser.getId());
        replacedPlayer.setUserID(replacementUser.getId());
        replacedPlayer.setUserName(replacementUser.getName());
        replacedPlayer.setTotalTurnTime(0);
        replacedPlayer.setNumberOfTurns(0);
        replacedPlayer.setNpc(false);
        replacedPlayer.removeTeamMateID(oldPlayerUserId);
        if (oldPlayerUserId.equals(game.getSpeakerUserID())) {
            game.setSpeakerUserID(replacementUser.getId());
        }
        if (oldPlayerUserId.equals(game.getTyrantUserID())) {
            game.setTyrantUserID(replacementUser.getId());
        }
        if (oldPlayerUserId.equals(game.getActivePlayerID())) {
            game.setTemporaryPingDisable(true);
            game.setActivePlayerID(replacementUser.getId());
        }
        Map<String, Player> playersById = game.getPlayers();
        Map<String, Player> updatedPlayersById = new LinkedHashMap<>();
        for (Map.Entry<String, Player> entry : playersById.entrySet()) {
            String userId = entry.getKey();
            if (userId.equalsIgnoreCase(oldPlayerUserId)) {
                updatedPlayersById.put(replacedPlayer.getUserID(), replacedPlayer);
            } else {
                updatedPlayersById.put(userId, entry.getValue());
            }
        }
        game.setPlayers(updatedPlayersById);

        // UPDATE FOW PERMISSIONS
        if (game.isFowMode()) {
            long permission = Permission.PIN_MESSAGES.getRawValue() | Permission.VIEW_CHANNEL.getRawValue();
            TextChannel privateChannel = replacedPlayer.getPrivateChannel();
            if (privateChannel != null) {
                privateChannel.getMemberPermissionOverrides().stream()
                        .filter(override -> Objects.equals(override.getMember(), oldMember))
                        .findFirst()
                        .ifPresent(
                                oldOverride -> oldOverride.delete().queue(Consumers.nop(), BotLogger::catchRestError));

                // Update private channel
                if (oldMember != null) {
                    String newPrivateChannelName = privateChannel
                            .getName()
                            .replace(getNormalizedName(oldMember), getNormalizedName(newMember));
                    privateChannel
                            .getManager()
                            .setName(newPrivateChannelName)
                            .queue(Consumers.nop(), BotLogger::catchRestError);
                }
                privateChannel
                        .getManager()
                        .putMemberPermissionOverride(newMember.getIdLong(), permission, 0)
                        .queue(success -> accessMessage(privateChannel, newMember));

                // Update Cards Info
                handOverCardsInfoThread(replacedPlayer, oldPlayerUserName, oldMember, newMember);

                // Update private threads
                if (oldMember != null) {
                    game.getMainGameChannel()
                            .getThreadChannels()
                            .forEach(thread -> updateThread(thread, oldMember, newMember));

                    game.getMainGameChannel()
                            .retrieveArchivedPrivateThreadChannels()
                            .queue(archivedThreads ->
                                    archivedThreads.forEach(thread -> updateThread(thread, oldMember, newMember)));
                }
            }
        }

        Helper.fixGameChannelPermissions(guild, game);
        ThreadChannel mapThread = game.getBotMapUpdatesThread();
        if (mapThread != null && !mapThread.isLocked()) {
            mapThread
                    .getManager()
                    .setArchived(false)
                    .queue(
                            success -> mapThread.addThreadMember(newMember).queueAfter(5, TimeUnit.SECONDS),
                            BotLogger::catchRestError);
        }

        game.getMiltyDraftManager().replacePlayer(oldPlayerUserId, replacedPlayer.getUserID());
        updateDraftManagerPlayer(oldPlayerUserId, replacedPlayer.getUserID(), game);

        if (game.getMiltyDraftManager().getDraftIndex()
                < game.getMiltyDraftManager().getDraftOrder().size()) {
            MiltyDraftManager manager = game.getMiltyDraftManager();
            MiltyDraftDisplayService.repostDraftInformation(manager, game);
        }

        game.setReplacementMade(true);

        if (!replacementUser.isBot()) {
            MessageHelper.sendMessageToChannelWithButtons(
                    feedbackChannel,
                    Msg.of("game.replace.stats")
                            .with("player", replacementUser.getAsMention())
                            .build(game),
                    List.of(
                            Buttons.green(
                                    StatsTrackingButtonHandler.statsTrackingButtonId("me", replacementUser.getId()),
                                    "Me"),
                            Buttons.gray(
                                    StatsTrackingButtonHandler.statsTrackingButtonId(
                                            "replaced", replacementUser.getId()),
                                    "Replaced Player")));
        }

        String message = Msg.of("game.replace.replaced")
                .with("name", game.getName())
                .with("oldPlayerUserId", oldPlayerUserId)
                .with("name2", replacementUser.getName())
                .build(game);
        if (FoWHelper.isPrivateGame(game) || game.getActionsChannel() == null) {
            MessageHelper.sendMessageToChannel(feedbackChannel, message);
        } else {
            MessageHelper.sendMessageToChannel(game.getActionsChannel(), message);
        }
    }

    static boolean isSpectator(Player player) {
        return player != null && (player.getFaction() == null || "null".equalsIgnoreCase(player.getFaction()));
    }

    private static void updateDraftManagerPlayer(String oldPlayerUserId, String newPlayerUserId, Game game) {
        if (!DraftManager.hasDraftManager(game)) {
            return;
        }

        DraftManager draftManager = game.getDraftManager();
        if (!draftManager.getPlayerStates().containsKey(oldPlayerUserId)
                || draftManager.getPlayerStates().containsKey(newPlayerUserId)) {
            return;
        }

        draftManager.replacePlayer(oldPlayerUserId, newPlayerUserId);
        if (draftManager.getOrchestrator() != null && draftManager.whatsStoppingDraftEnd() != null) {
            draftManager.getOrchestrator().sendDraftButtons(draftManager);
        }
    }

    private static void handOverCardsInfoThread(
            Player replacedPlayer, String oldPlayerUserName, Member oldMember, Member newMember) {
        ThreadChannel cardsInfo = replacedPlayer.getCardsInfoThread();
        if (cardsInfo == null) {
            return;
        }
        String newCardsInfoName = cardsInfo
                .getName()
                .replace(
                        oldPlayerUserName.replace("/", ""),
                        replacedPlayer.getUserName().replace("/", ""));
        cardsInfo
                .getManager()
                .setArchived(false)
                .setName(DiscordThreadUtility.fitThreadName(newCardsInfoName))
                .queue(success -> swapThreadMember(cardsInfo, oldMember, newMember), BotLogger::catchRestError);
    }

    private static void swapThreadMember(ThreadChannel thread, Member oldMember, Member newMember) {
        if (oldMember != null) {
            thread.removeThreadMember(oldMember).queue(Consumers.nop(), BotLogger::catchRestError);
        }
        thread.addThreadMember(newMember).queue(success -> accessMessage(thread, newMember), BotLogger::catchRestError);
    }

    private static void updateThread(ThreadChannel thread, Member oldMember, Member newMember) {
        thread.retrieveThreadMemberById(oldMember.getId())
                .queue(
                        oldThreadMember -> thread.getManager()
                                .setArchived(false)
                                .queue(success -> thread.removeThreadMember(oldMember)
                                        .queue(success2 -> thread.addThreadMember(newMember)
                                                .queue(success3 -> accessMessage(thread, newMember)))),
                        failure -> {
                            /* Old member is not in the thread -> Do nothing */
                        });
    }

    private static void accessMessage(MessageChannel channel, Member member) {
        MessageHelper.sendMessageToChannel(
                channel,
                Msg.of("setup.replace.accessGranted")
                        .with("channel", String.valueOf(channel.getName()))
                        .with("member", member.getAsMention())
                        .build(Lang.forChannel(channel)));
    }

    private static String getNormalizedName(Member member) {
        String name = member.getNickname();
        if (name == null) {
            name = member.getEffectiveName();
        }
        name = EDGE_HYPHEN_PATTERN
                .matcher(name.toLowerCase()
                        .replaceAll("[\\s]+", "-")
                        .replaceAll("[^a-z0-9-]", "")
                        .replaceAll("-{2,}", "-"))
                .replaceAll("");
        return name;
    }

    @Override
    public boolean isSuspicious(SlashCommandInteractionEvent event) {
        return true;
    }
}
