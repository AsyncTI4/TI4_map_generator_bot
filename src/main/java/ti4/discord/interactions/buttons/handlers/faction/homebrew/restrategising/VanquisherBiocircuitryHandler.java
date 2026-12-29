package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;
import ti4.service.tech.ListTechService;
import ti4.service.tech.PlayerTechService;
import ti4.service.unit.DestroyUnitService;
import ti4.service.unit.ParsedUnit;

@UtilityClass
public class VanquisherBiocircuitryHandler {
    private static final String DESTROY = "vanquisherDestroy_";
    private static final String TECH = "vanquisherTech_";

    public static void offer(Game game, Player player, String planet) {
        if (!player.hasTech("resl1zg")) return;
        Tile tile = game.getTileFromPlanet(planet);
        UnitHolder holder = tile == null ? null : tile.getUnitHolders().get(planet);
        if (holder == null || structureButtons(game, player, holder).isEmpty()) return;
        showStructures(game, player, holder);
    }

    private static String structureMessage(Game game, Player player, UnitHolder holder) {
        return player.getRepresentation() + ", you may destroy structures on "
                + Helper.getPlanetRepresentation(holder.getName(), game)
                + " using _Vanquisher Biocircuitry_. For each structure, gain a unit upgrade matching one of your units in this system.";
    }

    private static void showStructures(Game game, Player player, UnitHolder holder) {
        NewStuffHelper.sendPaginated(
                player.getCorrectChannel(),
                structureMessage(game, player, holder),
                structureButtons(game, player, holder),
                List.of(Buttons.DONE_DELETE_BUTTONS),
                player.factionButtonChecker() + DESTROY + holder.getName() + "|");
    }

    private static List<Button> structureButtons(Game game, Player player, UnitHolder holder) {
        List<Button> buttons = new ArrayList<>();
        for (UnitKey key : holder.getUnitKeys()) {
            Player owner = game.getPlayerByColorID(key.colorID()).orElse(null);
            UnitModel unit = owner == null ? null : owner.getUnitFromUnitKey(key);
            if (unit == null || !unit.getIsStructure()) continue;
            for (UnitState state : holder.getNonZeroUnitStates(key)) {
                String stateText = state == UnitState.none ? "" : " (" + state.humanDescr() + ")";
                buttons.add(Buttons.red(
                        player.factionButtonChecker() + DESTROY + holder.getName() + "|" + key.colorID() + "|"
                                + key.asyncID() + "|" + state,
                        "Destroy " + owner.getColor() + " " + unit.getName() + stateText,
                        key.unitEmoji()));
            }
        }
        return buttons;
    }

    @ButtonHandler(DESTROY)
    public static void destroy(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring(DESTROY.length()).split("\\|", 4);
        Tile tile = game.getTileFromPlanet(parts[0]);
        UnitHolder holder = tile == null ? null : tile.getUnitHolders().get(parts[0]);
        if (holder == null || !player.hasTech("resl1zg")) return;
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                structureMessage(game, player, holder),
                () -> structureButtons(game, player, holder),
                List.of(Buttons.DONE_DELETE_BUTTONS),
                player.factionButtonChecker() + DESTROY + parts[0] + "|")) return;
        if (parts.length != 4) return;
        Player owner = game.getPlayerByColorID(parts[1]).orElse(null);
        UnitKey key = Units.getUnitKey(parts[2], parts[1]);
        UnitState state = Units.findUnitState(parts[3]);
        UnitModel unit = owner == null || key == null ? null : owner.getUnitFromUnitKey(key);
        if (unit == null || !unit.getIsStructure() || state == null || holder.getUnitCountForState(key, state) < 1)
            return;
        DestroyUnitService.destroyUnit(event, tile, game, new ParsedUnit(key, 1, holder.getName()), false, state);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " destroyed 1 "
                        + owner.getColor() + " " + unit.getName() + " on "
                        + Helper.getPlanetRepresentation(holder.getName(), game)
                        + " using _Vanquisher Biocircuitry_.");
        ButtonHelper.deleteMessage(event);
        List<Button> upgrades = upgradeButtons(game, player, tile, holder.getName());
        if (upgrades.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), "No matching unit upgrade technology is available to gain.");
            if (!structureButtons(game, player, holder).isEmpty()) showStructures(game, player, holder);
            return;
        }
        NewStuffHelper.sendPaginated(
                player.getCorrectChannel(),
                "Choose a unit upgrade to gain with _Vanquisher Biocircuitry_:",
                upgrades,
                List.of(),
                player.factionButtonChecker() + TECH + holder.getName() + "|");
    }

    private static List<TechnologyModel> upgrades(Game game, Player player, Tile tile) {
        return ListTechService.getAllTechOfAType(game, "UNITUPGRADE", player, false, false).stream()
                .filter(tech -> {
                    UnitModel upgraded = Mapper.getUnitModelByTechUpgrade(tech.getAlias());
                    return upgraded != null
                            && tile.getUnitHolders().values().stream()
                                    .anyMatch(holder -> holder.getUnitCount(upgraded.getUnitType(), player) > 0);
                })
                .sorted(Comparator.comparing(TechnologyModel::getName))
                .toList();
    }

    private static List<Button> upgradeButtons(Game game, Player player, Tile tile, String planet) {
        return upgrades(game, player, tile).stream()
                .map(tech -> Buttons.green(
                        player.factionButtonChecker() + TECH + planet + "|" + tech.getAlias(),
                        tech.getName(),
                        FactionEmojis.L1Z1X))
                .toList();
    }

    @ButtonHandler(TECH)
    public static void gainTech(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring(TECH.length()).split("\\|", 2);
        Tile tile = game.getTileFromPlanet(parts[0]);
        if (tile == null || parts.length != 2 || !player.hasTech("resl1zg")) return;
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                "Choose a unit upgrade to gain with _Vanquisher Biocircuitry_:",
                () -> upgradeButtons(game, player, tile, parts[0]),
                List.of(),
                player.factionButtonChecker() + TECH + parts[0] + "|")) return;
        if (upgrades(game, player, tile).stream()
                .noneMatch(tech -> tech.getAlias().equals(parts[1]))) return;
        PlayerTechService.getTech(game, player, event, "getTech_" + parts[1] + "__noPay__comp");
        UnitHolder holder = tile.getUnitHolders().get(parts[0]);
        if (holder != null && !structureButtons(game, player, holder).isEmpty()) showStructures(game, player, holder);
    }
}
