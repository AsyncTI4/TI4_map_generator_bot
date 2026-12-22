package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.xytheris;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.math.NumberUtils;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Pair;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.ids.AutoAssignGroundHitsButtonIds;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperStats;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.adjacency.Adjacency;
import ti4.helpers.thundersedge.TeHelperUnits;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.combat.CombatRollType;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class XytherisAbilityHandler {
    private static final String STING_OF_THE_HIVE = "sting_of_the_hive";
    private static final String MINE_TOKEN = "token_theodisi_mine.png";
    private static final String MINE_COUNT = "stingOfTheHiveMines_";
    private static final int MAX_MINE_TOKENS = 6;
    private static final String STING_ROLL = "stingOfTheHiveRoll_";
    private static final String STING_ROLL_COUNTER = "stingOfTheHiveRollCounter_";
    private static final String REPLACE_HIT = "stingHiveReplaceHit_";
    private static final String CHOOSE_MOVE_MINE = "stingHiveChooseMove_";
    private static final String MOVE_MINE = "stingHiveMoveMine_";
    private static final String FINISH_MOVE_MINE = "stingHiveFinishMove_";
    private static final String RESET_MOVE_MINE = "stingHiveResetMove_";
    private static final String CANCEL_MOVE_MINE = "stingHiveCancelMove_";
    private static final String MOVED_MINES = "stingHiveMovedMines_";
    private static final String SELECTED_MINES = "stingHiveSelectedMines_";
    private static final String RESOLVE_MINES = "resolveStingHiveMines_";
    private static final String PRODUCE_HITS = "stingHiveProduceHits_";
    private static final String GAIN_COMMODITY = "stingHiveGainCommodity_";

    public Optional<Pair<UnitModel, UnitHolder>> getBestHiveEchoUnit(
            Tile tile, Player player, CombatRollType rollType) {
        Game game = player.getGame();
        if (game == null
                || !player.hasAbility("hive_echo")
                || (rollType != CombatRollType.SpaceCannonOffence
                        && rollType != CombatRollType.AFB
                        && rollType != CombatRollType.bombardment)
                || !FoWHelper.playerHasActualShipsInSystem(player, tile)) {
            return Optional.empty();
        }

        return systemsUpToTwoAway(game, player, tile.getPosition()).stream()
                .map(game::getTileByPosition)
                .filter(remoteTile -> remoteTile != null
                        && !TeHelperUnits.affectedByQuietus(game, player, remoteTile)
                        && !remoteTile.isScar(game))
                .flatMap(remoteTile -> remoteTile.getUnitHolders().values().stream())
                .flatMap(remoteHolder -> remoteHolder.getUnitKeys().stream()
                        .filter(player::unitBelongsToPlayer)
                        .filter(unitKey -> remoteHolder.getUnitCount(unitKey) > 0)
                        .<Pair<UnitModel, UnitHolder>>map(unitKey -> new ImmutablePair<>(
                                player.getPriorityUnitByAsyncID(unitKey.asyncID(), remoteHolder), remoteHolder)))
                .filter(candidate -> candidate.getLeft() != null
                        && candidate.getLeft().getCombatDieCountForAbility(rollType, player) > 0)
                .max(Comparator.comparingDouble(
                        candidate -> candidate.getLeft().getCombatDieCountForAbility(rollType, player)
                                * (10 - candidate.getLeft().getCombatDieHitsOnForAbility(rollType, player))
                                / 10.0d));
    }

    private static Set<String> systemsUpToTwoAway(Game game, Player player, String position) {
        Adjacency adjacency = Adjacency.of(game, player);
        Set<String> nearby = adjacency.into(position);
        for (String adjacent : Set.copyOf(nearby)) {
            Tile adjacentTile = game.getTileByPosition(adjacent);
            if (adjacentTile != null
                    && (adjacentTile.getTileModel() == null
                            || !adjacentTile.getTileModel().isHyperlane())) {
                nearby.addAll(adjacency.into(adjacent));
            }
        }
        nearby.remove(position);
        return nearby;
    }

    public static List<Button> getStingOfTheHiveHitReplacementButtons(
            Game game, Player player, Tile tile, CombatRollType rollType, Player target, int hits) {
        if (game == null
                || player == null
                || tile == null
                || target == null
                || hits < 1
                || rollType == CombatRollType.combatround
                || !player.hasAbility(STING_OF_THE_HIVE)) {
            return List.of();
        }
        String roll = game.getStoredValue(STING_ROLL + player.getFaction());
        if (!roll.startsWith("available|")) {
            return List.of();
        }
        String payloadPrefix =
                tile.getPosition() + "|" + rollType.name() + "|" + FoWHelper.factionOrColorForButtonId(target) + "|"
                        + hits + "|" + roll.substring("available|".length()) + "|";
        List<Button> buttons = new ArrayList<>();
        int maximumCancelledHits = Math.min(hits, getAvailableStingOfTheHiveMines(game));
        for (int amount = 1; amount <= maximumCancelledHits; amount++) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + REPLACE_HIT + payloadPrefix + amount,
                    "Cancel " + amount + " Hit" + (amount == 1 ? "" : "s") + ": Place " + amount + " Mine"
                            + (amount == 1 ? "" : "s"),
                    FactionEmojis.xytheris));
        }
        if (game.getTileMap().values().stream()
                .anyMatch(source -> source != tile && getStingOfTheHiveMineCount(game, source) > 0)) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + CHOOSE_MOVE_MINE + payloadPrefix,
                    "Cancel Hits: Move Mines",
                    FactionEmojis.xytheris));
        }
        return buttons;
    }

    @ButtonHandler(CHOOSE_MOVE_MINE)
    public static void chooseMineToMove(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String payload = buttonID.substring(CHOOSE_MOVE_MINE.length());
        String[] values = payload.split("\\|", 6);
        Tile destination = values.length == 6 ? game.getTileByPosition(values[0]) : null;
        int hits;
        try {
            hits = values.length == 6 ? Integer.parseInt(values[3]) : 0;
        } catch (NumberFormatException e) {
            hits = 0;
        }
        if (destination == null
                || hits < 1
                || !player.hasAbility(STING_OF_THE_HIVE)
                || !game.getStoredValue(STING_ROLL + player.getFaction()).equals("available|" + values[4])) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        showMineMoveButtons(event, game, player, destination, payload, hits);
    }

    private static void showMineMoveButtons(
            ButtonInteractionEvent event, Game game, Player player, Tile destination, String payload, int hits) {
        int moved = NumberUtils.toInt(game.getStoredValue(MOVED_MINES + player.getFaction()));
        List<Button> buttons = new ArrayList<>();
        for (Tile source : game.getTileMap().values()) {
            if (source == destination) continue;
            int selected = selectedMineCount(game, player, source);
            int available = Math.min(hits - moved, getStingOfTheHiveMineCount(game, source) - selected);
            for (int amount = 1; amount <= available; amount++) {
                buttons.add(Buttons.gray(
                        player.factionButtonChecker() + MOVE_MINE + payload + amount + "|" + source.getPosition(),
                        "Move " + amount + " Mine" + (amount == 1 ? "" : "s") + " from " + source.getPosition()));
            }
        }
        if (moved > 0) {
            buttons.add(Buttons.green(player.factionButtonChecker() + FINISH_MOVE_MINE + payload, "Done Moving Mines"));
            buttons.add(Buttons.red(player.factionButtonChecker() + RESET_MOVE_MINE + payload, "Reset Mine Selection"));
        }
        buttons.add(Buttons.red(
                player.factionButtonChecker() + CANCEL_MOVE_MINE + payload, "Do Not Use Sting of the Hive"));
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), "There are no mines available to move.");
            return;
        }
        if (!game.isFowMode()) {
            MessageHelper.editMessageButtons(event, buttons);
            return;
        }
        MessageChannel privateChannel = player.getPrivateChannel();
        if (privateChannel == null) privateChannel = player.getCardsInfoThread();
        if (privateChannel == null) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "No private channel is available for choosing mines.");
        } else if (!event.getMessageChannel().equals(privateChannel)) {
            MessageHelper.sendMessageToChannelWithButtons(
                    privateChannel,
                    player.getRepresentationNoPing() + ", please choose mines to move with **Sting of the Hive**.",
                    buttons);
            ButtonHelper.deleteMessage(event);
        } else {
            MessageHelper.editMessageButtons(event, buttons);
        }
    }

    @ButtonHandler(CANCEL_MOVE_MINE)
    public static void cancelMineSelection(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] values = buttonID.substring(CANCEL_MOVE_MINE.length()).split("\\|", 6);
        if (values.length != 6) return;
        Tile destination = game.getTileByPosition(values[0]);
        Player target = game.getPlayerFromColorOrFaction(values[2]);
        int hits = NumberUtils.toInt(values[3]);
        CombatRollType rollType;
        try {
            rollType = CombatRollType.valueOf(values[1]);
        } catch (IllegalArgumentException e) {
            return;
        }
        if (destination == null
                || target == null
                || hits < 1
                || !game.getStoredValue(STING_ROLL + player.getFaction()).equals("available|" + values[4])) return;
        game.removeStoredValue(MOVED_MINES + player.getFaction());
        game.removeStoredValue(MOVED_MINES + player.getFaction() + "Empty");
        game.removeStoredValue(SELECTED_MINES + player.getFaction());
        resolveStingOfTheHiveHitReplacement(
                event, game, player, values, destination, rollType, target, hits, 0, false, true);
    }

    @ButtonHandler(RESET_MOVE_MINE)
    public static void resetMineSelection(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String payload = buttonID.substring(RESET_MOVE_MINE.length());
        String[] values = payload.split("\\|", 6);
        Tile destination = values.length == 6 ? game.getTileByPosition(values[0]) : null;
        int hits = values.length == 6 ? NumberUtils.toInt(values[3]) : 0;
        if (destination == null
                || hits < 1
                || !player.hasAbility(STING_OF_THE_HIVE)
                || !game.getStoredValue(STING_ROLL + player.getFaction()).equals("available|" + values[4])) return;
        game.removeStoredValue(MOVED_MINES + player.getFaction());
        game.removeStoredValue(MOVED_MINES + player.getFaction() + "Empty");
        game.removeStoredValue(SELECTED_MINES + player.getFaction());
        showMineMoveButtons(event, game, player, destination, payload, hits);
    }

    @ButtonHandler(MOVE_MINE)
    public static void moveMineForHit(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] values = buttonID.substring(MOVE_MINE.length()).split("\\|", 7);
        if (values.length != 7) return;
        Tile destination = game.getTileByPosition(values[0]);
        Tile source = game.getTileByPosition(values[6]);
        Player target = game.getPlayerFromColorOrFaction(values[2]);
        int hits;
        int amount;
        CombatRollType rollType;
        try {
            hits = Integer.parseInt(values[3]);
            amount = Integer.parseInt(values[5]);
            rollType = CombatRollType.valueOf(values[1]);
        } catch (IllegalArgumentException e) {
            return;
        }
        int moved = NumberUtils.toInt(game.getStoredValue(MOVED_MINES + player.getFaction()));
        if (destination == null
                || source == null
                || destination == source
                || target == null
                || amount < 1
                || amount > hits - moved
                || !player.hasAbility(STING_OF_THE_HIVE)
                || !game.getStoredValue(STING_ROLL + player.getFaction()).equals("available|" + values[4])
                || amount + selectedMineCount(game, player, source) > getStingOfTheHiveMineCount(game, source)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        boolean hadNoMines = getStingOfTheHiveMineCount(game, destination) == 0;
        if (moved == 0) {
            game.setStoredValue(MOVED_MINES + player.getFaction() + "Empty", Boolean.toString(hadNoMines));
        }
        String selectionKey = SELECTED_MINES + player.getFaction();
        game.setStoredValue(
                selectionKey, game.getStoredValue(selectionKey) + source.getPosition() + ":" + amount + ",");
        moved += amount;
        game.setStoredValue(MOVED_MINES + player.getFaction(), Integer.toString(moved));
        String payload = String.join("|", values[0], values[1], values[2], values[3], values[4], "");
        showMineMoveButtons(event, game, player, destination, payload, hits);
    }

    @ButtonHandler(FINISH_MOVE_MINE)
    public static void finishMovingMines(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] values = buttonID.substring(FINISH_MOVE_MINE.length()).split("\\|", 6);
        if (values.length != 6) return;
        Tile destination = game.getTileByPosition(values[0]);
        Player target = game.getPlayerFromColorOrFaction(values[2]);
        int hits;
        CombatRollType rollType;
        try {
            hits = Integer.parseInt(values[3]);
            rollType = CombatRollType.valueOf(values[1]);
        } catch (IllegalArgumentException e) {
            return;
        }
        int moved = NumberUtils.toInt(game.getStoredValue(MOVED_MINES + player.getFaction()));
        if (destination == null
                || target == null
                || moved < 1
                || moved > hits
                || !player.hasAbility(STING_OF_THE_HIVE)
                || !game.getStoredValue(STING_ROLL + player.getFaction()).equals("available|" + values[4])) return;
        finishMineMoves(event, game, player, values, destination, rollType, target, hits, moved);
    }

    private static void finishMineMoves(
            ButtonInteractionEvent event,
            Game game,
            Player player,
            String[] values,
            Tile destination,
            CombatRollType rollType,
            Player target,
            int hits,
            int moved) {
        String selectionKey = SELECTED_MINES + player.getFaction();
        for (String selection : game.getStoredValue(selectionKey).split(",")) {
            String[] parts = selection.split(":", 2);
            Tile source = parts.length == 2 ? game.getTileByPosition(parts[0]) : null;
            if (source == null || selectedMineCount(game, player, source) > getStingOfTheHiveMineCount(game, source)) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), "The selected mines are no longer available.");
                return;
            }
        }
        for (String selection : game.getStoredValue(selectionKey).split(",")) {
            String[] parts = selection.split(":", 2);
            removeMines(game, game.getTileByPosition(parts[0]), NumberUtils.toInt(parts[1]));
        }
        int destinationCount = getStingOfTheHiveMineCount(game, destination);
        if (destinationCount == 0) destination.addToken(MINE_TOKEN, Constants.SPACE);
        game.setStoredValue(MINE_COUNT + destination.getPosition(), Integer.toString(destinationCount + moved));
        boolean hadNoMines = Boolean.parseBoolean(game.getStoredValue(MOVED_MINES + player.getFaction() + "Empty"));
        game.removeStoredValue(MOVED_MINES + player.getFaction());
        game.removeStoredValue(MOVED_MINES + player.getFaction() + "Empty");
        game.removeStoredValue(selectionKey);
        resolveStingOfTheHiveHitReplacement(
                event, game, player, values, destination, rollType, target, hits, moved, hadNoMines, true);
    }

    private static int selectedMineCount(Game game, Player player, Tile source) {
        int count = 0;
        for (String selection :
                game.getStoredValue(SELECTED_MINES + player.getFaction()).split(",")) {
            String[] parts = selection.split(":", 2);
            if (parts.length == 2 && source.getPosition().equals(parts[0])) count += NumberUtils.toInt(parts[1]);
        }
        return count;
    }

    public static void beginStingOfTheHiveRoll(Game game, Player player, Tile tile, CombatRollType rollType, int hits) {
        if (game == null
                || player == null
                || tile == null
                || hits < 1
                || rollType == CombatRollType.combatround
                || !player.hasAbility(STING_OF_THE_HIVE)) {
            return;
        }
        int counter;
        try {
            counter = Integer.parseInt(game.getStoredValue(STING_ROLL_COUNTER + player.getFaction()));
        } catch (NumberFormatException e) {
            counter = 0;
        }
        counter++;
        game.removeStoredValue(MOVED_MINES + player.getFaction());
        game.removeStoredValue(MOVED_MINES + player.getFaction() + "Empty");
        game.removeStoredValue(SELECTED_MINES + player.getFaction());
        game.setStoredValue(STING_ROLL_COUNTER + player.getFaction(), Integer.toString(counter));
        game.setStoredValue(STING_ROLL + player.getFaction(), "available|" + counter);
    }

    @ButtonHandler(REPLACE_HIT)
    public static void replaceHitWithMine(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] values = buttonID.substring(REPLACE_HIT.length()).split("\\|", 6);
        Tile tile = values.length == 6 ? game.getTileByPosition(values[0]) : null;
        CombatRollType rollType;
        try {
            rollType = values.length == 6 ? CombatRollType.valueOf(values[1]) : null;
        } catch (IllegalArgumentException e) {
            rollType = null;
        }
        Player target = values.length == 6 ? game.getPlayerFromColorOrFaction(values[2]) : null;
        int hits;
        try {
            hits = values.length == 6 ? Integer.parseInt(values[3]) : 0;
        } catch (NumberFormatException e) {
            hits = 0;
        }
        int cancelledHits;
        try {
            cancelledHits = values.length == 6 ? Integer.parseInt(values[5]) : 0;
        } catch (NumberFormatException e) {
            cancelledHits = 0;
        }
        if (tile == null
                || target == null
                || rollType == null
                || cancelledHits < 1
                || cancelledHits > hits
                || !game.getStoredValue(STING_ROLL + player.getFaction()).equals("available|" + values[4])
                || !player.hasAbility(STING_OF_THE_HIVE)
                || getAvailableStingOfTheHiveMines(game) < cancelledHits) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        boolean activeSystemHadNoMines = getStingOfTheHiveMineCount(game, tile) == 0;
        for (int i = 0; i < cancelledHits; i++) {
            addMine(game, tile);
        }
        resolveStingOfTheHiveHitReplacement(
                event,
                game,
                player,
                values,
                tile,
                rollType,
                target,
                hits,
                cancelledHits,
                activeSystemHadNoMines,
                false);
    }

    private static void resolveStingOfTheHiveHitReplacement(
            ButtonInteractionEvent event,
            Game game,
            Player player,
            String[] values,
            Tile tile,
            CombatRollType rollType,
            Player target,
            int hits,
            int cancelledHits,
            boolean offerMineRemoval,
            boolean moved) {
        int mineCount = getStingOfTheHiveMineCount(game, tile);
        game.setStoredValue(STING_ROLL + player.getFaction(), "used|" + values[4]);
        int remainingHits = hits - cancelledHits;
        ButtonHelper.deleteMessage(event);
        if (remainingHits == 0) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentation() + " used **Sting of the Hive** to cancel " + cancelledHits + " hit"
                            + (cancelledHits == 1 ? "" : "s") + (moved ? " and move " : " and place ") + cancelledHits
                            + " mine"
                            + (cancelledHits == 1 ? "" : "s") + " in " + tile.getRepresentation()
                            + ". No hits remain to assign.\n-# This system now contains "
                            + mineCount + " mine token" + (mineCount == 1 ? "." : "s.")
                            + " Multiple mine tokens use a single map marker with their count displayed on it.");
            if (offerMineRemoval) {
                offerStingOfTheHiveAfterMovement(event, game, tile);
            }
            return;
        }

        List<Button> assignmentButtons = new ArrayList<>();
        String message;
        if (rollType == CombatRollType.AFB) {
            String targetChecker =
                    target.isDummy() || target.isNpc() ? target.dummyPlayerSpoof() : target.factionButtonChecker();
            assignmentButtons.add(Buttons.green(
                    targetChecker + "autoAssignAFBHits_" + tile.getPosition() + "_" + remainingHits,
                    "Auto-Assign " + remainingHits + " Hit" + (remainingHits == 1 ? "" : "s")));
            if (!target.isDummy() && !target.isNpc()) {
                assignmentButtons.add(Buttons.red(
                        targetChecker + "getDamageButtons_" + tile.getPosition() + "_afb",
                        "Manually Assign " + remainingHits + " Hit" + (remainingHits == 1 ? "" : "s")));
                assignmentButtons.add(Buttons.gray(
                        targetChecker + "cancelAFBHits_" + tile.getPosition() + "_" + remainingHits, "Cancel a Hit"));
            }
            message = target.getRepresentation() + ", you may automatically assign "
                    + (remainingHits == 1 ? "the hit" : "the hits") + " from ANTI-FIGHTER BARRAGE.";
        } else if (rollType == CombatRollType.SpaceCannonOffence) {
            String targetChecker =
                    target.isDummy() || target.isNpc() ? target.dummyPlayerSpoof() : target.factionButtonChecker();
            assignmentButtons.add(Buttons.green(
                    targetChecker + "autoAssignSpaceCannonOffenceHits_" + tile.getPosition() + "_" + remainingHits,
                    "Auto-Assign " + remainingHits + " Hit" + (remainingHits == 1 ? "" : "s")));
            if (!target.isDummy() && !target.isNpc()) {
                assignmentButtons.add(Buttons.red(
                        "getDamageButtons_" + tile.getPosition() + "deleteThis_pds",
                        "Manually Assign " + remainingHits + " Hit" + (remainingHits == 1 ? "" : "s")));
                assignmentButtons.add(Buttons.gray(
                        targetChecker + "cancelPdsOffenseHits_" + tile.getPosition() + "_" + remainingHits,
                        "Cancel a Hit"));
            }
            message = target.getRepresentationNoPing() + ", you may automatically assign "
                    + (remainingHits == 1 ? "the hit" : "the hits") + " from SPACE CANNON OFFENCE.";
        } else if (rollType == CombatRollType.SpaceCannonDefence) {
            String targetChecker =
                    target.isDummy() || target.isNpc() ? target.dummyPlayerSpoof() : target.factionButtonChecker();
            assignmentButtons.add(Buttons.green(
                    targetChecker + "autoAssignSpaceHits_" + tile.getPosition() + "_" + remainingHits,
                    "Auto-Assign " + remainingHits + " Hit" + (remainingHits == 1 ? "" : "s")));
            if (!target.isDummy() && !target.isNpc()) {
                assignmentButtons.add(Buttons.red(
                        "getDamageButtons_" + tile.getPosition() + "deleteThis_spacecombat",
                        "Manually Assign " + remainingHits + " Hit" + (remainingHits == 1 ? "" : "s")));
                assignmentButtons.add(Buttons.gray(
                        targetChecker + "cancelSpaceHits_" + tile.getPosition() + "_" + remainingHits, "Cancel a Hit"));
            }
            message = target.getRepresentationNoPing() + ", you may automatically assign "
                    + (remainingHits == 1 ? "the hit" : "the hits") + " from SPACE CANNON DEFENCE.";
        } else {
            if (target.isDummy() || target.isNpc()) {
                UnitHolder bombardmentTarget =
                        game.getUnitHolderFromPlanet(game.getStoredValue("bombardmentTarget" + player.getFaction()));
                if (bombardmentTarget != null) {
                    assignmentButtons.add(Buttons.green(
                            target.dummyPlayerSpoof()
                                    + AutoAssignGroundHitsButtonIds.format(bombardmentTarget.getName(), remainingHits),
                            "Auto-Assign " + remainingHits + " Hit" + (remainingHits == 1 ? "" : "s")));
                }
            } else {
                assignmentButtons.add(Buttons.red(
                        "getDamageButtons_" + tile.getPosition() + "_bombardment",
                        "Assign " + remainingHits + " Hit" + (remainingHits == 1 ? "" : "s")));
            }
            message = target.getRepresentation() + ", please assign the remaining " + remainingHits + " BOMBARDMENT hit"
                    + (remainingHits == 1 ? "" : "s") + ".";
        }
        if (cancelledHits > 0)
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentation() + " used **Sting of the Hive** to cancel " + cancelledHits + " hit"
                            + (cancelledHits == 1 ? "" : "s") + (moved ? " and move " : " and place ") + cancelledHits
                            + " mine"
                            + (cancelledHits == 1 ? "" : "s") + " in " + tile.getRepresentation()
                            + ".\n-# This system now contains "
                            + mineCount
                            + " mine token"
                            + (mineCount == 1 ? "." : "s.")
                            + " Multiple mine tokens use a single map marker with their count displayed on it.");
        if (game.isFowMode()) {
            message = "Please assign the remaining " + remainingHits + " hit" + (remainingHits == 1 ? "." : "s.");
        }
        FoWHelper.sendButtonsToAffected(game, event.getMessageChannel(), target, message, assignmentButtons);
        if (offerMineRemoval) {
            offerStingOfTheHiveAfterMovement(event, game, tile);
        }
    }

    /** Offers the mine-token effect immediately after movement in the active system. */
    public static void offerStingOfTheHiveAfterMovement(ButtonInteractionEvent event, Game game, Tile tile) {
        if (game == null
                || tile == null
                || !tile.getPosition().equals(game.getActiveSystem())
                || getStingOfTheHiveMineCount(game, tile) < 1) {
            return;
        }

        for (Player player : game.getRealPlayers()) {
            if (!player.hasAbility(STING_OF_THE_HIVE)) {
                continue;
            }
            if (!FoWHelper.playerHasUnitsInSystem(player, tile)) {
                continue;
            }
            int mines = getStingOfTheHiveMineCount(game, tile);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged()
                            + ", there "
                            + (mines == 1 ? "is **1 mine token**" : "are **" + mines + " mine tokens**")
                            + " in the active system. You may use **Sting of the Hive** to remove any number of them to gain that many commodities or produce that many hits on the active player's ships.",
                    List.of(
                            Buttons.green(
                                    player.factionButtonChecker() + RESOLVE_MINES + tile.getPosition(),
                                    "Use Sting of the Hive",
                                    FactionEmojis.xytheris),
                            Buttons.red(player.factionButtonChecker() + "deleteButtons", "Decline")));
        }
    }

    @ButtonHandler(RESOLVE_MINES)
    public static void chooseStingOfTheHiveMineEffect(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String position = buttonID.substring(RESOLVE_MINES.length());
        int pageMarker = position.indexOf("_page");
        if (pageMarker >= 0) {
            position = position.substring(0, pageMarker);
        }
        Tile tile = game.getTileByPosition(position);
        if (tile == null
                || !tile.getPosition().equals(game.getActiveSystem())
                || !player.hasAbility(STING_OF_THE_HIVE)
                || !FoWHelper.playerHasUnitsInSystem(player, tile)
                || getStingOfTheHiveMineCount(game, tile) < 1) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<Button> hitButtons = new ArrayList<>();
        int mines = getStingOfTheHiveMineCount(game, tile);
        for (int amount = 1; amount <= mines; amount++) {
            hitButtons.add(Buttons.red(
                    player.factionButtonChecker() + PRODUCE_HITS + position + "|" + amount,
                    "Remove " + amount + " Mine" + (amount == 1 ? "" : "s") + ": Produce " + amount + " Hit"
                            + (amount == 1 ? "" : "s")));
        }

        String message = player.getRepresentationUnfogged()
                + ", choose how many mines to remove. The hits are produced against the active player's ships.";
        String buttonPrefix = player.factionButtonChecker() + RESOLVE_MINES + position + "_";
        List<Button> extraButtons = new ArrayList<>();
        int commoditiesToGain = Math.min(mines, Math.max(0, player.getCommoditiesTotal() - player.getCommodities()));
        for (int amount = 1; amount <= commoditiesToGain; amount++) {
            extraButtons.add(Buttons.green(
                    player.factionButtonChecker() + GAIN_COMMODITY + position + "|" + amount,
                    "Remove " + amount + " Mine" + (amount == 1 ? "" : "s") + ": Gain " + amount + " Commodit"
                            + (amount == 1 ? "y" : "ies")));
        }
        extraButtons.add(Buttons.red(player.factionButtonChecker() + "deleteButtons", "Decline"));
        if (NewStuffHelper.checkAndHandlePaginationChange(
                event, event.getMessageChannel(), hitButtons, extraButtons, message, buttonPrefix, buttonID)) {
            return;
        }
        List<Button> displayedButtons;
        if (hitButtons.size() + extraButtons.size() <= 25) {
            displayedButtons = new ArrayList<>(hitButtons);
            displayedButtons.addAll(extraButtons);
        } else {
            displayedButtons = NewStuffHelper.buttonPagination(hitButtons, extraButtons, buttonPrefix, 25, 0, false);
        }
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, displayedButtons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(GAIN_COMMODITY)
    public static void gainCommodityFromMine(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] payload = buttonID.substring(GAIN_COMMODITY.length()).split("\\|", 2);
        Tile tile = payload.length == 2 ? game.getTileByPosition(payload[0]) : null;
        int amount;
        try {
            amount = payload.length == 2 ? Integer.parseInt(payload[1]) : 0;
        } catch (NumberFormatException e) {
            amount = 0;
        }
        if (tile == null
                || amount < 1
                || amount > player.getCommoditiesTotal() - player.getCommodities()
                || !player.hasAbility(STING_OF_THE_HIVE)
                || !tile.getPosition().equals(game.getActiveSystem())
                || !FoWHelper.playerHasUnitsInSystem(player, tile)
                || !removeMines(game, tile, amount)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        int commoditiesBefore = player.getCommodities();
        player.gainCommodities(amount);
        int gained = player.getCommodities() - commoditiesBefore;
        ButtonHelperStats.afterGainCommsChecks(game, player, gained);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentation() + " used **Sting of the Hive** to remove " + amount + " mine"
                        + (amount == 1 ? "" : "s")
                        + " and gained " + gained + " commodit"
                        + (gained == 1 ? "y" : "ies") + ".");
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(PRODUCE_HITS)
    public static void produceHitsFromMines(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] payload = buttonID.substring(PRODUCE_HITS.length()).split("\\|", 2);
        Tile tile = payload.length == 2 ? game.getTileByPosition(payload[0]) : null;
        int hits;
        try {
            hits = payload.length == 2 ? Integer.parseInt(payload[1]) : 0;
        } catch (NumberFormatException e) {
            hits = 0;
        }
        Player activePlayer = game.getActivePlayer();
        if (tile == null
                || hits < 1
                || activePlayer == null
                || !player.hasAbility(STING_OF_THE_HIVE)
                || !tile.getPosition().equals(game.getActiveSystem())
                || !FoWHelper.playerHasUnitsInSystem(player, tile)
                || !removeMines(game, tile, hits)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<Button> hitButtons = List.of(
                Buttons.green(
                        activePlayer.factionButtonChecker() + "autoAssignSpaceHits_" + tile.getPosition() + "_" + hits,
                        "Auto-Assign " + hits + " Hit" + (hits == 1 ? "" : "s")),
                Buttons.red(
                        activePlayer.factionButtonChecker() + "getDamageButtons_" + tile.getPosition()
                                + "deleteThis_spacecombat",
                        "Manually Assign " + hits + " Hit" + (hits == 1 ? "" : "s")));
        MessageHelper.sendMessageToChannelWithButtons(
                activePlayer.getCorrectChannel(),
                player.getRepresentation()
                        + " used **Sting of the Hive** to remove "
                        + hits
                        + " mine"
                        + (hits == 1 ? "" : "s")
                        + " to produce "
                        + hits
                        + " hit"
                        + (hits == 1 ? "" : "s")
                        + " against "
                        + activePlayer.getRepresentationUnfogged()
                        + "'s ships in "
                        + tile.getRepresentation()
                        + ".",
                hitButtons);
        ButtonHelper.deleteMessage(event);
    }

    public static boolean addMine(Game game, Tile tile) {
        if (getAvailableStingOfTheHiveMines(game) < 1) {
            return false;
        }
        int currentCount = getStingOfTheHiveMineCount(game, tile);
        if (currentCount == 0) {
            tile.addToken(MINE_TOKEN, Constants.SPACE);
        }
        game.setStoredValue(MINE_COUNT + tile.getPosition(), Integer.toString(currentCount + 1));
        return true;
    }

    private static boolean removeMines(Game game, Tile tile, int amount) {
        int currentCount = getStingOfTheHiveMineCount(game, tile);
        if (amount < 1 || amount > currentCount) {
            return false;
        }
        int remaining = currentCount - amount;
        if (remaining == 0) {
            tile.removeToken(MINE_TOKEN, Constants.SPACE);
            game.removeStoredValue(MINE_COUNT + tile.getPosition());
        } else {
            game.setStoredValue(MINE_COUNT + tile.getPosition(), Integer.toString(remaining));
        }
        return true;
    }

    public static int getStingOfTheHiveMineCount(Game game, Tile tile) {
        if (!tile.getSpaceUnitHolder().getTokenList().contains(MINE_TOKEN)) {
            return 0;
        }
        try {
            return Math.max(1, Integer.parseInt(game.getStoredValue(MINE_COUNT + tile.getPosition())));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    public static boolean hasStingOfTheHiveMines(Game game) {
        return game != null
                && game.getTileMap().values().stream().anyMatch(tile -> getStingOfTheHiveMineCount(game, tile) > 0);
    }

    public static int getAvailableStingOfTheHiveMines(Game game) {
        if (game == null) {
            return 0;
        }
        int minesOnMap = game.getTileMap().values().stream()
                .mapToInt(tile -> getStingOfTheHiveMineCount(game, tile))
                .sum();
        return Math.max(0, MAX_MINE_TOKENS - minesOnMap);
    }

    public static Button getStingOfTheHiveMineLedgerButton(Player player) {
        return Buttons.gray(
                player.factionButtonChecker() + "showStingHiveMines", "View Mine Tokens", FactionEmojis.xytheris);
    }

    @ButtonHandler("showStingHiveMines")
    public static void showStingOfTheHiveMines(ButtonInteractionEvent event, Game game, Player player) {
        if (!player.hasAbility(STING_OF_THE_HIVE)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        List<String> mineSystems = game.getTileMap().values().stream()
                .filter(tile -> getStingOfTheHiveMineCount(game, tile) > 0)
                .sorted(Comparator.comparing(Tile::getPosition))
                .map(tile -> Msg.of("homebrew.xytherisAbility.mines")
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .with("position", tile.getPosition())
                        .with("getStingOfTheHiveMineCount", getStingOfTheHiveMineCount(game, tile))
                        .build(game))
                .toList();
        String message = mineSystems.isEmpty()
                ? player.getRepresentationUnfogged() + ", there are no mine tokens on the map."
                : player.getRepresentationUnfogged()
                        + ", your **Sting of the Hive** mine tokens:\n"
                        + String.join("\n", mineSystems)
                        + "\n-# Each system shows one mine marker, even when it contains multiple mine tokens.";
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
    }

    public static void clearStingOfTheHiveRollState(Game game) {
        for (Player player : game.getRealPlayers()) {
            game.removeStoredValue(STING_ROLL + player.getFaction());
            game.removeStoredValue(STING_ROLL_COUNTER + player.getFaction());
            game.removeStoredValue(MOVED_MINES + player.getFaction());
            game.removeStoredValue(MOVED_MINES + player.getFaction() + "Empty");
            game.removeStoredValue(SELECTED_MINES + player.getFaction());
        }
    }
}
