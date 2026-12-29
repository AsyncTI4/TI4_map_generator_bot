package ti4.discord.interactions.commands.search;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.apache.commons.lang3.StringUtils;
import ti4.helpers.Constants;
import ti4.i18n.ModelType;
import ti4.i18n.SupportedLanguage;
import ti4.model.ActionCardModel;
import ti4.model.AgendaModel;
import ti4.model.AttachmentModel;
import ti4.model.EmbeddableModel;
import ti4.model.GenericCardModel;
import ti4.model.Mapper;
import ti4.model.ModelInterface;
import ti4.model.Source.ComponentSource;
import ti4.model.TileHelper;

@UtilityClass
class FindRegistry {

    private static final Map<String, FindSpec> TYPES = Stream.of(
                    localizedSpec(
                            Constants.SEARCH_ABILITIES,
                            ModelType.ABILITY,
                            "Abilities",
                            () -> Mapper.getAbilities().values(),
                            (model, language) -> model.getRepresentationEmbed(false, language),
                            (model, language) -> model.getRepresentationEmbed(true, language)),
                    localizedSpec(
                            Constants.SEARCH_ACTION_CARDS,
                            ModelType.ACTION_CARD,
                            "Action Cards",
                            () -> Mapper.getActionCards().values(),
                            FindRegistry::actionCardSearchText,
                            (model, language) -> model.getRepresentationEmbed(true, true, null, language),
                            (model, language) -> model.getRepresentationEmbed(true, true, null, language)),
                    localizedSpec(
                            Constants.SEARCH_AGENDAS,
                            ModelType.AGENDA,
                            "Agendas",
                            () -> Mapper.getAgendas().values(),
                            FindRegistry::agendaSearchText,
                            (model, language) -> model.getRepresentationEmbed(true, language),
                            (model, language) -> model.getRepresentationEmbed(true, language)),
                    localizedSpec(
                            Constants.SEARCH_ATTACHMENTS,
                            ModelType.ATTACHMENT,
                            "Attachments",
                            () -> Mapper.getAttachments().values(),
                            AttachmentModel::getRepresentationEmbed,
                            AttachmentModel::getRepresentationEmbed),
                    localizedSpec(
                            Constants.SEARCH_BREAKTHROUGHS,
                            ModelType.BREAKTHROUGH,
                            "Breakthroughs",
                            () -> Mapper.getBreakthroughs().values(),
                            (model, language) -> model.getRepresentationEmbed(true, language),
                            (model, language) -> model.getRepresentationEmbed(true, language)),
                    spec(
                            Constants.SEARCH_DECKS,
                            "Decks",
                            () -> Mapper.getDecks().values(),
                            EmbeddableModel::getRepresentationEmbed,
                            EmbeddableModel::getRepresentationEmbed),
                    spec(
                            Constants.SEARCH_EVENTS,
                            "Events",
                            () -> Mapper.getEvents().values(),
                            EmbeddableModel::getRepresentationEmbed,
                            EmbeddableModel::getRepresentationEmbed),
                    localizedSpec(
                            Constants.SEARCH_EXPLORES,
                            ModelType.EXPLORE,
                            "Explores",
                            () -> Mapper.getExplores().values(),
                            (model, language) -> model.getRepresentationEmbed(true, true, language),
                            (model, language) -> model.getRepresentationEmbed(true, true, language)),
                    localizedSpec(
                            Constants.SEARCH_FACTIONS,
                            ModelType.FACTION,
                            "Factions",
                            Mapper::getFactionsValues,
                            (model, language) -> model.getRepresentationEmbed(true, false, language),
                            (model, language) -> model.getRepresentationEmbed(true, false, language)),
                    localizedSpec(
                            Constants.SEARCH_GALACTIC_EVENTS,
                            ModelType.GALACTIC_EVENT,
                            "Galactic Events",
                            () -> Mapper.getGalacticEvents().values(),
                            (model, language) -> model.getRepresentationEmbed(true, language),
                            (model, language) -> model.getRepresentationEmbed(true, language)),
                    localizedSpec(
                            Constants.SEARCH_LEADERS,
                            ModelType.LEADER,
                            "Leaders",
                            () -> Mapper.getLeaders().values(),
                            (model, language) -> model.getRepresentationEmbed(true, true, true, true, false, language),
                            (model, language) -> model.getRepresentationEmbed(true, true, true, true, false, language)),
                    localizedSpec(
                            Constants.SEARCH_GENOMES,
                            ModelType.LEADER,
                            "Genomes",
                            () -> Mapper.getDeck(Constants.TF_GENOME).getNewDeck().stream()
                                    .map(Mapper::getLeader)
                                    .toList(),
                            (model, language) -> model.getRepresentationEmbed(true, true, false, true, true, language),
                            (model, language) -> model.getRepresentationEmbed(true, true, false, true, true, language)),
                    localizedSpec(
                            Constants.SEARCH_PARADIGMS,
                            ModelType.LEADER,
                            "Paradigms",
                            () -> Mapper.getDeck(Constants.TF_PARADIGM).getNewDeck().stream()
                                    .map(Mapper::getLeader)
                                    .toList(),
                            (model, language) -> model.getRepresentationEmbed(true, true, false, true, true, language),
                            (model, language) -> model.getRepresentationEmbed(true, true, false, true, true, language)),
                    localizedSpec(
                            Constants.SEARCH_PLANETS,
                            ModelType.PLANET,
                            "Planets",
                            TileHelper::getAllPlanetModels,
                            (model, language) -> model.getRepresentationEmbed(false, language),
                            (model, language) -> model.getRepresentationEmbed(true, language)),
                    localizedSpec(
                            Constants.SEARCH_PLOTS,
                            ModelType.GENERIC_CARD,
                            "Plots",
                            () -> Mapper.getPlots().values(),
                            GenericCardModel::getRepresentationEmbed,
                            GenericCardModel::getRepresentationEmbed),
                    localizedSpec(
                            Constants.SEARCH_PROMISSORY_NOTES,
                            ModelType.PROMISSORY_NOTE,
                            "Promissory Notes",
                            () -> Mapper.getPromissoryNotes().values(),
                            (model, language) -> model.getRepresentationEmbed(false, true, true, language),
                            (model, language) -> model.getRepresentationEmbed(false, true, true, language)),
                    localizedSpec(
                            Constants.SEARCH_PUBLIC_OBJECTIVES,
                            ModelType.PUBLIC_OBJECTIVE,
                            "Public Objectives",
                            () -> Mapper.getPublicObjectives().values(),
                            (model, language) -> model.getRepresentationEmbed(true, language),
                            (model, language) -> model.getRepresentationEmbed(true, language)),
                    localizedSpec(
                            Constants.SEARCH_RELICS,
                            ModelType.RELIC,
                            "Relics",
                            () -> Mapper.getRelics().values(),
                            (model, language) -> model.getRepresentationEmbed(true, true, language),
                            (model, language) -> model.getRepresentationEmbed(true, true, language)),
                    localizedSpec(
                            Constants.SEARCH_RULES,
                            ModelType.RULE,
                            "Rules",
                            () -> Mapper.getRules().values(),
                            (model, language) -> model.getRepresentationEmbed(language),
                            (model, language) -> model.getRepresentationEmbed(language)),
                    localizedSpec(
                            Constants.SEARCH_SECRET_OBJECTIVES,
                            ModelType.SECRET_OBJECTIVE,
                            "Secret Objectives",
                            () -> Mapper.getSecretObjectives().values(),
                            (model, language) -> model.getRepresentationEmbed(true, language),
                            (model, language) -> model.getRepresentationEmbed(true, language)),
                    localizedSpec(
                            Constants.SEARCH_STRATEGY_CARDS,
                            ModelType.STRATEGY_CARD,
                            "Strategy Cards",
                            () -> Mapper.getStrategyCards().values(),
                            (model, language) -> model.getRepresentationEmbed(true, language),
                            (model, language) -> model.getRepresentationEmbed(true, language)),
                    localizedSpec(
                            Constants.SEARCH_TECHS,
                            ModelType.TECHNOLOGY,
                            "Techs",
                            () -> Mapper.getTechs().values(),
                            (model, language) -> model.getRepresentationEmbed(true, true, language),
                            (model, language) -> model.getRepresentationEmbed(true, true, language)),
                    localizedSpec(
                            Constants.SEARCH_TILES,
                            ModelType.SYSTEM,
                            "Tiles",
                            TileHelper::getAllTileModels,
                            (model, language) -> model.getRepresentationEmbed(false, language),
                            (model, language) -> model.getRepresentationEmbed(false, language)),
                    spec(
                            Constants.SEARCH_TOKENS,
                            "Tokens",
                            () -> Mapper.getTokens().values(),
                            EmbeddableModel::getRepresentationEmbed,
                            EmbeddableModel::getRepresentationEmbed),
                    localizedSpec(
                            Constants.SEARCH_UNITS,
                            ModelType.UNIT,
                            "Units",
                            () -> Mapper.getUnits().values(),
                            (model, language) -> model.getRepresentationEmbed(false, language),
                            (model, language) -> model.getRepresentationEmbed(true, language)))
            .collect(
                    Collectors.toMap(FindSpec::key, Function.identity(), (first, second) -> first, LinkedHashMap::new));

    List<FindSpec> getTypes() {
        return List.copyOf(TYPES.values());
    }

    FindSpec getType(String key) {
        return TYPES.get(key);
    }

    private static <T extends ModelInterface & EmbeddableModel> FindSpec localizedSpec(
            String key,
            ModelType type,
            String displayName,
            Supplier<Collection<T>> models,
            BiFunction<T, SupportedLanguage, MessageEmbed> exactEmbed,
            BiFunction<T, SupportedLanguage, MessageEmbed> listEmbed) {
        return localizedSpec(key, type, displayName, models, model -> "", exactEmbed, listEmbed);
    }

    private static <T extends ModelInterface & EmbeddableModel> FindSpec localizedSpec(
            String key,
            @Nullable ModelType type,
            String displayName,
            Supplier<Collection<T>> models,
            Function<T, String> textSearch,
            BiFunction<T, SupportedLanguage, MessageEmbed> exactEmbed,
            BiFunction<T, SupportedLanguage, MessageEmbed> listEmbed) {
        return new FindSpec(
                key,
                displayName,
                () -> models.get().stream()
                        .map(model -> new FindItem(
                                model.getAlias(),
                                type,
                                model.getSource(),
                                model.getAutoCompleteName(),
                                model.getNameRepresentation(),
                                textSearch.apply(model),
                                model::search,
                                language -> exactEmbed.apply(model, language),
                                language -> listEmbed.apply(model, language)))
                        .toList());
    }

    private static <T extends ModelInterface & EmbeddableModel> FindSpec spec(
            String key,
            String displayName,
            Supplier<Collection<T>> models,
            Function<T, MessageEmbed> exactEmbed,
            Function<T, MessageEmbed> listEmbed) {
        return spec(key, null, displayName, models, exactEmbed, listEmbed);
    }

    private static <T extends ModelInterface & EmbeddableModel> FindSpec spec(
            String key,
            @Nullable ModelType type,
            String displayName,
            Supplier<Collection<T>> models,
            Function<T, MessageEmbed> exactEmbed,
            Function<T, MessageEmbed> listEmbed) {
        return localizedSpec(
                key,
                type,
                displayName,
                models,
                (model, language) -> exactEmbed.apply(model),
                (model, language) -> listEmbed.apply(model));
    }

    record FindSpec(String key, String displayName, Supplier<List<FindItem>> items) {}

    record FindItem(
            String alias,
            @Nullable ModelType modelType,
            ComponentSource source,
            String autoCompleteName,
            String nameRepresentation,
            String textSearchBlob,
            Predicate<String> searchMatcher,
            Function<SupportedLanguage, MessageEmbed> exactEmbed,
            Function<SupportedLanguage, MessageEmbed> listEmbed) {

        @Nullable
        String translatedField(String field, SupportedLanguage language) {
            return modelType == null ? null : Mapper.getLocalizedText().field(modelType, alias, field, null, language);
        }

        boolean matches(String query) {
            return searchMatcher.test(query);
        }

        boolean hasTextSearch() {
            return StringUtils.isNotBlank(textSearchBlob);
        }
    }

    private static String actionCardSearchText(ActionCardModel model) {
        return String.join(" ", model.getWindow(), model.getText(), model.getNotes() == null ? "" : model.getNotes());
    }

    private static String agendaSearchText(AgendaModel model) {
        return String.join(" ", model.getType(), model.getTarget(), model.getText1(), model.getText2());
    }
}
