package ti4.service.franken;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.components.container.Container;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.components.separator.Separator;
import net.dv8tion.jda.api.components.separator.Separator.Spacing;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.requests.RestAction;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.draft.BagDraft;
import ti4.draft.BagDraftEventRecorder;
import ti4.draft.DraftBag;
import ti4.draft.DraftCategory;
import ti4.draft.DraftItem;
import ti4.draft.FrankenDraft;
import ti4.draft.FrankenDrazDraft;
import ti4.draft.InauguralSpliceFrankenDraft;
import ti4.draft.items.FactionDraftItem;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.RandomHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.GameMessage;
import ti4.message.GameMessageManager;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.message.componentsV2.MessageV2Builder;
import ti4.model.MapPositionMapper;
import ti4.model.Mapper;
import ti4.service.draft.PlayerSetupService;
import ti4.service.draft.PlayerSetupState;
import ti4.service.emoji.CardEmojis;
import ti4.service.fow.GMService;
import ti4.service.game.SetOrderService;

@UtilityClass
public class FrankenDraftBagService {

    public static final String ACTION_NAME = "frankenDraftAction;";
    private static final int FACTIONS_PER_CONTAINER = 7;

    public static List<Color> getAccents() {
        return new ArrayList<>(List.of(
                Color.decode("#ff0000"),
                Color.decode("#f07008"),
                Color.decode("#f7f318"),
                Color.decode("#0dd117"),
                Color.decode("#1900ff"),
                Color.decode("#b307ec")));
    }

    public static final List<DraftCategory> componentCategories = List.of(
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
            DraftCategory.STARTINGTECH,
            DraftCategory.UNIT,
            DraftCategory.MONUMENT,
            DraftCategory.MAHACTKING);

    public static final List<DraftCategory> TFcomponentCategories = List.of(
            DraftCategory.ABILITY,
            DraftCategory.TECH,
            DraftCategory.AGENT,
            DraftCategory.COMMANDER,
            DraftCategory.HERO,
            DraftCategory.MECH,
            DraftCategory.FLAGSHIP,
            DraftCategory.COMMODITIES,
            DraftCategory.PN,
            DraftCategory.STARTINGTECH,
            DraftCategory.UNIT,
            DraftCategory.MAHACTKING,
            DraftCategory.REDTILE,
            DraftCategory.BLUETILE,
            DraftCategory.STARTINGFLEET,
            DraftCategory.HOMESYSTEM,
            DraftCategory.DRAFTORDER);

    public static void applyDraftBags(GenericInteractionCreateEvent event, Game game) {
        applyDraftBags(event, game, true);
    }

    public static void applyDraftBags(GenericInteractionCreateEvent event, Game game, boolean includeGameSetup) {
        if (includeGameSetup) {
            setSpeakerOrder(game);
        }

        List<Color> accents = getAccents();
        for (Player player : game.getRealPlayers()) {
            ThreadChannel cardsInfoThread = player.getCardsInfoThread();
            if (cardsInfoThread == null) {
                BotLogger.warning("Cannot apply Franken draft bag for " + player.getUserName() + " in game "
                        + game.getName() + " because their cards info thread is null.");
                continue;
            }

            player.setStoredValue("frankenBuilt", "n");
            if (game.getActiveBagDraft() instanceof FrankenDrazDraft frankenDrazDraft) {
                frankenDrazDraft.sendPostDraftComponentButtons(player);
            } else {
                for (DraftCategory category : componentCategories) {
                    for (Container container : postDraftCategoryContainers(player, category)) {
                        MessageV2Builder builder = new MessageV2Builder(cardsInfoThread);
                        builder.append(container.withAccentColor(accents.getFirst()));
                        Collections.rotate(accents, -1);
                        builder.send();
                    }
                }
            }

            if (game.isTwilightsFallMode()) {
                List<Button> buttons = new ArrayList<>();

                List<MessageEmbed> embeds = new ArrayList<>();
                embeds.add(Mapper.getTech("wavelength").getRepresentationEmbed(false, false, Lang.of(game)));
                embeds.add(Mapper.getTech("antimatter").getRepresentationEmbed(false, false, Lang.of(game)));

                String msg = Texts.getBean()
                        .render(
                                Msg.of("setup.bag.keep").with("player", player.getRepresentation()),
                                Lang.of(game),
                                game);
                MessageHelper.sendMessageToChannelWithEmbeds(cardsInfoThread, msg, embeds);
                buttons.add(Buttons.green(
                        "getTech_wavelength__noPay__comp", Msg.of("setup.bag.wavelength.button"), Lang.of(game)));
                buttons.add(Buttons.green(
                        "getTech_antimatter__noPay__comp", Msg.of("setup.bag.antimatter.button"), Lang.of(game)));
                MessageHelper.sendMessageToChannel(
                        cardsInfoThread,
                        Texts.getBean().render(Msg.of("setup.bag.tech"), Lang.of(game), game),
                        buttons);
                MessageHelper.sendMessageToChannel(
                        cardsInfoThread,
                        Texts.getBean().render(Msg.of("setup.bag.tech"), Lang.of(game), game),
                        buttons);
            }

            MessageV2Builder builder = new MessageV2Builder(cardsInfoThread);
            builder.append(FrankenFactionDisplay.draftPage(player, 0));
            builder.send();
        }
        BagDraftEventRecorder.recordEnded(game);

        if (includeGameSetup) {
            if (!game.isFowMode()) {
                game.setShowMapSetup(true);
            }

            MessageChannel channel = game.isFowMode() ? GMService.getGMChannel(game) : game.getMainGameChannel();
            MessageV2Builder builder = new MessageV2Builder(channel);
            builder.append(Texts.getBean().render(Msg.of("setup.bag.after"), Lang.of(game), game));
            builder.append(Buttons.green(
                    "deal2SOToAll", Msg.of("setup.map.deal.button"), Lang.of(game), CardEmojis.SecretObjectiveAlt));
            builder.send();
        }
    }

    private static void setSpeakerOrder(Game game) {
        List<User> users = game.getPlayers().values().stream()
                .filter(player -> player.getDraftHand() != null)
                .filter(player -> player.getDraftHand().getDraftedSpeakerOrder() != null)
                .sorted(Comparator.comparing(p -> p.getDraftHand().getDraftedSpeakerOrder()))
                .map(Player::getUser)
                .toList();
        SetOrderService.setPlayerOrder(null, game, users);
    }

    public static String getBagReceipt(Player player) {
        DraftBag bag = player.getCurrentDraftBag();
        StringBuilder sb = new StringBuilder();
        for (DraftCategory cat : DraftCategory.values()) {
            if (bag.getCategoryCount(cat) == 0) continue;
            sb.append(cat.title(player.getGame())).append("\n");
            for (DraftItem item : bag.Contents) {
                if (item.getItemCategory() != cat) continue;
                sb.append("> ").append(item.getShortDescription()).append('\n');
            }
        }
        return sb.toString();
    }

    public static void displayPlayerHand(Game game, Player player) {
        String message = Texts.getBean()
                .render(
                        Msg.of("setup.bag.hand").with("cards", getCurrentHandRepresentation(game, player)),
                        Lang.of(game),
                        game);
        MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), message);
    }

    public static void showPlayerBag(Game game, Player player) {
        BagDraft draft = game.getActiveBagDraft();
        ThreadChannel bagChannel = draft.regenerateBagChannel(player);
        if (player.isReadyToPassBag()) {
            MessageHelper.sendMessageToChannel(
                    draft.findExistingBagChannel(player),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.bag.waiting").with("player", player.getRepresentationUnfogged()),
                                    Lang.of(game),
                                    game));
            return;
        }

        List<DraftItem> draftables = new ArrayList<>(player.getCurrentDraftBag().Contents);
        List<DraftItem> undraftables = new ArrayList<>(player.getCurrentDraftBag().Contents);
        draftables.removeIf(draftItem -> !draftItem.isDraftable(player));
        undraftables.removeIf(draftItem -> draftItem.isDraftable(player));

        // Send the bag contents to the draft thread
        List<Color> accents = getAccents();
        MessageV2Builder builder = new MessageV2Builder(bagChannel);
        for (DraftCategory cat : DraftCategory.values()) {
            List<DraftItem> items = player.getCurrentDraftBag().getCategory(cat);
            if (draft instanceof FrankenDrazDraft
                    && cat == DraftCategory.FACTION
                    && items.size() > FACTIONS_PER_CONTAINER) {
                int containerCount = Math.ceilDiv(items.size(), FACTIONS_PER_CONTAINER);
                for (int i = 0; i < items.size(); i += FACTIONS_PER_CONTAINER) {
                    int containerNumber = i / FACTIONS_PER_CONTAINER + 1;
                    List<DraftItem> containerItems =
                            items.subList(i, Math.min(i + FACTIONS_PER_CONTAINER, items.size()));
                    for (Container container : draftBagCategoryContainers(
                            player,
                            DraftCategory.FACTION,
                            containerItems,
                            " (" + containerNumber + "/" + containerCount + ")")) {
                        builder.append(container.withAccentColor(accents.getFirst()));
                        Collections.rotate(accents, -1);
                    }
                }
            } else {
                for (Container container : draftBagCategoryContainers(player, cat, items, "")) {
                    builder.append(container.withAccentColor(accents.getFirst()));
                    Collections.rotate(accents, -1);
                }
            }
        }
        builder.send();

        //
        int draftQueueCount = player.getDraftQueue().Contents.size();
        boolean isQueueFull = draft.playerQueueIsFull(player);

        String actor = player.getRepresentationUnfogged();
        if (draftables.isEmpty()) {
            String msg = Texts.getBean().render(Msg.of("setup.bag.none").with("player", actor), Lang.of(game), game);
            MessageHelper.sendMessageToChannel(bagChannel, msg);
        } else if (!isQueueFull) {
            String msg = Texts.getBean().render(Msg.of("setup.bag.pick").with("player", actor), Lang.of(game), game);
            MessageHelper.sendMessageToChannel(bagChannel, msg);
        }

        if (draftQueueCount > 0 || draftables.isEmpty()) {
            List<Button> queueButtons = new ArrayList<>();
            if (isQueueFull || draftables.isEmpty()) {
                queueButtons.add(Buttons.green(
                        player.factionButtonChecker() + "frankenDraftAction;confirm_draft",
                        Msg.of("setup.bag.confirm.button"),
                        Lang.of(game)));
            }
            queueButtons.add(Buttons.red(
                    player.factionButtonChecker() + "frankenDraftAction;reset_queue",
                    Msg.of("setup.bag.reset.button"),
                    Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(
                    bagChannel,
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.bag.queue").with("cards", getDraftQueueRepresentation(player)),
                                    Lang.of(game),
                                    game),
                    queueButtons);

            if (isQueueFull || draftables.isEmpty()) {
                MessageHelper.sendMessageToChannel(
                        bagChannel,
                        Texts.getBean()
                                .render(
                                        Msg.of("setup.bag.confirm").with("player", player.getRepresentationUnfogged()),
                                        Lang.of(game),
                                        game));
            }
        }
    }

    public static void passBags(Game game) {
        // Clear the status message so it will be regenerated
        GameMessageManager.remove(game.getName(), GameMessageType.BAG_DRAFT);
        game.getActiveBagDraft().passBags();
        for (Player p2 : game.getRealPlayers()) {
            showPlayerBag(game, p2);
        }
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(), Texts.getBean().render(Msg.of("setup.bag.passed"), Lang.of(game), game));
        updateDraftStatusMessage(game);
    }

    private static List<Container> draftBagCategoryContainers(
            Player player, DraftCategory cat, List<DraftItem> items, String titleSuffix) {
        Game game = player.getGame();
        int catLimit = FrankenDraft.getItemLimitForCategory(cat, game);
        if (catLimit == 0) return List.of();

        List<List<DraftItem>> groups = splitItemsIntoContainers(
                items, group -> buildDraftBagCategoryContainer(player, cat, group, titleSuffix));
        return buildCategoryContainers(
                groups, titleSuffix, (group, suffix) -> buildDraftBagCategoryContainer(player, cat, group, suffix));
    }

    private static Container buildDraftBagCategoryContainer(
            Player player, DraftCategory cat, List<DraftItem> items, String titleSuffix) {
        Game game = player.getGame();
        int catLimit = FrankenDraft.getItemLimitForCategory(cat, game);

        List<ContainerChildComponent> components = new ArrayList<>();
        int amtTaken = player.getDraftHand().getCategoryCount(cat);
        amtTaken += player.getDraftQueue().getCategoryCount(cat);
        String progress = " (" + amtTaken + "/" + catLimit + ")";
        components.add(TextDisplay.of(cat.title(game) + progress + titleSuffix));

        if (items.isEmpty()) {
            components.add(TextDisplay.of(Texts.getBean().render(Msg.of("setup.bag.empty"), Lang.of(game), game)));
        } else {
            // Add each item to the container
            for (DraftItem item : items) {
                if (components.size() > 1) components.add(Separator.createDivider(Spacing.LARGE));
                components.addAll(item.getTextDisplays(game, player, cat != DraftCategory.FACTION));
                if (item instanceof FactionDraftItem) {
                    String buttonID = player.factionButtonChecker() + "frankenFactionComponents;" + item.getItemId();
                    components.add(ActionRow.of(Buttons.gray(
                            buttonID, Msg.of("setup.bag.showItems.button"), Lang.of(game), item.getItemEmoji())));
                }
            }
            // Then either...
            if (!DraftItem.isDraftable(player, cat)) {
                // ... Indicate the category is undraftable
                String undraftable = "-# " + DraftItem.undraftableReason(player, cat);
                components.add(TextDisplay.of(undraftable));
            } else {
                // ... Or add buttons to the container
                List<Button> buttons = getSelectionButtons(player, cat, items);
                if (!buttons.isEmpty()) components.addAll(ActionRow.partitionOf(buttons));
            }
        }
        return Container.of(components);
    }

    private static List<Button> getSelectionButtons(Player player, DraftCategory cat, List<DraftItem> items) {
        List<Button> buttons = new ArrayList<>();
        boolean draftable = DraftItem.isDraftable(player, cat);
        if (!items.isEmpty()) {
            for (DraftItem item : items) {
                String buttonID = player.factionButtonChecker() + ACTION_NAME + item.getAlias();
                Button b = Buttons.green(buttonID, item.getShortDescription(), item.getItemEmoji());
                if (!draftable) b = b.asDisabled().withStyle(ButtonStyle.DANGER);
                buttons.add(b);
            }
        }
        return buttons;
    }

    public static List<Container> postDraftCategoryContainers(Player player, DraftCategory cat) {
        Game game = player.getGame();
        List<DraftItem> items = player.getDraftHand().getDistinctCategory(cat);
        if (items.isEmpty()) {
            return List.of();
        }
        List<List<DraftItem>> groups = splitItemsIntoContainers(
                items, group -> buildPostDraftCategoryContainer(player, cat, group, cat.title(game)));
        return buildCategoryContainers(
                groups,
                "",
                (group, suffix) -> buildPostDraftCategoryContainer(player, cat, group, cat.title(game) + suffix));
    }

    private static Container buildPostDraftCategoryContainer(
            Player player, DraftCategory cat, List<DraftItem> items, String title) {
        List<ContainerChildComponent> components = new ArrayList<>();
        components.add(TextDisplay.of(title));
        for (DraftItem item : items) {
            if (components.size() > 1) components.add(Separator.createDivider(Spacing.LARGE));
            components.addAll(item.getTextDisplays(player.getGame(), player, true));
        }
        components.addAll(ActionRow.partitionOf(getApplyButtons(player, cat, items)));
        return Container.of(components);
    }

    private static List<List<DraftItem>> splitItemsIntoContainers(
            List<DraftItem> items, java.util.function.Function<List<DraftItem>, Container> containerBuilder) {
        if (items.isEmpty()) {
            return List.of(List.of());
        }
        List<List<DraftItem>> groups = new ArrayList<>();
        List<DraftItem> current = new ArrayList<>();
        for (DraftItem item : items) {
            current.add(item);
            if (isOversized(containerBuilder.apply(current)) && current.size() > 1) {
                current.removeLast();
                groups.add(current);
                current = new ArrayList<>(List.of(item));
            }
        }
        groups.add(current);
        return groups;
    }

    private static List<Container> buildCategoryContainers(
            List<List<DraftItem>> groups,
            String titleSuffix,
            java.util.function.BiFunction<List<DraftItem>, String, Container> containerBuilder) {
        List<Container> containers = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            String suffix = titleSuffix;
            if (groups.size() > 1) {
                suffix += " (" + (i + 1) + "/" + groups.size() + ")";
            }
            containers.add(containerBuilder.apply(groups.get(i), suffix));
        }
        return containers;
    }

    private static boolean isOversized(Container container) {
        return MessageV2Builder.CountComponents(container) > Message.MAX_COMPONENT_COUNT_IN_COMPONENT_TREE
                || MessageV2Builder.CountCharacters(container) > Message.MAX_CONTENT_LENGTH_COMPONENT_V2;
    }

    private static List<Button> getApplyButtons(Player player, DraftCategory cat, List<DraftItem> items) {
        List<Button> buttons = new ArrayList<>();

        List<String> appliedItems = player.getStoredList("appliedFrankenItems");
        int limit = player.getGame().getActiveBagDraft().getKeptItemLimitForCategory(cat);
        int taken = player.getDraftHand().getCategoryAppliedCount(appliedItems, cat);
        boolean atLimit = taken >= limit;

        for (DraftItem item : items) {
            boolean alreadyHas = appliedItems.contains(item.getAlias());
            Button b = item.getAddButton().withDisabled(atLimit);
            if (alreadyHas) b = item.getRemoveButton();
            buttons.add(b);
        }
        return buttons;
    }

    public static String getLongCategoryRepresentation(BagDraft draft, DraftBag bag, DraftCategory cat, Game game) {
        StringBuilder sb = new StringBuilder();
        sb.append("### ").append(cat.toString()).append(" (");
        if (game.isTwilightsFallMode() && "tech".equalsIgnoreCase(cat.toString())) {
            sb = new StringBuilder();
            sb.append("### ").append("ABILITY ").append(" (");
        }
        if (game.isTwilightsFallMode() && "agent".equalsIgnoreCase(cat.toString())) {
            sb = new StringBuilder();
            sb.append("### ").append("GENOME ").append(" (");
        }
        if (draft instanceof FrankenDraft) {
            sb.append(bag.getCategoryCount(cat)).append('/').append(FrankenDraft.getItemLimitForCategory(cat, game));
        } else {
            sb.append(bag.getCategoryCount(cat)).append('/').append(draft.getItemLimitForCategory(cat));
        }
        sb.append("):\n");
        for (DraftItem item : bag.getCategory(cat)) {
            sb.append("> ").append(item.getShortDescription()).append('\n');
            sb.append("> - ").append(item.getLongDescription(game)).append('\n');
        }
        return sb.toString();
    }

    private static String getCurrentHandRepresentation(Game game, Player player) {
        return game.getActiveBagDraft().getLongBagRepresentation(player.getDraftHand(), game);
    }

    private static String getDraftQueueRepresentation(Player player) {
        StringBuilder sb = new StringBuilder();
        DraftBag currentBag = player.getDraftQueue();
        for (DraftItem item : currentBag.Contents) {
            sb.append(buildItemDescription(item, player.getGame()));
            sb.append('\n');
        }

        return sb.toString();
    }

    private static String buildItemDescription(DraftItem item, Game game) {
        StringBuilder sb = new StringBuilder();
        try {
            sb.append("### ").append(item.getItemEmoji()).append(' ');
            sb.append(item.getShortDescription()).append("\n> ");
            sb.append(item.getLongDescription(game));
        } catch (Exception e) {
            sb.append("ERROR BUILDING DESCRIPTION FOR ").append(item.getAlias());
        }
        return sb.toString();
    }

    public static void clearPlayerHands(Game game) {
        for (Player player : game.getRealPlayers()) {
            player.setDraftHand(new DraftBag());
        }
    }

    public static void startDraft(Game game) {
        BagDraft draft = game.getActiveBagDraft();
        List<DraftBag> bags = draft.generateBags(game);
        if (bags == null) return;

        Collections.shuffle(bags, RandomHelper.current());
        List<Player> realPlayers = game.getRealPlayers();
        for (int i = 0; i < realPlayers.size(); i++) {
            Player player = realPlayers.get(i);
            BagDraft.giveBagToPlayer(bags.get(i), player);
            player.resetDraftQueue();

            showPlayerBag(game, player);
        }
        BagDraftEventRecorder.recordStarted(game);

        // Clear the status message so it will be regenerated
        GameMessageManager.remove(game.getName(), GameMessageType.BAG_DRAFT);

        int first = draft.getPicksFromFirstBag();
        if (!game.getStoredValue("frankenLimitFIRSTPICK").isEmpty()) {
            first = Integer.parseInt(game.getStoredValue("frankenLimitFIRSTPICK"));
        }
        int next = draft.getPicksFromNextBags();
        if (!game.getStoredValue("frankenLimitLATERPICK").isEmpty()) {
            next = Integer.parseInt(game.getStoredValue("frankenLimitLATERPICK"));
        }
        String draftName = "Franken Draft";
        if (draft instanceof InauguralSpliceFrankenDraft) {
            draftName = "Inaugural Splice";
        } else if (draft instanceof FrankenDrazDraft) {
            draftName = "FrankenDraz";
        }

        String message;
        if (first == next) {
            message = Texts.getBean()
                    .render(
                            Msg.of("setup.bag.same")
                                    .with("ping", game.getPing())
                                    .with("draft", draftName)
                                    .with("first", first),
                            Lang.of(game),
                            game);
        } else {
            message = Texts.getBean()
                    .render(
                            Msg.of("setup.bag.different")
                                    .with("ping", game.getPing())
                                    .with("draft", draftName)
                                    .with("first", first)
                                    .with("next", next),
                            Lang.of(game),
                            game);
        }

        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message);
    }

    public static void setUpFrankenFactions(Game game, GenericInteractionCreateEvent event, boolean force) {
        List<Player> players = new ArrayList<>(game.getPlayers().values());
        if (game.isFowMode()) {
            players.removeAll(game.getPlayers().values().stream()
                    .filter(player -> player.getPrivateChannel() == null)
                    .toList());
        }
        int index = 1;
        StringBuilder sb =
                new StringBuilder(Texts.getBean().render(Msg.of("setup.bag.preparing"), Lang.of(game), game));
        List<Integer> emojiNum = new ArrayList<>(
                List.of(3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26));
        Collections.shuffle(emojiNum, RandomHelper.current());
        boolean skipped = false;
        for (Player player : players) {
            if (player.isRealPlayer() && !force) {
                sb.append(Texts.getBean()
                        .render(
                                Msg.of("setup.bag.already").with("player", player.getRepresentationNoPing()),
                                Lang.of(game),
                                game));
                skipped = true;
                continue;
            }
            String faction = "franken" + (index <= 24 ? emojiNum.get(index - 1) : index);
            String tempHomeSystemLocation = String.valueOf(500 + index);
            if (!Mapper.isValidFaction(faction) || !MapPositionMapper.isTilePositionValid(tempHomeSystemLocation)) {
                continue;
            }

            PlayerSetupState setupState = new PlayerSetupState(faction, tempHomeSystemLocation, false);
            PlayerSetupService.setupPlayer(setupState, player, game, event);
            sb.append("\n> ").append(player.getRepresentationNoPing());
            index++;
        }
        if (skipped && !game.isTwilightsFallMode()) {
            sb.append(Texts.getBean().render(Msg.of("setup.bag.skipped"), Lang.of(game), game));
        }
        sb.append(Texts.getBean().render(Msg.of("setup.bag.finished"), Lang.of(game), game));
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), sb.toString());
    }

    public static void updateDraftStatusMessage(Game game) {
        String msg = game.getActiveBagDraft().getDraftStatusMessage();
        GameMessageType type = GameMessageType.BAG_DRAFT;
        Optional<GameMessage> gm = GameMessageManager.getOne(game.getName(), type);
        gm.ifPresentOrElse(updateStatusMessage(game, msg, type), sendNewStatusMessage(game, msg, type));
    }

    public static void updateFinishedBuildingMessage(Game game) {
        String msg = game.getActiveBagDraft().getFinishedBuildingMessage();
        GameMessageType type = GameMessageType.BAG_DRAFT;
        Optional<GameMessage> gm = GameMessageManager.getOne(game.getName(), type);
        gm.ifPresentOrElse(updateStatusMessage(game, msg, type), sendNewStatusMessage(game, msg, type));
    }

    private static Consumer<GameMessage> updateStatusMessage(Game game, String newMsg, GameMessageType type) {
        MessageChannel channel = game.getActionsChannel();
        return gm -> channel.retrieveMessageById(gm.messageId())
                .flatMap(m -> m.editMessage(newMsg))
                .onErrorFlatMap(err -> {
                    BotLogger.catchRestError(err);
                    return sendDraftMessageToActionsChannel(game, newMsg, type);
                })
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static Runnable sendNewStatusMessage(Game game, String msg, GameMessageType type) {
        return () ->
                sendDraftMessageToActionsChannel(game, msg, type).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static RestAction<Message> sendDraftMessageToActionsChannel(Game game, String msg, GameMessageType type) {
        String name = game.getName();
        long date = game.getLastModifiedDate();
        return game.getActionsChannel()
                .sendMessage(msg)
                .onSuccess(m -> GameMessageManager.replace(name, new GameMessage(m.getId(), type, date)));
    }
}
