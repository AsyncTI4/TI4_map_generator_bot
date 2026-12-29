package ti4.i18n;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import javax.annotation.Nullable;
import ti4.model.AbilityModel;
import ti4.model.ActionCardModel;
import ti4.model.AgendaModel;
import ti4.model.AttachmentModel;
import ti4.model.BreakthroughModel;
import ti4.model.ColorModel;
import ti4.model.ColorableModelInterface;
import ti4.model.ExploreModel;
import ti4.model.FactionModel;
import ti4.model.GalacticEventModel;
import ti4.model.GenericCardModel;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.ModelInterface;
import ti4.model.PlanetModel;
import ti4.model.PromissoryNoteModel;
import ti4.model.PublicObjectiveModel;
import ti4.model.RelicModel;
import ti4.model.RuleModel;
import ti4.model.SecretObjectiveModel;
import ti4.model.StrategyCardModel;
import ti4.model.TechnologyModel;
import ti4.model.TileHelper;
import ti4.model.TileModel;
import ti4.model.UnitModel;

public enum ModelType {
    ACTION_CARD(
            "action_cards",
            id -> Mapper.isValidActionCard(id) ? Mapper.getActionCard(id) : null,
            ActionCardModel::getName,
            "window",
            "text",
            "notes",
            "flavorText"),
    AGENDA("agendas", Mapper::getAgenda, AgendaModel::getName, "target", "text1", "text2", "notes"),
    PROMISSORY_NOTE(
            "promissory_notes", Mapper::getPromissoryNote, PromissoryNoteModel::getName, "shortName", "text", "notes"),
    SECRET_OBJECTIVE("secret_objectives", Mapper::getSecretObjective, SecretObjectiveModel::getName, "text", "notes"),
    PUBLIC_OBJECTIVE("public_objectives", Mapper::getPublicObjective, PublicObjectiveModel::getName, "text", "notes"),
    RELIC("relics", Mapper::getRelic, RelicModel::getName, "shortName", "text", "notes", "flavorText"),
    EXPLORE("explores", Mapper::getExplore, ExploreModel::getName, "text", "flavorText"),
    RULE(
            "rules",
            Mapper::getRule,
            RuleModel::rawTitle,
            "description",
            "fieldTitle1",
            "fieldText1",
            "fieldTitle2",
            "fieldText2",
            "fieldTitle3",
            "fieldText3"),
    TECHNOLOGY("technologies", Mapper::getTech, TechnologyModel::getName, "shortName", "text", "notes"),
    UNIT("units", Mapper::getUnit, UnitModel::getName, "ability", "notes"),
    PLANET(
            "planets",
            Mapper::getPlanet,
            PlanetModel::getName,
            "shortName",
            "legendaryAbilityName",
            "artworkName",
            "legendaryAbilityText",
            "legendaryAbilityFlavorText",
            "flavorText"),
    LEADER(
            "leaders",
            Mapper::getLeader,
            LeaderModel::getName,
            "shortName",
            "tfName",
            "tfShortName",
            "title",
            "unlock",
            "abilityName",
            "text",
            "notes",
            "flavorText"),
    FACTION("factions", Mapper::getFaction, FactionModel::getFactionName, "shortName", "wikiURL", "lore", "quotes"),
    STRATEGY_CARD("strategy_cards", Mapper::getStrategyCard, StrategyCardModel::getName, "primary", "secondary"),
    ABILITY("abilities", Mapper::getAbility, AbilityModel::getName, "shortName", "text", "notes"),
    SYSTEM("systems", TileHelper::getTileById, TileModel::getNameNullSafe),
    GALACTIC_EVENT(
            "galactic_events", Mapper::getGalacticEvent, GalacticEventModel::getName, "text", "notes", "flavorText"),
    BREAKTHROUGH("breakthroughs", Mapper::getBreakthrough, BreakthroughModel::getName, "shortName", "text", "notes"),
    ATTACHMENT("attachments", Mapper::getAttachmentInfo, AttachmentModel::getName),
    GENERIC_CARD("genericcards", id -> Mapper.getGenericCards().get(id), GenericCardModel::getName, "text", "notes"),
    COLOR("colors", Mapper::getColor, ColorModel::getName);

    private final String dataFolder;
    private final Function<String, ? extends ModelInterface> modelLookup;
    private final Function<String, String> englishNameLookup;
    private final Set<String> additionalDisplayFields;

    <M extends ModelInterface> ModelType(
            String dataFolder, Function<String, M> modelLookup, Function<M, String> name, String... fields) {
        this.dataFolder = dataFolder;
        this.modelLookup = modelLookup;
        englishNameLookup = id -> {
            M model = modelLookup.apply(id);
            return model == null ? null : name.apply(model);
        };
        additionalDisplayFields = Set.of(fields);
    }

    @Nullable
    public String englishName(@Nullable String id) {
        if (id == null || id.isBlank()) {
            return id;
        }
        String name = englishNameLookup.apply(id);
        return name == null ? id : name;
    }

    static Optional<ModelType> forDataFolder(String folder) {
        return Arrays.stream(values())
                .filter(type -> type.dataFolder.equals(folder))
                .findFirst();
    }

    @Nullable
    static ModelType of(ModelInterface model) {
        return switch (model) {
            case ActionCardModel ignored -> ACTION_CARD;
            case AgendaModel ignored -> AGENDA;
            case PromissoryNoteModel ignored -> PROMISSORY_NOTE;
            case SecretObjectiveModel ignored -> SECRET_OBJECTIVE;
            case PublicObjectiveModel ignored -> PUBLIC_OBJECTIVE;
            case RelicModel ignored -> RELIC;
            case ExploreModel ignored -> EXPLORE;
            case RuleModel ignored -> RULE;
            case TechnologyModel ignored -> TECHNOLOGY;
            case UnitModel ignored -> UNIT;
            case PlanetModel ignored -> PLANET;
            case LeaderModel ignored -> LEADER;
            case FactionModel ignored -> FACTION;
            case StrategyCardModel ignored -> STRATEGY_CARD;
            case AbilityModel ignored -> ABILITY;
            case TileModel ignored -> SYSTEM;
            case GalacticEventModel ignored -> GALACTIC_EVENT;
            case BreakthroughModel ignored -> BREAKTHROUGH;
            case AttachmentModel ignored -> ATTACHMENT;
            case GenericCardModel ignored -> GENERIC_CARD;
            case ColorModel ignored -> COLOR;
            default -> null;
        };
    }

    boolean supportsDisplayField(String field) {
        return "name".equals(field) || additionalDisplayFields.contains(field);
    }

    @Nullable
    String baseId(String id) {
        if (id.isBlank()) {
            return null;
        }
        ModelInterface model = modelLookup.apply(id);
        if (model == null) {
            return null;
        }
        return model instanceof ColorableModelInterface<?> colorable ? colorable.baseAlias() : model.getAlias();
    }
}
