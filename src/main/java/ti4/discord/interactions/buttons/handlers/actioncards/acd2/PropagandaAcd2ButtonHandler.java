package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.unit.AddUnitService;

@UtilityClass
class PropagandaAcd2ButtonHandler {

    @ButtonHandler("resolvePropagandaTe")
    public static void resolvePropagandaTe(Player player, Game game, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        sendPropagandaButtons(player, game, 2);
    }

    @ButtonHandler("propagandaTeChoose_")
    public static void resolvePropagandaTeChoose(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String payload = buttonID.replace("propagandaTeChoose_", "");
        int separator = payload.indexOf('_');
        if (separator < 0) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        int remaining;
        try {
            remaining = Integer.parseInt(payload.substring(0, separator));
        } catch (NumberFormatException e) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        String planet = payload.substring(separator + 1);
        Planet uH = game.getUnitHolderFromPlanet(planet);
        Tile tile = game.getTileFromPlanet(planet);
        ButtonHelper.deleteMessage(event);
        if (uH == null || tile == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "propaganda_te")),
                    game);
            return;
        }

        player.exhaustPlanet(planet);
        int influence = uH.getInfluence();
        if (influence > 0) {
            AddUnitService.addUnits(event, tile, game, player.getColor(), influence + " infantry " + planet);
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.propagandaAcd2.exhaustedAndPlacedInfantryThereFor")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                        .with("influence", influence)
                        .build(game));

        if (remaining > 1) {
            sendPropagandaButtons(player, game, remaining - 1);
        }
    }

    private static void sendPropagandaButtons(Player player, Game game, int remaining) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getPlanets()) {
            if (player.getExhaustedPlanets().contains(planet)) {
                continue;
            }
            Planet uH = game.getUnitHolderFromPlanet(planet);
            if (uH == null
                    || uH.isHomePlanet(game)
                    || uH.isLegendary()
                    || !FoWHelper.playerHasUnitsOnPlanet(player, uH)) {
                continue;
            }
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "propagandaTeChoose_" + remaining + "_" + planet,
                    Msg.of("ac.propagandaAcd2.influence.button")
                            .with("planet", Helper.getPlanetRepresentation(planet, game))
                            .with("uH", uH.getInfluence())
                            .build(game)));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.propagandaAcd2.noPlanets")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            return;
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.propagandaAcd2.choosePlanet")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("count", remaining)
                        .build(game),
                buttons);
    }
}
