package ti4.discord.interactions.buttons.handlers.faction.discordantstars.tnelis;

import java.util.ArrayList;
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
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.leader.CommanderUnlockCheckService;

@UtilityClass
public class TnelisTechHandler {
    public static void addCombatButton(List<Button> buttons, Player player, Tile tile) {
        if (player == null
                || tile == null
                || !player.hasTech("dstnely")
                || freshMechHolders(player, tile).isEmpty()) return;
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + "tnelisFlightChooseMech_" + tile.getPosition(),
                "Use Daedalon Flight System (Round End)",
                FactionEmojis.tnelis));
    }

    private static List<UnitHolder> freshMechHolders(Player player, Tile tile) {
        UnitKey mech = Units.getUnitKey(UnitType.Mech, player.getColorID());
        return tile.getUnitHolders().values().stream()
                .filter(holder -> holder.getUnitCount(mech) > holder.getDamagedUnitCount(mech))
                .toList();
    }

    @ButtonHandler("tnelisFlightChooseMech_")
    public static void chooseMech(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.substring("tnelisFlightChooseMech_".length()));
        if (tile == null || !player.hasTech("dstnely")) return;
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder holder : freshMechHolders(player, tile)) {
            String location =
                    "space".equals(holder.getName()) ? "space" : Helper.getPlanetRepresentation(holder.getName(), game);
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "tnelisFlightDamage_" + tile.getPosition() + "|" + holder.getName(),
                    "Damage 1 Mech on " + location,
                    UnitEmojis.mech));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "You have no undamaged mechs in this system.");
            return;
        }
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationNoPing()
                        + ", choose 1 undamaged mech to damage using _Daedalon Flight System_.",
                buttons);
    }

    @ButtonHandler("tnelisFlightDamage_")
    public static void damageMech(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("tnelisFlightDamage_".length()).split("\\|", 2);
        Tile tile = game.getTileByPosition(parts[0]);
        UnitHolder holder =
                tile == null || parts.length < 2 ? null : tile.getUnitHolders().get(parts[1]);
        UnitKey mech = Units.getUnitKey(UnitType.Mech, player.getColorID());
        if (holder == null
                || !player.hasTech("dstnely")
                || holder.getUnitCount(mech) <= holder.getDamagedUnitCount(mech)) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "That undamaged mech is no longer available.");
            return;
        }
        holder.addDamagedUnit(mech, 1);
        CommanderUnlockCheckService.checkPlayer(player, "ponthous");
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationNoPing() + " damaged 1 " + UnitEmojis.mech
                        + " using _Daedalon Flight System_.");
        List<Button> buttons = targetButtons(game, player, tile);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), "There are no eligible ships to assign the hit to.");
        } else {
            NewStuffHelper.sendPaginated(
                    event.getMessageChannel(),
                    targetMessage(player),
                    buttons,
                    List.of(),
                    player.factionButtonChecker() + "tnelisFlightHit_" + tile.getPosition() + "|");
        }
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> targetButtons(Game game, Player player, Tile tile) {
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder holder : tile.getUnitHolders().values()) {
            for (UnitKey key : holder.getUnitKeys()) {
                if (player.unitBelongsToPlayer(key)
                        || (key.unitType() != UnitType.Cruiser
                                && key.unitType() != UnitType.Dreadnought
                                && key.unitType() != UnitType.Destroyer)) continue;
                Player target = game.getPlayerFromColorOrFaction(key.getColor());
                UnitModel unit = target == null ? null : target.getUnitFromUnitKey(key);
                if (unit == null || !unit.getIsShip()) continue;
                for (UnitState state : UnitState.values()) {
                    if (holder.getUnitCountForState(key, state) < 1) continue;
                    String owner =
                            game.isFowMode() ? target.getColorIfCanSeeStats(player) : target.getFactionNameOrColor();
                    String stateName = state.humanDescr().isEmpty() ? "" : state.humanDescr() + " ";
                    buttons.add(Buttons.red(
                            player.factionButtonChecker() + "tnelisFlightHit_" + tile.getPosition() + "|"
                                    + target.getColor() + "|" + key.asyncID() + "|" + state.name() + "|"
                                    + holder.getName(),
                            "Hit " + owner + " " + stateName + unit.getName()
                                    + ("space".equals(holder.getName())
                                            ? ""
                                            : " on " + Helper.getPlanetRepresentation(holder.getName(), game)),
                            unit.getUnitEmoji()));
                }
            }
        }
        return buttons;
    }

    private static String targetMessage(Player player) {
        return player.getRepresentationNoPing() + ", choose a cruiser, dreadnought, or destroyer to assign 1 hit.";
    }

    @ButtonHandler("tnelisFlightHit_")
    public static void assignHit(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("tnelisFlightHit_".length()).split("\\|", 5);
        Tile tile = parts.length > 0 ? game.getTileByPosition(parts[0]) : null;
        if (tile != null
                && NewStuffHelper.turnPage(
                        event,
                        buttonID,
                        targetMessage(player),
                        () -> targetButtons(game, player, tile),
                        List.of(),
                        player.factionButtonChecker() + "tnelisFlightHit_" + tile.getPosition() + "|")) return;
        Player target = parts.length == 5 ? game.getPlayerFromColorOrFaction(parts[1]) : null;
        UnitState state = parts.length == 5 ? Units.findUnitState(parts[3]) : null;
        UnitKey key = target == null ? null : Units.getUnitKey(parts[2], target.getColorID());
        UnitHolder holder =
                tile == null || parts.length != 5 ? null : tile.getUnitHolders().get(parts[4]);
        if (target == null
                || target == player
                || state == null
                || key == null
                || holder == null
                || (key.unitType() != UnitType.Cruiser
                        && key.unitType() != UnitType.Dreadnought
                        && key.unitType() != UnitType.Destroyer)
                || holder.getUnitCountForState(key, state) < 1) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "That ship is no longer available.");
            return;
        }
        UnitModel unit = target.getUnitFromUnitKey(key);
        if (unit == null || !unit.getIsShip()) return;
        List<Button> buttons = new ArrayList<>();
        Button destroy = ButtonHelper.buildAssignHitButton(target, tile, holder, state, key, 1, false);
        buttons.add(destroy.withCustomId(destroy.getCustomId() + "deleteThisMessage"));
        if (!state.isDamaged() && ButtonHelper.unitCanSustainDamage(game, target, tile, unit)) {
            Button sustain = ButtonHelper.buildAssignHitButton(target, tile, holder, state, key, 1, true);
            buttons.add(sustain.withCustomId(sustain.getCustomId() + "deleteThisMessage"));
        }
        buttons.add(Buttons.cancelTheHit(Lang.forCorrectChannel(target)));
        String targetMessage =
                "One of your " + unit.getName() + " units has been assigned a hit by _Daedalon Flight System_.";
        String actorMessage = game.isFowMode()
                ? "A hit was assigned to the selected ship using _Daedalon Flight System_."
                : target.getRepresentationNoPing() + ", " + targetMessage;
        FoWHelper.sendButtonsToAffected(game, event.getMessageChannel(), target, actorMessage, targetMessage, buttons);
        ButtonHelper.deleteMessage(event);
    }
}
