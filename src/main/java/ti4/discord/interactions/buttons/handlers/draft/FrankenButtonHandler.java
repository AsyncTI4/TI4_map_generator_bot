package ti4.discord.interactions.buttons.handlers.draft;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.Component;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.container.Container;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.components.section.Section;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import org.apache.commons.lang3.math.NumberUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.draft.BagDraft;
import ti4.draft.BagDraftEventRecorder;
import ti4.draft.DraftBag;
import ti4.draft.DraftCategory;
import ti4.draft.DraftItem;
import ti4.draft.FrankenDrazDraft;
import ti4.draft.InauguralSpliceFrankenDraft;
import ti4.draft.TwilightsFallFrankenDraft;
import ti4.draft.items.MonumentDraftItem;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.GameMessageManager;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.message.componentsV2.MessageV2Builder;
import ti4.message.componentsV2.MessageV2Editor;
import ti4.model.DraftErrataModel;
import ti4.service.draft.DraftButtonService;
import ti4.service.draft.MantisMapBuildContext;
import ti4.service.draft.MantisMapBuildService;
import ti4.service.emoji.CardEmojis;
import ti4.service.fow.GMService;
import ti4.service.franken.FrankenAbilityService;
import ti4.service.franken.FrankenBreakthroughService;
import ti4.service.franken.FrankenDraftBagService;
import ti4.service.franken.FrankenFactionDisplay;
import ti4.service.franken.FrankenFactionService;
import ti4.service.franken.FrankenFactionTechService;
import ti4.service.franken.FrankenHomeService;
import ti4.service.franken.FrankenLeaderService;
import ti4.service.franken.FrankenMapBuildContextHelper;
import ti4.service.franken.FrankenPlotService;
import ti4.service.franken.FrankenPromissoryService;
import ti4.service.franken.FrankenStartingTechService;
import ti4.service.franken.FrankenStatsService;
import ti4.service.franken.FrankenUnitService;

@UtilityClass
public class FrankenButtonHandler {

    @ButtonHandler("frankenItemAdd")
    private static void resolveFrankenItemAddButton(ButtonInteractionEvent event, Player player, String buttonID) {
        String frankenItem = buttonID.replace("frankenItemAdd", "");
        DraftItem draftItem = DraftItem.generateFromAlias(frankenItem);
        resolveFrankenItemAdd(event, player, draftItem);
        if (player.getGame().getActiveBagDraft() instanceof FrankenDrazDraft frankenDrazDraft) {
            frankenDrazDraft.refreshPostDraftCategory(event, player, draftItem.getItemCategory());
        } else {
            refreshContainers(event, player);
        }
    }

    public static void resolveFrankenItemAdd(ButtonInteractionEvent event, Player player, DraftItem item) {
        if (item.getItemCategory() == DraftCategory.MONUMENT
                && !MonumentDraftItem.isAvailable(player.getGame(), item.getItemId())) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Msg.of("setup.bag.unavailable").build(player.getGame()));
            return;
        }
        applyFrankenItemToPlayer(event, player, item);
        // Handle Errata
        if (!player.getGame().isTwilightsFallMode()) {
            if (item.hasAdditionalComponents()) { // Auto-add Additional Components
                MessageHelper.sendEphemeralMessageToEventChannel(
                        event, Msg.of("setup.bag.extras").build(player.getGame()));
                for (DraftErrataModel i : item.getErrata().getAdditionalComponents()) {
                    DraftItem addl = DraftItem.generate(i.getItemCategory(), i.getItemId());
                    applyFrankenItemToPlayer(event, player, addl);
                }
            }
            if (item.hasOptionalSwaps()
                    && !(player.getGame().getActiveBagDraft() instanceof FrankenDrazDraft)) { // Offer Optional Swaps
                StringBuilder msg =
                        new StringBuilder(Msg.of("setup.bag.optional").build(player.getGame()));
                for (DraftErrataModel i : item.getErrata().getOptionalSwaps()) {
                    DraftItem addl = DraftItem.generate(i.getItemCategory(), i.getItemId());
                    if (addl.getItemCategory() == DraftCategory.MONUMENT
                            && !MonumentDraftItem.isAvailable(player.getGame(), addl.getItemId())) {
                        continue;
                    }
                    if (player.getDraftHand().containsAlias(addl.getAlias())) {
                        continue;
                    }
                    player.getDraftHand().Contents.add(addl);
                    msg.append("\n> ").append(addl.getTitle(player.getGame()));
                }
                MessageHelper.sendEphemeralMessageToEventChannel(event, msg.toString());
            }
        }
    }

    @ButtonHandler("frankenItemRemove")
    private static void resolveFrankenItemRemoveButton(ButtonInteractionEvent event, String buttonID, Player player) {
        String frankenItem = buttonID.replace("frankenItemRemove", "");
        DraftItem draftItem = DraftItem.generateFromAlias(frankenItem);
        resolveFrankenItemRemove(event, player, draftItem);
        if (player.getGame().getActiveBagDraft() instanceof FrankenDrazDraft frankenDrazDraft) {
            frankenDrazDraft.refreshPostDraftCategory(event, player, draftItem.getItemCategory());
        } else {
            refreshContainers(event, player);
        }
    }

    public static void resolveFrankenItemRemove(ButtonInteractionEvent event, Player player, DraftItem item) {
        removeFrankenItemFromPlayer(event, player, item);
        if (!player.getGame().isTwilightsFallMode()) {
            if (item.hasAdditionalComponents()) { // Auto-add Additional Components
                MessageHelper.sendEphemeralMessageToEventChannel(
                        event, Msg.of("setup.bag.removed").build(player.getGame()));
                for (DraftErrataModel i : item.getErrata().getAdditionalComponents()) {
                    DraftItem addl = DraftItem.generate(i.getItemCategory(), i.getItemId());
                    removeFrankenItemFromPlayer(event, player, addl);
                }
            }
            if (item.hasOptionalSwaps()
                    && !(player.getGame().getActiveBagDraft() instanceof FrankenDrazDraft)) { // Remove Optional Swaps
                StringBuilder msg = new StringBuilder(Msg.of("setup.bag.swaps").build(player.getGame()));
                for (DraftErrataModel i : item.getErrata().getOptionalSwaps()) {
                    DraftItem addl = DraftItem.generate(i.getItemCategory(), i.getItemId());
                    msg.append("\n> ").append(addl.getTitle(player.getGame()));

                    player.getDraftHand().Contents.remove(addl);
                    if (!player.getDraftHand().Contents.contains(addl)) {
                        // doesn't have the item available from multiple sources
                        removeFrankenItemFromPlayer(event, player, addl);
                        msg.append(" " + Msg.of("setup.bag.removedFaction").build(player.getGame()));
                    }
                }
                MessageHelper.sendEphemeralMessageToEventChannel(event, msg.toString());
            }
        }
    }

    @ButtonHandler("frankenDrazSelectSetup")
    private static void selectFrankenDrazSetup(ButtonInteractionEvent event, Player player, String buttonID) {
        if (!(player.getGame().getActiveBagDraft() instanceof FrankenDrazDraft draft)) return;
        DraftItem item = DraftItem.generateFromAlias(buttonID.split(";", 2)[1]);
        DraftCategory category = item.getItemCategory();
        if (category != DraftCategory.HOMESYSTEM && category != DraftCategory.STARTINGFLEET) return;
        if (!draft.getAvailablePostDraftItems(player, category).contains(item)) return;
        String key = "frankenDrazSetup." + category.name();
        String previous = player.getStoredValue(key);
        if (item.getAlias().equals(previous)) return;
        if (!previous.isEmpty()) {
            DraftItem previousItem = DraftItem.generateFromAlias(previous);
            for (DraftErrataModel additional : previousItem.getErrata().getAdditionalComponents()) {
                removeFrankenItemFromPlayer(
                        event, player, DraftItem.generate(additional.getItemCategory(), additional.getItemId()));
            }
        }
        player.setStoredValue(key, item.getAlias());
        for (DraftErrataModel additional : item.getErrata().getAdditionalComponents()) {
            applyFrankenItemToPlayer(
                    event, player, DraftItem.generate(additional.getItemCategory(), additional.getItemId()));
        }
        MessageHelper.sendEphemeralMessageToEventChannel(
                event,
                "Selected " + item.getShortDescription()
                        + ". This does not add the home system tile or starting units to the map. Please either setup manually or use the home system and starting fleet selection for the actual tile and fleet during mantis build/random slices build.");
        draft.refreshPostDraftCategory(event, player, category);
    }

    @ButtonHandler(value = "factionEmbedRefresh", save = false)
    private static void factionEmbedRefresh(ButtonInteractionEvent event, Player player) {
        showFactionPage(event, player, 0);
    }

    @ButtonHandler(value = FrankenFactionDisplay.PAGE_BUTTON_PREFIX, save = false)
    private static void factionDisplayPage(ButtonInteractionEvent event, Player player, String buttonID) {
        int page = NumberUtils.toInt(buttonID.substring(FrankenFactionDisplay.PAGE_BUTTON_PREFIX.length()));
        showFactionPage(event, player, page);
    }

    private static void showFactionPage(ButtonInteractionEvent event, Player player, int page) {
        Container container = FrankenFactionDisplay.draftPage(player, page);
        MessageV2Editor editor = new MessageV2Editor();
        editor.replace(FrankenButtonHandler::isFactionDisplay, container);
        if (!editor.applyToMessage(event.getMessage())) {
            MessageV2Builder builder = new MessageV2Builder(event.getMessageChannel());
            builder.append(container);
            builder.send();
        }
    }

    @ButtonHandler("finishedBuilding")
    private static void finishedBuildingFaction(Game game, Player player, ButtonInteractionEvent event) {
        String key = "frankenBuilt";
        player.setStoredValue(key, "y");

        List<Container> summaryPages = FrankenFactionDisplay.summaryPages(player);
        if (game.isFowMode()) {
            // FoW games have no table talk channel,
            // and collected for the GMs in the activity-log thread.
            sendFactionSummary(player.getCorrectChannel(), summaryPages);
            GMService.postToActivityThread(game, summaryPages);
        } else {
            TextChannel tabletalk = game.getTableTalkChannel();
            sendFactionSummary(tabletalk == null ? game.getMainGameChannel() : tabletalk, summaryPages);
        }

        FrankenDraftBagService.updateFinishedBuildingMessage(game);
        ButtonHelper.deleteMessage(event);
        for (Player p : game.getRealPlayers()) {
            if ("n".equals(p.getStoredValue(key))) return;
        }

        MessageChannel channel = game.isFowMode() ? GMService.getGMChannel(game) : game.getMainGameChannel();
        MessageV2Builder builder = new MessageV2Builder(channel);

        if (game.isTwilightsFallMode()) {
            return;
        }
        builder.append(Msg.of("setup.bag.ready").with("ping", game.getPing()).build(game));
        builder.append(Buttons.green(
                "deal2SOToAll", Msg.of("setup.map.deal.button"), Lang.of(game), CardEmojis.SecretObjectiveAlt));
        builder.send();
    }

    private static void sendFactionSummary(MessageChannel channel, List<Container> summaryPages) {
        if (channel == null) return;
        MessageV2Builder builder = new MessageV2Builder(channel, true);
        summaryPages.forEach(builder::append);
        builder.send();
    }

    private static void applyFrankenItemToPlayer(ButtonInteractionEvent event, Player player, DraftItem item) {
        if (item.getItemCategory() == DraftCategory.MONUMENT
                && !MonumentDraftItem.isAvailable(player.getGame(), item.getItemId())) {
            return;
        }
        String alias = item.getAlias();
        boolean alreadyHas = player.getStoredList("appliedFrankenItems").contains(alias);
        player.addToStoredList("appliedFrankenItems", alias);
        if (alreadyHas) return;

        String itemID = item.getItemId();
        switch (item.getItemCategory()) {
            case MAHACTKING -> FrankenFactionService.setFaction(event, player, itemID);
            case ABILITY -> FrankenAbilityService.addAbilities(event, player, List.of(itemID));
            case TECH -> FrankenFactionTechService.addFactionTechs(event, player, List.of(itemID));
            case BREAKTHROUGH -> FrankenBreakthroughService.addBreakthrough(event, player, itemID);
            case AGENT, COMMANDER, HERO -> FrankenLeaderService.addLeaders(event, player, List.of(itemID));
            case MECH, FLAGSHIP, UNIT -> FrankenUnitService.addUnits(event, player, List.of(itemID), false);
            case MONUMENT -> FrankenUnitService.addUnits(event, player, List.of(itemID), true);
            case COMMODITIES -> FrankenStatsService.addStartingComms(event, player, item);
            case PN -> FrankenPromissoryService.addPromissoryNotes(event, player.getGame(), player, List.of(itemID));
            case STARTINGTECH -> FrankenStartingTechService.addStartingTech(event, player, itemID);
            case PLOT -> FrankenPlotService.addPlot(event, player, itemID);
            case HOMESYSTEM -> FrankenHomeService.replaceHomeSystem(event, player, item);
            default ->
                MessageHelper.sendMessageToEventChannel(
                        event,
                        Msg.of("setup.bag.add")
                                .with("category", item.getItemCategory().toString())
                                .build(player.getGame()));
        }
    }

    private static void removeFrankenItemFromPlayer(ButtonInteractionEvent event, Player player, DraftItem item) {
        String alias = item.getAlias();
        player.removeFromStoredList("appliedFrankenItems", alias);
        boolean stillHas = player.getStoredList("appliedFrankenItems").contains(alias);
        if (stillHas) return;

        String itemID = item.getItemId();
        switch (item.getItemCategory()) {
            case MAHACTKING -> FrankenFactionService.unsetFaction(event, player, itemID);
            case ABILITY -> FrankenAbilityService.removeAbilities(event, player, List.of(itemID));
            case TECH -> FrankenFactionTechService.removeFactionTechs(event, player, List.of(itemID));
            case BREAKTHROUGH -> FrankenBreakthroughService.removeBreakthrough(event, player, itemID);
            case AGENT, COMMANDER, HERO -> FrankenLeaderService.removeLeaders(event, player, List.of(itemID));
            case MECH, FLAGSHIP, UNIT -> FrankenUnitService.removeUnits(event, player, List.of(itemID));
            case MONUMENT -> FrankenUnitService.removeMonuments(event, player, List.of(itemID));
            case COMMODITIES -> FrankenStatsService.removeStartingComms(event, player, item);
            case PN -> FrankenPromissoryService.removePromissoryNotes(event, player, List.of(itemID));
            case STARTINGTECH -> FrankenStartingTechService.removeStartingTech(event, player, itemID);
            case PLOT -> FrankenPlotService.removePlot(event, player, itemID);
            case HOMESYSTEM -> FrankenHomeService.removeHomeSystem(event, player, item);
            default ->
                MessageHelper.sendMessageToEventChannel(
                        event,
                        Msg.of("setup.bag.remove")
                                .with("category", item.getItemCategory().toString())
                                .build(player.getGame()));
        }
    }

    private static boolean titlesMatch(Container c1, Container c2) {
        if (c1.getComponents().isEmpty() || c2.getComponents().isEmpty()) return false;
        ContainerChildComponent child1 = c1.getComponents().getFirst();
        ContainerChildComponent child2 = c2.getComponents().getFirst();

        if (child1 instanceof TextDisplay d1 && child2 instanceof TextDisplay d2) {
            return d1.getContent().equals(d2.getContent());
        } else return child1 instanceof Section && child2 instanceof Section;
    }

    private static Stream<Button> getButtons(ContainerChildComponent child) {
        if (child instanceof ActionRow ar) {
            return ar.getButtons().stream();
        } else if (child instanceof Button b) {
            return Stream.of(b);
        } else {
            return Stream.of();
        }
    }

    private static List<String> getContainerButtonIDs(Container c) {
        return c.getComponents().stream()
                .flatMap(FrankenButtonHandler::getButtons)
                .map(arc -> arc instanceof Button b ? b : null)
                .filter(Objects::nonNull)
                .map(Button::getCustomId)
                .toList();
    }

    private static boolean isFactionDisplay(Component component) {
        return component instanceof Container container
                && getContainerButtonIDs(container).contains(Buttons.FACTION_EMBED.getCustomId());
    }

    private static Predicate<Component> replaceContainer(Container c2) {
        List<String> newButtons = getContainerButtonIDs(c2);
        return comp -> {
            if (comp instanceof Container container) {
                if (!titlesMatch(container, c2)) return false;
                List<String> oldButtons = getContainerButtonIDs(container);
                if (newButtons.size() != oldButtons.size()) {
                    return true;
                }
                if (container.getComponents().getFirst() instanceof Section) {
                    return true;
                }
                for (String id : newButtons) {
                    if (!oldButtons.contains(id)) {
                        return true;
                    }
                }
            }
            return false;
        };
    }

    private static void refreshContainers(ButtonInteractionEvent event, Player player) {
        MessageV2Editor editor = new MessageV2Editor();
        List<Color> accents = FrankenDraftBagService.getAccents();
        int limit = 4;
        for (DraftCategory cat : FrankenDraftBagService.componentCategories) {
            List<Container> containers = FrankenDraftBagService.postDraftCategoryContainers(player, cat);
            limit += containers.size() * 2;
            for (Container container : containers) {
                Container updatedContainer = container.withAccentColor(accents.getFirst());
                editor.replace(replaceContainer(updatedContainer), updatedContainer);
            }
        }

        Container summary = FrankenFactionDisplay.draftPage(player, 0);
        editor.replace(FrankenButtonHandler::isFactionDisplay, summary);

        editor.applyAroundMessage(event.getMessage(), limit, null);
    }

    @ButtonHandler("frankenDraftAction")
    public static void resolveFrankenDraftAction(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String action = buttonID.split(";")[1];
        BagDraft draft = game.getActiveBagDraft();

        if (!action.contains(":")) {
            if (action.startsWith(MantisMapBuildService.ACTION_PREFIX)) {
                MantisMapBuildContext mapBuildContext = FrankenMapBuildContextHelper.createContext(game);
                String outcome = MantisMapBuildService.handleAction(event, mapBuildContext, action);
                DraftButtonService.handleButtonResult(event, outcome);
                return;
            }

            switch (action) {
                case "reset_queue" -> {
                    player.getCurrentDraftBag().Contents.addAll(player.getDraftQueue().Contents);
                    player.resetDraftQueue();
                    FrankenDraftBagService.showPlayerBag(game, player);
                    return;
                }
                case "confirm_draft" -> {
                    BagDraftEventRecorder.recordPicks(game, player, player.getDraftQueue().Contents, "CONFIRM");
                    player.getDraftHand().Contents.addAll(player.getDraftQueue().Contents);
                    player.resetDraftQueue();
                    draft.setPlayerReadyToPass(player, true);
                    // Clear out all existing messages
                    draft.clearBagChannel(player);

                    MessageHelper.sendMessageToChannel(
                            draft.findExistingBagChannel(player),
                            Msg.of("setup.bag.wait").build(game));
                    MessageHelper.sendMessageToChannel(
                            player.getCardsInfoThread(),
                            Msg.of("setup.bag.passing").with("cards", FrankenDraftBagService.getBagReceipt(player)),
                            game);
                    FrankenDraftBagService.displayPlayerHand(game, player);
                    if (draft.isDraftStageComplete()) {
                        if (draft instanceof InauguralSpliceFrankenDraft) {
                            // The Inaugural Splice is AFTER secret/public objectives, BEFORE the strategy phase, so
                            // need a button to start that now
                            Button startStrategyPhaseButton = Buttons.green(
                                    "startOfGameStrategyPhase", Msg.of("status.reactions.start.button"), Lang.of(game));
                            MessageHelper.sendMessageToChannel(
                                    game.getActionsChannel(),
                                    Msg.of("setup.bag.splice")
                                            .with("ping", game.getPing())
                                            .build(game),
                                    List.of(startStrategyPhaseButton));
                            FrankenDraftBagService.applyDraftBags(event, game, false);
                        } else {
                            if (draft instanceof FrankenDrazDraft frankenDrazDraft) {
                                FrankenDrazDraft.expandFactionPackages(game);
                            }
                            String draftType = Msg.of("setup.bag.frankenDraft").build(game);
                            if (draft instanceof TwilightsFallFrankenDraft) {
                                draftType = Msg.of("setup.bag.twilightDraft").build(game);
                            }
                            String msg = Msg.of("setup.bag.complete")
                                    .with("ping", game.getPing())
                                    .with("draft", draftType)
                                    .build(game);

                            List<Button> buttons = new ArrayList<>();
                            buttons.add(Buttons.green(
                                    "startFrankenSliceBuild",
                                    Msg.of("common.randomizeSlicesSorta.button"),
                                    Lang.of(game)));
                            buttons.add(Buttons.green(
                                    "startFrankenMantisBuild",
                                    Msg.of("common.mantisBuildSlices.button"),
                                    Lang.of(game)));
                            MessageHelper.sendMessageToChannel(game.getActionsChannel(), msg, buttons);

                            FrankenDraftBagService.applyDraftBags(event, game);
                        }
                        return;
                    }
                    int passCounter = 0;
                    while (draft.allPlayersReadyToPass()) {
                        if (draft.isDraftStageComplete()) {
                            GameMessageManager.remove(game.getName(), GameMessageType.BAG_DRAFT);
                            if (draft instanceof InauguralSpliceFrankenDraft) {
                                // The Inaugural Splice is AFTER secret/public objectives, BEFORE the strategy phase, so
                                // need a button to start that now
                                Button startStrategyPhaseButton = Buttons.green(
                                        "startOfGameStrategyPhase",
                                        Msg.of("status.reactions.start.button"),
                                        Lang.of(game));
                                MessageHelper.sendMessageToChannel(
                                        game.getActionsChannel(),
                                        Msg.of("setup.bag.splice")
                                                .with("ping", game.getPing())
                                                .build(game),
                                        List.of(startStrategyPhaseButton));
                                FrankenDraftBagService.applyDraftBags(event, game, false);
                            } else {
                                if (draft instanceof FrankenDrazDraft frankenDrazDraft) {
                                    FrankenDrazDraft.expandFactionPackages(game);
                                }
                                Button randomizeButton = Buttons.green(
                                        "startFrankenSliceBuild",
                                        Msg.of("common.randomizeSlicesSorta.button"),
                                        Lang.of(game));
                                Button mantisButton = Buttons.green(
                                        "startFrankenMantisBuild",
                                        Msg.of("common.mantisBuildSlices.button"),
                                        Lang.of(game));
                                MessageHelper.sendMessageToChannel(
                                        game.getActionsChannel(),
                                        Msg.of("setup.bag.map")
                                                .with("ping", game.getPing())
                                                .build(game),
                                        List.of(randomizeButton, mantisButton));

                                FrankenDraftBagService.applyDraftBags(event, game);
                            }
                            return;
                        }
                        FrankenDraftBagService.passBags(game);
                        passCounter++;
                        if (passCounter > game.getRealPlayers().size() * 2) {
                            MessageHelper.sendMessageToChannel(
                                    game.getActionsChannel(),
                                    Msg.of("setup.bag.blocked")
                                            .with("ping", game.getPing())
                                            .build(game));
                            break;
                        }
                    }
                    return;
                }
                case "show_bag" -> {
                    FrankenDraftBagService.showPlayerBag(game, player);
                    return;
                }
            }
        }
        DraftBag currentBag = player.getCurrentDraftBag();
        DraftItem selectedItem = DraftItem.generateFromAlias(action);

        if (!selectedItem.isDraftable(player)) {
            if (player.getDraftHand().Contents.contains(selectedItem)) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("setup.bag.automatic")
                                .with("item", selectedItem.getShortDescription())
                                .build(game));
                ButtonHelper.deleteAllButtons(event);
                return;
            }
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("setup.bag.illegal")
                            .with("item", selectedItem.getShortDescription())
                            .build(game));
            return;
        }
        currentBag.Contents.removeIf((DraftItem bagItem) -> bagItem.getAlias().equals(action));
        player.queueDraftItem(DraftItem.generateFromAlias(action));

        if (!BagDraft.playerHasDraftableItemInBag(player) && !BagDraft.playerHasItemInQueue(player)) {
            draft.setPlayerReadyToPass(player, true);
        }

        FrankenDraftBagService.showPlayerBag(game, player);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }
}
