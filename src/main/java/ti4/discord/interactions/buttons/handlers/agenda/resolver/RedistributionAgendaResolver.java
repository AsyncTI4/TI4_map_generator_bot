package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.AgendaHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.DestroyUnitService;

public class RedistributionAgendaResolver implements AgendaResolver {

    /** The static planet name, as the agenda summary renders it - no live resources/influence, no [DMZ]. */
    private static String planetName(Game game, String planetId) {
        return AgendaHelper.getAgendaOutcomeName(game, planetId, true);
    }

    @Override
    public String agendaId() {
        return "redistribution";
    }

    @Override
    public void handle(Game game, ButtonInteractionEvent event, int agendaNumericId, String winner) {
        for (Player player : game.getRealPlayers()) {
            if (player.getPlanets().contains(winner.toLowerCase())) {
                Tile tile = game.getTileFromPlanet(winner);
                if (tile == null) {
                    AgendaTexts.toGame(
                            game,
                            AgendaTexts.withRaw(
                                    Msg.of("agenda.resolve.redistribution.notOnBoard"),
                                    "planet",
                                    planetName(game, winner)));
                    return;
                }
                Planet uH = ButtonHelper.getUnitHolderFromPlanetName(winner, game);
                DestroyUnitService.destroyAllUnits(event, tile, game, uH, false);

                boolean containsDMZ = uH.getTokenList().stream().anyMatch(token -> token.contains("dmz"));
                if (containsDMZ) {
                    // Name the planet the way the agenda summary does. getPlanetRepresentation appends live
                    // resources/influence and a [DMZ] marker, which is attachment state the main channel may
                    // not be entitled to in fog.
                    AgendaTexts.toGame(
                            game,
                            AgendaTexts.withRaw(
                                    Msg.of("agenda.resolve.redistribution.dmz"), "planet", planetName(game, winner)));
                    return;
                }
                if (AgendaHelper.getPlayersWithLeastPoints(game).size() == 1) {
                    Player p2 = AgendaHelper.getPlayersWithLeastPoints(game).getFirst();
                    if (tile != null) {
                        AddUnitService.addUnits(event, tile, game, p2.getColor(), "1 inf " + winner);
                    }
                    Msg resolveStr = AgendaTexts.withRaw(
                            AgendaTexts.withPlayer(
                                    Msg.of("agenda.resolve.redistribution.fewest"), p2, PlayerForm.REPRESENTATION),
                            "planet",
                            planetName(game, winner));
                    if (game.isFowMode()) {
                        // Follow DisarmamentAgendaResolver: detail to the players involved, a generic line in
                        // public. Naming the recipient publicly is what the fog-aware button branch below is
                        // already careful to avoid.
                        MessageHelper.sendMessageToCorrectChannel(p2, resolveStr);
                        MessageHelper.sendMessageToCorrectChannel(player, resolveStr);
                        AgendaTexts.toGame(game, Msg.of("agenda.resolve.redistribution.fewestPublic"));
                    } else {
                        AgendaTexts.toGame(game, resolveStr);
                    }
                    return;
                }
                List<Button> buttons = new ArrayList<>();
                for (Player player2 : AgendaHelper.getPlayersWithLeastPoints(game)) {
                    if (game.isFowMode()) {
                        buttons.add(Buttons.green(
                                "colonialRedTarget_" + player2.getFaction() + "_" + winner, player2.getColor()));
                    } else {
                        buttons.add(Buttons.green(
                                "colonialRedTarget_" + player2.getFaction() + "_" + winner, player2.getFaction()));
                    }
                }

                MessageHelper.sendMessageToCorrectChannelWithButtons(
                        player,
                        AgendaTexts.withRaw(
                                AgendaTexts.withPlayer(
                                        Msg.of("agenda.resolve.redistribution.choose"), player, PlayerForm.UNFOGGED),
                                "planet",
                                Helper.getPlanetRepresentation(winner, game)),
                        buttons);
                if (game.isFowMode()) {
                    AgendaTexts.toGame(game, Msg.of("agenda.resolve.redistribution.fogPublic"));
                }
            }
        }
    }
}
