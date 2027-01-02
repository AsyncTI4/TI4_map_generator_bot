package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.RandomHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.CardEmojis;

@UtilityClass
class HiddenInitiativesAcd2ButtonHandler {

    @ButtonHandler("resolveHiddenInitiatives")
    public static void resolveHiddenInitiatives(Player player, Game game, ButtonInteractionEvent event) {
        List<String> peekedSecrets = game.peekAtSecrets(2);
        if (peekedSecrets.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.hiddenInitiativesAcd2.deckEmpty")
                            .withPlayer(player)
                            .build(game));
            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }

        List<MessageEmbed> embeds = peekedSecrets.stream()
                .map(id -> Mapper.getSecretObjective(id).getRepresentationEmbed(true))
                .toList();
        List<Button> buttons = new ArrayList<>();
        for (String soId : peekedSecrets) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "resolveHiddenInitiativesStep2_" + soId,
                    Msg.of("ac.effect.take.button").with("card", Arg.model(ModelType.SECRET_OBJECTIVE, soId)),
                    game,
                    CardEmojis.SecretObjective));
        }
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "resolveHiddenInitiativesNoSwap",
                Msg.of("ac.hiddenInitiativesAcd2.noSwap.button"),
                game));

        MessageHelper.sendMessageEmbedsToCardsInfoThread(
                player,
                Msg.of("ac.hiddenInitiativesAcd2.topCards")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("count", peekedSecrets.size())
                        .build(game),
                embeds);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("ac.hiddenInitiativesAcd2.chooseCard")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("ac.hiddenInitiativesAcd2.resolving")
                        .withFaction(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                        .build(game));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("resolveHiddenInitiativesStep2_")
    public static void resolveHiddenInitiativesStep2(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String deckSOId = buttonID.replace("resolveHiddenInitiativesStep2_", "");
        Map<String, Integer> unscoredSOs = player.getSecretsUnscored();
        if (unscoredSOs.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("ac.hiddenInitiativesAcd2.nothingToReplace")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            Collections.shuffle(game.getSecretObjectives(), RandomHelper.current());
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : unscoredSOs.entrySet()) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "resolveHiddenInitiativesStep3_" + deckSOId + "_"
                            + entry.getValue(),
                    Msg.of("ac.hiddenInitiativesAcd2.replace.button")
                            .with("card", Arg.model(ModelType.SECRET_OBJECTIVE, entry.getKey())),
                    game,
                    CardEmojis.SecretObjective));
        }
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + "resolveHiddenInitiativesNoSwap",
                Msg.of("ac.hiddenInitiativesAcd2.noSwap.button"),
                game));

        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("ac.hiddenInitiativesAcd2.chooseReplaced")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("card", Arg.model(ModelType.SECRET_OBJECTIVE, deckSOId))
                        .build(game),
                buttons);
    }

    @ButtonHandler("resolveHiddenInitiativesStep3_")
    public static void resolveHiddenInitiativesStep3(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String payload = buttonID.replace("resolveHiddenInitiativesStep3_", "");
        String[] parts = payload.split("_", 2);
        if (parts.length < 2) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.invalidButton")
                            .with("card", Arg.model(ModelType.ACTION_CARD, "hidden_initiatives")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        String deckSOId = parts[0];
        int playerSONum;
        try {
            playerSONum = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.invalidId").with("card", Arg.model(ModelType.ACTION_CARD, "hidden_initiatives")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        // Find the string ID of the player's SO by its numeric identifier.
        String playerSOId = null;
        for (Map.Entry<String, Integer> entry : player.getSecretsUnscored().entrySet()) {
            if (entry.getValue().equals(playerSONum)) {
                playerSOId = entry.getKey();
                break;
            }
        }
        if (playerSOId == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("ac.hiddenInitiativesAcd2.notInHand")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            Collections.shuffle(game.getSecretObjectives(), RandomHelper.current());
            ButtonHelper.deleteMessage(event);
            return;
        }

        // Return the player's SO to the deck, then draw the chosen deck SO for the player.
        player.removeSecret(playerSONum);
        game.addSOToGame(playerSOId);
        game.drawSpecificSecretObjective(deckSOId, player.getUserID());
        Collections.shuffle(game.getSecretObjectives(), RandomHelper.current());

        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                game.getActionsChannel(),
                Msg.of("ac.hiddenInitiativesAcd2.swapped")
                        .withFaction(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                        .build(game));
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                Msg.of("ac.hiddenInitiativesAcd2.replaced")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("old", Arg.model(ModelType.SECRET_OBJECTIVE, playerSOId))
                        .with("new", Arg.model(ModelType.SECRET_OBJECTIVE, deckSOId))
                        .build(game));
    }

    @ButtonHandler("resolveHiddenInitiativesNoSwap")
    public static void resolveHiddenInitiativesNoSwap(Player player, Game game, ButtonInteractionEvent event) {
        Collections.shuffle(game.getSecretObjectives(), RandomHelper.current());
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                game.getActionsChannel(),
                Msg.of("ac.hiddenInitiativesAcd2.declined")
                        .withFaction(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                        .build(game));
    }
}
