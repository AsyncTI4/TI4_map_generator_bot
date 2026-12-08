package ti4.discord.interactions.buttons.handlers.agenda;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.handlers.strategycard.PickStrategyCardButtonHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Helper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.game.StartPhaseService;
import ti4.service.player.PlayerStatsService;

@UtilityClass
class ChecksAndBalancesButtonHandler {

    @ButtonHandler("checksNBalancesPt2_")
    public static void resolvePt2ChecksNBalances(
            ButtonInteractionEvent event, Player player, Game game, String buttonID) {
        int scPicked = Integer.parseInt(buttonID.split("_")[1]);
        String factionPicked = buttonID.split("_")[2];
        Player p2 = game.getPlayerFromColorOrFaction(factionPicked);

        PlayerStatsService.secondHalfOfPickSC(event, game, p2, scPicked);

        String scName = Helper.getSCName(scPicked, game);
        MessageHelper.sendMessageToCorrectChannel(
                p2,
                Msg.of("agenda.checksAndBalances.given")
                        .with("recipient", Arg.player(p2, PlayerForm.UNFOGGED))
                        .with("card", Arg.raw(scName))
                        .with("giver", Arg.player(player, PlayerForm.FACTION_EMOJI))
                        .with("fow", game.isFowMode() ? "yes" : "no"));

        if (game.isFowMode()) {
            MessageHelper.sendMessageToCorrectChannel(
                    player,
                    Msg.of("agenda.checksAndBalances.given")
                            .with("recipient", Arg.player(p2, PlayerForm.REPRESENTATION_NO_PING))
                            .with("card", Arg.raw(scName))
                            .with("giver", Arg.player(player, PlayerForm.FACTION_EMOJI))
                            .with("fow", "yes"));
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        List<Button> buttons = PickStrategyCardButtonHandler.getPlayerOptionsForChecksNBalances(player, game, scPicked);
        if (buttons.isEmpty()) {
            StartPhaseService.startActionPhase(event, game);
            game.setStoredValue("willRevolution", "");
        } else {
            boolean foundPlayer = false;
            Player privatePlayer = null;
            List<Player> players = new ArrayList<>(game.getRealPlayers());
            if (game.isReverseSpeakerOrder()
                    || !game.getStoredValue("willRevolution").isEmpty()) {
                Collections.reverse(players);
            }
            for (Player p3 : players) {
                if (p3.getFaction().equalsIgnoreCase(game.getStoredValue("politicalStabilityFaction"))) {
                    continue;
                }
                if (foundPlayer) {
                    privatePlayer = p3;
                    foundPlayer = false;
                }
                if (p3 == player) {
                    foundPlayer = true;
                }
            }
            if (privatePlayer == null) {
                privatePlayer = game.getRealPlayers().getFirst();
            }
            game.setPhaseOfGame("strategy");
            game.updateActivePlayer(privatePlayer);
            MessageHelper.sendMessageToCorrectChannelWithButtons(
                    privatePlayer,
                    AgendaTexts.withPlayer(
                            Msg.of("agenda.checksAndBalances.choose"), privatePlayer, PlayerForm.UNFOGGED),
                    Helper.getRemainingSCButtons(game, privatePlayer));
        }
    }
}
