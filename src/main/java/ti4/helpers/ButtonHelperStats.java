package ti4.helpers;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomStrainHandler;
import ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament.PlotCardsService;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsDSButtonHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.game.MonumentsService;
import ti4.service.leader.AhkSieverIncome;
import ti4.service.leader.CommanderUnlockCheckService;

public final class ButtonHelperStats {

    @ButtonHandler("convertComms_") // convertComms_12(_stay)
    public static void convertCommButton(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        boolean deleteMsg = !buttonID.endsWith("_stay");
        int amt = Integer.parseInt(buttonID.split("_")[1]);
        Tile tile = null;
        if (deleteMsg && buttonID.split("_").length >= 3) {
            tile = game.getTileByPosition(buttonID.split("_")[2]);
        }
        convertComms(event, game, player, amt, deleteMsg, tile, AhkSieverIncome.isFromAhkSiever(buttonID));
    }

    @ButtonHandler("gainComms_") // gainComms_12(_stay)
    public static void gainCommsButton(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        boolean deleteMsg = !buttonID.endsWith("_stay");
        int amt = Integer.parseInt(buttonID.split("_")[1]);
        Tile tile = null;
        if (deleteMsg && buttonID.split("_").length >= 3) {
            tile = game.getTileByPosition(buttonID.split("_")[2]);
        }
        gainComms(event, game, player, amt, deleteMsg, false, tile, AhkSieverIncome.isFromAhkSiever(buttonID));
    }

    public static void convertComms(ButtonInteractionEvent event, Game game, Player player, int amt) {
        convertComms(
                event, game, player, amt, event.getMessage().getContentRaw().contains("explore"));
    }

    public static void convertComms(
            ButtonInteractionEvent event, Game game, Player player, int amt, boolean deleteMsg) {
        convertComms(event, game, player, amt, deleteMsg, null, false);
    }

    private static void convertComms(
            ButtonInteractionEvent event,
            Game game,
            Player player,
            int amt,
            boolean deleteMsg,
            Tile tile,
            boolean fromAhkSiever) {
        int initComm = player.getCommodities();
        Msg message;
        if (player.getCommodities() >= amt) {
            player.setCommodities(player.getCommodities() - amt);
            player.setTg(player.getTg() + amt);
            message = Msg.of("common.stats.converted").with("count", amt);
        } else if (player.getCommodities() == 1) {
            message = Msg.of("common.stats.convertedLast").with("count", amt);
            player.setTg(player.getTg() + player.getCommodities());
            player.setCommodities(0);
        } else {
            message = Msg.of("common.stats.convertedRemaining")
                    .with("remaining", player.getCommodities())
                    .with("count", amt);
            player.setTg(player.getTg() + player.getCommodities());
            player.setCommodities(0);
        }
        message = message.withPlayer(player, PlayerForm.REPRESENTATION_NO_PING);
        if (game.isFowMode())
            FoWHelper.pingAllPlayersWithFullStats(
                    game, event, player, withCombatNote(game, message.with("fog", Arg.yesNo(true)), tile));

        CommanderUnlockCheckService.checkPlayer(player, "hacan");
        String convertedText = withCombatNote(game, message.with("fog", Arg.yesNo(false)), tile);
        if (fromAhkSiever) {
            AhkSieverIncome.recordConverted(player, initComm - player.getCommodities());
            convertedText += "\n" + AhkSieverIncome.totalNote(game, player);
        }
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), convertedText);

        if (deleteMsg) ButtonHelper.deleteMessage(event);
    }

    private static String withCombatNote(Game game, Msg message, Tile tile) {
        String text = message.build(game);
        if (tile == null) return text;
        return text + " "
                + Msg.of("common.stats.dueToCombat")
                        .with("tile", tile.getPosition())
                        .build(game);
    }

    public static void gainComms(
            GenericInteractionCreateEvent event, Game game, Player player, int amt, boolean deleteMsg) {
        gainComms(event, game, player, amt, deleteMsg, false);
    }

    public static void gainComms(
            GenericInteractionCreateEvent event,
            Game game,
            Player player,
            int amt,
            boolean deleteMsg,
            boolean skipOutput) {
        gainComms(event, game, player, amt, deleteMsg, skipOutput, null, false);
    }

    private static void gainComms(
            GenericInteractionCreateEvent event,
            Game game,
            Player player,
            int amt,
            boolean deleteMsg,
            boolean skipOutput,
            Tile tile,
            boolean fromAhkSiever) {
        int initComm = player.getCommodities();
        boolean limited = player.getCommodities() + amt > player.getCommoditiesTotal() && !game.isAgeOfCommerceMode();
        if (limited) {
            player.setCommodities(player.getCommoditiesTotal());
        } else {
            player.setCommodities(player.getCommodities() + amt);
        }
        Msg gainedMsg = Msg.of("common.stats.gainedComms")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("count", player.getCommodities() - initComm)
                .with("before", initComm)
                .with("after", player.getCommoditiesRepresentation());
        String fogMessage = gainedMsg.with("fog", Arg.yesNo(true)).build(game);
        String message = gainedMsg.with("fog", Arg.yesNo(false)).build(game);
        if (limited) {
            message += "\n"
                    + Msg.of("common.stats.gainedCommsLimited")
                            .with("count", amt)
                            .build(game);
        }
        int finalComm = player.getCommodities();
        if (tile != null) {
            message += " "
                    + Msg.of("common.stats.dueToCombat")
                            .with("tile", tile.getPosition())
                            .build(game);
        }

        if (fromAhkSiever) {
            AhkSieverIncome.recordGained(player, finalComm - initComm);
            message += "\n" + AhkSieverIncome.totalNote(game, player);
        }

        if (!skipOutput) MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        if (game.isFowMode()) FoWHelper.pingAllPlayersWithFullStats(game, event, player, fogMessage);
        ButtonHelperAgents.toldarAgentInitiation(game, player, amt);
        if (deleteMsg) ButtonHelper.deleteMessage(event);
        afterGainCommsChecks(game, player, finalComm - initComm);
    }

    public static void replenishComms(
            GenericInteractionCreateEvent event, Game game, Player player, boolean skipOutput) {
        int initComm = player.getCommodities();
        player.setCommodities(player.getCommodities() + player.getCommoditiesTotal());

        Msg message = Msg.of("common.stats.replenished")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("before", initComm)
                .with("after", player.getCommodities());
        int finalComm = player.getCommodities();

        if (!skipOutput)
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    message.with("fog", Arg.yesNo(false)).build(game));
        if (game.isFowMode())
            FoWHelper.pingAllPlayersWithFullStats(
                    game, event, player, message.with("fog", Arg.yesNo(true)).build(game));

        afterGainCommsChecks(game, player, finalComm - initComm);
        ButtonHelper.resolveMinisterOfCommerceCheck(game, player, event);
        ButtonHelperAgents.cabalAgentInitiation(game, player);
        BloomStrainHandler.resolveRhizomaticActive(player, game);
        offerBountyBrokerageAfterReplenish(game, player);
        if (player.hasUnlockedBreakthrough("axisbt")) {
            int numOfNeighbors = ButtonHelper.getNumberOfUnitUpgrades(player);
            String axisBtMessage = player.getRepresentationUnfogged()
                    + " _Axis Breakthrough_ triggered, so your trade goods have increased due to your "
                    + numOfNeighbors
                    + " unit upgrade technologies (" + player.getTg() + "->" + (player.getTg() + numOfNeighbors)
                    + ").";
            player.setTg(numOfNeighbors + player.getTg());
            ButtonHelperAgents.resolveArtunoCheck(player, numOfNeighbors);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), axisBtMessage);
            ButtonHelperAbilities.pillageCheck(player, game);
        }
        ButtonHelperFactionSpecific.offerThwart(game, player);
    }

    public static void offerBountyBrokerageAfterReplenish(Game game, Player player) {
        offerBountyBrokerageAfterReplenish(game, player, false);
    }

    public static void offerBountyBrokerageAfterTradeWash(Game game, Player player) {
        offerBountyBrokerageAfterReplenish(game, player, true);
    }

    private static void offerBountyBrokerageAfterReplenish(Game game, Player player, boolean wasWashed) {
        if (game.isMonumentsMode() && (player.getCommodities() > 0 || (wasWashed && player.getTg() > 0))) {
            for (Player monumentOwner : game.getRealPlayers()) {
                if (monumentOwner != player
                        && MonumentsService.isMonumentOnBoard(game, monumentOwner, "vaden_monument")
                        && monumentOwner.getDebtTokenCount(player.getColor(), Constants.VADEN_DEBT_POOL) > 0
                        && MonumentsService.getTilesInOrAdjacentToPlayerMonument(game, monumentOwner).stream()
                                .anyMatch(tile -> FoWHelper.playerHasActualShipsInSystem(player, tile))) {
                    MonumentsDSButtonHandler.offerBountyBrokerage(game, monumentOwner, player, wasWashed);
                }
            }
        }
    }

    public static void gainTGs(
            GenericInteractionCreateEvent event, Game game, Player player, int amt, boolean skipOutput) {
        if (amt == 0) return;
        Msg message = Msg.of("common.stats.gainedTradeGoods")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .with("count", amt)
                .with("change", player.gainTG(amt));
        if (!skipOutput)
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    message.with("fog", Arg.yesNo(false)).build(game));
        if (game.isFowMode())
            FoWHelper.pingAllPlayersWithFullStats(
                    game, event, player, message.with("fog", Arg.yesNo(true)).build(game));

        // After gain tg checks
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, amt);
    }

    public static void afterGainCommsChecks(Game game, Player player, int realGain) {
        if (player.hasAbility("military_industrial_complex")
                && ButtonHelperAbilities.getBuyableAxisOrders(player, game).size() > 1) {
            String axis = Msg.of("common.stats.axisOrders")
                    .withPlayer(player, PlayerForm.UNFOGGED)
                    .build(game);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(), axis, ButtonHelperAbilities.getBuyableAxisOrders(player, game));
        }
        CommanderUnlockCheckService.checkPlayer(player, "mykomentori");
        PlotCardsService.resolveSiphon(game, player, realGain);
    }

    public static void sendGainCCButtons(Game game, Player player, boolean redistribute) {
        List<Button> buttons = null;
        if (redistribute) buttons = ButtonHelper.getGainAndLoseCCButtons(player);
        if (!redistribute) buttons = ButtonHelper.getGainCCButtons(player);
        game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation()); // redundant

        String message = Msg.of("common.stats.gainTokens")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .with("tokens", player.getCCRepresentation())
                .with("redistribute", Arg.yesNo(redistribute))
                .build(game);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }
}
