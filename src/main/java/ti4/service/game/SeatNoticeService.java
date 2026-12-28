package ti4.service.game;

import java.util.List;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
public class SeatNoticeService {

    @RequiredArgsConstructor
    public enum HandCards {
        ACTION_CARDS("actionCards"),
        SECRET_OBJECTIVES("secretObjectives"),
        PROMISSORY_NOTES("promissoryNotes");

        private final String code;
    }

    public static void notifyHandShownByOther(
            SlashCommandInteractionEvent event, Player owner, Player viewer, HandCards cards) {
        if (isActingForOwnSeat(event, owner)) return;
        send(owner, showNotice("cardsinfo.shownByOther.hand", event, owner, viewer, cards));
    }

    public static void notifyCardShownByOther(
            SlashCommandInteractionEvent event,
            Player owner,
            Player viewer,
            HandCards cards,
            @Nullable String cardName) {
        if (isActingForOwnSeat(event, owner)) return;
        send(
                owner,
                showNotice("cardsinfo.shownByOther.card", event, owner, viewer, cards)
                        .with("named", Arg.yesNo(cardName != null))
                        .with("card", cardName == null ? "" : cardName));
    }

    public static void notifySearchWarrantFlippedByOther(SlashCommandInteractionEvent event, Player owner) {
        if (isActingForOwnSeat(event, owner)) return;
        send(
                owner,
                notice("cardsinfo.searchWarrant.flippedByOther", event, owner)
                        .with("on", Arg.yesNo(owner.isSearchWarrant())));
    }

    public static void notifyTeammatesAdded(SlashCommandInteractionEvent event, Player owner, List<User> teammates) {
        if (teammates.isEmpty()) return;
        String names = teammates.stream().map(User::getName).collect(Collectors.joining(", "));
        send(
                owner,
                Msg.of("cardsinfo.teammates.added")
                        .with("owner", Arg.raw("<@" + owner.getUserID() + ">"))
                        .with("actor", actor(event, owner.getGame()))
                        .with("teammates", names));
    }

    public static void notifySeatsSwapped(SlashCommandInteractionEvent event, Player first, Player second) {
        notifySeatSwapped(event, first, second);
        notifySeatSwapped(event, second, first);
    }

    private static void notifySeatSwapped(SlashCommandInteractionEvent event, Player seat, Player otherSeat) {
        Game game = seat.getGame();
        send(
                seat,
                notice("cardsinfo.seatSwap.done", event, seat)
                        .with(
                                "other",
                                game.isFowMode() ? Msg.of(Arg.FOG_ANOTHER_PLAYER) : Arg.raw(otherSeat.getUserName())));
    }

    private static boolean isActingForOwnSeat(SlashCommandInteractionEvent event, Player owner) {
        String userId = event.getUser().getId();
        return userId.equals(owner.getUserID())
                || CommandHelper.getPlayerFromGame(owner.getGame(), event.getMember(), userId) == owner;
    }

    private static Msg showNotice(
            String key, SlashCommandInteractionEvent event, Player owner, Player viewer, HandCards cards) {
        return notice(key, event, owner)
                .with("cards", cards.code)
                .with(
                        "viewer",
                        owner.getGame().isFowMode()
                                ? Msg.of(Arg.FOG_ANOTHER_PLAYER)
                                : Arg.player(viewer, PlayerForm.REPRESENTATION_NO_PING));
    }

    private static Msg notice(String key, SlashCommandInteractionEvent event, Player owner) {
        return Msg.of(key)
                .withPlayer(owner, PlayerForm.UNFOGGED)
                .with("actor", actor(event, owner.getGame()))
                .with("command", Arg.command("/" + event.getFullCommandName()));
    }

    private static Arg.Value actor(SlashCommandInteractionEvent event, Game game) {
        return game.isFowMode()
                ? Msg.of(Arg.FOG_SOMEONE)
                : Arg.raw(event.getUser().getName());
    }

    private static void send(Player owner, Msg message) {
        MessageHelper.sendMessageToPlayerCardsInfoThread(owner, message);
    }
}
