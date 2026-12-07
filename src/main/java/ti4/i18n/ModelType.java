package ti4.i18n;

import java.util.function.Function;
import ti4.model.AbilityModel;
import ti4.model.ActionCardModel;
import ti4.model.AgendaModel;
import ti4.model.ExploreModel;
import ti4.model.FactionModel;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.PromissoryNoteModel;
import ti4.model.PublicObjectiveModel;
import ti4.model.RelicModel;
import ti4.model.SecretObjectiveModel;
import ti4.model.StrategyCardModel;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;

public enum ModelType {
    ACTION_CARD(id -> nameOf(Mapper.findActionCard(id), ActionCardModel::getName)),
    AGENDA(id -> nameOf(Mapper.getAgenda(id), AgendaModel::getName)),
    PROMISSORY_NOTE(id -> nameOf(Mapper.getPromissoryNote(id), PromissoryNoteModel::getName)),
    SECRET_OBJECTIVE(id -> nameOf(Mapper.getSecretObjective(id), SecretObjectiveModel::getName)),
    PUBLIC_OBJECTIVE(id -> nameOf(Mapper.getPublicObjective(id), PublicObjectiveModel::getName)),
    RELIC(id -> nameOf(Mapper.getRelic(id), RelicModel::getName)),
    EXPLORE(id -> nameOf(Mapper.getExplore(id), ExploreModel::getName)),
    TECHNOLOGY(id -> nameOf(Mapper.getTech(id), TechnologyModel::getName)),
    UNIT(id -> nameOf(Mapper.getUnit(id), UnitModel::getName)),
    PLANET(id -> nameOf(Mapper.getPlanet(id), PlanetModel::getName)),
    LEADER(id -> nameOf(Mapper.getLeader(id), LeaderModel::getName)),
    FACTION(id -> nameOf(Mapper.getFaction(id), FactionModel::getFactionName)),
    STRATEGY_CARD(id -> nameOf(Mapper.getStrategyCard(id), StrategyCardModel::getName)),
    ABILITY(id -> nameOf(Mapper.getAbility(id), AbilityModel::getName));

    private final Function<String, String> englishNameLookup;

    ModelType(Function<String, String> englishNameLookup) {
        this.englishNameLookup = englishNameLookup;
    }

    public String englishName(String id) {
        if (id == null || id.isBlank()) {
            return id;
        }
        String name = englishNameLookup.apply(id);
        return name == null ? id : name;
    }

    private static <M> String nameOf(M model, Function<M, String> name) {
        return model == null ? null : name.apply(model);
    }
}
