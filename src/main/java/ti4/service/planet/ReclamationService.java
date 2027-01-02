package ti4.service.planet;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.map.ReinforcementLimit;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
public class ReclamationService {

    private static final String MOVE_STRUCTURE = "reclamationMove_";
    private static final List<String> STRUCTURES = List.of("sd", "pd");

    public static boolean placeStructures(
            GenericInteractionCreateEvent event, Game game, Player player, Tile tile, String planet, Msg bothPlaced) {
        List<String> available = STRUCTURES.stream()
                .filter(structure -> ReinforcementLimit.placeable(game, player, structure, 1) > 0)
                .toList();
        if (!available.isEmpty()) {
            String units = available.stream()
                    .map(structure -> structure + " " + planet)
                    .collect(Collectors.joining(", "));
            AddUnitService.addUnits(event, tile, game, player.getColor(), units);
            boolean placedBoth = available.size() == STRUCTURES.size();
            MessageHelper.sendMessageToCorrectChannel(
                    player, placedBoth ? bothPlaced : onePlaced(game, player, planet, available.getFirst()));
        }
        STRUCTURES.stream()
                .filter(structure -> !available.contains(structure))
                .forEach(structure -> offerToMove(game, player, planet, structure));
        return !available.isEmpty();
    }

    private static Msg onePlaced(Game game, Player player, String planet, String structure) {
        return describe("tactical.reclamation.onePlaced", game, player, planet, structure);
    }

    private static void offerToMove(Game game, Player player, String planet, String structure) {
        List<Button> buttons = new ArrayList<>();
        for (Tile source : game.getTileMap().values()) {
            for (UnitHolder holder : source.getUnitHolders().values()) {
                if (!canMoveFrom(player, source, holder, planet, structure)) continue;
                String id = player.factionButtonChecker()
                        + MOVE_STRUCTURE
                        + String.join("_", structure, source.getPosition(), holder.getName(), planet);
                Msg label = Msg.of("tactical.reclamation.move.button")
                        .with("structure", structure)
                        .with("location", Helper.getUnitHolderRepresentation(source, holder.getName(), game, player));
                buttons.add(Buttons.green(id, label, player, unitType(structure).getUnitTypeEmoji()));
            }
        }
        if (buttons.isEmpty()) return;
        buttons.add(Buttons.red("deleteButtons", Msg.of("common.decline.button"), player));
        MessageHelper.sendMessageToCorrectChannelWithButtons(
                player, describe("tactical.reclamation.offerMove", game, player, planet, structure), buttons);
    }

    @ButtonHandler(MOVE_STRUCTURE)
    public static void moveStructure(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring(MOVE_STRUCTURE.length()).split("_", 4);
        String structure = parts[0];
        Tile source = game.getTileByPosition(parts[1]);
        UnitHolder holder = source == null ? null : source.getUnitHolders().get(parts[2]);
        String planet = parts[3];
        Tile destination = game.getTileFromPlanet(planet);
        ButtonHelper.deleteMessage(event);
        if (holder == null || destination == null || !canMoveFrom(player, source, holder, planet, structure)) {
            MessageHelper.sendMessageToCorrectChannel(
                    player, Msg.of("tactical.reclamation.cannotMove").withPlayer(player, PlayerForm.UNFOGGED));
            return;
        }

        String location = Helper.getUnitHolderRepresentation(source, holder.getName(), game, player);
        RemoveUnitService.removeUnit(event, source, game, player, holder, unitType(structure), 1);
        AddUnitService.addUnits(event, destination, game, player.getColor(), structure + " " + planet);
        MessageHelper.sendMessageToCorrectChannel(
                player,
                describe("tactical.reclamation.moved", game, player, planet, structure)
                        .with("location", location));
    }

    private static boolean canMoveFrom(Player player, Tile source, UnitHolder holder, String planet, String structure) {
        return !source.hasPlayerCC(player)
                && !holder.getName().equals(planet)
                && holder.getUnitCount(unitType(structure), player) > 0;
    }

    private static UnitType unitType(String structure) {
        return Units.findUnitType(structure);
    }

    private static Msg describe(String key, Game game, Player player, String planet, String structure) {
        return Msg.of(key)
                .withPlayer(player, PlayerForm.UNFOGGED)
                .with("structure", structure)
                .with("planet", Helper.getPlanetRepresentation(planet, game));
    }
}
