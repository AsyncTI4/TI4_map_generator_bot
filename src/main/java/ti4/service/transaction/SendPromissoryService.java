package ti4.service.transaction;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinPnHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament.ObsidianPromissoryHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.PromissoryNoteHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.service.emoji.CardEmojis;

@UtilityClass
public class SendPromissoryService {

    public static void sendPromissoryToPlayer(
            GenericInteractionCreateEvent event, Game game, Player sender, Player receiver, String pnAlias) {
        sendPromissoryToPlayer(event, game, sender, receiver, pnAlias, false);
    }

    public static void sendPromissoryToPlayer(
            GenericInteractionCreateEvent event,
            Game game,
            Player sender,
            Player receiver,
            String pnAlias,
            boolean reportLost) {
        if (!valid(event, game, sender, receiver, pnAlias)) return;
        if (promissoryShouldBeReturnedFromPlayArea(game, sender, receiver, pnAlias)) {
            returnPromissoryFromPlayAreaToOwner(event, game, sender, receiver, pnAlias);
            return;
        }

        PromissoryNoteModel model = Mapper.getPromissoryNote(pnAlias);
        transferCardToReceiversHand(sender, receiver, pnAlias);
        addPromissoryNoteToPlayAreaIfAble(event, game, sender, receiver, model);
        if ("thpnscrapyard".equals(pnAlias)) {
            ScrapyardPromissoryHandler.offerUnusedCustomRigs(game, receiver);
        }
        ObsidianPromissoryHandler.notifyMalevolencyReceived(receiver, pnAlias);

        // Report outcomes to relevant channels
        PromissoryNoteHelper.sendPromissoryNoteInfo(game, sender, false);
        PromissoryNoteHelper.sendPromissoryNoteInfo(game, receiver, false);
        reportSentProm(game, sender, receiver, model, reportLost);
        Helper.checkEndGame(game, receiver);
    }

    private static boolean valid(
            GenericInteractionCreateEvent event, Game game, Player sender, Player receiver, String alias) {
        if (game.isNoSwapMode()) {
            if (alias.endsWith("sftt")
                    && sender.getPromissoryNotesInPlayArea().contains(receiver.getColor() + "_sftt")) {
                MessageHelper.sendMessageToCorrectChannel(
                        sender,
                        Msg.of("transaction.pn.send.noThroneSwaps")
                                .with("player", Arg.player(sender, PlayerForm.REPRESENTATION)));
                return false;
            }
        }
        if (!sender.getPromissoryNotes().containsKey(alias)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("transaction.pn.send.error"),
                    Lang.forCorrectChannel(sender),
                    game);
            return false;
        }
        if (HubrisAllianceRule.refuses(receiver, alias)) {
            MessageHelper.sendMessageToChannel(
                    sender.getCardsInfoThread(), HubrisAllianceRule.refusal(sender, receiver));
            return false;
        }
        if (sender.getPromissoryNotesInPlayArea().contains(alias)) {
            Player owner = game.getPNOwner(alias);
            if (owner == null || owner == receiver) return true;
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("transaction.pn.send.playAreaOwnerOnly"),
                    Lang.forCorrectChannel(sender),
                    game);
            return false;
        }
        return true;
    }

    private static void transferCardToReceiversHand(Player sender, Player receiver, String id) {
        sender.removePromissoryNote(id);
        if (sender.getPromissoryNotesInPlayArea().contains(id)) sender.removePromissoryNoteFromPlayArea(id);
        receiver.setPromissoryNote(id);
    }

    private static void addPromissoryNoteToPlayAreaIfAble(
            GenericInteractionCreateEvent event, Game game, Player sender, Player receiver, PromissoryNoteModel model) {
        String id = model.getAlias();
        Player owner = game.getPNOwner(id);
        if (model.isPlayedDirectlyToPlayArea() && receiver != owner && !receiver.isPlayerMemberOfAlliance(owner)) {
            receiver.addPromissoryNoteToPlayArea(id);
            if (id.startsWith("dspnveld") && !receiver.getAllianceMembers().contains(owner.getFaction())) {
                PromissoryNoteHelper.resolvePNPlay(id, receiver, game, event);
            }
        }
        if (id.contains("blackops") && !receiver.getAllianceMembers().contains(sender.getFaction())) {
            PromissoryNoteHelper.resolvePNPlay(id, receiver, game, event);
        }
    }

    private static void reportSentProm(
            Game game, Player sender, Player receiver, PromissoryNoteModel model, boolean reportLost) {
        Msg report = model.isPlayedDirectlyToPlayArea() && !sender.isPlayerMemberOfAlliance(receiver)
                ? Msg.of("transaction.pn.send.toPlayArea").with("pn", Arg.raw(model.getNameRepresentation()))
                : Msg.of("transaction.pn.send.toHand");
        report = report.with("sender", Arg.player(sender, PlayerForm.REPRESENTATION));
        MessageHelper.sendMessageToCorrectChannel(
                receiver, report.with("receiver", Arg.player(receiver, PlayerForm.REPRESENTATION)));
        if (game.isFowMode()) {
            MessageHelper.sendMessageToCorrectChannel(
                    sender, report.with("receiver", Arg.raw(receiver.getColorIfCanSeeStats(sender))));
            Msg extra = model.getAlias().endsWith("_sftt") ? Msg.of("transaction.fow.scoresChanged") : null;
            Msg whatSent = model.isPlayedDirectlyToPlayArea()
                    ? Msg.of("transaction.fow.object.promissoryNoteName")
                            .with("emoji", Arg.raw(String.valueOf(CardEmojis.PN)))
                            .with("name", Arg.raw(model.getName()))
                    : Msg.of("transaction.fow.object.faceDownPromissoryNote")
                            .with("emoji", Arg.raw(String.valueOf(CardEmojis.PN)));
            FoWHelper.pingPlayersTransaction(game, sender, receiver, whatSent, extra);
        }
        if (reportLost) {
            MessageHelper.sendMessageToChannel(
                    sender.getCardsInfoThread(),
                    PromissoryNoteHelper.lostMessage(sender, model.getName()),
                    Lang.of(sender),
                    game);
            MessageHelper.sendMessageToChannel(
                    receiver.getCardsInfoThread(),
                    PromissoryNoteHelper.gainedMessage(receiver, model.getName()),
                    Lang.of(receiver),
                    game);
        }
    }

    public static void returnPromissoryFromPlayAreaToOwner(
            GenericInteractionCreateEvent event, Game game, Player sender, Player receiver, String pnAlias) {
        if (!promissoryShouldBeReturnedFromPlayArea(game, sender, receiver, pnAlias)) return;
        if (XinPnHandler.offerStatecraftMentorForPlayAreaReturn(game, sender, receiver, pnAlias)) return;

        PromissoryNoteModel model = Mapper.getPromissoryNote(pnAlias);
        transferCardToReceiversHand(sender, receiver, pnAlias);

        // Report outcomes to relevant channels
        PromissoryNoteHelper.sendPromissoryNoteInfo(game, sender, false);
        PromissoryNoteHelper.sendPromissoryNoteInfo(game, receiver, false);
        reportReturnedProm(game, sender, receiver, model);
    }

    private static boolean promissoryShouldBeReturnedFromPlayArea(
            Game game, Player sender, Player receiver, String alias) {
        return sender.getPromissoryNotesInPlayArea().contains(alias);
    }

    private static void reportReturnedProm(Game game, Player sender, Player receiver, PromissoryNoteModel model) {
        Msg reportMsg = Msg.of("transaction.pn.send.returned")
                .with("sender", Arg.player(sender, PlayerForm.REPRESENTATION))
                .with("pn", Arg.raw(model.getNameRepresentation()))
                .with("receiver", Arg.player(receiver, PlayerForm.REPRESENTATION));
        MessageHelper.sendMessageToCorrectChannel(receiver, reportMsg);
        if (game.isFowMode()) {
            MessageHelper.sendMessageToCorrectChannel(sender, reportMsg);
            Msg extra = model.getAlias().endsWith("_sftt") ? Msg.of("transaction.fow.scoresChanged") : null;
            FoWHelper.pingPlayersTransaction(
                    game,
                    sender,
                    receiver,
                    Msg.of("transaction.fow.object.promissoryNoteName")
                            .with("emoji", Arg.raw(String.valueOf(CardEmojis.PN)))
                            .with("name", Arg.raw(model.getName())),
                    extra);
        }
    }
}
