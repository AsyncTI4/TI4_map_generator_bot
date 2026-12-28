package ti4.service.info;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.apache.commons.lang3.StringUtils;
import ti4.draft.DraftCategory;
import ti4.draft.DraftItem;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.model.AbilityModel;
import ti4.model.BreakthroughModel;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;
import ti4.service.franken.FrankenAlternateTextService;
import ti4.service.unit.UnitModelValueInjectionService;

@UtilityClass
public class ComponentCards {

    private static final int EMBED_DESCRIPTION_LIMIT = 4096;
    private static final DraftCategory[] UNIT_ANCHORS = {
        DraftCategory.UNIT, DraftCategory.MECH, DraftCategory.FLAGSHIP, DraftCategory.MONUMENT
    };
    private static final DraftCategory[] LEADER_ANCHORS = {
        DraftCategory.AGENT, DraftCategory.COMMANDER, DraftCategory.HERO
    };

    public record View(
            @Nullable Game game,
            @Nullable Player player,
            @Nullable Player viewer,
            SupportedLanguage language,
            boolean includeID) {

        public View(@Nullable Game game, @Nullable Player player, SupportedLanguage language, boolean includeID) {
            this(game, player, player, language, includeID);
        }

        public static View search(SupportedLanguage language) {
            return new View(null, null, null, language, true);
        }

        public static View inGame(
                Game game, @Nullable Player player, @Nullable Player viewer, SupportedLanguage language) {
            return new View(game, player, viewer, language, false);
        }

        public static View cardsInfo(Player player) {
            return new View(player.getGame(), player, player, Lang.of(player), false);
        }

        public View withIncludeID(boolean includeID) {
            return new View(game, player, viewer, language, includeID);
        }
    }

    public static List<MessageEmbed> abilities(Collection<String> ids, View view) {
        Cards cards = new Cards(view);
        ids.stream()
                .map(Mapper::getAbility)
                .filter(Objects::nonNull)
                .forEach(model ->
                        cards.add(model.getAlias(), () -> List.of(abilityCard(model, view)), DraftCategory.ABILITY));
        return cards.embeds;
    }

    public static List<MessageEmbed> techs(Collection<String> ids, View view) {
        Cards cards = new Cards(view);
        ids.stream()
                .map(Mapper::getTech)
                .filter(Objects::nonNull)
                .forEach(
                        model -> cards.add(model.getAlias(), () -> List.of(techCard(model, view)), DraftCategory.TECH));
        return cards.embeds;
    }

    public static List<MessageEmbed> units(Collection<UnitModel> units, View view) {
        Cards cards = new Cards(view);
        units.stream().filter(Objects::nonNull).forEach(cards::addUnit);
        return cards.embeds;
    }

    public static List<MessageEmbed> unitIds(Collection<String> ids, View view) {
        return units(ids.stream().map(Mapper::getUnit).toList(), view);
    }

    public static List<MessageEmbed> leaders(Collection<Leader> leaders, View view) {
        Cards cards = new Cards(view);
        leaders.stream()
                .filter(Objects::nonNull)
                .forEach(leader -> cards.add(
                        leader.getId(),
                        () -> Optional.ofNullable(leader.getLeaderEmbed(view.game(), view.language())).stream()
                                .toList(),
                        LEADER_ANCHORS));
        return cards.embeds;
    }

    public static List<MessageEmbed> leaderModels(Collection<LeaderModel> leaders, View view) {
        Cards cards = new Cards(view);
        leaders.stream()
                .filter(Objects::nonNull)
                .forEach(model -> cards.add(model.getId(), () -> List.of(leaderCard(model, view)), LEADER_ANCHORS));
        return cards.embeds;
    }

    public static List<MessageEmbed> promissoryNotes(Collection<String> ids, View view) {
        Cards cards = new Cards(view);
        ids.stream()
                .map(Mapper::getPromissoryNote)
                .filter(Objects::nonNull)
                .forEach(model ->
                        cards.add(model.getAlias(), () -> List.of(promissoryNoteCard(model, view)), DraftCategory.PN));
        return cards.embeds;
    }

    public static List<MessageEmbed> breakthroughs(Collection<BreakthroughModel> breakthroughs, View view) {
        Cards cards = new Cards(view);
        for (BreakthroughModel breakthrough : breakthroughs) {
            if (breakthrough == null) continue;
            List<BreakthroughModel> sides = new ArrayList<>(List.of(breakthrough));
            sides.addAll(otherSides(breakthrough));
            sides.forEach(side -> cards.add(
                    side.getAlias(),
                    () -> List.of(breakthroughCard(side, view)),
                    () -> side.getLinkedUnit().ifPresent(cards::addUnit),
                    DraftCategory.BREAKTHROUGH));
        }
        return cards.embeds;
    }

    public static List<BreakthroughModel> otherSides(BreakthroughModel breakthrough) {
        if (breakthrough.getFaction().isEmpty()) return List.of();
        return Mapper.getBreakthroughs().values().stream()
                .filter(bt -> !bt.getAlias().equals(breakthrough.getAlias()))
                .filter(bt -> bt.getFaction().equals(breakthrough.getFaction()))
                .filter(bt -> bt.getSource() == breakthrough.getSource())
                .sorted(Comparator.comparing(BreakthroughModel::getName).thenComparing(BreakthroughModel::getAlias))
                .toList();
    }

    private static final class Cards {
        private final View view;
        private final Map<String, List<ExtraCards>> extrasByAnchor;
        private final Set<String> shownAnchors = new HashSet<>();
        private final List<MessageEmbed> embeds = new ArrayList<>();

        private Cards(View view) {
            this.view = view;
            this.extrasByAnchor = FactionComponentsService.allExtrasByAnchor();
        }

        private void addUnit(UnitModel unit) {
            add(unit.getId(), () -> List.of(unitCard(unit, view)), UNIT_ANCHORS);
        }

        private void add(String id, Supplier<List<MessageEmbed>> card, DraftCategory... anchorCategories) {
            add(id, card, () -> {}, anchorCategories);
        }

        private void add(
                String id, Supplier<List<MessageEmbed>> card, Runnable linkedCards, DraftCategory... anchorCategories) {
            List<String> anchors = Arrays.stream(anchorCategories)
                    .map(category -> category + ":" + id)
                    .toList();
            if (anchors.stream().anyMatch(shownAnchors::contains)) return;
            shownAnchors.addAll(anchors);
            embeds.addAll(card.get());
            linkedCards.run();
            for (String anchor : anchors) {
                FactionComponentsService.forEachExtraAfter(
                        anchor,
                        extrasByAnchor,
                        this::addExtraComponent,
                        extraCard -> embeds.add(textEmbed(extraCard.getContent())));
                if (view.game() != null) {
                    embeds.addAll(FactionComponentsService.gameStateAfter(anchor, view.game(), view.viewer()));
                }
            }
        }

        private void addExtraComponent(DraftItem component) {
            if (!shownAnchors.add(component.getAlias())) return;
            embeds.add(searchEmbed(component, view.language()));
        }
    }

    private static MessageEmbed abilityCard(AbilityModel model, View view) {
        return view.game() == null
                ? model.getRepresentationEmbed(view.includeID(), view.language())
                : FrankenAlternateTextService.getAbilityEmbed(view.game(), model, view.language());
    }

    private static MessageEmbed techCard(TechnologyModel model, View view) {
        boolean includeRequirements = view.player() == null || !view.player().hasTech(model.getAlias());
        return view.game() == null
                ? model.getRepresentationEmbed(view.includeID(), includeRequirements, view.language())
                : FrankenAlternateTextService.getTechnologyEmbed(
                        view.game(), model, view.includeID(), includeRequirements, view.language());
    }

    private static MessageEmbed unitCard(UnitModel model, View view) {
        UnitModel shown = view.player() == null
                ? model
                : UnitModelValueInjectionService.injectPlayerUnitValues(view.player(), model);
        return view.game() == null
                ? shown.getRepresentationEmbed(view.includeID(), view.language())
                : FrankenAlternateTextService.getUnitEmbed(view.game(), shown, view.includeID(), view.language());
    }

    private static MessageEmbed leaderCard(LeaderModel model, View view) {
        return view.game() == null
                ? model.getRepresentationEmbed(view.includeID(), true, true, true, false, view.language())
                : FrankenAlternateTextService.getLeaderEmbed(
                        view.game(),
                        model,
                        view.includeID(),
                        true,
                        true,
                        true,
                        view.game().isTwilightsFallMode(),
                        view.language());
    }

    private static MessageEmbed promissoryNoteCard(PromissoryNoteModel model, View view) {
        return view.game() == null
                ? model.getRepresentationEmbed(false, view.includeID(), true, view.language())
                : FrankenAlternateTextService.getPromissoryNoteEmbed(
                        view.game(), model, false, view.includeID(), true, view.language());
    }

    private static MessageEmbed breakthroughCard(BreakthroughModel side, View view) {
        return view.game() == null
                ? side.getRepresentationEmbed(view.includeID(), view.language())
                : FrankenAlternateTextService.getBreakthroughEmbed(
                        view.game(), side, view.includeID(), view.language());
    }

    private static MessageEmbed searchEmbed(DraftItem component, SupportedLanguage language) {
        return modelEmbed(component.getItemCategory(), component.getItemId(), language)
                .orElseGet(() -> textEmbed(component.getPlainTextDisplays(null).stream()
                        .map(TextDisplay::getContent)
                        .collect(Collectors.joining("\n"))));
    }

    private static Optional<MessageEmbed> modelEmbed(DraftCategory category, String id, SupportedLanguage language) {
        return switch (category) {
            case ABILITY ->
                Optional.ofNullable(Mapper.getAbility(id)).map(model -> model.getRepresentationEmbed(true, language));
            case TECH ->
                Optional.ofNullable(Mapper.getTech(id))
                        .map(model -> model.getRepresentationEmbed(true, true, language));
            case BREAKTHROUGH ->
                Optional.ofNullable(Mapper.getBreakthrough(id))
                        .map(model -> model.getRepresentationEmbed(true, language));
            case UNIT, MECH, FLAGSHIP, MONUMENT ->
                Optional.ofNullable(Mapper.getUnit(id)).map(model -> model.getRepresentationEmbed(true, language));
            case AGENT, COMMANDER, HERO ->
                Optional.ofNullable(Mapper.getLeader(id))
                        .map(model -> model.getRepresentationEmbed(true, true, true, true, false, language));
            case PN ->
                Optional.ofNullable(Mapper.getPromissoryNote(id))
                        .map(model -> model.getRepresentationEmbed(false, true, true, language));
            case PLOT -> Optional.ofNullable(Mapper.getPlot(id)).map(model -> model.getRepresentationEmbed(language));
            default -> Optional.empty();
        };
    }

    private static MessageEmbed textEmbed(String text) {
        return new EmbedBuilder()
                .setDescription(StringUtils.abbreviate(text, EMBED_DESCRIPTION_LIMIT))
                .build();
    }
}
