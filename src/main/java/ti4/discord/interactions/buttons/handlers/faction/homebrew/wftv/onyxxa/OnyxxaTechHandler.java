package ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.ButtonHelperSCs;
import ti4.helpers.ButtonHelperStats;
import ti4.helpers.FoWHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.GameMessage;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.button.ReactionService;
import ti4.service.emoji.FactionEmojis;
import ti4.service.strategycard.StrategyCardMessageService;
import ti4.service.strategycard.StrategyCardSecondaryButtonService;
import ti4.service.unit.DestroyUnitService;
import ti4.service.unit.ParsedUnit;

@UtilityClass
public class OnyxxaTechHandler {

    public static final String SACRIFICIAL_COMMAND = "baconcy";
    public static final String SACRIFICIAL_COMMAND_LEGACY = "baconcy_legacy";

    private static final String USED_THIS_ACTION = "sacrificialCommandUsed";

    public static void clearSacrificialCommandUses(Game game) {
        game.getRealPlayers().forEach(player -> game.removeStoredValue(USED_THIS_ACTION + player.getFaction()));
    }

    private static boolean alreadyUsedThisAction(Game game, Player player) {
        return player.hasTech(SACRIFICIAL_COMMAND)
                && !game.getStoredValue(USED_THIS_ACTION + player.getFaction()).isEmpty();
    }

    private static void markSacrificialCommandUsedThisAction(Game game, Player player) {
        game.setStoredValue(USED_THIS_ACTION + player.getFaction(), "true");
    }

    private static boolean refuseIfAlreadyUsed(ButtonInteractionEvent event, Game game, Player player) {
        if (!alreadyUsedThisAction(game, player)) return false;
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentation() + ", you have already used _Sacrificial Command_ this action.");
        ButtonHelper.deleteMessage(event);
        return true;
    }

    public static boolean hasSacrificialCommand(Player player) {
        return player.hasTech(SACRIFICIAL_COMMAND) || player.hasTech(SACRIFICIAL_COMMAND_LEGACY);
    }

    public static void offerStrategicInversion(Game game, Player player) {
        if (!player.hasTech("baconcg")) return;
        List<Button> scButtons = new ArrayList<>();
        for (int scNum : player.getSCs()) {
            if (StrategyCardSecondaryButtonService.getSecondaryAbilityButtons(game, scNum)
                    .isEmpty()) continue;
            scButtons.add(Buttons.gray(
                    player.factionButtonChecker() + "strategicInversionCard_" + scNum,
                    "Secondary of " + game.getSCName(scNum)));
        }
        if (scButtons.isEmpty()) return;
        scButtons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged() + ", choose the strategy card whose secondary ability you will"
                        + " resolve with _Strategic Inversion_. This spends 1 command token from your strategy pool"
                        + " (except for **Leadership**).",
                scButtons);
    }

    @ButtonHandler("strategicInversionCard_")
    public static void resolveStrategicInversionCard(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        int scNum = Integer.parseInt(buttonID.replace("strategicInversionCard_", ""));
        String payment = "";
        if (!isLeadership(game, scNum)) {
            if (player.getStrategicCC() < 1) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + ", you have no command tokens in your strategy pool to resolve"
                                + " the secondary ability of **" + game.getSCName(scNum) + "**.");
                return;
            }
            player.setStrategicCC(player.getStrategicCC() - 1);
            payment = " spent 1 command token from their strategy pool and";
            offerSacrificialCommandRefundForStrategicInversion(game, player, scNum);
        }
        ButtonHelper.deleteMessage(event);
        List<Button> scButtons =
                new ArrayList<>(StrategyCardSecondaryButtonService.getSecondaryAbilityButtons(game, scNum));
        scButtons.add(Buttons.DONE_RED_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + payment + " is using _Strategic Inversion_ to resolve the secondary"
                        + " ability of **" + game.getSCName(scNum) + "**.",
                scButtons);
    }

    private static boolean isTrade(Game game, int scNum) {
        return game.getStrategyCardModelByInitiative(scNum)
                .map(scModel -> scModel.usesAutomationForSCID("pok5trade"))
                .orElse(false);
    }

    private static boolean isLeadership(Game game, int scNum) {
        return game.getStrategyCardModelByInitiative(scNum)
                .map(scModel -> scModel.usesAutomationForSCID("pok1leadership"))
                .orElse(false);
    }

    public static void serveSacrificialCommandButtons(Game game, Player player, int scNum) {
        if (resolvesPrimaryForFree(game, player, scNum) || alreadyUsedThisAction(game, player)) return;
        boolean legacy = player.hasTech(SACRIFICIAL_COMMAND_LEGACY);
        Player unitOwner = legacy ? game.getActivePlayer() : game.getPlayerFromSC(scNum);
        List<Button> buttons = sacrificialShipButtons(
                game,
                player,
                getPositionsInOrAdjacentToUnitsOf(game, player, unitOwner),
                "sacrificialShip_" + scNum + "_");
        if (buttons.isEmpty()) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentation() + " since you have _Sacrificial Command_ you may destroy 1 of your"
                        + " non-fighter ships in or adjacent to a system that contains "
                        + (legacy ? "the active player's units" : "units of the player whose strategy card it is")
                        + " instead of spending a command token from your strategy pool on **"
                        + game.getSCName(scNum) + "**. If you wish to do so, please choose which ship to destroy.",
                buttons);
    }

    public static void offerSacrificialCommandRefundForStrategize(
            Game game, Player player, Collection<Player> readiedCardHolders) {
        if (!player.hasTech(SACRIFICIAL_COMMAND) || alreadyUsedThisAction(game, player)) return;
        Set<String> positions = new HashSet<>();
        readiedCardHolders.forEach(holder -> positions.addAll(getPositionsInOrAdjacentToUnitsOf(game, player, holder)));
        offerSacrificialCommandRefund(
                game,
                player,
                positions,
                "_Strategize_",
                "units of the player whose strategy card you resolve (an unchosen card has no such player)");
    }

    private static void offerSacrificialCommandRefundForStrategicInversion(Game game, Player player, int scNum) {
        if (!player.hasTech(SACRIFICIAL_COMMAND) || alreadyUsedThisAction(game, player)) return;
        offerSacrificialCommandRefund(
                game,
                player,
                getPositionsInOrAdjacentToUnitsOf(game, player, game.getPlayerFromSC(scNum)),
                "**" + game.getSCName(scNum) + "** (_Strategic Inversion_)",
                "your units");
    }

    private static void offerSacrificialCommandRefund(
            Game game, Player player, Set<String> positions, String spentOn, String condition) {
        List<Button> buttons = sacrificialShipButtons(game, player, positions, "sacrificialRefund_");
        if (buttons.isEmpty()) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentation() + ", 1 command token was spent from your strategy pool on " + spentOn
                        + ". Since you have _Sacrificial Command_, you may destroy 1 of your non-fighter ships in or"
                        + " adjacent to a system that contains " + condition + " to spend that token from your"
                        + " reinforcements instead. If you do, choose which ship to destroy and the token returns to"
                        + " your strategy pool.",
                buttons);
    }

    @ButtonHandler("sacrificialRefund_")
    public static void resolveSacrificialCommandRefund(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (refuseIfAlreadyUsed(event, game, player)) return;
        String[] parts = buttonID.replace("sacrificialRefund_", "").split("_");
        Tile tile = game.getTileByPosition(parts[0]);
        UnitKey unitKey = Units.getUnitKey(parts[1], player.getColorID());
        if (tile == null || unitKey == null || tile.getSpaceUnitHolder().getUnitCount(unitKey) < 1) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), player.getRepresentation() + ", that ship is no longer there.");
            return;
        }
        DestroyUnitService.destroyUnit(event, tile, game, new ParsedUnit(unitKey), false);
        markSacrificialCommandUsedThisAction(game, player);
        player.setStrategicCC(player.getStrategicCC() + 1);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.onyxxaTech.destroyed1InWithSacrificialCommand")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with(
                                "unit",
                                Msg.of("common.unitType.name")
                                        .with("unit", unitKey.unitType().plainName())
                                        .with("name", unitKey.humanReadableName()))
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> sacrificialShipButtons(
            Game game, Player player, Set<String> positions, String buttonPrefix) {
        List<Button> buttons = new ArrayList<>();
        for (String position : positions) {
            Tile tile = game.getTileByPosition(position);
            if (tile == null) continue;
            for (UnitKey unitKey : tile.getSpaceUnitHolder().getUnitKeysForPlayer(player)) {
                if (unitKey.unitType() == UnitType.Fighter) continue;
                UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                if (unitModel == null || !unitModel.getIsShip()) continue;
                buttons.add(Buttons.red(
                        player.factionButtonChecker() + buttonPrefix + position + "_" + unitKey.asyncID(),
                        Msg.of("homebrew.onyxxaTech.destroyIn.button")
                                .with(
                                        "unit",
                                        Msg.of("common.unitType.name")
                                                .with("unit", unitKey.unitType().plainName())
                                                .with("name", unitKey.humanReadableName()))
                                .with("system", tile.getRepresentationForButtons(game, player))
                                .build(game)));
            }
        }
        if (buttons.isEmpty()) return buttons;
        buttons.add(Buttons.DONE_DELETE_BUTTONS
                .withLabel("Decline Sacrificial Command")
                .withEmoji(FactionEmojis.onyxxa.asEmoji()));
        return buttons;
    }

    private static boolean resolvesPrimaryForFree(Game game, Player player, int scNum) {
        return player.getSCs().contains(scNum) && !OnyxxaAbilityHandler.isDetachmentCard(game, player, scNum);
    }

    @ButtonHandler("sacrificialShip_")
    public static void resolveSacrificialCommand(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (refuseIfAlreadyUsed(event, game, player)) return;
        String[] parts = buttonID.replace("sacrificialShip_", "").split("_");
        int scNum = Integer.parseInt(parts[0]);
        Tile tile = game.getTileByPosition(parts[1]);
        UnitKey unitKey = Units.getUnitKey(parts[2], player.getColorID());
        if (tile == null || unitKey == null || tile.getSpaceUnitHolder().getUnitCount(unitKey) < 1) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), player.getRepresentation() + ", that ship is no longer there.");
            return;
        }
        DestroyUnitService.destroyUnit(event, tile, game, new ParsedUnit(unitKey), false);
        markSacrificialCommandUsedThisAction(game, player);
        String scMessageId = StrategyCardMessageService.getStrategyCardMessage(game.getName(), game.getRound(), scNum)
                .map(GameMessage::messageId)
                .orElse(null);
        String result;
        if (!OnyxxaAbilityHandler.hasPaidFollowToken(game, player, scNum)) {
            if (!player.getFollowedSCs().contains(scNum)) {
                ButtonHelperFactionSpecific.resolveVadenSCDebt(player, scNum, game, event);
                player.addFollowedSC(scNum, event);
            }
            OnyxxaAbilityHandler.markFollowTokenPaid(game, player, scNum);
            if (scMessageId != null) {
                ButtonHelperSCs.addUsedSCPlayer(scMessageId, game, player);
            }
            if (isTrade(game, scNum)) {
                ButtonHelperStats.replenishComms(event, game, player, false);
            }
            result = " to perform the secondary ability of **" + game.getSCName(scNum) + "**";
        } else if (OnyxxaAbilityHandler.canUseStrategicFluidity(game, player, scNum)) {
            result = OnyxxaAbilityHandler.applyStrategicFluidity(event, game, player, scNum);
        } else {
            result = " on **" + game.getSCName(scNum) + "**";
        }
        if (scMessageId != null) {
            ReactionService.addReaction(player, false, null, null, scMessageId, game);
        }
        String msg = Msg.of("homebrew.onyxxaTech.destroyed1InWithSacrificialCommand2")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .with(
                        "unit",
                        Msg.of("common.unitType.name")
                                .with("unit", unitKey.unitType().plainName())
                                .with("name", unitKey.humanReadableName()))
                .with("system", tile.getRepresentationForButtons(game, player))
                .with("result", result)
                .build(game);
        MessageChannel channel =
                game.isFowMode() ? player.getCorrectChannel() : ButtonHelper.getSCFollowChannel(game, player, scNum);
        MessageHelper.sendMessageToChannel(channel, msg.replace("..", "."));
        ButtonHelper.deleteMessage(event);
    }

    private static Set<String> getPositionsInOrAdjacentToUnitsOf(Game game, Player player, Player unitOwner) {
        Set<String> positions = new HashSet<>();
        if (unitOwner == null) return positions;
        Adjacency adjacency = Adjacency.of(game, player).forEffects().withSelf();
        for (Tile tile : game.getTileMap().values()) {
            if (FoWHelper.playerHasUnitsInSystem(unitOwner, tile)) {
                positions.addAll(adjacency.into(tile.getPosition()));
            }
        }
        return positions;
    }
}
