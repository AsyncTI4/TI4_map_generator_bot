package ti4.discord.interactions.commands.game;

import java.util.List;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.TIGLHelper.TIGLRank;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.MapPositionMapper;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ColorEmojis;
import ti4.service.emoji.TechEmojis;
import ti4.service.fow.FogGameSummaryService;
import ti4.service.game.GameModeService;
import ti4.service.game.GameSummaryService;
import ti4.service.game.ModernGameInfoService;
import ti4.settings.users.UserSettingsManager;

class Info extends GameStateSubcommand {

    private static final String MODERN = "modern";

    public Info() {
        super(Constants.INFO, "Show game information", false, false);
        addOptions(new OptionData(OptionType.STRING, Constants.GAME_NAME, "Game Name").setAutoComplete(true));
        addOptions(new OptionData(
                OptionType.BOOLEAN, MODERN, "Readable embed layout (default true; false: classic text)"));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        if (event.getChannel().getName().endsWith("-private")) {
            MessageHelper.replyToMessage(
                    event, Msg.of("common.classicInfo.privateChannel").build(getGame()));
            return;
        }
        if (event.getOption(MODERN, true, OptionMapping::getAsBoolean)) {
            sendModernGameInfo(getGame(), event);
            return;
        }
        StringBuilder sb = getGameInfo(getGame(), event);
        MessageHelper.replyToMessage(event, sb.toString());
    }

    private static void sendModernGameInfo(Game game, SlashCommandInteractionEvent event) {
        boolean privateGame = FoWHelper.isPrivateGame(game, event);
        boolean showPlayersAndMap = !privateGame && FoWHelper.canSeeWholeMap(game, event);
        MessageHelper.sendMessageToChannelWithEmbeds(
                event.getChannel(),
                Msg.of("common.action.info.info")
                        .with("actor", GameSummaryService.displayName(game))
                        .build(game),
                ModernGameInfoService.buildEmbeds(game, privateGame, showPlayersAndMap));
    }

    private static StringBuilder getGameInfo(Game game, SlashCommandInteractionEvent event) {
        boolean privateGame = FoWHelper.isPrivateGame(game, event);
        boolean hidesMap = !FoWHelper.canSeeWholeMap(game, event);

        StringBuilder sb = new StringBuilder();
        sb.append(Msg.of("common.classicInfo.title").build(game)).append('\n');
        sb.append(Msg.of("common.classicInfo.name").build(game) + " ")
                .append(game.getName())
                .append('\n');
        sb.append(Msg.of("common.classicInfo.owner").build(game) + " ")
                .append(game.getOwnerName())
                .append('\n');
        sb.append(Msg.of("common.classicInfo.created").build(game) + " ")
                .append(game.getCreationDate())
                .append('\n');
        sb.append(Msg.of("common.classicInfo.modified").build(game) + " ")
                .append(Helper.getDateRepresentation(game.getLastModifiedDate()))
                .append('\n');
        sb.append(Msg.of("common.classicInfo.ended").build(game))
                .append(
                        Lang.of(game).isEnglish()
                                ? String.valueOf(game.isHasEnded())
                                : GameSummaryService.yesNo(game, game.isHasEnded()))
                .append('`')
                .append('\n');
        if (game.isHasEnded())
            sb.append(Msg.of("common.classicInfo.endDate").build(game) + " ")
                    .append(Helper.getDateRepresentation(game.getEndedDate()))
                    .append('\n');
        List<Player> winners = game.getWinners();
        sb.append(Msg.of("common.classicInfo.completed").build(game))
                .append(
                        Lang.of(game).isEnglish()
                                ? String.valueOf(!winners.isEmpty())
                                : GameSummaryService.yesNo(game, !winners.isEmpty()))
                .append('`')
                .append('\n');
        if (game.hasWinner()) {
            sb.append(Msg.of("common.classicInfo.winners").build(game) + " ");
            for (int i = 0; i < winners.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(winners.get(i).getRepresentationNoPing());
            }
            sb.append('\n');
        }

        sb.append(Msg.of("common.classicInfo.setup").build(game) + " ").append('\n');
        sb.append(Msg.of("common.classicInfo.points").build(game) + " ")
                .append(game.getVp())
                .append('\n');
        sb.append(Msg.of("common.classicInfo.secret").build(game) + " ")
                .append(game.getMaxSOCountPerPlayer())
                .append('\n');
        sb.append(Msg.of("common.classicInfo.privateGame").build(game) + " ")
                .append(
                        Lang.of(game).isEnglish()
                                ? String.valueOf(privateGame)
                                : GameSummaryService.yesNo(game, privateGame))
                .append('\n');
        sb.append(Msg.of("common.classicInfo.modes").build(game) + " ")
                .append(game.getGameModesText(mode -> GameModeService.modeName(game, mode)))
                .append('\n');
        if (game.isCompetitiveTIGLGame()) {
            // Game Rank
            sb.append(Msg.of("common.classicInfo.rank").build(game));
            TIGLRank rank = game.getMinimumTIGLRankAtGameStart();
            if (rank == null) {
                sb.append(" " + Msg.of("common.classicInfo.unknown").build(game));
            } else {
                sb.append(game.getMinimumTIGLRankAtGameStart().getName()).append("**");
            }
            sb.append('\n');

            // Player Rank
            sb.append(Msg.of("common.classicInfo.ranks").build(game) + "\n");
            for (Player player : game.getPlayers().values()) {
                rank = player.getPlayerTIGLRankAtGameStart();
                sb.append("> ").append(player.getRepresentationNoPing());
                if (rank == null) {
                    sb.append(" " + Msg.of("common.classicInfo.unknown").build(game));
                } else {
                    sb.append(" **").append(rank.getName()).append("**");
                }
                sb.append('\n');
            }
        }
        sb.append(Msg.of("common.classicInfo.template").build(game))
                .append(game.getMapTemplateID())
                .append('`')
                .append('\n');
        if (!hidesMap) {
            sb.append(Msg.of("common.classicInfo.map").build(game))
                    .append(game.getMapString())
                    .append('`')
                    .append('\n');
            sb.append(Msg.of("common.classicInfo.hex").build(game) + " ")
                    .append(game.getHexSummary())
                    .append('`')
                    .append('\n');
        } else {
            sb.append(Msg.of("common.classicInfo.hidden").build(game)).append('\n');
        }
        sb.append(Msg.of("common.classicInfo.show").build(game))
                .append(
                        Lang.of(game).isEnglish()
                                ? String.valueOf(game.isShowMapSetup())
                                : GameSummaryService.yesNo(game, game.isShowMapSetup()))
                .append('`')
                .append('\n');
        sb.append(Msg.of("common.classicInfo.strategy").build(game))
                .append(game.getScSetID())
                .append('`')
                .append('\n');
        sb.append(Msg.of("common.classicInfo.cards").build(game))
                .append(game.getStrategyCardSet().getScIDs())
                .append('`')
                .append('\n');
        sb.append(Msg.of("common.classicInfo.decks").build(game) + " ").append('\n');
        sb.append("- ")
                .append(CardEmojis.getACEmoji(game))
                .append(Msg.of("common.classicInfo.action").build(game))
                .append(game.getAcDeckID())
                .append("` ")
                .append(game.getActionCardDeckSize())
                .append('/')
                .append(game.getActionCardFullDeckSize())
                .append('\n');
        sb.append("- ")
                .append(CardEmojis.SecretObjective)
                .append(Msg.of("common.classicInfo.secretDeck").build(game))
                .append(game.getSoDeckID())
                .append("` ")
                .append(game.getSecretObjectiveDeckSize())
                .append('/')
                .append(game.getSecretObjectiveFullDeckSize())
                .append('\n');
        sb.append("- ")
                .append(CardEmojis.Public1)
                .append(Msg.of("common.classicInfo.first").build(game))
                .append(game.getStage1PublicDeckID())
                .append("` ")
                .append(game.getPublicObjectives1DeckSize())
                .append('/')
                .append(game.getPublicObjectives1FullDeckSize());
        sb.append(" "
                + Msg.of("common.classicInfo.peek")
                        .with("count", game.getPublicObjectives1Peekable().size())
                        .build(game));
        sb.append("- ")
                .append(CardEmojis.Public2)
                .append(Msg.of("common.classicInfo.second").build(game))
                .append(game.getStage2PublicDeckID())
                .append("` ")
                .append(game.getPublicObjectives2DeckSize())
                .append('/')
                .append(game.getPublicObjectives2FullDeckSize());
        sb.append(" "
                + Msg.of("common.classicInfo.peek")
                        .with("count", game.getPublicObjectives2Peekable().size())
                        .build(game));
        sb.append("- ")
                .append(CardEmojis.Agenda)
                .append(Msg.of("common.classicInfo.agenda").build(game))
                .append(game.getAgendaDeckID())
                .append("` ")
                .append(game.getAgendaDeckSize())
                .append('/')
                .append(game.getAgendaFullDeckSize())
                .append('\n');
        if (game.getEventDeckID() != null
                && !"null".equals(game.getEventDeckID())
                && !game.getEventDeckID().isEmpty()) {
            sb.append("- ")
                    .append(Msg.of("common.classicInfo.eventsDeck").build(game))
                    .append(game.getEventDeckID())
                    .append("` ")
                    .append(game.getEventDeckSize())
                    .append('/')
                    .append(game.getEventFullDeckSize())
                    .append('\n');
        }
        sb.append("- ")
                .append(TechEmojis.NonUnitTechSkip)
                .append(Msg.of("common.classicInfo.tech").build(game))
                .append(game.getTechnologyDeckID())
                .append('`')
                .append('\n');
        sb.append("- ")
                .append(CardEmojis.RelicCard)
                .append(Msg.of("common.classicInfo.relic").build(game))
                .append(game.getRelicDeckID())
                .append("` ")
                .append(game.getRelicDeckSize())
                .append('/')
                .append(game.getRelicFullDeckSize())
                .append('\n');
        sb.append(Msg.of("common.classicInfo.explore").build(game))
                .append(game.getExplorationDeckID())
                .append('`')
                .append('\n');
        sb.append(" - ")
                .append(CardEmojis.IndustrialCard)
                .append(Msg.of("common.classicInfo.industrial").build(game) + " ")
                .append(game.getIndustrialExploreDeckSize())
                .append('/')
                .append(game.getIndustrialExploreFullDeckSize())
                .append('\n');
        sb.append(" - ")
                .append(CardEmojis.HazardousCard)
                .append(Msg.of("common.classicInfo.hazardous").build(game) + " ")
                .append(game.getHazardousExploreDeckSize())
                .append('/')
                .append(game.getHazardousExploreFullDeckSize())
                .append('\n');
        sb.append(" - ")
                .append(CardEmojis.CulturalCard)
                .append(Msg.of("common.classicInfo.cultural").build(game) + " ")
                .append(game.getCulturalExploreDeckSize())
                .append('/')
                .append(game.getCulturalExploreFullDeckSize())
                .append('\n');
        sb.append(" - ")
                .append(CardEmojis.FrontierCard)
                .append(Msg.of("common.classicInfo.frontier").build(game) + " ")
                .append(game.getFrontierExploreDeckSize())
                .append('/')
                .append(game.getFrontierExploreFullDeckSize())
                .append('\n');

        sb.append(Msg.of("common.classicInfo.settings").build(game) + " ").append('\n');
        sb.append(Msg.of("common.classicInfo.beta").build(game) + " ")
                .append(
                        Lang.of(game).isEnglish()
                                ? String.valueOf(game.isTestBetaFeaturesMode())
                                : GameSummaryService.yesNo(game, game.isTestBetaFeaturesMode()))
                .append('\n');
        sb.append(Msg.of("common.classicInfo.autoPing").build(game) + " ")
                .append(game.getAutoPingSpacer())
                .append('\n');
        sb.append(Msg.of("common.classicInfo.playerPing").build(game) + "\n");
        for (Player player : game.getRealPlayers()) {
            String interval =
                    String.valueOf(UserSettingsManager.get(player.getUserID()).getPersonalPingInterval());
            if ("0".equals(interval)) {
                interval = Msg.of("common.classicInfo.off").build(game);
            }
            sb.append("> ")
                    .append(player.getFactionEmojiOrColor())
                    .append(": `")
                    .append(interval)
                    .append("`\n");
        }
        sb.append(Msg.of("common.classicInfo.size").build(game) + " ")
                .append(game.getTextSize())
                .append('\n');
        sb.append(Msg.of("common.classicInfo.full").build(game) + " ")
                .append(
                        Lang.of(game).isEnglish()
                                ? String.valueOf(game.isShowFullComponentTextEmbeds())
                                : GameSummaryService.yesNo(game, game.isShowFullComponentTextEmbeds()))
                .append('\n');
        sb.append(Msg.of("common.classicInfo.verbosity").build(game) + " ")
                .append(game.getOutputVerbosity())
                .append('\n');
        TextChannel tableTalkChannel = game.getTableTalkChannel();
        if (tableTalkChannel != null)
            sb.append(Msg.of("common.classicInfo.table").build(game) + " ")
                    .append(tableTalkChannel.getAsMention())
                    .append('\n');
        if (game.getActionsChannel() != null)
            sb.append(Msg.of("common.classicInfo.actions").build(game) + " ")
                    .append(game.getActionsChannel().getAsMention())
                    .append('\n');
        if (game.getBotMapUpdatesThread() != null)
            sb.append(Msg.of("common.classicInfo.mapThread").build(game) + " ")
                    .append(game.getBotMapUpdatesThread().getAsMention())
                    .append('\n');
        if (game.getLaunchPostThread() != null)
            sb.append(Msg.of("common.classicInfo.launch").build(game) + " ")
                    .append(game.getLaunchPostThread().getAsMention())
                    .append('\n');
        if (game.getSpinMode() != null && !"OFF".equalsIgnoreCase(game.getSpinMode()))
            sb.append(Msg.of("common.classicInfo.spin").build(game) + " ")
                    .append(game.getSpinMode())
                    .append('\n');
        if (game.isFowMode()) {
            sb.append(Msg.of("common.classicInfo.fog").build(game) + " ")
                    .append(FogGameSummaryService.enabledOptionsLine(game))
                    .append('\n');
        }

        if (!privateGame && !hidesMap) {
            sb.append(Msg.of("common.classicInfo.players").build(game) + " ").append('\n');
            int index = 1;
            for (Player player : game.getRealPlayers()) {
                sb.append("> `")
                        .append(index)
                        .append(".` ")
                        .append(player.getFactionEmoji())
                        .append(player.getUserName())
                        .append(ColorEmojis.getColorEmojiWithName(player.getColor()));
                if (player.getRoleForCommunity() != null)
                    sb.append(" " + Msg.of("common.classicInfo.role").build(game) + " ")
                            .append(player.getRoleForCommunity().getName());
                sb.append('\n');
                index++;
            }

            sb.append(Msg.of("common.classicInfo.others").build(game) + " ").append('\n');
            for (Player player : game.getNotRealPlayers()) {
                sb.append("> `").append(index).append(".` ").append(player.getUserName());
                sb.append('\n');
                index++;
            }
        } else {
            sb.append(Msg.of("common.classicInfo.hiddenPlayers").build(game)).append('\n');
        }

        sb.append(Msg.of("common.classicInfo.stats").build(game) + " ").append('\n');
        sb.append(Msg.of("common.classicInfo.phase").build(game) + " ")
                .append(GameSummaryService.phase(game))
                .append('\n');
        String activeP = Lang.of(game).isEnglish()
                ? "null"
                : Msg.of("common.summary.none").build(game);
        if (game.getActivePlayer() != null) {
            activeP = game.getActivePlayer().getRepresentationNoPing();
        }
        sb.append(Msg.of("common.classicInfo.active").build(game) + " ")
                .append(activeP)
                .append('\n');
        sb.append(Msg.of("common.classicInfo.count").build(game) + " ")
                .append(game.getRealAndEliminatedPlayers().size())
                .append('\n');
        sb.append(Msg.of("common.classicInfo.perPlayer").build(game) + " ")
                .append(game.getStrategyCardsPerPlayer())
                .append('\n');
        sb.append(Msg.of("common.classicInfo.top").build(game))
                .append(MapPositionMapper.getTopMostTileOffsetInGame(game))
                .append("`\n");
        sb.append(Msg.of("common.classicInfo.bottom").build(game))
                .append(MapPositionMapper.getBottomMostTileOffsetInGame(game))
                .append("`\n");
        sb.append(Msg.of("common.classicInfo.left").build(game))
                .append(MapPositionMapper.getLeftMostTileOffsetInGame(game))
                .append("`\n");
        sb.append(Msg.of("common.classicInfo.right").build(game))
                .append(MapPositionMapper.getRightMostTileOffsetInGame(game))
                .append("`\n");
        sb.append(Msg.of("common.classicInfo.images").build(game) + " ")
                .append(game.getMapImageGenerationCount())
                .append('\n');
        sb.append(Msg.of("common.classicInfo.goods").build(game))
                .append(game.getScTradeGoods())
                .append('`')
                .append('\n');
        sb.append(Msg.of("common.classicInfo.objectives").build(game))
                .append(game.getRevealedPublicObjectives())
                .append('`')
                .append('\n');
        sb.append(Msg.of("common.classicInfo.laws").build(game))
                .append(game.getLaws())
                .append('`')
                .append('\n');
        sb.append(Msg.of("common.classicInfo.lawsInfo").build(game))
                .append(game.getLawsInfo())
                .append('`')
                .append('\n');
        sb.append(Msg.of("common.classicInfo.events").build(game))
                .append(game.getEventsInEffect())
                .append('`')
                .append('\n');
        sb.append(Msg.of("common.classicInfo.migrations").build(game))
                .append(game.getRunMigrations())
                .append('`')
                .append('\n');
        sb.append(Msg.of("common.classicInfo.presses").build(game))
                .append(game.getButtonPressCount())
                .append('`')
                .append('\n');

        return sb;
    }
}
