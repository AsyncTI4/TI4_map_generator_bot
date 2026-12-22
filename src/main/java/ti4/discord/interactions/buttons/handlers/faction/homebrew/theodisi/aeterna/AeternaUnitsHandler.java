package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.ids.PlaceUnitButtonIds;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperStats;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;
import ti4.service.unit.DestroyUnitService;
import ti4.service.unit.ParsedUnit;
import ti4.service.unit.RemoveUnitService.RemovedUnit;

@UtilityClass
public class AeternaUnitsHandler {
    private static final String MAUSOLEUM_DESTROY = "useMausoleumAbility_";
    private static final String CHOOSE_MECH = "chooseMausoleumToDestroy_";
    private static final String DESTROY_GROUND_FORCE = "destroyMausoleumGroundForce_";
    private static final String GRAVEYARD_COMM = "aeternaGraveyardComm_";
    private static final String GRAVEYARD_PRODUCE = "aeternaGraveyardProduce_";
    private static final String GRAVEYARD_II = "aeternaGraveyardII_";
    private static final String GRAVEYARD_DECLINE = "aeternaGraveyardDecline_";
    private static final String SHOW_CRYPT_CAPACITY = "showCryptCapacity";
    private static final String CRYPT_TOKEN_COUNT = "aeternaCryptControlTokens_";
    private static final String CRYPT_USED_ACTION = "aeternaCryptUsedAction_";
    private static final String GRAVEYARD_USED_ACTION = "aeternaGraveyardUsedAction_";

    public static void getMausoleumButton(
            Player player, Player opponent, Tile tile, UnitHolder holder, List<Button> combatButtons) {
        if (player == null
                || opponent == null
                || tile == null
                || holder == null
                || !player.hasUnit("aeterna_mech")
                || holder.getUnitKeysForPlayer(player).stream()
                        .map(player::getUnitFromUnitKey)
                        .noneMatch(unit -> unit != null && "aeterna_mech".equals(unit.getId()))
                || holder.getUnitKeysForPlayer(opponent).stream()
                        .map(opponent::getUnitFromUnitKey)
                        .noneMatch(unit -> unit != null && unit.getIsGroundForce())) {
            return;
        }

        combatButtons.add(Buttons.red(
                player.factionButtonChecker() + MAUSOLEUM_DESTROY + tile.getPosition() + "|" + holder.getName() + "|"
                        + FoWHelper.factionOrColorForButtonId(opponent),
                "Use Walking Mausoleum",
                FactionEmojis.aeterna));
    }

    @ButtonHandler(MAUSOLEUM_DESTROY)
    public static void chooseMausoleumToDestroy(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] payload = buttonID.substring(MAUSOLEUM_DESTROY.length()).split("\\|", 3);
        if (game == null || player == null || payload.length != 3 || !player.hasUnit("aeterna_mech")) {
            return;
        }

        Tile tile = game.getTileByPosition(payload[0]);
        UnitHolder holder = tile == null ? null : tile.getUnitHolderFromPlanet(payload[1]);
        Player opponent = game.getPlayerFromColorOrFaction(payload[2]);
        if (holder == null
                || opponent == null
                || opponent.equals(player)
                || holder.getUnitKeysForPlayer(opponent).stream()
                        .map(opponent::getUnitFromUnitKey)
                        .noneMatch(unit -> unit != null && unit.getIsGroundForce())) {
            return;
        }

        List<Button> buttons = new ArrayList<>();
        for (UnitKey unitKey : holder.getUnitKeysForPlayer(player)) {
            UnitModel unit = player.getUnitFromUnitKey(unitKey);
            if (unit == null || !"aeterna_mech".equals(unit.getId())) {
                continue;
            }

            for (UnitState state : holder.getNonZeroUnitStates(unitKey)) {
                int count = holder.getUnitCountForState(unitKey, state);
                String stateText = switch (state) {
                    case dmg -> "damaged ";
                    case glv -> "galvanized ";
                    case dmg_glv -> "damaged galvanized ";
                    default -> "";
                };
                buttons.add(Buttons.red(
                        player.factionButtonChecker() + CHOOSE_MECH + tile.getPosition() + "|" + holder.getName() + "|"
                                + FoWHelper.factionOrColorForButtonId(opponent) + "|" + unitKey.asyncID() + "|" + state,
                        "Destroy 1 " + stateText + "Mech (" + count + ")",
                        unitKey.unitEmoji()));
            }
        }

        if (buttons.isEmpty()) {
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationNoPing() + ", please choose a Walking Mausoleum to destroy.",
                buttons);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler(CHOOSE_MECH)
    public static void resolveMausoleum(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] payload = buttonID.substring(CHOOSE_MECH.length()).split("\\|", 5);
        if (game == null || player == null || payload.length != 5 || !player.hasUnit("aeterna_mech")) {
            return;
        }

        Tile tile = game.getTileByPosition(payload[0]);
        UnitHolder holder = tile == null ? null : tile.getUnitHolderFromPlanet(payload[1]);
        Player opponent = game.getPlayerFromColorOrFaction(payload[2]);
        UnitKey mechKey = holder == null
                ? null
                : holder.getUnitKeysForPlayer(player).stream()
                        .filter(unitKey -> {
                            UnitModel unit = player.getUnitFromUnitKey(unitKey);
                            return unit != null && "aeterna_mech".equals(unit.getId());
                        })
                        .filter(unitKey -> unitKey.asyncID().equals(payload[3]))
                        .findFirst()
                        .orElse(null);
        UnitState state = Units.findUnitState(payload[4]);
        if (holder == null
                || opponent == null
                || opponent.equals(player)
                || mechKey == null
                || state == null
                || holder.getUnitCountForState(mechKey, state) < 1
                || holder.getUnitKeysForPlayer(opponent).stream()
                        .map(opponent::getUnitFromUnitKey)
                        .noneMatch(unit -> unit != null && unit.getIsGroundForce())) {
            return;
        }

        DestroyUnitService.destroyUnit(event, tile, game, new ParsedUnit(mechKey, 1, holder.getName()), true, state);
        sendMausoleumGroundForceButtons(event, game, player, opponent, tile, holder, 2);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(DESTROY_GROUND_FORCE)
    public static void destroyMausoleumGroundForce(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] payload = buttonID.substring(DESTROY_GROUND_FORCE.length()).split("\\|", 6);
        if (game == null || player == null || payload.length != 6 || !player.hasUnit("aeterna_mech")) {
            return;
        }

        Tile tile = game.getTileByPosition(payload[0]);
        UnitHolder holder = tile == null ? null : tile.getUnitHolderFromPlanet(payload[1]);
        Player opponent = game.getPlayerFromColorOrFaction(payload[2]);
        UnitState state = Units.findUnitState(payload[4]);
        int remaining;
        try {
            remaining = Integer.parseInt(payload[5]);
        } catch (NumberFormatException e) {
            return;
        }
        if (holder == null || opponent == null || opponent.equals(player) || state == null || remaining < 1) {
            return;
        }
        UnitKey unitKey = holder.getUnitKeysForPlayer(opponent).stream()
                .filter(key -> key.asyncID().equals(payload[3]))
                .findFirst()
                .orElse(null);
        UnitModel unit = unitKey == null || opponent == null ? null : opponent.getUnitFromUnitKey(unitKey);
        if (unit == null || !unit.getIsGroundForce() || holder.getUnitCountForState(unitKey, state) < 1) {
            return;
        }

        DestroyUnitService.destroyUnit(event, tile, game, new ParsedUnit(unitKey, 1, holder.getName()), true, state);
        notifyOpponentOfMausoleumInFog(game, player, opponent, unit, holder);
        ButtonHelper.deleteMessage(event);
        if (remaining > 1
                && holder.getUnitKeysForPlayer(opponent).stream()
                        .map(opponent::getUnitFromUnitKey)
                        .anyMatch(model -> model != null && model.getIsGroundForce())) {
            sendMausoleumGroundForceButtons(event, game, player, opponent, tile, holder, remaining - 1);
            return;
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(), player.getRepresentationNoPing() + " resolved _Walking Mausoleum_.");
    }

    private static void notifyOpponentOfMausoleumInFog(
            Game game, Player player, Player opponent, UnitModel unit, UnitHolder holder) {
        if (!game.isFowMode()) return;
        MessageHelper.sendMessageToChannel(
                opponent.getCorrectChannel(),
                Msg.of("homebrew.aeternaUnits.destroyed1OfYourOnWith")
                        .withPlayer(opponent, PlayerForm.REPRESENTATION)
                        .with("player2", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                        .with("name", unit.localizedName(Lang.of(game)))
                        .with("planet", Helper.getPlanetRepresentation(holder.getName(), game))
                        .build(game));
    }

    private static void sendMausoleumGroundForceButtons(
            ButtonInteractionEvent event,
            Game game,
            Player player,
            Player opponent,
            Tile tile,
            UnitHolder holder,
            int remaining) {
        List<Button> buttons = new ArrayList<>();
        for (UnitKey unitKey : holder.getUnitKeysForPlayer(opponent)) {
            UnitModel unit = opponent.getUnitFromUnitKey(unitKey);
            if (unit == null || !unit.getIsGroundForce()) {
                continue;
            }
            for (UnitState state : holder.getNonZeroUnitStates(unitKey)) {
                int count = holder.getUnitCountForState(unitKey, state);
                if (count < 1) {
                    continue;
                }
                String stateText = switch (state) {
                    case dmg -> "damaged ";
                    case glv -> "galvanized ";
                    case dmg_glv -> "damaged galvanized ";
                    default -> "";
                };
                buttons.add(Buttons.red(
                        player.factionButtonChecker() + DESTROY_GROUND_FORCE + tile.getPosition() + "|"
                                + holder.getName() + "|" + FoWHelper.factionOrColorForButtonId(opponent) + "|"
                                + unitKey.asyncID() + "|" + state
                                + "|" + remaining,
                        "Destroy 1 " + stateText + unit.getName() + " (" + count + ")",
                        unitKey.unitEmoji()));
            }
        }
        if (!buttons.isEmpty()) {
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    player.getRepresentationNoPing() + ", choose " + remaining + " opposing ground force"
                            + (remaining == 1 ? "" : "s") + " to destroy with _Walking Mausoleum_.",
                    buttons);
        }
    }

    public static void offerGraveyardEffectsForDestroyedUnits(
            net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent event,
            Game game,
            List<RemovedUnit> units) {
        if (game == null || units.isEmpty()) {
            return;
        }

        String actionKey = getCurrentActionKey(game);
        for (Player player : game.getRealPlayers()) {
            boolean graveyardII = player.hasUnit("aeterna_spacedock2");
            if (!graveyardII && !player.hasUnit("aeterna_spacedock")) {
                continue;
            }

            for (Tile dockTile : game.getTileMap().values()) {
                for (UnitHolder dockHolder : dockTile.getUnitHolders().values()) {
                    if (dockHolder.getUnitCount(UnitType.Spacedock, player) < 1) {
                        continue;
                    }

                    String dockKey = player.getFaction() + "_" + dockTile.getPosition() + "_" + dockHolder.getName();
                    if (actionKey.equals(game.getStoredValue(GRAVEYARD_USED_ACTION + dockKey))) {
                        continue;
                    }

                    for (RemovedUnit destroyed : units) {
                        if (!isInOrAdjacentSystem(game, player, dockTile, destroyed.tile())) {
                            continue;
                        }

                        UnitType unitType = destroyed.unitKey().unitType();
                        String payload =
                                dockTile.getPosition() + "|" + dockHolder.getName() + "|" + unitType + "|" + actionKey;
                        List<Button> buttons = new ArrayList<>();
                        if (graveyardII) {
                            buttons.add(Buttons.green(
                                    player.factionButtonChecker() + GRAVEYARD_II + payload,
                                    "Gain 1 Commodity and Produce 1 Unit",
                                    FactionEmojis.aeterna));
                        } else {
                            buttons.add(Buttons.blue(
                                    player.factionButtonChecker() + GRAVEYARD_COMM + payload,
                                    "Gain 1 Commodity",
                                    FactionEmojis.aeterna));
                            buttons.add(Buttons.green(
                                    player.factionButtonChecker() + GRAVEYARD_PRODUCE + payload,
                                    "Produce 1 Unit",
                                    FactionEmojis.aeterna));
                        }
                        buttons.add(
                                Buttons.red(player.factionButtonChecker() + GRAVEYARD_DECLINE + payload, "Decline"));
                        MessageHelper.sendMessageToChannelWithButtons(
                                player.getCorrectChannel(),
                                player.getRepresentationNoPing() + ", you may resolve _Graveyard "
                                        + (graveyardII ? "II" : "I") + "_ at "
                                        + getGraveyardLocation(game, player, dockTile, dockHolder)
                                        + " for the destroyed "
                                        + unitType.humanReadableName() + ".",
                                buttons);
                    }
                }
            }
        }
    }

    @ButtonHandler(GRAVEYARD_COMM)
    public static void resolveGraveyardCommodity(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (!resolveGraveyardIAction(event, game, player, buttonID, GRAVEYARD_COMM, false)) {
            return;
        }
        ButtonHelperStats.gainComms(event, game, player, 1, false);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(GRAVEYARD_PRODUCE)
    public static void resolveGraveyardProduction(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        resolveGraveyardIAction(event, game, player, buttonID, GRAVEYARD_PRODUCE, true);
    }

    @ButtonHandler(GRAVEYARD_II)
    public static void resolveGraveyardII(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] payload = buttonID.substring(GRAVEYARD_II.length()).split("\\|", 4);
        if (!resolveGraveyardAction(game, player, payload, true, false)) {
            return;
        }

        Tile dockTile = game.getTileByPosition(payload[0]);
        UnitHolder dockHolder = dockTile.getUnitHolders().get(payload[1]);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " activated _Graveyard II_ at "
                        + getGraveyardLocation(game, player, dockTile, dockHolder) + ".");
        ButtonHelperStats.gainComms(event, game, player, 1, false);
        sendGraveyardProductionButtons(event, game, player, dockTile, dockHolder);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(GRAVEYARD_DECLINE)
    public static void declineGraveyard(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] payload = buttonID.substring(GRAVEYARD_DECLINE.length()).split("\\|", 4);
        if (game == null || player == null || payload.length != 4) {
            return;
        }
        ButtonHelper.deleteMessage(event);
    }

    private static boolean resolveGraveyardIAction(
            ButtonInteractionEvent event, Game game, Player player, String buttonID, String prefix, boolean produce) {
        String[] payload = buttonID.substring(prefix.length()).split("\\|", 4);
        if (!resolveGraveyardAction(game, player, payload, false, produce)) {
            return false;
        }

        Tile dockTile = game.getTileByPosition(payload[0]);
        UnitHolder dockHolder = dockTile.getUnitHolders().get(payload[1]);
        if (produce) {
            sendGraveyardProductionButtons(event, game, player, dockTile, dockHolder);
            ButtonHelper.deleteMessage(event);
        }
        return true;
    }

    private static boolean resolveGraveyardAction(
            Game game, Player player, String[] payload, boolean graveyardII, boolean produce) {
        if (game == null
                || player == null
                || payload.length != 4
                || (graveyardII ? !player.hasUnit("aeterna_spacedock2") : !player.hasUnit("aeterna_spacedock"))
                || (!graveyardII && player.hasUnit("aeterna_spacedock2"))) {
            return false;
        }

        Tile dockTile = game.getTileByPosition(payload[0]);
        UnitHolder dockHolder =
                dockTile == null ? null : dockTile.getUnitHolders().get(payload[1]);
        UnitType unitType = Units.findUnitType(payload[2]);
        String dockKey = player.getFaction() + "_" + payload[0] + "_" + payload[1];
        if (dockHolder == null
                || dockHolder.getUnitCount(UnitType.Spacedock, player) < 1
                || unitType == null
                || payload[3].equals(game.getStoredValue(GRAVEYARD_USED_ACTION + dockKey))) {
            return false;
        }

        game.setStoredValue(GRAVEYARD_USED_ACTION + dockKey, payload[3]);
        return true;
    }

    private static void sendGraveyardProductionButtons(
            ButtonInteractionEvent event, Game game, Player player, Tile dockTile, UnitHolder dockHolder) {
        List<Button> buttons = Helper.getPlaceUnitButtons(event, player, game, dockTile, "graveyard", "place");
        buttons.removeIf(button -> PlaceUnitButtonIds.isTwoUnitProduction(button.getCustomId(), "place"));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + ", please choose a unit to produce with _Graveyard_ at "
                        + getGraveyardLocation(game, player, dockTile, dockHolder) + ".\n-# You must enforce the "
                        + " destroyed-unit type.",
                buttons);
    }

    private static String getGraveyardLocation(Game game, Player player, Tile dockTile, UnitHolder dockHolder) {
        return Msg.of("homebrew.aeternaUnits.in")
                .with("player", dockHolder.getRepresentation(game))
                .with("system", dockTile.getRepresentationForButtons(game, player))
                .build(game);
    }

    public static void addCryptControlTokenForDestroyedFighters(Game game, List<RemovedUnit> units) {
        if (game == null || units.stream().noneMatch(unit -> unit.unitKey().unitType() == UnitType.Fighter)) {
            return;
        }

        String actionKey = getCurrentActionKey(game);
        for (Player player : game.getRealPlayers()) {
            if (!player.hasUnit("aeterna_flagship")
                    || actionKey.equals(game.getStoredValue(CRYPT_USED_ACTION + player.getFaction()))
                    || units.stream()
                            .filter(unit -> unit.unitKey().unitType() == UnitType.Fighter)
                            .noneMatch(unit -> hasCryptInOrAdjacentSystem(game, player, unit.tile()))) {
                continue;
            }

            int tokenCount = getCryptTokenCount(game, player) + 1;
            game.setStoredValue(CRYPT_TOKEN_COUNT + player.getFaction(), Integer.toString(tokenCount));
            game.setStoredValue(CRYPT_USED_ACTION + player.getFaction(), actionKey);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing()
                            + " added a control token to _The Crypt_ after a fighter was destroyed. It now has "
                            + tokenCount + " control token" + (tokenCount <= 1 ? "" : "s ") + "on it and a capacity of "
                            + getCryptEffectiveCapacity(game, player) + ".");
        }
    }

    public static Button getCryptCapacityInfoButton(Player player) {
        return Buttons.gray(
                player.factionButtonChecker() + SHOW_CRYPT_CAPACITY, "Check The Crypt Capacity", FactionEmojis.aeterna);
    }

    @ButtonHandler(SHOW_CRYPT_CAPACITY)
    public static void showCryptCapacity(ButtonInteractionEvent event, Game game, Player player) {
        if (game == null || player == null || !player.hasUnit("aeterna_flagship")) {
            return;
        }
        int tokenCount = getCryptTokenCount(game, player);
        MessageHelper.sendMessageToEventChannel(
                event,
                "_The Crypt_ has " + tokenCount + " control token" + (tokenCount == 1 ? "" : "s")
                        + " and effective capacity " + getCryptEffectiveCapacity(game, player) + ".");
    }

    public static int getCryptTokenCount(Game game, Player player) {
        if (game == null || player == null) {
            return 0;
        }
        try {
            return Math.max(0, Integer.parseInt(game.getStoredValue(CRYPT_TOKEN_COUNT + player.getFaction())));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static boolean changeCryptTokens(Game game, Player player, int change) {
        if (game == null || player == null || !player.hasUnit("aeterna_flagship")) return false;
        int count = getCryptTokenCount(game, player);
        if (change < 0 && count < -change) return false;
        game.setStoredValue(CRYPT_TOKEN_COUNT + player.getFaction(), Integer.toString(count + change));
        return true;
    }

    private static int getCryptEffectiveCapacity(Game game, Player player) {
        return 2 + 2 * getCryptTokenCount(game, player);
    }

    public static void clearCryptActionState(Game game, Player player) {
        if (game == null || player == null) {
            return;
        }
        game.removeStoredValue(CRYPT_USED_ACTION + player.getFaction());
    }

    public static void clearCryptActionState(Game game) {
        if (game == null) {
            return;
        }
        game.getStoredValueMap().keySet().stream()
                .filter(key -> key.startsWith(CRYPT_USED_ACTION))
                .toList()
                .forEach(game::removeStoredValue);
    }

    public static void clearGraveyardActionState(Game game, Player player) {
        if (game == null || player == null) {
            return;
        }
        game.getStoredValueMap().keySet().stream()
                .filter(key -> key.startsWith(GRAVEYARD_USED_ACTION + player.getFaction() + "_"))
                .toList()
                .forEach(game::removeStoredValue);
    }

    public static void clearGraveyardActionState(Game game) {
        if (game == null) {
            return;
        }
        game.getStoredValueMap().keySet().stream()
                .filter(key -> key.startsWith(GRAVEYARD_USED_ACTION))
                .toList()
                .forEach(game::removeStoredValue);
    }

    private static String getCurrentActionKey(Game game) {
        Player activePlayer = game.getActivePlayer();
        return game.getRound() + "_" + game.getPhaseOfGame() + "_"
                + (activePlayer == null
                        ? "none"
                        : activePlayer.getFaction() + "_" + activePlayer.getInRoundTurnCount());
    }

    private static boolean hasCryptInOrAdjacentSystem(Game game, Player player, Tile tile) {
        if (tile == null) {
            return false;
        }
        if (ButtonHelper.doesPlayerHaveFSHere("aeterna_flagship", player, tile)) {
            return true;
        }
        return Adjacency.of(game, player).forEffects().into(tile.getPosition()).stream()
                .map(game::getTileByPosition)
                .anyMatch(adjacentTile -> ButtonHelper.doesPlayerHaveFSHere("aeterna_flagship", player, adjacentTile));
    }

    private static boolean isInOrAdjacentSystem(Game game, Player player, Tile sourceTile, Tile targetTile) {
        if (sourceTile == null || targetTile == null) {
            return false;
        }
        return sourceTile.getPosition().equals(targetTile.getPosition())
                || Adjacency.of(game, player)
                        .forEffects()
                        .from(sourceTile.getPosition())
                        .contains(targetTile.getPosition());
    }
}
