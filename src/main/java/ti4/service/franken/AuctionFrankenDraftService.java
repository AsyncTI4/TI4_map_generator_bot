package ti4.service.franken;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.container.Container;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.modals.Modal;
import net.dv8tion.jda.api.requests.restaction.ThreadChannelAction;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.draft.AuctionFrankenDrazDraft;
import ti4.draft.BagDraftEventRecorder;
import ti4.draft.DraftCategory;
import ti4.draft.DraftItem;
import ti4.draft.FrankenDraft;
import ti4.draft.FrankenDrazDraft;
import ti4.draft.items.FactionDraftItem;
import ti4.draft.items.MonumentDraftItem;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.DiceHelper;
import ti4.helpers.RandomHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.message.TaggedMessages;
import ti4.message.componentsV2.MessageV2Builder;
import ti4.model.DraftErrataModel;
import ti4.model.Mapper;
import ti4.service.fow.GMService;

@UtilityClass
public class AuctionFrankenDraftService {

    public static final String ACTION_PREFIX = "auctionDraft";
    public static final String BID_MODAL = "auctionDraftBid";
    private static final String PREFIX = "auctionDraft.";
    private static final int STARTING_VOTES = 30;
    private static final int STARTING_BANS = 1;
    private static final int STARTING_MULLIGANS = 1;
    private static final int EXTRA_COMPONENTS = 2;

    public void configure(Game game, int votes, int bans, int mulligans, int extraComponents) {
        set(game, "setting.votes", String.valueOf(votes));
        set(game, "setting.bans", String.valueOf(bans));
        set(game, "setting.mulligans", String.valueOf(mulligans));
        set(game, "setting.extra", String.valueOf(extraComponents));
    }

    public void start(Game game) {
        clear(game);
        snapshotCategoryLimits(game);
        List<Player> players = new ArrayList<>(game.getRealPlayers());
        if (players.isEmpty()) return;
        int first = RandomHelper.current().nextInt(players.size());
        Collections.rotate(players, -first);
        setList(game, "players", players.stream().map(Player::getFaction).toList());
        set(game, "phase", "nominate");
        set(game, "nomination", "1");
        set(game, "nominator", players.getFirst().getFaction());
        for (Player player : players) {
            set(game, playerKey("votes", player), String.valueOf(getSetting(game, "votes", STARTING_VOTES)));
            set(game, playerKey("bans", player), String.valueOf(getSetting(game, "bans", STARTING_BANS)));
            set(
                    game,
                    playerKey("mulligans", player),
                    String.valueOf(getSetting(game, "mulligans", STARTING_MULLIGANS)));
        }
        BagDraftEventRecorder.recordAuctionStarted(
                game,
                players,
                Map.of(
                        "votes", getSetting(game, "votes", STARTING_VOTES),
                        "bans", getSetting(game, "bans", STARTING_BANS),
                        "mulligans", getSetting(game, "mulligans", STARTING_MULLIGANS),
                        "extra", getSetting(game, "extra", EXTRA_COMPONENTS)));
        createDraftedComponentsThread(game);
        MessageHelper.sendMessageToChannel(auctionChannel(game), "# " + game.getPing() + " Auction Draft has started.");
        MessageHelper.sendMessageToChannel(
                auctionChannel(game),
                "__Auction Draft__\n"
                        + "Each round, the nominator chooses a component category. They may keep the offered pool, ban one component and replace it, or mulligan the whole pool.\n"
                        + "Everyone then privately bids from their remaining votes to determine the pick order. Players draft one component in that order, then a new nominator begins the next round.\n"
                        + "Your votes, ban, and mulligan are shared across the whole draft. You may rank components for auto-pick in your `#cards-info` thread.");
        MessageHelper.sendMessageToChannel(
                auctionChannel(game), players.getFirst().getRepresentationNoPing() + " is the first nominator.");
        replaceAuctionCardsInfoForPlayers(game, () -> {
            sendDraftStartWarnings(game);
            sendNominationPrompt(game);
        });
    }

    public void nominate(
            Game game, Player player, ButtonInteractionEvent event, int nomination, DraftCategory category) {
        if (!canNominate(game, category)) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "That category cannot be nominated again.");
            return;
        }
        List<DraftItem> pool = drawPool(game, category, getPoolSize(game, category), Set.of());
        if (pool.isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "There are not enough eligible components in that category.");
            return;
        }
        set(game, "category", category.name());
        setList(game, "pool", aliases(pool));
        setList(game, "setAside", List.of());
        set(game, "nominator", player.getFaction());
        set(game, "phase", "review");
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(auctionLogChannel(game), remainingCategoriesSummary(game, category));
        if (category == DraftCategory.DRAFTORDER
                || (number(game, playerKey("bans", player)) == 0
                        && number(game, playerKey("mulligans", player)) == 0)) {
            if (category == DraftCategory.DRAFTORDER) {
                MessageHelper.sendMessageToChannel(
                        auctionLogChannel(game),
                        Msg.of("setup.auctionFrankenDraft.tablePositionsCannotBeBanned")
                                .build(game));
            } else {
                MessageHelper.sendMessageToChannel(
                        auctionLogChannel(game),
                        player.getRepresentationNoPing() + " has no bans or mulligans remaining, so the pool is kept.");
            }
            beginBidding(game);
            return;
        }
        sendReviewPrompts(game);
    }

    public void review(
            Game game, Player player, ButtonInteractionEvent event, int nomination, String action, String alias) {
        if (!isCurrent(game, "review", nomination)) return;
        if (category(game) == DraftCategory.DRAFTORDER) return;
        if ("ban".equals(action)) {
            if (number(game, playerKey("bans", player)) < 1 || !pool(game).contains(alias)) return;
            DraftItem item = DraftItem.generateFromAlias(alias);
            addToList(game, "removed", alias);
            set(game, playerKey("bans", player), String.valueOf(number(game, playerKey("bans", player)) - 1));
            replaceBannedItem(game, alias);
            MessageHelper.sendMessageToChannel(
                    auctionLogChannel(game),
                    player.getRepresentationNoPing() + " used a ban on " + item.getTitle(game) + ".");
        } else if ("mulligan".equals(action)) {
            if (number(game, playerKey("mulligans", player)) < 1) return;
            set(game, playerKey("mulligans", player), String.valueOf(number(game, playerKey("mulligans", player)) - 1));
            List<String> oldPool = pool(game);
            setList(game, "setAside", oldPool);
            List<DraftItem> replacement = drawPool(game, category(game), oldPool.size(), new LinkedHashSet<>(oldPool));
            if (replacement.size() == oldPool.size()) {
                setList(game, "pool", aliases(replacement));
            }
            MessageHelper.sendMessageToChannel(
                    auctionLogChannel(game),
                    player.getRepresentationNoPing() + " used a mulligan on the " + auctionCategoryTitle(game)
                            + " pool.\n" + poolItemsDescription(game, oldPool));
        } else if (!"pass".equals(action)) {
            return;
        }
        ButtonHelper.deleteMessage(event);
        beginBidding(game);
    }

    public void showBidModal(Game game, Player player, ButtonInteractionEvent event, int nomination) {
        if (!isCurrent(game, "bid", nomination)) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "This bidding prompt is no longer current.");
            return;
        }
        if (locked(game).contains(player.getFaction())) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "Your bids are already locked.");
            return;
        }
        int votes = number(game, playerKey("votes", player));
        TextInput first = bidInput("first", "First-choice bid", votes);
        TextInput second = optionalBidInput("second", "Second-choice bid", votes);
        TextInput third = optionalBidInput("third", "Later-choice bid", votes);
        Modal modal = Modal.create(BID_MODAL + ";" + nomination, "Auction Bids")
                .addComponents(
                        Label.of("First pick", first), Label.of("Second pick", second), Label.of("Later pick", third))
                .build();
        event.replyModal(modal).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public void toggleAutoPick(Game game, Player player, ButtonInteractionEvent event, int nomination) {
        if (!isCurrent(game, "bid", nomination)) return;
        String key = playerKey("auto", player);
        boolean enabled = !"true".equals(value(game, key));
        set(game, key, Boolean.toString(enabled));
        MessageHelper.sendEphemeralMessageToEventChannel(
                event,
                enabled
                        ? "You will automatically take the first remaining component in the pool."
                        : "Auto-pick disabled.");
    }

    public void submitZeroBid(Game game, Player player, ButtonInteractionEvent event, int nomination) {
        if (!isCurrent(game, "bid", nomination) || number(game, playerKey("votes", player)) != 0) return;
        set(game, playerKey("bids", player), "0,0,0");
        addToList(game, "locked", player.getFaction());
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendEphemeralMessageToEventChannel(event, "Your bids are locked at 0 / 0 / 0.");
        sendBidSubmissionStatus(game);
        if (locked(game).containsAll(playerIds(game))) resolveBids(game);
    }

    public void confirmFinalBid(Game game, Player player, ButtonInteractionEvent event, int nomination) {
        if (!isCurrent(game, "bid", nomination)
                || !isFinalNomination(game)
                || locked(game).contains(player.getFaction())) return;
        int votes = number(game, playerKey("votes", player));
        set(game, playerKey("bids", player), votes + ",0,0");
        addToList(game, "locked", player.getFaction());
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendEphemeralMessageToEventChannel(event, "Your bids are locked at " + votes + " / 0 / 0.");
        sendBidSubmissionStatus(game);
        if (locked(game).containsAll(playerIds(game))) resolveBids(game);
    }

    public void resetFinalBid(Game game, Player player, ButtonInteractionEvent event, int nomination) {
        if (!isCurrent(game, "bid", nomination)
                || !isFinalNomination(game)
                || locked(game).contains(player.getFaction())) return;
        set(game, playerKey("bids", player), "");
        MessageHelper.editMessageWithButtons(
                event,
                "Your automatic bid has been reset. Submit your bids manually after ranking your choices.",
                List.of(Buttons.green(
                        player.factionButtonChecker() + ACTION_PREFIX + "~MDL;bid;" + nomination,
                        "Submit Private Bids")));
    }

    public void rank(Game game, Player player, ButtonInteractionEvent event, int nomination, String alias) {
        if (!isCurrent(game, "bid", nomination)
                || locked(game).contains(player.getFaction())
                || !pool(game).contains(alias)) {
            return;
        }
        String key = playerKey("rank", player);
        List<String> rankings = list(game, key);
        if (rankings.contains(alias)) return;
        rankings.add(alias);
        setList(game, key, rankings);
        MessageHelper.editMessageWithButtons(
                event, rankedComponentsMessage(rankings), rankButtons(game, player, nomination));
    }

    public void resetRankings(Game game, Player player, ButtonInteractionEvent event, int nomination) {
        if (!isCurrent(game, "bid", nomination) || locked(game).contains(player.getFaction())) return;
        set(game, playerKey("rank", player), "");
        MessageHelper.editMessageWithButtons(event, rankingPromptMessage(), rankButtons(game, player, nomination));
    }

    public void showDraftedComponents(Game game, Player player, ButtonInteractionEvent event) {
        if (event.getMessageChannel().equals(player.getCardsInfoThread())) {
            sendDraftedComponentCategories(game, player);
            return;
        }
        ThreadChannel thread = draftedComponentsThread(game);
        if (thread == null && event.getMessageChannel() instanceof ThreadChannel eventThread) thread = eventThread;
        if (thread == null) return;
        refreshDraftedComponentsLedger(game, thread);
    }

    public void submitBid(Game game, Player player, ModalInteractionEvent event, int nomination) {
        if (!isCurrent(game, "bid", nomination)) {
            respondToBidSubmission(event, "This bidding prompt is no longer current.");
            return;
        }
        if (locked(game).contains(player.getFaction())) {
            respondToBidSubmission(event, "Your bids are already locked.");
            return;
        }
        int votes = number(game, playerKey("votes", player));
        Integer first = bid(event, "first", votes);
        Integer second = optionalBid(event, "second", votes);
        Integer third = optionalBid(event, "third", votes);
        if (first == null || second == null || third == null) {
            respondToBidSubmission(event, "Each bid must be a whole number from 0 to " + votes + ".");
            return;
        }
        set(game, playerKey("bids", player), first + "," + second + "," + third);
        addToList(game, "locked", player.getFaction());
        respondToBidSubmission(event, "Your bids are locked.");
        sendBidSubmissionStatus(game);
        if (locked(game).containsAll(playerIds(game))) resolveBids(game);
    }

    private void respondToBidSubmission(ModalInteractionEvent event, String message) {
        event.getHook().setEphemeral(true).sendMessage(message).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public void pick(Game game, Player player, ButtonInteractionEvent event, int nomination, String alias) {
        if (!pool(game).contains(alias)) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "That component is no longer available.");
            return;
        }
        set(game, "picker", player.getFaction());
        completePick(game, player, alias, "BUTTON");
        ButtonHelper.deleteMessage(event);
        advancePick(game, event);
    }

    private void completePick(Game game, Player player, String alias, String source) {
        DraftItem item = DraftItem.generateFromAlias(alias);
        player.getDraftHand().Contents.add(item);
        List<String> pool = pool(game);
        List<String> offered = List.copyOf(pool);
        pool.remove(alias);
        setList(game, "pool", pool);
        addToList(game, "removed", alias);
        addToList(game, playerKey("drafted", player), alias);
        addToList(game, "picked", player.getFaction());
        int price = number(game, "price." + player.getFaction());
        int votesRemaining = number(game, playerKey("votes", player)) - price;
        set(game, playerKey("votes", player), String.valueOf(votesRemaining));
        BagDraftEventRecorder.recordPick(
                game,
                player,
                item,
                source,
                Map.of(
                        "price",
                        price,
                        "votesRemaining",
                        votesRemaining,
                        "nomination",
                        currentNomination(game),
                        "offered",
                        offered));
        GameManager.save(game, "Auction draft pick");
        String draftedMessage = player.getRepresentationNoPing() + " drafted " + item.getTitle(game) + ".";
        MessageHelper.sendMessageToChannel(auctionChannel(game), draftedMessage);
        updateDraftStatus(game);
    }

    private void advancePick(Game game, GenericInteractionCreateEvent event) {
        List<String> order = list(game, "order");
        int pickIndex = order.indexOf(value(game, "picker")) + 1;
        if (pickIndex == 0) pickIndex = number(game, "pickIndex") + 1;
        set(game, "pickIndex", String.valueOf(pickIndex));
        if (pickIndex >= order.size()) {
            finishNomination(game, event);
            return;
        }
        Player nextPicker = player(game, order.get(pickIndex));
        if (nextPicker == null) return;
        set(game, "picker", nextPicker.getFaction());
        sendPickPrompt(game);
    }

    private TextInput bidInput(String id, String label, int votes) {
        return TextInput.create(id, TextInputStyle.SHORT)
                .setPlaceholder("0 to " + votes)
                .setRequired(true)
                .setMaxLength(String.valueOf(votes).length())
                .build();
    }

    private TextInput optionalBidInput(String id, String label, int votes) {
        return TextInput.create(id, TextInputStyle.SHORT)
                .setPlaceholder("0 to " + votes + " (defaults to 0)")
                .setRequired(false)
                .setMaxLength(String.valueOf(votes).length())
                .build();
    }

    private Integer bid(ModalInteractionEvent event, String id, int maximum) {
        try {
            if (event.getValue(id) == null) return null;
            int result = Integer.parseInt(event.getValue(id).getAsString());
            return result >= 0 && result <= maximum ? result : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer optionalBid(ModalInteractionEvent event, String id, int maximum) {
        return event.getValue(id) == null || event.getValue(id).getAsString().isBlank() ? 0 : bid(event, id, maximum);
    }

    private void beginBidding(Game game) {
        set(game, "phase", "bid");
        set(game, "locked", "");
        set(game, "bidStatusMessage", "");
        boolean finalNomination = isFinalNomination(game);
        for (Player player : players(game)) {
            set(
                    game,
                    playerKey("bids", player),
                    finalNomination ? number(game, playerKey("votes", player)) + ",0,0" : "");
            set(game, playerKey("rank", player), "");
            set(game, playerKey("auto", player), "false");
        }
        int nomination = currentNomination(game);
        sendPoolToActionsChannel(game);
        replaceAuctionCardsInfoForPlayers(game, () -> sendBiddingPrompts(game, nomination));
    }

    private void sendBiddingPrompts(Game game, int nomination) {
        if (!isCurrent(game, "bid", nomination)) return;
        for (Player player : players(game)) {
            sendComponentDisplays(player.getCardsInfoThread(), game, player, pool(game));
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("setup.auctionFrankenDraft.optionallyRankComponentsAutoPick")
                            .build(game),
                    rankButtons(game, player, nomination));
            MessageHelper.sendMessageToChannelWithButton(
                    player.getCardsInfoThread(),
                    Msg.of("setup.auctionFrankenDraft.mayBotSelectFirstRemaining")
                            .build(game),
                    Buttons.gray(
                            player.factionButtonChecker() + ACTION_PREFIX + ";auto;" + nomination, "Toggle Auto-pick"));
            if (isFinalNomination(game)) {
                int votes = number(game, playerKey("votes", player));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        player.getPing() + ", this is the final nomination. Your remaining " + votes
                                + " votes are automatically placed in your first-choice bid; your other bids are 0."
                                + " Confirm that bid, or reset it to enter your bids manually."
                                + "\n-# Rank your choices or toggle auto-pick before submitting.",
                        List.of(
                                Buttons.green(
                                        player.factionButtonChecker() + ACTION_PREFIX + ";finalBid;" + nomination,
                                        "Confirm Automatic Bid"),
                                Buttons.gray(
                                        player.factionButtonChecker() + ACTION_PREFIX + ";resetFinalBid;" + nomination,
                                        "Reset Bid and Enter Manually")));
            } else if (number(game, playerKey("votes", player)) == 0) {
                MessageHelper.sendMessageToChannelWithButton(
                        player.getCardsInfoThread(),
                        player.getPing()
                                + ", you have no votes. You may rank or auto-pick before submitting 0 / 0 / 0."
                                + "\n**If you want to toggle auto-pick or rank your choices, do so before submitting.**",
                        Buttons.green(
                                player.factionButtonChecker() + ACTION_PREFIX + ";zeroBid;" + nomination,
                                "Submit 0 Bids"));
            } else {
                MessageHelper.sendMessageToChannelWithButton(
                        player.getCardsInfoThread(),
                        player.getPing() + ", submit your three private bids for " + auctionCategoryTitle(game)
                                + ".\n-# Remaining votes: " + number(game, playerKey("votes", player))
                                + "\n**If you want to toggle auto-pick or rank your choices, do so before submitting.**",
                        Buttons.green(
                                player.factionButtonChecker() + ACTION_PREFIX + "~MDL;bid;" + nomination,
                                "Submit Private Bids"));
            }
            sendDraftedComponentsButton(player);
        }
    }

    private List<net.dv8tion.jda.api.components.buttons.Button> rankButtons(Game game, Player player, int nomination) {
        List<String> rankings = list(game, playerKey("rank", player));
        List<net.dv8tion.jda.api.components.buttons.Button> buttons = pool(game).stream()
                .filter(alias -> !rankings.contains(alias))
                .map(alias -> {
                    DraftItem item = DraftItem.generateFromAlias(alias);
                    return Buttons.gray(
                            player.factionButtonChecker() + ACTION_PREFIX + ";rank;" + nomination + ";" + alias,
                            "Rank " + item.getShortDescription(),
                            item.getItemEmoji());
                })
                .collect(Collectors.toCollection(ArrayList::new));
        if (!rankings.isEmpty()) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + ACTION_PREFIX + ";resetRankings;" + nomination,
                    "Reset Ranked Picks"));
        }
        return buttons;
    }

    private String rankedComponentsMessage(List<String> rankings) {
        StringBuilder message = new StringBuilder("Your auto-pick ranking:\n");
        for (int index = 0; index < rankings.size(); index++) {
            DraftItem item = DraftItem.generateFromAlias(rankings.get(index));
            message.append(index + 1)
                    .append(". ")
                    .append(item.getShortDescription())
                    .append('\n');
        }
        return message + "Select the next component in your preference order.";
    }

    private String rankingPromptMessage() {
        return "Optionally rank components for auto-pick, in preference order.";
    }

    private void resolveBids(Game game) {
        List<Player> remaining = new ArrayList<>(players(game));
        List<Player> order = new ArrayList<>();
        List<Integer> prices = new ArrayList<>();
        StringBuilder tieRolls = new StringBuilder();
        Map<Player, Integer> tieGroups = new HashMap<>();
        Map<Player, Integer> tieRanks = new HashMap<>();
        chooseHighestBidder(remaining, order, prices, 0, tieRolls, tieGroups, tieRanks);
        if (!remaining.isEmpty()) chooseHighestBidder(remaining, order, prices, 1, tieRolls, tieGroups, tieRanks);
        while (!remaining.isEmpty()) chooseHighestBidder(remaining, order, prices, 2, tieRolls, tieGroups, tieRanks);
        if (!tieRolls.isEmpty()) MessageHelper.sendMessageToChannel(auctionChannel(game), tieRolls.toString());
        setList(game, "order", order.stream().map(Player::getFaction).toList());
        for (int i = 0; i < order.size(); i++)
            set(game, "price." + order.get(i).getFaction(), String.valueOf(prices.get(i)));
        set(game, "pickIndex", "0");
        set(game, "picker", order.getFirst().getFaction());
        set(game, "phase", "pick");
        set(game, "picked", "");
        set(game, "draftStatusMessage", "");
        updateDraftStatus(game);
        MessageHelper.sendMessageToChannel(auctionChannel(game), bidSummary(game));
        MessageHelper.sendMessageToChannel(auctionChannel(game), remainingVotesSummary(game));
        Player picker = player(game, value(game, "picker"));
        if (picker != null) {
            int nomination = currentNomination(game);
            replaceAuctionCardsInfoForPlayers(game, () -> sendPickPromptAfterClearing(game, picker, nomination));
        }
    }

    private void chooseHighestBidder(
            List<Player> remaining,
            List<Player> order,
            List<Integer> prices,
            int bidIndex,
            StringBuilder tieRolls,
            Map<Player, Integer> tieGroups,
            Map<Player, Integer> tieRanks) {
        int highBid = remaining.stream()
                .mapToInt(player -> bids(player)[bidIndex])
                .max()
                .orElse(0);
        List<Player> tied = remaining.stream()
                .filter(player -> bids(player)[bidIndex] == highBid)
                .toList();
        if (tied.size() > 1) {
            Integer group = tieGroups.get(tied.getFirst());
            if (group == null || tied.stream().anyMatch(player -> !group.equals(tieGroups.get(player)))) {
                tieRolls.append("__Tie for pick ").append(order.size() + 1).append("__\n");
                List<Player> rolledOrder = rollTieOrder(tied, tieRolls);
                for (int i = 0; i < rolledOrder.size(); i++) {
                    tieGroups.put(rolledOrder.get(i), order.size());
                    tieRanks.put(rolledOrder.get(i), i);
                }
                tieRolls.append("-# Tie-break ranking for equal bids: ")
                        .append(rolledOrder.stream()
                                .map(Player::getRepresentationNoPing)
                                .collect(Collectors.joining(" → ")))
                        .append(".\n");
            }
        }
        Player chosen = tied.stream()
                .min(Comparator.comparingInt(player -> tieRanks.getOrDefault(player, 0)))
                .orElseThrow();
        remaining.remove(chosen);
        order.add(chosen);
        prices.add(highBid);
    }

    private List<Player> rollTieOrder(List<Player> tied, StringBuilder output) {
        List<DiceHelper.Die> dice = DiceHelper.rollDice(1, tied.size());
        Map<Integer, List<Player>> results = new TreeMap<>(Comparator.reverseOrder());
        output.append("> Rolling ").append(tied.size()).append("d10:\n");
        for (int i = 0; i < tied.size(); i++) {
            Player player = tied.get(i);
            DiceHelper.Die die = dice.get(i);
            output.append("> ")
                    .append(player.getRepresentationNoPing())
                    .append(": ")
                    .append(die.getGreenDieIfSuccessOrRedDieIfFailure())
                    .append(" **")
                    .append(die.getResult())
                    .append("**")
                    .append("\n");
            results.computeIfAbsent(die.getResult(), ignored -> new ArrayList<>())
                    .add(player);
        }
        List<Player> sorted = new ArrayList<>();
        for (List<Player> equalRolls : results.values()) {
            if (equalRolls.size() > 1) {
                output.append("-# Tied rolls; rolling again.\n");
                sorted.addAll(rollTieOrder(equalRolls, output));
            } else {
                sorted.add(equalRolls.getFirst());
            }
        }
        return sorted;
    }

    private void sendPickPrompt(Game game) {
        Player picker = player(game, value(game, "picker"));
        if (picker == null) return;
        sendPickPrompt(game, picker);
    }

    private void sendPickPrompt(Game game, Player picker) {
        int nomination = currentNomination(game);
        replaceAuctionCardsInfo(picker, () -> sendPickPromptAfterClearing(game, picker, nomination));
    }

    private void sendPickPromptAfterClearing(Game game, Player picker, int nomination) {
        if (!isCurrent(game, "pick", nomination) || !picker.getFaction().equals(value(game, "picker"))) return;
        List<String> rankings = list(game, playerKey("rank", picker));
        String rankedPick =
                rankings.stream().filter(pool(game)::contains).findFirst().orElse(null);
        if (rankedPick != null) {
            completeAutomaticPickAndAdvance(game, picker, rankedPick, "RANKED");
            return;
        }
        if ("true".equals(value(game, playerKey("auto", picker))) && !pool(game).isEmpty()) {
            completeAutomaticPickAndAdvance(game, picker, RandomHelper.pickRandomFromList(pool(game)), "RANDOM");
            return;
        }
        sendComponentDisplays(picker.getCardsInfoThread(), game, picker, pool(game));
        List<net.dv8tion.jda.api.components.buttons.Button> buttons = pool(game).stream()
                .map(alias -> {
                    DraftItem item = DraftItem.generateFromAlias(alias);
                    return Buttons.green(
                            picker.factionButtonChecker() + ACTION_PREFIX + ";pick;" + nomination + ";" + alias,
                            item.getShortDescription(),
                            item.getItemEmoji());
                })
                .toList();
        MessageHelper.sendMessageToChannel(
                picker.getCardsInfoThread(),
                picker.getPing() + ", choose one " + auctionCategoryTitle(game) + " component.\n-# Cost: "
                        + number(game, "price." + picker.getFaction()) + " votes\n-# Remaining votes: "
                        + number(game, playerKey("votes", picker)),
                buttons);
        sendDraftedComponentsButton(picker);
    }

    private void completeAutomaticPickAndAdvance(Game game, Player picker, String alias, String source) {
        completePick(game, picker, alias, source);
        replaceAuctionCardsInfo(picker, () -> advancePick(game, null));
    }

    private void finishNomination(Game game, GenericInteractionCreateEvent event) {
        sendRoundDraftedComponents(game);
        retireUnchosenComponents(game);
        DraftCategory category = category(game);
        set(game, "count." + category.name(), String.valueOf(number(game, "count." + category.name()) + 1));
        int current = playerIds(game).indexOf(value(game, "nominator"));
        List<String> players = playerIds(game);
        set(game, "nominator", players.get((current + 1) % players.size()));
        set(game, "phase", "nominate");
        set(game, "pool", "");
        set(game, "setAside", "");
        if (allNominationsComplete(game)) {
            set(game, "phase", "complete");
            MessageHelper.sendMessageToChannel(
                    auctionChannel(game), Msg.of("common.game.auctionEnd").build(game));
            sendFinalDraftedComponentsSummary(game);
            MessageHelper.sendMessageToChannel(
                    auctionLogChannel(game),
                    game.getPing()
                            + " the auction draft is complete. Choose how to set up the map. Once the map is finalized, select your components from your drafted hand.",
                    List.of(
                            Buttons.green(
                                    "startFrankenSliceBuild", Msg.of("common.game.randomSlices.button"), Lang.of(game)),
                            Buttons.green(
                                    "startFrankenMantisBuild", Msg.of("common.game.mantis.button"), Lang.of(game))));
            if (game.getActiveBagDraft() instanceof AuctionFrankenDrazDraft) {
                FrankenDrazDraft.expandFactionPackages(game);
            }
            FrankenDraftBagService.applyDraftBags(event, game);
            return;
        }
        set(game, "nomination", String.valueOf(currentNomination(game) + 1));
        Player nominator = player(game, value(game, "nominator"));
        if (nominator != null) {
            MessageHelper.sendMessageToChannel(
                    auctionChannel(game), nominator.getRepresentationNoPing() + " is the next nominator.");
        }
        replaceAuctionCardsInfoForPlayers(game, () -> sendNominationPrompt(game));
    }

    private void sendNominationPrompt(Game game) {
        Player nominator = player(game, value(game, "nominator"));
        if (nominator == null) return;
        int nomination = currentNomination(game);
        sendNominationPromptAfterClearing(game, nominator, nomination);
    }

    private void sendDraftStartWarnings(Game game) {
        for (Player player : players(game)) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    "**Warning: Take your time when pressing buttons please. Moving through prompts too quickly may cause the bot to break.**");
        }
    }

    private void sendNominationPromptAfterClearing(Game game, Player nominator, int nomination) {
        if (!isCurrent(game, "nominate", nomination) || !nominator.getFaction().equals(value(game, "nominator")))
            return;
        for (Player player : players(game)) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    player.getPing() + ", you have " + number(game, playerKey("votes", player)) + " votes remaining.");
            sendDraftedComponentsButton(player);
        }
        List<net.dv8tion.jda.api.components.buttons.Button> buttons = auctionCategories(game).stream()
                .filter(category -> canNominate(game, category))
                .map(category -> Buttons.green(
                        nominator.factionButtonChecker() + ACTION_PREFIX + ";nominate;" + nomination + ";"
                                + category.name(),
                        nominationCategoryLabel(game, category),
                        category.emoji(game)))
                .toList();
        MessageHelper.sendMessageToChannel(
                nominator.getCardsInfoThread(),
                nominator.getPing() + ", choose a category to nominate for auction.",
                buttons);
    }

    private void sendReviewPrompts(Game game) {
        int nomination = currentNomination(game);
        Player nominator = player(game, value(game, "nominator"));
        if (nominator == null) return;
        replaceAuctionCardsInfo(nominator, () -> sendReviewPromptsAfterClearing(game, nominator, nomination));
    }

    private void sendReviewPromptsAfterClearing(Game game, Player nominator, int nomination) {
        List<net.dv8tion.jda.api.components.buttons.Button> buttons = new ArrayList<>();
        buttons.add(Buttons.gray(
                nominator.factionButtonChecker() + ACTION_PREFIX + ";review;" + nomination + ";pass", "Keep Pool"));
        if (number(game, playerKey("mulligans", nominator)) > 0) {
            buttons.add(Buttons.red(
                    nominator.factionButtonChecker() + ACTION_PREFIX + ";review;" + nomination + ";mulligan",
                    "Mulligan Pool"));
        }
        if (number(game, playerKey("bans", nominator)) > 0) {
            for (String alias : pool(game)) {
                DraftItem item = DraftItem.generateFromAlias(alias);
                buttons.add(Buttons.red(
                        nominator.factionButtonChecker() + ACTION_PREFIX + ";review;" + nomination + ";ban;" + alias,
                        "Ban " + item.getShortDescription(),
                        item.getItemEmoji()));
            }
        }
        MessageHelper.sendMessageToChannel(
                nominator.getCardsInfoThread(),
                poolDescription(game) + "\nChoose whether to keep, ban from, or mulligan this pool.\n-# Bans: "
                        + number(game, playerKey("bans", nominator)) + " | Mulligans: "
                        + number(game, playerKey("mulligans", nominator)),
                buttons);
        sendComponentDisplays(nominator.getCardsInfoThread(), game, nominator, pool(game));
        sendDraftedComponentsButton(nominator);
    }

    private String poolDescription(Game game) {
        return "__Auction Pool__\n" + poolItemsDescription(game, pool(game));
    }

    private String poolItemsDescription(Game game, List<String> aliases) {
        StringBuilder text = new StringBuilder();
        for (String alias : aliases) {
            DraftItem item = DraftItem.generateFromAlias(alias);
            text.append("> ")
                    .append(item.getItemEmoji())
                    .append(' ')
                    .append(item.getShortDescription())
                    .append('\n');
        }
        return text.toString();
    }

    private String bidSummary(Game game) {
        StringBuilder text = new StringBuilder("__Auction Bids__\n");
        for (Player player : players(game)) {
            int[] bids = bids(player);
            text.append("> ")
                    .append(player.getRepresentationNoPing())
                    .append(": ")
                    .append(bids[0])
                    .append(" / ")
                    .append(bids[1])
                    .append(" / ")
                    .append(bids[2])
                    .append('\n');
        }
        return text.toString();
    }

    private String remainingVotesSummary(Game game) {
        StringBuilder text = new StringBuilder("__Remaining Votes__\n");
        for (Player player : players(game)) {
            int remainingVotes =
                    number(game, playerKey("votes", player)) - number(game, "price." + player.getFaction());
            text.append("> ")
                    .append(player.getRepresentationNoPing())
                    .append(": ")
                    .append(remainingVotes)
                    .append('\n');
        }
        return text.toString();
    }

    private void sendBidSubmissionStatus(Game game) {
        updateStatusMessage(game, "bidStatusMessage", bidSubmissionStatus(game));
    }

    private String bidSubmissionStatus(Game game) {
        StringBuilder text = new StringBuilder("__Auction Bid Status__\n");
        Set<String> submittedBids = new LinkedHashSet<>(locked(game));
        for (Player player : players(game)) {
            text.append("> ")
                    .append(submittedBids.contains(player.getFaction()) ? "✅ " : "❌ ")
                    .append(player.getRepresentationNoPing())
                    .append(
                            submittedBids.contains(player.getFaction())
                                    ? " has submitted bids."
                                    : " has not submitted bids.")
                    .append('\n');
        }
        return text.toString();
    }

    private String draftStatus(Game game) {
        StringBuilder text = new StringBuilder("__Auction Order__\n");
        Set<String> draftedPlayers = new LinkedHashSet<>(list(game, "picked"));
        for (String faction : list(game, "order")) {
            Player player = player(game, faction);
            if (player == null) continue;
            boolean hasDrafted = draftedPlayers.contains(faction);
            text.append("> ")
                    .append(hasDrafted ? "✅ " : "❌ ")
                    .append(player.getRepresentationNoPing())
                    .append(" (")
                    .append(number(game, "price." + faction))
                    .append(" votes spent)")
                    .append(hasDrafted ? " has drafted." : " has not drafted.")
                    .append('\n');
        }
        return text.toString();
    }

    private void updateDraftStatus(Game game) {
        updateStatusMessage(game, "draftStatusMessage", draftStatus(game));
    }

    private void updateStatusMessage(Game game, String key, String text) {
        MessageChannel channel = auctionChannel(game);
        set(game, key + "Text", text);
        String messageId = value(game, key);
        String pendingMessageId = "pending:" + currentNomination(game);
        if (messageId.isBlank()) {
            set(game, key, pendingMessageId);
            postStatusMessage(game, key, text, channel);
            return;
        }
        if (pendingMessageId.equals(messageId)) return;
        channel.retrieveMessageById(messageId)
                .queue(
                        message -> message.editMessage(text).queue(Consumers.nop(), BotLogger::catchRestError),
                        error -> {
                            set(game, key, "");
                            updateStatusMessage(game, key, value(game, key + "Text"));
                        });
    }

    private void postStatusMessage(Game game, String key, String text, MessageChannel channel) {
        channel.sendMessage(text)
                .queue(
                        message -> {
                            set(game, key, message.getId());
                            GameManager.save(game, "Auction draft status message");
                            String latestText = value(game, key + "Text");
                            if (!text.equals(latestText)) {
                                message.editMessage(latestText).queue(Consumers.nop(), BotLogger::catchRestError);
                            }
                        },
                        BotLogger::catchRestError);
    }

    private void retireUnchosenComponents(Game game) {
        for (String alias : pool(game)) addToList(game, "removed", alias);
        for (String alias : list(game, "setAside")) addToList(game, "removed", alias);
    }

    private void sendComponentDisplays(MessageChannel channel, Game game, Player player, List<String> aliases) {
        MessageV2Builder builder = new MessageV2Builder(channel);
        for (String alias : aliases) {
            DraftItem item = DraftItem.generateFromAlias(alias);
            builder.append(Container.of(item.getTextDisplays(game, player, true)));
            if (item instanceof FactionDraftItem) {
                builder.append(Buttons.gray(
                        player.factionButtonChecker() + "frankenFactionComponents;" + item.getItemId(),
                        "Show Components",
                        item.getItemEmoji()));
            }
        }
        builder.send();
    }

    private void sendDraftedComponentsButton(Player player) {
        MessageHelper.sendMessageToChannelWithButton(
                player.getCardsInfoThread(),
                Msg.of("setup.auctionFrankenDraft.viewComponentsDraftedSoFar").build(player.getGame()),
                Buttons.gray(
                        player.factionButtonChecker() + ACTION_PREFIX + ";showDrafted", "Show Drafted Components"));
    }

    private void sendDraftedComponentCategories(Game game, Player player) {
        List<DraftItem> drafted = draftedComponentsForDisplay(game, player);
        if (drafted.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(), Msg.of("common.game.yourDraft").build(game));
            return;
        }
        List<net.dv8tion.jda.api.components.buttons.Button> buttons = new ArrayList<>();
        for (DraftCategory category : DraftCategory.values()) {
            if (drafted.stream().noneMatch(item -> item.getItemCategory() == category)) continue;
            String id = player.factionButtonChecker() + ACTION_PREFIX + ";showCategory;" + category.name();
            String title = category.title(game).substring(3);
            var emoji = category.emoji(game);
            if (emoji == null) {
                buttons.add(Buttons.gray(id, title));
            } else {
                buttons.add(Buttons.gray(id, title.replace(" " + emoji, ""), emoji));
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), "Choose a category to view your drafted components:", buttons);
    }

    public void showDraftedCategory(Game game, Player player, DraftCategory category) {
        List<DraftItem> items = draftedComponentsForDisplay(game, player).stream()
                .filter(item -> item.getItemCategory() == category)
                .toList();
        if (items.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(), "You have no drafted components in that category.");
            return;
        }
        MessageV2Builder builder = new MessageV2Builder(player.getCardsInfoThread());
        builder.append(category.title(game) + "\n");
        for (DraftItem item : items) {
            item.getTextDisplays(game, player, true).forEach(display -> builder.append(display.getContent() + "\n"));
            builder.append("\n");
        }
        builder.send();
    }

    private List<DraftItem> draftedComponentsForDisplay(Game game, Player player) {
        if (player.getDraftHand() == null) return List.of();
        Map<String, DraftItem> items = new LinkedHashMap<>();
        Set<String> factionIds = new LinkedHashSet<>();
        for (DraftItem item : player.getDraftHand().Contents) {
            items.putIfAbsent(item.getAlias(), item);
            if (item instanceof FactionDraftItem faction) {
                factionIds.add(faction.getItemId());
                for (DraftItem component : faction.getComponents(game))
                    items.putIfAbsent(component.getAlias(), component);
            }
        }
        if (game.isMonumentsMode() && !factionIds.isEmpty()) {
            for (DraftItem monument : MonumentDraftItem.buildAllItems(game)) {
                if (!Boolean.TRUE.equals(monument.getErrata().getUndraftable())
                        && factionIds.contains(Mapper.getUnit(monument.getItemId())
                                .getFaction()
                                .orElse(null))) {
                    items.putIfAbsent(monument.getAlias(), monument);
                }
            }
        }
        return new ArrayList<>(items.values());
    }

    private void sendFinalDraftedComponentsSummary(Game game) {
        for (Player player : players(game)) {
            if (player.getDraftHand() == null || player.getDraftHand().Contents.isEmpty()) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(), "__Final Drafted Components__\nYou did not draft any components.");
                continue;
            }
            List<DraftItem> drafted = player.getDraftHand().Contents;
            MessageChannel channel = player.getCardsInfoThread();
            String prefix = "__Final Drafted Components__\n";
            StringBuilder message = new StringBuilder(prefix);
            for (DraftItem item : drafted) {
                String summary = draftedComponentSummary(game, item) + "\n";
                if (message.length() + summary.length() > 1900 && message.length() > prefix.length()) {
                    MessageHelper.sendMessageToChannel(channel, message.toString());
                    message = new StringBuilder("__Final Drafted Components (continued)__\n");
                }
                message.append(summary);
            }
            MessageHelper.sendMessageToChannel(channel, message.toString());
        }
    }

    private void sendPoolToActionsChannel(Game game) {
        MessageChannel channel = auctionLogChannel(game);
        String prefix = "__Auction Pool__\n";
        StringBuilder message = new StringBuilder(prefix);
        for (String alias : pool(game)) {
            DraftItem item = DraftItem.generateFromAlias(alias);
            String line = "> " + item.getItemEmoji() + " " + item.getShortDescription() + "\n";
            if (message.length() + line.length() > 1900 && message.length() > prefix.length()) {
                MessageHelper.sendMessageToChannel(channel, message.toString());
                message = new StringBuilder("__Auction Pool (continued)__\n");
            }
            message.append(line);
        }
        if (message.length() > prefix.length()) {
            MessageHelper.sendMessageToChannel(channel, message.toString());
        }
    }

    private ThreadChannel draftedComponentsThread(Game game) {
        if (game.isFowMode()) return null;
        String threadId = value(game, "draftedThread");
        ThreadChannel thread = threadId.isBlank() ? null : JdaService.jda.getThreadChannelById(threadId);
        if (thread == null && game.getMainGameChannel() != null) {
            thread = game.getMainGameChannel().getThreadChannels().stream()
                    .filter(candidate -> "Drafted Components".equals(candidate.getName()))
                    .max(java.util.Comparator.comparing(ThreadChannel::getTimeCreated))
                    .orElse(null);
            if (thread != null) {
                set(game, "draftedThread", thread.getId());
                GameManager.save(game, "Auction drafted components thread recovery");
            }
        }
        if (thread != null) {
            if (thread.isArchived())
                thread.getManager().setArchived(false).queue(Consumers.nop(), BotLogger::catchRestError);
            return thread;
        }
        return null;
    }

    private void createDraftedComponentsThread(Game game) {
        if (game.isFowMode()) return;
        if (!value(game, "draftedThread").isBlank()) return;
        ThreadChannelAction action = game.getMainGameChannel()
                .createThreadChannel("Drafted Components", false)
                .setAutoArchiveDuration(ThreadChannel.AutoArchiveDuration.TIME_1_WEEK);
        action.queue(
                createdThread -> {
                    set(game, "draftedThread", createdThread.getId());
                    GameManager.save(game, "Auction drafted components thread");
                    MessageHelper.splitAndSentWithAction(draftedComponentsHeader(game), createdThread, header -> {
                        TaggedMessages.tag(game, GameMessageType.FRANKEN_DRAFTED_HEADER, null, header);
                        refreshDraftedComponentsLedger(game, createdThread);
                    });
                },
                BotLogger::catchRestError);
    }

    private void sendAllDraftedComponents(Game game, ThreadChannel thread) {
        boolean hasDraftedComponents = false;
        for (Player draftedPlayer : game.getPlayers().values()) {
            if (draftedPlayer.getDraftHand() == null) continue;
            List<String> drafted = draftedPlayer.getDraftHand().Contents.stream()
                    .map(DraftItem::getAlias)
                    .toList();
            if (drafted.isEmpty()) continue;
            hasDraftedComponents = true;
            MessageHelper.sendMessageToChannelWithButton(
                    thread,
                    draftedPlayer.getRepresentationNoPing() + " has drafted:\n"
                            + draftedComponentsSummary(game, drafted),
                    Buttons.gray(ACTION_PREFIX + ";showDrafted", "Show Components"));
        }
        if (!hasDraftedComponents)
            MessageHelper.sendMessageToChannel(
                    thread, Msg.of("common.game.draftEmpty").build(game));
    }

    private String draftedComponentsSummary(Game game, List<String> aliases) {
        return aliases.stream()
                .map(DraftItem::generateFromAlias)
                .map(item -> draftedComponentSummary(game, item))
                .collect(Collectors.joining("\n"));
    }

    private String draftedComponentSummary(Game game, DraftItem item) {
        StringBuilder summary = new StringBuilder("> ").append(item.getTitle(game));
        if (item.hasAdditionalComponents()) {
            appendLinkedComponents(summary, "Also adds", item.getErrata().getAdditionalComponents(), game);
        }
        appendLinkedComponents(summary, "Optional swaps", item.getAvailableOptionalSwaps(game), game);
        return summary.toString();
    }

    private void appendLinkedComponents(
            StringBuilder summary, String label, List<DraftErrataModel> linkedComponents, Game game) {
        if (linkedComponents.isEmpty()) return;
        summary.append("\n> - *").append(label).append(": ");
        summary.append(linkedComponents.stream()
                .map(DraftErrataModel::getAlias)
                .map(DraftItem::generateFromAlias)
                .map(item -> item.getTitle(game))
                .collect(Collectors.joining(", ")));
        summary.append("*");
    }

    private String draftedComponentsHeader(Game game) {
        return game.getPing() + " Drafted Components";
    }

    private boolean isLegacyDraftedComponentsHeader(Game game, Message message) {
        return message.getContentRaw().equals(draftedComponentsHeader(game));
    }

    private void refreshDraftedComponentsLedger(Game game, ThreadChannel thread) {
        thread.getHistory()
                .retrievePast(100)
                .queue(
                        messages -> {
                            Predicate<Message> isHeader = TaggedMessages.taggedOr(
                                    TaggedMessages.taggedIds(game.getName(), GameMessageType.FRANKEN_DRAFTED_HEADER),
                                    message -> isLegacyDraftedComponentsHeader(game, message));
                            messages.stream()
                                    .filter(message -> message.getAuthor().isBot())
                                    .filter(isHeader)
                                    .findFirst()
                                    .ifPresent(header -> TaggedMessages.tag(
                                            game, GameMessageType.FRANKEN_DRAFTED_HEADER, null, header));
                            messages.stream()
                                    .filter(message -> message.getAuthor().isBot())
                                    .filter(isHeader.negate())
                                    .forEach(message ->
                                            message.delete().queue(Consumers.nop(), BotLogger::catchRestError));
                            postDraftedComponentsLedger(game, thread);
                        },
                        error -> {
                            BotLogger.catchRestError(error);
                            postDraftedComponentsLedger(game, thread);
                        });
    }

    private void postDraftedComponentsLedger(Game game, ThreadChannel thread) {
        MessageHelper.sendMessageToChannelWithButton(
                thread, "__Drafted Components__", Buttons.gray(ACTION_PREFIX + ";showDrafted", "Show Components"));
        sendAllDraftedComponents(game, thread);
    }

    private void sendRoundDraftedComponents(Game game) {
        ThreadChannel thread = draftedComponentsThread(game);
        if (thread == null) return;
        refreshDraftedComponentsLedger(game, thread);
    }

    private void replaceAuctionCardsInfoForPlayers(Game game, Runnable action) {
        List<Player> players = players(game);
        if (players.isEmpty()) {
            action.run();
            return;
        }
        AtomicInteger remaining = new AtomicInteger(players.size());
        for (Player player : players) {
            replaceAuctionCardsInfo(player, () -> {
                if (remaining.decrementAndGet() == 0) action.run();
            });
        }
    }

    private void replaceAuctionCardsInfo(Player player, Runnable action) {
        Game game = player.getGame();
        String key = playerKey("cardsInfoPhaseStart", player);
        long previousPhaseStart = longValue(game, key);
        if (previousPhaseStart == 0) {
            set(game, key, String.valueOf(System.currentTimeMillis()));
            action.run();
            return;
        }
        player.getCardsInfoThread()
                .getHistory()
                .retrievePast(100)
                .queue(
                        messages -> {
                            List<Message> auctionMessages = messages.stream()
                                    .filter(message -> message.getAuthor().isBot())
                                    .filter(message ->
                                            message.getTimeCreated().toInstant().toEpochMilli() >= previousPhaseStart)
                                    .toList();
                            runAfterCardsInfoCleanup(game, key, action, auctionMessages);
                        },
                        error -> {
                            BotLogger.catchRestError(error);
                            set(game, key, String.valueOf(System.currentTimeMillis()));
                            action.run();
                        });
    }

    private void runAfterCardsInfoCleanup(Game game, String key, Runnable action, List<Message> messages) {
        if (messages.isEmpty()) {
            set(game, key, String.valueOf(System.currentTimeMillis()));
            action.run();
            return;
        }
        AtomicInteger remaining = new AtomicInteger(messages.size());
        for (Message message : messages) {
            message.delete().queue(ignored -> runAfterCardsInfoDeletion(game, key, action, remaining), error -> {
                BotLogger.catchRestError(error);
                runAfterCardsInfoDeletion(game, key, action, remaining);
            });
        }
    }

    private void runAfterCardsInfoDeletion(Game game, String key, Runnable action, AtomicInteger remaining) {
        if (remaining.decrementAndGet() != 0) return;
        set(game, key, String.valueOf(System.currentTimeMillis()));
        action.run();
    }

    private List<DraftItem> drawPool(Game game, DraftCategory category, int amount, Set<String> excluded) {
        List<DraftItem> candidates = new ArrayList<>(draftableItems(game, category));
        Set<String> unavailable = new LinkedHashSet<>(list(game, "removed"));
        unavailable.addAll(excluded);
        unavailable.addAll(list(game, "setAside"));
        candidates.removeIf(item -> unavailable.contains(item.getAlias()));
        Collections.shuffle(candidates, RandomHelper.current());
        int reserve = remainingRequired(game, category);
        int count = Math.min(amount, Math.max(0, candidates.size() - reserve));
        return new ArrayList<>(candidates.subList(0, count));
    }

    private int remainingRequired(Game game, DraftCategory category) {
        int remainingAuctions = remainingNominations(game, category) - 1;
        return Math.max(0, remainingAuctions) * players(game).size();
    }

    private boolean canNominate(Game game, DraftCategory category) {
        return remainingNominations(game, category) > 0
                && drawPool(game, category, 1, Set.of()).size() == 1;
    }

    private boolean allNominationsComplete(Game game) {
        return auctionCategories(game).stream().allMatch(category -> remainingNominations(game, category) == 0);
    }

    private boolean isFinalNomination(Game game) {
        return auctionCategories(game).stream()
                        .mapToInt(category -> remainingNominations(game, category))
                        .sum()
                == 1;
    }

    private int remainingNominations(Game game, DraftCategory category) {
        int playerCount = players(game).size();
        if (playerCount == 0) return 0;
        int requiredComponents = categoryLimit(game, category) * playerCount;
        int remainingComponents = Math.max(0, requiredComponents - draftedComponentCount(game, category));
        return (remainingComponents + playerCount - 1) / playerCount;
    }

    private int draftedComponentCount(Game game, DraftCategory category) {
        return players(game).stream()
                .map(Player::getDraftHand)
                .filter(java.util.Objects::nonNull)
                .mapToInt(hand -> (int) hand.Contents.stream()
                        .filter(item -> item.getItemCategory() == category)
                        .count())
                .sum();
    }

    private int categoryLimit(Game game, DraftCategory category) {
        String limit = value(game, "limit." + category.name());
        return limit.isBlank() ? FrankenDraft.getItemLimitForCategory(category, game) : Integer.parseInt(limit);
    }

    private void snapshotCategoryLimits(Game game) {
        for (DraftCategory category : auctionCategories(game)) {
            set(game, "limit." + category.name(), String.valueOf(FrankenDraft.getItemLimitForCategory(category, game)));
        }
    }

    private List<DraftCategory> auctionCategories() {
        return List.of(
                DraftCategory.ABILITY,
                DraftCategory.TECH,
                DraftCategory.BREAKTHROUGH,
                DraftCategory.AGENT,
                DraftCategory.COMMANDER,
                DraftCategory.HERO,
                DraftCategory.COMMODITIES,
                DraftCategory.FLAGSHIP,
                DraftCategory.MECH,
                DraftCategory.BLUETILE,
                DraftCategory.REDTILE,
                DraftCategory.HOMESYSTEM,
                DraftCategory.PN,
                DraftCategory.STARTINGFLEET,
                DraftCategory.STARTINGTECH,
                DraftCategory.DRAFTORDER);
    }

    private List<DraftCategory> auctionCategories(Game game) {
        if (game.getActiveBagDraft() instanceof AuctionFrankenDrazDraft) {
            return List.of(
                    DraftCategory.FACTION, DraftCategory.BLUETILE, DraftCategory.REDTILE, DraftCategory.DRAFTORDER);
        }
        return auctionCategories();
    }

    private List<DraftItem> draftableItems(Game game, DraftCategory category) {
        if (game.getActiveBagDraft() instanceof AuctionFrankenDrazDraft && category == DraftCategory.FACTION) {
            return FactionDraftItem.buildAllDraftableItems(FrankenDrazDraft.getDraftableFactionsForGame(game));
        }
        return FrankenDraft.getDraftableItems(game).getOrDefault(category, List.of());
    }

    private String categoryLabel(DraftCategory category) {
        return switch (category) {
            case FACTION -> "Factions";
            case ABILITY -> "Faction Abilities";
            case TECH -> "Faction Techs";
            case BREAKTHROUGH -> "Breakthroughs";
            case AGENT -> "Agents";
            case COMMANDER -> "Commanders";
            case HERO -> "Heroes";
            case COMMODITIES -> "Commodities";
            case FLAGSHIP -> "Flagships";
            case MECH -> "Mechs";
            case BLUETILE -> "Blue Tiles";
            case REDTILE -> "Red Tiles";
            case HOMESYSTEM -> "Home Systems";
            case PN -> "Promissory Notes";
            case STARTINGFLEET -> "Starting Fleets";
            case STARTINGTECH -> "Starting Techs";
            case DRAFTORDER -> "Draft Order";
            default -> category.name();
        };
    }

    private String nominationCategoryLabel(Game game, DraftCategory category) {
        int remainingAuctions = remainingNominations(game, category);
        return categoryLabel(category) + " (" + remainingAuctions + " Remaining)";
    }

    private String remainingCategoriesSummary(Game game, DraftCategory nominated) {
        StringBuilder summary = new StringBuilder("__Remaining Auctions__\n");
        for (DraftCategory category : auctionCategories(game)) {
            int remaining = remainingNominations(game, category);
            if (remaining == 0) continue;
            summary.append("- ").append(categoryLabel(category)).append(": ").append(remaining);
            if (category == nominated) summary.append(" (current auction included)");
            summary.append('\n');
        }
        return summary.toString();
    }

    private String auctionCategoryTitle(Game game) {
        return category(game).title(game).replaceFirst("^##\\s*", "");
    }

    private DraftCategory category(Game game) {
        return DraftCategory.valueOf(value(game, "category"));
    }

    private int getPoolSize(Game game, DraftCategory category) {
        if (category == DraftCategory.DRAFTORDER) {
            return players(game).size();
        }
        return Math.min(23, players(game).size() + getSetting(game, "extra", EXTRA_COMPONENTS));
    }

    private MessageChannel auctionChannel(Game game) {
        return game.isFowMode() ? GMService.getGMChannel(game) : game.getMainGameChannel();
    }

    private MessageChannel auctionLogChannel(Game game) {
        return game.isFowMode() ? GMService.getGMChannel(game) : game.getActionsChannel();
    }

    private int getSetting(Game game, String setting, int defaultValue) {
        int settingValue = number(game, "setting." + setting);
        return settingValue == 0
                        && game.getStoredValue(PREFIX + "setting." + setting).isEmpty()
                ? defaultValue
                : settingValue;
    }

    private int currentNomination(Game game) {
        return number(game, "nomination");
    }

    private boolean isCurrent(Game game, String phase, int nomination) {
        return phase.equals(value(game, "phase")) && nomination == number(game, "nomination");
    }

    private int[] bids(Player player) {
        String[] raw = value(player.getGame(), playerKey("bids", player)).split(",");
        if (raw.length != 3) return new int[] {0, 0, 0};
        return new int[] {Integer.parseInt(raw[0]), Integer.parseInt(raw[1]), Integer.parseInt(raw[2])};
    }

    private List<String> pool(Game game) {
        return new ArrayList<>(list(game, "pool"));
    }

    private List<String> locked(Game game) {
        return list(game, "locked");
    }

    private List<String> playerIds(Game game) {
        return list(game, "players");
    }

    private List<Player> players(Game game) {
        return playerIds(game).stream()
                .map(id -> player(game, id))
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    private Player player(Game game, String faction) {
        Player player = game.getPlayerFromColorOrFaction(faction);
        return player == null ? game.getPlayer(faction) : player;
    }

    private String playerKey(String key, Player player) {
        return key + "." + player.getFaction();
    }

    private List<String> aliases(List<DraftItem> items) {
        return items.stream().map(DraftItem::getAlias).toList();
    }

    private void replaceBannedItem(Game game, String alias) {
        List<String> current = pool(game);
        current.remove(alias);
        List<DraftItem> replacement = drawPool(game, category(game), 1, new LinkedHashSet<>(current));
        if (!replacement.isEmpty()) current.add(replacement.getFirst().getAlias());
        setList(game, "pool", current);
    }

    private void clear(Game game) {
        game.getStoredValueMap()
                .keySet()
                .removeIf(key -> key.startsWith(PREFIX) && !key.startsWith(PREFIX + "setting."));
    }

    private void addToList(Game game, String key, String value) {
        List<String> values = list(game, key);
        if (!values.contains(value)) values.add(value);
        setList(game, key, values);
    }

    private List<String> list(Game game, String key) {
        String raw = value(game, key);
        return raw.isEmpty() ? new ArrayList<>() : new ArrayList<>(List.of(raw.split(Constants.FIN_SEPARATOR)));
    }

    private void setList(Game game, String key, List<String> values) {
        set(game, key, String.join(Constants.FIN_SEPARATOR, values));
    }

    private int number(Game game, String key) {
        String value = value(game, key);
        return value.isEmpty() ? 0 : Integer.parseInt(value);
    }

    private long longValue(Game game, String key) {
        String value = value(game, key);
        return value.isEmpty() ? 0 : Long.parseLong(value);
    }

    private String value(Game game, String key) {
        return game.getStoredValue(PREFIX + key);
    }

    private void set(Game game, String key, String value) {
        game.setStoredValue(PREFIX + key, value);
    }
}
