package ti4.discord.interactions.buttons.handlers.faction.base.naalu;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperHeroes;
import ti4.helpers.Helper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.leader.NaaluCommanderService;
import ti4.service.leader.PlayHeroService;
import ti4.service.transaction.CardSendTracker;

@UtilityClass
class NaaluButtonHandler {

    private static final String ORACLE_SEND_PREFIX = "naaluOracleSend_";
    private static final CardSendTracker HERO_TRACKER = new CardSendTracker(
            "heroCardsNaalu_",
            Msg.of("faction.heroCards.status"),
            Msg.of("faction.heroCards.finished").with("faction", "Naalu"));

    @ButtonHandler("naaluHeroInitiation")
    public static void resolveNaaluHeroInitiation(Player player, Game game, ButtonInteractionEvent event) {
        Leader playerLeader = player.unsafeGetLeader("naaluhero");
        String leader = Helper.getLeaderFullRepresentation(playerLeader);
        boolean purged = PlayHeroService.removeLeader(game, player, playerLeader);
        if (purged) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("faction.naalu.hero.purged")
                            .withPlayer(player, PlayerForm.REPRESENTATION)
                            .with("leader", leader)
                            .build(game));
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("faction.naalu.oracleNaaluHeroWasNot").build(game));
            return;
        }
        var pending = ButtonHelper.sendForcedPNSendButtonsToOtherPlayers(
                game, player, Msg.of("faction.naalu.hero.sendNote").build(game), ORACLE_SEND_PREFIX);
        HERO_TRACKER.start(game, player, pending);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(ORACLE_SEND_PREFIX)
    public static void sendOracleNote(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String receiverAndNote = buttonID.substring(ORACLE_SEND_PREFIX.length());
        if (!ButtonHelperHeroes.sendChosenPromissoryNote(player, game, receiverAndNote, event)) return;
        String receiverFaction = receiverAndNote.substring(0, receiverAndNote.indexOf('_'));
        HERO_TRACKER.sent(game, game.getPlayerFromColorOrFaction(receiverFaction), player);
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
