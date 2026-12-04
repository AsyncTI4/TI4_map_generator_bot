package ti4.discord.interactions.buttons.handlers.actioncards;

import java.util.HashMap;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.EscapeClauseActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.RelitigateLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.BeansMonumentHandler;
import ti4.discord.interactions.buttons.ids.SabotageButtonIds;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ActionCardTargets;
import ti4.helpers.AgendaRiderHelper;
import ti4.helpers.AgendaWhensAftersHelper;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperCommanders;
import ti4.helpers.ButtonHelperModifyUnits;
import ti4.helpers.Helper;
import ti4.message.GameMessageManager;
import ti4.message.MessageHelper;
import ti4.service.actioncard.SabotageService;
import ti4.service.button.ReactionService;
import ti4.spring.service.gameevent.GameEventDraft;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;
import ti4.spring.service.gameevent.GameSubEvent;

@UtilityClass
class ActionCardButtonHandler {

    @ButtonHandler("no_sabotage")
    public static void noSabotage(ButtonInteractionEvent event, Game game, Player player) {
        String message = game.isFowMode() ? "No Sabotage" : null;
        ReactionService.addReaction(event, game, player, message);
    }

    @ButtonHandler("increaseTGonSC_")
    public static void increaseTGonSC(ButtonInteractionEvent event, String buttonID, Game game) {
        String sc = buttonID.replace("increaseTGonSC_", "");
        int scNum = Integer.parseInt(sc);
        int newTradeGoodCount = game.addTradeGoodsToStrategyCard(scNum, 1);
        boolean useSingular = newTradeGoodCount == 1;
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                "Added 1 trade good to **" + Helper.getSCName(scNum, game) + "**. There " + (useSingular ? "is" : "are")
                        + " now " + newTradeGoodCount + " trade good" + (useSingular ? "" : "s") + " on it.");
    }

    private static void recordCanceled(Game game, Player canceler, Player target, String cardName, String method) {
        String targetFaction = target == null ? null : target.getFaction();
        GameSubEvent.CardCanceled canceled =
                new GameSubEvent.CardCanceled(targetFaction, cardName, canceler.getFaction(), method);
        if (GameEventDraft.stage(game, canceled)) {
            return;
        }
        Map<String, Object> payload = new HashMap<>();
        payload.put("cardName", cardName);
        payload.put("method", method);
        if (targetFaction != null) {
            payload.put("targetFaction", targetFaction);
        }
        GameEventService.commit(game, GameEventType.CARD_CANCELED, canceler, payload);
    }

    @ButtonHandler("sabotage_")
    public static void sabotage(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        SabotageButtonIds.Parsed sabotageId = SabotageButtonIds.parse(buttonID);
        String type = sabotageId.method();
        String acName = sabotageId.cardName();
        String target = "somebody";
        Player targetPlayer = null;
        if (sabotageId.targetFaction() != null) {
            Player p2 = game.getPlayerFromColorOrFaction(sabotageId.targetFaction());
            if (p2 != null) {
                targetPlayer = p2;
                target = p2.getRepresentationUnfogged();
            }
        }

        if (player.equals(targetPlayer)) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    player.getRepresentation() + ", you cannot cancel your own action card _" + acName + "_.");
            return;
        }
        if (SabotageService.isShameixBaneCancellationBlocked(player, targetPlayer)) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    player.getRepresentation() + ", you cannot cancel " + targetPlayer.getRepresentationNoPing()
                            + "'s action card due to _Shameix's Bane_.");
            return;
        }

        if (("ac".equalsIgnoreCase(type) || "netrunners".equalsIgnoreCase(type))
                && SabotageService.wasWindowCanceled(game, event.getMessageId())) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    player.getRepresentation() + ", _" + acName
                            + "_ has already been canceled. Your _Sabotage_ was not played.");
            return;
        }

        String message = game.getPing() + ", the action card _" + acName + "_ played by " + target
                + " has been canceled by " + player.getRepresentationUnfogged() + " with ";
        GameMessageManager.remove(game.getName(), event.getMessageId());
        boolean sendReact = true;
        if ("empy".equalsIgnoreCase(type)) {
            message +=
                    "a Watcher (Empyrean mech)! The relevant Watcher should now be removed by the owner. Note that the bot offers buttons to remove any mech, but the owner should remove one that was next to the player who played the action card.";
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    "Remove the Watcher",
                    ButtonHelperModifyUnits.getRemoveThisTypeOfUnitButton(player, game, "mech", true));
            ButtonHelper.deleteMessage(event);
        } else if ("tf".equalsIgnoreCase(type)) {
            message += " three Triune fighters! The relevant fighters should now be removed by the owner.";
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    "Remove the Fighters",
                    ButtonHelperModifyUnits.getRemoveThisTypeOfUnitButton(player, game, "ff", true));

        } else if ("xxcha".equalsIgnoreCase(type)) {
            message += "_Instinct Training_! A command token was removed from strategy pool.";
            if (player.hasTech(AliasHandler.resolveTech("Instinct Training"))) {
                if (game.isTwilightsFallMode()) {
                    message += " (the Twilight's Fall version of _Instinct Training_ does not exhaust).";
                } else {
                    message += " The technology is now exhausted.";
                    player.exhaustTech(AliasHandler.resolveTech("Instinct Training"));
                }
                if (player.getStrategicCC() > 0) {
                    player.setStrategicCC(player.getStrategicCC() - 1);
                    ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event);
                }
                ButtonHelper.deleteMessage(event);
            } else {
                sendReact = false;
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        "You clicked the _Instinct Training_ button but you do not have the "
                                + (game.isTwilightsFallMode() ? "ability" : "technology") + ".");
            }
        } else if ("ac".equalsIgnoreCase(type)) {
            message += "a _Sabotage_!";
            boolean hasSabo = false;
            String saboID = "3";
            for (String ac : player.getActionCards().keySet()) {
                if (ac.contains("sabo") || ac.contains("shatter")) {
                    hasSabo = true;
                    saboID = "" + player.getActionCards().get(ac);
                    break;
                }
            }
            if (player.hasPlanet("garbozia")) {
                for (String ac : ActionCardHelper.getGarboziaActionCards(player.getGame())
                        .keySet()) {
                    if (ac.contains("sabo") || ac.contains("shatter")) {
                        hasSabo = true;
                        saboID = ""
                                + ActionCardHelper.getGarboziaActionCards(player.getGame())
                                        .get(ac);
                        break;
                    }
                }
            }
            if (hasSabo) {
                ActionCardHelper.playAC(event, game, player, saboID, game.getActionsChannel());
                SabotageService.rememberCanceledWindow(game, event.getMessageId());
                ActionCardTargets.record(game, "Sabotage", player, targetPlayer);
            } else {
                message = "Tried to play a _Sabotage_ but found none in hand.";
                sendReact = false;
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        player.getRepresentation()
                                + ", you clicked the _Sabotage_ action card button but did not have one in hand.");
            }
        } else if ("netrunners".equalsIgnoreCase(type)) {
            if (targetPlayer == null
                    || !BeansMonumentHandler.resolveNetrunnersMonumentCancellation(game, player, targetPlayer)) {
                sendReact = false;
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        player.getRepresentationNoPing() + ", _Ghost Protocol_ can no longer cancel that action card.");
            } else {
                message += "_Ghost Protocol_! The relevant control token was returned from the Hacker Man pool.";
                ButtonHelper.deleteMessage(event);
            }
        }

        if (sendReact) {
            recordCanceled(game, player, targetPlayer, acName, type);
            if (targetPlayer != null) {
                ActionCardPingButtonHandler.forgetPingedPlanet(game, targetPlayer);
            }
            if (game.getGameStats().markLatestPlayCanceled(acName)) {
                SabotageService.undoEffectsOfCanceledCard(game, targetPlayer, acName);
                if (acName.contains("Rider") || acName.contains("Sanction")) {
                    AgendaRiderHelper.reverseRider("reverse_" + acName, game, player, targetPlayer);
                }
                if ("Veto".equals(acName) && targetPlayer != null) {
                    AgendaWhensAftersHelper.resumeWhenQueueAfterCanceledVeto(event, game, targetPlayer);
                }
            }
            if ("Relitigate".equals(acName) && targetPlayer != null) {
                RelitigateLLButtonHandler.onRelitigateSabotaged(game, targetPlayer);
            }
            EscapeClauseActionCardHandler.resolveSabotagedEscapeClause(event, game, targetPlayer, acName);
            if (game.isFowMode()) {
                MessageHelper.sendMessageToChannel(
                        game.getActionsChannel(),
                        game.getPing() + ", the action card _" + acName + "_ has been canceled.");
            } else {
                MessageHelper.sendMessageToChannel(game.getActionsChannel(), message);
            }
        }
    }
}
