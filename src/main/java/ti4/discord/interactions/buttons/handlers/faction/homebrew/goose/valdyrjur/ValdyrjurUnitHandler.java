package ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.valdyrjur;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.HallowedService;
import ti4.service.unit.RemoveUnitService.RemovedUnit;

@UtilityClass
public class ValdyrjurUnitHandler {

    public static void resolveFenrirDestruction(
            GenericInteractionCreateEvent event, Game game, List<RemovedUnit> removedUnits, boolean combat) {
        if (!combat) {
            return;
        }
        for (RemovedUnit removedUnit : removedUnits) {
            Player player = removedUnit.getPlayer(game);
            if (player == null || !(removedUnit.uh() instanceof Planet planet)) {
                continue;
            }
            UnitModel unit = player.getUnitFromUnitKey(removedUnit.unitKey());
            if (unit == null || !"valdyrjur_mech".equals(unit.getId())) {
                continue;
            }
            for (int i = 0; i < removedUnit.getTotalRemoved(); i++) {
                AddUnitService.addUnits(
                        event, removedUnit.tile(), game, player.getColor(), "1 infantry " + planet.getName());
                UnitKey infantry = Units.getUnitKey(UnitType.Infantry, player.getColorID());
                boolean hallowed = false;
                if (HallowedService.canHallow(player, game)) {
                    planet.addHallowedUnit(infantry, 1);
                    hallowed = true;
                    CommanderUnlockCheckService.checkAllPlayersInGame(game, "valdyrjur");
                }
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.getRepresentationNoPing() + "'s Fenrir was destroyed. It placed 1 infantry on "
                                + planet.getRepresentation(game)
                                + (hallowed ? " and HALLOWED it." : "."));
            }
        }
    }
}
