package ti4.discord.interactions.buttons.handlers.faction.pok.mahact;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornUnitHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Units;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.combat.StartCombatService;
import ti4.service.fow.BlindSelectionService;
import ti4.service.fow.PlanetTargetService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.ParsedUnit;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
class MahactHeroButtonHandler {

    @ButtonHandler("mahactBenedictionFrom_")
    public static void mahactBenedictionFrom(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        if (!mahactBenediction(buttonID, event, game, player)) return;
        String pos1 = buttonID.split("_")[1];
        String pos2 = buttonID.split("_")[2];
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("leader.mahact.hero.moved")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                        .with("from", game.getTileByPosition(pos1).getRepresentationForButtons(game, player))
                        .with("to", game.getTileByPosition(pos2).getRepresentationForButtons(game, player))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    /** @return false when the target failed to resolve (fizzled) and the caller must not announce success. */
    private static boolean mahactBenediction(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String pos1 = buttonID.split("_")[1];
        String pos2 = buttonID.split("_")[2];
        Tile tile1 = game.getTileByPosition(pos1);
        Tile tile2 = game.getTileByPosition(pos2);
        if (tile1 == null || tile2 == null) {
            PlanetTargetService.fizzle(event, player);
            return false;
        }
        List<Player> players2 = ButtonHelper.getOtherPlayersWithShipsInTheSystem(player, game, tile1);
        if (!players2.isEmpty()) {
            player = players2.getFirst();
        }
        // getBenediction2ndTileOptions' own rule: pos2 must be adjacent to pos1 and hold another player's
        // ships. Blind Target skips the list, so it has to be re-checked here too - otherwise a typed
        // position could teleport the fleet anywhere and force a combat trigger there.
        if (!FoWHelper.getAdjacentTilesAndNotThisTile(game, pos1, player, false).contains(pos2)
                || !FoWHelper.otherPlayersHaveShipsInSystem(player, tile2, game)) {
            PlanetTargetService.fizzle(event, player);
            return false;
        }

        game.setStoredValue("mahactHeroTarget", player.getFaction());

        UnitHolder unitHolder = tile1.getUnitHolders().get("space");
        Map<Units.UnitKey, Integer> units = new HashMap<>(unitHolder.getUnits());
        for (Map.Entry<Units.UnitKey, Integer> unitEntry : units.entrySet()) {
            if (!player.unitBelongsToPlayer(unitEntry.getKey())) continue;
            UnitModel unitModel = player.getUnitFromUnitKey(unitEntry.getKey());
            if (unitModel == null) continue;
            if (unitModel.getCapacityValue() < 1) {
                continue;
            }
            Units.UnitKey unitKey = unitEntry.getKey();
            String unitName = unitKey.unitName();
            int totalUnits = unitEntry.getValue();
            int damagedUnits = 0;

            if (unitHolder.getUnitDamage() != null && unitHolder.getUnitDamage().get(unitKey) != null) {
                damagedUnits = unitHolder.getUnitDamage().get(unitKey);
            }

            var parsedUnit = new ParsedUnit(unitKey, totalUnits, Constants.SPACE);
            RemoveUnitService.removeUnit(event, tile1, game, parsedUnit);
            AddUnitService.addUnits(event, tile2, game, player.getColor(), totalUnits + " " + unitName);
            if (damagedUnits > 0) {
                game.getTileByPosition(pos2).addUnitDamage("space", unitKey, damagedUnits);
                StonebornUnitHandler.syncMobileMountainDamage(game, player, unitKey);
            }
        }
        // this will catch all the capacity units left behind in the previous iteration
        for (Map.Entry<Units.UnitKey, Integer> unitEntry : units.entrySet()) {
            if (!player.unitBelongsToPlayer(unitEntry.getKey())) continue;
            UnitModel unitModel = player.getUnitFromUnitKey(unitEntry.getKey());
            if (unitModel == null) continue;
            if (unitModel.getCapacityValue() > 0) {
                continue;
            }
            Units.UnitKey unitKey = unitEntry.getKey();
            String unitName = unitKey.unitName();
            int totalUnits = unitEntry.getValue();
            int damagedUnits = 0;

            if (unitHolder.getUnitDamage() != null && unitHolder.getUnitDamage().get(unitKey) != null) {
                damagedUnits = unitHolder.getUnitDamage().get(unitKey);
            }

            var parsedUnit = new ParsedUnit(unitKey, totalUnits, Constants.SPACE);
            RemoveUnitService.removeUnit(event, tile1, game, parsedUnit);
            AddUnitService.addUnits(event, tile2, game, player.getColor(), totalUnits + " " + unitName);
            if (damagedUnits > 0) {
                game.getTileByPosition(pos2).addUnitDamage(Constants.SPACE, unitKey, damagedUnits);
                StonebornUnitHandler.syncMobileMountainDamage(game, player, unitKey);
            }
        }

        List<Player> players = ButtonHelper.getOtherPlayersWithShipsInTheSystem(player, game, tile2);
        Player player2 = player;
        for (Player p2 : players) {
            if (p2 != player && !player.getAllianceMembers().contains(p2.getFaction())) {
                player2 = p2;
                break;
            }
        }
        if (player != player2) {
            StartCombatService.startSpaceCombat(game, player, player2, tile2, event, "-benediction");
        }
        game.setActiveSystem(pos2);
        return true;
    }

    @ButtonHandler("benedictionStep1_")
    public static void benedictionStep1(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String pos1 = buttonID.split("_")[1];
        if (game.getTileByPosition(pos1) == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("leader.mahact.hero.chooseDestination")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("system", game.getTileByPosition(pos1).getRepresentationForButtons(game, player))
                        .build(game),
                getBenediction2ndTileOptions(player, game, pos1));
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> getBenediction2ndTileOptions(Player player, Game game, String pos1) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        Player origPlayer = player;
        Tile tile1 = game.getTileByPosition(pos1);
        List<Player> players2 = ButtonHelper.getOtherPlayersWithShipsInTheSystem(player, game, tile1);
        if (!players2.isEmpty()) {
            player = players2.getFirst();
        }
        // TODO: Benediction moves ships; should it obey Travel Ban (mahact.md VIII) via forMovement()?
        for (String pos2 : Adjacency.of(game, player).forEffects().from(pos1)) {
            if (pos1.equalsIgnoreCase(pos2)) {
                continue;
            }
            Tile tile2 = game.getTileByPosition(pos2);
            if (FoWHelper.otherPlayersHaveShipsInSystem(player, tile2, game)) {
                buttons.add(Buttons.gray(
                        factionChecker + "mahactBenedictionFrom_" + pos1 + "_" + pos2,
                        tile2.getRepresentationForButtons(game, origPlayer)));
            }
        }
        BlindSelectionService.filterForBlindPositionSelection(
                game, origPlayer, buttons, factionChecker + "mahactBenedictionFrom_" + pos1);
        return buttons;
    }
}
