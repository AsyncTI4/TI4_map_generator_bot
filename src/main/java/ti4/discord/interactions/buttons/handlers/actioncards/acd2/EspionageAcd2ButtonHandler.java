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
import ti4.helpers.FoWHelper;
import ti4.helpers.PromissoryNoteHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.CardEmojis;
import ti4.service.info.KnownCardsService;
import ti4.service.info.KnownCardsService.KnownCardType;

@UtilityClass
class EspionageAcd2ButtonHandler {

    @ButtonHandler("resolveEspionage")
    public static void resolveEspionage(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Player target : game.getRealPlayers()) {
            if (target == player || target.getActionCards().isEmpty()) {
                continue;
            }
            buttons.add(FoWHelper.fogSafeTargetButton(
                    player.factionButtonChecker() + "espionageTarget_" + target.getFaction(), "gray", target));
        }

        ButtonHelper.deleteMessage(event);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.espionageAcd2.noTargets")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            return;
        }

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.espionageAcd2.chooseTarget")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("espionageTarget_")
    public static void resolveEspionageTarget(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player target = game.getPlayerFromColorOrFaction(buttonID.replace("espionageTarget_", ""));
        if (target == null || target == player) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "espionage")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (target.getActionCards().isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.espionageAcd2.targetHasNoCards")
                            .withFaction(target, PlayerForm.FACTION_EMOJI_OR_COLOR)
                            .build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        // The target decides whether to allow the look BEFORE any cards are revealed.
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                target.factionButtonChecker() + "espionageAllow_" + player.getFaction(),
                Msg.of("ac.espionageAcd2.reveal.button"),
                game,
                CardEmojis.getACEmoji(target)));
        if (hasSendablePromissoryNote(target)) {
            buttons.add(Buttons.red(
                    target.factionButtonChecker() + "espionageSendPN_" + player.getFaction(),
                    Msg.of("ac.espionageAcd2.sendPromissoryNote.button"),
                    game,
                    CardEmojis.PN));
        }

        MessageHelper.sendMessageToChannelWithButtons(
                target.getCardsInfoThread(),
                Msg.of("ac.espionageAcd2.request")
                        .withPlayer(target, PlayerForm.UNFOGGED)
                        .with(
                                "initiator",
                                FoWHelper.factionEmojiOrAnon(
                                        game,
                                        player,
                                        Msg.of(Arg.FOG_ANOTHER_PLAYER).build(game)))
                        .build(game),
                buttons);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.espionageAcd2.requestSent")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("target", Arg.player(target, PlayerForm.FACTION_EMOJI_OR_COLOR))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("espionageAllow_")
    public static void resolveEspionageAllow(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        // player == the target who is allowing the look; initiator is encoded in the buttonID.
        Player target = player;
        Player initiator = game.getPlayerFromColorOrFaction(buttonID.replace("espionageAllow_", ""));
        if (initiator == null || initiator == target) {
            MessageHelper.sendMessageToChannel(
                    target.getCardsInfoThread(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "espionage")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (target.getActionCards().isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    initiator.getCorrectChannel(),
                    Msg.of("ac.espionageAcd2.targetHasNoCards")
                            .withFaction(target, PlayerForm.FACTION_EMOJI_OR_COLOR)
                            .build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        ActionCardHelper.showAll(target, initiator, game);
        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : target.getActionCards().entrySet()) {
            buttons.add(Buttons.green(
                    initiator.factionButtonChecker() + "espionageChoose_" + target.getFaction() + "_"
                            + entry.getValue(),
                    Mapper.getActionCard(entry.getKey()).localizedName(Lang.of(game)),
                    CardEmojis.getACEmoji(target)));
        }

        MessageHelper.sendMessageToChannelWithButtons(
                initiator.getCardsInfoThread(),
                Msg.of("ac.espionageAcd2.chooseCard")
                        .withPlayer(initiator, PlayerForm.UNFOGGED)
                        .with("target", target.getColorIfCanSeeStats(initiator))
                        .build(game),
                buttons);
        MessageHelper.sendMessageToChannel(
                initiator.getCorrectChannel(),
                Msg.of("ac.espionageAcd2.choicesSent")
                        .withPlayer(initiator, PlayerForm.UNFOGGED)
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("espionageChoose_")
    public static void resolveEspionageChoose(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        // player == the initiator who is taking a card.
        Player initiator = player;
        String payload = buttonID.replace("espionageChoose_", "");
        int separator = payload.lastIndexOf('_');
        if (separator < 0) {
            MessageHelper.sendMessageToChannel(
                    initiator.getCardsInfoThread(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "espionage")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        Player target = game.getPlayerFromColorOrFaction(payload.substring(0, separator));
        Integer acIndex = parseInt(payload.substring(separator + 1));
        String actionCardId = getActionCardIdByIndex(target, acIndex);
        if (target == null || acIndex == null || actionCardId == null) {
            MessageHelper.sendMessageToChannel(
                    initiator.getCardsInfoThread(),
                    Msg.of("ac.effect.actionGone").with("card", Arg.model(ModelType.ACTION_CARD, "espionage")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        target.removeActionCard(acIndex);
        initiator.setActionCard(actionCardId);
        KnownCardsService.recordCardPassed(
                target, initiator, KnownCardType.ACTION_CARD, KnownCardsService.actionCardName(actionCardId));
        ActionCardHelper.sendActionCardInfo(game, target);
        ActionCardHelper.sendActionCardInfo(game, initiator);
        ButtonHelper.checkACLimit(game, initiator);

        MessageHelper.sendMessageToChannel(
                initiator.getCardsInfoThread(),
                Msg.of("ac.espionageAcd2.took")
                        .withPlayer(initiator)
                        .with("card", Arg.model(ModelType.ACTION_CARD, actionCardId))
                        .build(game));
        MessageHelper.sendMessageToChannel(
                target.getCardsInfoThread(),
                Msg.of("ac.espionageAcd2.lost")
                        .withPlayer(target)
                        .with("card", Arg.model(ModelType.ACTION_CARD, actionCardId))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("espionageSendPN_")
    public static void resolveEspionageSendPromissoryNote(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        // player == the target refusing the look; receiver == the initiator.
        Player receiver = game.getPlayerFromColorOrFaction(buttonID.replace("espionageSendPN_", ""));
        if (receiver == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "espionage")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (!hasSendablePromissoryNote(player)) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("ac.espionageAcd2.noPromissoryNotes")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        PromissoryNoteHelper.sendRandom(event, game, player, receiver);
        ButtonHelper.deleteMessage(event);
    }

    private static String getActionCardIdByIndex(Player player, Integer acIndex) {
        if (player == null || acIndex == null) {
            return null;
        }
        for (Map.Entry<String, Integer> entry : player.getActionCards().entrySet()) {
            if (entry.getValue().equals(acIndex)) {
                return entry.getKey();
            }
        }
        return null;
    }

    private static boolean hasSendablePromissoryNote(Player player) {
        if (player == null) {
            return false;
        }
        return player.getPromissoryNotes().keySet().stream()
                .anyMatch(pn -> !player.getPromissoryNotesInPlayArea().contains(pn));
    }

    private static Integer parseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
