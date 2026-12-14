package ti4.discord.interactions.buttons.handlers.actioncards;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinTechHandler;
import ti4.discord.interactions.buttons.ids.ActionCardButtonRefs;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ActionCardTargets;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.helpers.HydromorphicHelper;
import ti4.helpers.thundersedge.TeHelperActionCards;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.button.ReactionService;
import ti4.service.info.KnownCardsService;
import ti4.service.info.KnownCardsService.KnownCardType;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.agent.modules.homebrew.CymiaeAgent;
import ti4.service.leader.agent.modules.homebrew.wftv.ArvaxiAgent;
import ti4.service.turn.StartTurnService;
import ti4.service.turn.TurnMessages;

@UtilityClass
class ActionCardHandButtonHandler {

    @ButtonHandler("getACFrom_")
    static void getACFrom(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        boolean lieInWait = buttonID.endsWith(TeHelperActionCards.LIE_IN_WAIT_SUFFIX);
        String faction =
                StringUtils.removeEnd(buttonID.replace("getACFrom_", ""), TeHelperActionCards.LIE_IN_WAIT_SUFFIX);
        Player victim = game.getPlayerFromColorOrFaction(faction);
        if (victim == null || XinTechHandler.hasAstromanticCloakSteel(victim)) {
            Msg cannotTake = withPlayer(Msg.of("ac.steal.cannotForciblyTake"), player, PlayerForm.REPRESENTATION)
                    .with("known", victim == null ? "no" : "yes")
                    .with("victim", Arg.raw(victim == null ? "" : victim.getRepresentationNoPing()));
            MessageHelper.sendMessageToCorrectChannel(player, cannotTake);
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (lieInWait) ActionCardTargets.record(game, "Lie in Wait", player, victim);
        List<Button> buttons = ButtonHelperFactionSpecific.getButtonsToTakeSomeonesAC(player, victim);
        ActionCardHelper.showAll(victim, player, game);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                withPlayer(Msg.of("ac.steal.chooseCard"), player, PlayerForm.UNFOGGED),
                Lang.of(player),
                game,
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(value = "checkCombatACs", save = false)
    static void checkCombatACs(ButtonInteractionEvent event, Player player) {
        SupportedLanguage lang = Lang.of(event, player.getGame());
        String secretScoreMsg = text(Msg.of("ac.hand.chooseCardToPlay"), lang, player.getGame());
        List<Button> acButtons = ActionCardHelper.getCombatActionCardButtons(player);
        if (!acButtons.isEmpty()) {
            MessageHelper.sendMessageToEventChannelWithEphemeralButtons(event, secretScoreMsg, acButtons);
        } else {
            MessageHelper.sendEphemeralMessageToEventChannel(event, Msg.of("ac.hand.noCombatCards"), player.getGame());
        }
    }

    // Used by ForceGiveActionCardService (Arvaxi commander, etc.)
    @ButtonHandler("forceGiveAC_")
    static void forceGiveAC(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String stripped = buttonID.replace("forceGiveAC_", "");
        int acIndex = Integer.parseInt(stripped.split("_")[0]);
        String receiverFaction = stripped.split("_")[1];
        Player receiver = game.getPlayerFromColorOrFaction(receiverFaction);
        if (XinTechHandler.hasAstromanticCloakSteel(player)) {
            MessageHelper.sendMessageToChannel(
                    receiver == null ? event.getMessageChannel() : receiver.getCorrectChannel(),
                    (game.isFowMode() ? Msg.of("ac.steal.hiddenProtection") : Msg.of("ac.steal.steelProtection"))
                            .with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING)),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (receiver == null || !player.getActionCards().containsValue(acIndex)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), Msg.of("ac.give.couldNotResolve"), Lang.forCorrectChannel(player), game);
            return;
        }
        String acID = null;
        for (var entry : player.getActionCards().entrySet()) {
            if (entry.getValue().equals(acIndex)) acID = entry.getKey();
        }
        player.removeActionCard(acIndex);
        receiver.setActionCard(acID);
        KnownCardsService.recordCardPassed(
                player, receiver, KnownCardType.ACTION_CARD, KnownCardsService.actionCardName(acID));
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(),
                withPlayer(Msg.of("ac.give.gave"), player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("receiver", Arg.player(receiver, PlayerForm.REPRESENTATION_NO_PING)),
                game);
        ActionCardHelper.sendActionCardInfo(game, player);
        ActionCardHelper.sendActionCardInfo(game, receiver);
        ButtonHelper.checkACLimit(game, receiver);
        ButtonHelper.deleteMessage(event);
    }

    // TODO: bake this into /ac discard
    @ButtonHandler("ac_discard_from_hand_")
    static void acDiscardFromHand(
            ButtonInteractionEvent event, String buttonID, Game game, Player player, MessageChannel actionsChannel) {
        String acIndex = buttonID.replace("ac_discard_from_hand_", "");
        boolean stalling = false;
        boolean drawReplacement = false;
        boolean retainButtons = false;
        boolean arvaxiCommander = false;
        boolean drawHydromorphic = false;
        if (acIndex.contains("stall")) {
            acIndex = acIndex.replace("stall", "");
            stalling = true;
        }
        if (acIndex.endsWith("redraw")) {
            acIndex = acIndex.replace("redraw", "");
            drawReplacement = true;
        }
        if (acIndex.endsWith("retain")) {
            acIndex = acIndex.replace("retain", "");
            retainButtons = true;
        }
        if (acIndex.endsWith("arvaxicommander")) {
            acIndex = acIndex.replace("arvaxicommander", "");
            arvaxiCommander = true;
        }
        if (acIndex.endsWith("hydromorphic")) {
            acIndex = acIndex.replace("hydromorphic", "");
            drawHydromorphic = true;
        }
        if (drawHydromorphic && !player.hasTech("thmorphag")) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("ac.effect.relays"), Lang.of(game), game));
            return;
        }

        MessageChannel channel = game.getMainGameChannel() != null ? game.getMainGameChannel() : actionsChannel;

        if (channel == null) {
            event.getChannel()
                    .sendMessage(Texts.getBean().render(Msg.of("ac.effect.noChannel"), Lang.of(game), game))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }

        try {
            String acID = null;
            for (Map.Entry<String, Integer> so : player.getActionCards().entrySet()) {
                if (so.getValue().equals(Integer.parseInt(acIndex))) {
                    acID = so.getKey();
                }
            }

            boolean removed = game.discardActionCard(player.getUserID(), Integer.parseInt(acIndex));
            if (!removed) {
                MessageHelper.sendMessageToChannel(
                        event.getChannel(), Msg.of("ac.errors.noSuchIdRetry"), Lang.forCorrectChannel(player), game);
                return;
            }
            Msg discarded = withPlayer(Msg.of("ac.discard.discarded"), player, PlayerForm.REPRESENTATION)
                    .with("card", Arg.raw(Mapper.getActionCard(acID).getName()))
                    .with("representation", Arg.raw(Mapper.getActionCard(acID).getRepresentation(game)));
            MessageChannel channel2 = game.isFowMode() ? player.getPrivateChannel() : game.getMainGameChannel();
            MessageHelper.sendMessageToChannel(channel2, discarded, Lang.forCorrectChannel(player), game);
            ActionCardHelper.sendActionCardInfo(game, player);
            if (arvaxiCommander) {
                CommanderUnlockCheckService.checkPlayer(player, "arvaxi");
            }
            if (stalling) {
                if (player.hasUnit("yssaril_mech")
                        && !ButtonHelper.isLawInPlay(game, "articles_war")
                        && ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "mech", true) < 4) {
                    SupportedLanguage lang = Lang.forCorrectChannel(player);
                    List<Button> buttons = new ArrayList<>(
                            Helper.getPlanetPlaceUnitButtons(player, game, "mech", "placeOneNDone_skipbuild"));
                    buttons.add(Buttons.red("deleteButtons", Msg.of("ac.discard.yssarilMech.decline.button"), lang));
                    MessageHelper.sendMessageToChannelWithButtons(
                            channel2, Msg.of("ac.discard.yssarilMech.prompt"), lang, game, buttons);
                }
                List<Button> systemButtons = StartTurnService.getStartOfTurnButtons(player, game, true, event);
                TurnMessages.sendEndTurnPrompt(
                        channel2, player, TurnMessages.endTurnPromptAnotherAction(), systemButtons);
            }
            if (drawReplacement) {
                ActionCardHelper.drawActionCards(player, 1);
            }
            if (drawHydromorphic) {
                HydromorphicHelper.draw(game, player, 1);
                ActionCardHelper.drawActionCards(player, 1);
                List<Button> systemButtons = StartTurnService.getStartOfTurnButtons(player, game, true, event);
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, Texts.getBean().render(Msg.of("ac.effect.next"), Lang.of(game), game), systemButtons);
            }
            ButtonHelper.checkACLimit(game, player);
            if (!retainButtons) {
                ButtonHelper.deleteMessage(event);
            } else {
                ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event, false);
            }
            if (player.hasUnexhaustedLeader("cymiaeagent")) {
                List<Button> buttons2 = new ArrayList<>();
                buttons2.add(CymiaeAgent.button(player));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged()
                                + " you may use "
                                + (player.hasUnexhaustedLeader("yssarilagent") ? "Clever Clever " : "")
                                + "Skhot Unit X-12, the Cymiae"
                                + (player.hasUnexhaustedLeader("yssarilagent") ? "/Yssaril" : "")
                                + " agent, to make yourself draw 1 action card.",
                        buttons2);
            }
            ActionCardHelper.serveReverseEngineerButtons(game, player, List.of(acID));
            ArvaxiAgent.postAgentOfferButtons(game, player, acID);
            if (player.hasAbility("scrap_metal")) {
                String message2 =
                        player.getRepresentationUnfogged() + ", please **Scrap Metal** by using these buttons.";
                List<Button> buttons = ButtonHelperFactionSpecific.gainOrConvertCommButtons(player, false);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message2, buttons);
            }
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(event, player), "Something went wrong discarding", e);
        }
    }

    // TODO: bake this into /ac play
    @ButtonHandler(Constants.AC_PLAY_FROM_HAND)
    static void acPlayFromHand(ButtonInteractionEvent event, String buttonID, Game game, Player player) {
        if (player.hasAbility("hydromorphic")) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "You cannot use Action Card effects while you have Hydromorphic.");
            return;
        }
        String acID = buttonID.replace(Constants.AC_PLAY_FROM_HAND, "");
        MessageChannel channel = game.getMainGameChannel();
        if (ActionCardHelper.isSabotageOrShatter(acID)) {
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    player, withPlayer(Msg.of("ac.sabotage.useActionsChannel"), player, PlayerForm.REPRESENTATION));
            return;
        }

        if (acID.contains("reverse_")) {
            String actionCardReference = acID.split("_", 3)[2];
            String actionCardTitle = ActionCardButtonRefs.cardName(actionCardReference);
            acID = acID.split("_")[0];
            Button button = Buttons.green(
                    "resolveReverse_" + actionCardReference,
                    Msg.of("ac.reverseEngineer.pickUp.button").with("card", Arg.raw(actionCardTitle)),
                    Lang.forCorrectChannel(player));
            sendResolveAfterSabos(player, game, "Reverse Engineer", button);
        }
        if (acID.contains("twinning_")) {
            String actionCardReference = acID.split("_", 3)[2];
            String actionCardTitle = ActionCardButtonRefs.cardName(actionCardReference);
            acID = acID.split("_")[0];
            Button button = Buttons.green(
                    "resolveTwin_" + actionCardReference,
                    Msg.of("ac.twinning.playImmediately.button").with("card", Arg.raw(actionCardTitle)),
                    Lang.forCorrectChannel(player));
            sendResolveAfterSabos(player, game, "Twinning", button);
        }
        if (acID.contains("counterstroke_")) {
            String tilePos = acID.split("_")[2];
            acID = acID.split("_")[0];
            Button button = Buttons.green(
                    "resolveCounterStroke_" + tilePos,
                    Msg.of("ac.counterstroke.button").with("position", Arg.raw(tilePos)),
                    Lang.forCorrectChannel(player));
            sendResolveAfterSabos(player, game, "Counterstroke", button);
        }
        if (acID.contains("riposte_")) {
            String tilePos = acID.split("_")[2];
            acID = acID.split("_")[0];
            Button button = Buttons.green("resolveRiposte_" + tilePos, "Riposte in " + tilePos);
            MessageHelper.sendMessageToChannelWithButton(
                    player.getCorrectChannel(),
                    player.getRepresentation() + ", after checking for Sabos, use the button to resolve _Riposte_.",
                    button);
        }
        if (acID.contains("incubate_")) {
            String tilePos = acID.split("_")[2];
            acID = acID.split("_")[0];
            Button button = Buttons.green("resolveIncubate_" + tilePos, "Incubate in " + tilePos);
            MessageHelper.sendMessageToChannelWithButton(
                    player.getCorrectChannel(),
                    player.getRepresentation() + ", after checking for Sabos, use the button to resolve _Incubate_.",
                    button);
        }
        if (channel == null) {
            event.getChannel()
                    .sendMessage("Could not find channel to play card. Please ping Bothelper.")
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }

        try {
            String error = ActionCardHelper.playAC(event, game, player, acID, channel);
            if (error != null) {
                event.getChannel().sendMessage(error).queue(Consumers.nop(), BotLogger::catchRestError);
            }
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(event, player), "Could not parse AC ID: " + acID, e);
            event.getChannel()
                    .asThreadChannel()
                    .sendMessage("Could not parse action card ID: `" + acID + "`. Please play manually.")
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("getDiscardButtonsACs")
    static void getDiscardButtonsACs(Player player) {
        Msg msg = withPlayer(Msg.of("ac.discard.usePrompt"), player, PlayerForm.UNFOGGED);
        List<Button> buttons = ActionCardHelper.getDiscardActionCardButtons(player, false);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), msg, Lang.of(player), player.getGame(), buttons);
    }

    @ButtonHandler("draw_1_ACDelete")
    static void draw1ACDelete(ButtonInteractionEvent event, Player player, Game game) {
        draw1Ac(event, player, game);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("draw_1_AC")
    static void draw1AC(ButtonInteractionEvent event, Player player, Game game) {
        draw1Ac(event, player, game);
    }

    private static void draw1Ac(ButtonInteractionEvent event, Player player, Game game) {
        ActionCardHelper.drawActionCards(player, 1);
    }

    @ButtonHandler("draw2 AC")
    static void draw2AC(ButtonInteractionEvent event, Player player, Game game) {
        String message = player.hasAbility("autonetic_memory")
                ? player.getFactionEmoji() + " triggered **Autonetic Memory** option."
                : text(
                        Msg.of("ac.draw.drewTwo").with("scheming", player.hasAbility("scheming") ? "yes" : "no"),
                        Lang.of(game),
                        game);
        ReactionService.addReaction(event, game, player, message);
        ActionCardHelper.drawActionCardsSilent(player, 2);

        if (!game.isTwilightsFallMode()) {
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        }
    }

    private static void sendResolveAfterSabos(Player player, Game game, String cardName, Button button) {
        String message = text(
                withPlayer(Msg.of("ac.play.resolveAfterSabos"), player, PlayerForm.REPRESENTATION)
                        .with("card", Arg.raw(cardName)),
                Lang.forCorrectChannel(player),
                game);
        MessageHelper.sendMessageToChannelWithButton(player.getCorrectChannel(), message, button);
    }

    private static Msg withPlayer(Msg msg, Player player, PlayerForm form) {
        return msg.with("player", Arg.player(player, form));
    }

    private static String text(Msg msg, SupportedLanguage lang, Game game) {
        return Texts.getBean().render(msg, lang, game);
    }

    @ButtonHandler("drawActionCards_")
    static void drawActionCards(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        try {
            int count = Integer.parseInt(buttonID.replace("drawActionCards_", ""));
            ActionCardHelper.drawActionCards(player, count);
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        } catch (Exception ignored) {
        }
    }
}
