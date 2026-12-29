package ti4.discord.interactions.buttons.handlers.actioncards;

import java.util.HashMap;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.EscapeClauseActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.RelitigateLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.DunlainRavagerHandler;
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
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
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
        String message =
                game.isFowMode() ? Msg.of("ac.sabotage.noSabotageReaction").build(Lang.of(game)) : null;
        ReactionService.addReaction(event, game, player, message);
    }

    @ButtonHandler("increaseTGonSC_")
    public static void increaseTGonSC(ButtonInteractionEvent event, String buttonID, Game game) {
        String sc = buttonID.replace("increaseTGonSC_", "");
        int scNum = Integer.parseInt(sc);
        int newTradeGoodCount = game.addTradeGoodsToStrategyCard(scNum, 1);
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("ac.manipulateInvestments.added")
                        .with("strategyCard", Arg.raw(Helper.getSCName(scNum, game)))
                        .with("count", Arg.count(newTradeGoodCount)),
                game);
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
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    player,
                    Msg.of("ac.sabotage.cannotCancelOwn")
                            .withPlayer(player, PlayerForm.REPRESENTATION)
                            .with("card", Arg.raw(acName)));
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
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    player,
                    Msg.of("ac.sabotage.alreadyCanceled")
                            .withPlayer(player, PlayerForm.REPRESENTATION)
                            .with("card", Arg.raw(acName)));
            return;
        }

        String gamePing = game.getPing();
        String message = gamePing + ", the action card _" + acName + "_ played by " + target + " has been canceled by "
                + player.getRepresentationUnfogged() + " with ";
        Msg canceled = Msg.of("ac.sabotage.canceled")
                .with("gamePing", Arg.raw(gamePing))
                .with("card", Arg.raw(acName))
                .with("targetKnown", Arg.yesNo(targetPlayer != null))
                .with("target", Arg.raw(target))
                .with("player", Arg.player(player, PlayerForm.UNFOGGED))
                .with("exhaust", "none")
                .with("method", "none");
        GameMessageManager.remove(game.getName(), event.getMessageId());
        boolean sendReact = true;
        if ("empy".equalsIgnoreCase(type)) {
            canceled = canceled.with("method", "watcher");
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Msg.of("ac.sabotage.removeWatcher"),
                    Lang.of(player),
                    ButtonHelperModifyUnits.getRemoveThisTypeOfUnitButton(player, game, "mech", true));
            ButtonHelper.deleteMessage(event);
        } else if ("tf".equalsIgnoreCase(type)) {
            canceled = canceled.with("method", "triune");
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Msg.of("ac.sabotage.removeFighters"),
                    Lang.of(player),
                    ButtonHelperModifyUnits.getRemoveThisTypeOfUnitButton(player, game, "ff", true));

        } else if ("xxcha".equalsIgnoreCase(type)) {
            canceled = canceled.with("method", "instinctTraining");
            if (player.hasTech(AliasHandler.resolveTech("Instinct Training"))) {
                if (game.isTwilightsFallMode()) {
                    canceled = canceled.with("exhaust", "twilight");
                } else {
                    canceled = canceled.with("exhaust", "yes");
                    player.exhaustTech(AliasHandler.resolveTech("Instinct Training"));
                }
                if (player.getStrategicCC() > 0) {
                    player.setStrategicCC(player.getStrategicCC() - 1);
                    ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event);
                }
                ButtonHelper.deleteMessage(event);
            } else {
                sendReact = false;
                MessageHelper.sendMessageToPlayerCardsInfoThread(
                        player,
                        Msg.of("ac.sabotage.noInstinctTraining")
                                .with("twilight", Arg.yesNo(game.isTwilightsFallMode())));
            }
        } else if ("ac".equalsIgnoreCase(type)) {
            canceled = canceled.with("method", "sabotage");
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
                sendReact = false;
                MessageHelper.sendMessageToPlayerCardsInfoThread(
                        player, Msg.of("ac.sabotage.noneInHand").withPlayer(player, PlayerForm.REPRESENTATION));
            }
        } else if (type.startsWith(DunlainRavagerHandler.CANCEL_METHOD)) {
            if (!DunlainRavagerHandler.payCost(game, player, targetPlayer, event, type)) {
                MessageHelper.sendEphemeralMessageToEventChannel(event, "That Dunlain Ravager is no longer available.");
                return;
            }
            message += "a Dunlain Ravager.";
            canceled = null;
            ButtonHelper.deleteMessage(event);
        } else if ("netrunners".equalsIgnoreCase(type)) {
            if (targetPlayer == null
                    || !BeansMonumentHandler.resolveNetrunnersMonumentCancellation(game, player, targetPlayer)) {
                sendReact = false;
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        player.getRepresentationNoPing() + ", _Ghost Protocol_ can no longer cancel that action card.");
            } else {
                message += "_Ghost Protocol_! The relevant control token was returned from the Hacker Man pool.";
                canceled = null;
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
                AgendaRiderHelper.reverseCanceledCard(game, player, targetPlayer, acName);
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
                        Msg.of("ac.sabotage.canceledFog")
                                .with("gamePing", Arg.raw(gamePing))
                                .with("card", Arg.raw(acName)),
                        game);
            } else if (canceled == null) {
                MessageHelper.sendMessageToChannel(game.getActionsChannel(), message);
            } else {
                MessageHelper.sendMessageToChannel(game.getActionsChannel(), canceled, game);
            }
        }
    }
}
