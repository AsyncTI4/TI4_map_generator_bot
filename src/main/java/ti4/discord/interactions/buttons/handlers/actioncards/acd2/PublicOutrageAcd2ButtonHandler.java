package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.math.NumberUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.RandomHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.info.KnownCardsService;
import ti4.service.info.KnownCardsService.KnownCardType;

@UtilityClass
public class PublicOutrageAcd2ButtonHandler {

    private static String revealedKey(Player player) {
        return "publicOutrageRevealed" + player.getFaction();
    }

    public static void resolveWinningPublicOutrage(Game game, Player winningR, String winningOutcome) {
        Map<String, String> votes = game.getCurrentAgendaVotes();
        String voteInfo = votes == null ? null : votes.get(winningOutcome);
        if (voteInfo == null) {
            return;
        }

        List<String> revealedEntries = new ArrayList<>();
        StringBuilder revealMsg = new StringBuilder();
        List<Button> buttons = new ArrayList<>();
        for (String token : voteInfo.split(";")) {
            int underscore = token.indexOf('_');
            if (underscore < 0) {
                continue;
            }
            String value = token.substring(underscore + 1);
            if (!NumberUtils.isDigits(value)) {
                continue; // skip riders / non-numeric entries
            }
            Player voter = game.getPlayerFromColorOrFaction(token.substring(0, underscore));
            if (voter == null || voter == winningR) {
                continue;
            }
            Map<String, Integer> hand = voter.getActionCards();
            if (hand == null || hand.isEmpty()) {
                continue;
            }
            List<String> keys = new ArrayList<>(hand.keySet());
            Collections.shuffle(keys, RandomHelper.current());
            String acKey = keys.getFirst();
            int acNum = hand.get(acKey);
            Arg.Value revealedCard = Arg.model(ModelType.ACTION_CARD, acKey);
            revealedEntries.add(voter.getFaction() + ":" + acNum);
            revealMsg
                    .append('\n')
                    .append(Msg.of("ac.publicOutrageAcd2.revealed")
                            .withPlayer(voter, PlayerForm.REPRESENTATION_NO_PING)
                            .with("card", revealedCard)
                            .build(game));
            String voterLabel = game.isFowMode()
                    ? voter.getLocalizedColorName()
                    : voter.getFactionModel().localizedShortName(Lang.of(voter));
            buttons.add(Buttons.green(
                    winningR.factionButtonChecker() + "publicOutrageTake_" + voter.getFaction() + "_" + acNum,
                    Msg.of("ac.publicOutrageAcd2.take.button")
                            .with("owner", voterLabel)
                            .with("card", revealedCard),
                    game));
        }

        if (revealedEntries.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    winningR.getCorrectChannel(),
                    Msg.of("ac.publicOutrageAcd2.noCards")
                            .withPlayer(winningR, PlayerForm.UNFOGGED)
                            .build(game));
            return;
        }

        game.setStoredValue(revealedKey(winningR), String.join(";", revealedEntries));
        MessageHelper.sendMessageToChannel(
                winningR.getCorrectChannel(),
                Msg.of("ac.publicOutrageAcd2.revealedCards")
                        .withPlayer(winningR, PlayerForm.UNFOGGED)
                        .with("cards", revealMsg.toString())
                        .build(game));
        MessageHelper.sendMessageToChannelWithButtons(
                winningR.getCorrectChannel(),
                Msg.of("ac.publicOutrageAcd2.chooseCard")
                        .withPlayer(winningR, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("publicOutrageTake_")
    public static void resolvePublicOutrageTake(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.replace("publicOutrageTake_", "").split("_");
        ButtonHelper.deleteMessage(event);
        if (parts.length < 2) {
            return;
        }
        Player target = game.getPlayerFromColorOrFaction(parts[0]);
        int takenNum;
        try {
            takenNum = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return;
        }
        if (target == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "public_outrage")),
                    game);
            return;
        }

        String revealed = game.getStoredValue(revealedKey(player));
        // Take the chosen card.
        String acID = acIDFor(target, takenNum);
        if (acID != null) {
            target.removeActionCard(takenNum);
            player.setActionCard(acID);
            recordTakenCard(game, target, player, acID);
            ActionCardHelper.sendActionCardInfo(game, target);
            ActionCardHelper.sendActionCardInfo(game, player);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.publicOutrageAcd2.tookCard")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .with("target", Arg.player(target, PlayerForm.REPRESENTATION_NO_PING))
                            .build(game));
        }

        // Discard every other revealed card.
        if (revealed != null && !revealed.isEmpty()) {
            for (String entry : revealed.split(";")) {
                String[] entryParts = entry.split(":");
                if (entryParts.length < 2) {
                    continue;
                }
                Player voter = game.getPlayerFromColorOrFaction(entryParts[0]);
                int acNum;
                try {
                    acNum = Integer.parseInt(entryParts[1]);
                } catch (NumberFormatException e) {
                    continue;
                }
                if (voter == null || (voter == target && acNum == takenNum)) {
                    continue;
                }
                ActionCardHelper.discardAC(event, game, voter, acNum);
            }
        }
        game.removeStoredValue(revealedKey(player));
    }

    private static void recordTakenCard(Game game, Player target, Player taker, String acID) {
        KnownCardsService.recordCardPassedPublicly(
                game, target, taker, KnownCardType.ACTION_CARD, KnownCardsService.actionCardName(acID));
    }

    private static String acIDFor(Player player, int numericalID) {
        for (Map.Entry<String, Integer> ac : player.getActionCards().entrySet()) {
            if (ac.getValue() == numericalID) {
                return ac.getKey();
            }
        }
        return null;
    }
}
