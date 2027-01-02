package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.unit.AddUnitService;

@UtilityClass
class DefenseRiderAcd2ButtonHandler {

    @ButtonHandler("resolveDefenseRider")
    public static void resolveDefenseRider(Player player, Game game, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        sendDefenseRiderButtons(player, game, 2);
    }

    @ButtonHandler("resolveDefenseRiderStep2_")
    public static void resolveDefenseRiderStep2(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String payload = buttonID.replace("resolveDefenseRiderStep2_", "");
        String[] parts = payload.split("_", 2);
        if (parts.length < 2) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "defense_rider")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        int remaining;
        try {
            remaining = Integer.parseInt(parts[0]);
        } catch (NumberFormatException e) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "defense_rider")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        String planet = parts[1];
        AddUnitService.addUnits(event, game.getTileFromPlanet(planet), game, player.getColor(), "pds " + planet);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.defenseRiderAcd2.put1PdsOnWithDefense")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                        .build(game));
        ButtonHelper.deleteMessage(event);
        if (remaining > 1) {
            sendDefenseRiderButtons(player, game, remaining - 1);
        }
    }

    private static void sendDefenseRiderButtons(Player player, Game game, int remainingPds) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getPlanets()) {
            buttons.add(Buttons.green(
                    "resolveDefenseRiderStep2_" + remainingPds + "_" + planet,
                    Helper.getPlanetRepresentation(planet, game)));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.defenseRiderAcd2.noPlanets").withPlayer(player).build(game));
            return;
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));

        String message = remainingPds > 1
                ? Msg.of("ac.defenseRiderAcd2.choosePlanet")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game)
                : Msg.of("ac.defenseRiderAcd2.placeAnother")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }
}
