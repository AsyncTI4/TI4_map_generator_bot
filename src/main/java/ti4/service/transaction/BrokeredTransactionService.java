package ti4.service.transaction;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.math.NumberUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.TransactionHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

@UtilityClass
public class BrokeredTransactionService {

    private static final String SETTING_KEY = "brokeredTransactions";
    private static final String PENDING_KEY = "pendingTransactionBroker";
    private static final String REQUEST_COUNTER_KEY = "brokeredTransactionRequests";
    private static final String CHOOSE_ROUTE = "brokerTransactionVia_";
    private static final String SEND_DIRECTLY = "sendOfferDirectly_";
    private static final String APPROVE = "approveBrokeredTransaction_";
    private static final String DECLINE = "declineBrokeredTransaction_";
    private static final String WITHDRAW = "withdrawBrokeredTransaction_";
    private static final int MAX_BUTTON_ID_LENGTH = 100;

    public static boolean isEnabled(Game game) {
        return !game.getStoredValue(SETTING_KEY).isEmpty();
    }

    public static void setEnabled(Game game, boolean enabled) {
        if (enabled) {
            game.setStoredValue(SETTING_KEY, "on");
        } else {
            game.removeStoredValue(SETTING_KEY);
        }
    }

    public static boolean needsBroker(Game game, Player sender, Player receiver) {
        return isEnabled(game) && !game.isFowMode() && !TransactionHelper.canTheseTwoTransact(game, sender, receiver);
    }

    public static void offerBrokerChoice(Game game, Player sender, Player receiver) {
        Msg header = Msg.of("transaction.broker.notNeighbors")
                .with("player", Arg.player(sender, PlayerForm.REPRESENTATION))
                .with("target", Arg.player(receiver, PlayerForm.REPRESENTATION_NO_PING));
        sendBrokerChoice(game, sender, receiver, header);
    }

    private static void sendBrokerChoice(Game game, Player sender, Player receiver, Msg header) {
        SupportedLanguage lang = Lang.of(sender);
        List<List<Player>> routes = BrokerRoutes.find(game, sender, receiver).stream()
                .filter(route -> routeButtonId(receiver, route).length() <= MAX_BUTTON_ID_LENGTH)
                .toList();
        Msg choice = Msg.of(routes.isEmpty() ? "transaction.broker.noneAvailable" : "transaction.broker.choose")
                .with("target", Arg.player(receiver, PlayerForm.REPRESENTATION_NO_PING));
        String message = String.join(
                "\n",
                render(header, lang, game),
                render(choice, lang, game),
                render(Msg.of("transaction.broker.direct"), lang, game));

        List<Button> buttons = new ArrayList<>();
        for (List<Player> route : routes) {
            buttons.add(routeButton(receiver, route));
        }
        buttons.add(
                Buttons.gray(SEND_DIRECTLY + receiver.getColor(), Msg.of("transaction.broker.button.direct"), lang));
        buttons.add(Buttons.red(
                "endTransaction_" + sender.getColor() + "_" + receiver.getColor(),
                Msg.of("transaction.broker.button.cancel"),
                lang));
        MessageHelper.sendMessageToChannelWithButtons(sender.getCardsInfoThread(), message, buttons);
    }

    private static String routeButtonId(Player receiver, List<Player> route) {
        return CHOOSE_ROUTE
                + receiver.getColor()
                + route.stream().map(broker -> "_" + broker.getColor()).collect(Collectors.joining());
    }

    private static Button routeButton(Player receiver, List<Player> route) {
        String id = routeButtonId(receiver, route);
        String label = BrokerRoutes.label(route);
        if (route.size() == 1) {
            return Buttons.blue(id, label, route.getFirst().getFactionEmoji());
        }
        return Buttons.blue(id, label);
    }

    @ButtonHandler(CHOOSE_ROUTE)
    public static void requestBrokers(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        List<Player> named = playersNamedIn(game, buttonID.substring(CHOOSE_ROUTE.length()));
        if (named.size() < 2) return;
        Player receiver = named.getFirst();
        List<Player> brokers = named.subList(1, named.size());

        BrokeredTransaction transaction = startRequest(game, player, receiver, brokers);
        for (Player broker : brokers) {
            askBroker(game, transaction, broker);
        }

        SupportedLanguage senderLang = Lang.of(player);
        Msg requested = Msg.of(
                        brokers.size() == 1 ? "transaction.broker.requested" : "transaction.broker.requestedChain")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                .with("broker", Arg.player(brokers.getFirst(), PlayerForm.REPRESENTATION_NO_PING))
                .with("route", Arg.raw(BrokerRoutes.describe(brokers)))
                .with("target", Arg.player(receiver, PlayerForm.REPRESENTATION_NO_PING));
        List<Button> senderButtons = List.of(Buttons.red(
                WITHDRAW + receiver.getColor() + "_" + transaction.requestId(),
                Msg.of("transaction.broker.button.withdraw"),
                senderLang));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), requested, senderLang, game, senderButtons);
        ButtonHelper.deleteMessage(event);
    }

    private static void askBroker(Game game, BrokeredTransaction transaction, Player broker) {
        SupportedLanguage brokerLang = Lang.of(broker);
        List<Player> route = transaction.brokers(game);
        Msg request = Msg.of(route.size() == 1 ? "transaction.broker.request" : "transaction.broker.requestChain")
                .with("player", Arg.player(broker, PlayerForm.REPRESENTATION))
                .with("sender", Arg.player(transaction.sender(), PlayerForm.REPRESENTATION_NO_PING))
                .with("target", Arg.player(transaction.receiver(), PlayerForm.REPRESENTATION_NO_PING))
                .with("route", Arg.raw(BrokerRoutes.describe(route)))
                .with(
                        "offer",
                        Arg.raw(TransactionHelper.publicOfferText(
                                transaction.sender(), transaction.receiver(), game, brokerLang)));
        String answerId = transaction.sender().getColor() + "_"
                + transaction.receiver().getColor() + "_" + transaction.requestId();
        List<Button> buttons = List.of(
                Buttons.green(APPROVE + answerId, Msg.of("transaction.broker.button.approve"), brokerLang),
                Buttons.red(DECLINE + answerId, Msg.of("transaction.broker.button.decline"), brokerLang));
        MessageHelper.sendMessageToChannelWithButtons(broker.getCardsInfoThread(), request, brokerLang, game, buttons);
    }

    @ButtonHandler(SEND_DIRECTLY)
    public static void sendDirectly(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Player receiver = game.getPlayerFromColorOrFaction(buttonID.substring(SEND_DIRECTLY.length()));
        if (receiver == null) return;
        TransactionHelper.deliverOffer(game, player, receiver, event);
        TransactionHelper.checkTransactionLegality(game, receiver, player);
    }

    @ButtonHandler(APPROVE)
    public static void approve(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        BrokeredTransaction transaction = awaitingAnswerFrom(game, player, buttonID.substring(APPROVE.length()));
        if (transaction == null) {
            refuseStaleAnswer(event, game, player);
            return;
        }
        BrokeredTransaction approved = recordApproval(game, transaction, player);
        List<Player> waitingOn = approved.waitingOn(game);
        if (waitingOn.isEmpty()) {
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    player, aboutTransaction(Msg.of("transaction.broker.youApprovedLast"), player, approved));
            announceApproval(game, approved);
            TransactionHelper.deliverOffer(game, approved.sender(), approved.receiver(), event);
            return;
        }
        String waiting = describePlayers(waitingOn);
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                player,
                aboutTransaction(Msg.of("transaction.broker.youApproved"), player, approved)
                        .with("waiting", Arg.raw(waiting)));
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                approved.sender(),
                Msg.of("transaction.broker.partlyApproved")
                        .with("player", Arg.player(approved.sender(), PlayerForm.REPRESENTATION))
                        .with("broker", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                        .with("target", Arg.player(approved.receiver(), PlayerForm.REPRESENTATION_NO_PING))
                        .with("waiting", Arg.raw(waiting)));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(DECLINE)
    public static void decline(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        BrokeredTransaction transaction = awaitingAnswerFrom(game, player, buttonID.substring(DECLINE.length()));
        if (transaction == null) {
            refuseStaleAnswer(event, game, player);
            return;
        }
        game.removeStoredValue(pendingKey(transaction.sender(), transaction.receiver()));
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                player, aboutTransaction(Msg.of("transaction.broker.youDeclined"), player, transaction));
        for (Player otherBroker : transaction.brokers(game)) {
            if (otherBroker == player) continue;
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    otherBroker,
                    aboutTransaction(Msg.of("transaction.broker.declinedByOther"), otherBroker, transaction)
                            .with("broker", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING)));
        }
        Msg declined = Msg.of("transaction.broker.declined")
                .with("player", Arg.player(transaction.sender(), PlayerForm.REPRESENTATION))
                .with("broker", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                .with("target", Arg.player(transaction.receiver(), PlayerForm.REPRESENTATION_NO_PING));
        sendBrokerChoice(game, transaction.sender(), transaction.receiver(), declined);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(WITHDRAW)
    public static void withdraw(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        BrokeredTransaction transaction = requestedBy(game, player, buttonID.substring(WITHDRAW.length()));
        if (transaction == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(), Msg.of("transaction.broker.staleRequest"), Lang.of(player), game);
            ButtonHelper.deleteMessage(event);
            return;
        }
        game.removeStoredValue(pendingKey(player, transaction.receiver()));
        player.clearTransactionItemsWithPlayer(transaction.receiver());
        for (Player broker : transaction.brokers(game)) {
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    broker, aboutTransaction(Msg.of("transaction.broker.withdrawn"), broker, transaction));
        }
        ButtonHelper.deleteMessage(event);
    }

    private static void announceApproval(Game game, BrokeredTransaction transaction) {
        List<Player> route = transaction.brokers(game);
        Msg approved = Msg.of("transaction.broker.approved")
                .with("sender", Arg.player(transaction.sender(), PlayerForm.REPRESENTATION_NO_PING))
                .with("target", Arg.player(transaction.receiver(), PlayerForm.REPRESENTATION_NO_PING))
                .with("route", Arg.raw(BrokerRoutes.describe(route)))
                .with("count", route.size());
        MessageHelper.sendMessageToPlayerCardsInfoThread(transaction.sender(), approved);
        MessageHelper.sendMessageToPlayerCardsInfoThread(transaction.receiver(), approved);
        TextChannel tableTalk = game.getTableTalkChannel();
        if (tableTalk != null) {
            MessageHelper.sendMessageToChannel(tableTalk, approved, Lang.of(game), game);
        }
    }

    private static Msg aboutTransaction(Msg msg, Player recipient, BrokeredTransaction transaction) {
        return msg.with("player", Arg.player(recipient, PlayerForm.REPRESENTATION))
                .with("sender", Arg.player(transaction.sender(), PlayerForm.REPRESENTATION_NO_PING))
                .with("target", Arg.player(transaction.receiver(), PlayerForm.REPRESENTATION_NO_PING));
    }

    private static void refuseStaleAnswer(ButtonInteractionEvent event, Game game, Player broker) {
        MessageHelper.sendMessageToChannel(
                broker.getCardsInfoThread(), Msg.of("transaction.broker.stale"), Lang.of(broker), game);
        ButtonHelper.deleteMessage(event);
    }

    static BrokeredTransaction startRequest(Game game, Player sender, Player receiver, List<Player> brokers) {
        int requestId = NumberUtils.toInt(game.getStoredValue(REQUEST_COUNTER_KEY)) + 1;
        game.setStoredValue(REQUEST_COUNTER_KEY, String.valueOf(requestId));
        BrokeredTransaction transaction = new BrokeredTransaction(
                sender,
                receiver,
                requestId,
                brokers.stream().map(Player::getFaction).toList(),
                Set.of());
        game.setStoredValue(pendingKey(sender, receiver), transaction.encode());
        return transaction;
    }

    static BrokeredTransaction awaitingAnswerFrom(Game game, Player broker, String answerId) {
        String[] parts = answerId.split("_");
        if (parts.length != 3) return null;
        BrokeredTransaction transaction = pendingTransaction(
                game, game.getPlayerFromColorOrFaction(parts[0]), game.getPlayerFromColorOrFaction(parts[1]), parts[2]);
        if (transaction == null || !transaction.isWaitingOn(broker)) return null;
        return transaction;
    }

    static BrokeredTransaction requestedBy(Game game, Player sender, String withdrawId) {
        String[] parts = withdrawId.split("_");
        if (parts.length != 2) return null;
        return pendingTransaction(game, sender, game.getPlayerFromColorOrFaction(parts[0]), parts[1]);
    }

    static BrokeredTransaction recordApproval(Game game, BrokeredTransaction transaction, Player broker) {
        BrokeredTransaction approved = transaction.withApprovalFrom(broker);
        String key = pendingKey(transaction.sender(), transaction.receiver());
        if (approved.waitingOn(game).isEmpty()) {
            game.removeStoredValue(key);
        } else {
            game.setStoredValue(key, approved.encode());
        }
        return approved;
    }

    private static BrokeredTransaction pendingTransaction(Game game, Player sender, Player receiver, String requestId) {
        if (sender == null || receiver == null) return null;
        BrokeredTransaction transaction =
                BrokeredTransaction.decode(sender, receiver, game.getStoredValue(pendingKey(sender, receiver)));
        if (transaction == null || transaction.requestId() != NumberUtils.toInt(requestId, -1)) return null;
        return transaction;
    }

    static String pendingKey(Player sender, Player receiver) {
        return PENDING_KEY + "_" + sender.getFaction() + "_" + receiver.getFaction();
    }

    private static List<Player> playersNamedIn(Game game, String colors) {
        List<Player> players = Arrays.stream(colors.split("_"))
                .map(game::getPlayerFromColorOrFaction)
                .toList();
        return players.contains(null) ? List.of() : players;
    }

    private static String describePlayers(List<Player> players) {
        return players.stream()
                .map(player -> player.getRepresentation(false, false))
                .collect(Collectors.joining(", "));
    }

    private static String render(Msg msg, SupportedLanguage lang, Game game) {
        return Texts.getBean().render(msg, lang, game);
    }

    record BrokeredTransaction(
            Player sender, Player receiver, int requestId, List<String> brokerFactions, Set<String> approvals) {

        private static final String APPROVED_MARK = "+";

        boolean isWaitingOn(Player broker) {
            return brokerFactions.contains(broker.getFaction()) && !approvals.contains(broker.getFaction());
        }

        List<Player> brokers(Game game) {
            return brokerFactions.stream()
                    .map(game::getPlayerFromColorOrFaction)
                    .filter(Objects::nonNull)
                    .toList();
        }

        List<Player> waitingOn(Game game) {
            return brokers(game).stream()
                    .filter(broker -> !approvals.contains(broker.getFaction()))
                    .toList();
        }

        BrokeredTransaction withApprovalFrom(Player broker) {
            Set<String> updated = new LinkedHashSet<>(approvals);
            updated.add(broker.getFaction());
            return new BrokeredTransaction(sender, receiver, requestId, brokerFactions, Set.copyOf(updated));
        }

        String encode() {
            return requestId + "|"
                    + brokerFactions.stream()
                            .map(faction -> approvals.contains(faction) ? faction + APPROVED_MARK : faction)
                            .collect(Collectors.joining(","));
        }

        static BrokeredTransaction decode(Player sender, Player receiver, String stored) {
            String[] parts = stored.split("\\|");
            if (parts.length != 2 || !NumberUtils.isDigits(parts[0])) return null;
            List<String> brokers = new ArrayList<>();
            Set<String> approved = new LinkedHashSet<>();
            for (String entry : parts[1].split(",")) {
                String faction = entry.endsWith(APPROVED_MARK) ? entry.substring(0, entry.length() - 1) : entry;
                brokers.add(faction);
                if (entry.endsWith(APPROVED_MARK)) approved.add(faction);
            }
            return new BrokeredTransaction(
                    sender, receiver, Integer.parseInt(parts[0]), List.copyOf(brokers), Set.copyOf(approved));
        }
    }
}
