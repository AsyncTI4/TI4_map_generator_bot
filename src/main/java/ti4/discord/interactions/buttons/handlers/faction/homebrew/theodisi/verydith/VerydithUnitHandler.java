package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.verydith;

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
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
public class VerydithUnitHandler {
    public static void offerMechChoice(Game game, Player player, Tile tile) {
        offerMechChoice(game, player, player, tile);
    }

    public static void offerMechChoice(Game game, Player player, Player tokenOwner, Tile tile) {
        if (player == null
                || tokenOwner == null
                || (game.isFowMode()
                        && !FoWHelper.getTilePositionsToShow(game, player).contains(tile.getPosition()))) {
            return;
        }
        int mechCount = game.getRealPlayers().stream()
                .filter(other -> other != player && other.hasUnit("verydith_mech"))
                .mapToInt(other -> tile.getUnitHolders().values().stream()
                        .mapToInt(holder -> holder.getUnitCount(UnitType.Mech, other))
                        .sum())
                .sum();
        String prefix = player.factionButtonChecker();
        List<Button> buttons = List.of(
                Buttons.green(prefix + "verydithMechPay", "Spend 1 Influence"),
                Buttons.red(prefix + "verydithMechDestroy", "Destroy 1 Unit"),
                Buttons.gray(
                        prefix + "verydithMechRestore_" + tile.getPosition() + "|" + tokenOwner.getColor(),
                        "Leave Token in System"));
        for (int i = 0; i < mechCount; i++) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Msg.of("homebrew.verydithUnit.toReturnTheCommandTokenFrom")
                            .withPlayer(player, PlayerForm.REPRESENTATION)
                            .with("system", tile.getRepresentationForButtons(game, player))
                            .with(
                                    "detail",
                                    (mechCount > 1
                                            ? Msg.of("homebrew.sentinel.mechIndex")
                                                    .with("index", i + 1)
                                                    .with("total", mechCount)
                                            : Msg.EMPTY))
                            .build(game),
                    buttons);
        }
    }

    @ButtonHandler("verydithMechPay")
    public static void pay(ButtonInteractionEvent event, Game game, Player player) {
        List<Button> buttons = new ArrayList<>(ButtonHelper.getExhaustButtonsWithTG(game, player, "inf"));
        buttons.add(Buttons.DONE_EXHAUSTING_PLANETS_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation() + ", spend 1 influence for a Pactforged Sentinel (Verydith mech).",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("verydithMechRestore_")
    public static void restore(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("verydithMechRestore_".length()).split("\\|", 2);
        Tile tile = game.getTileByPosition(parts[0]);
        if (tile != null && parts.length == 2) {
            String commandToken = Mapper.getCCID(parts[1]);
            if (!tile.hasCC(commandToken)) {
                tile.addCC(commandToken);
            }
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("homebrew.verydithUnit.leftTheCommandTokenInIf")
                            .withPlayer(player, PlayerForm.REPRESENTATION)
                            .with("system", tile.getRepresentationForButtons(game, player))
                            .build(game));
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("verydithMechDestroy")
    public static void chooseSystem(ButtonInteractionEvent event, Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (tile.getUnitHolders().values().stream()
                    .anyMatch(holder -> !holder.getUnitKeysForPlayer(player).isEmpty())) {
                buttons.add(Buttons.red(
                        player.factionButtonChecker() + "verydithMechSystem_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)));
            }
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "You have no units on the board to destroy.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation() + ", choose a system containing a unit to destroy.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("verydithMechSystem_")
    public static void chooseUnit(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.substring("verydithMechSystem_".length()));
        if (tile == null) return;
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder holder : tile.getUnitHolders().values()) {
            for (UnitKey key : holder.getUnitKeysForPlayer(player)) {
                for (UnitState state : holder.getNonZeroUnitStates(key)) {
                    buttons.add(Buttons.red(
                            player.factionButtonChecker() + "verydithMechUnit_" + tile.getPosition() + "|"
                                    + holder.getName() + "|" + key.asyncID() + "|" + state.name(),
                            "Destroy " + (state == UnitState.none ? "" : state.humanDescr() + " ")
                                    + key.humanReadableName() + " on " + holder.getName(),
                            key.unitEmoji()));
                }
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation() + ", choose a unit to destroy for a Pactforged Sentinel (Verydith mech).",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("verydithMechUnit_")
    public static void destroy(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("verydithMechUnit_".length()).split("\\|", 4);
        Tile tile = parts.length == 4 ? game.getTileByPosition(parts[0]) : null;
        UnitHolder holder = tile == null ? null : tile.getUnitHolders().get(parts[1]);
        UnitKey key = holder == null ? null : Mapper.getUnitKey(parts[2], player.getColor());
        UnitState state = parts.length == 4 ? Units.findUnitState(parts[3]) : null;
        if (key != null && state != null && holder.getUnitCountForState(key, state) > 0) {
            RemoveUnitService.removeUnit(event, tile, game, player, holder, key.unitType(), 1, state);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("homebrew.verydithUnit.destroyed1InForAPactforged")
                            .withPlayer(player, PlayerForm.REPRESENTATION)
                            .with(
                                    "unit",
                                    Msg.of("common.unitType.name")
                                            .with("unit", key.unitType().plainName())
                                            .with("name", key.humanReadableName()))
                            .with("system", tile.getRepresentationForButtons(game, player))
                            .build(game));
        }
        ButtonHelper.deleteMessage(event);
    }
}
