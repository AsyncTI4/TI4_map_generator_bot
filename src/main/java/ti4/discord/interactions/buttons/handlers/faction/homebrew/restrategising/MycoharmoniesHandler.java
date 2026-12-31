package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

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
import ti4.helpers.NewStuffHelper;
import ti4.helpers.Units.UnitKey;
import ti4.i18n.Lang;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
public class MycoharmoniesHandler {
    public static final String DISCOUNT = "mycoharmoniesDiscount";
    private static final String CHOOSE = "mycoharmoniesChoose";
    private static final String REMOVE = "mycoharmoniesRemove_";
    private static final String PROMPT =
            "Choose 1 of your structures to return to your reinforcements for _Mycoharmonies_.";

    public static Button paymentButton(Player player) {
        return Buttons.green(player.factionButtonChecker() + CHOOSE, "Use Mycoharmonies", FactionEmojis.Arborec);
    }

    private static List<Button> structureButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            for (UnitHolder holder : tile.getUnitHolders().values()) {
                for (UnitKey key : holder.getUnitKeys()) {
                    UnitModel unit = player.unitBelongsToPlayer(key) ? player.getUnitFromUnitKey(key) : null;
                    if (unit == null || !unit.getIsStructure() || holder.getUnitCount(key) < 1) continue;
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + REMOVE + tile.getPosition() + "|" + holder.getName() + "|"
                                    + key.asyncID(),
                            unit.localizedName(Lang.of(player)) + " in " + holder.getName() + " (" + tile.getPosition()
                                    + ")",
                            unit.getUnitEmoji()));
                }
            }
        }
        return buttons;
    }

    @ButtonHandler(CHOOSE)
    public static void choose(Game game, Player player, ButtonInteractionEvent event) {
        if (!player.hasTech("resarby") || player.getSpentThingsThisWindow().contains(DISCOUNT)) return;
        NewStuffHelper.sendPaginated(
                player.getCorrectChannel(),
                PROMPT,
                structureButtons(game, player),
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                player.factionButtonChecker() + REMOVE);
    }

    @ButtonHandler(REMOVE)
    public static void remove(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        if (!player.hasTech("resarby") || player.getSpentThingsThisWindow().contains(DISCOUNT)) return;
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                PROMPT,
                () -> structureButtons(game, player),
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                player.factionButtonChecker() + REMOVE)) return;
        String[] parts = buttonID.substring(REMOVE.length()).split("\\|", 3);
        Tile tile = parts.length == 3 ? game.getTileByPosition(parts[0]) : null;
        UnitHolder holder = tile == null ? null : tile.getUnitHolders().get(parts[1]);
        if (holder == null) return;
        for (UnitKey key : holder.getUnitKeys()) {
            UnitModel unit = player.unitBelongsToPlayer(key) ? player.getUnitFromUnitKey(key) : null;
            if (!key.asyncID().equals(parts[2])
                    || unit == null
                    || !unit.getIsStructure()
                    || holder.getUnitCount(key) < 1) continue;
            RemoveUnitService.removeUnit(event, tile, game, player, holder, key.unitType(), 1);
            player.addSpentThing(DISCOUNT);
            ButtonHelper.deleteMessage(event);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + " returned 1 " + unit.localizedName(Lang.of(player)) + " from "
                            + holder.getName()
                            + " to their reinforcements. Used _Mycoharmonies_ for a 3-resource discount.");
            return;
        }
        MessageHelper.sendEphemeralMessageToEventChannel(event, "That structure is no longer available.");
    }
}
