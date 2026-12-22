package ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.kalora;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.RemoveCommandCounterService;
import ti4.service.unit.MoveUnitService;

@UtilityClass
public class KaloraBreakthroughHandler {

    public static void bypassOperationsRetreat(
            Player player, Game game, Tile activeTile, GenericInteractionCreateEvent event) {
        if (!CommandCounterHelper.hasCC(player, activeTile)) return;
        RemoveCommandCounterService.fromTile(player.getColor(), activeTile, game);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getFactionEmoji()
                        + " returned 1 command token from the active system to their reinforcements via **Bypass Operations**.");
    }

    public static void offerCommitInfantryButton(
            GenericInteractionCreateEvent event, Game game, Player player, Tile tile, String bombardPlanet) {
        if (bombardPlanet == null || bombardPlanet.isEmpty()) return;
        if (tile.getSpaceUnitHolder().getUnitCount(UnitType.Infantry, player.getColor()) <= 0) return;
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "kaloraCommitInfantry_" + bombardPlanet,
                Msg.of("homebrew.kaloraBreakthrough.commit1InfantryTo.button")
                        .with("planet", Helper.getPlanetRepresentation(bombardPlanet, game))
                        .build(game)));
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        String msg = Msg.of("homebrew.kaloraBreakthrough.ifYouJustDestroyedTheLast")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .with("planet", Helper.getPlanetRepresentation(bombardPlanet, game))
                .build(game);
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
    }

    @ButtonHandler("kaloraCommitInfantry_")
    public static void commitInfantryFromSpace(
            Player player, String buttonID, Game game, ButtonInteractionEvent event) {
        String planet = buttonID.replace("kaloraCommitInfantry_", "");
        Tile tile = game.getTileFromPlanet(planet);
        if (tile == null) return;
        MoveUnitService.moveUnits(event, tile, game, player.getColor(), "inf", tile, planet);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("homebrew.kaloraBreakthrough.committed1InfantryFromTheSpace")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }
}
