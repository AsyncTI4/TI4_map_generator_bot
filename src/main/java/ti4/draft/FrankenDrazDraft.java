package ti4.draft;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.dv8tion.jda.api.components.Component;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.container.Container;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.components.separator.Separator;
import net.dv8tion.jda.api.components.separator.Separator.Spacing;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.draft.items.BlueTileDraftItem;
import ti4.draft.items.FactionDraftItem;
import ti4.draft.items.MonumentDraftItem;
import ti4.draft.items.RedTileDraftItem;
import ti4.draft.items.SpeakerOrderDraftItem;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.PatternHelper;
import ti4.helpers.RandomHelper;
import ti4.helpers.StringHelper;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.message.componentsV2.MessageV2Builder;
import ti4.message.componentsV2.MessageV2Editor;
import ti4.model.DraftErrataModel;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.service.franken.FrankenDraftBagService;
import ti4.service.milty.MiltyDraftManager;
import ti4.service.milty.MiltyService;

public class FrankenDrazDraft extends FrankenDraft {
    public static final String UNLIMITED_KEPT_COMPONENTS_KEY = "frankenDrazUnlimitedKeptComponents";
    public static final String PRIORITY_FACTIONS_KEY = "frankenDrazPriorityFactions";
    public static final String DISCORDANT_STARS_FACTION_LIMITS_KEY = "frankenDrazDiscordantStarsFactionLimits";
    public static final String BLUE_REVERIE_FACTION_LIMITS_KEY = "frankenDrazBlueReverieFactionLimits";
    public static final String LOST_LEGACIES_FACTION_LIMITS_KEY = "frankenDrazLostLegaciesFactionLimits";
    public static final String WFTV_FACTION_LIMITS_KEY = "frankenDrazWftvFactionLimits";
    private static final int DEFAULT_MONUMENT_LIMIT = 2;
    private static final int DEFAULT_FACTION_LIMIT = 6;
    private static final int POST_DRAFT_TEXT_DISPLAY_MAX_LENGTH = Message.MAX_CONTENT_LENGTH - 200;
    private static final Set<String> EXCLUDED_FACTIONS =
            Set.of("lazax", "admins", "franken", "keleresm", "keleresx", "miltymod", "qulane", "neutral", "obsidian");
    private static final List<DraftCategory> POST_DRAFT_COMPONENT_CATEGORIES = List.of(
            DraftCategory.ABILITY,
            DraftCategory.TECH,
            DraftCategory.BREAKTHROUGH,
            DraftCategory.AGENT,
            DraftCategory.COMMANDER,
            DraftCategory.HERO,
            DraftCategory.MECH,
            DraftCategory.FLAGSHIP,
            DraftCategory.COMMODITIES,
            DraftCategory.PN,
            DraftCategory.HOMESYSTEM,
            DraftCategory.STARTINGTECH,
            DraftCategory.STARTINGFLEET,
            DraftCategory.MONUMENT);

    private record PostDraftCategoryPage(List<DraftItem> items, List<ContainerChildComponent> components) {}

    public FrankenDrazDraft(Game owner) {
        super(owner);
    }

    @Override
    public int getItemLimitForCategory(DraftCategory category) {
        if (isFowExcludedCategory(category)) return 0;
        return switch (category) {
            case FACTION -> getFactionDraftLimit();
            case BLUETILE -> 3;
            case REDTILE -> 2;
            case DRAFTORDER -> 1;
            default -> 0;
        };
    }

    private int getFactionDraftLimit() {
        String configuredLimit = getOwner().getStoredValue("frankenLimit" + DraftCategory.FACTION);
        return configuredLimit.isEmpty() ? DEFAULT_FACTION_LIMIT : Integer.parseInt(configuredLimit);
    }

    @Override
    public int getKeptItemLimitForCategory(DraftCategory category) {
        if (isFowExcludedCategory(category)) return 0;
        int limit = switch (category) {
            case ABILITY -> 4;
            case TECH, BLUETILE -> 3;
            case REDTILE -> 2;
            case COMMODITIES, FLAGSHIP, MECH, PN -> 1;
            case HERO, COMMANDER, AGENT, BREAKTHROUGH -> 1;
            case MONUMENT -> getMonumentKeptLimit();
            case DRAFTORDER, STARTINGFLEET, STARTINGTECH, HOMESYSTEM -> 1;
            case FACTION, UNIT, PLOT, MAHACTKING -> 0;
        };
        if (limit > 0 && hasUnlimitedKeptComponents(getOwner())) {
            return Integer.MAX_VALUE;
        }
        return limit;
    }

    public static boolean hasUnlimitedKeptComponents(Game game) {
        return "true".equals(game.getStoredValue(UNLIMITED_KEPT_COMPONENTS_KEY));
    }

    public static int getDefaultMonumentLimit() {
        return DEFAULT_MONUMENT_LIMIT;
    }

    private int getMonumentKeptLimit() {
        String configuredLimit = getOwner().getStoredValue("frankenLimit" + DraftCategory.MONUMENT);
        return configuredLimit.isEmpty() ? DEFAULT_MONUMENT_LIMIT : Integer.parseInt(configuredLimit);
    }

    @Override
    public int getPicksFromFirstBag() {
        return 2;
    }

    @Override
    public int getPicksFromNextBags() {
        return 1;
    }

    @Override
    public String getSaveString() {
        return "frankendraz";
    }

    @Override
    public List<DraftBag> generateBags(Game game) {
        Map<DraftCategory, List<DraftItem>> allDraftableItems = new HashMap<>();
        List<FactionModel> allDraftableFactions = getDraftableFactionsForGame(game);
        List<DraftItem> factionItems = FactionDraftItem.buildAllDraftableItems(allDraftableFactions);
        int factionPoolSize = game.getRealPlayers().size() * getFactionDraftLimit();
        Map<ComponentSource, int[]> sourceLimits = new HashMap<>();
        for (Map.Entry<ComponentSource, String> entry : Map.of(
                        ComponentSource.ds, DISCORDANT_STARS_FACTION_LIMITS_KEY,
                        ComponentSource.blue_reverie, BLUE_REVERIE_FACTION_LIMITS_KEY,
                        ComponentSource.theodisi, LOST_LEGACIES_FACTION_LIMITS_KEY,
                        ComponentSource.wftv, WFTV_FACTION_LIMITS_KEY)
                .entrySet()) {
            String[] limits = game.getStoredValue(entry.getValue()).split("\\|", 2);
            if (limits.length == 2) {
                sourceLimits.put(entry.getKey(), new int[] {Integer.parseInt(limits[0]), Integer.parseInt(limits[1])});
            }
        }
        List<String> factionAliases =
                factionItems.stream().map(DraftItem::getItemId).toList();
        List<String> priorityFactions =
                List.of(PatternHelper.FIN_SEPERATOR_PATTERN.split(game.getStoredValue(PRIORITY_FACTIONS_KEY)));
        List<FactionModel> selectedFactions = MiltyService.createFactionDraft(
                        factionPoolSize, new ArrayList<>(factionAliases), priorityFactions, sourceLimits)
                .stream()
                .map(Mapper::getFaction)
                .filter(java.util.Objects::nonNull)
                .toList();
        List<DraftItem> selectedFactionItems = FactionDraftItem.buildAllItems(selectedFactions);
        Collections.shuffle(selectedFactionItems, RandomHelper.current());
        allDraftableItems.put(DraftCategory.FACTION, selectedFactionItems);
        allDraftableItems.put(DraftCategory.DRAFTORDER, SpeakerOrderDraftItem.buildAllDraftableItems(game));

        MiltyDraftManager draftManager = game.getMiltyDraftManager();
        draftManager.clear();
        initFrankenDraftTiles(draftManager, game);
        allDraftableItems.put(DraftCategory.REDTILE, RedTileDraftItem.buildAllDraftableItems(draftManager, game));
        allDraftableItems.put(DraftCategory.BLUETILE, BlueTileDraftItem.buildAllDraftableItems(draftManager, game));

        List<DraftBag> bags = new ArrayList<>();
        Map<DraftCategory, Integer> missingItems = new HashMap<>();
        for (int i = 0; i < game.getRealPlayers().size(); i++) {
            DraftBag bag = new DraftBag();

            for (Map.Entry<DraftCategory, List<DraftItem>> draftableCollection : allDraftableItems.entrySet()) {
                DraftCategory category = draftableCollection.getKey();
                int categoryLimit = getItemLimitForCategory(category, game);
                for (int j = 0; j < categoryLimit; j++) {
                    if (!draftableCollection.getValue().isEmpty()) {
                        bag.Contents.add(draftableCollection.getValue().removeFirst());
                    } else {
                        missingItems.compute(category, (c, x) -> x == null ? 1 : x + 1);
                    }
                }
            }

            if (!missingItems.isEmpty()) {
                StringBuilder issue = new StringBuilder(
                        game.getPing() + " an issue was encountered while building the FrankenDraz draft.");
                issue.append("\nOne or more bags are missing components.");
                for (var e : missingItems.entrySet()) {
                    issue.append("\n> ")
                            .append(e.getKey().toString())
                            .append(" is missing ")
                            .append(e.getValue())
                            .append(" components.");
                }
                MessageHelper.sendMessageToChannel(game.getActionsChannel(), issue.toString());
                return null;
            }
            bags.add(bag);
        }

        return bags;
    }

    @Override
    public boolean isDraftStageComplete() {
        for (Player player : getOwnerPlayers()) {
            if (!hasExpandedFactionComponents(player.getDraftHand())) {
                return super.isDraftStageComplete();
            }
        }

        for (Player player : getOwnerPlayers()) {
            DraftBag hand = player.getDraftHand();
            if (hand.getCategoryCount(DraftCategory.FACTION) > 0
                    || hand.getCategoryCount(DraftCategory.BLUETILE)
                            != getItemLimitForCategory(DraftCategory.BLUETILE, getOwner())
                    || hand.getCategoryCount(DraftCategory.REDTILE)
                            != getItemLimitForCategory(DraftCategory.REDTILE, getOwner())
                    || hand.getCategoryCount(DraftCategory.DRAFTORDER)
                            != getItemLimitForCategory(DraftCategory.DRAFTORDER, getOwner())) {
                return false;
            }
        }
        return true;
    }

    public static void expandFactionPackages(Game game) {
        BagDraftEventRecorder.recordEnded(game);
        for (Player player : game.getRealPlayers()) {
            DraftBag hand = player.getDraftHand();
            Map<String, DraftItem> expanded = new LinkedHashMap<>();
            for (DraftItem item : hand.Contents) {
                if (item.getItemCategory() != DraftCategory.FACTION) {
                    expanded.putIfAbsent(item.getAlias(), item);
                }
            }
            for (DraftItem item : hand.Contents) {
                if (item instanceof FactionDraftItem factionItem) {
                    for (DraftItem component : factionItem.getComponents(game)) {
                        expanded.putIfAbsent(component.getAlias(), component);
                    }
                }
            }
            if (game.isMonumentsMode()) {
                List<String> draftedFactions = hand.Contents.stream()
                        .filter(FactionDraftItem.class::isInstance)
                        .map(DraftItem::getItemId)
                        .toList();
                for (DraftItem monument : MonumentDraftItem.buildAllItems(game)) {
                    if (Boolean.TRUE.equals(monument.getErrata().getUndraftable())) {
                        continue;
                    }
                    if (draftedFactions.contains(
                            Mapper.getUnit(monument.getItemId()).getFaction().orElse(null))) {
                        expanded.putIfAbsent(monument.getAlias(), monument);
                    }
                }
            }
            hand.Contents.clear();
            hand.Contents.addAll(expanded.values());
        }
    }

    public void sendPostDraftComponentButtons(Player player) {
        expandFactionPackages(player.getGame());
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                Msg.of("setup.frankenDrazDraft.chooseDraftedComponentCategoryView")
                        .build(player.getGame()),
                getPostDraftCategoryButtons(player));
    }

    @ButtonHandler(value = "frankenFactionComponents", save = false)
    private static void showFactionComponents(ButtonInteractionEvent event, Player player, String buttonID) {
        if (player.getGame().getActiveBagDraft() instanceof FrankenDrazDraft frankenDrazDraft) {
            String faction = buttonID.split(";")[1];
            FrankenDrazDraft.sendFactionComponentCards(event, player, faction);
        }
    }

    public static void sendFactionComponentCards(GenericInteractionCreateEvent event, Player player, String faction) {
        FactionDraftItem item = new FactionDraftItem(faction);
        List<DraftItem> components = item.getComponents(player.getGame());
        if (components.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(), "## " + item.getTitle(player.getGame()) + " Components\nNone.");
            return;
        }

        List<Color> accents = FrankenDraftBagService.getAccents();
        List<Container> previewContainers = new ArrayList<>();
        for (DraftItem component : components) {
            previewContainers.addAll(buildFactionComponentContainers(component, player, accents.getFirst()));
            Collections.rotate(accents, -1);
        }
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(), "## " + item.getTitle(player.getGame()) + " Components");
        List<List<Container>> previewBatches = partitionFactionComponentContainers(previewContainers);
        for (List<Container> previewBatch : previewBatches) {
            MessageV2Builder builder = new MessageV2Builder(player.getCardsInfoThread());
            previewBatch.forEach(builder::append);
            builder.send();
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("setup.frankenDrazDraft.closeViewerWhenFinished").build(player.getGame()),
                List.of(Buttons.red(
                        player.factionButtonChecker()
                                + "frankenDrazCloseFactionComponents;"
                                + (previewBatches.size() + 1),
                        "Done")));
    }

    @ButtonHandler(value = "frankenDrazCloseFactionComponents", save = false)
    private static void closeFactionComponents(ButtonInteractionEvent event, Player player, String buttonID) {
        String[] buttonParts = buttonID.split(";", 2);
        if (buttonParts.length != 2) {
            return;
        }

        int messageCount;
        try {
            messageCount = Integer.parseInt(buttonParts[1]);
        } catch (NumberFormatException e) {
            return;
        }
        if (messageCount < 1 || messageCount > 100) {
            return;
        }
        int[] remainingMessages = {messageCount};
        event.getMessage()
                .getChannel()
                .getHistoryBefore(event.getMessage(), 100)
                .queue(
                        messageHistory -> {
                            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
                            List<Message> previewMessages = new ArrayList<>();
                            for (Message message : messageHistory.getRetrievedHistory()) {
                                if (!message.getAuthor().isBot()) continue;
                                if (remainingMessages[0]-- == 0) break;
                                previewMessages.add(message);
                            }
                            if (previewMessages.size() > 1
                                    && event.getMessageChannel() instanceof ThreadChannel threadChannel) {
                                threadChannel.purgeMessages(previewMessages);
                            } else {
                                for (Message previewMessage : previewMessages) {
                                    previewMessage.delete().queue(Consumers.nop(), BotLogger::catchRestError);
                                }
                            }
                        },
                        BotLogger::catchRestError);
    }

    public static void sendFactionComponentCards(GenericInteractionCreateEvent event, String faction) {
        FactionDraftItem item = new FactionDraftItem(faction);
        List<DraftItem> components = item.getComponents(null);
        if (components.isEmpty()) {
            MessageHelper.sendMessageToEventChannel(event, "## " + item.getTitle(null) + " Components\nNone.");
            return;
        }

        List<Color> accents = FrankenDraftBagService.getAccents();
        MessageV2Builder builder = new MessageV2Builder(event.getMessageChannel());
        builder.append("## " + item.getTitle(null) + " Components");
        for (DraftItem component : components) {
            for (Container container : buildFactionComponentContainers(component, null, accents.getFirst())) {
                builder.append(container);
            }
            Collections.rotate(accents, -1);
        }
        builder.sendToThreadIfSplit(faction + " draftable components");
    }

    @ButtonHandler("frankenDrazCategory")
    private static void showFrankenDrazCategory(ButtonInteractionEvent event, Player player, String buttonID) {
        if (player.getGame().getActiveBagDraft() instanceof FrankenDrazDraft frankenDrazDraft) {
            DraftCategory category = DraftCategory.valueOf(buttonID.split(";")[1]);
            frankenDrazDraft.sendPostDraftCategory(player, category);
        }
    }

    public void sendPostDraftCategory(Player player, DraftCategory category) {
        if (!POST_DRAFT_COMPONENT_CATEGORIES.contains(category)) {
            return;
        }

        expandFactionPackages(player.getGame());
        ThreadChannel cardsInfoThread = player.getCardsInfoThread();
        List<Container> containers = buildPostDraftCategoryContainers(player, category);
        if (containers.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    cardsInfoThread,
                    Msg.of("setup.frankenDrazDraft.noDrafted")
                            .with("categoryLabel", String.valueOf(categoryLabel(category)))
                            .build(player.getGame()));
            return;
        }

        for (Container container : containers) {
            MessageV2Builder builder = new MessageV2Builder(cardsInfoThread);
            builder.append(container.withAccentColor(
                    FrankenDraftBagService.getAccents().getFirst()));
            builder.send();
        }
    }

    public void refreshPostDraftCategory(ButtonInteractionEvent event, Player player, DraftCategory category) {
        if (!POST_DRAFT_COMPONENT_CATEGORIES.contains(category)) {
            return;
        }

        List<Container> containers = buildPostDraftCategoryContainers(player, category);
        if (containers.isEmpty()) {
            return;
        }

        MessageV2Editor editor = new MessageV2Editor();
        for (Container container : containers) {
            Container replacement = container.withAccentColor(
                    FrankenDraftBagService.getAccents().getFirst());
            editor.replace(matchesContainerTitle(replacement), replacement);
        }
        editor.applyAroundMessage(event.getMessage(), containers.size() * 2 + 2, changed -> {
            if (!changed) sendPostDraftCategory(player, category);
        });
    }

    @ButtonHandler(value = "frankenDrazCloseCategory", save = false)
    private static void closeFrankenDrazCategory(ButtonInteractionEvent event, Player player, String buttonID) {
        if (player.getGame().getActiveBagDraft() instanceof FrankenDrazDraft frankenDrazDraft) {
            DraftCategory category = DraftCategory.valueOf(buttonID.split(";")[1]);
            frankenDrazDraft.closePostDraftCategory(event, player, category);
            MessageHelper.sendEphemeralMessageToEventChannel(event, "Closed " + category + ".");
        }
    }

    public void closePostDraftCategory(ButtonInteractionEvent event, Player player, DraftCategory category) {
        if (!POST_DRAFT_COMPONENT_CATEGORIES.contains(category)) {
            return;
        }

        int lookback = buildPostDraftCategoryContainers(player, category).size() * 2 + 4;
        event.getMessage()
                .getChannel()
                .getHistoryAround(event.getMessage().getIdLong(), lookback)
                .queue(
                        messageHistory -> {
                            if (isPostDraftCategoryMessage(event.getMessage(), player.getGame(), category)) {
                                event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
                            }
                            for (Message message : messageHistory.getRetrievedHistory()) {
                                if (message.getIdLong() == event.getMessage().getIdLong()
                                        || !message.getAuthor().isBot()) {
                                    continue;
                                }
                                if (isPostDraftCategoryMessage(message, player.getGame(), category)) {
                                    message.delete().queue(Consumers.nop(), BotLogger::catchRestError);
                                }
                            }
                        },
                        BotLogger::catchRestError);
    }

    @Override
    public int getBagSize() {
        return getItemLimitForCategory(DraftCategory.FACTION, getOwner())
                + getItemLimitForCategory(DraftCategory.BLUETILE, getOwner())
                + getItemLimitForCategory(DraftCategory.REDTILE, getOwner())
                + getItemLimitForCategory(DraftCategory.DRAFTORDER, getOwner());
    }

    private List<Player> getOwnerPlayers() {
        return getOwner().getRealPlayers();
    }

    private static List<Button> getPostDraftCategoryButtons(Player player) {
        List<Button> buttons = new ArrayList<>();
        for (DraftCategory category : POST_DRAFT_COMPONENT_CATEGORIES) {
            if (category == DraftCategory.MONUMENT && !player.getGame().isMonumentsMode()) {
                continue;
            }
            String buttonID = player.factionButtonChecker() + "frankenDrazCategory;" + category.name();
            buttons.add(Buttons.gray(buttonID, categoryLabel(category), category.emoji(player.getGame())));
        }
        return buttons;
    }

    private List<Container> buildPostDraftCategoryContainers(Player player, DraftCategory category) {
        List<DraftItem> all = getAvailablePostDraftItems(player, category);
        if (all.isEmpty()) {
            return List.of();
        }

        List<List<DraftItem>> groups = new ArrayList<>();
        List<DraftItem> current = new ArrayList<>();
        for (DraftItem item : all) {
            current.add(item);
            Container candidate =
                    buildPostDraftCategoryContainer(player, category, current, category.title(player.getGame()));
            if (isOversized(candidate) && current.size() > 1) {
                current.removeLast();
                groups.add(current);
                current = new ArrayList<>(List.of(item));
            }
        }
        if (!current.isEmpty()) {
            groups.add(current);
        }

        List<PostDraftCategoryPage> pages = new ArrayList<>();
        for (List<DraftItem> group : groups) {
            List<ContainerChildComponent> components = getPostDraftCategoryComponents(player, group);
            Container candidate = buildPostDraftCategoryContainer(
                    player, category, group, category.title(player.getGame()), components);
            if (isOversized(candidate)) {
                pages.addAll(splitPostDraftCategoryPage(player, category, group, components));
            } else {
                pages.add(new PostDraftCategoryPage(group, components));
            }
        }

        List<Container> containers = new ArrayList<>();
        for (int i = 0; i < pages.size(); i++) {
            String title = category.title(player.getGame());
            if (pages.size() > 1) {
                title += " (" + (i + 1) + "/" + pages.size() + ")";
            }
            PostDraftCategoryPage page = pages.get(i);
            containers.add(buildPostDraftCategoryContainer(player, category, page.items(), title, page.components()));
        }
        return containers;
    }

    private Container buildPostDraftCategoryContainer(
            Player player, DraftCategory category, List<DraftItem> items, String title) {
        return buildPostDraftCategoryContainer(
                player, category, items, title, getPostDraftCategoryComponents(player, items));
    }

    private Container buildPostDraftCategoryContainer(
            Player player,
            DraftCategory category,
            List<DraftItem> items,
            String title,
            List<ContainerChildComponent> itemComponents) {
        List<ContainerChildComponent> components = new ArrayList<>(List.of(TextDisplay.of(title)));
        components.addAll(itemComponents);

        components.addAll(ActionRow.partitionOf(getApplyButtons(player, category, items)));
        components.add(ActionRow.of(Buttons.red(
                player.factionButtonChecker() + "frankenDrazCloseCategory;" + category.name(), "Close Category")));
        return Container.of(components);
    }

    private List<ContainerChildComponent> getPostDraftCategoryComponents(Player player, List<DraftItem> items) {
        List<ContainerChildComponent> components = new ArrayList<>();
        for (DraftItem item : items) {
            if (!components.isEmpty()) components.add(Separator.createDivider(Spacing.LARGE));
            components.addAll(item.getTextDisplays(player.getGame(), player, true));
        }
        return components;
    }

    private List<PostDraftCategoryPage> splitPostDraftCategoryPage(
            Player player, DraftCategory category, List<DraftItem> items, List<ContainerChildComponent> components) {
        List<PostDraftCategoryPage> pages = new ArrayList<>();
        List<ContainerChildComponent> current = new ArrayList<>();
        for (ContainerChildComponent component : splitOversizedTextDisplays(components)) {
            current.add(component);
            Container candidate =
                    buildPostDraftCategoryContainer(player, category, items, category.title(player.getGame()), current);
            if (isOversized(candidate) && current.size() > 1) {
                current.removeLast();
                pages.add(new PostDraftCategoryPage(items, current));
                current = new ArrayList<>(List.of(component));
            }
        }
        if (!current.isEmpty()) {
            pages.add(new PostDraftCategoryPage(items, current));
        }
        return pages;
    }

    private static List<ContainerChildComponent> splitOversizedTextDisplays(List<ContainerChildComponent> components) {
        List<ContainerChildComponent> splitComponents = new ArrayList<>();
        for (ContainerChildComponent component : components) {
            if (component instanceof TextDisplay textDisplay
                    && textDisplay.getContent().length() > POST_DRAFT_TEXT_DISPLAY_MAX_LENGTH) {
                for (String textChunk :
                        StringHelper.chunkMessage(textDisplay.getContent(), POST_DRAFT_TEXT_DISPLAY_MAX_LENGTH)) {
                    splitComponents.add(TextDisplay.of(textChunk));
                }
            } else {
                splitComponents.add(component);
            }
        }
        return splitComponents;
    }

    private List<Button> getApplyButtons(Player player, DraftCategory category, List<DraftItem> items) {
        List<Button> buttons = new ArrayList<>();
        if (isManualSetupCategory(category)) {
            String selected = player.getStoredValue("frankenDrazSetup." + category.name());
            for (DraftItem item : items) {
                buttons.add(Buttons.green(
                                player.factionButtonChecker() + "frankenDrazSelectSetup;" + item.getAlias(),
                                "Select " + item.getShortDescription(),
                                item.getItemEmoji())
                        .withDisabled(item.getAlias().equals(selected)));
            }
            return buttons;
        }
        List<String> appliedItems = player.getStoredList("appliedFrankenItems");
        int limit = getKeptItemLimitForCategory(category);
        int taken = (int) getAvailablePostDraftItems(player, category).stream()
                .filter(item -> appliedItems.contains(item.getAlias()))
                .count();
        boolean atLimit = taken >= limit;

        for (DraftItem item : items) {
            boolean alreadyHas = appliedItems.contains(item.getAlias());
            Button button = item.getAddButton().withDisabled(atLimit);
            if (alreadyHas) button = item.getRemoveButton();
            buttons.add(button);
        }
        return buttons;
    }

    public List<DraftItem> getAvailablePostDraftItems(Player player, DraftCategory category) {
        Map<String, DraftItem> items = new LinkedHashMap<>();
        for (DraftItem item : player.getDraftHand().Contents) {
            if (item.getItemCategory() == category) {
                items.putIfAbsent(item.getAlias(), item);
            }
            for (DraftErrataModel swap : item.getAvailableOptionalSwaps(player.getGame())) {
                if (swap.getItemCategory() == category) {
                    DraftItem optional = DraftItem.generate(swap.getItemCategory(), swap.getItemId());
                    items.putIfAbsent(optional.getAlias(), optional);
                }
            }
        }
        return new ArrayList<>(items.values());
    }

    private static boolean isOversized(Container container) {
        return MessageV2Builder.CountComponents(container) > Message.MAX_COMPONENT_COUNT_IN_COMPONENT_TREE
                || MessageV2Builder.CountCharacters(container) > Message.MAX_CONTENT_LENGTH_COMPONENT_V2;
    }

    private static List<Container> buildFactionComponentContainers(DraftItem component, Player player, Color accent) {
        Game game = player == null ? null : player.getGame();
        List<ContainerChildComponent> components =
                new ArrayList<>(component.getTextDisplaysWithoutLinkedComponents(game, player, true, true));
        appendLinkedComponentText(
                components,
                component.getErrata().getAdditionalComponents(),
                "Additional Added Components",
                game,
                player);
        appendLinkedComponentText(
                components, component.getAvailableOptionalSwaps(game), "Optional Component Swaps", game, player);
        return splitFactionComponentContainers(components, accent);
    }

    private static void appendLinkedComponentText(
            List<ContainerChildComponent> components,
            List<DraftErrataModel> linkedComponents,
            String title,
            Game game,
            Player player) {
        if (linkedComponents.isEmpty()) {
            return;
        }
        components.add(TextDisplay.of("**__" + title + ":__**"));
        for (DraftErrataModel linkedComponent : linkedComponents) {
            DraftItem item = DraftItem.generate(linkedComponent.getItemCategory(), linkedComponent.getItemId());
            components.addAll(item.getTextDisplaysWithoutLinkedComponents(game, player, true, true));
        }
    }

    private static List<Container> splitFactionComponentContainers(
            List<ContainerChildComponent> components, Color accent) {
        List<Container> containers = new ArrayList<>();
        List<ContainerChildComponent> current = new ArrayList<>();
        for (ContainerChildComponent component : components) {
            current.add(component);
            if (isOversized(Container.of(current)) && current.size() > 1) {
                current.removeLast();
                containers.add(Container.of(current).withAccentColor(accent));
                current = new ArrayList<>(List.of(component));
            }
        }
        if (!current.isEmpty()) {
            containers.add(Container.of(current).withAccentColor(accent));
        }
        return containers;
    }

    private static List<List<Container>> partitionFactionComponentContainers(List<Container> previewContainers) {
        List<List<Container>> batches = new ArrayList<>();
        List<Container> batch = new ArrayList<>();
        int componentCount = 0;
        int characterCount = 0;
        for (Container container : previewContainers) {
            int nextComponentCount = MessageV2Builder.CountComponents(container);
            int nextCharacterCount = MessageV2Builder.CountCharacters(container);
            if (!batch.isEmpty()
                    && (componentCount + nextComponentCount > Message.MAX_COMPONENT_COUNT_IN_COMPONENT_TREE
                            || characterCount + nextCharacterCount > Message.MAX_CONTENT_LENGTH_COMPONENT_V2)) {
                batches.add(batch);
                batch = new ArrayList<>();
                componentCount = 0;
                characterCount = 0;
            }
            batch.add(container);
            componentCount += nextComponentCount;
            characterCount += nextCharacterCount;
        }
        if (!batch.isEmpty()) {
            batches.add(batch);
        }
        return batches;
    }

    private static boolean isManualSetupCategory(DraftCategory category) {
        return category == DraftCategory.HOMESYSTEM || category == DraftCategory.STARTINGFLEET;
    }

    private static boolean isPostDraftCategoryMessage(Message message, Game game, DraftCategory category) {
        String categoryTitle = category.title(game);
        return message.getComponentTree().getComponents().stream()
                .filter(Container.class::isInstance)
                .map(Container.class::cast)
                .map(FrankenDrazDraft::getContainerTitle)
                .anyMatch(title ->
                        categoryTitle.equals(title) || (title != null && title.startsWith(categoryTitle + " (")));
    }

    private static Predicate<Component> matchesContainerTitle(Container replacement) {
        String replacementTitle = getContainerTitle(replacement);
        return component -> component instanceof Container container
                && replacementTitle != null
                && replacementTitle.equals(getContainerTitle(container));
    }

    private static String getContainerTitle(Container container) {
        if (container.getComponents().isEmpty()) {
            return null;
        }
        ContainerChildComponent child = container.getComponents().getFirst();
        if (child instanceof TextDisplay textDisplay) {
            return textDisplay.getContent();
        }
        return null;
    }

    private static String categoryLabel(DraftCategory category) {
        return switch (category) {
            case ABILITY -> "Abilities";
            case TECH -> "Faction Techs";
            case BREAKTHROUGH -> "Breakthroughs";
            case AGENT -> "Agents";
            case COMMANDER -> "Commanders";
            case HERO -> "Heroes";
            case MECH -> "Mechs";
            case FLAGSHIP -> "Flagships";
            case COMMODITIES -> "Commodities";
            case PN -> "Promissory Notes";
            case HOMESYSTEM -> "Home Systems";
            case STARTINGTECH -> "Starting Techs";
            case STARTINGFLEET -> "Starting Fleets";
            default -> category.toString();
        };
    }

    private static boolean hasExpandedFactionComponents(DraftBag hand) {
        return hand.getCategoryCount(DraftCategory.HOMESYSTEM) > 0
                || hand.getCategoryCount(DraftCategory.STARTINGFLEET) > 0
                || hand.getCategoryCount(DraftCategory.ABILITY) > 0
                || hand.getCategoryCount(DraftCategory.TECH) > 0
                || hand.getCategoryCount(DraftCategory.AGENT) > 0
                || hand.getCategoryCount(DraftCategory.COMMANDER) > 0
                || hand.getCategoryCount(DraftCategory.HERO) > 0
                || hand.getCategoryCount(DraftCategory.MECH) > 0
                || hand.getCategoryCount(DraftCategory.FLAGSHIP) > 0
                || hand.getCategoryCount(DraftCategory.PN) > 0
                || hand.getCategoryCount(DraftCategory.STARTINGTECH) > 0
                || hand.getCategoryCount(DraftCategory.BREAKTHROUGH) > 0
                || hand.getCategoryCount(DraftCategory.MONUMENT) > 0;
    }

    public static List<FactionModel> getDraftableFactionsForGame(Game game) {
        Map<String, FactionModel> factions = new LinkedHashMap<>();
        for (FactionModel faction : getAllFrankenLegalFactions(game)) {
            factions.put(faction.getAlias(), faction);
        }
        // Frankendraz includes DS and BR by default; the Frankendraft menu excludes either
        // source by adding its factions to bannedFactions when its disable toggle is selected.
        for (FactionModel faction : getAllFrankenLegalFactions(null)) {
            if (faction.getSource() == ComponentSource.ds || faction.getSource() == ComponentSource.blue_reverie) {
                factions.put(faction.getAlias(), faction);
            }
        }
        String[] bannedFactions = PatternHelper.FIN_SEPERATOR_PATTERN.split(game.getStoredValue("bannedFactions"));
        for (String bannedFaction : bannedFactions) {
            factions.remove(bannedFaction);
        }
        factions.entrySet().removeIf(entry -> EXCLUDED_FACTIONS.contains(entry.getKey()));
        return new ArrayList<>(factions.values());
    }
}
