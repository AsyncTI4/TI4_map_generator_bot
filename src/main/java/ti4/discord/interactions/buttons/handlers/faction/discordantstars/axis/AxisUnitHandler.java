package ti4.discord.interactions.buttons.handlers.faction.discordantstars.axis;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.contest.replay.core.CombatRollPayload;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornUnitHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.Units.UnitKey;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.combat.CombatRollType;
import ti4.service.franken.FrankenUnitService;

@UtilityClass
public class AxisUnitHandler {
    private static final String FLAGSHIP = "axis_flagship";
    private static final String REPAIR = "axisFlagshipRepair_";

    public static void offerFlagshipRepair(
            GenericInteractionCreateEvent event,
            Game game,
            Player player,
            Tile tile,
            UnitHolder combatHolder,
            CombatRollType rollType,
            CombatRollPayload payload) {
        if (rollType != CombatRollType.combatround
                || !Constants.SPACE.equalsIgnoreCase(combatHolder.getName())
                || payload.unitRolls().stream()
                        .noneMatch(roll -> roll.hits() > 0
                                && (FLAGSHIP.equals(roll.unitId())
                                        || (FrankenUnitService.isDuplicateUnitCombiningEnabled(player)
                                                && player.ownsUnit(FLAGSHIP)
                                                && "fs".equals(roll.asyncId()))))) {
            return;
        }
        boolean otherDamagedShip = false;
        for (UnitHolder holder : tile.getUnitHolders().values()) {
            for (UnitKey key : holder.getUnitKeys()) {
                if (!player.unitBelongsToPlayer(key) || holder.getDamagedUnitCount(key) < 1) continue;
                UnitModel unit = player.getUnitFromUnitKey(key);
                if (unit == null || !unit.getIsShip()) continue;
                boolean axisFlagship = FLAGSHIP.equals(unit.getId())
                        || (FrankenUnitService.isDuplicateUnitCombiningEnabled(player)
                                && player.ownsUnit(FLAGSHIP)
                                && "fs".equals(key.asyncID()));
                if (!axisFlagship || holder.getDamagedUnitCount(key) > 1) otherDamagedShip = true;
            }
        }
        if (!otherDamagedShip) return;
        NewStuffHelper.sendPaginated(
                game.isFowMode() ? player.getCorrectChannel() : event.getMessageChannel(),
                repairMessage(player),
                getRepairButtons(player, tile),
                List.of(Buttons.red(player.factionButtonChecker() + "deleteButtons", "Decline")),
                player.factionButtonChecker() + REPAIR + tile.getPosition() + "|");
    }

    private static String repairMessage(Player player) {
        return player.getRepresentationNoPing()
                + ", _Bearer of Heavens_ produced a hit. You may repair 1 of your damaged ships in this system.";
    }

    private static List<Button> getRepairButtons(Player player, Tile tile) {
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder holder : tile.getUnitHolders().values()) {
            for (UnitKey key : holder.getUnitKeys()) {
                if (!player.unitBelongsToPlayer(key) || holder.getDamagedUnitCount(key) < 1) continue;
                UnitModel unit = player.getUnitFromUnitKey(key);
                if (unit == null || !unit.getIsShip()) continue;
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + REPAIR + tile.getPosition() + "|" + holder.getName() + "|"
                                + key.asyncID(),
                        "Repair " + unit.getName(),
                        unit.getUnitEmoji()));
            }
        }
        return buttons;
    }

    @ButtonHandler(REPAIR)
    private static void repairFlagshipTarget(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(REPAIR.length()).split("\\|", 3);
        Tile tile = parts.length > 0 ? game.getTileByPosition(parts[0]) : null;
        if (tile != null
                && NewStuffHelper.turnPage(
                        event,
                        buttonID,
                        repairMessage(player),
                        () -> getRepairButtons(player, tile),
                        List.of(Buttons.red(player.factionButtonChecker() + "deleteButtons", "Decline")),
                        player.factionButtonChecker() + REPAIR + tile.getPosition() + "|")) return;
        UnitHolder holder =
                tile == null || parts.length != 3 ? null : tile.getUnitHolders().get(parts[1]);
        if (holder != null) {
            for (UnitKey key : holder.getUnitKeys()) {
                if (!player.unitBelongsToPlayer(key)
                        || !key.asyncID().equals(parts[2])
                        || holder.getDamagedUnitCount(key) < 1) continue;
                UnitModel unit = player.getUnitFromUnitKey(key);
                if (unit == null || !unit.getIsShip()) continue;
                tile.removeUnitDamage(holder.getName(), key, 1);
                StonebornUnitHandler.syncMobileMountainDamage(game, player, key);
                MessageHelper.sendMessageToChannel(
                        game.isFowMode() ? player.getCorrectChannel() : event.getMessageChannel(),
                        player.getRepresentationNoPing() + " repaired 1 " + unit.getName()
                                + " with _Bearer of Heavens_.");
                ButtonHelper.deleteMessage(event);
                return;
            }
        }
        MessageHelper.sendEphemeralMessageToEventChannel(event, "That ship is no longer available to repair.");
        ButtonHelper.deleteMessage(event);
    }
}
