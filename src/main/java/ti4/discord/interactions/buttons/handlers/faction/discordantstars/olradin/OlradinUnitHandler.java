package ti4.discord.interactions.buttons.handlers.faction.discordantstars.olradin;

import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.service.breakthrough.ValefarZService;

@UtilityClass
public class OlradinUnitHandler {
    public static boolean rallypointIsMoving(Game game, Player player) {
        if (!ValefarZService.hasFlagshipAbility(game, player, "olradin_flagship")) return false;
        String activeSystem = game.getActiveSystem();
        for (Map.Entry<String, Map<UnitKey, List<Integer>>> origin :
                game.getTacticalActionDisplacement().entrySet()) {
            if (origin.getKey() == null || origin.getValue() == null) continue;
            int separator = origin.getKey().indexOf('-');
            if (separator < 1) continue;
            String position = origin.getKey().substring(0, separator);
            if (position.equals(activeSystem) || game.getTileByPosition(position) == null) continue;
            for (Map.Entry<UnitKey, List<Integer>> unit : origin.getValue().entrySet()) {
                if (unit.getKey() != null
                        && unit.getKey().unitType() == UnitType.Flagship
                        && player.unitBelongsToPlayer(unit.getKey())
                        && unit.getValue() != null
                        && unit.getValue().stream().mapToInt(Integer::intValue).sum() > 0) return true;
            }
        }
        return false;
    }
}
