package ti4.discord.interactions.buttons.handlers.faction.discordantstars.cymiae;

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
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class CymiaeUnitHandler {
    private static final String OFFER_REPAIR = "cymiaeRevenantOffer_";
    private static final String REPAIR = "cymiaeRevenantRepair_";

    public static void addRevenantRepairButton(
            List<Button> buttons, Player player, Tile tile, UnitHolder combatHolder) {
        if (!player.hasUnit("cymiae_mech")) return;
        String planet = combatHolder instanceof Planet ? combatHolder.getName() : "any";
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + OFFER_REPAIR + tile.getPosition() + "|" + planet,
                "Repair Revenant (Round Start)",
                FactionEmojis.cymiae));
    }

    @ButtonHandler(OFFER_REPAIR)
    public static void offerRevenantRepair(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(OFFER_REPAIR.length()).split("\\|", 2);
        Tile tile = parts.length == 2 ? game.getTileByPosition(parts[0]) : null;
        if (tile == null || !player.hasUnit("cymiae_mech")) return;
        List<Button> buttons = new ArrayList<>();
        for (Planet planet : tile.getPlanetUnitHolders()) {
            if (!"any".equals(parts[1]) && !planet.getName().equals(parts[1])) continue;
            for (UnitKey key : planet.getUnitKeysForPlayer(player)) {
                if (key.unitType() == UnitType.Mech && planet.getDamagedUnitCount(key) > 0) {
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + REPAIR + tile.getPosition() + "|" + planet.getName(),
                            "Repair Revenant on " + planet.getName(),
                            FactionEmojis.cymiae));
                }
            }
        }
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                game.isFowMode() ? player.getCorrectChannel() : event.getMessageChannel(),
                player.getRepresentationNoPing() + ", you may repair a Revenant at the start of a ground combat round "
                        + "only if there are no other Revenant mechs on the planet."
                        + ("any".equals(parts[1]) ? " Choose a mech on the combat planet." : ""),
                buttons);
    }

    @ButtonHandler(REPAIR)
    public static void repairRevenant(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(REPAIR.length()).split("\\|", 2);
        Tile tile = parts.length == 2 ? game.getTileByPosition(parts[0]) : null;
        UnitHolder holder = tile == null ? null : tile.getUnitHolders().get(parts[1]);
        if (holder instanceof Planet && player.hasUnit("cymiae_mech")) {
            for (UnitKey key : holder.getUnitKeysForPlayer(player)) {
                if (key.unitType() != UnitType.Mech || holder.getDamagedUnitCount(key) < 1) continue;
                holder.removeDamagedUnit(key, 1);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.getRepresentationNoPing() + " repaired 1 Revenant on "
                                + Helper.getPlanetRepresentation(holder.getName(), game) + ".");
                ButtonHelper.deleteMessage(event);
                return;
            }
        }
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), "That damaged Revenant is no longer available.");
    }
}
