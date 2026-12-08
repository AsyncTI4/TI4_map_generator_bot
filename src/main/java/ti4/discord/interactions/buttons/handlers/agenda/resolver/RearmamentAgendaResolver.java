package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.AliasHandler;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

public class RearmamentAgendaResolver implements ForAgainstAgendaResolver {
    @Override
    public String agendaId() {
        return "rearmament";
    }

    @Override
    public void handleFor(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        for (Player player : game.getRealPlayers()) {
            if (player.hasActiveBreakthrough("naazbt")) {
                continue;
            }
            MessageHelper.sendMessageToCorrectChannelWithButtons(
                    player,
                    AgendaTexts.withPlayer(
                            Msg.of("agenda.resolve.rearmament.placeMech"), player, PlayerForm.REPRESENTATION),
                    Helper.getHSPlanetPlaceUnitButtons(player, game, "mech", "placeOneNDone_skipbuild"));
        }
    }

    @Override
    public void handleAgainst(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        for (Player player : game.getRealPlayers()) {
            for (Tile tile : game.getTileMap().values()) {
                for (UnitHolder capChecker : tile.getUnitHolders().values()) {
                    int count = capChecker.getUnitCount(UnitType.Mech, player.getColor());
                    if (count > 0) {
                        String colorID = Mapper.getColorID(player.getColor());
                        var mechKey = Mapper.getUnitKey(AliasHandler.resolveUnit("mech"), colorID);
                        var infKey = Mapper.getUnitKey(AliasHandler.resolveUnit("inf"), colorID);
                        capChecker.removeUnit(mechKey, count);
                        capChecker.addUnit(infKey, count);
                    }
                }
            }
            if (player.hasActiveBreakthrough("naazbt")) {
                BreakthroughCommandHelper.deactivateBreakthrough(player, "naazbt");
            }
        }
        AgendaTexts.toGame(game, Msg.of("agenda.resolve.rearmament.against"));
    }
}
