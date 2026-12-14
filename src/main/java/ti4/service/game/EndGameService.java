package ti4.service.game;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.JdaService;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.DisplayType;
import ti4.helpers.Helper;
import ti4.helpers.PlayerTitleHelper;
import ti4.helpers.RepositoryDispatchEvent;
import ti4.helpers.StatusHelper;
import ti4.helpers.ThreadGetter;
import ti4.helpers.async.RoundSummaryHelper;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.image.map.MapRenderPipeline;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.GameMessageManager;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.async.RoleService;
import ti4.service.emoji.ColorEmojis;
import ti4.service.emoji.SourceEmojis;
import ti4.service.fow.FogGameSummaryService;
import ti4.service.fow.setup.FowSetupWizardService;
import ti4.service.statistics.game.WinningPathComparisonService;
import ti4.service.statistics.game.WinningPathHelper;
import ti4.service.statistics.game.WinningPathPersistenceService;
import ti4.service.tigl.TiglReportService;
import ti4.spring.api.image.GameImageService;
import ti4.spring.context.SpringContext;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;

@UtilityClass
public class EndGameService {

    public static final String MOST_POINTS_END_GAME_BUTTON_ID = "endGameMostPoints";

    public static void secondHalfOfGameEnd(
            GenericInteractionCreateEvent event, Game game, boolean publish, boolean archiveChannels, boolean rematch) {
        String gameName = game.getName();
        List<Player> fogGameMasters = fogGameMasters(game);
        List<Role> gameRoles = event.getGuild().getRolesByName(gameName, true);
        boolean deleteRole = true;
        if (gameRoles.size() > 1) {
            MessageHelper.replyToMessage(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.conclusion.roles")
                                            .with("name", gameName)
                                            .with("roles", gameRoles.toString()),
                                    Lang.of(game),
                                    game));
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.conclusion.bothelper"), Lang.of(game), game));
            return;
        } else if (gameRoles.isEmpty()) {
            MessageHelper.replyToMessage(
                    event,
                    Texts.getBean()
                            .render(Msg.of("common.conclusion.noRole").with("name", gameName), Lang.of(game), game));
            deleteRole = false;
        }
        if (!game.isHasEnded()) {
            // The game-winning objective may have just been staged into the status-scoring draft.
            StatusHelper.commitStatusScoringEvent(game);
            List<String> winners =
                    game.getWinnersOnceEnded().stream().map(Player::getFaction).toList();
            GameEventService.commit(
                    game, GameEventType.GAME_ENDED, null, winners.isEmpty() ? Map.of() : Map.of("winner", winners));
        }

        // Do not publish games that never really took off
        if (game.getRealPlayers().isEmpty() || game.getRound() == 1) publish = false;

        // ADD USER PERMISSIONS DIRECTLY TO CHANNEL
        Helper.addMapPlayerPermissionsToGameChannels(event.getGuild(), gameName);
        for (Player player : game.getRealPlayers()) {
            RoleService.checkIfNewUserIsInAnyGamesAndAddRole(player.getUser());
        }

        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("common.conclusion.permissions"), Lang.of(game), game));

        // DELETE THE ROLE
        if (deleteRole && archiveChannels && !rematch) {
            Role gameRole = gameRoles.getFirst();
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.conclusion.role").with("name", gameRole.getName()),
                                    Lang.of(game),
                                    game));
            gameRole.delete().queue(Consumers.nop(), BotLogger::catchRestError);

            if (game.isFowMode()) {
                List<Role> gmRoles = event.getGuild().getRolesByName(game.getName() + " GM", true);
                if (!gmRoles.isEmpty()) {
                    gmRoles.getFirst().delete().queue(Consumers.nop(), BotLogger::catchRestError);
                }
            }
        }

        // MOVE CHANNELS TO IN-LIMBO
        List<Category> limbos = event.getGuild().getCategoriesByName("The in-limbo PBD Archive", true);
        Category inLimboCategory = limbos.isEmpty() ? null : limbos.getFirst();
        TextChannel tableTalkChannel = game.getTableTalkChannel();
        TextChannel actionsChannel = game.getMainGameChannel();
        Category og = actionsChannel.getParentCategory();
        if (!game.isFowMode() && inLimboCategory != null && archiveChannels && !rematch) {
            if (inLimboCategory.getChannels().size() >= 45) { // HANDLE FULL IN-LIMBO
                cleanUpInLimboCategory(event.getGuild(), 3);
            }

            String moveMessage = Texts.getBean()
                    .render(
                            Msg.of("common.conclusion.move").with("category", inLimboCategory.getName()),
                            Lang.of(game),
                            game);
            if (tableTalkChannel != null) { // MOVE TABLETALK CHANNEL
                tableTalkChannel.getManager().setParent(inLimboCategory).queueAfter(15, TimeUnit.SECONDS);
                MessageHelper.sendMessageToChannel(tableTalkChannel, moveMessage);
            }
            // MOVE ACTIONS CHANNEL
            actionsChannel.getManager().setParent(inLimboCategory).queueAfter(15, TimeUnit.SECONDS);
            MessageHelper.sendMessageToChannel(actionsChannel, moveMessage);
            if (og != null && og.getTextChannels().size() < 3) {
                og.delete().queueAfter(20, TimeUnit.SECONDS);
            }
        }

        // DELETE FOW CHANNELS
        if (game.isFowMode() && archiveChannels && !rematch) {
            List<Category> fogCategories = event.getGuild().getCategoriesByName(game.getName(), true);
            if (!fogCategories.isEmpty()) {
                Category fogCategory = fogCategories.getFirst();
                List<TextChannel> channels = new ArrayList<>(fogCategory.getTextChannels());
                // Delete channels with delay to avoid race condition and rate limits
                for (int i = 0; i < channels.size(); i++) {
                    TextChannel channel = channels.get(i);
                    channel.delete()
                            .queueAfter(
                                    2 + i,
                                    TimeUnit.SECONDS,
                                    success -> {},
                                    error -> BotLogger.warning("Failed to delete channel: " + channel.getName() + " - "
                                            + error.getMessage()));
                }
                // Delete category after all channels are scheduled for deletion
                fogCategory
                        .delete()
                        .queueAfter(
                                2 + channels.size(),
                                TimeUnit.SECONDS,
                                success -> {},
                                error -> BotLogger.warning("Failed to delete category: " + fogCategory.getName() + " - "
                                        + error.getMessage()));
            }
        }

        // CLOSE THREADS IN CHANNELS
        if (tableTalkChannel != null) {
            for (ThreadChannel threadChannel : tableTalkChannel.getThreadChannels()) {
                threadChannel.getManager().setArchived(true).queue(Consumers.nop(), BotLogger::catchRestError);
            }
        }
        for (ThreadChannel threadChannel : actionsChannel.getThreadChannels()) {
            if (!threadChannel.getName().contains("Cards Info")) {
                threadChannel.getManager().setArchived(true).queue(Consumers.nop(), BotLogger::catchRestError);
            }
        }
        gameEndStuff(game, event, publish, fogGameMasters);

        // GET BOTHELPER LOUNGE
        List<TextChannel> bothelperLoungeChannels = JdaService.guildPrimary.getTextChannelsByName("staff-lounge", true);
        TextChannel bothelperLoungeChannel =
                !bothelperLoungeChannels.isEmpty() ? bothelperLoungeChannels.getFirst() : null;
        if (bothelperLoungeChannel != null) {
            // POST GAME END TO BOTHELPER LOUNGE GAME STARTS & ENDS THREAD
            String threadName = "game-starts-and-ends";
            ThreadGetter.getThreadInChannel(
                    bothelperLoungeChannel,
                    threadName,
                    threadChannel -> MessageHelper.sendMessageToChannel(
                            threadChannel,
                            "Game: **" + gameName + "** on server **"
                                    + game.getGuild().getName() + "** has concluded."));
        }

        // Archive Game Channels
        // disabled - too many games are ending now, creating too many GitHub action runs.
        // if (tableTalkChannel != null) {
        //     new RepositoryDispatchEvent("archive_game_channel", Map.of("channel", tableTalkChannel.getId()))
        //             .sendEvent();
        // }
        // new RepositoryDispatchEvent("archive_game_channel", Map.of("channel", actionsChannel.getId())).sendEvent();

        if (rematch) {
            RematchService.secondHalfOfRematch(event, game);
        }
    }

    public static boolean objectivesHaveRunOut(Game game) {
        if (game.isRedTapeMode() || game.isCivilizedSocietyMode() || game.isSecretsOnlyMode()) {
            return false;
        }
        return finalObjectiveWasRevealedBefore(game) || endGameDeckIsEmpty(game);
    }

    private static boolean finalObjectiveWasRevealedBefore(Game game) {
        if (game.isOmegaPhaseMode()) {
            return game.getRound() > 9;
        }
        return game.getRound() > 9 || (game.getRound() == 9 && hasReachedStatusPhase(game));
    }

    private static boolean hasReachedStatusPhase(Game game) {
        String phase = game.getPhaseOfGame();
        return phase.contains("status") || phase.contains("agenda");
    }

    private static boolean endGameDeckIsEmpty(Game game) {
        if (game.isOmegaPhaseMode()) {
            return game.getPublicObjectives1Peekable().isEmpty() && game.getPublicObjectives1DeckSize() == 0;
        }
        return game.getPublicObjectives2Peekable().isEmpty() && game.getPublicObjectives2DeckSize() == 0;
    }

    public static void recordMostPointsWinner(Game game, MessageChannel channel) {
        Optional<Player> winner = game.getMostPointsWinner();
        if (winner.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    channel, Texts.getBean().render(Msg.of("common.conclusion.tie"), Lang.of(game), game));
            return;
        }
        game.recordWinner(winner.get());
        MessageHelper.sendMessageToChannel(
                channel,
                Texts.getBean()
                        .render(
                                Msg.of("common.conclusion.most")
                                        .with("player", winner.get().getRepresentationNoPing())
                                        .with("count", winner.get().getTotalVictoryPoints()),
                                Lang.of(game),
                                game));
    }

    static void gameEndStuff(Game game, GenericInteractionCreateEvent event, boolean publish) {
        gameEndStuff(game, event, publish, fogGameMasters(game));
    }

    private static List<Player> fogGameMasters(Game game) {
        return isAnyFog(game) ? game.getPlayersWithGMRole() : List.of();
    }

    private static boolean isAnyFog(Game game) {
        return game.isFowMode() || game.isLightFogMode();
    }

    private static void gameEndStuff(
            Game game, GenericInteractionCreateEvent event, boolean publish, List<Player> fogGameMasters) {
        String gameName = game.getName();

        game.setHasEnded(true);
        game.setEndedDate(System.currentTimeMillis());
        game.setAutoPing(false);
        game.setAutoPingSpacer(0);
        FogGameSummaryService.rememberGameMasters(game, fogGameMasters);

        GameMessageManager.remove(List.of(game.getName()));

        if (game.isFowMode()) {
            FowSetupWizardService.clearStateOnGameEnd(game);
        }

        if (!game.getRealPlayers().isEmpty() && !game.isFowMode() && !game.islandMode()) {
            PlayerTitleHelper.offerEveryoneTitlePossibilities(game);
        }

        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("common.conclusion.end").with("name", gameName), Lang.of(game), game));

        writeChronicle(game, event, publish);
        if (isAnyFog(game) && publish && !game.getRealPlayers().isEmpty()) {
            FogGameSummaryService.postSettingsLog(game, fogGameMasters);
        }
        WinningPathPersistenceService.addGame(game);
    }

    private static void writeChronicle(Game game, GenericInteractionCreateEvent event, boolean publish) {
        String gameEndText = getGameEndText(game);
        // TODO: fog + archiveChannels deletes the fog category (incl. this channel) from 2s on, so split chunks
        // here fail with 10003 Unknown Channel. Skip this echo when fog channels are being deleted.
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), gameEndText);
        TextChannel summaryChannel = getGameSummaryChannel(game);
        if (!game.isFowMode()) {
            MapRenderPipeline.queue(game, event, DisplayType.all, fileUpload -> {
                MessageHelper.replyToMessage(event, fileUpload);
                // CREATE POST
                if (publish) {
                    if (summaryChannel == null) {
                        BotLogger.warning(
                                new LogOrigin(event),
                                "`#the-pbd-chronicles` channel not found - `/game end` cannot post summary");
                        return;
                    }

                    // INFORM PLAYERS
                    MessageHelper.splitAndSentWithAction(
                            gameEndText,
                            summaryChannel,
                            m -> { // POST INITIAL MESSAGE
                                m.editMessageAttachments(fileUpload)
                                        .queue(
                                                success -> {
                                                    // Save message ID to SQLite, same as show game
                                                    SpringContext.getBean(GameImageService.class)
                                                            .saveDiscordMessage(game.getName(), success);
                                                },
                                                BotLogger::catchRestError); // ADD MAP FILE TO MESSAGE
                                m.createThreadChannel(game.getName()).queueAfter(2, TimeUnit.SECONDS, t -> {
                                    sendFeedbackMessage(t, game);
                                    sendRoundSummariesToThread(t, game);
                                    if (game.getBotMapUpdatesThreadID() != null && game.getGuild() != null) {
                                        RepositoryDispatchEvent.generateVideo(
                                                game.getName(),
                                                game.getBotMapUpdatesThreadID(),
                                                t.getId(),
                                                game.getGuild().getId());
                                    }
                                });
                                MessageHelper.sendMessageToChannel(
                                        event.getMessageChannel(),
                                        Texts.getBean()
                                                .render(
                                                        Msg.of("common.conclusion.posted")
                                                                .with("channel", summaryChannel.getAsMention())
                                                                .with("link", m.getJumpUrl()),
                                                        Lang.of(game),
                                                        game));
                            });
                }

                // TIGL Extras
                TiglReportService.handleTiglReporting(game, event);
            });
        } else if (publish) { // FOW SUMMARY
            if (summaryChannel == null) {
                BotLogger.warning(
                        new LogOrigin(event), "`#fow-war-stories` channel not found - `/game end` cannot post summary");
                return;
            }
            MessageHelper.sendMessageToChannel(summaryChannel, gameEndText);
            summaryChannel.createThreadChannel(game.getName(), true).queue(t -> {
                MessageHelper.sendMessageToChannel(t, gameEndText);
                sendFeedbackMessage(t, game);
                sendRoundSummariesToThread(t, game);
                TiglReportService.handleTiglReporting(game, t);
            });
        }
    }

    private static void sendRoundSummariesToThread(ThreadChannel t, Game game) {
        StringBuilder endOfGameSummary = new StringBuilder();

        for (int x = 1; x < game.getRound() + 1; x++) {
            StringBuilder summary = new StringBuilder();
            for (Player player : game.getPlayers().values()) {
                String summaryKey = RoundSummaryHelper.resolveRoundSummaryKey(player, String.valueOf(x));
                if (!game.getStoredValue(summaryKey).isEmpty()) {
                    summary.append(RoundSummaryHelper.resolvePlayerEmoji(player))
                            .append(": ")
                            .append(game.getStoredValue(summaryKey))
                            .append('\n');
                }
            }
            if (!summary.isEmpty()) {
                summary.insert(
                        0,
                        Texts.getBean()
                                .render(Msg.of("common.conclusion.round").with("round", x), Lang.of(game), game));
                endOfGameSummary.append(summary);
            }
        }
        if (!endOfGameSummary.isEmpty()) {
            MessageHelper.sendMessageToChannel(t, endOfGameSummary.toString());
        }
    }

    private static void sendFeedbackMessage(ThreadChannel t, Game game) {
        StringBuilder message = new StringBuilder();
        for (String playerID : game.getRealPlayerIDs()) { // GET ALL PLAYER PINGS
            Member member = game.getGuild().getMemberById(playerID);
            if (member != null) message.append(member.getAsMention()).append(' ');
        }
        message.append(Texts.getBean().render(Msg.of("common.conclusion.feedback"), Lang.of(game), game));

        MessageHelper.sendMessageToChannel(t, message.toString());
    }

    private static TextChannel getGameSummaryChannel(Game game) {
        List<TextChannel> textChannels;
        if (game.isFowMode() && JdaService.guildFogOfWar != null) {
            textChannels = JdaService.guildFogOfWar.getTextChannelsByName("fow-war-stories", true);
        } else {
            textChannels = JdaService.guildPrimary.getTextChannelsByName("the-pbd-chronicles", true);
        }
        return textChannels.isEmpty() ? null : textChannels.getFirst();
    }

    private static void appendUserName(StringBuilder sb, Player player) {
        Optional<User> user = Optional.ofNullable(JdaService.jda.getUserById(player.getUserID()));
        if (user.isPresent()) {
            sb.append(user.get().getAsMention());
        } else {
            sb.append(player.getUserName());
        }
    }

    private static String modeName(Game game, String mode) {
        if (Lang.of(game).isEnglish()) return mode;
        if (mode.equals(SourceEmojis.TI4PoK + "Normal"))
            return SourceEmojis.TI4PoK
                    + Texts.getBean().render(Msg.of("common.conclusion.mode.normal"), Lang.of(game), game);
        if (mode.equals(SourceEmojis.TI4BaseGame + "Base Game"))
            return SourceEmojis.TI4BaseGame
                    + Texts.getBean().render(Msg.of("common.conclusion.mode.base"), Lang.of(game), game);
        return switch (mode) {
            case "Community" -> Texts.getBean().render(Msg.of("common.conclusion.mode.community"), Lang.of(game), game);
            case "FoW" -> Texts.getBean().render(Msg.of("common.conclusion.mode.fog"), Lang.of(game), game);
            case "Alliance" -> Texts.getBean().render(Msg.of("common.conclusion.mode.alliance"), Lang.of(game), game);
            case "Homebrew" -> Texts.getBean().render(Msg.of("common.conclusion.mode.homebrew"), Lang.of(game), game);
            case "HomebrewSC" ->
                Texts.getBean().render(Msg.of("common.conclusion.mode.strategies"), Lang.of(game), game);
            case "AC Deck 2" -> Texts.getBean().render(Msg.of("common.conclusion.mode.deck"), Lang.of(game), game);
            case "Omega Phase" -> Texts.getBean().render(Msg.of("common.conclusion.mode.omega"), Lang.of(game), game);
            case "Priority Track" ->
                Texts.getBean().render(Msg.of("common.conclusion.mode.track"), Lang.of(game), game);
            case "No Support Swaps" ->
                Texts.getBean().render(Msg.of("common.conclusion.mode.swap"), Lang.of(game), game);
            case "Secrets Only" -> Texts.getBean().render(Msg.of("common.conclusion.mode.only"), Lang.of(game), game);
            case "Tactical Fog" ->
                Texts.getBean().render(Msg.of("common.conclusion.mode.tactical"), Lang.of(game), game);
            case "Players' Choice" ->
                Texts.getBean().render(Msg.of("common.conclusion.mode.choice"), Lang.of(game), game);
            default ->
                Mapper.getGalacticEvents().values().stream()
                        .filter(event -> mode.equalsIgnoreCase(event.getName()))
                        .findFirst()
                        .map(event -> Mapper.getLocalizedText()
                                .field(ModelType.GALACTIC_EVENT, event.getAlias(), "name", mode, Lang.of(game)))
                        .orElse(mode);
        };
    }

    static String getGameEndText(Game game) {
        StringBuilder sb = new StringBuilder();
        sb.append(Texts.getBean()
                .render(Msg.of("common.conclusion.title").with("name", game.getName()), Lang.of(game), game));
        if (!game.getCustomName().isEmpty()) {
            sb.append(" - ").append(game.getCustomName());
        }
        sb.append('\n');
        sb.append(Texts.getBean().render(Msg.of("common.conclusion.duration"), Lang.of(game), game) + " ");
        sb.append(game.getCreationDate())
                .append(" - ")
                .append(Helper.getDateRepresentation(game.getLastModifiedDate()));
        sb.append('\n');
        sb.append('\n');
        sb.append(Texts.getBean().render(Msg.of("common.conclusion.players"), Lang.of(game), game))
                .append('\n');
        int index = 1;
        for (Player player : game.getRealAndEliminatedPlayers()) {
            sb.append("> `").append(index).append(".` ");
            sb.append(player.getFactionEmoji());
            sb.append(ColorEmojis.getColorEmojiWithName(player.getColor())).append(' ');
            appendUserName(sb, player);
            sb.append(" - *");
            if (player.isEliminated()) {
                sb.append(Texts.getBean().render(Msg.of("common.conclusion.eliminated"), Lang.of(game), game));
            } else {
                int playerVP = player.getTotalVictoryPoints();
                sb.append(playerVP)
                        .append(Texts.getBean().render(Msg.of("common.conclusion.points"), Lang.of(game), game) + " ");
            }
            if (game.hasWinner()) {
                for (Player winner2 : game.getWinners()) {
                    if (winner2 == player)
                        sb.append(
                                " " + Texts.getBean().render(Msg.of("common.conclusion.winner"), Lang.of(game), game));
                }
            }
            sb.append('\n');
            index++;
        }

        sb.append('\n');
        if (game.isFowMode()) {
            sb.append(Texts.getBean().render(Msg.of("common.conclusion.gm"), Lang.of(game), game) + " ");
            for (Player gm : FogGameSummaryService.gameMasters(game)) {
                appendUserName(sb, gm);
                sb.append(' ');
            }
            sb.append('\n');
        }

        String gameModesText = game.getGameModesText(mode -> modeName(game, mode));
        if (gameModesText.isEmpty())
            gameModesText = Texts.getBean().render(Msg.of("common.conclusion.none"), Lang.of(game), game);
        int vpCount = game.getVp();
        sb.append(Texts.getBean().render(Msg.of("common.conclusion.modes"), Lang.of(game), game) + " ")
                .append(gameModesText)
                .append(", ")
                .append(vpCount)
                .append(" " + Texts.getBean().render(Msg.of("common.conclusion.goal"), Lang.of(game), game))
                .append('\n');

        var winner = game.getWinner();
        if (winner.isPresent() && game.isNormalGame()) {
            var breakdown = WinningPathHelper.breakDownWinningPath(game, winner.get());
            String winningPath = WinningPathHelper.describe(breakdown);
            sb.append(Texts.getBean().render(Msg.of("common.conclusion.path"), Lang.of(game), game) + " ")
                    .append(WinningPathHelper.describe(breakdown, game))
                    .append('\n');
            String comparison = WinningPathComparisonService.compareWinningPathToAllOthers(
                    winningPath, game.getRealAndEliminatedPlayers().size(), vpCount, game);
            sb.append(comparison);
        }

        return sb.toString();
    }

    private static void cleanUpInLimboCategory(Guild guild, int channelCountToDelete) {
        Category inLimboCategory =
                guild.getCategoriesByName("The in-limbo PBD Archive", true).getFirst();
        if (inLimboCategory == null) {
            BotLogger.warning(
                    "`GameEnd.cleanUpInLimboCategory`\nA clean up of in-limbo was attempted but could not find the **The in-limbo PBD Archive** category on server: "
                            + guild.getName());
            return;
        }
        inLimboCategory.getTextChannels().stream()
                .sorted(Comparator.comparing(MessageChannel::getLatestMessageId))
                .limit(channelCountToDelete)
                .forEach(channel -> channel.delete().queue(Consumers.nop(), BotLogger::catchRestError));
    }
}
