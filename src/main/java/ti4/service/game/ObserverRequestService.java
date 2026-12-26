package ti4.service.game;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.fow.GMService;

@UtilityClass
public class ObserverRequestService {

    public enum Outcome {
        GRANTED,
        AWAITING_APPROVAL,
        REFUSED
    }

    private enum Status {
        PENDING,
        APPROVED,
        DENIED
    }

    private record ObserverRequest(Status status, String requesterId, long madeAt) {

        private static Optional<ObserverRequest> parse(String value) {
            if (value.isEmpty()) return Optional.empty();
            String[] parts = value.split("\\|");
            return Optional.of(new ObserverRequest(Status.valueOf(parts[0]), parts[1], Long.parseLong(parts[2])));
        }

        private String format() {
            return status + "|" + requesterId + "|" + madeAt;
        }

        private boolean isRecent() {
            return System.currentTimeMillis() - madeAt < REQUEST_LIFETIME.toMillis();
        }

        private boolean isOpen() {
            return status == Status.PENDING && isRecent();
        }
    }

    private static final String KEY_PREFIX = "observerRequest_";
    private static final String APPROVE_PREFIX = "observerApprove_";
    private static final String DENY_PREFIX = "observerDeny_";
    private static final int MAX_OPEN_REQUESTS = 3;
    private static final Duration REQUEST_LIFETIME = Duration.ofDays(7);

    public static Outcome request(SlashCommandInteractionEvent event, Game game, Member observer) {
        User requester = event.getUser();
        Optional<ObserverRequest> previous = find(game, observer.getId());
        if (game.isHasEnded()
                || mayAddWithoutApproval(event, game)
                || previous.filter(r -> r.status() == Status.APPROVED).isPresent()) {
            store(game, observer.getId(), Status.APPROVED, requester.getId());
            ObserverAccessService.grant(game, observer);
            return Outcome.GRANTED;
        }

        Optional<Msg> refusal = refusalFor(game, observer, previous);
        if (refusal.isPresent()) {
            MessageHelper.sendMessageToEventChannel(event, refusal.get(), game);
            return Outcome.REFUSED;
        }

        boolean othersAreWaiting = countOpenRequests(game) > 0;
        store(game, observer.getId(), Status.PENDING, requester.getId());
        postRequest(game, observer, requester, !othersAreWaiting);
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("game.observer.requested")
                        .with("observer", observer.getUser().getName())
                        .with("fog", Arg.yesNo(game.isFowMode())),
                game);
        return Outcome.AWAITING_APPROVAL;
    }

    public static void forgetApproval(Game game, String observerId) {
        if (find(game, observerId).filter(r -> r.status() == Status.APPROVED).isPresent()) {
            game.removeStoredValue(KEY_PREFIX + observerId);
        }
    }

    private static Optional<Msg> refusalFor(Game game, Member observer, Optional<ObserverRequest> previous) {
        String name = observer.getUser().getName();
        if (previous.filter(ObserverRequest::isOpen).isPresent()) {
            return Optional.of(Msg.of("game.observer.alreadyRequested").with("observer", name));
        }
        if (previous.filter(r -> r.status() == Status.DENIED && r.isRecent()).isPresent()) {
            return Optional.of(Msg.of("game.observer.recentlyDenied")
                    .with("observer", name)
                    .with("days", REQUEST_LIFETIME.toDays()));
        }
        if (countOpenRequests(game) >= MAX_OPEN_REQUESTS) {
            return Optional.of(Msg.of("game.observer.tooManyRequests"));
        }
        if (game.isFowMode() && game.getPlayersWithGMRole().isEmpty()) {
            return Optional.of(Msg.of("game.observer.noGameMaster"));
        }
        return Optional.empty();
    }

    private static void postRequest(Game game, Member observer, User requester, boolean ping) {
        String request = Msg.of("game.observer.request")
                .with("requester", requester.getName())
                .with("observer", observer.getUser().getName())
                .with("fog", Arg.yesNo(game.isFowMode()))
                .build(game);
        String message = ping ? approverPing(game) + "\n" + request : request;
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(APPROVE_PREFIX + observer.getId(), Msg.of("game.observer.approve.button"), game));
        buttons.add(Buttons.red(DENY_PREFIX + observer.getId(), Msg.of("game.observer.deny.button"), game));
        MessageHelper.sendMessageToChannelWithButtons(approvalChannel(game), message, buttons);
    }

    private static MessageChannel approvalChannel(Game game) {
        if (game.isFowMode()) return GMService.getGMChannel(game);
        MessageChannel tableTalk = game.getTableTalkChannel();
        return tableTalk == null ? game.getMainGameChannel() : tableTalk;
    }

    private static String approverPing(Game game) {
        if (!game.isFowMode()) return game.getPing();
        return game.getPlayersWithGMRole().stream()
                .map(gm -> "<@" + gm.getUserID() + ">")
                .collect(Collectors.joining(" "));
    }

    @ButtonHandler(APPROVE_PREFIX)
    public static void approve(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String observerId = buttonID.replace(APPROVE_PREFIX, "");
        if (!mayAnswer(event, game, player, observerId)) return;

        Member observer = game.getGuild().getMemberById(observerId);
        if (observer == null) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("game.observer.leftServer"), game);
            return;
        }
        ObserverAccessService.grant(game, observer);
        close(event, game, observerId, Status.APPROVED);
        announce(event, game, "game.observer.approved", observer.getUser().getName());
    }

    @ButtonHandler(DENY_PREFIX)
    public static void deny(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String observerId = buttonID.replace(DENY_PREFIX, "");
        if (!mayAnswer(event, game, player, observerId)) return;

        Member observer = game.getGuild().getMemberById(observerId);
        close(event, game, observerId, Status.DENIED);
        announce(
                event,
                game,
                "game.observer.denied",
                observer == null ? observerId : observer.getUser().getName());
    }

    private static boolean mayAnswer(ButtonInteractionEvent event, Game game, Player player, String observerId) {
        Optional<ObserverRequest> open = find(game, observerId).filter(ObserverRequest::isOpen);
        if (open.isEmpty()) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("game.observer.requestClosed"), game);
            ButtonHelper.deleteMessage(event);
            return false;
        }
        if (isApprover(game, player, event.getUser().getId(), observerId, open.get())) return true;
        MessageHelper.sendEphemeralMessageToEventChannel(
                event,
                Msg.of("game.observer.mayNotAnswer")
                        .with("fog", Arg.yesNo(game.isFowMode()))
                        .build(game));
        return false;
    }

    private static boolean isApprover(
            Game game, Player player, String userId, String observerId, ObserverRequest request) {
        if (userId.equals(observerId)) return false;
        if (game.isFowMode()) return FoWHelper.isGameMaster(userId, game);
        return isSeated(game, player) && !userId.equals(request.requesterId());
    }

    private static boolean mayAddWithoutApproval(SlashCommandInteractionEvent event, Game game) {
        String userId = event.getUser().getId();
        if (game.isFowMode()) return FoWHelper.isGameMaster(userId, game);
        return isSeated(game, CommandHelper.getPlayerFromGame(game, event.getMember(), userId));
    }

    private static boolean isSeated(Game game, Player player) {
        return player != null && (player.isRealPlayer() || game.getRealPlayers().isEmpty());
    }

    private static void close(ButtonInteractionEvent event, Game game, String observerId, Status status) {
        store(game, observerId, status, event.getUser().getId());
        ButtonHelper.deleteMessage(event);
    }

    private static void announce(ButtonInteractionEvent event, Game game, String key, String observerName) {
        MessageHelper.sendMessageToEventChannel(
                event, Msg.of(key).with("approver", event.getUser().getName()).with("observer", observerName), game);
    }

    private static long countOpenRequests(Game game) {
        return game.getStoredValueMap().keySet().stream()
                .filter(key -> key.startsWith(KEY_PREFIX))
                .map(key -> find(game, key.substring(KEY_PREFIX.length())))
                .flatMap(Optional::stream)
                .filter(ObserverRequest::isOpen)
                .count();
    }

    private static Optional<ObserverRequest> find(Game game, String observerId) {
        return ObserverRequest.parse(game.getStoredValue(KEY_PREFIX + observerId));
    }

    private static void store(Game game, String observerId, Status status, String userId) {
        game.setStoredValue(
                KEY_PREFIX + observerId, new ObserverRequest(status, userId, System.currentTimeMillis()).format());
    }
}
