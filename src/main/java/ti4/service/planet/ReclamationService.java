package ti4.service.planet;

import java.util.List;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Helper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.map.ReinforcementLimit;
import ti4.service.unit.AddUnitService;

@UtilityClass
public class ReclamationService {

    private static final List<String> STRUCTURES = List.of("sd", "pd");

    public static boolean placeStructures(
            GenericInteractionCreateEvent event, Game game, Player player, Tile tile, String planet, Msg bothPlaced) {
        List<String> available = STRUCTURES.stream()
                .filter(structure -> ReinforcementLimit.placeable(game, player, structure, 1) > 0)
                .toList();
        if (available.isEmpty()) return false;

        String units =
                available.stream().map(structure -> structure + " " + planet).collect(Collectors.joining(", "));
        AddUnitService.addUnits(event, tile, game, player.getColor(), units);
        boolean placedBoth = available.size() == STRUCTURES.size();
        MessageHelper.sendMessageToCorrectChannel(
                player, placedBoth ? bothPlaced : onePlaced(game, player, planet, available.getFirst()));
        return true;
    }

    private static Msg onePlaced(Game game, Player player, String planet, String structure) {
        return Msg.of("tactical.reclamation.onePlaced")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .with("structure", structure)
                .with("planet", Helper.getPlanetRepresentation(planet, game));
    }
}
