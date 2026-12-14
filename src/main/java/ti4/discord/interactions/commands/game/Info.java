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
import ti4.i18n.Texts;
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
                    event,
                    Texts.getBean().render(Msg.of("common.classicInfo.privateChannel"), Lang.of(getGame()), getGame()));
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
                Texts.getBean()
                        .render(
                                Msg.of("common.action.info.info").with("actor", GameSummaryService.displayName(game)),
                                Lang.of(game),
                                game),
                ModernGameInfoService.buildEmbeds(game, privateGame, showPlayersAndMap));
    }

    private static StringBuilder getGameInfo(Game game, SlashCommandInteractionEvent event) {
        boolean privateGame = FoWHelper.isPrivateGame(game, event);
        boolean hidesMap = !FoWHelper.canSeeWholeMap(game, event);

        StringBuilder sb = new StringBuilder();
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.title")))
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.name")) + " ")
                .append(game.getName())
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.owner")) + " ")
                .append(game.getOwnerName())
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.created")) + " ")
                .append(game.getCreationDate())
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.modified")) + " ")
                .append(Helper.getDateRepresentation(game.getLastModifiedDate()))
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.ended")))
                .append(
                        Lang.of(game).isEnglish()
                                ? String.valueOf(game.isHasEnded())
                                : GameSummaryService.yesNo(game, game.isHasEnded()))
                .append('`')
                .append('\n');
        if (game.isHasEnded())
            sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.endDate")) + " ")
                    .append(Helper.getDateRepresentation(game.getEndedDate()))
                    .append('\n');
        List<Player> winners = game.getWinners();
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.completed")))
                .append(
                        Lang.of(game).isEnglish()
                                ? String.valueOf(!winners.isEmpty())
                                : GameSummaryService.yesNo(game, !winners.isEmpty()))
                .append('`')
                .append('\n');
        if (game.hasWinner()) {
            sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.winners")) + " ");
            for (int i = 0; i < winners.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(winners.get(i).getRepresentationNoPing());
            }
            sb.append('\n');
        }

        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.setup")) + " ")
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.points")) + " ")
                .append(game.getVp())
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.secret")) + " ")
                .append(game.getMaxSOCountPerPlayer())
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.privateGame")) + " ")
                .append(
                        Lang.of(game).isEnglish()
                                ? String.valueOf(privateGame)
                                : GameSummaryService.yesNo(game, privateGame))
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.modes")) + " ")
                .append(game.getGameModesText(mode -> GameModeService.modeName(game, mode)))
                .append('\n');
        if (game.isCompetitiveTIGLGame()) {
            // Game Rank
            sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.rank")));
            TIGLRank rank = game.getMinimumTIGLRankAtGameStart();
            if (rank == null) {
                sb.append(" " + GameSummaryService.text(game, Msg.of("common.classicInfo.unknown")));
            } else {
                sb.append(game.getMinimumTIGLRankAtGameStart().getName()).append("**");
            }
            sb.append('\n');

            // Player Rank
            sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.ranks")) + "\n");
            for (Player player : game.getPlayers().values()) {
                rank = player.getPlayerTIGLRankAtGameStart();
                sb.append("> ").append(player.getRepresentationNoPing());
                if (rank == null) {
                    sb.append(" " + GameSummaryService.text(game, Msg.of("common.classicInfo.unknown")));
                } else {
                    sb.append(" **").append(rank.getName()).append("**");
                }
                sb.append('\n');
            }
        }
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.template")))
                .append(game.getMapTemplateID())
                .append('`')
                .append('\n');
        if (!hidesMap) {
            sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.map")))
                    .append(game.getMapString())
                    .append('`')
                    .append('\n');
            sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.hex")) + " ")
                    .append(game.getHexSummary())
                    .append('`')
                    .append('\n');
        } else {
            sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.hidden")))
                    .append('\n');
        }
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.show")))
                .append(
                        Lang.of(game).isEnglish()
                                ? String.valueOf(game.isShowMapSetup())
                                : GameSummaryService.yesNo(game, game.isShowMapSetup()))
                .append('`')
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.strategy")))
                .append(game.getScSetID())
                .append('`')
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.cards")))
                .append(game.getStrategyCardSet().getScIDs())
                .append('`')
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.decks")) + " ")
                .append('\n');
        sb.append("- ")
                .append(CardEmojis.getACEmoji(game))
                .append(GameSummaryService.text(game, Msg.of("common.classicInfo.action")))
                .append(game.getAcDeckID())
                .append("` ")
                .append(game.getActionCardDeckSize())
                .append('/')
                .append(game.getActionCardFullDeckSize())
                .append('\n');
        sb.append("- ")
                .append(CardEmojis.SecretObjective)
                .append(GameSummaryService.text(game, Msg.of("common.classicInfo.secretDeck")))
                .append(game.getSoDeckID())
                .append("` ")
                .append(game.getSecretObjectiveDeckSize())
                .append('/')
                .append(game.getSecretObjectiveFullDeckSize())
                .append('\n');
        sb.append("- ")
                .append(CardEmojis.Public1)
                .append(GameSummaryService.text(game, Msg.of("common.classicInfo.first")))
                .append(game.getStage1PublicDeckID())
                .append("` ")
                .append(game.getPublicObjectives1DeckSize())
                .append('/')
                .append(game.getPublicObjectives1FullDeckSize());
        sb.append(" "
                + Texts.getBean()
                        .render(
                                Msg.of("common.classicInfo.peek")
                                        .with(
                                                "count",
                                                game.getPublicObjectives1Peekable()
                                                        .size()),
                                Lang.of(game),
                                game));
        sb.append("- ")
                .append(CardEmojis.Public2)
                .append(GameSummaryService.text(game, Msg.of("common.classicInfo.second")))
                .append(game.getStage2PublicDeckID())
                .append("` ")
                .append(game.getPublicObjectives2DeckSize())
                .append('/')
                .append(game.getPublicObjectives2FullDeckSize());
        sb.append(" "
                + Texts.getBean()
                        .render(
                                Msg.of("common.classicInfo.peek")
                                        .with(
                                                "count",
                                                game.getPublicObjectives2Peekable()
                                                        .size()),
                                Lang.of(game),
                                game));
        sb.append("- ")
                .append(CardEmojis.Agenda)
                .append(GameSummaryService.text(game, Msg.of("common.classicInfo.agenda")))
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
                    .append(GameSummaryService.text(game, Msg.of("common.classicInfo.eventsDeck")))
                    .append(game.getEventDeckID())
                    .append("` ")
                    .append(game.getEventDeckSize())
                    .append('/')
                    .append(game.getEventFullDeckSize())
                    .append('\n');
        }
        sb.append("- ")
                .append(TechEmojis.NonUnitTechSkip)
                .append(GameSummaryService.text(game, Msg.of("common.classicInfo.tech")))
                .append(game.getTechnologyDeckID())
                .append('`')
                .append('\n');
        sb.append("- ")
                .append(CardEmojis.RelicCard)
                .append(GameSummaryService.text(game, Msg.of("common.classicInfo.relic")))
                .append(game.getRelicDeckID())
                .append("` ")
                .append(game.getRelicDeckSize())
                .append('/')
                .append(game.getRelicFullDeckSize())
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.explore")))
                .append(game.getExplorationDeckID())
                .append('`')
                .append('\n');
        sb.append(" - ")
                .append(CardEmojis.IndustrialCard)
                .append(GameSummaryService.text(game, Msg.of("common.classicInfo.industrial")) + " ")
                .append(game.getIndustrialExploreDeckSize())
                .append('/')
                .append(game.getIndustrialExploreFullDeckSize())
                .append('\n');
        sb.append(" - ")
                .append(CardEmojis.HazardousCard)
                .append(GameSummaryService.text(game, Msg.of("common.classicInfo.hazardous")) + " ")
                .append(game.getHazardousExploreDeckSize())
                .append('/')
                .append(game.getHazardousExploreFullDeckSize())
                .append('\n');
        sb.append(" - ")
                .append(CardEmojis.CulturalCard)
                .append(GameSummaryService.text(game, Msg.of("common.classicInfo.cultural")) + " ")
                .append(game.getCulturalExploreDeckSize())
                .append('/')
                .append(game.getCulturalExploreFullDeckSize())
                .append('\n');
        sb.append(" - ")
                .append(CardEmojis.FrontierCard)
                .append(GameSummaryService.text(game, Msg.of("common.classicInfo.frontier")) + " ")
                .append(game.getFrontierExploreDeckSize())
                .append('/')
                .append(game.getFrontierExploreFullDeckSize())
                .append('\n');

        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.settings")) + " ")
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.beta")) + " ")
                .append(
                        Lang.of(game).isEnglish()
                                ? String.valueOf(game.isTestBetaFeaturesMode())
                                : GameSummaryService.yesNo(game, game.isTestBetaFeaturesMode()))
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.autoPing")) + " ")
                .append(game.getAutoPingSpacer())
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.playerPing")) + "\n");
        for (Player player : game.getRealPlayers()) {
            String interval =
                    String.valueOf(UserSettingsManager.get(player.getUserID()).getPersonalPingInterval());
            if ("0".equals(interval)) {
                interval = GameSummaryService.text(game, Msg.of("common.classicInfo.off"));
            }
            sb.append("> ")
                    .append(player.getFactionEmojiOrColor())
                    .append(": `")
                    .append(interval)
                    .append("`\n");
        }
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.size")) + " ")
                .append(game.getTextSize())
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.full")) + " ")
                .append(
                        Lang.of(game).isEnglish()
                                ? String.valueOf(game.isShowFullComponentTextEmbeds())
                                : GameSummaryService.yesNo(game, game.isShowFullComponentTextEmbeds()))
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.verbosity")) + " ")
                .append(game.getOutputVerbosity())
                .append('\n');
        TextChannel tableTalkChannel = game.getTableTalkChannel();
        if (tableTalkChannel != null)
            sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.table")) + " ")
                    .append(tableTalkChannel.getAsMention())
                    .append('\n');
        if (game.getActionsChannel() != null)
            sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.actions")) + " ")
                    .append(game.getActionsChannel().getAsMention())
                    .append('\n');
        if (game.getBotMapUpdatesThread() != null)
            sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.mapThread")) + " ")
                    .append(game.getBotMapUpdatesThread().getAsMention())
                    .append('\n');
        if (game.getLaunchPostThread() != null)
            sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.launch")) + " ")
                    .append(game.getLaunchPostThread().getAsMention())
                    .append('\n');
        if (game.getSpinMode() != null && !"OFF".equalsIgnoreCase(game.getSpinMode()))
            sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.spin")) + " ")
                    .append(game.getSpinMode())
                    .append('\n');
        if (game.isFowMode()) {
            sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.fog")) + " ")
                    .append(FogGameSummaryService.enabledOptionsLine(game))
                    .append('\n');
        }

        if (!privateGame && !hidesMap) {
            sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.players")) + " ")
                    .append('\n');
            int index = 1;
            for (Player player : game.getRealPlayers()) {
                sb.append("> `")
                        .append(index)
                        .append(".` ")
                        .append(player.getFactionEmoji())
                        .append(player.getUserName())
                        .append(ColorEmojis.getColorEmojiWithName(player.getColor()));
                if (player.getRoleForCommunity() != null)
                    sb.append(" " + GameSummaryService.text(game, Msg.of("common.classicInfo.role")) + " ")
                            .append(player.getRoleForCommunity().getName());
                sb.append('\n');
                index++;
            }

            sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.others")) + " ")
                    .append('\n');
            for (Player player : game.getNotRealPlayers()) {
                sb.append("> `").append(index).append(".` ").append(player.getUserName());
                sb.append('\n');
                index++;
            }
        } else {
            sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.hiddenPlayers")))
                    .append('\n');
        }

        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.stats")) + " ")
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.phase")) + " ")
                .append(GameSummaryService.phase(game))
                .append('\n');
        String activeP =
                Lang.of(game).isEnglish() ? "null" : GameSummaryService.text(game, Msg.of("common.summary.none"));
        if (game.getActivePlayer() != null) {
            activeP = game.getActivePlayer().getRepresentationNoPing();
        }
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.active")) + " ")
                .append(activeP)
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.count")) + " ")
                .append(game.getRealAndEliminatedPlayers().size())
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.perPlayer")) + " ")
                .append(game.getStrategyCardsPerPlayer())
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.top")))
                .append(MapPositionMapper.getTopMostTileOffsetInGame(game))
                .append("`\n");
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.bottom")))
                .append(MapPositionMapper.getBottomMostTileOffsetInGame(game))
                .append("`\n");
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.left")))
                .append(MapPositionMapper.getLeftMostTileOffsetInGame(game))
                .append("`\n");
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.right")))
                .append(MapPositionMapper.getRightMostTileOffsetInGame(game))
                .append("`\n");
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.images")) + " ")
                .append(game.getMapImageGenerationCount())
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.goods")))
                .append(game.getScTradeGoods())
                .append('`')
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.objectives")))
                .append(game.getRevealedPublicObjectives())
                .append('`')
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.laws")))
                .append(game.getLaws())
                .append('`')
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.lawsInfo")))
                .append(game.getLawsInfo())
                .append('`')
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.events")))
                .append(game.getEventsInEffect())
                .append('`')
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.migrations")))
                .append(game.getRunMigrations())
                .append('`')
                .append('\n');
        sb.append(GameSummaryService.text(game, Msg.of("common.classicInfo.presses")))
                .append(game.getButtonPressCount())
                .append('`')
                .append('\n');

        return sb;
    }
}
