package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.SarcosaHeroHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.DiceHelper;
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.combat.CombatRollType;
import ti4.service.emoji.FactionEmojis;

public final class GheminaBreakthroughService {
    private static final String SELECTION = "gheminaRaidingParties_";

    private GheminaBreakthroughService() {}

    public static void addCombatButton(List<Button> buttons, Player player, String position) {
        if (player.hasUnlockedBreakthrough("gheminabt")) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "gheminaBtUnits_" + position,
                    "Use Raiding Parties",
                    FactionEmojis.ghemina));
        }
    }

    @ButtonHandler("gheminaBtUnits_")
    public static void offerUnits(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.substring("gheminaBtUnits_".length()));
        if (tile == null || !player.hasUnlockedBreakthrough("gheminabt")) return;
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder holder : tile.getUnitHolders().values()) {
            for (UnitKey key : holder.getUnitKeysForPlayer(player)) {
                UnitModel model = player.getPriorityUnitByAsyncID(key.asyncID(), holder);
                if (model == null || model.getIsStructure()) continue;
                String location = "space".equals(holder.getName())
                        ? "in space"
                        : "on " + Helper.getPlanetRepresentation(holder.getName(), game);
                buttons.add(Buttons.gray(
                        player.factionButtonChecker() + "gheminaBtSelect_" + tile.getPosition() + "|" + holder.getName()
                                + "|" + key.asyncID(),
                        model.getName() + " " + location,
                        key.unitEmoji()));
            }
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), "You have no units in that system.");
            return;
        }
        buttons.add(Buttons.CANCEL_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation() + ", choose a participating unit for _Raiding Parties_:",
                buttons);
    }

    @ButtonHandler("gheminaBtSelect_")
    public static void selectUnit(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("gheminaBtSelect_".length()).split("\\|", 3);
        Tile tile = game.getTileByPosition(parts[0]);
        UnitHolder holder =
                tile == null || parts.length != 3 ? null : tile.getUnitHolders().get(parts[1]);
        UnitModel unit = holder == null ? null : player.getPriorityUnitByAsyncID(parts[2], holder);
        if (!player.hasUnlockedBreakthrough("gheminabt")
                || unit == null
                || holder.getUnitKeysForPlayer(player).stream()
                        .noneMatch(key -> key.asyncID().equals(parts[2]))) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), "That unit is no longer available.");
            return;
        }
        game.setStoredValue(SELECTION + player.getColor(), tile.getPosition() + "|" + parts[1] + "|" + parts[2]);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationNoPing() + " chose 1 "
                        + unit.getName()
                        + " for _Raiding Parties_. Its combat dice will be rolled twice; choose which set to resolve."
                        + " The higher-hit set is counted automatically; ignore any unwanted hits if choosing the other set.");
        ButtonHelper.deleteMessage(event);
    }

    public static void clearSelection(Game game, Player player) {
        game.removeStoredValue(SELECTION + player.getColor());
    }

    public static String consumeSelection(Game game, Player player, Tile tile, UnitHolder holder) {
        String key = SELECTION + player.getColor();
        String[] parts = game.getStoredValue(key).split("\\|", 3);
        if (parts.length != 3 || !parts[0].equals(tile.getPosition()) || !parts[1].equals(holder.getName())) return "";
        game.removeStoredValue(key);
        return player.hasUnlockedBreakthrough("gheminabt") ? parts[2] : "";
    }

    public record DoubleRoll(String message, int selectedSigmaHits, List<Die> discardedDice) {}

    public static DoubleRoll rollSelectedUnit(
            Game game,
            Player player,
            Tile tile,
            UnitHolder combatHolder,
            UnitModel unit,
            List<Die> rolls,
            int unitCount,
            int dicePerUnit,
            int extraDice,
            int threshold) {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < dicePerUnit && i < rolls.size(); i++) indices.add(i);
        int extrasStart = unitCount * dicePerUnit;
        for (int i = 0; i < extraDice && extrasStart + i < rolls.size(); i++) indices.add(extrasStart + i);
        if (indices.isEmpty()) return new DoubleRoll("", 0, List.of());
        List<Die> first = new ArrayList<>();
        List<Die> second = new ArrayList<>();
        for (int index : indices) {
            Die original = rolls.get(index);
            first.add(original);
            second.addAll(DiceHelper.rollDice(original.getThreshold(), 1));
        }
        boolean sigma = "sigma_jolnar_flagship_1".equalsIgnoreCase(unit.getId())
                || "sigma_jolnar_flagship_2".equalsIgnoreCase(unit.getId());
        if (sigma) {
            addSigmaRolls(first, threshold);
            addSigmaRolls(second, threshold);
        }
        int firstHits = hits(game, player, tile, combatHolder, unit, first);
        int secondHits = hits(game, player, tile, combatHolder, unit, second);
        List<Die> chosen = secondHits > firstHits ? second : first;
        List<Die> discarded = secondHits > firstHits ? first : second;
        for (int i = 0; i < indices.size(); i++) rolls.set(indices.get(i), chosen.get(i));
        if (chosen.size() > indices.size()) rolls.addAll(chosen.subList(indices.size(), chosen.size()));
        String message = "__Raiding Parties — " + unit.getName() + ":__\n"
                + "> First set: " + dice(first) + " — " + firstHits + " hits\n"
                + "> Second set: " + dice(second) + " — " + secondHits + " hits\n"
                + "-# The " + (secondHits > firstHits ? "second" : "first") + " set is included below.\n";
        return new DoubleRoll(message, sigma ? DiceHelper.countSuccesses(chosen) : 0, discarded);
    }

    private static void addSigmaRolls(List<Die> dice, int threshold) {
        int hits = DiceHelper.countSuccesses(dice);
        int more = hits;
        while (hits < 100 && more > 0) {
            List<Die> extra = DiceHelper.rollDice(threshold, more);
            more = DiceHelper.countSuccesses(extra);
            hits += more;
            dice.addAll(extra);
        }
    }

    private static int hits(
            Game game, Player player, Tile tile, UnitHolder combatHolder, UnitModel unit, List<Die> dice) {
        int result = SarcosaHeroHandler.doubleFirstRoundLeviathanHits(
                game, player, tile, combatHolder, unit, CombatRollType.combatround, DiceHelper.countSuccesses(dice));
        if (unit.getUnitType() == UnitType.Flagship
                && ValefarZService.hasFlagshipAbility(game, player, "jolnar_flagship")) {
            result +=
                    2 * (int) dice.stream().filter(die -> die.getResult() >= 9).count();
        }
        if (unit.getUnitType() == UnitType.Infantry && player.hasUnit("tk-tekklarelite")) {
            result += DiceHelper.countSuccesses(dice);
        }
        boolean valor = Helper.getPlayerFromAbility(game, "valor") != null
                || game.getRealPlayers().stream().anyMatch(other -> other.hasTech("tf-glorioushalls"));
        if (valor && ButtonHelperAgents.getGloryTokenTiles(game).contains(tile)) {
            result += (int) dice.stream().filter(die -> die.getResult() >= 10).count();
        }
        if (player.hasTech("tf-valortf"))
            result += (int) dice.stream().filter(die -> die.getResult() >= 10).count();
        return result;
    }

    private static String dice(List<Die> dice) {
        return "["
                + dice.stream().map(Die::getRedDieIfSuccessOrGrayDieIfFailure).collect(Collectors.joining()) + "]";
    }
}
