package ti4.draft;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.requests.restaction.ThreadChannelAction;
import org.apache.commons.lang3.function.Consumers;
import org.jetbrains.annotations.Nullable;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.service.franken.FrankenDraftBagService;

public abstract class BagDraft {
    private static final Pattern FORWARD_SLASH_PATTERN = Pattern.compile("/");
    private final Game owner;

    public static BagDraft generateDraft(String draftType, Game game) {
        return switch (draftType) {
            case "franken" -> new FrankenDraft(game);
            case "powered_franken" -> new PoweredFrankenDraft(game);
            case "onepick_franken" -> new OnePickFrankenDraft(game);
            case "overdraft_franken" -> new OverdraftFrankenDraft(game);
            case "poweredonepick_franken" -> new PoweredOnePickFrankenDraft(game);
            case "powered_overdraft_franken" -> new PoweredOverdraftFrankenDraft(game);
            case "frankendraz" -> new FrankenDrazDraft(game);
            case "twilights_fall" -> new TwilightsFallFrankenDraft(game);
            case "inaugural_splice" -> new InauguralSpliceFrankenDraft(game);
            case "auction_franken" -> new AuctionFrankenDraft(game);
            case "auction_frankendraz" -> new AuctionFrankenDrazDraft(game);
            default -> null;
        };
    }

    BagDraft(Game owner) {
        this.owner = owner;
    }

    Game getOwner() {
        return owner;
    }

    public abstract int getItemLimitForCategory(DraftCategory category);

    public abstract int getKeptItemLimitForCategory(DraftCategory category);

    public abstract String getSaveString();

    @Nullable
    public abstract List<DraftBag> generateBags(Game game);

    public abstract int getBagSize();

    public int getPicksFromFirstBag() {
        return 3;
    }

    public int getPicksFromNextBags() {
        return 2;
    }

    public boolean isDraftStageComplete() {
        List<Player> players = owner.getRealPlayers();

        for (Player p : players) {
            if (!p.getCurrentDraftBag().Contents.isEmpty()
                    || !p.getDraftQueue().Contents.isEmpty()) {
                if (p.getDraftHand().Contents.size() != owner.getFrankenBagSize()) {
                    return false;
                }
            }
            if (p.getDraftHand().Contents.size() != owner.getFrankenBagSize()) {
                return false;
            }
        }
        return true;
    }

    public void passBags() {
        List<Player> players = owner.getRealPlayers();
        DraftBag firstPlayerBag = players.getFirst().getCurrentDraftBag();
        for (int i = 0; i < players.size() - 1; i++) {
            giveBagToPlayer(players.get(i + 1).getCurrentDraftBag(), players.get(i));
        }
        giveBagToPlayer(firstPlayerBag, players.getLast());
    }

    public static void giveBagToPlayer(DraftBag bag, Player player) {
        player.setCurrentDraftBag(bag);
        boolean newBagCanBeDraftedFrom = false;
        for (DraftItem item : bag.Contents) {
            if (item.isDraftable(player)) {
                newBagCanBeDraftedFrom = true;
                break;
            }
        }
        player.setReadyToPassBag(!newBagCanBeDraftedFrom);
        MessageHelper.sendMessageToChannelWithButton(
                player.getCardsInfoThread(),
                Texts.getBean()
                        .render(
                                Msg.of("setup.bag.received").with("player", player.getRepresentationUnfogged()),
                                Lang.of(player.getGame()),
                                player.getGame()),
                Buttons.gray(
                        FrankenDraftBagService.ACTION_NAME + "show_bag",
                        Msg.of("setup.bag.show.button"),
                        Lang.of(player.getGame())));
    }

    public boolean allPlayersReadyToPass() {
        for (Player p : owner.getRealPlayers()) {
            if (!playerHasDraftableItemInBag(p) && !playerHasItemInQueue(p) && !p.isReadyToPassBag()) {
                setPlayerReadyToPass(p, true);
                MessageHelper.sendMessageToChannel(
                        findExistingBagChannel(p),
                        Texts.getBean().render(Msg.of("setup.bag.wait"), Lang.of(owner), owner));
                MessageHelper.sendMessageToChannel(
                        p.getCardsInfoThread(),
                        Texts.getBean()
                                .render(
                                        Msg.of("setup.bag.passing")
                                                .with("cards", FrankenDraftBagService.getBagReceipt(p)),
                                        Lang.of(owner),
                                        owner));
                FrankenDraftBagService.displayPlayerHand(owner, p);
            } else {
                if (draftableItemsInBag(p).size() == 1 && !playerHasItemInQueue(p) && !p.isReadyToPassBag()) {
                    List<DraftItem> draftableItems = new ArrayList<>(draftableItemsInBag(p));
                    p.getDraftHand().Contents.addAll(draftableItems);
                    BagDraftEventRecorder.recordPicks(owner, p, draftableItems, "AUTO");
                    clearBagChannel(p);
                    p.getCurrentDraftBag().Contents.removeAll(draftableItems);
                    setPlayerReadyToPass(p, true);
                    MessageHelper.sendMessageToChannel(
                            findExistingBagChannel(p),
                            Texts.getBean().render(Msg.of("setup.bag.wait"), Lang.of(owner), owner));
                    MessageHelper.sendMessageToChannel(
                            p.getCardsInfoThread(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("setup.bag.passing")
                                                    .with("cards", FrankenDraftBagService.getBagReceipt(p)),
                                            Lang.of(owner),
                                            owner));
                    FrankenDraftBagService.displayPlayerHand(owner, p);
                }
            }
        }
        return owner.getRealPlayers().stream().allMatch(Player::isReadyToPassBag);
    }

    public static boolean playerHasDraftableItemInBag(Player player) {
        return player.getCurrentDraftBag().Contents.stream().anyMatch(draftItem -> draftItem.isDraftable(player));
    }

    private static List<DraftItem> draftableItemsInBag(Player player) {
        return new ArrayList<>(player.getCurrentDraftBag().Contents.stream()
                .filter(draftItem -> draftItem.isDraftable(player))
                .toList());
    }

    public void setPlayerReadyToPass(Player player, boolean ready) {
        if (ready && !player.isReadyToPassBag()) {
            player.setReadyToPassBag(true);
            FrankenDraftBagService.updateDraftStatusMessage(owner);
        }
        player.setReadyToPassBag(ready);
    }

    public String getLongBagRepresentation(DraftBag bag, Game game) {
        StringBuilder sb = new StringBuilder();
        for (DraftCategory cat : DraftCategory.values()) {
            if (this instanceof FrankenDraft) {
                if (FrankenDraft.getItemLimitForCategory(cat, game) > 0) {
                    sb.append(FrankenDraftBagService.getLongCategoryRepresentation(this, bag, cat, game));
                }
            } else {
                if (getItemLimitForCategory(cat) > 0) {
                    sb.append(FrankenDraftBagService.getLongCategoryRepresentation(this, bag, cat, game));
                }
            }
        }
        sb.append("**Total Cards: ").append(bag.Contents.size()).append("**\n");
        return sb.toString();
    }

    public void clearBagChannel(Player player) {
        ThreadChannel channel = findExistingBagChannel(player);
        channel.getHistory()
                .retrievePast(100)
                .flatMap(m -> !m.isEmpty(), m -> {
                    if (m.size() == 1)
                        return channel.deleteMessageById(m.getFirst().getId());
                    return channel.deleteMessages(m);
                })
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public ThreadChannel regenerateBagChannel(Player player) {
        TextChannel actionsChannel = owner.getMainGameChannel();
        if (actionsChannel == null) {
            BotLogger.warning(
                    new LogOrigin(player),
                    "`Helper.getBagChannel`: actionsChannel is null for game, or community game private channel not set: "
                            + owner.getName());
            return null;
        }

        ThreadChannel existingChannel = findExistingBagChannel(player);

        if (existingChannel != null) {
            if (existingChannel.isArchived()) {
                existingChannel.getManager().setArchived(false).submit().join();
            }

            // Clear out all messages from the existing thread
            clearBagChannel(player);
            return existingChannel;
        }

        // CREATE NEW THREAD
        // Make card info thread a public thread in community mode
        boolean isPrivateChannel = (!owner.isFowMode());
        if (owner.getName().contains("pbd100") || owner.getName().contains("pbd500")) {
            isPrivateChannel = true;
        }
        ThreadChannelAction threadAction = player.getCorrectChannel()
                .createThreadChannel(getBagChannelThreadName(player), isPrivateChannel)
                .setAutoArchiveDuration(ThreadChannel.AutoArchiveDuration.TIME_24_HOURS);
        if (isPrivateChannel) {
            threadAction = threadAction.setInvitable(false);
        }

        // Must `complete` if we're using this channel as part of an interaction that saves the game
        ThreadChannel threadChannel = threadAction.complete();
        player.setBagInfoThreadID(threadChannel.getId());
        return threadChannel;
    }

    private String getBagChannelThreadName(Player player) {
        String fowardSlash = FORWARD_SLASH_PATTERN.matcher(player.getUserName()).replaceAll("");
        String threadName = Constants.BAG_INFO_THREAD_PREFIX + owner.getName() + "-" + fowardSlash;
        if (owner.isFowMode()) {
            threadName = owner.getName() + "-" + "bag-info-" + fowardSlash + "-private";
        }
        return threadName;
    }

    public ThreadChannel findExistingBagChannel(Player player) {
        String threadName = getBagChannelThreadName(player);
        return findExistingBagChannel(player, threadName);
    }

    private static ThreadChannel findExistingBagChannel(Player player, String threadName) {
        TextChannel actionsChannel = player.getCorrectChannel();
        // ATTEMPT TO FIND BY ID
        String bagInfoThread = player.getBagInfoThreadID();
        try {
            if (bagInfoThread != null && !bagInfoThread.isBlank() && !"null".equals(bagInfoThread)) {
                List<ThreadChannel> threadChannels = actionsChannel.getThreadChannels();

                ThreadChannel threadChannel = JdaService.jda.getThreadChannelById(bagInfoThread);
                if (threadChannel != null) return threadChannel;

                // SEARCH FOR EXISTING OPEN THREAD
                for (ThreadChannel threadChannel_ : threadChannels) {
                    if (threadChannel_.getId().equals(bagInfoThread)) {
                        player.setBagInfoThreadID(threadChannel_.getId());
                        return threadChannel_;
                    }
                }

                // SEARCH FOR EXISTING CLOSED/ARCHIVED THREAD
                // Must `complete` if we're using this channel as part of an interaction that saves the game
                List<ThreadChannel> hiddenThreadChannels =
                        actionsChannel.retrieveArchivedPrivateThreadChannels().complete();
                for (ThreadChannel threadChannel_ : hiddenThreadChannels) {
                    if (threadChannel_.getId().equals(bagInfoThread)) {
                        player.setBagInfoThreadID(threadChannel_.getId());
                        return threadChannel_;
                    }
                }
            }
        } catch (Exception e) {
            BotLogger.error(
                    new LogOrigin(player),
                    "`Player.getBagInfoThread`: Could not find existing Bag Info thead using ID: " + bagInfoThread
                            + " for potential thread name: " + threadName,
                    e);
        }

        // ATTEMPT TO FIND BY NAME
        try {
            if (bagInfoThread != null && !bagInfoThread.isBlank() && !"null".equals(bagInfoThread)) {
                List<ThreadChannel> threadChannels = actionsChannel.getThreadChannels();

                ThreadChannel threadChannel = JdaService.jda.getThreadChannelById(bagInfoThread);
                if (threadChannel != null) return threadChannel;

                // SEARCH FOR EXISTING OPEN THREAD
                for (ThreadChannel threadChannel_ : threadChannels) {
                    if (threadChannel_.getName().equals(threadName)) {
                        player.setBagInfoThreadID(threadChannel_.getId());
                        return threadChannel_;
                    }
                }

                // SEARCH FOR EXISTING CLOSED/ARCHIVED THREAD
                // Must `complete` if we're using this channel as part of an interaction that saves the game
                List<ThreadChannel> hiddenThreadChannels =
                        actionsChannel.retrieveArchivedPrivateThreadChannels().complete();
                for (ThreadChannel threadChannel_ : hiddenThreadChannels) {
                    if (threadChannel_.getName().equals(threadName)) {
                        player.setBagInfoThreadID(threadChannel_.getId());
                        return threadChannel_;
                    }
                }
            }
        } catch (Exception e) {
            BotLogger.error(
                    new LogOrigin(player),
                    "`Player.getBagInfoThread`: Could not find existing Bag Info thead using name: " + threadName,
                    e);
        }
        return null;
    }

    public static boolean playerHasItemInQueue(Player p) {
        return !p.getDraftQueue().Contents.isEmpty();
    }

    public boolean playerQueueIsFull(Player player) {
        Game game = player.getGame();
        int draftQueueCount = player.getDraftQueue().Contents.size();
        boolean isFirstDraft = player.getDraftHand().Contents.isEmpty();
        boolean isQueueFull = draftQueueCount >= getPicksFromNextBags();
        if (!game.getStoredValue("frankenLimitLATERPICK").isEmpty()) {
            isQueueFull = draftQueueCount >= Integer.parseInt(game.getStoredValue("frankenLimitLATERPICK"));
        }
        if (isFirstDraft) {
            isQueueFull = draftQueueCount >= getPicksFromFirstBag();
            if (!game.getStoredValue("frankenLimitFIRSTPICK").isEmpty()) {
                isQueueFull = draftQueueCount >= Integer.parseInt(game.getStoredValue("frankenLimitFIRSTPICK"));
            }
        }
        return isQueueFull;
    }

    @JsonIgnore
    public String getDraftStatusMessage() {
        StringBuilder sb = new StringBuilder();
        sb.append(Texts.getBean().render(Msg.of("setup.bag.status"), Lang.of(owner), owner));
        for (Player player : owner.getRealPlayers()) {
            sb.append("> ");
            if (player.isReadyToPassBag()) {
                sb.append("✅");

            } else {
                sb.append("❌");
            }
            if (owner.getRealPlayers().size() > 10) {
                sb.append(player.getFactionEmoji());
            } else {
                sb.append(player.getRepresentationNoPing());
            }
            sb.append(" (")
                    .append(player.getDraftHand().Contents.size())
                    .append('/')
                    .append(owner.getFrankenBagSize())
                    .append(")");
            if (player.isReadyToPassBag()) {
                sb.append(" "
                        + Texts.getBean()
                                .render(
                                        Msg.of("setup.bag.size")
                                                .with(
                                                        "count",
                                                        player.getCurrentDraftBag()
                                                                .Contents
                                                                .size()),
                                        Lang.of(owner),
                                        owner));
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    @JsonIgnore
    public String getFinishedBuildingMessage() {
        StringBuilder sb = new StringBuilder();
        sb.append(Texts.getBean().render(Msg.of("setup.bag.building"), Lang.of(owner), owner));
        String key = "frankenBuilt";
        for (Player player : owner.getRealPlayers()) {

            String finished = "n".equals(player.getStoredValue(key)) ? "❌" : "✅";
            String ident =
                    owner.getRealPlayers().size() > 10 ? player.getFactionEmoji() : player.getRepresentationNoPing();

            sb.append("> ").append(finished).append(' ').append(ident).append('\n');
        }
        return sb.toString();
    }
}
