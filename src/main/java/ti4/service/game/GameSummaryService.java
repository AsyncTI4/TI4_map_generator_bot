package ti4.service.game;

import java.awt.Color;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import org.apache.commons.lang3.StringUtils;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.model.AgendaModel;
import ti4.model.Mapper;
import ti4.model.PublicObjectiveModel;
import ti4.model.StrategyCardSetModel;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.TechEmojis;
import ti4.service.objectives.CustomObjective;

@UtilityClass
public class GameSummaryService {

    public static String text(Game game, Msg message) {
        return Texts.getBean().render(message, Lang.of(game), game);
    }

    private static final Color EMBED_COLOR = new Color(0x4B5D78);
    private static final Set<String> EXPANSION_MODES =
            Set.of("Base Game", "Prophecy of Kings", "Thunder's Edge", "Thunder's Edge Demo", "Twilight's Fall");
    private static final Set<String> HOMEBREW_MODES = Set.of(
            "Absol",
            "Discordant Stars",
            "Twilight Discordant Stars",
            "Blue Reverie",
            "Uncharted Space",
            "Milty Mod",
            "Homebrew Strategy Cards");
    private static final Set<String> SCENARIO_MODES =
            Set.of("Ordinian", "Liberation", "Erwan's Gambit", "Alliance", "Tactical Fog");
    private static final Set<String> MODES_SHOWN_AS_VARIANT =
            Set.of("Fog of War", "Light Fog", "Franken", "Homebrew", "Normal");

    public record ModeBreakdown(
            List<String> expansions, List<String> homebrew, List<String> scenarios, List<String> other) {

        public static ModeBreakdown of(Game game) {
            Set<String> modes = GameModeService.getModes(game);
            return new ModeBreakdown(
                    sortedMatching(modes, EXPANSION_MODES::contains),
                    sortedMatching(modes, HOMEBREW_MODES::contains),
                    sortedMatching(modes, SCENARIO_MODES::contains),
                    sortedMatching(modes, GameSummaryService::isOtherMode));
        }
    }

    private static boolean isOtherMode(String mode) {
        return !EXPANSION_MODES.contains(mode)
                && !HOMEBREW_MODES.contains(mode)
                && !SCENARIO_MODES.contains(mode)
                && !MODES_SHOWN_AS_VARIANT.contains(mode);
    }

    private static List<String> sortedMatching(Collection<String> modes, Predicate<String> filter) {
        return modes.stream().filter(filter).sorted().toList();
    }

    public static String displayName(Game game) {
        String customName = game.getCustomName();
        return StringUtils.isBlank(customName) ? game.getName() : game.getName() + " (" + customName + ")";
    }

    public static EmbedBuilder overview(Game game, String variant) {
        EmbedBuilder eb = baseEmbed(displayName(game));
        eb.setDescription(text(
                game,
                Msg.of("common.summary.state")
                        .with("variant", variant)
                        .with("state", game.isHasEnded() ? "ended" : "active")));
        inline(game, eb, text(game, Msg.of("common.summary.owner")), game.getOwnerName());
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.created")),
                game.getCreationDateTime() > 0
                        ? Helper.getDateRepresentation(game.getCreationDateTime())
                        : game.getCreationDate());
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.ended")),
                game.isHasEnded()
                        ? Helper.getDateRepresentation(game.getEndedDate())
                        : text(game, Msg.of("common.summary.no")));
        inline(game, eb, text(game, Msg.of("common.summary.round")), String.valueOf(game.getRound()));
        inline(game, eb, text(game, Msg.of("common.summary.phase")), phase(game));
        inline(game, eb, text(game, Msg.of("common.summary.vpGoal")), String.valueOf(game.getVp()));
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.secretObjectives")),
                String.valueOf(game.getMaxSOCountPerPlayer()));
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.players")),
                String.valueOf(game.getRealAndEliminatedPlayers().size()));
        inline(game, eb, text(game, Msg.of("common.summary.mapTemplate")), present(game, game.getMapTemplateID()));
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.tiles")),
                String.valueOf(game.getTileMap().size()));
        inline(game, eb, text(game, Msg.of("common.summary.strategyCards")), strategyCardSetName(game));
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.scsPerPlayer")),
                String.valueOf(game.getStrategyCardsPerPlayer()));
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.lastActivity")),
                Helper.getDateRepresentation(game.getLastModifiedDate()));
        Player speaker = game.getSpeaker();
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.speaker")),
                speaker == null ? text(game, Msg.of("common.summary.none")) : speaker.getRepresentationNoPing());
        if (!game.isHasEnded()) {
            Player active = game.getActivePlayer();
            inline(
                    game,
                    eb,
                    text(game, Msg.of("common.summary.activePlayer")),
                    active == null ? text(game, Msg.of("common.summary.none")) : active.getRepresentationNoPing());
        }
        if (game.getSpinMode() != null && !"OFF".equalsIgnoreCase(game.getSpinMode())) {
            inline(game, eb, text(game, Msg.of("common.summary.spinMode")), game.getSpinMode());
        }
        if (game.hasWinner()) {
            eb.addField(
                    text(game, Msg.of("common.summary.winners")),
                    fieldValue(
                            game,
                            game.getWinners().stream()
                                    .map(Player::getRepresentationNoPing)
                                    .collect(Collectors.joining(", "))),
                    false);
        }
        return eb;
    }

    public static String strategyCardSetName(Game game) {
        StrategyCardSetModel set = game.getStrategyCardSet();
        return set == null || StringUtils.isBlank(set.getName()) ? present(game, game.getScSetID()) : set.getName();
    }

    public static MessageEmbed contentEmbed(Game game) {
        ModeBreakdown modes = ModeBreakdown.of(game);
        EmbedBuilder eb = baseEmbed(text(game, Msg.of("common.summary.content")));
        eb.addField(text(game, Msg.of("common.summary.expansions")), joinedModes(game, modes.expansions()), true);
        eb.addField(text(game, Msg.of("common.summary.homebrew")), joinedModes(game, modes.homebrew()), true);
        eb.addField(text(game, Msg.of("common.summary.scenarios")), joinedModes(game, modes.scenarios()), true);
        eb.addField(text(game, Msg.of("common.summary.otherModesEvents")), joinedModes(game, modes.other()), false);
        return eb.build();
    }

    public static EmbedBuilder progress(Game game, boolean listObjectiveNames) {
        EmbedBuilder eb = baseEmbed(text(game, Msg.of("common.summary.progress")));
        Map<Integer, List<String>> revealedByStage = game.getRevealedPublicObjectives().keySet().stream()
                .collect(Collectors.groupingBy(GameSummaryService::objectiveStage));
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.stage1Objectives")),
                CardEmojis.Public1 + " "
                        + objectiveField(
                                game,
                                revealedByStage.getOrDefault(1, List.of()),
                                game.getPublicObjectives1Peekable(),
                                listObjectiveNames));
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.stage2Objectives")),
                CardEmojis.Public2 + " "
                        + objectiveField(
                                game,
                                revealedByStage.getOrDefault(2, List.of()),
                                game.getPublicObjectives2Peekable(),
                                listObjectiveNames));
        List<String> other = revealedByStage.getOrDefault(0, List.of());
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.otherObjectives")),
                listObjectiveNames && !other.isEmpty()
                        ? other.stream().map(id -> objectiveName(game, id)).collect(Collectors.joining("\n"))
                        : text(game, Msg.of("common.summary.otherCount").with("count", other.size())));
        List<String> laws =
                game.getLaws().keySet().stream().map(id -> agendaName(game, id)).toList();
        addChunkedField(game, eb, text(game, Msg.of("common.summary.lawsInPlay")), laws);
        return eb;
    }

    private static String objectiveField(Game game, List<String> revealed, List<String> staged, boolean listNames) {
        if (!listNames || revealed.isEmpty()) {
            return text(
                    game,
                    Msg.of("common.summary.objectiveCounts")
                            .with("revealed", revealed.size())
                            .with("staged", staged.size()));
        }
        return revealed.stream().map(id -> objectiveName(game, id)).collect(Collectors.joining("\n"))
                + text(game, Msg.of("common.summary.staged").with("count", staged.size()));
    }

    private static int objectiveStage(String objectiveId) {
        PublicObjectiveModel objective = Mapper.getPublicObjective(objectiveId);
        if (objective == null || objective.getPoints() == null) {
            return 0;
        }
        return objective.getPoints() == 1 || objective.getPoints() == 2 ? objective.getPoints() : 0;
    }

    private static String objectiveName(Game game, String objectiveId) {
        PublicObjectiveModel objective = Mapper.getPublicObjective(objectiveId);
        return objective == null || StringUtils.isBlank(objective.getName())
                ? CustomObjective.englishName(objectiveId)
                : Mapper.getLocalizedText().name(ModelType.PUBLIC_OBJECTIVE, objectiveId, Lang.of(game));
    }

    public static String agendaName(Game game, String agendaId) {
        AgendaModel agenda = Mapper.getAgenda(agendaId);
        return agenda == null || StringUtils.isBlank(agenda.getName())
                ? agendaId
                : Mapper.getLocalizedText().name(ModelType.AGENDA, agendaId, Lang.of(game));
    }

    public static MessageEmbed decksEmbed(Game game) {
        EmbedBuilder eb = baseEmbed(text(game, Msg.of("common.summary.decks")));
        boolean setUp = game.getActionCards() != null;
        if (!setUp) {
            eb.setDescription(text(game, Msg.of("common.summary.noDecks")));
        }
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.actionCards")),
                deckField(
                        game,
                        CardEmojis.getACEmoji(game),
                        game.getAcDeckID(),
                        setUp,
                        game::getActionCardDeckSize,
                        game::getActionCardFullDeckSize));
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.secretObjectives")),
                deckField(
                        game,
                        CardEmojis.SecretObjective,
                        game.getSoDeckID(),
                        setUp,
                        game::getSecretObjectiveDeckSize,
                        game::getSecretObjectiveFullDeckSize));
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.agendas")),
                deckField(
                        game,
                        CardEmojis.Agenda,
                        game.getAgendaDeckID(),
                        setUp,
                        game::getAgendaDeckSize,
                        game::getAgendaFullDeckSize));
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.stage1")),
                deckField(
                        game,
                        CardEmojis.Public1,
                        game.getStage1PublicDeckID(),
                        setUp,
                        game::getPublicObjectives1DeckSize,
                        game::getPublicObjectives1FullDeckSize));
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.stage2")),
                deckField(
                        game,
                        CardEmojis.Public2,
                        game.getStage2PublicDeckID(),
                        setUp,
                        game::getPublicObjectives2DeckSize,
                        game::getPublicObjectives2FullDeckSize));
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.relics")),
                deckField(
                        game,
                        CardEmojis.RelicCard,
                        game.getRelicDeckID(),
                        setUp,
                        game::getRelicDeckSize,
                        game::getRelicFullDeckSize));
        inline(game, eb, text(game, Msg.of("common.summary.explores")), exploreField(game, setUp));
        inline(
                game,
                eb,
                text(game, Msg.of("common.summary.technologies")),
                TechEmojis.NonUnitTechSkip + " `" + present(game, game.getTechnologyDeckID()) + "`");
        String eventDeck = game.getEventDeckID();
        if (StringUtils.isNotBlank(eventDeck) && !"null".equals(eventDeck)) {
            inline(
                    game,
                    eb,
                    text(game, Msg.of("common.summary.events")),
                    deckField(
                            game,
                            CardEmojis.Event,
                            eventDeck,
                            setUp,
                            game::getEventDeckSize,
                            game::getEventFullDeckSize));
        }
        return eb.build();
    }

    private static String deckField(
            Game game, TI4Emoji emoji, String deckId, boolean setUp, IntSupplier left, IntSupplier total) {
        String id = "`" + present(game, deckId) + "`";
        return emoji + " "
                + (setUp
                        ? text(
                                game,
                                Msg.of("common.summary.left")
                                        .with("remaining", left.getAsInt())
                                        .with("total", total.getAsInt())
                                        .with("id", id))
                        : id);
    }

    private static String exploreField(Game game, boolean setUp) {
        String id = "`" + present(game, game.getExplorationDeckID()) + "`";
        if (!setUp) {
            return id;
        }
        return id
                + exploreLine(
                        CardEmojis.IndustrialCard,
                        text(game, Msg.of("common.summary.industrial")),
                        game.getIndustrialExploreDeckSize(),
                        game.getIndustrialExploreFullDeckSize())
                + exploreLine(
                        CardEmojis.HazardousCard,
                        text(game, Msg.of("common.summary.hazardous")),
                        game.getHazardousExploreDeckSize(),
                        game.getHazardousExploreFullDeckSize())
                + exploreLine(
                        CardEmojis.CulturalCard,
                        text(game, Msg.of("common.summary.cultural")),
                        game.getCulturalExploreDeckSize(),
                        game.getCulturalExploreFullDeckSize())
                + exploreLine(
                        CardEmojis.FrontierCard,
                        text(game, Msg.of("common.summary.frontier")),
                        game.getFrontierExploreDeckSize(),
                        game.getFrontierExploreFullDeckSize());
    }

    private static String exploreLine(TI4Emoji emoji, String name, int left, int total) {
        return "\n" + emoji + " " + name + " **" + left + "** / " + total;
    }

    public static StringBuilder playerLine(Player player) {
        Game game = player.getGame();
        StringBuilder line = new StringBuilder();
        line.append(player.getFactionEmoji())
                .append(' ')
                .append(player.getFaction())
                .append(" · ")
                .append(player.getColor())
                .append(" · ")
                .append(player.getUserName())
                .append(" · ")
                .append(text(game, Msg.of("common.summary.points").with("points", player.getTotalVictoryPoints())));
        if (player.getGame() != null && player == player.getGame().getSpeaker()) {
            line.append(" · " + text(game, Msg.of("common.summary.speakerMark")));
        }
        if (!player.getSCs().isEmpty()) {
            line.append(" · " + text(game, Msg.of("common.summary.sc")) + " ")
                    .append(player.getSCs().stream()
                            .sorted()
                            .map(String::valueOf)
                            .collect(Collectors.joining(", ")));
        }
        if (player.isPassed()) {
            line.append(" · " + text(game, Msg.of("common.summary.passed")));
        }
        if (player.isAFK()) {
            line.append(" · " + text(game, Msg.of("common.summary.away")));
        }
        if (player.isEliminated()) {
            line.append(" · " + text(game, Msg.of("common.summary.out")));
        }
        return line;
    }

    public static String mention(Game game, TextChannel channel) {
        return channel == null ? text(game, Msg.of("common.summary.missing")) : channel.getAsMention();
    }

    public static void addChunkedField(Game game, EmbedBuilder eb, String name, List<String> lines) {
        if (lines.isEmpty()) {
            eb.addField(name, text(game, Msg.of("common.summary.none")), false);
            return;
        }
        StringBuilder chunk = new StringBuilder();
        String fieldName = name;
        for (String line : lines) {
            if (!chunk.isEmpty() && chunk.length() + line.length() + 1 > MessageEmbed.VALUE_MAX_LENGTH) {
                eb.addField(fieldName, chunk.toString(), false);
                chunk.setLength(0);
                fieldName = text(game, Msg.of("common.summary.continuation").with("name", name));
            }
            if (!chunk.isEmpty()) {
                chunk.append('\n');
            }
            chunk.append(fieldValue(game, line));
        }
        eb.addField(fieldName, chunk.toString(), false);
    }

    public static EmbedBuilder baseEmbed(String title) {
        return new EmbedBuilder()
                .setColor(EMBED_COLOR)
                .setTitle(StringUtils.abbreviate(title, MessageEmbed.TITLE_MAX_LENGTH));
    }

    public static void inline(Game game, EmbedBuilder eb, String name, String value) {
        eb.addField(name, fieldValue(game, value), true);
    }

    private static String joinedModes(Game game, List<String> modes) {
        return joined(
                game,
                modes.stream()
                        .map(mode -> game.getTags().contains(mode) ? mode : GameModeService.modeName(game, mode))
                        .toList());
    }

    public static String joined(Game game, List<String> values) {
        return values.isEmpty()
                ? text(game, Msg.of("common.summary.none"))
                : fieldValue(game, String.join(", ", values));
    }

    public static String fieldValue(Game game, String value) {
        return StringUtils.isBlank(value)
                ? text(game, Msg.of("common.summary.none"))
                : StringUtils.abbreviate(value, MessageEmbed.VALUE_MAX_LENGTH);
    }

    public static String present(Game game, String value) {
        return StringUtils.isBlank(value) || "null".equals(value) ? text(game, Msg.of("common.summary.none")) : value;
    }

    public static String autoPing(Game game) {
        int hours = game.getAutoPingSpacer();
        return hours == 0
                ? text(game, Msg.of("common.summary.off"))
                : text(game, Msg.of("common.summary.frequency").with("hours", hours));
    }

    public static String yesNo(Game game, boolean value) {
        return value ? text(game, Msg.of("common.summary.yes")) : text(game, Msg.of("common.summary.no"));
    }

    private static String phase(Game game) {
        String phase = game.getPhaseOfGame();
        if (phase == null) return null;
        return switch (phase) {
            case "action" -> text(game, Msg.of("common.summary.phase.action"));
            case "strategy" -> text(game, Msg.of("common.summary.phase.strategy"));
            case "agenda" -> text(game, Msg.of("common.summary.phase.agenda"));
            case "status" -> text(game, Msg.of("common.summary.phase.status"));
            case "setup" -> text(game, Msg.of("common.summary.phase.setup"));
            case "statusScoring" -> text(game, Msg.of("common.summary.phase.statusScoring"));
            case "statusHomework" -> text(game, Msg.of("common.summary.phase.statusHomework"));
            case "agendaVoting" -> text(game, Msg.of("common.summary.phase.agendaVoting"));
            case "miltydraft" -> text(game, Msg.of("common.summary.phase.miltydraft"));
            default -> phase;
        };
    }
}
