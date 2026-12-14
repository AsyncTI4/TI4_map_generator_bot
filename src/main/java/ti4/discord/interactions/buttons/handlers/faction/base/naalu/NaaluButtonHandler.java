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
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.leader.NaaluCommanderService;
import ti4.service.leader.PlayHeroService;

@UtilityClass
class NaaluButtonHandler {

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
                    Texts.getBean().render(Msg.of("common.naalu.oracleNaaluHeroWasNot"), Lang.of(game), game));
        }
        ButtonHelper.sendForcedPNSendButtonsToOtherPlayers(
                game,
                player,
                "The Oracle, the Naalu hero, has been played and you must send a promissory note. Please choose the promissory note you wish to send.");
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
