package ti4.service.fow;

import static ti4.service.game.GameSummaryService.addChunkedField;
import static ti4.service.game.GameSummaryService.baseEmbed;
import static ti4.service.game.GameSummaryService.fieldValue;
import static ti4.service.game.GameSummaryService.inline;
import static ti4.service.game.GameSummaryService.joined;
import static ti4.service.game.GameSummaryService.mention;
import static ti4.service.game.GameSummaryService.present;
import static ti4.service.game.GameSummaryService.text;
import static ti4.service.game.GameSummaryService.yesNo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.PermissionOverride;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.JdaService;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.DisplayType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.image.map.CompactOverviewGenerator;
import ti4.image.map.MapRenderPipeline;
import ti4.image.map.MapSegment;
import ti4.message.MessageHelper;
import ti4.model.BoardPosition;
import ti4.model.GalaxyNames;
import ti4.service.game.GameSummaryService;
import ti4.service.option.FOWOptionService;
import ti4.service.option.FOWOptionService.FOWOption;
import ti4.service.option.FOWOptionService.FOWOptionCategory;

@UtilityClass
public class FogGameSummaryService {

    public static final String SETTINGS_LOG_CHANNEL = "fow-game-settings-log";

    private static final String GAME_MASTER_IDS_KEY = "fogGameMasterIds";

    public static String fogVariant(Game game) {
        return fogVariant(game, SupportedLanguage.EN);
    }

    private static String fogVariant(Game game, SupportedLanguage language) {
        String variant = Texts.getBean().render(baseFogVariant(game), language, game);
        return game.isFrankenGame() ? "Franken " + variant : variant;
    }

    public static List<FOWOption> enabledOptions(Game game) {
        return Arrays.stream(FOWOption.values())
                .filter(option -> FOWOptionService.isEnabled(game, option))
                .toList();
    }

    public static String enabledOptionsLine(Game game) {
        List<String> titles = enabledOptions(game).stream()
                .filter(option -> option.isVisible() || option == FOWOption.FOW_PLUS)
                .map(option -> option.title(game))
                .toList();
        return titles.isEmpty() ? text(game, Msg.of("common.summary.none")) : String.join(", ", titles);
    }

    public static List<MessageEmbed> buildEmbeds(Game game, boolean includeChannels) {
        return buildEmbeds(game, includeChannels, gameMasters(game));
    }

    public static void rememberGameMasters(Game game, List<Player> gameMasters) {
        if (gameMasters.isEmpty()) {
            return;
        }
        game.setStoredValue(
                GAME_MASTER_IDS_KEY, gameMasters.stream().map(Player::getUserID).collect(Collectors.joining(",")));
    }

    public static List<Player> gameMasters(Game game) {
        List<Player> withRole = game.getPlayersWithGMRole();
        if (!withRole.isEmpty()) {
            return withRole;
        }
        return Arrays.stream(StringUtils.split(game.getStoredValue(GAME_MASTER_IDS_KEY), ','))
                .map(game::getPlayer)
                .filter(Objects::nonNull)
                .toList();
    }

    private static boolean gameMastersLost(Game game) {
        return game.isHasEnded() && StringUtils.isBlank(game.getStoredValue(GAME_MASTER_IDS_KEY));
    }

    public static List<MessageEmbed> buildEmbeds(Game game, boolean includeChannels, List<Player> gameMasters) {
        List<MessageEmbed> embeds = new ArrayList<>();
        embeds.add(GameSummaryService.overview(game, fogVariant(game, Lang.of(game)))
                .build());
        embeds.add(galaxiesEmbed(game));
        embeds.add(GameSummaryService.contentEmbed(game));
        embeds.add(GameSummaryService.progress(game, false).build());
        embeds.add(GameSummaryService.decksEmbed(game));
        embeds.add(fogOptionsEmbed(game));
        embeds.add(peopleEmbed(game, includeChannels, gameMasters));
        if (includeChannels) {
            embeds.add(channelsEmbed(game));
        }
        return embeds;
    }

    public static void postSettingsLog(Game game, List<Player> gameMasters) {
        TextChannel channel = settingsLogChannel();
        if (channel == null) {
            return;
        }
        MessageHelper.sendMessageToChannelWithEmbeds(
                channel,
                text(game, Msg.of("common.summary.fogEnded").with("gameName", GameSummaryService.displayName(game))),
                buildEmbeds(game, false, gameMasters));
        MapRenderPipeline.queueImage(
                game,
                "Fog settings log overview",
                CompactOverviewGenerator::gmOverview,
                upload -> MessageHelper.sendFileUploadToChannel(channel, upload));
        MapRenderPipeline.queueUnfoggedWithoutWebsiteUpload(
                game, DisplayType.all, upload -> MessageHelper.sendFileUploadToChannel(channel, upload));
    }

    public static int galaxyCount(Game game) {
        return GalaxyNames.inUse(game).size();
    }

    public static boolean usesSectors(Game game) {
        return !MapSegment.stored(game).isEmpty() || MapSegment.isAutoSectors(game);
    }

    private static TextChannel settingsLogChannel() {
        if (JdaService.guildFogOfWar == null) {
            return null;
        }
        List<TextChannel> channels = JdaService.guildFogOfWar.getTextChannelsByName(SETTINGS_LOG_CHANNEL, true);
        return channels.isEmpty() ? null : channels.getFirst();
    }

    private static Msg baseFogVariant(Game game) {
        if (!game.isFowMode()) {
            return game.isLightFogMode() ? Msg.of("common.summary.lightFog") : Msg.of("common.summary.noFog");
        }
        return FOWPlusService.isActive(game) ? Msg.of("common.summary.fogPlus") : Msg.of("common.summary.fog");
    }

    private static MessageEmbed galaxiesEmbed(Game game) {
        EmbedBuilder eb = baseEmbed(text(game, Msg.of("common.summary.galaxiesSectors")));
        if (GalaxyNames.isMultiGalaxy(game)) {
            Map<Character, Long> tilesPerBoard = game.getTileMap().keySet().stream()
                    .collect(Collectors.groupingBy(BoardPosition::boardOf, Collectors.counting()));
            List<String> galaxyLines = GalaxyNames.inUse(game).stream()
                    .map(id -> galaxyLine(game, id, tilesPerBoard))
                    .toList();
            addChunkedField(game, eb, text(game, Msg.of("common.summary.galaxies")), galaxyLines);
        }
        Set<String> placed = game.getTileMap().keySet();
        List<String> sectorLines = MapSegment.all(game).stream()
                .map(segment -> sectorLine(game, segment, placed))
                .toList();
        addChunkedField(game, eb, text(game, Msg.of("common.summary.sectors")), sectorLines);
        inline(game, eb, text(game, Msg.of("common.summary.autoSectors")), yesNo(game, MapSegment.isAutoSectors(game)));
        inline(game, eb, text(game, Msg.of("common.summary.sectorGap")), String.valueOf(MapSegment.gap(game)));
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.defaultSector")),
                MapSegment.defaultSegment(game)
                        .map(MapSegment::name)
                        .orElse(text(game, Msg.of("common.summary.none"))));
        inline(game, eb, text(game, Msg.of("common.summary.fracture")), fractureState(game));
        return eb.build();
    }

    static String fractureState(Game game) {
        boolean inPlay = game.getTileMap().keySet().stream().anyMatch(MapSegment::isFracturePosition);
        if (!inPlay) {
            return text(game, Msg.of("common.summary.notInPlay"));
        }
        return MapSegment.isFractureSeparate(game)
                ? text(game, Msg.of("common.summary.separateMap"))
                : text(game, Msg.of("common.summary.onTheMainMap"));
    }

    private static String galaxyLine(Game game, String id, Map<Character, Long> tilesPerBoard) {
        char board = GalaxyNames.MAIN_ID.equals(id) ? BoardPosition.MAIN_BOARD : id.charAt(0);
        String name = GalaxyNames.isMultiGalaxy(game) ? GalaxyNames.name(game, id) : MapSegment.MAIN;
        String renamed = GalaxyNames.isManual(game, id) ? " " + text(game, Msg.of("common.summary.renamed")) : "";
        return "`" + id + "` " + name + renamed + " · "
                + text(game, Msg.of("common.summary.tileCount").with("count", tilesPerBoard.getOrDefault(board, 0L)));
    }

    private static String sectorLine(Game game, MapSegment segment, Set<String> placed) {
        String kind = text(
                game,
                Msg.of("common.summary.sectorKind")
                        .with("kind", segment.kind().name().toLowerCase(Locale.ROOT)));
        long systems = segment.positions().stream().filter(placed::contains).count();
        String size = " · " + text(game, Msg.of("common.summary.systemCount").with("count", systems));
        if (segment.kind() == MapSegment.Kind.CIRCLE) {
            return segment.name() + " · "
                    + text(
                            game,
                            Msg.of("common.summary.circle")
                                    .with("kind", kind)
                                    .with("centre", segment.centre())
                                    .with("radius", segment.radius()))
                    + size;
        }
        return segment.name() + " · " + kind + size;
    }

    private static String settingsLines(Game game) {
        List<String> lines = new ArrayList<>();
        lines.add(text(game, Msg.of("common.summary.autoPing")) + ": " + GameSummaryService.autoPing(game));
        lines.add(
                text(game, Msg.of("common.summary.betaFeatures")) + ": " + yesNo(game, game.isTestBetaFeaturesMode()));
        lines.add(
                text(game, Msg.of("common.summary.outputVerbosity")) + ": " + present(game, game.getOutputVerbosity()));
        lines.add(text(game, Msg.of("common.summary.loreEntries")) + ": "
                + LoreService.getGameLore(game).size());
        return String.join("\n", lines);
    }

    public static MessageEmbed fogOptionsEmbed(Game game) {
        EmbedBuilder eb = baseEmbed(Texts.getBean().render(Msg.of("fow.panel.summary"), Lang.of(game), game));
        for (FOWOptionCategory category : FOWOptionCategory.values()) {
            String lines = Arrays.stream(FOWOption.values())
                    .filter(option -> option.isVisible() && option.getCategory() == category)
                    .map(option -> optionLine(game, option))
                    .collect(Collectors.joining("\n"));
            if (!lines.isEmpty()) {
                eb.addField(category.title(game), fieldValue(game, lines), true);
            }
        }
        String hiddenEnabled = enabledOptions(game).stream()
                .filter(option -> !option.isVisible())
                .map(option -> optionLine(game, option))
                .collect(Collectors.joining("\n"));
        if (!hiddenEnabled.isEmpty()) {
            eb.addField(Texts.getBean().render(Msg.of("fow.panel.hidden"), Lang.of(game), game), hiddenEnabled, true);
        }
        eb.addField(
                Texts.getBean().render(Msg.of("fow.panel.settings"), Lang.of(game), game),
                fieldValue(game, settingsLines(game)),
                true);
        return eb.build();
    }

    private static String optionLine(Game game, FOWOption option) {
        return FOWOptionService.valueRepresentation(FOWOptionService.isEnabled(game, option)) + " "
                + option.title(game);
    }

    private static MessageEmbed peopleEmbed(Game game, boolean includeChannels, List<Player> gms) {
        EmbedBuilder eb = baseEmbed(text(game, Msg.of("common.summary.people")));
        eb.addField(
                text(game, Msg.of("common.summary.gameMasters")),
                gms.isEmpty()
                        ? (gameMastersLost(game)
                                ? text(game, Msg.of("common.summary.lost"))
                                : text(game, Msg.of("common.summary.none")))
                        : fieldValue(
                                game,
                                joined(
                                        game,
                                        gms.stream().map(Player::getUserName).toList())),
                false);
        List<String> playerLines = game.getRealAndEliminatedPlayers().stream()
                .map(player -> playerLine(player, includeChannels))
                .toList();
        addChunkedField(game, eb, text(game, Msg.of("common.summary.players")), playerLines);
        List<String> observers = new ArrayList<>(game.getNotRealPlayers().stream()
                .filter(player -> !gms.contains(player) && player.isSpectator())
                .map(Player::getUserName)
                .toList());
        if (includeChannels) {
            observers.addAll(channelObservers(game, gms));
        }
        if (!observers.isEmpty()) {
            addChunkedField(game, eb, text(game, Msg.of("common.summary.observers")), observers);
        }
        List<String> otherSeats = game.getNotRealPlayers().stream()
                .filter(player -> !gms.contains(player) && !player.isSpectator())
                .map(Player::getUserName)
                .toList();
        if (!otherSeats.isEmpty()) {
            eb.addField(
                    text(game, Msg.of("common.summary.otherSeats")), fieldValue(game, joined(game, otherSeats)), false);
        }
        return eb.build();
    }

    private static List<String> channelObservers(Game game, List<Player> gms) {
        TextChannel mainChannel = game.getMainGameChannel();
        if (mainChannel == null) {
            return List.of();
        }
        Set<String> seated = game.getPlayers().keySet();
        Set<String> gmIds = gms.stream().map(Player::getUserID).collect(Collectors.toSet());
        String botId =
                JdaService.jda == null ? "" : JdaService.jda.getSelfUser().getId();
        return mainChannel.getMemberPermissionOverrides().stream()
                .filter(override -> override.getAllowed().contains(Permission.VIEW_CHANNEL))
                .map(PermissionOverride::getId)
                .filter(id -> !seated.contains(id) && !gmIds.contains(id) && !id.equals(botId))
                .map(id -> observerName(mainChannel.getGuild(), id))
                .toList();
    }

    private static String observerName(Guild guild, String userId) {
        Member member = guild.getMemberById(userId);
        return member == null ? "<@" + userId + ">" : member.getEffectiveName();
    }

    private static String playerLine(Player player, boolean includeChannels) {
        Game game = player.getGame();
        StringBuilder line = GameSummaryService.playerLine(player);
        if (includeChannels) {
            TextChannel privateChannel = player.getPrivateChannel();
            line.append(" · ")
                    .append(
                            privateChannel == null
                                    ? text(game, Msg.of("common.summary.missing"))
                                    : privateChannel.getAsMention());
        }
        return line.toString();
    }

    private static MessageEmbed channelsEmbed(Game game) {
        EmbedBuilder eb = baseEmbed(text(game, Msg.of("common.summary.channels")));
        Guild guild = game.getGuild();
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.server")),
                guild == null ? text(game, Msg.of("common.summary.missing")) : guild.getName());
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.gmRoom")),
                guild == null
                        ? text(game, Msg.of("common.summary.missing"))
                        : mention(game, GMService.gmRoomOrNull(game)));
        TextChannel main = game.getMainGameChannel();
        inline(game, eb, text(game, Msg.of("common.summary.main")), mention(game, main));
        TextChannel actions = game.getActionsChannel();
        if (actions == null ? !game.isFowMode() : !actions.equals(main)) {
            inline(game, eb, text(game, Msg.of("common.summary.actions")), mention(game, actions));
        }
        TextChannel tableTalk = game.getTableTalkChannel();
        if (tableTalk != null || !game.isFowMode()) {
            inline(game, eb, text(game, Msg.of("common.summary.tableTalk")), mention(game, tableTalk));
        }
        String mapThreadId = game.getBotMapUpdatesThreadID();
        if (StringUtils.isNumeric(mapThreadId)) {
            inline(game, eb, text(game, Msg.of("common.summary.mapThread")), "<#" + mapThreadId + ">");
        }
        long withPrivateChannel = game.getRealAndEliminatedPlayers().stream()
                .map(Player::getPrivateChannel)
                .filter(Objects::nonNull)
                .count();
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.privateChannels")),
                withPrivateChannel + "/" + game.getRealAndEliminatedPlayers().size());
        return eb.build();
    }
}
