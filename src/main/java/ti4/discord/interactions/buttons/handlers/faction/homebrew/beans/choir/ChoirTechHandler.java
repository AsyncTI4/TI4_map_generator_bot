package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir;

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
import ti4.helpers.NewStuffHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.service.combat.StartCombatService;
import ti4.service.emoji.TechEmojis;

@UtilityClass
public class ChoirTechHandler {
    private static final String ECHO_LAMENT = "bechoirrlament";
    private static final String ECHO_REQUIEM = "bechoirrrequiem";
    private static final String TOMB_DISCOUNT = "choirTombResonanceDiscount_";
    private static final String ECHO_START = "choirEchoStart_";
    private static final String ECHO_TARGET = "choirEchoTarget_";
    private static final String ECHO_HIT = "choirEchoHit_";
    private static final String DREAD_PRODUCTION = "choirDreadProduction_";

    public static void addDreadnoughtProductionButtons(List<Button> buttons, Game game, Player player, Tile tile) {
        if (tile == null
                || !(player.hasUnit("choir_dreadnought")
                        || player.hasUnit("choir_dreadnought2lament")
                        || player.hasUnit("choir_dreadnought2requiem")
                        || player.hasUnit("choir_dreadnought2"))) {
            return;
        }
        int count = player.getCurrentProducedUnits().entrySet().stream()
                .filter(entry -> "dn".equals(entry.getKey().split("_")[0]))
                .mapToInt(java.util.Map.Entry::getValue)
                .sum();
        game.removeStoredValue(getTombDiscountKey(player));
        for (int i = 0; i < count; i++) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + DREAD_PRODUCTION + tile.getPosition() + "|" + i,
                    "Damage Produced Dreadnought to Reduce Cost"));
        }
    }

    @ButtonHandler(DREAD_PRODUCTION)
    public static void damageProducedDreadnought(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] values = buttonID.substring(DREAD_PRODUCTION.length()).split("\\|", 2);
        Tile tile = game.getTileByPosition(values[0]);
        if (tile == null) return;
        UnitHolder holder = tile.getSpaceUnitHolder();
        UnitKey key = holder.getUnitKeys().stream()
                .filter(player::unitBelongsToPlayer)
                .filter(unit -> unit.unitType() == UnitType.Dreadnought)
                .filter(unit -> availableUndamagedShips(holder, unit) > 0)
                .findFirst()
                .orElse(null);
        if (key == null
                || game.getStoredValue("producedUnitCostFor" + player.getFaction())
                        .isBlank()) return;
        holder.addDamagedUnit(key, 1);
        reduceProductionPaymentCost(game, player);
        if (!player.hasUnit("choir_dreadnought")) reduceProductionPaymentCost(game, player);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + " damaged a produced dreadnought to reduce its cost with _Last Passage_.");
        ButtonHelper.deleteTheOneButton(event);
    }

    public static void addOblivionsEchoCombatButton(
            List<Button> buttons, Game game, Player player, Player opponent, Tile tile) {
        if (buttons == null || game == null || player == null || opponent == null || tile == null) {
            return;
        }
        String side = getEchoSide(player);
        if (side == null) {
            return;
        }
        buttons.add(Buttons.red(
                player.factionButtonChecker() + ECHO_START + tile.getPosition() + "|"
                        + FoWHelper.factionOrColorForButtonId(opponent) + "|" + side,
                "Use Oblivion's Echo",
                TechEmojis.WarfareTech));
    }

    @ButtonHandler(ECHO_START)
    public static void startOblivionsEcho(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] payload = buttonID.substring(ECHO_START.length()).split("\\|", 3);
        Tile tile = payload.length == 3 ? game.getTileByPosition(payload[0]) : null;
        Player opponent = payload.length == 3 ? game.getPlayerFromColorOrFaction(payload[1]) : null;
        String side = getEchoSide(player);
        StartCombatService.CurrentCombat combat = StartCombatService.getCurrentCombat(game);
        if (tile == null
                || opponent == null
                || side == null
                || opponent != getCombatOpponent(game, player, combat, tile)) {
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        List<Button> buttons = getEchoTargets(game, player, opponent, tile, side);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("homebrew.choirTech.thereNoEligibleShipsOblivion").build(game));
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationNoPing()
                        + " used _Oblivion's Echo_. Choose a ship to "
                        + (ECHO_REQUIEM.equals(side) ? "repair." : "damage."),
                buttons);
    }

    @ButtonHandler(ECHO_TARGET)
    public static void resolveOblivionsEcho(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] payload = buttonID.substring(ECHO_TARGET.length()).split("\\|", 5);
        Tile tile = payload.length == 5 ? game.getTileByPosition(payload[0]) : null;
        UnitHolder holder = tile == null ? null : tile.getSpaceUnitHolder();
        UnitKey target = holder == null || payload.length != 5 ? null : getUnitKey(holder, payload[2], payload[3]);
        Player opponent = payload.length != 5 ? null : game.getPlayerFromColorOrFaction(payload[1]);
        String side = payload.length == 5 ? payload[4] : null;
        boolean requiem = ECHO_REQUIEM.equals(side);
        StartCombatService.CurrentCombat combat = StartCombatService.getCurrentCombat(game);
        if (tile == null
                || holder == null
                || target == null
                || opponent == null
                || !isEchoSide(side)
                || !side.equals(getEchoSide(player))
                || opponent != getCombatOpponent(game, player, combat, tile)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (opponent == player) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        UnitModel targetModel = getUnitModel(game, target);
        if (!isShip(targetModel, target)
                || (!requiem
                        && (!unitBelongsToPlayer(opponent, target)
                                || targetModel == null
                                || !targetModel.getSustainDamage()))) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (requiem) {
            if (holder.getDamagedUnitCount(target) < 1) {
                ButtonHelper.deleteMessage(event);
                return;
            }
            holder.removeDamagedUnit(target, 1);
            ChoirUnitHandler.offerLastPassageInfantry(game, player, tile, target);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentationNoPing() + " repaired 1 " + getUnitName(targetModel, target)
                            + " with _Oblivion's Echo_ and produced 1 hit.");
            List<Button> buttons = getEchoHitTargets(player, opponent, tile);
            if (!buttons.isEmpty()) {
                NewStuffHelper.sendPaginated(
                        event.getMessageChannel(),
                        player.getRepresentationNoPing()
                                + ", choose an opposing ship to assign the hit from _Oblivion's Echo_:",
                        buttons,
                        List.of(),
                        player.factionButtonChecker() + ECHO_HIT + tile.getPosition() + "|"
                                + FoWHelper.factionOrColorForButtonId(opponent) + "|");
            }
        } else {
            if (availableUndamagedShips(holder, target) < 1) {
                ButtonHelper.deleteMessage(event);
                return;
            }
            holder.addDamagedUnit(target, 1);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentationNoPing() + " damaged 1 " + getUnitName(targetModel, target)
                            + " with _Oblivion's Echo_.");
        }
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> getEchoHitTargets(Player player, Player opponent, Tile tile) {
        List<Button> buttons = new ArrayList<>();
        UnitHolder space = tile.getSpaceUnitHolder();
        for (UnitKey key : space.getUnitKeys()) {
            if (!opponent.unitBelongsToPlayer(key)) continue;
            UnitModel unit = opponent.getUnitFromUnitKey(key);
            if (unit == null || !unit.getIsShip()) continue;
            for (UnitState state : UnitState.values()) {
                if (space.getUnitCountForState(key, state) < 1) continue;
                buttons.add(Buttons.red(
                        player.factionButtonChecker() + ECHO_HIT + tile.getPosition() + "|"
                                + FoWHelper.factionOrColorForButtonId(opponent) + "|" + key.asyncID() + "|"
                                + state.name(),
                        "Assign Hit to " + unit.getName() + (state == UnitState.none ? "" : " (" + state.name() + ")"),
                        unit.getUnitEmoji()));
            }
        }
        return buttons;
    }

    @ButtonHandler(ECHO_HIT)
    public static void assignEchoHit(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] values = buttonID.substring(ECHO_HIT.length()).split("\\|", 4);
        Tile tile = values.length > 0 ? game.getTileByPosition(values[0]) : null;
        Player opponent = values.length > 1 ? game.getPlayerFromColorOrFaction(values[1]) : null;
        if (tile == null || opponent == null) return;
        String message = player.getRepresentationNoPing()
                + ", choose an opposing ship to assign the hit from _Oblivion's Echo_:";
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                message,
                () -> getEchoHitTargets(player, opponent, tile),
                List.of(),
                player.factionButtonChecker() + ECHO_HIT + tile.getPosition() + "|"
                        + FoWHelper.factionOrColorForButtonId(opponent) + "|")) return;
        if (values.length != 4
                || opponent != getCombatOpponent(game, player, StartCombatService.getCurrentCombat(game), tile)) return;
        UnitState state = Units.findUnitState(values[3]);
        UnitKey key = Units.getUnitKey(values[2], opponent.getColorID());
        UnitHolder space = tile.getSpaceUnitHolder();
        UnitModel unit = key == null ? null : opponent.getUnitFromUnitKey(key);
        if (state == null || unit == null || !unit.getIsShip() || space.getUnitCountForState(key, state) < 1) return;
        List<Button> buttons = new ArrayList<>();
        Button destroy = ButtonHelper.buildAssignHitButton(opponent, tile, space, state, key, 1, false);
        buttons.add(destroy.withCustomId(destroy.getCustomId() + "deleteThisMessage"));
        if (!state.isDamaged() && ButtonHelper.unitCanSustainDamage(game, opponent, tile, unit)) {
            Button sustain = ButtonHelper.buildAssignHitButton(opponent, tile, space, state, key, 1, true);
            buttons.add(sustain.withCustomId(sustain.getCustomId() + "deleteThisMessage"));
        }
        buttons.add(Buttons.cancelTheHit(Lang.of(opponent)));
        String targetMessage = opponent.getRepresentationNoPing()
                + ", 1 hit from _Oblivion's Echo_ was assigned to your " + unit.getName() + ".";
        String actorMessage = game.isFowMode() ? "A hit from _Oblivion's Echo_ was assigned." : targetMessage;
        FoWHelper.sendButtonsToAffected(
                game, event.getMessageChannel(), opponent, actorMessage, targetMessage, buttons);
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> getEchoTargets(Game game, Player player, Player opponent, Tile tile, String side) {
        if (side == null) {
            return List.of();
        }
        boolean requiem = ECHO_REQUIEM.equals(side);
        List<Button> buttons = new ArrayList<>();
        UnitHolder holder = tile.getSpaceUnitHolder();
        for (UnitKey unitKey : holder.getUnitKeys()) {
            UnitModel unit = getUnitModel(game, unitKey);
            boolean eligible = requiem
                    ? unitBelongsToPlayer(player, unitKey)
                            && isShip(unit, unitKey)
                            && holder.getDamagedUnitCount(unitKey) > 0
                    : unitBelongsToPlayer(opponent, unitKey)
                            && isShip(unit, unitKey)
                            && unit != null
                            && unit.getSustainDamage()
                            && availableUndamagedShips(holder, unitKey) > 0;
            if (!eligible) {
                continue;
            }
            addEchoTarget(buttons, player, opponent, tile, unitKey, unit, side);
        }
        return buttons;
    }

    private static void addEchoTarget(
            List<Button> buttons,
            Player player,
            Player opponent,
            Tile tile,
            UnitKey unitKey,
            UnitModel unit,
            String side) {
        buttons.add(Buttons.red(
                player.factionButtonChecker() + ECHO_TARGET + tile.getPosition() + "|"
                        + FoWHelper.factionOrColorForButtonId(opponent) + "|" + unitKey.asyncID() + "|"
                        + unitKey.colorID() + "|" + side,
                (ECHO_REQUIEM.equals(side) ? "Repair " : "Damage ") + getUnitName(unit, unitKey),
                TechEmojis.WarfareTech));
    }

    private static boolean unitBelongsToPlayer(Player player, UnitKey unitKey) {
        return player.getColor().equals(unitKey.getColor());
    }

    private static boolean isShip(UnitModel unit, UnitKey unitKey) {
        return (unit != null && unit.getIsShip())
                || switch (unitKey.unitType()) {
                    case Fighter, Destroyer, Cruiser, Carrier, Dreadnought, Flagship, Warsun, Deep -> true;
                    default -> false;
                };
    }

    private static String getUnitName(UnitModel unit, UnitKey unitKey) {
        return unit == null ? unitKey.humanReadableName() : unit.getName();
    }

    private static UnitModel getUnitModel(Game game, UnitKey unitKey) {
        UnitModel unit = game.getUnitFromUnitKey(unitKey);
        if (unit != null) {
            return unit;
        }
        unit = Mapper.getUnit(unitKey.asyncID());
        return unit == null ? Mapper.getUnit(unitKey.unitType().plainName()) : unit;
    }

    private static Player getCombatOpponent(
            Game game, Player player, StartCombatService.CurrentCombat combat, Tile tile) {
        if (combat == null
                || !tile.getPosition().equals(combat.tilePosition())
                || !combat.factions().contains(player.getFaction())) {
            return null;
        }
        return combat.factions().stream()
                .filter(faction -> !faction.equals(player.getFaction()))
                .map(game::getPlayerFromColorOrFaction)
                .filter(other -> other != null && other != player)
                .findFirst()
                .orElse(null);
    }

    private static UnitKey getUnitKey(UnitHolder holder, String asyncId, String colorId) {
        return holder.getUnitKeys().stream()
                .filter(unitKey ->
                        unitKey.asyncID().equals(asyncId) && unitKey.colorID().equals(colorId))
                .findFirst()
                .orElse(null);
    }

    private static int availableUndamagedShips(UnitHolder holder, UnitKey unitKey) {
        return holder.getUnitCount(unitKey) - holder.getDamagedUnitCount(unitKey);
    }

    private static int reduceProductionPaymentCost(Game game, Player player) {
        int currentCost;
        try {
            currentCost = Integer.parseInt(game.getStoredValue("producedUnitCostFor" + player.getFaction()));
        } catch (NumberFormatException e) {
            return 0;
        }
        int reducedCost = Math.max(0, currentCost - 1);
        game.setStoredValue("producedUnitCostFor" + player.getFaction(), Integer.toString(reducedCost));
        game.setStoredValue(
                getTombDiscountKey(player), Integer.toString(getTombResonanceProductionDiscount(game, player) + 1));
        player.setTotalExpenses(Math.max(0, player.getTotalExpenses() - 1));
        return reducedCost;
    }

    public static int getTombResonanceProductionDiscount(Game game, Player player) {
        try {
            return Integer.parseInt(game.getStoredValue(getTombDiscountKey(player)));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static void clearTombResonanceProductionContext(Game game, Player player) {
        game.removeStoredValue(getTombDiscountKey(player));
    }

    private static String getEchoSide(Player player) {
        return player.hasTech(ECHO_LAMENT) ? ECHO_LAMENT : player.hasTech(ECHO_REQUIEM) ? ECHO_REQUIEM : null;
    }

    private static boolean isEchoSide(String side) {
        return ECHO_LAMENT.equals(side) || ECHO_REQUIEM.equals(side);
    }

    private static String getTombDiscountKey(Player player) {
        return TOMB_DISCOUNT + player.getFaction();
    }
}
