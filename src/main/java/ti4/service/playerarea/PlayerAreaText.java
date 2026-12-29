package ti4.service.playerarea;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import org.apache.commons.lang3.StringUtils;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.BreakthroughModel;
import ti4.model.ExploreModel;
import ti4.model.FactionModel;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.TechSpecialtyModel;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ColorEmojis;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.LeaderEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.TechEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.info.ComponentCards;
import ti4.service.playerarea.PlanetDetails.Marker;
import ti4.service.playerarea.PlayerAreaExtras.CapturedUnit;
import ti4.service.playerarea.PlayerAreaExtras.ColorToken;
import ti4.service.playerarea.PlayerAreaExtras.Extra;
import ti4.service.playerarea.PlayerAreaExtras.Icon;
import ti4.service.playerarea.PlayerAreaExtras.Part;
import ti4.service.playerarea.PlayerAreaExtras.Token;
import ti4.service.playerarea.PlayerAreaFacts.Category;
import ti4.service.playerarea.PlayerAreaFacts.Header;
import ti4.service.playerarea.PlayerAreaFacts.Item;
import ti4.service.playerarea.PlayerAreaFacts.Kind;
import ti4.service.playerarea.PlayerAreaFacts.State;

@UtilityClass
public class PlayerAreaText {

    private static final String SEPARATOR = " · ";
    private static final int EXTRAS_MAX_CHARACTERS = 3800;

    static String seatLabel(Player seat) {
        return seat.getFactionEmoji() + " " + factionName(seat) + SEPARATOR + seat.getColorEmojiWithName();
    }

    static String seatName(Player seat) {
        return factionName(seat) + " (" + seat.getLocalizedColorName() + ")";
    }

    private static String factionName(Player seat) {
        FactionModel faction = seat.getFactionModel();
        return faction == null
                ? seat.getFaction()
                : Mapper.getLocalizedText()
                        .shortName(ModelType.FACTION, faction.getAlias(), faction.getShortName(), Lang.of(seat));
    }

    static String summary(Game game, Header header) {
        StringBuilder scoring = new StringBuilder(Msg.of("fow.summary.vp")
                .with("points", header.victoryPoints())
                .with("goal", header.victoryGoal())
                .build(game));
        for (int strategyCard : header.strategyCards()) {
            scoring.append(SEPARATOR)
                    .append(CardEmojis.getSCFrontFromInteger(strategyCard))
                    .append(' ')
                    .append(game.getStrategyCardModelByInitiative(strategyCard)
                            .map(card -> card.localizedName(Lang.of(game)))
                            .orElseGet(() -> Msg.of("fow.summary.strategy")
                                    .with("number", strategyCard)
                                    .build(game)));
        }
        if (header.active())
            scoring.append(SEPARATOR).append(Msg.of("fow.summary.active").build(game));
        if (header.passed())
            scoring.append(SEPARATOR).append(Msg.of("common.passed").build(game));
        if (header.speaker())
            scoring.append(SEPARATOR)
                    .append(MiscEmojis.SpeakerToken)
                    .append(" ")
                    .append(Msg.of("common.speaker").build(game));
        if (!header.needsToFollow().isEmpty()) {
            scoring.append(SEPARATOR)
                    .append(Msg.of("fow.summary.follow")
                            .with("cards", numbers(header.needsToFollow()))
                            .build(game));
        }

        String tokens = Msg.of("fow.summary.tokens")
                .with("tactic", header.tactics())
                .with("fleet", header.fleet())
                .with("strategy", header.strategy())
                .with("bonus", header.extraFleetSupply() > 0 ? "shown" : "none")
                .with("extra", header.extraFleetSupply())
                .with("reserve", header.tokensInReinforcements())
                .with("tg", MiscEmojis.getTGorNomadCoinEmoji(game).toString())
                .with("goods", header.tradeGoods())
                .with("comm", MiscEmojis.comm)
                .with("commodities", header.commodities())
                .with("limit", header.commodityLimit())
                .build(game);
        StringBuilder hand = new StringBuilder(Msg.of("fow.summary.hand")
                .with("secret", CardEmojis.SecretObjective)
                .with("secrets", header.secrets())
                .with("ac", CardEmojis.getACEmoji(game).toString())
                .with("actions", header.actionCards())
                .build(game));
        if (header.promissories() != Header.NOT_SHOWN)
            hand.append(SEPARATOR)
                    .append(Msg.of("fow.summary.notes")
                            .with("pn", CardEmojis.PN)
                            .with("count", header.promissories())
                            .build(game));
        if (header.hydromorphicCards() != Header.NOT_SHOWN)
            hand.append(SEPARATOR)
                    .append(CardEmojis.HydromorphicCard)
                    .append(" **")
                    .append(header.hydromorphicCards())
                    .append("** hydromorphic");
        if (!header.fragments().isEmpty())
            hand.append(SEPARATOR)
                    .append(Msg.of("fow.summary.fragments")
                            .with("icons", fragments(header.fragments()))
                            .build(game));
        return scoring + "\n" + tokens + "\n" + hand;
    }

    private static String numbers(List<Integer> values) {
        return values.stream().map(String::valueOf).collect(Collectors.joining(", "));
    }

    private static String fragments(List<String> fragments) {
        return fragments.stream()
                .map(fragment ->
                        ExploreEmojis.getFragEmoji(fragmentType(fragment)).toString())
                .collect(Collectors.joining());
    }

    private static String fragmentType(String fragmentId) {
        ExploreModel fragment = Mapper.getExplore(fragmentId);
        if (fragment == null || fragment.getType() == null) {
            return fragmentId.substring(0, Math.min(3, fragmentId.length()));
        }
        return fragment.getType();
    }

    static String list(Game game, PlayerAreaFacts facts, Category category, List<Item> all, List<Item> page) {
        StringBuilder text = new StringBuilder(intro(game, facts.header(), category, all));
        if (page.isEmpty()) {
            return text.append("\n-# ")
                    .append(Msg.of("fow.summary.empty").build(game))
                    .toString();
        }
        for (Item item : page) {
            text.append('\n').append(line(game, facts, item));
        }
        return text.toString();
    }

    private static String intro(Game game, Header header, Category category, List<Item> all) {
        String intro = "**" + category.label(Lang.of(game)) + "**";
        if (category == Category.PLANETS) {
            return intro + SEPARATOR + planetTotals(game, all);
        }
        if (category == Category.UNITS) {
            return intro
                    + SEPARATOR
                    + Msg.of("fow.summary.supply")
                            .with("tokens", header.tokensInReinforcements())
                            .with("space", fleet(header.space()))
                            .with("ground", fleet(header.ground()))
                            .build(game);
        }
        long spent = all.stream().filter(Item::isSpent).count();
        return spent == 0
                ? intro
                : intro
                        + SEPARATOR
                        + Msg.of("fow.summary.spent").with("count", spent).build(game);
    }

    private static Msg fleet(PlayerAreaFacts.FleetStats stats) {
        return Msg.of("fow.summary.fleet")
                .with("resources", decimal(stats.resources()))
                .with("hits", stats.hitPoints())
                .with("expected", decimal(stats.expectedHits()));
    }

    static String extras(List<Extra> extras) {
        return extras(null, extras);
    }

    static String extras(Game game, List<Extra> extras) {
        StringBuilder text = new StringBuilder("**" + Category.EXTRAS.label(Lang.of(game)) + "**");
        if (extras.isEmpty()) {
            return text.append("\n-# ")
                    .append(Msg.of("fow.summary.empty").build(game))
                    .toString();
        }
        for (Extra extra : extras) {
            text.append("\n**")
                    .append(extra.caption())
                    .append(":** ")
                    .append(extra.parts().stream()
                            .map(PlayerAreaText::extraPart)
                            .collect(Collectors.joining(SEPARATOR)));
        }
        return StringUtils.abbreviate(text.toString(), EXTRAS_MAX_CHARACTERS);
    }

    private static String extraPart(Part part) {
        List<String> pieces = new ArrayList<>();
        if (!part.label().isEmpty()) {
            pieces.add(part.label());
        }
        String icons = part.icons().stream().map(PlayerAreaText::extraIcon).collect(Collectors.joining());
        if (!icons.isEmpty()) {
            pieces.add(icons);
        }
        if (!part.value().isEmpty()) {
            pieces.add(part.dim() ? "*" + part.value() + "*" : "**" + part.value() + "**");
        }
        return String.join(" ", pieces);
    }

    private static String extraIcon(Icon icon) {
        return switch (icon) {
            case ColorToken token -> ColorEmojis.getColorEmoji(token.color()).toString();
            case CapturedUnit unit ->
                unit.key().unitType().getUnitTypeEmoji().toString()
                        + ColorEmojis.getColorEmoji(unit.key().getColor());
            case Token token -> token.emoji().toString();
        };
    }

    static String decimal(float value) {
        return value == Math.floor(value) ? String.valueOf((int) value) : String.format(Locale.ROOT, "%.1f", value);
    }

    private static String planetTotals(Game game, List<Item> planets) {
        int readyResources = planets.stream()
                .filter(planet -> !planet.isSpent())
                .mapToInt(Item::resources)
                .sum();
        int readyInfluence = planets.stream()
                .filter(planet -> !planet.isSpent())
                .mapToInt(Item::influence)
                .sum();
        int resources = planets.stream().mapToInt(Item::resources).sum();
        int influence = planets.stream().mapToInt(Item::influence).sum();
        return Msg.of("fow.summary.ready")
                .with("resources", MiscEmojis.resources + " " + readyResources + "/" + resources)
                .with("influence", MiscEmojis.influence + " " + readyInfluence + "/" + influence)
                .build(game);
    }

    static String line(Game game, Item item) {
        return line(game, PlanetDetails.NONE, item);
    }

    static String line(Game game, PlayerAreaFacts facts, Item item) {
        return line(game, facts.planet(item.id()), item);
    }

    private static String line(Game game, PlanetDetails details, Item item) {
        String text = icon(item) + " " + name(game, item);
        if (item.kind() == PlayerAreaFacts.Kind.PLANET) {
            text += " " + MiscEmojis.getResourceEmoji(item.resources()) + MiscEmojis.getInfluenceEmoji(item.influence())
                    + techSkips(game, item.id()) + planetNotes(game, details);
        }
        if ((item.kind() == PlayerAreaFacts.Kind.LEADER || item.kind() == PlayerAreaFacts.Kind.BREAKTHROUGH)
                && item.amount() > 0) {
            text += " · " + item.amount() + " " + MiscEmojis.tg;
        }
        if (item.kind() == PlayerAreaFacts.Kind.TECH && item.amount() > 0) {
            text += " · " + item.amount();
        }
        if (item.state() == State.LOCKED) {
            text = "🔒 " + text;
        }
        return item.isSpent() ? "-# " + text : text;
    }

    private static String planetNotes(Game game, PlanetDetails details) {
        List<String> notes = new ArrayList<>(details.markers().stream()
                .sorted()
                .map(marker -> markerLabel(game, marker))
                .toList());
        if (details.commodities() > 0) {
            notes.add(Msg.of("fow.area.commodities")
                    .with("count", details.commodities())
                    .build(game));
        }
        if (details.harvest() > 0) {
            notes.add(details.harvest() + " harvest");
        }
        return notes.isEmpty() ? "" : " · " + String.join(", ", notes);
    }

    private static String markerLabel(Game game, Marker marker) {
        return Msg.of("fow.area.planetMarker")
                .with("marker", marker.name())
                .with("label", marker.label())
                .build(game);
    }

    private static String techSkips(Game game, String planetId) {
        Planet planet = game.getPlanetsInfo().get(planetId);
        List<String> specialties;
        if (planet != null) {
            specialties = planet.getTechSpeciality();
        } else {
            PlanetModel model = Mapper.getPlanet(planetId);
            specialties = model == null || model.getTechSpecialties() == null
                    ? List.of()
                    : model.getTechSpecialties().stream().map(Object::toString).toList();
        }
        return specialties.stream()
                .map(TechSpecialtyModel::getTechSpecialtyFromString)
                .filter(Objects::nonNull)
                .distinct()
                .map(TechSpecialtyModel.TechSpecialty::getEmoji)
                .collect(Collectors.joining());
    }

    public static String itemName(Game game, Item item) {
        var lang = Lang.of(game);
        if (lang.isEnglish()) return item.name();
        ModelType type = switch (item.kind()) {
            case TECH, FACTION_TECH_NOT_RESEARCHED -> ModelType.TECHNOLOGY;
            case BREAKTHROUGH -> ModelType.BREAKTHROUGH;
            case SECRET -> ModelType.SECRET_OBJECTIVE;
            case PLANET -> ModelType.PLANET;
            case LEADER -> ModelType.LEADER;
            case RELIC -> ModelType.RELIC;
            case UNIT -> ModelType.UNIT;
            case ABILITY -> ModelType.ABILITY;
            case PROMISSORY, OWN_PROMISSORY -> PlayerAreaFacts.isAlliance(item.id()) ? null : ModelType.PROMISSORY_NOTE;
            case BORROWED_COMMANDER -> null;
        };
        return type == null ? item.name() : Mapper.getLocalizedText().field(type, item.id(), "name", item.name(), lang);
    }

    private static String name(Game game, Item item) {
        String name = itemName(game, item);
        return switch (item.kind()) {
            case UNIT -> name + " **" + item.amount() + "**";
            case SECRET ->
                item.isSpent()
                        ? Msg.of("fow.area.heldSecret").with("name", name).build(game)
                        : "(" + item.amount() + ") " + name;
            case OWN_PROMISSORY -> Msg.of("fow.area.ownNote").with("name", name).build(game);
            case FACTION_TECH_NOT_RESEARCHED ->
                Msg.of("fow.area.unresearched").with("name", name).build(game);
            case TECH ->
                item.state() == State.PURGED
                        ? Msg.of("fow.area.purged").with("name", name).build(game)
                        : name;
            default ->
                item.state() == State.ACTIVE
                        ? Msg.of("fow.area.active").with("name", name).build(game)
                        : name;
        };
    }

    private static String icon(Item item) {
        TI4Emoji emoji = emojiFor(item);
        if (emoji != null) {
            return emoji.toString();
        }
        return item.kind() == PlayerAreaFacts.Kind.ABILITY ? "•" : "";
    }

    @Nullable
    static Emoji emojiOf(Item item) {
        TI4Emoji emoji = emojiFor(item);
        return emoji == null ? null : emoji.asEmoji();
    }

    @Nullable
    private static TI4Emoji emojiFor(Item item) {
        return switch (item.kind()) {
            case TECH, FACTION_TECH_NOT_RESEARCHED -> {
                TechnologyModel model = Mapper.getTech(item.id());
                yield model == null ? null : model.getSingleTechEmoji();
            }
            case PLANET -> planetTypeEmoji(item.id());
            case LEADER -> {
                LeaderModel model = Mapper.getLeader(item.id());
                yield model == null ? null : LeaderEmojis.getLeaderTypeEmoji(model.getType());
            }
            case BORROWED_COMMANDER -> LeaderEmojis.getLeaderTypeEmoji(Constants.COMMANDER);
            case RELIC -> ExploreEmojis.Relic;
            case PROMISSORY, OWN_PROMISSORY -> CardEmojis.PN;
            case UNIT -> {
                UnitModel model = Mapper.getUnit(item.id());
                yield model == null ? null : model.getUnitEmoji();
            }
            case ABILITY -> null;
            case SECRET -> CardEmojis.SecretObjective;
            case BREAKTHROUGH -> TechEmojis.SynergyAll;
        };
    }

    @Nullable
    private static TI4Emoji planetTypeEmoji(String planetId) {
        PlanetModel model = Mapper.getPlanet(planetId);
        if (model == null) {
            return null;
        }
        if (model.isLegendary()) {
            return MiscEmojis.LegendaryPlanet;
        }
        if (model.getPlanetType() == null) {
            return null;
        }
        return switch (model.getPlanetType()) {
            case HAZARDOUS -> ExploreEmojis.Hazardous;
            case INDUSTRIAL -> ExploreEmojis.Industrial;
            case CULTURAL -> ExploreEmojis.Cultural;
            default -> null;
        };
    }

    @Nullable
    static Emoji categoryEmoji(Player seat, Category category) {
        return switch (category) {
            case TECH -> TechEmojis.SynergyAll.asEmoji();
            case PLANETS -> MiscEmojis.ResInf.asEmoji();
            case LEADERS -> LeaderEmojis.Agent.asEmoji();
            case CARDS -> ExploreEmojis.Relic.asEmoji();
            case SECRETS -> CardEmojis.SecretObjective.asEmoji();
            case UNITS -> UnitEmojis.carrier.asEmoji();
            case ABILITIES -> seatEmoji(seat);
            case EXTRAS -> MiscEmojis.tg.asEmoji();
        };
    }

    @Nullable
    static Emoji seatEmoji(Player seat) {
        String formatted = seat.getFactionEmoji();
        if (formatted == null || formatted.isBlank()) {
            return null;
        }
        try {
            return Emoji.fromFormatted(formatted);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Nullable
    static String stateLabel(Item item) {
        return stateLabel(null, item);
    }

    @Nullable
    static String stateLabel(Game game, Item item) {
        if (item.kind() == PlayerAreaFacts.Kind.UNIT) {
            return Msg.of("fow.area.remaining").with("count", item.amount()).build(game);
        }
        if (item.kind() == PlayerAreaFacts.Kind.SECRET) {
            return item.isSpent()
                    ? Msg.of("fow.state.held").build(game)
                    : Msg.of("fow.state.scored").build(game);
        }
        if (item.kind() == PlayerAreaFacts.Kind.FACTION_TECH_NOT_RESEARCHED) {
            return Msg.of("fow.state.lockedTech").build(game);
        }
        return switch (item.state()) {
            case READY -> null;
            case ACTIVE -> Msg.of("fow.state.active").build(game);
            case EXHAUSTED -> Msg.of("common.cardState.exhausted").build(game);
            case LOCKED -> Msg.of("fow.state.locked").build(game);
            case PURGED -> Msg.of("fow.state.purged").build(game);
        };
    }

    @Nullable
    private static MessageEmbed allianceCommanderEmbed(Game game, String noteId) {
        Player owner = game.getPNOwner(noteId);
        return owner == null
                ? null
                : owner.getLeader(Constants.COMMANDER)
                        .map(commander -> commander.getLeaderEmbed(game))
                        .orElse(null);
    }

    static List<MessageEmbed> embeds(Game game, Player seat, Item item) {
        return embeds(game, seat, seat, item, SupportedLanguage.EN);
    }

    static List<MessageEmbed> embeds(
            Game game, Player seat, @Nullable Player viewer, Item item, SupportedLanguage language) {
        ComponentCards.View view = ComponentCards.View.inGame(game, seat, viewer, language);
        return switch (item.kind()) {
            case TECH, FACTION_TECH_NOT_RESEARCHED -> ComponentCards.techs(List.of(item.id()), view);
            case PLANET ->
                single(Mapper.getPlanet(item.id()), planet -> planet.getRepresentationEmbed(false, language));
            case LEADER ->
                ComponentCards.leaders(
                        seat.getLeaders().stream()
                                .filter(leader -> leader.getId().equals(item.id()))
                                .limit(1)
                                .toList(),
                        view);
            case BORROWED_COMMANDER ->
                ComponentCards.leaders(
                        game.getPlayers().values().stream()
                                .flatMap(owner -> owner.getLeaders().stream())
                                .filter(leader -> leader.getId().equals(item.id()))
                                .limit(1)
                                .toList(),
                        view);
            case RELIC -> single(Mapper.getRelic(item.id()), relic -> relic.getRepresentationEmbed(language));
            case PROMISSORY, OWN_PROMISSORY ->
                item.kind() == Kind.PROMISSORY && PlayerAreaFacts.isAlliance(item.id())
                        ? single(allianceCommanderEmbed(game, item.id()), embed -> embed)
                        : ComponentCards.promissoryNotes(List.of(item.id()), view);
            case UNIT -> ComponentCards.unitIds(List.of(item.id()), view);
            case ABILITY -> ComponentCards.abilities(List.of(item.id()), view);
            case SECRET ->
                single(Mapper.getSecretObjective(item.id()), secret -> secret.getRepresentationEmbed(language));
            case BREAKTHROUGH -> {
                BreakthroughModel model = seat.getBreakthroughModel(item.id());
                yield model == null ? List.of() : ComponentCards.breakthroughs(List.of(model), view);
            }
        };
    }

    private static <T> List<MessageEmbed> single(@Nullable T model, Function<T, MessageEmbed> toEmbed) {
        return model == null ? List.of() : List.of(toEmbed.apply(model));
    }
}
