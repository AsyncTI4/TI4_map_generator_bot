package ti4.service.draft;

import java.util.Comparator;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;

@UtilityClass
public class RestrategisingSetupService {
    public static void setup(Game game, Player player, FactionModel faction) {
        if (!game.isRestrategisingMode() || !faction.getSource().isOfficial()) return;
        String factionId = faction.getAlias();
        for (TechnologyModel tech : Mapper.getTechs().values().stream()
                .filter(model -> model.getSource() == ComponentSource.restrategising)
                .filter(model ->
                        model.getFaction().filter(factionId::equalsIgnoreCase).isPresent())
                .sorted(Comparator.comparing(TechnologyModel::getAlias))
                .toList()) {
            player.addFactionTech(tech.getAlias());
            if ("resnekro".equals(tech.getAlias())) player.addTech(tech.getAlias());
            if (!tech.isUnitUpgrade()) continue;
            UnitModel upgrade = Mapper.getUnitModelByTechUpgrade(tech.getAlias());
            if (upgrade == null) continue;
            UnitModel base =
                    upgrade.getUpgradesFromUnitId().map(Mapper::getUnit).orElse(null);
            if (base == null) continue;
            player.getUnitsOwned().removeIf(id -> {
                UnitModel existing = Mapper.getUnit(id);
                return existing != null && existing.getBaseType().equalsIgnoreCase(base.getBaseType());
            });
            player.addOwnedUnitByID(base.getId());
        }
    }
}
