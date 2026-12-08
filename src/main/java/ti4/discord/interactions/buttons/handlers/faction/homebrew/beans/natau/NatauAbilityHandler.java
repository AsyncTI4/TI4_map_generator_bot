package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau;

import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.ids.AutoAssignGroundHitsButtonIds;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Units.UnitKey;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.combat.CombatRollService;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class NatauAbilityHandler {
    private static final String AMALUUNS_WRATH = "natauAmaluunsWrath_";

    public static void addAmaluunsWrathCombatButton(
            List<Button> buttons, Player player, Player opponent, Tile tile, String combatType, String unitHolderName) {
        if (!player.hasAbility("amaluuns_wrath")) {
            return;
        }
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + AMALUUNS_WRATH + tile.getPosition() + "|" + combatType + "|"
                        + unitHolderName + "|" + FoWHelper.factionOrColorForButtonId(opponent),
                "Use Amaluun's Wrath",
                FactionEmojis.natau));
    }

    @ButtonHandler(AMALUUNS_WRATH)
    public static void resolveAmaluunsWrath(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] payload = buttonID.substring(AMALUUNS_WRATH.length()).split("\\|", 4);
        Tile tile = payload.length == 4 ? game.getTileByPosition(payload[0]) : null;
        Player opponent = payload.length == 4 ? game.getPlayerFromColorOrFaction(payload[3]) : null;
        if (tile == null || opponent == null) {
            return;
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationNoPing() + " produced 1 hit with **Amaluun's Wrath**.");
        if ("space".equals(payload[1])) {
            CombatRollService.sendSpaceAssignHitsButtons(event, game, opponent, tile, 1);
        } else if (tile.getUnitHolders().get(payload[2]) instanceof Planet planet) {
            MessageHelper.sendMessageToChannelWithButtons(
                    game.isFowMode() ? opponent.getCorrectChannel() : event.getMessageChannel(),
                    opponent.getRepresentationNoPing() + ", please assign the produced hit.",
                    List.of(
                            Buttons.green(
                                    opponent.factionButtonChecker()
                                            + AutoAssignGroundHitsButtonIds.format(planet.getName(), 1),
                                    "Auto-assign Hit"),
                            Buttons.red(
                                    "getDamageButtons_" + tile.getPosition() + "deleteThis_groundcombat",
                                    "Manually Assign Hit")));
        }
        ButtonHelper.deleteTheOneButton(event);
    }

    public static boolean chainedIgnoresAnomalies(Player player, UnitKey unitKey) {
        UnitModel unit = player.getUnitFromUnitKey(unitKey);
        return unit != null && "natau_flagship".equals(unit.getId());
    }

    public static void addChaosTurbineAdjacencies(
            Game game, Player player, String position, Set<String> adjacentPositions) {
        Tile origin = game.getTileByPosition(position);
        if (player == null || !player.hasTech("benatauct") || !isNonHomePrintedAnomaly(game, origin)) {
            return;
        }

        game.getTileMap().values().stream()
                .filter(tile -> !tile.getPosition().equals(position))
                .filter(tile -> isNonHomePrintedAnomaly(game, tile))
                .map(Tile::getPosition)
                .forEach(adjacentPositions::add);
    }

    private static boolean isNonHomePrintedAnomaly(Game game, Tile tile) {
        return tile != null
                && !tile.isHomeSystem(game)
                && tile.getTileModel() != null
                && tile.getTileModel().isAnomaly();
    }
}
