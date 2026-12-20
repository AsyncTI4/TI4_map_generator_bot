package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.service.emoji.FactionEmojis;

public final class AxisBreakthroughService {
    private static final String BORROWED = "axisBrokerageBorrowed_";

    private AxisBreakthroughService() {}

    @ButtonHandler("axisBrokerageUse")
    public static void use(ButtonInteractionEvent event, Game game, Player owner) {
        if (!owner.hasReadyBreakthrough("axisbt")) {
            MessageHelper.sendMessageToChannel(owner.getCardsInfoThread(), "_Arms Brokerage_ is not ready.");
            return;
        }
        Player target = game.getActivePlayer();
        if (target == null) {
            MessageHelper.sendMessageToChannel(
                    owner.getCardsInfoThread(), "There is no active player to receive a technology.");
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (String techId : owner.getTechs()) {
            TechnologyModel tech = Mapper.getTech(techId);
            if (tech != null && tech.isUnitUpgrade()) {
                buttons.add(Buttons.gray(
                        target.factionButtonChecker() + "axisBrokerageSelect_" + owner.getColor() + "|" + techId,
                        tech.getName(),
                        FactionEmojis.axis));
            }
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    owner.getCardsInfoThread(), "You do not own any unit upgrade technologies.");
            return;
        }
        BreakthroughCommandHelper.exhaustBreakthrough(owner, "axisbt");
        MessageHelper.sendMessageToChannelWithButtons(
                target.getCorrectChannel(),
                target.getRepresentation()
                        + ", choose a unit upgrade to treat as your own until the end of your turn with _Arms Brokerage_.",
                buttons);
        ButtonHelper.deleteTheOneButton(event);
    }

    @ButtonHandler("axisBrokerageSelect_")
    public static void select(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("axisBrokerageSelect_".length()).split("\\|", 2);
        Player owner = game.getPlayerFromColorOrFaction(parts[0]);
        TechnologyModel tech = parts.length == 2 ? Mapper.getTech(parts[1]) : null;
        if (owner == null
                || tech == null
                || !tech.isUnitUpgrade()
                || !owner.hasTech(parts[1])
                || !owner.hasUnlockedBreakthrough("axisbt")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    "That _Arms Brokerage_ selection is no longer available. Ask the owner to send a new prompt.");
            return;
        }
        if (player.hasTech(parts[1])) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + " already owns " + tech.getNameRepresentation() + ".");
            ButtonHelper.deleteMessage(event);
            return;
        }
        Set<String> oldTechs = new HashSet<>(player.getTechs());
        Set<String> oldUnits = new HashSet<>(player.getUnitsOwned());
        player.addTech(parts[1]);
        Set<String> addedTechs = new HashSet<>(player.getTechs());
        addedTechs.removeAll(oldTechs);
        Set<String> addedUnits = new HashSet<>(player.getUnitsOwned());
        addedUnits.removeAll(oldUnits);
        oldUnits.removeAll(player.getUnitsOwned());
        String record = parts[1] + "|" + String.join(",", addedTechs) + "|" + String.join(",", addedUnits) + "|"
                + String.join(",", oldUnits);
        String key = BORROWED + player.getColor();
        String previous = game.getStoredValue(key);
        game.setStoredValue(key, previous.isEmpty() ? record : previous + "\n" + record);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " is treating " + tech.getNameRepresentation()
                        + " as their own until the end of their turn with _Arms Brokerage_.");
        ButtonHelper.deleteMessage(event);
    }

    public static void returnBorrowedTechnologies(Game game, Player player) {
        String key = BORROWED + player.getColor();
        String saved = game.getStoredValue(key);
        if (saved.isEmpty()) return;
        game.removeStoredValue(key);
        List<String> records = new ArrayList<>(Arrays.asList(saved.split("\n")));
        Collections.reverse(records);
        for (String record : records) {
            String[] parts = record.split("\\|", -1);
            if (parts.length != 4) continue;
            for (String id : splitIds(parts[1])) {
                player.getTechs().remove(id);
                player.getExhaustedTechs().remove(id);
            }
            for (String id : splitIds(parts[2])) player.removeOwnedUnitByID(id);
            for (String id : splitIds(parts[3])) player.addOwnedUnitByID(id);
            TechnologyModel tech = Mapper.getTech(parts[0]);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing()
                            + " returned temporary access to "
                            + (tech == null ? parts[0] : tech.getNameRepresentation())
                            + " at the end of their turn (_Arms Brokerage_).");
        }
    }

    private static List<String> splitIds(String value) {
        return value.isEmpty() ? List.of() : Arrays.asList(value.split(","));
    }
}
