package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir;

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
import ti4.helpers.NewStuffHelper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class ChoirBreakthroughHandler {
    private static final String CENOTAPH_CIRCUIT = "choirbt";
    private static final String START = "choirCenotaphCircuit";
    private static final String SYSTEM = "choirCenotaphSystem_";
    private static final String UNIT = "choirCenotaphUnit_";
    private static final String COMBAT_REPAIR = "choirCenotaphCombatRepair_";

    public static void addCombatRepairButton(List<Button> buttons, Player player, Tile tile) {
        if (player.hasUnlockedBreakthrough(CENOTAPH_CIRCUIT)
                && tile != null
                && tile.getSpaceUnitHolder().getUnitKeys().stream()
                        .anyMatch(key -> player.unitBelongsToPlayer(key)
                                && tile.getSpaceUnitHolder().getDamagedUnitCount(key) > 0
                                && player.getUnitFromUnitKey(key) != null
                                && player.getUnitFromUnitKey(key).getIsShip())) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + COMBAT_REPAIR + tile.getPosition(),
                    "Repair Ship (Cenotaph Circuit)",
                    FactionEmojis.choir));
        }
    }

    @ButtonHandler(COMBAT_REPAIR)
    public static void combatRepair(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] values = buttonID.substring(COMBAT_REPAIR.length()).split("\\|", 2);
        Tile tile = game.getTileByPosition(values[0]);
        if (tile == null || !player.hasUnlockedBreakthrough(CENOTAPH_CIRCUIT)) return;
        UnitHolder space = tile.getSpaceUnitHolder();
        if (values.length == 1) {
            List<Button> buttons = new ArrayList<>();
            for (UnitKey key : space.getUnitKeys()) {
                UnitModel unit = player.getUnitFromUnitKey(key);
                if (player.unitBelongsToPlayer(key)
                        && unit != null
                        && unit.getIsShip()
                        && space.getDamagedUnitCount(key) > 0) {
                    buttons.add(Buttons.gray(
                            player.factionButtonChecker() + COMBAT_REPAIR + tile.getPosition() + "|" + key.asyncID(),
                            "Repair " + unit.getName()));
                }
            }
            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    player.getRepresentationNoPing() + ", choose a ship to repair with _Cenotaph Circuit_:",
                    buttons);
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        UnitKey key = findUnitKey(space, player, values[1]);
        if (key == null || space.getDamagedUnitCount(key) < 1) return;
        UnitModel unit = player.getUnitFromUnitKey(key);
        if (unit == null || !unit.getIsShip()) return;
        space.removeDamagedUnit(key, 1);
        ChoirUnitHandler.offerLastPassageInfantry(game, player, tile, key);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationNoPing() + " repaired 1 " + unit.getName() + " with _Cenotaph Circuit_.");
        ButtonHelper.deleteMessage(event);
    }

    public static Button getCenotaphCircuitButton(Game game, Player player) {
        if (!canUseCenotaphCircuit(game, player)) {
            return null;
        }
        return Buttons.gray(player.factionButtonChecker() + START, "Use Cenotaph Circuit", FactionEmojis.choir);
    }

    @ButtonHandler(START)
    public static void startCenotaphCircuit(ButtonInteractionEvent event, Game game, Player player) {
        if (!canUseCenotaphCircuit(game, player)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        List<Button> buttons = new ArrayList<>();
        if (!getEligibleSystems(game, player, true).isEmpty()) {
            buttons.add(Buttons.gray(player.factionButtonChecker() + SYSTEM + "repair|2", "Repair Ships"));
        }
        if (!getEligibleSystems(game, player, false).isEmpty()) {
            buttons.add(Buttons.gray(player.factionButtonChecker() + SYSTEM + "damage|2", "Damage Ships"));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationNoPing()
                        + ", please choose whether to repair or damage ships with _Cenotaph Circuit_.",
                buttons);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler(SYSTEM)
    public static void selectCenotaphCircuitSystem(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] values = buttonID.substring(SYSTEM.length()).split("\\|", 3);
        if (values.length < 2) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        boolean repair = "repair".equals(values[0]);
        int remaining = parseRemaining(values[1]);
        if (remaining < 1
                || (!repair && !"damage".equals(values[0]))
                || !canResolveCenotaphCircuit(player, remaining)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<Tile> systems = getEligibleSystems(game, player, repair);
        String message = player.getRepresentationNoPing() + ", please choose a system for _Cenotaph Circuit_.";
        String prefix = player.factionButtonChecker() + SYSTEM + values[0] + "|" + remaining + "|";
        List<Button> buttons = getSystemButtons(game, player, systems, values[0], remaining);
        if (NewStuffHelper.checkAndHandlePaginationChange(
                event, event.getMessageChannel(), buttons, message, prefix, buttonID)) {
            return;
        }
        if (values.length < 3) {
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(), message, NewStuffHelper.buttonPagination(buttons, prefix, 0));
            ButtonHelper.deleteMessage(event);
            return;
        }

        Tile tile = game.getTileByPosition(values[2]);
        if (tile == null || !systems.contains(tile)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        sendUnitButtons(event, game, player, tile, values[0], remaining);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(UNIT)
    public static void resolveCenotaphCircuitUnit(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] values = buttonID.substring(UNIT.length()).split("\\|", 5);
        if (values.length < 4) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        boolean repair = "repair".equals(values[0]);
        int remaining = parseRemaining(values[1]);
        Tile tile = game.getTileByPosition(values[2]);
        List<Button> buttons = tile == null ? List.of() : getUnitButtons(player, tile, repair, remaining);
        String message = tile == null
                ? "Please choose a ship for _Cenotaph Circuit_."
                : Msg.of("homebrew.choirBreakthrough.pleaseChooseAShipInFor")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .build(game);
        String prefix = player.factionButtonChecker() + UNIT + values[0] + "|" + remaining + "|" + values[2] + "|";
        if (NewStuffHelper.checkAndHandlePaginationChange(
                event, event.getMessageChannel(), buttons, message, prefix, buttonID)) {
            return;
        }
        if (values.length < 5 || !canResolveCenotaphCircuit(player, remaining)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        UnitHolder unitHolder = tile == null ? null : tile.getUnitHolders().get(values[3]);
        UnitKey unitKey = findUnitKey(unitHolder, player, values[4]);
        UnitModel unit = unitKey == null ? null : player.getUnitFromUnitKey(unitKey);
        if (unitHolder == null || unit == null || !isEligibleState(unitHolder, unitKey, unit, repair)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        if (remaining == 2) {
            BreakthroughCommandHelper.exhaustBreakthrough(player, CENOTAPH_CIRCUIT);
        }
        if (repair) {
            unitHolder.removeDamagedUnit(unitKey, 1);
            ChoirUnitHandler.offerLastPassageInfantry(game, player, tile, unitKey);
        } else {
            unitHolder.addDamagedUnit(unitKey, 1);
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " " + (repair ? "repaired" : "damaged") + " 1 " + unit.getName()
                        + " with _Cenotaph Circuit_.");
        if (remaining > 1 && !getEligibleSystems(game, player, repair).isEmpty()) {
            sendSystemButtons(event, game, player, repair ? "repair" : "damage", remaining - 1);
        }
        ButtonHelper.deleteMessage(event);
    }

    private static boolean canUseCenotaphCircuit(Game game, Player player) {
        return game != null
                && player != null
                && player.hasReadyBreakthrough(CENOTAPH_CIRCUIT)
                && (!getEligibleSystems(game, player, true).isEmpty()
                        || !getEligibleSystems(game, player, false).isEmpty());
    }

    private static boolean canResolveCenotaphCircuit(Player player, int remaining) {
        return player.hasUnlockedBreakthrough(CENOTAPH_CIRCUIT)
                && (remaining == 1 || player.hasReadyBreakthrough(CENOTAPH_CIRCUIT));
    }

    private static List<Tile> getEligibleSystems(Game game, Player player, boolean repair) {
        return game.getTileMap().values().stream()
                .filter(tile -> !getUnitButtons(player, tile, repair, 2).isEmpty())
                .sorted(Comparator.comparing(Tile::getPosition))
                .toList();
    }

    private static List<Button> getSystemButtons(
            Game game, Player player, List<Tile> systems, String mode, int remaining) {
        return systems.stream()
                .map(tile -> Buttons.gray(
                        player.factionButtonChecker() + SYSTEM + mode + "|" + remaining + "|" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .toList();
    }

    private static void sendSystemButtons(
            ButtonInteractionEvent event, Game game, Player player, String mode, int remaining) {
        boolean repair = "repair".equals(mode);
        String message = player.getRepresentationNoPing() + ", please choose another system for _Cenotaph Circuit_.";
        String prefix = player.factionButtonChecker() + SYSTEM + mode + "|" + remaining + "|";
        List<Button> buttons =
                getSystemButtons(game, player, getEligibleSystems(game, player, repair), mode, remaining);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), message, NewStuffHelper.buttonPagination(buttons, prefix, 0));
    }

    private static void sendUnitButtons(
            ButtonInteractionEvent event, Game game, Player player, Tile tile, String mode, int remaining) {
        boolean repair = "repair".equals(mode);
        String message = Msg.of("homebrew.choirBreakthrough.pleaseChooseAShipInFor")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("system", tile.getRepresentationForButtons(game, player))
                .build(game);
        String prefix = player.factionButtonChecker() + UNIT + mode + "|" + remaining + "|" + tile.getPosition() + "|";
        List<Button> buttons = getUnitButtons(player, tile, repair, remaining);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), message, NewStuffHelper.buttonPagination(buttons, prefix, 0));
    }

    private static List<Button> getUnitButtons(Player player, Tile tile, boolean repair, int remaining) {
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
            for (UnitKey unitKey : unitHolder.getUnitKeys()) {
                if (!player.unitBelongsToPlayer(unitKey)) {
                    continue;
                }
                UnitModel unit = player.getUnitFromUnitKey(unitKey);
                if (unit != null && isEligibleState(unitHolder, unitKey, unit, repair)) {
                    buttons.add(Buttons.gray(
                            player.factionButtonChecker() + UNIT + (repair ? "repair" : "damage") + "|" + remaining
                                    + "|" + tile.getPosition() + "|" + unitHolder.getName() + "|" + unitKey.asyncID(),
                            unit.getName() + " (" + (repair ? "Damaged" : "Undamaged") + ")"));
                }
            }
        }
        buttons.sort(Comparator.comparing(Button::getLabel));
        return buttons;
    }

    private static UnitKey findUnitKey(UnitHolder unitHolder, Player player, String asyncID) {
        if (unitHolder == null) {
            return null;
        }
        return unitHolder.getUnitKeys().stream()
                .filter(player::unitBelongsToPlayer)
                .filter(unitKey -> unitKey.asyncID().equals(asyncID))
                .findFirst()
                .orElse(null);
    }

    private static boolean isEligibleState(UnitHolder unitHolder, UnitKey unitKey, UnitModel unit, boolean repair) {
        if (!Boolean.TRUE.equals(unit.getIsShip())) {
            return false;
        }
        if (repair) {
            return unitHolder.getDamagedUnitCount(unitKey) > 0;
        }
        return Boolean.TRUE.equals(unit.getSustainDamage())
                && unitHolder.getUnitCount(unitKey) > unitHolder.getDamagedUnitCount(unitKey);
    }

    private static int parseRemaining(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
