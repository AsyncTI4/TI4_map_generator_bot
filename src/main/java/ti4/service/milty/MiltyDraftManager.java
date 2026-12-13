package ti4.service.milty;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.StringTokenizer;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.Data;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.StringHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.model.TileHelper;
import ti4.model.TileModel;
import ti4.service.draft.DraftMessages;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.MiltyDraftEmojis;
import ti4.service.emoji.TI4Emoji;

@Data
public class MiltyDraftManager {
    private static final Pattern ERONOUS_PATTERN = Pattern.compile("e\\d{1,3}");
    private static final Pattern UNCHARTED_SPACE_PATTERN = Pattern.compile("d\\d{1,3}");
    private static final Pattern MILTY_ = Pattern.compile("milty_");

    private final List<MiltyDraftTile> all = new ArrayList<>();
    private final List<MiltyDraftTile> blue = new ArrayList<>();
    private final List<MiltyDraftTile> red = new ArrayList<>();
    private final List<MiltyDraftSlice> slices = new ArrayList<>();
    private final Map<String, PlayerDraft> draft = new HashMap<>(); // userID

    private int draftIndex;
    private List<String> draftOrder = new ArrayList<>(); // userID
    private List<String> players = new ArrayList<>(); // userID
    private List<String> factionDraft = new ArrayList<>();

    private String mapTemplate;

    private boolean finished;

    @Data
    public static class PlayerDraft {
        private String faction;
        private MiltyDraftSlice slice;
        private Integer position;

        String summary(String doggy) {
            return String.join(" ", factionEmoji(doggy), sliceEmoji(), positionEmoji());
        }

        private String factionEmoji(String doggy) {
            return faction == null
                    ? doggy
                    : FactionEmojis.getFactionIcon(faction).toString();
        }

        private String sliceEmoji() {
            String ord = slice == null ? null : slice.getName();
            return MiltyDraftEmojis.getMiltyDraftEmoji(ord).toString();
        }

        private String positionEmoji() {
            int ord = position == null ? -1 : position;
            return MiltyDraftEmojis.getSpeakerPickEmoji(ord).toString();
        }

        @JsonIgnore
        String save() {
            String factionStr = faction == null ? "null" : faction;
            String sliceStr = slice == null ? "null" : slice.getName();
            String orderStr = position == null ? "null" : Integer.toString(position);
            return String.join(",", factionStr, sliceStr, orderStr);
        }
    }

    public void addDraftTile(MiltyDraftTile draftTile) {
        String id = draftTile.getTile().getTileID();
        if (all.stream().anyMatch(t -> t.getTile().getTileID().equals(id))) {
            return;
        }

        TierList draftTileTier = draftTile.getTierList();
        switch (draftTileTier) {
            case high, mid, low -> blue.add(draftTile);
            case red, anomaly -> red.add(draftTile);
        }
        all.add(draftTile);
    }

    private String getCurrentDraftPlayer() {
        if (draftOrder.size() <= draftIndex) return null;
        return draftOrder.get(draftIndex);
    }

    private String getNextDraftPlayer() {
        if (draftOrder.size() <= draftIndex + 1) return null;
        return draftOrder.get(draftIndex + 1);
    }

    public Player getCurrentDraftPlayer(Game game) {
        String user = getCurrentDraftPlayer();
        if (user == null) return null;
        return game.getPlayer(user);
    }

    public Player getNextDraftPlayer(Game game) {
        String user = getNextDraftPlayer();
        if (user == null) return null;
        return game.getPlayer(user);
    }

    private void setNextPlayerInDraft() {
        draftIndex++;
    }

    public void replacePlayer(String oldUID, String newUID) {
        // Update player list
        List<String> newPlayers = new ArrayList<>();
        players.forEach(p -> newPlayers.add(p.equals(oldUID) ? newUID : p));
        players.clear();
        players.addAll(newPlayers);

        // Update draft order
        List<String> newDraftOrder = new ArrayList<>();
        draftOrder.forEach(p -> newDraftOrder.add(p.equals(oldUID) ? newUID : p));
        draftOrder.clear();
        draftOrder.addAll(newDraftOrder);

        // Update player draft keys
        Map<String, PlayerDraft> newDraft = new HashMap<>();
        draft.forEach((k, v) -> newDraft.put(k.equals(oldUID) ? newUID : k, v));
        draft.clear();
        draft.putAll(newDraft);
    }

    public List<MiltyDraftTile> getBlue() {
        return new ArrayList<>(blue);
    }

    public List<MiltyDraftTile> getRed() {
        return new ArrayList<>(red);
    }

    public void addSlice(MiltyDraftSlice slice) {
        slices.add(slice);
    }

    public void setPlayers(List<String> draftOrder) {
        players = draftOrder;

        for (String player : draftOrder) {
            if (!draft.containsKey(player)) {
                draft.put(player, new PlayerDraft());
            }
        }
    }

    public PlayerDraft getPlayerDraft(Player player) {
        return draft.get(player.getUserID());
    }

    public PlayerDraft getPlayerDraft(String player) {
        return draft.get(player);
    }

    public void setFactionDraft(List<String> factions) {
        factionDraft.clear();
        factionDraft.addAll(factions);
    }

    public List<String> allRemainingOptionsForActive() {
        List<String> remaining = new ArrayList<>();
        if (getCurrentDraftPlayer() == null) return remaining;
        PlayerDraft active = getPlayerDraft(getCurrentDraftPlayer());
        if (active.getSlice() == null) {
            for (MiltyDraftSlice slice : slices)
                if (!isSliceTaken(slice.getName())) remaining.add("Slice " + slice.getName());
        }
        if (active.getFaction() == null) {
            for (String faction : factionDraft) if (!isFactionTaken(faction)) remaining.add(faction);
        }
        if (active.getPosition() == null) {
            for (int i = 1; i <= players.size(); i++)
                if (!isOrderTaken(i)) remaining.add(StringHelper.ordinal(i) + " pick");
        }
        return remaining;
    }

    public List<FactionModel> remainingFactions() {
        List<FactionModel> ls = new ArrayList<>();
        for (String faction : factionDraft) {
            FactionModel model = Mapper.getFaction(faction);
            if (model == null || isFactionTaken(faction)) continue;
            ls.add(model);
        }
        return ls;
    }

    public List<FactionModel> pickedFactions() {
        List<FactionModel> ls = new ArrayList<>();
        for (String faction : factionDraft) {
            FactionModel model = Mapper.getFaction(faction);
            if (model == null || !isFactionTaken(faction)) continue;
            ls.add(model);
        }
        return ls;
    }

    public List<FactionModel> allFactions() {
        List<FactionModel> ls = new ArrayList<>();
        for (String faction : factionDraft) {
            FactionModel model = Mapper.getFaction(faction);
            if (model == null) continue;
            ls.add(model);
        }
        return ls;
    }

    public void init(Game game) {
        clear();
        MiltyDraftHelper.initDraftTiles(this, game);
    }

    // TODO (Jazz): Integrate this directly in the manager. For now, it's just dumb and hacky
    public void init(List<ComponentSource> sources) {
        clear();
        MiltyDraftHelper.initDraftTiles(this, sources);
    }

    @JsonIgnore
    public void clearSlices() {
        slices.clear();
    }

    @JsonIgnore
    public void clear() {
        clearSlices();
        all.clear();
        blue.clear();
        red.clear();
        draft.clear();
        draftOrder.clear();
        players.clear();
        factionDraft.clear();
        draftIndex = 0;
    }

    @JsonIgnore
    public MiltyDraftSlice getSlice(String sliceName) {
        for (MiltyDraftSlice s : slices) {
            if (s.getName().equals(sliceName)) {
                return s;
            }
        }
        return null;
    }

    @JsonIgnore
    private boolean isSliceTaken(String sliceName) {
        for (PlayerDraft pd : draft.values()) {
            if (pd.getSlice() != null && pd.getSlice().getName().equals(sliceName)) {
                return true;
            }
        }
        return false;
    }

    @JsonIgnore
    private boolean isOrderTaken(int value) {
        for (PlayerDraft pd : draft.values()) {
            if (pd.getPosition() != null && pd.getPosition() == value) {
                return true;
            }
        }
        return false;
    }

    @JsonIgnore
    public boolean isFactionTaken(String faction) {
        for (PlayerDraft pd : draft.values()) {
            if (pd.getFaction() != null && pd.getFaction().equals(faction)) {
                return true;
            }
        }
        return false;
    }

    @JsonIgnore
    public void doMiltyPick(GenericInteractionCreateEvent event, Game game, String buttonID, Player player) {
        if (applyMiltyPick(event, game, buttonID, player)) {
            ButtonHelper.updateMap(game, event);
        }
    }

    private boolean applyMiltyPick(GenericInteractionCreateEvent event, Game game, String buttonID, Player player) {
        String userId = player.getUserID();
        MessageChannel mainGameChannel = game.getMainGameChannel();
        if (draftIndex >= draftOrder.size()) {
            return FinishDraftService.finishDraft(event, this, game);
        }
        if (getCurrentDraftPlayer() == null || !userId.equals(getCurrentDraftPlayer())) {
            if (event instanceof ButtonInteractionEvent bevent) {
                bevent.getHook()
                        .sendMessage(Texts.getBean().render(Msg.of("setup.draft.notUp"), Lang.of(game), game))
                        .setEphemeral(true)
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            } else {
                event.getMessageChannel()
                        .sendMessage(Texts.getBean().render(Msg.of("setup.draft.fail"), Lang.of(game), game))
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
            return false;
        }

        boolean auto = buttonID.startsWith("miltyAuto_");
        boolean force = buttonID.startsWith("miltyForce_");
        boolean queue = buttonID.startsWith("miltyQueue_");
        String draftPick = buttonID.replace("milty_", "")
                .replace("miltyAuto_", "")
                .replace("miltyForce_", "")
                .replace("miltyQueue_", "");
        String category = draftPick.substring(0, draftPick.indexOf('_'));
        String item = draftPick.substring(draftPick.indexOf('_') + 1);

        String errorMessage = switch (category) {
            case "slice" -> draftSlice(Lang.of(game), userId, item);
            case "faction" -> draftFaction(Lang.of(game), userId, item);
            case "order" -> draftSpeakerOrder(Lang.of(game), userId, item);
            default -> "Error parsing milty button press: " + buttonID;
        };

        // Oopsiedoops
        if (errorMessage != null) {
            if (event instanceof ButtonInteractionEvent bevent) {
                bevent.getHook()
                        .sendMessage(errorMessage)
                        .setEphemeral(true)
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            } else {
                event.getMessageChannel().sendMessage(errorMessage).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            return false;
        }

        MiltyDraftEventRecorder.recordPick(game, player, category, item, pickSource(auto, force, queue));

        // Send success message
        String middle = " " + Texts.getBean().render(Msg.of("setup.draft.pick"), Lang.of(game), game) + " ";
        if (auto) middle = " " + Texts.getBean().render(Msg.of("setup.draft.auto"), Lang.of(game), game) + " ";
        if (force) middle = " " + Texts.getBean().render(Msg.of("setup.draft.force"), Lang.of(game), game) + " ";
        if (queue) middle = " " + Texts.getBean().render(Msg.of("setup.draft.queue"), Lang.of(game), game) + " ";
        try {
            String drafted = player.getPing() + middle
                    + switch (category) {
                        case "slice" ->
                            Texts.getBean().render(Msg.of("setup.draft.slice").with("id", item), Lang.of(game), game);
                        case "faction" ->
                            DraftMessages.factionName(
                                    item,
                                    Mapper.getFaction(item).getFactionTitle().replace("Keleres - Mentak", "Keleres"),
                                    Lang.of(game));
                        case "order" ->
                            Lang.of(game).isEnglish()
                                    ? StringHelper.ordinal(Integer.parseInt(item)) + " pick"
                                    : Texts.getBean()
                                            .render(Msg.of("setup.draft.order").with("id", item), Lang.of(game), game);
                        default -> "Error parsing milty button press: " + buttonID;
                    }
                    + "!";
            MessageHelper.sendMessageToChannel(mainGameChannel, drafted);
        } catch (Exception e) {
            // Shouldn't get errors here, but fallback to a boring message
            String drafted = player.getPing() + middle + item;
            MessageHelper.sendMessageToChannel(mainGameChannel, drafted);
        }

        if ("faction".equals(category) && item.contains("keleres")) {
            MiltyService.offerKeleresSetupButtons(this, player);
        }

        boolean mapChanged = false;
        try {
            mapChanged = MiltyDraftHelper.buildPartialMap(game);
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(event, game), "err", e);
        }

        setNextPlayerInDraft();
        if (draftIndex < draftOrder.size()) {
            game.updateActivePlayer(getCurrentDraftPlayer(game));

            // Check if the next player only has one option to pick
            String fauxPlayerPick = null;
            Player nextDrafter = getCurrentDraftPlayer(game);
            PlayerDraft pd = getPlayerDraft(nextDrafter);
            if (pd.getPosition() == null && pd.getFaction() != null && pd.getSlice() != null) {
                fauxPlayerPick = getAutoButtonID(getPositionButtons());
            } else if (pd.getSlice() == null && pd.getFaction() != null && pd.getPosition() != null) {
                fauxPlayerPick = getAutoButtonID(getSliceButtons());
            } else if (pd.getFaction() == null && pd.getPosition() != null && pd.getSlice() != null) {
                fauxPlayerPick = getAutoButtonID(getFactionButtons());
            }

            if (fauxPlayerPick != null) {
                mapChanged |= applyMiltyPick(event, game, fauxPlayerPick, nextDrafter);
            } else {
                if (getQueuedPick(nextDrafter, game) != null) {
                    mapChanged |= applyMiltyPick(event, game, getQueuedPick(nextDrafter, game), nextDrafter);
                } else {
                    MiltyDraftDisplayService.updateDraftInformation(event, this, game, category);
                    MiltyDraftDisplayService.pingCurrentDraftPlayer(this, game, false);
                }
            }
            if (!getQueueButtons(player, game).isEmpty()
                    && getQueuedPick(player, game) == null
                    && player != nextDrafter) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        player.getRepresentation() + " "
                                + Texts.getBean().render(Msg.of("setup.draft.offer"), Lang.of(game), game),
                        getQueueButtons(player, game));
            }
        } else {
            MessageHelper.sendMessageToChannel(
                    mainGameChannel,
                    game.getPing() + " " + Texts.getBean().render(Msg.of("setup.draft.finished"), Lang.of(game), game));
            mapChanged |= FinishDraftService.finishDraft(event, this, game);
            game.updateActivePlayer(null);
        }
        return mapChanged;
    }

    private static String pickSource(boolean auto, boolean force, boolean queue) {
        if (auto) return "AUTO";
        if (force) return "FORCE";
        if (queue) return "QUEUE";
        return "BUTTON";
    }

    private String getQueuedPick(Player player, Game game) {
        String queued = game.getStoredValue(player.getUserID() + "queuedMiltyPick");
        if (queued == null || queued.isEmpty()) return null;
        String[] queuedPicks = queued.split("_");
        String legitPick = null;
        for (String pick : queuedPicks) {
            if (pick.isEmpty()) continue;
            pick = pick.replace("fin", "_");
            PlayerDraft current = getPlayerDraft(player);
            String category = pick.substring(0, pick.indexOf('_'));
            String item = pick.substring(pick.indexOf('_') + 1);
            boolean noError = switch (category) {
                case "slice" -> current.getSlice() == null && !isSliceTaken(item) && getSlice(item) != null;
                case "faction" ->
                    current.getFaction() == null && !isFactionTaken(item) && Mapper.getFaction(item) != null;
                case "order" -> current.getPosition() == null && !isOrderTaken(Integer.parseInt(item));
                default -> false;
            };
            if (noError) {
                legitPick = "miltyQueue_" + pick;
                break;
            }
        }
        if (legitPick == null) {
            game.setStoredValue(player.getUserID() + "queuedMiltyPick", "");
        }
        return legitPick;
    }

    private static String getAutoButtonID(List<Button> buttons) {
        if (buttons.size() == 1)
            return MILTY_.matcher(buttons.getFirst().getCustomId()).replaceFirst("miltyAuto_");
        return null;
    }

    private String draftSlice(SupportedLanguage lang, String player, String sliceName) {
        PlayerDraft current = getPlayerDraft(player);
        MiltyDraftSlice slice = getSlice(sliceName);
        if (current.getSlice() != null) return Texts.getBean().render(Msg.of("setup.draft.hasSlice"), lang, null);
        if (isSliceTaken(sliceName))
            return Texts.getBean().render(Msg.of("setup.draft.sliceTaken").with("id", sliceName), lang, null);
        if (slice == null)
            return Texts.getBean().render(Msg.of("setup.draft.badSlice").with("id", sliceName), lang, null);

        // Success
        current.setSlice(slice);
        return null;
    }

    private String draftSpeakerOrder(SupportedLanguage lang, String player, String order) {
        PlayerDraft current = getPlayerDraft(player);
        if (current.getPosition() != null) return Texts.getBean().render(Msg.of("setup.draft.hasOrder"), lang, null);
        try {
            int draftedSpeakerOrder = Integer.parseInt(order);
            if (isOrderTaken(draftedSpeakerOrder))
                return Texts.getBean().render(Msg.of("setup.draft.taken"), lang, null);

            // Success
            current.setPosition(draftedSpeakerOrder);
            return null;
        } catch (Exception e) {
            return Texts.getBean().render(Msg.of("setup.draft.badOrder"), lang, null);
        }
    }

    private String draftFaction(SupportedLanguage lang, String player, String faction) {
        PlayerDraft current = getPlayerDraft(player);
        FactionModel factionModel = Mapper.getFaction(faction);
        if (current.getFaction() != null) return Texts.getBean().render(Msg.of("setup.draft.hasFaction"), lang, null);
        if (isFactionTaken(faction))
            return Texts.getBean().render(Msg.of("setup.draft.factionTaken").with("id", faction), lang, null);
        if (factionModel == null || !factionDraft.contains(faction))
            return Texts.getBean().render(Msg.of("setup.draft.badFaction").with("id", faction), lang, null);

        // Success
        current.setFaction(faction);
        return null;
    }

    public List<Button> getSliceButtons() {
        List<Button> sliceButtons = new ArrayList<>();
        for (MiltyDraftSlice slice : slices) {
            if (isSliceTaken(slice.getName())) continue;
            sliceButtons.add(Buttons.green(
                    "milty_slice_" + slice.getName(), " ", MiltyDraftEmojis.getMiltyDraftEmoji(slice.getName())));
        }
        return sliceButtons;
    }

    public List<Button> getFactionButtons() {
        return getFactionButtons(SupportedLanguage.EN);
    }

    public List<Button> getFactionButtons(SupportedLanguage language) {
        List<Button> factionButtons = new ArrayList<>();
        for (String faction : factionDraft) {
            FactionModel model = Mapper.getFaction(faction);
            if (model == null || isFactionTaken(faction)) continue;

            String name = model.getFactionName();
            if (faction.startsWith("keleres")) name = "The Council Keleres";
            factionButtons.add(Buttons.gray(
                    "milty_faction_" + faction,
                    DraftMessages.factionName(faction, name, language),
                    model.getFactionEmoji()));
        }
        return factionButtons;
    }

    public List<Button> getPositionButtons() {
        List<Button> orderButtons = new ArrayList<>();
        for (int speakerOrder = 1; speakerOrder <= players.size(); speakerOrder++) {
            if (isOrderTaken(speakerOrder)) continue;
            orderButtons.add(Buttons.green(
                    "milty_order_" + speakerOrder, " ", MiltyDraftEmojis.getSpeakerPickEmoji(speakerOrder)));
        }
        return orderButtons;
    }

    public List<Button> getQueueButtons(Player player, Game game) {
        PlayerDraft current = getPlayerDraft(player);
        List<Button> queueButtons = new ArrayList<>();
        if (current.getPosition() == null) {
            queueButtons.addAll(getPositionButtons());
        }
        if (current.getSlice() == null) {
            queueButtons.addAll(getSliceButtons());
        }
        if (current.getFaction() == null) {
            queueButtons.addAll(getFactionButtons(Lang.of(game)));
        }
        List<Button> queueButtons2 = new ArrayList<>();
        for (Button b : queueButtons) {
            String newID = MILTY_.matcher(b.getCustomId()).replaceFirst("queueMilyPick_");
            b = b.withCustomId(newID);
            if (game.getStoredValue(player.getUserID() + "queuedMiltyPick")
                    .contains(newID.replace("queueMilyPick_", "").replace("_", "fin"))) continue;
            queueButtons2.add(b);
        }
        return queueButtons2;
    }

    public String getOverallSummaryString(Game game) {
        int padding = String.format("%s", players.size()).length() + 1;
        String goodDogOfTheDay = TI4Emoji.getRandomGoodDog().toString();
        StringBuilder sb = new StringBuilder(DraftMessages.Heading.SUMMARY.text(game));
        int pickNum = 1;
        for (String p : players) {
            Player player = game.getPlayer(p);
            PlayerDraft picks = getPlayerDraft(p);
            sb.append("\n> `").append(Helper.leftpad(pickNum + ".", padding)).append("` ");
            sb.append(picks.summary(goodDogOfTheDay)).append(' ');

            String next = getNextDraftPlayer();
            String current = getCurrentDraftPlayer();
            if (next != null && p.equals(getNextDraftPlayer())) sb.append("*");
            if (current != null && p.equals(getCurrentDraftPlayer())) sb.append("**__");
            sb.append(
                    player == null
                            ? Texts.getBean().render(Msg.of("setup.draft.unknown"), Lang.of(game), game)
                            : player.getUserName());
            if (current != null && p.equals(getCurrentDraftPlayer()))
                sb.append("   <- " + Texts.getBean().render(Msg.of("setup.draft.current"), Lang.of(game), game));
            if (next != null && p.equals(getNextDraftPlayer()))
                sb.append("   <- " + Texts.getBean().render(Msg.of("setup.draft.next"), Lang.of(game), game));
            if (current != null && p.equals(getCurrentDraftPlayer())) sb.append("__**");
            if (next != null && p.equals(getNextDraftPlayer())) sb.append("*");

            pickNum++;
        }
        return sb.toString();
    }

    // SAVE AND LOAD
    public String superSaveMessage() {
        try {
            String sliceStr = String.join(
                    ";", slices.stream().map(MiltyDraftSlice::ttsString).toList());
            String factionStr = String.join(",", factionDraft);
            String playerStr = String.join(",", players);
            String picksStr = String.join(
                    ";", players.stream().map(p -> getPlayerDraft(p).save()).toList());
            String templateStr = mapTemplate;

            List<String> lesserSaves =
                    Arrays.asList(sliceStr, factionStr, playerStr, picksStr, /* messagesStr, */ templateStr);
            return String.join("|", lesserSaves);
        } catch (Exception e) {
            return "error";
        }
    }

    public void loadSuperSaveString(String saveString) throws Exception {
        StringTokenizer bigTokenizer = new StringTokenizer(saveString, "|");
        boolean ignoreMessageIDs = false;
        if (bigTokenizer.countTokens() == 5) {
            ignoreMessageIDs = true;
        } else if (bigTokenizer.countTokens() != 6) {
            throw new Exception("Bad milty draft save string: " + saveString);
        }

        // Slices
        String slices = bigTokenizer.nextToken();
        loadSlicesFromString(slices);

        // Factions
        String factionStr = bigTokenizer.nextToken();
        List<String> factions = new ArrayList<>(Arrays.asList(factionStr.split(",")));
        setFactionDraft(factions);

        // Players
        String playersStr = bigTokenizer.nextToken();
        List<String> players = new ArrayList<>(Arrays.asList(playersStr.split(",")));
        List<String> playersReversed = new ArrayList<>(players);
        Collections.reverse(playersReversed);
        List<String> draftOrder = new ArrayList<>(players);
        draftOrder.addAll(playersReversed);
        draftOrder.addAll(players);
        this.draftOrder = draftOrder;
        setPlayers(players);

        // Picks
        String picksStr = bigTokenizer.nextToken();
        StringTokenizer pickTokenizer = new StringTokenizer(picksStr, ";");
        int index = 0;
        while (pickTokenizer.hasMoreTokens()) {
            String player = players.get(index);
            StringTokenizer currentPicks = new StringTokenizer(pickTokenizer.nextToken(), ",");
            if (draftFaction(SupportedLanguage.EN, player, currentPicks.nextToken()) == null) setNextPlayerInDraft();
            if (draftSlice(SupportedLanguage.EN, player, currentPicks.nextToken()) == null) setNextPlayerInDraft();
            if (draftSpeakerOrder(SupportedLanguage.EN, player, currentPicks.nextToken()) == null)
                setNextPlayerInDraft();
            index++;
        }

        // if (!ignoreMessageIDs) {
        // DEPRECATED
        // StringTokenizer messageIds =
        // new StringTokenizer(bigTokenizer.nextToken(), ",");
        // }

        // Map Template
        String savedTemplate = bigTokenizer.nextToken();
        mapTemplate = savedTemplate;
    }

    public void loadSlicesFromString(String str) throws Exception {
        int sliceIndex = 1;
        StringTokenizer sliceTokenizer = new StringTokenizer(str, ";");
        while (sliceTokenizer.hasMoreTokens()) {
            loadSliceFromString(sliceTokenizer.nextToken(), sliceIndex);
            sliceIndex++;
        }
    }

    private void loadSliceFromString(String str, int index) throws Exception {
        String[] tiles = str.split(",");
        List<MiltyDraftTile> draftTiles = new ArrayList<>();
        for (String id : tiles) {
            MiltyDraftTile tile = findTile(id);
            draftTiles.add(tile);
        }
        MiltyDraftSlice slice = new MiltyDraftSlice();
        slice.setTiles(draftTiles);
        slice.setName(Character.toString(index - 1 + 'A'));
        slices.add(slice);
    }

    private MiltyDraftTile findTile(String id) throws Exception {
        String tileId = AliasHandler.resolveTile(id);
        MiltyDraftTile result = all.stream()
                .filter(t -> t.getTile().getTileID().equals(tileId))
                .findFirst()
                .orElse(null);
        if (result == null) {
            MiltyDraftHelper.addDraftTile(this, tileId);
            TileModel tileRequested = TileHelper.getTileById(tileId);
            if (tileRequested == null) {
                throw unknownTile(id);
            }
            Set<ComponentSource> currentsources = all.stream()
                    .map(t -> t.getTile().getTileModel().getSource())
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            if (tileRequested.getSource() != null) currentsources.add(tileRequested.getSource());
            if (UNCHARTED_SPACE_PATTERN.matcher(tileId).matches()) currentsources.add(ComponentSource.uncharted_space);
            if (ERONOUS_PATTERN.matcher(tileId).matches()) currentsources.add(ComponentSource.eronous);
            MiltyDraftHelper.initDraftTiles(this, new ArrayList<>(currentsources));
            result = all.stream()
                    .filter(t -> t.getTile().getTileID().equals(tileId))
                    .findFirst()
                    .orElse(null);
            if (result == null) {
                throw unknownTile(id);
            }
        }
        return result;
    }

    private static Exception unknownTile(String id) {
        String shown = id.length() > 40 ? id.substring(0, 40) + "..." : id;
        return new Exception("Could not find tile `" + shown
                + "`. Separate tiles within a slice with commas and slices with `;` or `|`.");
    }
}
