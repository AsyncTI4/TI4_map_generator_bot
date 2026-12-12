package ti4.service.transaction;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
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
import ti4.helpers.DisasterWatchHelper;
import ti4.helpers.TransactionHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.service.transaction.BetrayalReplay.Haul;

@UtilityClass
public class BrokeredTransactionService {

    private static final String SETTING_KEY = "brokeredTransactions";
    private static final String PENDING_KEY = "pendingTransactionBroker";
    private static final String REQUEST_COUNTER_KEY = "brokeredTransactionRequests";
    private static final String CHOOSE_ROUTE = "brokerTransactionVia_";
    private static final String SEND_DIRECTLY = "sendOfferDirectly_";
    private static final String APPROVE = "approveBrokeredTransaction_";
    private static final String DECLINE = "declineBrokeredTransaction_";
    private static final String BETRAY = "betrayBrokeredTransaction_";
    private static final String BETRAY_EMOJI = "🗡️";
    private static final Set<String> TERMS_NOT_GOODS = Set.of("SendDebt", "ClearDebt", "details");
    private static final int MAX_BUTTON_ID_LENGTH = 100;
    private static final String PROMISSORY_NOTES = "PNs";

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
        Optional<PromissoryNoteModel> playAreaNote = noteBoundForPlayArea(game, sender, receiver);
        boolean relayable = BrokeredSettlement.canRelay(sender, receiver);
        List<List<Player>> routes = playAreaNote.isPresent() || !relayable
                ? List.of()
                : BrokerRoutes.find(game, sender, receiver).stream()
                        .filter(route -> routeButtonId(receiver, route).length() <= MAX_BUTTON_ID_LENGTH)
                        .toList();
        Msg choice = playAreaNote
                .map(note -> Msg.of("transaction.broker.playAreaNote").with("note", Arg.raw(note.getName())))
                .orElseGet(() -> relayable
                        ? Msg.of(routes.isEmpty() ? "transaction.broker.noneAvailable" : "transaction.broker.choose")
                                .with("target", Arg.player(receiver, PlayerForm.REPRESENTATION_NO_PING))
                        : Msg.of("transaction.broker.unrelayable"));
        String message = render(header, lang, game) + "\n" + render(choice, lang, game);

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
        return Buttons.blue(routeButtonId(receiver, route), BrokerRoutes.label(route));
    }

    @ButtonHandler(CHOOSE_ROUTE)
    public static void requestBrokers(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        List<Player> named = playersNamedIn(game, buttonID.substring(CHOOSE_ROUTE.length()));
        if (named.size() < 2) return;
        Player receiver = named.getFirst();
        List<Player> brokers = named.subList(1, named.size());

        startRequest(game, player, receiver, brokers);
        TransactionHelper.deliverOffer(game, player, receiver, event);

        Msg requested = Msg.of(
                        brokers.size() == 1 ? "transaction.broker.requested" : "transaction.broker.requestedChain")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                .with("broker", Arg.player(brokers.getFirst(), PlayerForm.REPRESENTATION_NO_PING))
                .with("route", Arg.raw(BrokerRoutes.describe(brokers)))
                .with("target", Arg.player(receiver, PlayerForm.REPRESENTATION_NO_PING));
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, requested);
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                receiver,
                Msg.of("transaction.broker.incoming")
                        .with("sender", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                        .with("route", Arg.raw(BrokerRoutes.describe(brokers)))
                        .with("count", brokers.size()));
    }

    public static boolean holdForBrokers(Game game, Player sender, Player receiver) {
        BrokeredTransaction pending =
                BrokeredTransaction.decode(sender, receiver, game.getStoredValue(pendingKey(sender, receiver)));
        if (pending == null) return false;
        if (!needsBroker(game, sender, receiver)) {
            game.removeStoredValue(pendingKey(sender, receiver));
            return false;
        }
        if (pending.accepted()) return true;
        BrokeredTransaction accepted = markAccepted(game, pending);
        String waiting = describePlayers(accepted.brokers(game));
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                sender,
                aboutTransaction(Msg.of("transaction.broker.accepted"), sender, accepted)
                        .with("waiting", Arg.raw(waiting)));
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                receiver,
                aboutTransaction(Msg.of("transaction.broker.youAccepted"), receiver, accepted)
                        .with("waiting", Arg.raw(waiting)));
        for (Player broker : accepted.brokers(game)) {
            askBroker(game, accepted, broker);
        }
        return true;
    }

    public static void drop(Game game, Player sender, Player receiver) {
        String key = pendingKey(sender, receiver);
        BrokeredTransaction pending = BrokeredTransaction.decode(sender, receiver, game.getStoredValue(key));
        game.removeStoredValue(key);
        if (pending == null || !pending.accepted()) return;
        for (Player broker : pending.waitingOn(game)) {
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    broker, aboutTransaction(Msg.of("transaction.broker.withdrawn"), broker, pending));
        }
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
        List<Button> buttons = new ArrayList<>(List.of(
                Buttons.green(APPROVE + answerId, Msg.of("transaction.broker.button.approve"), brokerLang),
                Buttons.red(DECLINE + answerId, Msg.of("transaction.broker.button.decline"), brokerLang)));
        if (!sidesWithGoods(transaction).isEmpty()) {
            buttons.add(Buttons.gray(
                    BETRAY + answerId, Msg.of("transaction.broker.button.betray"), brokerLang, BETRAY_EMOJI));
        }
        MessageHelper.sendMessageToChannelWithButtons(broker.getCardsInfoThread(), request, brokerLang, game, buttons);
    }

    static List<Player> sidesWithGoods(BrokeredTransaction transaction) {
        return transaction.sides().stream()
                .filter(side -> !goodsFrom(transaction, side).isEmpty())
                .toList();
    }

    static List<String> goodsFrom(BrokeredTransaction transaction, Player side) {
        String prefix = "sending" + side.getFaction() + "_receiving"
                + transaction.otherSide(side).getFaction() + "_";
        return transaction.sender().getTransactionItemsWithPlayer(transaction.receiver()).stream()
                .filter(item -> item.startsWith(prefix))
                .filter(item -> !TERMS_NOT_GOODS.contains(
                        item.substring(prefix.length()).split("_")[0]))
                .toList();
    }

    @ButtonHandler(SEND_DIRECTLY)
    public static void sendDirectly(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Player receiver = game.getPlayerFromColorOrFaction(buttonID.substring(SEND_DIRECTLY.length()));
        if (receiver == null) return;
        game.removeStoredValue(pendingKey(player, receiver));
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
        if (settleBetrayals(event, game, approved)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        List<Player> waitingOn = approved.waitingOn(game);
        if (waitingOn.isEmpty()) {
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    player, aboutTransaction(Msg.of("transaction.broker.youApprovedLast"), player, approved));
            announceApproval(game, approved);
            BrokeredSettlement.settle(game, approved.sender(), approved.brokers(game), approved.receiver(), event);
            ButtonHelper.deleteMessage(event);
            return;
        }
        String waiting = describePlayers(waitingOn);
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                player,
                aboutTransaction(Msg.of("transaction.broker.youApproved"), player, approved)
                        .with("waiting", Arg.raw(waiting)));
        for (Player side : List.of(approved.sender(), approved.receiver())) {
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    side,
                    aboutTransaction(Msg.of("transaction.broker.partlyApproved"), side, approved)
                            .with("broker", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                            .with("waiting", Arg.raw(waiting)));
        }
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
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                transaction.receiver(),
                aboutTransaction(Msg.of("transaction.broker.declinedToReceiver"), transaction.receiver(), transaction)
                        .with("broker", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING)));
        Msg declined = Msg.of("transaction.broker.declined")
                .with("player", Arg.player(transaction.sender(), PlayerForm.REPRESENTATION))
                .with("broker", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                .with("target", Arg.player(transaction.receiver(), PlayerForm.REPRESENTATION_NO_PING));
        sendBrokerChoice(game, transaction.sender(), transaction.receiver(), declined);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(BETRAY)
    public static void betray(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        BrokeredTransaction transaction = awaitingAnswerFrom(game, player, buttonID.substring(BETRAY.length()));
        if (transaction == null || sidesWithGoods(transaction).isEmpty()) {
            refuseStaleAnswer(event, game, player);
            return;
        }
        BrokeredTransaction plotted = recordBetrayal(game, transaction, player);
        ButtonHelper.deleteMessage(event);
        if (settleBetrayals(event, game, plotted)) return;
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                player, aboutTransaction(Msg.of("transaction.broker.youPlotted"), player, plotted));
    }

    private static boolean settleBetrayals(ButtonInteractionEvent event, Game game, BrokeredTransaction transaction) {
        if (transaction.betrayals().isEmpty() || !transaction.everyBrokerAnswered()) return false;
        List<Haul> hauls = firstHauls(game, transaction);
        if (hauls.isEmpty()) return false;
        game.removeStoredValue(pendingKey(transaction.sender(), transaction.receiver()));
        Map<Player, Player> keeperBySide = new HashMap<>();
        hauls.forEach(haul -> keeperBySide.put(haul.betrayed(), haul.betrayer()));
        BrokeredSettlement.settleBetrayed(
                game, transaction.sender(), transaction.brokers(game), transaction.receiver(), keeperBySide, event);
        announceBetrayals(game, transaction, hauls);
        return true;
    }

    static List<Haul> firstHauls(Game game, BrokeredTransaction transaction) {
        List<Player> chain = new ArrayList<>();
        chain.add(transaction.sender());
        chain.addAll(transaction.brokers(game));
        chain.add(transaction.receiver());
        List<Player> betrayers = transaction.betrayers(game);
        List<Player> sides = sidesWithGoods(transaction);
        List<Player> turnCycle = turnCycle(game);
        List<Haul> hauls = BetrayalReplay.firstHauls(
                chain,
                betrayers,
                sides,
                turnCycle.stream().filter(player -> !player.isPassed()).toList());
        return hauls.isEmpty() ? BetrayalReplay.firstHauls(chain, betrayers, sides, turnCycle) : hauls;
    }

    static List<Player> turnCycle(Game game) {
        List<Player> order = game.getActionPhaseTurnOrder();
        if (order.isEmpty()) order = new ArrayList<>(game.getRealPlayers());
        Player active = game.getActivePlayer();
        int start = Math.max(0, order.indexOf(active));
        List<Player> cycle = new ArrayList<>(order.subList(start, order.size()));
        cycle.addAll(order.subList(0, start));
        return cycle;
    }

    private static void announceBetrayals(Game game, BrokeredTransaction transaction, List<Haul> hauls) {
        for (Haul haul : hauls) {
            Msg betrayedLine = aboutHaul(Msg.of("transaction.broker.betrayed"), transaction, haul)
                    .with("betrayed", Arg.player(haul.betrayed(), PlayerForm.REPRESENTATION));
            MessageHelper.sendMessageToChannel(
                    haul.betrayed().getCorrectChannel(), betrayedLine, Lang.forCorrectChannel(haul.betrayed()), game);
            Msg watchLine = aboutHaul(Msg.of("transaction.broker.betrayedWatch"), transaction, haul)
                    .with("game", Arg.raw(game.getName()));
            DisasterWatchHelper.sendMessageInDisasterWatch(game, render(watchLine, SupportedLanguage.EN, game));
        }
        String betrayers =
                describePlayers(hauls.stream().map(Haul::betrayer).distinct().toList());
        List<Player> robbed = hauls.stream().map(Haul::betrayed).toList();
        for (Player side : transaction.sides()) {
            if (robbed.contains(side)) continue;
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    side,
                    aboutTransaction(Msg.of("transaction.broker.betrayedOtherSide"), side, transaction)
                            .with("betrayer", Arg.raw(betrayers)));
        }
        for (Player broker : transaction.brokers(game)) {
            if (hauls.stream().anyMatch(haul -> haul.betrayer() == broker)) continue;
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    broker,
                    aboutTransaction(Msg.of("transaction.broker.betrayedOff"), broker, transaction)
                            .with("betrayer", Arg.raw(betrayers)));
        }
    }

    private static Msg aboutHaul(Msg msg, BrokeredTransaction transaction, Haul haul) {
        return msg.with("betrayed", Arg.player(haul.betrayed(), PlayerForm.REPRESENTATION_NO_PING))
                .with("betrayer", Arg.player(haul.betrayer(), PlayerForm.REPRESENTATION_NO_PING))
                .with("other", Arg.player(transaction.otherSide(haul.betrayed()), PlayerForm.REPRESENTATION_NO_PING));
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
                Set.of(),
                Set.of(),
                false);
        game.setStoredValue(pendingKey(sender, receiver), transaction.encode());
        return transaction;
    }

    static BrokeredTransaction awaitingAnswerFrom(Game game, Player broker, String answerId) {
        String[] parts = answerId.split("_");
        if (parts.length != 3) return null;
        BrokeredTransaction transaction = pendingTransaction(
                game, game.getPlayerFromColorOrFaction(parts[0]), game.getPlayerFromColorOrFaction(parts[1]), parts[2]);
        if (transaction == null || !transaction.accepted() || !transaction.isWaitingOn(broker)) return null;
        return transaction;
    }

    static BrokeredTransaction markAccepted(Game game, BrokeredTransaction transaction) {
        BrokeredTransaction accepted = transaction.withAcceptance();
        game.setStoredValue(pendingKey(transaction.sender(), transaction.receiver()), accepted.encode());
        return accepted;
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

    static BrokeredTransaction recordBetrayal(Game game, BrokeredTransaction transaction, Player broker) {
        BrokeredTransaction plotted = transaction.withBetrayalFrom(broker);
        game.setStoredValue(pendingKey(transaction.sender(), transaction.receiver()), plotted.encode());
        return plotted;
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

    static Optional<PromissoryNoteModel> noteBoundForPlayArea(Game game, Player sender, Player receiver) {
        return sender.getTransactionItemsWithPlayer(receiver).stream()
                .map(item -> promissoryNoteIn(game, item))
                .flatMap(Optional::stream)
                .filter(PromissoryNoteModel::isPlayedDirectlyToPlayArea)
                .findFirst();
    }

    private static Optional<PromissoryNoteModel> promissoryNoteIn(Game game, String item) {
        String[] parts = item.split("_", 4);
        if (parts.length < 4 || !PROMISSORY_NOTES.equals(parts[2]) || parts[3].startsWith("generic")) {
            return Optional.empty();
        }
        Player holder = game.getPlayerFromColorOrFaction(parts[0].substring("sending".length()));
        if (holder == null) return Optional.empty();
        return promissoryNoteAlias(holder, parts[3]).map(Mapper::getPromissoryNote);
    }

    private static Optional<String> promissoryNoteAlias(Player holder, String detail) {
        if (!NumberUtils.isDigits(detail)) return Optional.of(detail.replace("fin9", "_"));
        int index = Integer.parseInt(detail);
        return holder.getPromissoryNotes().entrySet().stream()
                .filter(note -> note.getValue() == index)
                .map(Map.Entry::getKey)
                .findFirst();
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
            Player sender,
            Player receiver,
            int requestId,
            List<String> brokerFactions,
            Set<String> approvals,
            Set<String> betrayals,
            boolean accepted) {

        private static final String APPROVED_MARK = "+";
        private static final String BETRAYED_MARK = "~";
        private static final String ACCEPTED_MARK = "!";

        boolean isWaitingOn(Player broker) {
            String faction = broker.getFaction();
            return brokerFactions.contains(faction) && !approvals.contains(faction) && !betrayals.contains(faction);
        }

        boolean everyBrokerAnswered() {
            return brokerFactions.stream()
                    .allMatch(faction -> approvals.contains(faction) || betrayals.contains(faction));
        }

        List<Player> sides() {
            return List.of(sender, receiver);
        }

        Player otherSide(Player side) {
            return side == sender ? receiver : sender;
        }

        List<Player> brokers(Game game) {
            return playersOf(game, brokerFactions);
        }

        List<Player> betrayers(Game game) {
            return playersOf(
                    game, brokerFactions.stream().filter(betrayals::contains).toList());
        }

        List<Player> waitingOn(Game game) {
            return brokers(game).stream()
                    .filter(broker -> !approvals.contains(broker.getFaction()))
                    .toList();
        }

        BrokeredTransaction withApprovalFrom(Player broker) {
            Set<String> updated = new LinkedHashSet<>(approvals);
            updated.add(broker.getFaction());
            return new BrokeredTransaction(
                    sender, receiver, requestId, brokerFactions, Set.copyOf(updated), betrayals, accepted);
        }

        BrokeredTransaction withBetrayalFrom(Player broker) {
            Set<String> updated = new LinkedHashSet<>(betrayals);
            updated.add(broker.getFaction());
            return new BrokeredTransaction(
                    sender, receiver, requestId, brokerFactions, approvals, Set.copyOf(updated), accepted);
        }

        BrokeredTransaction withAcceptance() {
            return new BrokeredTransaction(sender, receiver, requestId, brokerFactions, approvals, betrayals, true);
        }

        String encode() {
            return requestId + (accepted ? ACCEPTED_MARK : "") + "|"
                    + brokerFactions.stream().map(this::encodeBroker).collect(Collectors.joining(","));
        }

        private String encodeBroker(String faction) {
            if (approvals.contains(faction)) return faction + APPROVED_MARK;
            if (betrayals.contains(faction)) return faction + BETRAYED_MARK;
            return faction;
        }

        static BrokeredTransaction decode(Player sender, Player receiver, String stored) {
            String[] parts = stored.split("\\|");
            if (parts.length != 2) return null;
            boolean accepted = parts[0].endsWith(ACCEPTED_MARK);
            String id = accepted ? parts[0].substring(0, parts[0].length() - 1) : parts[0];
            if (!NumberUtils.isDigits(id)) return null;
            List<String> brokers = new ArrayList<>();
            Set<String> approved = new LinkedHashSet<>();
            Set<String> betrayed = new LinkedHashSet<>();
            for (String entry : parts[1].split(",")) {
                if (entry.endsWith(APPROVED_MARK)) {
                    approved.add(withoutMark(entry));
                    brokers.add(withoutMark(entry));
                } else if (entry.endsWith(BETRAYED_MARK)) {
                    betrayed.add(withoutMark(entry));
                    brokers.add(withoutMark(entry));
                } else {
                    brokers.add(entry);
                }
            }
            return new BrokeredTransaction(
                    sender,
                    receiver,
                    Integer.parseInt(id),
                    List.copyOf(brokers),
                    Set.copyOf(approved),
                    Set.copyOf(betrayed),
                    accepted);
        }

        private static String withoutMark(String entry) {
            return entry.substring(0, entry.length() - 1);
        }

        private static List<Player> playersOf(Game game, List<String> factions) {
            return factions.stream()
                    .map(game::getPlayerFromColorOrFaction)
                    .filter(Objects::nonNull)
                    .toList();
        }
    }
}
