package ti4.service.playerarea;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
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
import ti4.i18n.SupportedLanguage;
import ti4.model.AbilityModel;
import ti4.model.BreakthroughModel;
import ti4.model.ColorModel;
import ti4.model.ExploreModel;
import ti4.model.FactionModel;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.PromissoryNoteModel;
import ti4.model.RelicModel;
import ti4.model.SecretObjectiveModel;
import ti4.model.StrategyCardModel;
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
import ti4.service.franken.FrankenAlternateTextService;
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
class PlayerAreaText {

    private static final String SEPARATOR = " · ";
    private static final int EXTRAS_MAX_CHARACTERS = 3800;

    static String seatLabel(Player seat) {
        return seat.getFactionEmoji() + " " + factionName(seat) + SEPARATOR
                + ColorEmojis.getColorEmojiWithName(seat.getColor());
    }

    static String seatName(Player seat) {
        ColorModel color = Mapper.getColor(seat.getColor());
        return factionName(seat) + " (" + (color == null ? seat.getColor() : color.getName()) + ")";
    }

    private static String factionName(Player seat) {
        FactionModel faction = seat.getFactionModel();
        return faction == null ? seat.getFaction() : faction.getShortName();
    }

    static String summary(Game game, Header header) {
        StringBuilder scoring = new StringBuilder("**" + header.victoryPoints() + "/" + header.victoryGoal() + " VP**");
        for (int strategyCard : header.strategyCards()) {
            scoring.append(SEPARATOR)
                    .append(CardEmojis.getSCFrontFromInteger(strategyCard))
                    .append(' ')
                    .append(game.getStrategyCardModelByInitiative(strategyCard)
                            .map(StrategyCardModel::getName)
                            .orElse("Strategy card " + strategyCard));
        }
        if (header.active()) scoring.append(SEPARATOR).append("**Active**");
        if (header.passed()) scoring.append(SEPARATOR).append("Passed");
        if (header.speaker())
            scoring.append(SEPARATOR).append(MiscEmojis.SpeakerToken).append(" Speaker");
        if (!header.needsToFollow().isEmpty()) {
            scoring.append(SEPARATOR).append("Needs to follow ").append(numbers(header.needsToFollow()));
        }

        StringBuilder tokens = new StringBuilder(
                "Command tokens **" + header.tactics() + "/" + header.fleet() + "/" + header.strategy() + "**");
        if (header.extraFleetSupply() > 0) {
            tokens.append(" (+").append(header.extraFleetSupply()).append(" fleet supply)");
        }
        tokens.append(SEPARATOR)
                .append(header.tokensInReinforcements())
                .append(" in reinforcements")
                .append(SEPARATOR)
                .append(MiscEmojis.getTGorNomadCoinEmoji(game))
                .append(" **")
                .append(header.tradeGoods())
                .append("** trade goods")
                .append(SEPARATOR)
                .append(MiscEmojis.comm)
                .append(" **")
                .append(header.commodities())
                .append("/")
                .append(header.commodityLimit())
                .append("** commodities");

        StringBuilder hand = new StringBuilder()
                .append(CardEmojis.SecretObjective)
                .append(" **")
                .append(header.secrets())
                .append("** secrets")
                .append(SEPARATOR)
                .append(CardEmojis.getACEmoji(game))
                .append(" **")
                .append(header.actionCards())
                .append("** actions");
        if (header.promissories() != Header.NOT_SHOWN) {
            hand.append(SEPARATOR)
                    .append(CardEmojis.PN)
                    .append(" **")
                    .append(header.promissories())
                    .append("** promissories");
        }
        if (header.hydromorphicCards() != Header.NOT_SHOWN) {
            hand.append(SEPARATOR)
                    .append(CardEmojis.HydromorphicCard)
                    .append(" **")
                    .append(header.hydromorphicCards())
                    .append("** hydromorphic");
        }
        if (!header.fragments().isEmpty()) {
            hand.append(SEPARATOR).append(fragments(header.fragments())).append(" fragments");
        }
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
        StringBuilder text = new StringBuilder(intro(facts.header(), category, all));
        if (page.isEmpty()) {
            return text.append("\n-# Nothing here yet.").toString();
        }
        for (Item item : page) {
            text.append('\n').append(line(game, facts, item));
        }
        return text.toString();
    }

    private static String intro(Header header, Category category, List<Item> all) {
        String intro = "**" + category.label() + "**";
        if (category == Category.PLANETS) {
            return intro + SEPARATOR + planetTotals(all);
        }
        if (category == Category.UNITS) {
            return intro + SEPARATOR + "left in supply" + SEPARATOR + header.tokensInReinforcements()
                    + " command tokens in reinforcements\n-# Space " + fleet(header.space()) + "\n-# Ground "
                    + fleet(header.ground());
        }
        long spent = all.stream().filter(Item::isSpent).count();
        return spent == 0 ? intro : intro + SEPARATOR + spent + " exhausted or locked";
    }

    private static String fleet(PlayerAreaFacts.FleetStats stats) {
        return decimal(stats.resources()) + " resources · " + stats.hitPoints() + " hit points · "
                + decimal(stats.expectedHits()) + " expected hits";
    }

    static String extras(List<Extra> extras) {
        StringBuilder text = new StringBuilder("**" + Category.EXTRAS.label() + "**");
        if (extras.isEmpty()) {
            return text.append("\n-# Nothing here yet.").toString();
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

    private static String planetTotals(List<Item> planets) {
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
        return MiscEmojis.resources + " " + readyResources + "/" + resources + "  " + MiscEmojis.influence + " "
                + readyInfluence + "/" + influence + " ready";
    }

    static String line(Game game, Item item) {
        return line(game, PlanetDetails.NONE, item);
    }

    static String line(Game game, PlayerAreaFacts facts, Item item) {
        return line(game, facts.planet(item.id()), item);
    }

    private static String line(Game game, PlanetDetails details, Item item) {
        String text = icon(item) + " " + name(item);
        if (item.kind() == PlayerAreaFacts.Kind.PLANET) {
            text += " " + MiscEmojis.getResourceEmoji(item.resources()) + MiscEmojis.getInfluenceEmoji(item.influence())
                    + techSkips(game, item.id()) + planetNotes(details);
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

    private static String planetNotes(PlanetDetails details) {
        List<String> notes = new ArrayList<>(
                details.markers().stream().sorted().map(Marker::label).toList());
        if (details.commodities() > 0) {
            notes.add(details.commodities() + " commodities on planet");
        }
        if (details.harvest() > 0) {
            notes.add(details.harvest() + " harvest");
        }
        return notes.isEmpty() ? "" : " · " + String.join(", ", notes);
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

    private static String name(Item item) {
        return switch (item.kind()) {
            case UNIT -> item.name() + " **" + item.amount() + "**";
            case SECRET -> item.isSpent() ? item.name() + " (not scored)" : "(" + item.amount() + ") " + item.name();
            case OWN_PROMISSORY -> item.name() + " (own note)";
            case FACTION_TECH_NOT_RESEARCHED -> item.name() + " (not researched)";
            case TECH -> item.state() == State.PURGED ? "~~" + item.name() + "~~ (purged)" : item.name();
            default -> item.state() == State.ACTIVE ? "**" + item.name() + "** (active)" : item.name();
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
        if (item.kind() == PlayerAreaFacts.Kind.UNIT) {
            return item.amount() + " left in supply";
        }
        if (item.kind() == PlayerAreaFacts.Kind.SECRET) {
            return item.isSpent() ? "Held, not scored (Search Warrant)" : "Scored";
        }
        if (item.kind() == PlayerAreaFacts.Kind.FACTION_TECH_NOT_RESEARCHED) {
            return "Not researched";
        }
        return switch (item.state()) {
            case READY -> null;
            case ACTIVE -> "Active";
            case EXHAUSTED -> "Exhausted";
            case LOCKED -> "Locked";
            case PURGED -> "Purged";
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

    @Nullable
    static MessageEmbed embed(Game game, Player seat, Item item) {
        return embed(game, seat, item, SupportedLanguage.EN);
    }

    @Nullable
    static MessageEmbed embed(Game game, Player seat, Item item, SupportedLanguage language) {
        return switch (item.kind()) {
            case TECH, FACTION_TECH_NOT_RESEARCHED -> {
                TechnologyModel model = Mapper.getTech(item.id());
                yield model == null ? null : FrankenAlternateTextService.getTechnologyEmbed(game, model, false, true);
            }
            case PLANET -> {
                PlanetModel model = Mapper.getPlanet(item.id());
                yield model == null ? null : model.getRepresentationEmbed();
            }
            case LEADER ->
                seat.getLeaders().stream()
                        .filter(leader -> leader.getId().equals(item.id()))
                        .findFirst()
                        .map(leader -> leader.getLeaderEmbed(game))
                        .orElse(null);
            case BORROWED_COMMANDER ->
                game.getPlayers().values().stream()
                        .flatMap(owner -> owner.getLeaders().stream())
                        .filter(leader -> leader.getId().equals(item.id()))
                        .findFirst()
                        .map(leader -> leader.getLeaderEmbed(game))
                        .orElse(null);
            case RELIC -> {
                RelicModel model = Mapper.getRelic(item.id());
                yield model == null ? null : model.getRepresentationEmbed();
            }
            case PROMISSORY, OWN_PROMISSORY -> {
                if (item.kind() == Kind.PROMISSORY && PlayerAreaFacts.isAlliance(item.id())) {
                    yield allianceCommanderEmbed(game, item.id());
                }
                PromissoryNoteModel model = Mapper.getPromissoryNote(item.id());
                yield model == null
                        ? null
                        : FrankenAlternateTextService.getPromissoryNoteEmbed(game, model, false, false, false);
            }
            case UNIT -> {
                UnitModel model = Mapper.getUnit(item.id());
                yield model == null ? null : FrankenAlternateTextService.getUnitEmbed(game, model, false);
            }
            case ABILITY -> {
                AbilityModel model = Mapper.getAbility(item.id());
                yield model == null ? null : FrankenAlternateTextService.getAbilityEmbed(game, model);
            }
            case SECRET -> {
                SecretObjectiveModel model = Mapper.getSecretObjective(item.id());
                yield model == null ? null : model.getRepresentationEmbed();
            }
            case BREAKTHROUGH -> {
                BreakthroughModel model = seat.getBreakthroughModel(item.id());
                yield model == null
                        ? null
                        : FrankenAlternateTextService.getBreakthroughEmbed(game, model, false, language);
            }
        };
    }
}
