package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.emoji.CardEmojis;

@UtilityClass
class BetrayalAcd2ButtonHandler {

    @ButtonHandler("resolveBetrayal")
    public static void resolveBetrayal(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            buttons.add(FoWHelper.fogSafeTargetButton("resolveBetrayalStep2_" + p2.getFaction(), "gray", p2));
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.betrayalAcd2.chooseRecipient")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("resolveBetrayalStep2_")
    public static void resolveBetrayalStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player chosenPlayer = game.getPlayerFromColorOrFaction(buttonID.replace("resolveBetrayalStep2_", ""));
        if (chosenPlayer == null || chosenPlayer == player) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "betrayal")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<Button> promissoryButtons = ButtonHelper.getForcedPNSendButtons(game, chosenPlayer, player);
        if (promissoryButtons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("ac.betrayalAcd2.noPromissoryNotes")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
        } else {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCardsInfoThread(),
                    Msg.of("ac.betrayalAcd2.choosePromissoryNote")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("target", chosenPlayer.getColorIfCanSeeStats(player))
                            .build(game),
                    promissoryButtons);
        }

        List<Player> playersToSendRandomAc = new ArrayList<>();
        playersToSendRandomAc.add(chosenPlayer);
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player || p2 == chosenPlayer) {
                continue;
            }
            boolean hasYourPromissoryInPlayArea = p2.getPromissoryNotesInPlayArea().stream()
                    .map(game::getPNOwner)
                    .anyMatch(player::equals);
            if (hasYourPromissoryInPlayArea) {
                playersToSendRandomAc.add(p2);
            }
        }

        List<String> playerNames = new ArrayList<>();
        for (Player p2 : playersToSendRandomAc) {
            playerNames.add(p2.getColorIfCanSeeStats(player));
            if (p2.getActionCards().isEmpty()) {
                MessageHelper.sendMessageToChannel(
                        p2.getCardsInfoThread(),
                        Msg.of("ac.betrayalAcd2.noActionCards")
                                .withPlayer(p2, PlayerForm.UNFOGGED)
                                .build(game));
                continue;
            }

            List<Button> buttons = List.of(Buttons.green(
                    "resolveBetrayalCollect_" + player.getFaction(),
                    Msg.of("ac.resolve.spy.sendRandom.button"),
                    game,
                    CardEmojis.ActionCard));
            String msg = Msg.of("ac.betrayalAcd2.sendRandom")
                    .withPlayer(p2, PlayerForm.UNFOGGED)
                    .with(
                            "target",
                            FoWHelper.factionEmojiOrAnon(
                                    game, player, Msg.of(Arg.FOG_ANOTHER_PLAYER).build(game)))
                    .build(game);
            MessageHelper.sendMessageToChannelWithButtons(p2.getCardsInfoThread(), msg, buttons);
            if (p2.isNpc()) {
                ActionCardHelper.sendRandomACPart2(event, game, p2, player);
            }
        }

        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.betrayalAcd2.requestsSent")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("players", String.join(", ", playerNames))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveBetrayalCollect_")
    public static void resolveBetrayalCollect(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player targetPlayer = game.getPlayerFromColorOrFaction(buttonID.replace("resolveBetrayalCollect_", ""));
        if (targetPlayer == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "betrayal")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (player.getActionCards().isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("ac.betrayalAcd2.noActionCards")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }
        ActionCardHelper.sendRandomACPart2(event, game, player, targetPlayer);
        ButtonHelper.deleteMessage(event);
    }
}
