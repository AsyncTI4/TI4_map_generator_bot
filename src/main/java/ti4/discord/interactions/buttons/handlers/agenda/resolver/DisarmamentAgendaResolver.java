package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import java.util.Objects;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.Units.UnitKey;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.unit.DestroyUnitService;

public class DisarmamentAgendaResolver implements AgendaResolver {
    @Override
    public String agendaId() {
        return "disarmament";
    }

    @Override
    public void handle(Game game, ButtonInteractionEvent event, int agendaNumericId, String winner) {
        for (Player player : game.getRealPlayers()) {
            if (player.getPlanets().contains(winner.toLowerCase())) {
                StringBuilder units = new StringBuilder();
                Tile tile = game.getTileFromPlanet(winner);
                Planet uH = ButtonHelper.getUnitHolderFromPlanetName(winner, game);
                int count = 0;
                if (uH != null) { // kill coexisters first
                    for (Player p2 : game.getRealPlayersExcludingThis(player)) {
                        for (UnitKey uk : uH.getUnitsByStateForPlayer(p2).keySet()) {
                            if (p2.getUnitFromUnitKey(uk).getIsGroundForce()) {
                                int amt = uH.getUnitCount(uk);
                                count += amt;
                                DestroyUnitService.destroyUnit(event, tile, game, uk, amt, uH, false);
                                units.repeat(
                                        Objects.requireNonNull(uk.unitEmoji().emojiString()), amt);
                            }
                        }
                    }
                    for (UnitKey uk : uH.getUnitsByStateForPlayer(player).keySet()) {
                        if (player.getUnitFromUnitKey(uk).getIsGroundForce()) {
                            int amt = uH.getUnitCount(uk);
                            count += amt;
                            DestroyUnitService.destroyUnit(event, tile, game, uk, amt, uH, false);
                            units.repeat(Objects.requireNonNull(uk.unitEmoji().emojiString()), amt);
                        }
                    }
                    if (count > 0) {
                        player.setTg(player.getTg() + count);
                        ButtonHelperAgents.resolveArtunoCheck(player, count);
                        ButtonHelperAbilities.pillageCheck(player, game);
                    }
                }
                Msg destroyed = AgendaTexts.withPlayer(
                                Msg.of("agenda.resolve.disarmament.destroyed"), player, PlayerForm.REPRESENTATION)
                        .with("units", Arg.raw(units.toString()))
                        .with("planet", Arg.raw(winner))
                        .with("count", Arg.count(count))
                        .with("fow", game.isFowMode() ? "yes" : "no");
                if (game.isFowMode()) {
                    MessageHelper.sendMessageToChannel(player.getPrivateChannel(), destroyed, Lang.of(player), game);
                    AgendaTexts.toGame(game, Msg.of("agenda.resolve.disarmament.fogPublic"));
                } else {
                    AgendaTexts.toGame(game, destroyed);
                }
            }
        }
    }
}
