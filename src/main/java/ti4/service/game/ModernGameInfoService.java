package ti4.service.game;

import static ti4.service.game.GameSummaryService.addChunkedField;
import static ti4.service.game.GameSummaryService.baseEmbed;
import static ti4.service.game.GameSummaryService.inline;
import static ti4.service.game.GameSummaryService.yesNo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import org.apache.commons.lang3.StringUtils;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.TIGLHelper.TIGLRank;
import ti4.i18n.Msg;
import ti4.model.EventModel;
import ti4.model.Mapper;
import ti4.settings.users.UserSettingsManager;

@UtilityClass
public class ModernGameInfoService {

    public static List<MessageEmbed> buildEmbeds(Game game, boolean privateGame, boolean showPlayersAndMap) {
        List<MessageEmbed> embeds = new ArrayList<>();
        embeds.add(overviewEmbed(game, privateGame, showPlayersAndMap));
        embeds.add(GameSummaryService.contentEmbed(game));
        embeds.add(progressEmbed(game));
        embeds.add(GameSummaryService.decksEmbed(game));
        if (showPlayersAndMap) {
            embeds.add(playersEmbed(game));
        }
        embeds.add(settingsEmbed(game));
        return embeds;
    }

    private static MessageEmbed overviewEmbed(Game game, boolean privateGame, boolean showPlayersAndMap) {
        EmbedBuilder eb = GameSummaryService.overview(game, variant(game));
        inline(game, eb, Msg.of("common.summary.privateGame").build(game), yesNo(game, privateGame));
        if (game.isCompetitiveTIGLGame()) {
            TIGLRank rank = game.getMinimumTIGLRankAtGameStart();
            inline(
                    game,
                    eb,
                    Msg.of("common.summary.tiglRank").build(game),
                    rank == null ? Msg.of("common.summary.unknown").build(game) : rank.getName());
        }
        eb.addField(
                Msg.of("common.summary.map").build(game),
                showPlayersAndMap
                        ? Msg.of("common.summary.mapCommand").build(game)
                        : Msg.of("common.summary.hiddenMap").build(game),
                false);
        if (game.isFowMode()) {
            eb.setFooter(Msg.of("common.summary.fogView").build(game));
        }
        return eb.build();
    }

    private static String variant(Game game) {
        if (game.isFowMode()) {
            return Msg.of("common.summary.fogOfWar").build(game);
        }
        if (game.isLightFogMode()) {
            return Msg.of("common.summary.lightFog").build(game);
        }
        return game.isFrankenGame()
                ? "Franken"
                : Msg.of("common.summary.normal").build(game);
    }

    private static MessageEmbed progressEmbed(Game game) {
        EmbedBuilder eb = GameSummaryService.progress(game, !game.isFowMode());
        List<String> events = game.getEventsInEffect().keySet().stream()
                .map(ModernGameInfoService::eventName)
                .toList();
        if (!events.isEmpty()) {
            addChunkedField(game, eb, Msg.of("common.summary.eventsInEffect").build(game), events);
        }
        String tradeGoods = scTradeGoods(game, game.getScTradeGoods());
        if (!tradeGoods.isEmpty()) {
            eb.addField(Msg.of("common.summary.tradeGoodsOnStrategyCards").build(game), tradeGoods, false);
        }
        return eb.build();
    }

    private static String eventName(String eventId) {
        EventModel event = Mapper.getEvent(eventId);
        return event == null || StringUtils.isBlank(event.getName()) ? eventId : event.getName();
    }

    static String scTradeGoods(Map<Integer, Integer> tradeGoods) {
        return scTradeGoods(null, tradeGoods);
    }

    private static String scTradeGoods(Game game, Map<Integer, Integer> tradeGoods) {
        return tradeGoods.entrySet().stream()
                .filter(entry -> entry.getValue() != null && entry.getValue() > 0)
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> Msg.of("common.summary.tradeGoods")
                        .with("card", entry.getKey())
                        .with("goods", entry.getValue())
                        .build(game))
                .collect(Collectors.joining(" · "));
    }

    private static MessageEmbed playersEmbed(Game game) {
        EmbedBuilder eb = baseEmbed(Msg.of("common.summary.players").build(game));
        List<String> lines = game.getRealAndEliminatedPlayers().stream()
                .map(player -> playerLine(game, player))
                .toList();
        addChunkedField(game, eb, Msg.of("common.summary.players").build(game), lines);
        List<String> others =
                game.getNotRealPlayers().stream().map(Player::getUserName).toList();
        if (!others.isEmpty()) {
            addChunkedField(
                    game, eb, Msg.of("common.summary.otherSeatsSpectators").build(game), others);
        }
        return eb.build();
    }

    private static String playerLine(Game game, Player player) {
        StringBuilder line = GameSummaryService.playerLine(player);
        int ping = UserSettingsManager.get(player.getUserID()).getPersonalPingInterval();
        line.append(" · ")
                .append(
                        ping == 0
                                ? Msg.of("common.summary.noPing").build(game)
                                : Msg.of("common.summary.ping")
                                        .with("hours", ping)
                                        .build(game));
        Role communityRole = player.getRoleForCommunity();
        if (communityRole != null) {
            line.append(" · ")
                    .append(Msg.of("common.summary.role")
                            .with("role", communityRole.getName())
                            .build(game));
        }
        if (game.isCompetitiveTIGLGame()) {
            TIGLRank rank = player.getPlayerTIGLRankAtGameStart();
            line.append(" · TIGL ")
                    .append(rank == null ? Msg.of("common.summary.unknownRank").build(game) : rank.getName());
        }
        return line.toString();
    }

    private static MessageEmbed settingsEmbed(Game game) {
        EmbedBuilder eb = baseEmbed(Msg.of("common.summary.settingsChannels").build(game));
        inline(game, eb, Msg.of("common.summary.autoPing").build(game), GameSummaryService.autoPing(game));
        inline(game, eb, Msg.of("common.summary.betaFeatures").build(game), yesNo(game, game.isTestBetaFeaturesMode()));
        inline(game, eb, Msg.of("common.summary.textSize").build(game), game.getTextSize());
        inline(
                game,
                eb,
                Msg.of("common.summary.fullTextOutput").build(game),
                yesNo(game, game.isShowFullComponentTextEmbeds()));
        inline(
                game,
                eb,
                Msg.of("common.summary.outputVerbosity").build(game),
                GameSummaryService.present(game, game.getOutputVerbosity()));
        inline(game, eb, Msg.of("common.summary.showMapSetup").build(game), yesNo(game, game.isShowMapSetup()));
        addChannel(game, eb, Msg.of("common.summary.tableTalk").build(game), game.getTableTalkChannel());
        addChannel(game, eb, Msg.of("common.summary.actions").build(game), game.getActionsChannel());
        addChannel(game, eb, Msg.of("common.summary.mapThread").build(game), game.getBotMapUpdatesThread());
        addChannel(game, eb, Msg.of("common.summary.launchPost").build(game), game.getLaunchPostThread());
        inline(
                game,
                eb,
                Msg.of("common.summary.mapImagesGenerated").build(game),
                String.valueOf(game.getMapImageGenerationCount()));
        inline(
                game,
                eb,
                Msg.of("common.summary.buttonsPressed").build(game),
                String.valueOf(game.getButtonPressCount()));
        return eb.build();
    }

    private static void addChannel(Game game, EmbedBuilder eb, String name, GuildChannel channel) {
        if (channel != null) {
            inline(game, eb, name, channel.getAsMention());
        }
    }
}
