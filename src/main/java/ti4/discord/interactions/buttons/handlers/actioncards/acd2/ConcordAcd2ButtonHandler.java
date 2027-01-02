package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperHeroes;
import ti4.helpers.FoWHelper;
import ti4.helpers.HandCards;
import ti4.helpers.PromissoryNoteHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.ActionCardModel;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.model.SecretObjectiveModel;
import ti4.service.emoji.CardEmojis;
import ti4.service.info.KnownCardsService;
import ti4.service.info.KnownCardsService.KnownCardType;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.service.transaction.CardSendTracker;
import ti4.service.transaction.HubrisAllianceRule;

@UtilityClass
class ConcordAcd2ButtonHandler {

    private static final CardSendTracker TRACKER =
            new CardSendTracker("concordPendingSenders_", Msg.of("homebrew.concord.status"), Msg.EMPTY);
    private static final String SEND_PN_PREFIX = "concordSendPN_";
    private static final String GIVE_PREFIX = "concordGive_";
    private static final String ACTION_CARD = "ac";
    private static final String PROMISSORY_NOTE = "pn";
    private static final String SECRET_OBJECTIVE = "so";

    @ButtonHandler("resolveConcord")
    public static void resolveConcord(Player player, Game game, ButtonInteractionEvent event) {
        List<Player> playersOwingPromissoryNotes = ButtonHelper.sendForcedPNSendButtonsToOtherPlayers(
                game,
                player,
                Msg.of("ac.concordAcd2.sendPromissoryNote")
                        .with(
                                "target",
                                FoWHelper.factionEmojiOrAnon(
                                        game,
                                        player,
                                        Msg.of(Arg.FOG_ANOTHER_PLAYER).build(game)))
                        .build(game),
                SEND_PN_PREFIX + player.getFaction() + "_");
        ButtonHelper.deleteMessage(event);

        if (playersOwingPromissoryNotes.isEmpty()) {
            sendAllGiveButtons(game, player);
            return;
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.concordAcd2.resolving").withPlayer(player).build(game));
        TRACKER.start(game, player, playersOwingPromissoryNotes);
    }

    @ButtonHandler(SEND_PN_PREFIX)
    public static void concordSendPromissoryNote(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String payload = buttonID.replace(SEND_PN_PREFIX, "");
        int separator = payload.indexOf('_');
        Player concordPlayer = game.getPlayerFromColorOrFaction(payload.substring(0, Math.max(separator, 0)));
        String receiverAndNote = payload.substring(separator + 1);
        if (concordPlayer == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "concord")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        boolean noteSent = ButtonHelperHeroes.sendChosenPromissoryNote(player, game, receiverAndNote, event);
        if (noteSent && TRACKER.sent(game, concordPlayer, player)) {
            sendAllGiveButtons(game, concordPlayer);
        }
    }

    private static void sendAllGiveButtons(Game game, Player concordPlayer) {
        MessageHelper.sendMessageToChannel(
                concordPlayer.getCorrectChannel(),
                Msg.of("ac.concordAcd2.allReceived").withPlayer(concordPlayer).build(game));
        for (Player receiver : game.getRealPlayers()) {
            if (receiver != concordPlayer) {
                sendGiveButtons(game, concordPlayer, receiver);
            }
        }
    }

    private static void sendGiveButtons(Game game, Player giver, Player receiver) {
        List<Button> buttons = getGiveButtons(game, giver, receiver);
        String receiverName = receiver.getColorIfCanSeeStats(giver);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    giver.getCardsInfoThread(),
                    Msg.of("ac.concordAcd2.nothingToGive")
                            .withPlayer(giver, PlayerForm.UNFOGGED)
                            .with("target", receiverName)
                            .build(game));
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                giver.getCardsInfoThread(),
                Msg.of("ac.concordAcd2.chooseCard")
                        .withPlayer(giver, PlayerForm.UNFOGGED)
                        .with("target", receiverName)
                        .build(game),
                buttons);
    }

    private static List<Button> getGiveButtons(Game game, Player giver, Player receiver) {
        String idPrefix = giver.factionButtonChecker() + GIVE_PREFIX + receiver.getFaction() + "_";
        List<Button> buttons = new ArrayList<>();

        for (Map.Entry<String, Integer> actionCard : giver.getActionCards().entrySet()) {
            ActionCardModel model = Mapper.getActionCard(actionCard.getKey());
            if (model != null) {
                buttons.add(Buttons.green(
                        idPrefix + ACTION_CARD + "_" + actionCard.getValue(),
                        model.localizedName(Lang.of(game)),
                        CardEmojis.getACEmoji(giver)));
            }
        }

        for (Map.Entry<String, Integer> promissoryNote :
                giver.getPromissoryNotes().entrySet()) {
            Button button = getPromissoryNoteButton(game, giver, receiver, idPrefix, promissoryNote);
            if (button != null) {
                buttons.add(button);
            }
        }

        for (Map.Entry<String, Integer> secret : giver.getSecretsUnscored().entrySet()) {
            SecretObjectiveModel model = Mapper.getSecretObjective(secret.getKey());
            if (model != null) {
                buttons.add(Buttons.gray(
                        idPrefix + SECRET_OBJECTIVE + "_" + secret.getValue(),
                        model.localizedName(Lang.of(game)),
                        CardEmojis.SecretObjective));
            }
        }
        return buttons;
    }

    private static Button getPromissoryNoteButton(
            Game game, Player giver, Player receiver, String idPrefix, Map.Entry<String, Integer> promissoryNote) {
        String pnId = promissoryNote.getKey();
        PromissoryNoteModel model = Mapper.getPromissoryNote(pnId);
        Player owner = game.getPNOwner(pnId);
        if (model == null || owner == null || HubrisAllianceRule.hidesFromSender(game, receiver, pnId)) {
            return null;
        }

        Msg label = Msg.of("ac.concordAcd2.promissoryNote.button")
                .with("name", model.localizedName(Lang.of(game)))
                .with(
                        "inPlayArea",
                        Arg.yesNo(giver.getPromissoryNotesInPlayArea().contains(pnId)));
        String buttonId = idPrefix + PROMISSORY_NOTE + "_" + promissoryNote.getValue();
        if (game.isFowMode()) {
            return Buttons.blue(
                    buttonId, label.with("ownerColor", PromissoryNoteHelper.ownerColorPrefix(owner, pnId)), game);
        }
        return Buttons.blue(buttonId, label.with("ownerColor", ""), game, owner.getFactionEmoji());
    }

    @ButtonHandler(GIVE_PREFIX)
    public static void concordGive(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String payload = buttonID.replace(GIVE_PREFIX, "");
        int identifierSeparator = payload.lastIndexOf('_');
        int typeSeparator = payload.lastIndexOf('_', identifierSeparator - 1);
        if (typeSeparator < 0) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "concord")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        Player receiver = game.getPlayerFromColorOrFaction(payload.substring(0, typeSeparator));
        String cardType = payload.substring(typeSeparator + 1, identifierSeparator);
        int identifier = Integer.parseInt(payload.substring(identifierSeparator + 1));
        if (receiver == null || receiver == player) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "concord")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        switch (cardType) {
            case ACTION_CARD -> giveActionCard(game, player, receiver, identifier, event);
            case PROMISSORY_NOTE ->
                ButtonHelperHeroes.sendChosenPromissoryNote(
                        player, game, receiver.getFaction() + "_" + identifier, event);
            case SECRET_OBJECTIVE -> giveSecretObjective(game, player, receiver, identifier, event);
            default -> {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "concord")),
                        game);
                ButtonHelper.deleteMessage(event);
            }
        }
    }

    private static void giveActionCard(
            Game game, Player giver, Player receiver, int identifier, ButtonInteractionEvent event) {
        String actionCardId = HandCards.findCardId(giver.getActionCards(), identifier);
        if (actionCardId == null) {
            reportCardUnavailable(giver);
            return;
        }

        giver.removeActionCard(identifier);
        receiver.setActionCard(actionCardId);
        KnownCardsService.recordCardPassed(
                giver, receiver, KnownCardType.ACTION_CARD, KnownCardsService.actionCardName(actionCardId));
        ActionCardHelper.sendActionCardInfo(game, giver);
        ActionCardHelper.sendActionCardInfo(game, receiver);
        ButtonHelper.checkACLimit(game, receiver);

        announceGift(game, giver, receiver, "action", Arg.model(ModelType.ACTION_CARD, actionCardId));
        ButtonHelper.deleteMessage(event);
    }

    private static void giveSecretObjective(
            Game game, Player giver, Player receiver, int identifier, ButtonInteractionEvent event) {
        String secretId = HandCards.findCardId(giver.getSecretsUnscored(), identifier);
        if (secretId == null) {
            reportCardUnavailable(giver);
            return;
        }

        giver.removeSecret(identifier);
        receiver.setSecret(secretId);
        KnownCardsService.recordCardPassed(
                giver, receiver, KnownCardType.SECRET_OBJECTIVE, KnownCardsService.secretObjectiveName(secretId));
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, giver);
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, receiver);
        Game.checkSOLimit(receiver);

        announceGift(game, giver, receiver, "secret", Arg.model(ModelType.SECRET_OBJECTIVE, secretId));
        ButtonHelper.deleteMessage(event);
    }

    private static void announceGift(Game game, Player giver, Player receiver, String cardKind, Arg.Value cardName) {
        MessageHelper.sendMessageToChannel(
                giver.getCorrectChannel(),
                Msg.of("ac.concordAcd2.gave")
                        .withPlayer(giver, PlayerForm.REPRESENTATION_NO_PING)
                        .with("kind", cardKind)
                        .with("target", Arg.playerOrFog(receiver, Arg.FOG_ANOTHER_PLAYER))
                        .build(game));
        MessageHelper.sendMessageToChannel(
                giver.getCardsInfoThread(),
                Msg.of("ac.concordAcd2.youGave")
                        .withPlayer(giver, PlayerForm.UNFOGGED)
                        .with("card", cardName)
                        .with("target", receiver.getColorIfCanSeeStats(giver))
                        .build(game));
        MessageHelper.sendMessageToChannel(
                receiver.getCardsInfoThread(),
                Msg.of("ac.concordAcd2.youReceived")
                        .withPlayer(receiver, PlayerForm.UNFOGGED)
                        .with("card", cardName)
                        .with("giver", giver.getColorIfCanSeeStats(receiver))
                        .build(game));
    }

    private static void reportCardUnavailable(Player giver) {
        MessageHelper.sendMessageToChannel(giver.getCardsInfoThread(), Msg.of("ac.effect.gone"), giver.getGame());
    }
}
