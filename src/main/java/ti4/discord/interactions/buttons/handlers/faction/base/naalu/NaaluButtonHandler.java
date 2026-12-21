package ti4.discord.interactions.buttons.handlers.faction.base.naalu;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.leader.NaaluCommanderService;
import ti4.service.leader.PlayHeroService;
import ti4.service.transaction.CardSendTracker;

@UtilityClass
public class NaaluButtonHandler {

    public static final CardSendTracker HERO_TRACKER = new CardSendTracker(
            "heroCardsNaalu_",
            Msg.of("common.heroCards.status"),
            Msg.of("common.heroCards.finished").with("faction", "Naalu"));

    @ButtonHandler("naaluHeroInitiation")
    public static void resolveNaaluHeroInitiation(Player player, Game game, ButtonInteractionEvent event) {
        Leader playerLeader = player.unsafeGetLeader("naaluhero");
        StringBuilder message2 = new StringBuilder(player.getRepresentation())
                .append(" played ")
                .append(Helper.getLeaderFullRepresentation(playerLeader));
        boolean purged = PlayHeroService.removeLeader(game, player, playerLeader);
        if (purged) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    message2
                            + " - The Oracle, the Naalu hero, has been purged. \n\n Sent buttons to resolve to everyone's channels");
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("common.naalu.oracleNaaluHeroWasNot").build(game));
            return;
        }
        var pending = ButtonHelper.sendForcedPNSendButtonsToOtherPlayers(
                game,
                player,
                "The Oracle, the Naalu hero, has been played and you must send a promissory note. Please choose the promissory note you wish to send.",
                "naaluOracleSend_");
        HERO_TRACKER.start(game, player, pending);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("naaluCommander")
    public static void secondHalfOfNaaluCommander(GenericInteractionCreateEvent event, Game game, Player player) {
        NaaluCommanderService.secondHalfOfNaaluCommander(event, game, player);
    }

    @ButtonHandler("naaluCPN")
    public static void naaluCommanderPN(GenericInteractionCreateEvent event, Game game, Player player) {
        NaaluCommanderService.naaluCommanderPN(event, game, player);
    }
}
