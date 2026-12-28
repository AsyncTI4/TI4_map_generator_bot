package ti4.discord.interactions.buttons.handlers.faction.discordantstars.mirveda;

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
import ti4.helpers.Helper;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.unit.MoveUnitService;

@UtilityClass
public class MirvedaPromissoryHandler {
    public static final String NOTE = "dspnmirv";
    private static final String PLANET = "mirvedaRapidPlanet_";
    private static final String MOVE = "mirvedaRapidMove_";

    public static void offerAtTurnStart(Player player) {
        if (!player.hasPlayablePromissoryInHand(NOTE)
                || player.getPromissoryNotesInPlayArea().contains(NOTE)) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentation() + ", you may play _Rapid Excavation_ at the start of your turn.",
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "resolvePNPlay_" + NOTE,
                                "Play Rapid Excavation",
                                FactionEmojis.mirveda),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    public static void offerPlanets(Game game, Player player) {
        NewStuffHelper.sendPaginated(
                player.getCorrectChannel(),
                planetMessage(player),
                planetButtons(game, player),
                List.of(Buttons.DONE_RED_DELETE_BUTTONS),
                player.factionButtonChecker() + PLANET);
    }

    private static String planetMessage(Player player) {
        return player.getRepresentation()
                + ", choose a planet you control to receive up to 2 PDS with _Rapid Excavation_.";
    }

    private static List<Button> planetButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (String name : player.getPlanets()) {
            Planet planet = game.getUnitHolderFromPlanet(name);
            if (planet == null) continue;
            boolean hasPds = planet.getUnitKeys().stream().anyMatch(key -> key.unitType() == UnitType.Pds);
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + PLANET + name,
                    Helper.getPlanetRepresentation(name, game) + (hasPds ? " (PDS)" : "")));
        }
        return buttons;
    }

    @ButtonHandler(PLANET)
    public static void choosePlanet(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                planetMessage(player),
                () -> planetButtons(game, player),
                List.of(Buttons.DONE_RED_DELETE_BUTTONS),
                player.factionButtonChecker() + PLANET)) return;
        String destination = buttonID.substring(PLANET.length());
        if (!player.getPlanets().contains(destination) || game.getTileFromPlanet(destination) == null) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "You no longer control that planet.");
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            for (Planet planet : tile.getPlanetUnitHolders()) {
                if (planet.getName().equals(destination)) continue;
                int count = planet.getUnitCount(UnitType.Pds, player);
                for (int i = 1; i <= count; i++) {
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + MOVE + "2|" + destination + "|" + planet.getName() + "|"
                                    + i,
                            "Move PDS from " + Helper.getPlanetRepresentation(planet.getName(), game)
                                    + (count > 1 ? " (" + i + ")" : "")));
                }
            }
        }
        buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + ", choose up to 2 of your PDS to move to "
                        + Helper.getPlanetRepresentation(destination, game) + ".",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(MOVE)
    public static void movePds(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(MOVE.length()).split("\\|", 4);
        if (parts.length != 4) return;
        int remaining = Integer.parseInt(parts[0]);
        Tile destination = game.getTileFromPlanet(parts[1]);
        Tile source = game.getTileFromPlanet(parts[2]);
        Planet sourcePlanet = game.getUnitHolderFromPlanet(parts[2]);
        if (remaining < 1
                || destination == null
                || source == null
                || sourcePlanet == null
                || !player.getPlanets().contains(parts[1])
                || sourcePlanet.getUnitCount(UnitType.Pds, player) < 1) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "That PDS or destination is no longer available.");
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        MoveUnitService.moveUnits(event, source, game, player.getColor(), "1 pd " + parts[2], destination, parts[1]);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + " moved 1 PDS from " + Helper.getPlanetRepresentation(parts[2], game) + " to "
                        + Helper.getPlanetRepresentation(parts[1], game) + " using _Rapid Excavation_.");
        List<Button> buttons = new ArrayList<>();
        for (Button button : event.getMessage().getComponentTree().findAll(Button.class)) {
            String id = button.getCustomId();
            if (id == null || id.equals(event.getButton().getCustomId())) continue;
            if (id.contains(MOVE)) {
                if (remaining == 1) continue;
                button = button.withCustomId(id.replace(MOVE + "2|", MOVE + "1|"));
            }
            buttons.add(button);
        }
        MessageHelper.editMessageButtons(event, buttons);
    }
}
