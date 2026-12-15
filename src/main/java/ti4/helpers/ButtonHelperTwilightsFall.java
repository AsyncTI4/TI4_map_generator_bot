package ti4.helpers;

import static ti4.helpers.ButtonHelperTexts.build;
import static ti4.helpers.ButtonHelperTexts.nameArg;
import static ti4.helpers.ButtonHelperTexts.unfoggedArg;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.container.Container;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.components.separator.Separator;
import net.dv8tion.jda.api.components.separator.Separator.Spacing;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.draft.FrankenButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TwilightsFallMonumentsButtonHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.draft.DraftBag;
import ti4.draft.DraftCategory;
import ti4.draft.DraftItem;
import ti4.draft.InauguralSpliceFrankenDraft;
import ti4.draft.items.HomeSystemDraftItem;
import ti4.draft.items.TileDraftItem;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.message.componentsV2.MessageV2Builder;
import ti4.model.FactionModel;
import ti4.model.LeaderModel;
import ti4.model.MapTemplateModel;
import ti4.model.Mapper;
import ti4.model.StrategyCardModel;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.model.UnitModel;
import ti4.service.VeiledHeartService;
import ti4.service.button.ReactionService;
import ti4.service.draft.MantisMapBuildContext;
import ti4.service.draft.MantisMapBuildService;
import ti4.service.emoji.TechEmojis;
import ti4.service.explore.AddFrontierTokensService;
import ti4.service.franken.FrankenDraftBagService;
import ti4.service.franken.FrankenHomeService;
import ti4.service.franken.FrankenMapBuildContextHelper;
import ti4.service.game.GameColorsService;
import ti4.service.milty.MiltyDraftHelper;
import ti4.service.milty.MiltyDraftManager;
import ti4.service.milty.MiltyDraftManager.PlayerDraft;
import ti4.service.milty.MiltyDraftSlice;
import ti4.service.milty.MiltyDraftTile;
import ti4.service.turn.EndTurnService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;

public final class ButtonHelperTwilightsFall {

    private static final Pattern WS_UNIT_ALIAS_PATTERN = Pattern.compile("\\bws\\b");

    private static boolean checkForQueuedSplicePick(Player privatePlayer, Game game) {
        String alreadyQueued = game.getStoredValue(privatePlayer.getFaction() + "splicequeue");
        if (!alreadyQueued.isEmpty()) {
            String unpickedSpliceCard = "";
            for (String spliceCard : alreadyQueued.split("_")) {
                if (!privatePlayer.isNpc()) {
                    game.setStoredValue(
                            privatePlayer.getFaction() + "splicequeue",
                            game.getStoredValue(privatePlayer.getFaction() + "splicequeue")
                                    .replace(spliceCard + "_", ""));
                }
                List<String> cards = getSpliceCards(game);
                boolean held = !cards.contains(spliceCard)
                        && !"antimatter".equalsIgnoreCase(spliceCard)
                        && !"wavelength".equalsIgnoreCase(spliceCard);
                if (held) continue;
                unpickedSpliceCard = spliceCard;
                break;
            }
            if (unpickedSpliceCard.isEmpty()) {
                MessageHelper.sendMessageToChannel(
                        privatePlayer.getCardsInfoThread(),
                        Texts.getBean()
                                .build(
                                        Msg.of("common.buttonHelperTwilightsFall.triedPickQueuedSpliceCard"),
                                        Lang.of(game)));
                return false;
            } else {
                MessageHelper.sendMessageToChannel(
                        privatePlayer.getCorrectChannel(),
                        text(
                                game,
                                Msg.of("common.twilightsFall.queue.hadQueued")
                                        .with("player", Arg.raw(privatePlayer.getRepresentation(false, false)))));
                selectASpliceCard(game, privatePlayer, "selectASpliceCard_" + unpickedSpliceCard, null);
                return true;
            }
        }
        return false;
    }

    private static List<Button> getQueueSplicePickButtons(Game game, Player player) {
        String type = game.getStoredValue("spliceType");
        List<String> cards = getSpliceCards(game);
        List<String> nCards = new ArrayList<>(cards);
        String alreadyQueued = game.getStoredValue(player.getFaction() + "splicequeue");
        for (String cardID : alreadyQueued.split("_")) {
            nCards.remove(cardID);
        }
        List<Button> buttons = new ArrayList<>(getSpliceButtons(game, type, nCards, player, "queueSplicePick_"));
        if (alreadyQueued.isEmpty())
            buttons.add(Buttons.red("deleteButtons", Msg.of("common.game.declineQueue.button"), Lang.of(game)));
        buttons.add(Buttons.gray("restartSpliceQueue", Msg.of("common.game.queueRestart.button"), Lang.of(game)));
        return buttons;
    }

    private static String getQueueSpliceMessage(Game game, Player player) {
        int number = getParticipantsList(game).indexOf(player) + 1;
        String alreadyQueued = game.getStoredValue(player.getFaction() + "splicequeue");
        int numQueued = alreadyQueued.split("_").length;
        if (alreadyQueued.isEmpty()) {
            numQueued = 0;
        }
        StringBuilder msg = new StringBuilder(text(
                game,
                Msg.of("common.twilightsFall.queue.status")
                        .with("player", Arg.raw(player.getRepresentationNoPing()))
                        .with("ahead", number - 1)
                        .with("limit", number)
                        .with("queued", numQueued)));
        if (numQueued > 0) {
            msg.append(text(game, Msg.of("common.twilightsFall.queue.listHeader")))
                    .append('\n');
            int count = 1;
            for (String cardID : alreadyQueued.split("_")) {
                if (cardID.isEmpty()) {
                    continue;
                }
                String type = game.getStoredValue("spliceType");
                String spliceEmoji = null;
                String name = "";
                if ("wavelength".equalsIgnoreCase(cardID) || "antimatter".equalsIgnoreCase(cardID)) {
                    name = Mapper.getTech(cardID).getName();
                    String faction = player.getFaction();
                    spliceEmoji = Mapper.getFaction(faction).getFactionEmoji();
                } else {
                    if ("ability".equalsIgnoreCase(type)) {
                        name = Mapper.getTech(cardID).getName();
                        String faction = Mapper.getTech(cardID).getFaction().orElse("neutral");
                        if (faction.contains("keleres")) {
                            faction = "keleresm";
                        }
                        spliceEmoji = Mapper.getFaction(faction).getFactionEmoji();
                    }
                    if ("genome".equalsIgnoreCase(type)) {
                        name = Mapper.getLeader(cardID).getTFNameIfAble();
                        String faction = Mapper.getLeader(cardID).getFaction();
                        if (faction.contains("keleres")) {
                            faction = "keleresm";
                        }
                        spliceEmoji = Mapper.getFaction(faction).getFactionEmoji();
                    }
                    if ("units".equalsIgnoreCase(type)) {
                        name = Mapper.getUnit(cardID).getName();
                        String faction = Mapper.getUnit(cardID).getFaction().orElse("neutral");
                        if (faction.contains("keleres")) {
                            faction = "keleresm";
                        }
                        spliceEmoji = Mapper.getFaction(faction).getFactionEmoji();
                    }
                }
                msg.append(count)
                        .append(". ")
                        .append(name)
                        .append(' ')
                        .append(spliceEmoji)
                        .append('\n');
            }
        }
        return msg.toString();
    }

    private static List<Player> getQueueEligibleParticipants(Game game, Player player) {
        List<Player> participants = getParticipantsList(game);
        if (!participants.isEmpty() && participants.contains(player)) {
            return participants;
        }

        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                Texts.getBean()
                        .build(Msg.of("common.buttonHelperTwilightsFall.spliceQueuePromptNoLonger"), Lang.of(game)));
        return null;
    }

    @ButtonHandler("queueSplicePick_")
    public static void queueSplicePick(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        List<Player> participants = getQueueEligibleParticipants(game, player);
        if (participants == null) {
            game.setStoredValue(player.getFaction() + "splicequeue", "");
            return;
        }
        if (participants.getFirst() == player) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Texts.getBean()
                            .build(
                                    Msg.of("common.buttonHelperTwilightsFall.currentlyUpPickSpliceCard"),
                                    Lang.of(game)));
            return;
        }
        String spliceCard = buttonID.split("_")[1];
        game.setStoredValue(
                player.getFaction() + "splicequeue",
                game.getStoredValue(player.getFaction() + "splicequeue") + spliceCard + "_");

        String alreadyQueued = game.getStoredValue(player.getFaction() + "splicequeue");
        for (String spliceCard2 : alreadyQueued.split("_")) {
            List<String> cards = getSpliceCards(game);
            boolean held = !cards.contains(spliceCard2)
                    && !"antimatter".equalsIgnoreCase(spliceCard2)
                    && !"wavelength".equalsIgnoreCase(spliceCard2);
            if (held) {
                game.setStoredValue(
                        player.getFaction() + "splicequeue",
                        game.getStoredValue(player.getFaction() + "splicequeue").replace(spliceCard2 + "_", ""));
            }
        }
        alreadyQueued = game.getStoredValue(player.getFaction() + "splicequeue");
        int number = participants.indexOf(player) + 1;
        int numQueued = alreadyQueued.split("_").length;
        if (alreadyQueued.isEmpty()) {
            numQueued = 0;
        }
        List<Button> buttons = getQueueSplicePickButtons(game, player);
        String msg = getQueueSpliceMessage(game, player);
        if (number <= numQueued || (alreadyQueued.contains("antimatter") || alreadyQueued.contains("wavelength"))) {
            msg += text(game, Msg.of("common.twilightsFall.queue.full"));
            buttons = new ArrayList<>();
            buttons.add(Buttons.gray("restartSpliceQueue", Msg.of("common.game.queueRestart.button"), Lang.of(game)));
        } else {
            msg += text(game, Msg.of("common.twilightsFall.queue.another"));
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
    }

    @ButtonHandler("restartSpliceQueue")
    public static void restartSpliceQueue(ButtonInteractionEvent event, Game game, Player player) {
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        game.setStoredValue(player.getFaction() + "splicequeue", "");
        List<Player> participants = getQueueEligibleParticipants(game, player);
        if (participants == null) {
            return;
        }
        List<Button> buttons = getQueueSplicePickButtons(game, player);
        String msg = getQueueSpliceMessage(game, player);
        msg += text(game, Msg.of("common.twilightsFall.queue.first"));
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
    }

    @ButtonHandler("startFrankenSliceBuild")
    public static void startSliceBuild(Game game, GenericInteractionCreateEvent event) {
        MiltyDraftManager manager = game.getMiltyDraftManager();
        List<String> playerIDs = new ArrayList<>();
        for (Player p : game.getRealPlayers()) {
            playerIDs.add(p.getUserID());
        }
        manager.setPlayers(playerIDs);

        for (Player p : game.getRealPlayers()) {
            if (!setPositionAndSendHomeFleetButtons(game, p)) {
                return;
            }

            DraftBag bag = p.getDraftHand();
            PlayerDraft draft = manager.getPlayerDraft(p);
            List<MiltyDraftTile> slice = bag.Contents.stream()
                    .map(i -> i instanceof TileDraftItem tile ? tile.getMiltyTile() : null)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(ArrayList::new));

            Collections.shuffle(slice, RandomHelper.current());
            if (slice.get(1).getTile().getPlanetUnitHolders().isEmpty()
                    || slice.get(1).getTile().isAnomaly()) {
                Collections.rotate(slice, 1);
                if (slice.get(1).getTile().getPlanetUnitHolders().isEmpty()
                        || slice.get(1).getTile().isAnomaly()) {
                    Collections.rotate(slice, 1);
                }
            }
            MiltyDraftSlice mslice = new MiltyDraftSlice();
            mslice.setTiles(slice);
            draft.setSlice(mslice);
        }

        boolean mapChanged = false;
        try {
            mapChanged = MiltyDraftHelper.buildPartialMap(game);
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(event, game), "err", e);
        }
        AddFrontierTokensService.addFrontierTokens(null, game);
        if (game.getTile("82a") == null) {
            if (game.getTileByPosition("tl") == null) {
                game.setTile(new Tile("82a", "tl"));
            } else {
                if (game.getTileByPosition("tr") == null) {
                    game.setTile(new Tile("82a", "tr"));
                } else {
                    if (game.getTileByPosition("bl") == null) {
                        game.setTile(new Tile("82a", "bl"));
                    }
                }
            }
        }
        game.setShowMapSetup(false);
        if (mapChanged) {
            ButtonHelper.updateMap(game, event);
        }
    }

    @ButtonHandler("startFrankenMantisBuild")
    public static void startMantisBuild(Game game, GenericInteractionCreateEvent event) {
        MiltyDraftManager manager = game.getMiltyDraftManager();
        List<String> playerIDs = new ArrayList<>();
        for (Player p : game.getRealPlayers()) {
            playerIDs.add(p.getUserID());
        }
        manager.setPlayers(playerIDs);
        for (Player p : game.getRealPlayers()) {
            if (!setPositionAndSendHomeFleetButtons(game, p)) {
                return;
            }
        }

        boolean mapChanged = false;
        try {
            // Ensure map template is set
            String mapTemplate = game.getMapTemplateID();
            if (mapTemplate == null || "null".equals(mapTemplate)) {
                MapTemplateModel defaultTemplate = Mapper.getDefaultMapTemplateForPlayerCount(
                        manager.getPlayers().size());
                if (defaultTemplate == null) {
                    throw new Exception("idk how to build this map yet: " + game.getName() + ", players: "
                            + manager.getPlayers().size());
                }
                game.setMapTemplateID(defaultTemplate.getAlias());
                manager.setMapTemplate(defaultTemplate.getAlias());
            }

            // Place draft tiles
            mapChanged = MiltyDraftHelper.buildPartialMap(game);
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(event, game), "err", e);
        }

        // Send buttons for map build
        MantisMapBuildContext mapBuildContext = FrankenMapBuildContextHelper.createContext(game);
        MantisMapBuildService.initializeMapBuilding(mapBuildContext);
        if (mapChanged) {
            ButtonHelper.updateMap(game, event);
        }
    }

    private static boolean setPositionAndSendHomeFleetButtons(Game game, Player player) {
        DraftBag bag = player.getDraftHand();
        PlayerDraft draft = game.getMiltyDraftManager().getPlayerDraft(player);
        if (bag == null) {
            MessageHelper.sendMessageToChannel(
                    game.getActionsChannel(),
                    text(game, Msg.of("common.twilightsFall.mapBuild.noHand").with("player", unfoggedArg(player))));
            return false;
        }

        // Set draft position
        List<DraftItem> draftPositions = bag.getCategory(DraftCategory.DRAFTORDER);
        List<DraftItem> homeSystems = bag.getCategory(DraftCategory.HOMESYSTEM);
        List<DraftItem> startingFleets = bag.getCategory(DraftCategory.STARTINGFLEET);
        if (draftPositions.isEmpty() || homeSystems.isEmpty() || startingFleets.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    game.getActionsChannel(),
                    text(
                            game,
                            Msg.of("common.twilightsFall.mapBuild.missingItems").with("player", unfoggedArg(player))));
            return false;
        }
        DraftItem draftPos = draftPositions.getFirst();
        int draftNum = Integer.parseInt(draftPos.getItemId());
        draft.setPosition(draftNum);
        draft.setFaction(homeSystems.getFirst().getItemId());
        if (draftNum == 1) game.setSpeaker(player);

        // Send home system picker
        List<Button> hsButtons = new ArrayList<>();
        List<ContainerChildComponent> hsComps = new ArrayList<>();
        hsComps.add(TextDisplay.of(DraftCategory.HOMESYSTEM.title(game)));
        player.removeStoredValue("draftedHS");
        for (DraftItem item : homeSystems) {
            if (hsComps.size() > 1) hsComps.add(Separator.createDivider(Spacing.LARGE));
            hsComps.addAll(item.getTextDisplays(game, player, false));
            String buttonID = "chooseHomeSystem_" + item.getItemId();
            hsButtons.add(Buttons.green(buttonID, item.getShortDescription(), item.getItemEmoji()));
            player.addToStoredList("draftedHS", item.getItemId());
        }
        hsComps.addAll(ActionRow.partitionOf(hsButtons));
        MessageV2Builder hsMessageBuilder = new MessageV2Builder(player.getCardsInfoThread());
        hsMessageBuilder.append(
                text(game, Msg.of("common.twilightsFall.homeSystem.choose").with("player", nameArg(player))));
        hsMessageBuilder.append(Container.of(hsComps));
        hsMessageBuilder.send();

        // Send starting fleet picker
        List<Button> fleetButtons = new ArrayList<>();
        List<ContainerChildComponent> fleetComps = new ArrayList<>();
        fleetComps.add(TextDisplay.of(DraftCategory.STARTINGFLEET.title(game)));
        for (DraftItem item : startingFleets) {
            if (fleetComps.size() > 1) fleetComps.add(Separator.createDivider(Spacing.LARGE));
            fleetComps.addAll(item.getTextDisplays(game, player, false));
            String buttonID = "chooseStartingFleet_" + item.getItemId();
            fleetButtons.add(Buttons.green(buttonID, item.getShortDescription(), item.getItemEmoji()));
        }
        fleetComps.addAll(ActionRow.partitionOf(fleetButtons));
        MessageV2Builder fleetMessageBuilder = new MessageV2Builder(player.getCardsInfoThread());
        fleetMessageBuilder.append(
                text(game, Msg.of("common.twilightsFall.fleet.choose").with("player", nameArg(player))));
        fleetMessageBuilder.append(Container.of(fleetComps));
        fleetMessageBuilder.send();
        return true;
    }

    @ButtonHandler("chooseHomeSystem_")
    public static void chooseHomeSystem(ButtonInteractionEvent event, Game game, Player player, String buttonID) {

        String oldFactionHS = FrankenHomeService.getPlayerHsFaction(player);
        if (oldFactionHS != null && Mapper.getFaction(oldFactionHS) != null) {
            DraftItem oldFactionItem = new HomeSystemDraftItem(oldFactionHS);
            FrankenButtonHandler.resolveFrankenItemRemove(event, player, oldFactionItem);
        }

        String newFactionHS = buttonID.split("_")[1];
        DraftItem newHomeItem = new HomeSystemDraftItem(newFactionHS);
        FrankenButtonHandler.resolveFrankenItemAdd(event, player, newHomeItem);

        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("chooseStartingFleet_")
    public static void chooseStartingFleet(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String factionFleet = buttonID.split("_")[1];

        Tile tile = FrankenHomeService.getPlayerHs(player);
        if (tile != null) {
            String unitList = Mapper.getFaction(factionFleet).getStartingFleet();
            if (game.isFrankenGame() && "muaat".equalsIgnoreCase(factionFleet) && !hasFactionWarsunUpgrade(player)) {
                unitList = WS_UNIT_ALIAS_PATTERN.matcher(unitList).replaceFirst("flagship");
            }
            AddUnitService.addUnitsToDefaultLocations(event, tile, game, player.getColor(), unitList);

            String succ = text(game, Msg.of("common.twilightsFall.fleet.set").with("player", nameArg(player)));
            MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), succ);
        } else {
            String fail = text(game, Msg.of("common.twilightsFall.fleet.failed").with("player", nameArg(player)));
            MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), fail);
        }

        ButtonHelper.deleteMessage(event);
    }

    private static boolean hasFactionWarsunUpgrade(Player player) {
        return player.getFactionTechs().stream()
                .map(Mapper::getTech)
                .filter(Objects::nonNull)
                .filter(TechnologyModel::isUnitUpgrade)
                .map(tech -> Mapper.getUnitModelByTechUpgrade(tech.getAlias()))
                .filter(Objects::nonNull)
                .anyMatch(unit -> "warsun".equalsIgnoreCase(unit.getBaseType()));
    }

    public static Player spliceInitiator(Game game, Player fallback) {
        if (game.isFowMode()) {
            Player initiator = game.getPlayerFromColorOrFaction(game.getStoredValue("spliceInitiator"));
            if (initiator != null) {
                return initiator;
            }
        }
        Player active = game.getActivePlayer();
        return active == null ? fallback : active;
    }

    // @ButtonHandler("initiateASplice_")
    public static void initiateASplice(
            GenericInteractionCreateEvent event,
            Game game,
            Player startPlayer,
            String buttonID,
            List<Player> participants) {
        String spliceType = buttonID;
        if (buttonID.contains("_")) {
            spliceType = buttonID.split("_")[1];
        }
        game.setStoredValue("spliceType", spliceType);
        game.setStoredValue("spliceInitiator", startPlayer.getFaction());
        if (!game.getStoredValue("reverseSpliceOrder").isEmpty()) {
            game.removeStoredValue("reverseSpliceOrder");
        } else {
            Collections.reverse(participants);
            Collections.rotate(participants, 1);
        }
        String engineerACSplice = game.getStoredValue("engineerACSplice");
        if ("take_remove_remove".equals(engineerACSplice)) {
            participants.addFirst(startPlayer);
            participants.addFirst(startPlayer);
        } else if (!engineerACSplice.isEmpty()) {
            // Cleans up any dirty values left over from e.g. playing Engineer without finishing the splice
            game.removeStoredValue("engineerACSplice");
        }

        if (!game.getStoredValue("paid6ForSplice").isEmpty()) {
            participants.add(startPlayer);
            game.removeStoredValue("paid6ForSplice");
        }
        int size = 1 + participants.size();

        for (Player p : game.getRealPlayers()) {
            if (!game.getStoredValue("researchagentSplice" + p.getFaction()).isEmpty()) {
                size += 3;
                game.removeStoredValue("researchagentSplice" + p.getFaction());
            }
        }
        game.removeStoredValue("savedParticipants");
        setNewSpliceCards(game, spliceType, size);

        for (Player p : participants) {
            if (game.getStoredValue("savedParticipants").isEmpty()) {
                game.setStoredValue("savedParticipants", p.getFaction());
            } else {
                game.setStoredValue(
                        "savedParticipants", game.getStoredValue("savedParticipants") + "_" + p.getFaction());
            }
        }
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    startPlayer.getCorrectChannel(),
                    Texts.getBean().build(Msg.of("common.game.spliceStarted"), Lang.of(game)));
        } else {
            MessageHelper.sendMessageToChannel(
                    startPlayer.getCorrectChannel(),
                    Texts.getBean()
                            .build(
                                    Msg.of("common.buttonHelperTwilightsFall.spliceHasStartedFollowingOrder")
                                            .with(
                                                    "getSpliceOrderString",
                                                    String.valueOf(getSpliceOrderString(participants))),
                                    Lang.of(game)));
        }

        if (game.isVeiledHeartMode()) {
            if (playPreSpliceAcs(event, game, participants)) {
                String message = text(game, Msg.of("common.twilightsFall.spliceStart.confirm"));
                Button button = Buttons.green("confirmSpliceStart", Msg.of("common.game.splice.button"), Lang.of(game));
                MessageHelper.sendMessageToChannelWithButton(game.getMainGameChannel(), message, button);
            } else {
                sendPlayerSpliceOptions(game, startPlayer);
            }
        } else {
            sendPlayerSpliceOptions(game, startPlayer);
            for (Player player2 : getParticipantsList(game)) {
                if (player2 == startPlayer || game.isFowMode()) {
                    continue;
                }
                game.setStoredValue(player2.getFaction() + "splicequeue", "");
                String msg = text(
                        player2.getGame(),
                        Msg.of("common.twilightsFall.queue.offer").with("player", unfoggedArg(player2)));
                MessageHelper.sendMessageToChannel(player2.getCardsInfoThread(), msg);
                MessageHelper.sendMessageToChannelWithButtons(
                        player2.getCardsInfoThread(),
                        getQueueSpliceMessage(game, player2),
                        getQueueSplicePickButtons(game, player2));
            }
            playPreSpliceAcs(event, game, participants);
        }
    }

    private static boolean playPreSpliceAcs(GenericInteractionCreateEvent event, Game game, List<Player> participants) {
        boolean wasPlayed = false;
        for (Player player2 : game.getRealPlayers()) {
            if (game.getStoredValue("Reverse Splice") != null
                    && game.getStoredValue("Reverse Splice").contains(player2.getFaction())
                    && player2.getPlayableActionCards().contains("tf-reverse")) {
                ActionCardHelper.playAC(event, game, player2, "tf-reverse", game.getMainGameChannel());
                wasPlayed = true;
            }
            if (game.getStoredValue("Manipulate Splice") != null
                    && game.getStoredValue("Manipulate Splice").contains(player2.getFaction())
                    && player2.getPlayableActionCards().contains("tf-manipulate")
                    && !participants.contains(player2)) {
                ActionCardHelper.playAC(event, game, player2, "tf-manipulate", game.getMainGameChannel());
                wasPlayed = true;
            }
        }
        return wasPlayed;
    }

    @ButtonHandler("confirmSpliceStart")
    public static void confirmSpliceStart(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        List<Player> participants = getParticipantsList(game);
        if (!participants.isEmpty()) {
            sendPlayerSpliceOptions(game, participants.getFirst());
        }
    }

    public static void reverseSpliceOrder(Game game) {
        List<Player> participants = new ArrayList<>();
        for (String faction : game.getStoredValue("savedParticipants").split("_")) {
            if (game.getPlayerFromColorOrFaction(faction) != null)
                participants.add(game.getPlayerFromColorOrFaction(faction));
        }
        if (participants.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Texts.getBean()
                            .build(
                                    Msg.of("common.buttonHelperTwilightsFall.thereNoSpliceProgressReverse"),
                                    Lang.of(game)));
            return;
        }
        if (participants.size() > 1 && participants.get(0) == participants.get(1)) {
            Collections.rotate(participants, -2);
        }
        Collections.reverse(participants);
        if (participants.getFirst() != participants.getLast()
                || (participants.size() > 2
                        && participants.get(2) != participants.get(0)
                        && participants.get(1) == participants.get(0))) {
            Collections.rotate(participants, 1);
        }
        game.removeStoredValue("savedParticipants");
        for (Player p : participants) {
            if (game.getStoredValue("savedParticipants").isEmpty()) {
                game.setStoredValue("savedParticipants", p.getFaction());
            } else {
                game.setStoredValue(
                        "savedParticipants", game.getStoredValue("savedParticipants") + "_" + p.getFaction());
            }
        }
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(), Texts.getBean().build(Msg.of("common.game.reverse"), Lang.of(game)));
        } else {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Texts.getBean()
                            .build(
                                    Msg.of("common.buttonHelperTwilightsFall.spliceOrderHasBeenReversed")
                                            .with(
                                                    "getSpliceOrderString",
                                                    String.valueOf(getSpliceOrderString(participants))),
                                    Lang.of(game)));
        }

        game.removeStoredValue("reverseSpliceOrder");
    }

    public static String getSpliceOrderString(List<Player> participants) {
        StringBuilder sb = new StringBuilder();
        int count = 1;
        for (Player p : participants) {
            sb.append(count).append(". ").append(p.getRepresentation()).append("\n");
            count++;
        }
        return sb.toString();
    }

    public static List<String> getSpliceCards(Game game) {
        List<String> cards = new ArrayList<>();
        for (String card : game.getStoredValue("savedSpliceCards").split("_")) {
            if (!card.isEmpty()) {
                cards.add(card);
            }
        }
        return cards;
    }

    public static List<Player> getParticipantsList(Game game) {
        List<Player> players = new ArrayList<>();
        for (String faction : game.getStoredValue("savedParticipants").split("_")) {
            Player p = game.getPlayerFromColorOrFaction(faction);
            if (p != null) {
                players.add(p);
            }
        }
        return players;
    }

    public static void sendPlayerSpliceOptions(Game game, Player player) {
        String type = game.getStoredValue("spliceType");

        List<String> cards = getSpliceCards(game);
        List<Button> buttons = getSpliceButtons(game, type, cards, player);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    text(game, Msg.of("common.twilightsFall.splice.noCards").with("player", nameArg(player))));
        } else {
            List<MessageEmbed> embeds = getSpliceEmbeds(game, type, cards, player);
            String msg =
                    text(game, Msg.of("common.twilightsFall.splice.chooseCard").with("player", unfoggedArg(player)));
            if (game.getStoredValue("engineerACSplice").startsWith("remove")) {
                msg = text(
                        game,
                        Msg.of("common.twilightsFall.splice.chooseRemoval").with("player", unfoggedArg(player)));
            }
            if (player.isNpc()) {
                selectASpliceCard(
                        game,
                        player,
                        buttons.getFirst().getCustomId().replace(player.factionButtonChecker(), ""),
                        null);
            } else {
                if (game.isVeiledHeartMode()) {
                    MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                            player.getCardsInfoThread(), msg, embeds, buttons);
                } else {
                    MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                            player.getCorrectChannel(), msg, embeds, buttons);
                }
            }
        }
    }

    @ButtonHandler("participateInSplice_")
    public static void participateInSplice(Game game, Player player, String buttonID, ButtonInteractionEvent event) {

        int splice = Integer.parseInt(buttonID.split("_")[1]);
        game.setStoredValue(
                "willParticipateInSplice", game.getStoredValue("willParticipateInSplice") + "_" + player.getFaction());

        ButtonHelperSCs.scFollow(game, player, event, buttonID);

        if (splice == 7) {
            List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "both");
            Button DoneExhausting = Buttons.DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT;
            buttons.add(DoneExhausting);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    text(
                            game,
                            Msg.of("common.twilightsFall.pay.resourcesOrInfluence")
                                    .with("player", nameArg(player))),
                    buttons);
        }
        if (splice == 6) {
            List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "res");
            Button DoneExhausting = Buttons.DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT;
            buttons.add(DoneExhausting);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    text(game, Msg.of("common.twilightsFall.pay.fourResources").with("player", nameArg(player))),
                    buttons);
        }
        ButtonHelper.sendMessageToRightStratThread(
                player,
                game,
                text(
                        game,
                        Msg.of("common.twilightsFall.splice.participating")
                                .with("player", Arg.raw(player.getRepresentationNoPing()))),
                ButtonHelper.getStratName(splice));

        // Some message in SC thread to say they are participating?

    }

    @ButtonHandler("startSplice_")
    public static void startSplice(Game game, Player player, String buttonID, ButtonInteractionEvent event) {

        int splice = Integer.parseInt(buttonID.split("_")[1]);
        String spliceType = "ability";
        if (splice == 2) {
            spliceType = "genome";
        }
        if (splice == 6) {
            spliceType = "units";
        }
        List<Player> participants = new ArrayList<>();
        List<Player> fullOrder = Helper.getSpeakerOrFullPriorityOrderFromPlayer(player, game);
        if (buttonID.contains("all")) {
            participants.addAll(fullOrder);
            ButtonHelper.deleteMessage(event);
        } else {
            for (Player p : game.getRealPlayers()) {
                if (!p.getFollowedSCs().contains(splice) && !p.getFaction().equals(player.getFaction())) {
                    MessageHelper.sendEphemeralMessageToEventChannel(
                            event,
                            text(
                                    game,
                                    Msg.of("common.twilightsFall.splice.undecided")
                                            .with("player", nameArg(p))));
                    return;
                }
            }
            for (Player p : fullOrder) {
                if (game.getStoredValue("willParticipateInSplice").contains(p.getFaction())
                        || p.getFaction().equals(player.getFaction())) {
                    participants.add(p);
                }
            }
            game.removeStoredValue("willParticipateInSplice");
        }
        initiateASplice(event, game, player, spliceType, participants);
    }

    public static void triggerYellowUnits(Game game, Player player) {
        if (player.hasUnit("yellowtf_flagship")
                && !ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Mech, UnitType.Flagship)
                        .isEmpty()) {
            String message = text(
                    game, Msg.of("common.twilightsFall.yellow.mechAndFlagship").with("player", unfoggedArg(player)));
            List<Button> buttons = ButtonHelperFactionSpecific.gainOrConvertCommButtons(player, false);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        }
        if (player.hasUnit("blacktf_mech")) {
            int numMechs = 0;
            for (Tile tile : ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Mech)) {
                // boolean validPos = false;
                // for (String pos : FoWHelper.getAdjacentTiles(game, tile.getPosition(), player, false, true)) {
                //     if (FoWHelper.otherPlayersHaveUnitsInSystem(player, game.getTileByPosition(pos), game)) {
                //         validPos = true;
                //         break;
                //     }
                // }
                // if (validPos) {
                for (UnitHolder uH : tile.getUnitHolders().values()) {
                    numMechs += uH.getUnitCount(UnitType.Mech, player);
                }
                // }
            }
            if (numMechs > 0) {
                AddUnitService.addUnits(null, player.getNomboxTile(), game, player.getColor(), numMechs + " infantry");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        text(
                                game,
                                Msg.of("common.twilightsFall.black.captured")
                                        .with("player", nameArg(player))
                                        .with("count", numMechs)));
            }
        }
    }

    @ButtonHandler("discardTech_")
    public static void discardTech(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String cardID = buttonID.split("_")[1];
        player.removeTech(cardID);
        MessageHelper.sendMessageToChannelWithEmbed(
                player.getCorrectChannel(),
                cardChange(
                        game,
                        "common.twilightsFall.card.discarded",
                        player.getRepresentation(),
                        "ability",
                        Mapper.getTech(cardID).getName()),
                Mapper.getTech(cardID).getRepresentationEmbed());
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("discardAgent_")
    public static void discardAgent(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String cardID = buttonID.split("_")[1];
        player.removeLeader(cardID);
        MessageHelper.sendMessageToChannelWithEmbed(
                player.getCorrectChannel(),
                cardChange(
                        game,
                        "common.twilightsFall.card.discarded",
                        player.getRepresentation(),
                        "genome",
                        Mapper.getLeader(cardID).getName()),
                Mapper.getLeader(cardID).getRepresentationEmbed(true));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("fixMahactColors")
    public static void fixMahactColors(Game game, GenericInteractionCreateEvent event) {
        for (Player player : game.getRealPlayers()) {
            String factionColor = player.getFaction().replace("tf", "").replace("tknova", "");
            if ("white".equalsIgnoreCase(factionColor)) {
                factionColor = "lgy";
            }
            if (Mapper.getColor(factionColor) != null && !player.getColor().equalsIgnoreCase(factionColor)) {
                Player p2 = game.getPlayerFromColorOrFaction(factionColor);
                if (p2 != null) {
                    ColorChangeHelper.changePlayerColor(
                            game,
                            p2,
                            p2.getColor(),
                            GameColorsService.getUnusedColors(game).getFirst().getAlias());
                }
                ColorChangeHelper.changePlayerColor(game, player, player.getColor(), factionColor);
            }
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("selectASpliceCard_")
    public static void selectASpliceCard(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String cardID = buttonID.split("_")[1];
        boolean remove;
        String[] engineerACSplice = game.getStoredValue("engineerACSplice").split("_", 2);
        if (engineerACSplice.length > 1) {
            game.setStoredValue("engineerACSplice", engineerACSplice[1]);
        } else {
            game.removeStoredValue("engineerACSplice");
        }
        remove = "remove".equals(engineerACSplice[0]);

        String type = game.getStoredValue("spliceType");
        if ("antimatter".equalsIgnoreCase(cardID) || "wavelength".equalsIgnoreCase(cardID)) {
            player.addTech(cardID);

            MessageHelper.sendMessageToChannelWithEmbed(
                    player.getCorrectChannel(),
                    text(
                            game,
                            Msg.of("common.twilightsFall.splice.genericAbility")
                                    .with("player", nameArg(player))
                                    .with("card", Arg.raw(Mapper.getTech(cardID).getName()))),
                    Mapper.getTech(cardID).getRepresentationEmbed());
            triggerYellowUnits(game, player);
        } else {
            StringBuilder savedSpliceCards = new StringBuilder();
            for (String card : game.getStoredValue("savedSpliceCards").split("_")) {
                if (card.isEmpty() || card.equalsIgnoreCase(cardID)) {
                    continue;
                }
                if (savedSpliceCards.length() == 0) {
                    savedSpliceCards = new StringBuilder(card);
                } else {
                    savedSpliceCards.append("_").append(card);
                }
            }
            game.setStoredValue("savedSpliceCards", savedSpliceCards.toString());
            if (remove) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        text(game, Msg.of("common.twilightsFall.splice.removed").with("player", nameArg(player))));
            } else {
                if (!game.isVeiledHeartMode()) {
                    if (player.hasTech("tf-forbiddenknowledge")) {
                        List<Button> buttons2 = new ArrayList<>();
                        buttons2.add(Buttons.red(
                                "discardSpliceCard_" + type,
                                Msg.of("common.twilightsFall.forbiddenKnowledge.discard.button")
                                        .with("type", type),
                                Lang.of(game)));
                        buttons2.add(Buttons.green(
                                "drawSingularNewSpliceCard_" + type,
                                Msg.of("common.twilightsFall.forbiddenKnowledge.draw.button")
                                        .with("type", type),
                                Lang.of(game)));
                        buttons2.add(Buttons.DECLINE_DELETE_BUTTONS_GRAY);
                        MessageHelper.sendMessageToChannel(
                                player.getCorrectChannel(),
                                text(
                                        game,
                                        Msg.of("common.twilightsFall.forbiddenKnowledge.reminder")
                                                .with("player", nameArg(player))),
                                buttons2);
                    }
                    if ("ability".equalsIgnoreCase(type)) {
                        if (Mapper.getTech(cardID) == null) {
                            MessageHelper.sendMessageToChannel(
                                    player.getCorrectChannel(),
                                    Texts.getBean()
                                            .build(
                                                    Msg.of("common.buttonHelperTwilightsFall.cannotFindId")
                                                            .with("type", String.valueOf(type))
                                                            .with("cardID", String.valueOf(cardID)),
                                                    Lang.of(game)));
                            return;
                        }
                        player.addTech(cardID);
                        MessageHelper.sendMessageToChannelWithEmbed(
                                player.getCorrectChannel(),
                                spliced(
                                        game,
                                        player,
                                        "ability",
                                        Mapper.getTech(cardID).getName()),
                                Mapper.getTech(cardID).getRepresentationEmbed());
                        TwilightsFallMonumentsButtonHandler.offerYellowTfMonumentCommandToken(game, player);
                    }
                    if ("genome".equalsIgnoreCase(type)) {
                        if (Mapper.getLeader(cardID) == null) {
                            MessageHelper.sendMessageToChannel(
                                    player.getCorrectChannel(),
                                    Texts.getBean()
                                            .build(
                                                    Msg.of("common.buttonHelperTwilightsFall.cannotFindId")
                                                            .with("type", String.valueOf(type))
                                                            .with("cardID", String.valueOf(cardID)),
                                                    Lang.of(game)));
                            return;
                        }
                        player.addLeader(cardID);
                        MessageHelper.sendMessageToChannelWithEmbed(
                                player.getCorrectChannel(),
                                spliced(
                                        game,
                                        player,
                                        "genome",
                                        Mapper.getLeader(cardID).getTFNameIfAble()),
                                Mapper.getLeader(cardID).getRepresentationEmbed(false, true, false, false, true));
                        TwilightsFallMonumentsButtonHandler.offerYellowTfMonumentCommandToken(game, player);
                    }
                    if ("units".equalsIgnoreCase(type)) {
                        if (Mapper.getUnit(cardID) == null) {
                            MessageHelper.sendMessageToChannel(
                                    player.getCorrectChannel(),
                                    Texts.getBean()
                                            .build(
                                                    Msg.of("common.buttonHelperTwilightsFall.cannotFindId")
                                                            .with("type", String.valueOf(type))
                                                            .with("cardID", String.valueOf(cardID)),
                                                    Lang.of(game)));
                            return;
                        }
                        UnitModel unitModel = Mapper.getUnit(cardID);
                        String asyncId = unitModel.getAsyncId();
                        if (!"fs".equalsIgnoreCase(asyncId) && !"mf".equalsIgnoreCase(asyncId)) {
                            List<UnitModel> unitsToRemove = player.getUnitsByAsyncID(asyncId).stream()
                                    .filter(unit -> unit.getFaction().isEmpty()
                                            || unit.getUpgradesFromUnitId().isEmpty())
                                    .toList();
                            for (UnitModel u : unitsToRemove) {
                                if (u.getAlias().contains("tf-") || u.getAlias().contains("tk-")) {
                                    List<Button> buttons = new ArrayList<>();
                                    buttons.add(keepUnitButton(game, u));
                                    buttons.add(Buttons.red(
                                            "deleteButtons", Msg.of("common.game.keepUnit.button"), Lang.of(game)));
                                    MessageHelper.sendMessageToChannel(
                                            player.getCorrectChannel(),
                                            lostUpgrade(game, player.getRepresentation(), u),
                                            buttons);
                                }
                                if ("tf-floatingfactory".equalsIgnoreCase(u.getAlias())) {
                                    for (Tile tile : ButtonHelper.getTilesOfPlayersSpecificUnits(
                                            game, player, UnitType.Spacedock)) {
                                        for (UnitHolder uh : tile.getPlanetUnitHolders()) {
                                            if (uh.getUnitCount(UnitType.Spacedock, player) > 0) {
                                                RemoveUnitService.removeUnit(
                                                        event, tile, game, player, uh, UnitType.Spacedock, 1, false);
                                                AddUnitService.addUnits(event, tile, game, player.getColor(), "sd");
                                            }
                                        }
                                    }
                                    MessageHelper.sendMessageToChannel(
                                            player.getCorrectChannel(), floatingFactories(game, player));
                                }
                                player.removeOwnedUnitByID(u.getId());
                            }
                        }
                        player.addOwnedUnitByID(cardID);
                        MessageHelper.sendMessageToChannelWithEmbed(
                                player.getCorrectChannel(),
                                spliced(
                                        game,
                                        player,
                                        "unitUpgrade",
                                        Mapper.getUnit(cardID).getName()),
                                Mapper.getUnit(cardID).getRepresentationEmbed());
                        TwilightsFallMonumentsButtonHandler.offerYellowTfMonumentCommandToken(game, player);
                    }
                } else {
                    VeiledHeartService.doAction(VeiledHeartService.VeiledCardAction.SPLICE, player, cardID);
                    TwilightsFallMonumentsButtonHandler.offerYellowTfMonumentCommandToken(game, player);
                }
                if (!buttonID.contains("spoof_")) {
                    triggerYellowUnits(game, player);
                }
            }
        }
        if (!buttonID.contains("spoof_")) {
            List<Player> participants = getParticipantsList(game);
            participants.remove(player);
            game.removeStoredValue("savedParticipants");
            if (!participants.isEmpty()) {
                for (Player p : participants) {
                    if (game.getStoredValue("savedParticipants").isEmpty()) {
                        game.setStoredValue("savedParticipants", p.getFaction());
                    } else {
                        game.setStoredValue(
                                "savedParticipants", game.getStoredValue("savedParticipants") + "_" + p.getFaction());
                    }
                }
                if (!checkForQueuedSplicePick(participants.getFirst(), game)) {
                    sendPlayerSpliceOptions(game, participants.getFirst());
                }
            } else {
                Player activeP = spliceInitiator(game, player);
                if (game.isVeiledHeartMode()) {
                    MessageHelper.sendMessageToChannel(
                            activeP.getCorrectChannel(),
                            text(
                                    game,
                                    Msg.of("common.twilightsFall.splice.complete")
                                            .with("player", nameArg(activeP))
                                            .with("remaining", "no")));
                } else {
                    List<String> cards = getSpliceCards(game);
                    List<MessageEmbed> embeds = getSpliceEmbeds(game, type, cards, null);
                    MessageHelper.sendMessageToChannelWithEmbeds(
                            activeP.getCorrectChannel(),
                            text(
                                    game,
                                    Msg.of("common.twilightsFall.splice.complete")
                                            .with("player", nameArg(activeP))
                                            .with("remaining", "yes")),
                            embeds);
                }
                if (!game.getStoredValue("endTurnWhenSpliceEnds").isEmpty()) {
                    Player p2 = game.getActivePlayer();
                    if (p2 != null
                            && game.getStoredValue("endTurnWhenSpliceEnds").contains(p2.getFaction())) {
                        EndTurnService.endTurnAndUpdateMap(event, game, p2);
                    }
                    game.setStoredValue("endTurnWhenSpliceEnds", "");
                }
                game.removeStoredValue("Reverse Splice");
                game.removeStoredValue("willParticipateInSplice");
                game.removeStoredValue("spliceInitiator");
            }
            ButtonHelper.deleteMessage(event);
        }
    }

    @ButtonHandler("revealVeiledCards")
    public static void revealVeiledCards(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        List<MessageEmbed> embeds = new ArrayList<>();
        for (String card :
                game.getStoredValue("veiledCards" + player.getFaction()).split("_")) {
            if (card.isEmpty()) {
                continue;
            }
            if (Mapper.getTech(card) != null) {
                buttons.add(Buttons.green(
                        "revealSpecificVeiledCard_ability_" + card,
                        Mapper.getTech(card).getName()));
                embeds.add(Mapper.getTech(card).getRepresentationEmbed());
            }
            if (Mapper.getUnit(card) != null) {
                buttons.add(Buttons.gray(
                        "revealSpecificVeiledCard_units_" + card,
                        Mapper.getUnit(card).getName()));
                embeds.add(Mapper.getUnit(card).getRepresentationEmbed());
            }
            LeaderModel leaderModel = Mapper.getLeader(card);
            if (leaderModel != null) {
                if ("agent".equalsIgnoreCase(leaderModel.getType())) {
                    buttons.add(Buttons.blue(
                            "revealSpecificVeiledCard_genome_" + card, leaderModel.getLeaderPositionAndFaction()));
                    embeds.add(leaderModel.getRepresentationEmbed(true));
                }
                if ("hero".equalsIgnoreCase(leaderModel.getType())) {
                    buttons.add(Buttons.red(
                            "revealSpecificVeiledCard_paradigm_" + card, leaderModel.getLeaderPositionAndFaction()));
                    embeds.add(leaderModel.getRepresentationEmbed(true));
                }
            }
        }
        if (!buttons.isEmpty()) {
            buttons.add(Buttons.doneRedDeleteButtons(Lang.of(player)));
            MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                    player.getCardsInfoThread(),
                    build(
                            Msg.of("common.twilightsFall.veiled.choose").with("player", nameArg(player)),
                            Lang.of(player)),
                    embeds,
                    buttons);
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    build(Msg.of("common.twilightsFall.veiled.none").with("player", nameArg(player)), Lang.of(player)));
        }
    }

    @ButtonHandler("revealSpecificVeiledCard_")
    public static void revealSpecificVeiledCard(
            Game game, String buttonID, Player player, GenericInteractionCreateEvent event) {
        String type = buttonID.split("_")[1];
        String cardID = buttonID.split("_")[2];
        VeiledHeartService.doAction(VeiledHeartService.VeiledCardAction.UNVEIL, type, player, cardID);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("drawParadigm")
    public static void drawParadigm(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        if (buttonID.contains("AC")) {
            drawParadigm(game, player, event, false);
            ButtonHelper.deleteMessage(event);
        } else {
            drawParadigm(game, player, event, true);
        }
    }

    @ButtonHandler("addMagusSpliceCard")
    public static void addMagusSpliceCard(Game game, Player player, ButtonInteractionEvent event) {
        game.setStoredValue("paid6ForSplice", "yes");
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .build(Msg.of("common.buttonHelperTwilightsFall.magusHolderHasChosenPay"), Lang.of(game)));
        List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "both");
        Button DoneExhausting = Buttons.DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT;
        buttons.add(DoneExhausting);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean().build(Msg.of("common.buttonHelperTwilightsFall.pay3ResourcesAnd3"), Lang.of(game)),
                buttons);
    }

    public static void drawParadigm(Game game, Player player, ButtonInteractionEvent event, boolean scPara) {
        drawParadigm(game, player, event, scPara, false);
    }

    public static void drawParadigm(
            Game game, Player player, ButtonInteractionEvent event, boolean scPara, boolean artifice) {

        if (scPara) {
            String messageID = event.getMessageId();
            boolean used = ButtonHelperSCs.addUsedSCPlayer(messageID, game, player);
            StrategyCardModel scModel = game.getStrategyCardModelByInitiative(8).get();
            if (!player.getFollowedSCs().contains(scModel.getInitiative())) {
                ButtonHelperFactionSpecific.resolveVadenSCDebt(player, scModel.getInitiative(), game, event);
            }

            if (!used
                    && (scModel.usesAutomationForSCID("pok8imperial") || scModel.usesAutomationForSCID("tf8"))
                    && !player.getFollowedSCs().contains(scModel.getInitiative())
                    && game.getPlayedSCs().contains(scModel.getInitiative())) {
                int scNum = scModel.getInitiative();
                player.addFollowedSC(scNum, event);
                ButtonHelperFactionSpecific.resolveVadenSCDebt(player, scNum, game, event);
                if (player.getStrategicCC() > 0) {
                    ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event, "followed **Aeterna**");
                }

                String message = ButtonHelperSCs.deductCC(game, player, scNum);
                ReactionService.addReaction(event, game, player, message);
            }
        }

        List<String> paradigms = game.getParadigmSpliceDeck(false);
        String paradigm = paradigms.getFirst();
        drawSpecificParadigm(game, player, paradigm);
        if (!scPara && artifice) {
            if (game.getStoredValue("artificeParadigms").isEmpty()) {
                game.setStoredValue("artificeParadigms", paradigm);
            } else {
                game.setStoredValue("artificeParadigms", game.getStoredValue("artificeParadigms") + "_" + paradigm);
            }
        }
    }

    public static boolean drawSpecificParadigm(
            Game game, Player player, String paradigm, boolean checkDeck, boolean checkDrawn) {
        if (checkDeck
                && !Mapper.getDeck(game.getParadigmSpliceDeckID()).getNewDeck().contains(paradigm)) {
            return false;
        }
        if (checkDrawn
                && List.of(game.getStoredValue("savedParadigms").split("_")).contains(paradigm)) {
            return false;
        }
        drawSpecificParadigm(game, player, paradigm);
        return true;
    }

    private static void drawSpecificParadigm(Game game, Player player, String paradigm) {
        String valueToStore = game.getStoredValue("savedParadigms");
        if (!valueToStore.isEmpty()) {
            valueToStore += "_";
        }
        valueToStore += paradigm;
        game.setStoredValue("savedParadigms", valueToStore);

        MessageHelper.sendMessageToChannelWithEmbed(
                game.isVeiledHeartMode() ? player.getCardsInfoThread() : player.getCorrectChannel(),
                text(
                        game,
                        Msg.of("common.twilightsFall.paradigm.drawn")
                                .with("player", nameArg(player))
                                .with("card", Arg.raw(Mapper.getLeader(paradigm).getName()))),
                Mapper.getLeader(paradigm).getRepresentationEmbed(false, true, false, false, true));
        if (game.isVeiledHeartMode()) {
            VeiledHeartService.doAction(
                    VeiledHeartService.VeiledCardAction.DRAW,
                    VeiledHeartService.VeiledCardType.PARADIGM,
                    player,
                    paradigm);
        } else {
            player.addLeader(paradigm);
            player.getLeaderByID(paradigm).get().setLocked(false);
        }
    }

    private static List<Button> getSpliceButtons(Game game, String type, List<String> cards, Player player) {
        return getSpliceButtons(game, type, cards, player, "selectASpliceCard_");
    }

    public static List<Button> getSpliceButtons(
            Game game, String type, List<String> cards, Player player, String prefix) {
        List<Button> buttons = new ArrayList<>();
        if (!cards.isEmpty()) {
            if ("ability".equalsIgnoreCase(type)) {
                for (String card : cards) {
                    String name = Mapper.getTech(card).getName();
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + prefix + card,
                            name,
                            Mapper.getTech(card).getSingleTechEmoji()));
                }
            }
            if ("genome".equalsIgnoreCase(type)) {
                for (String card : cards) {
                    String name = Mapper.getLeader(card).getTFNameIfAble();
                    String faction = Mapper.getLeader(card).getFaction();
                    if (faction.contains("keleres")) {
                        faction = "keleresm";
                    }
                    FactionModel factionModel = Mapper.getFaction(faction);
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + prefix + card, name, factionModel.getFactionEmoji()));
                }
            }
            if ("units".equalsIgnoreCase(type)) {
                for (String card : cards) {
                    if (Mapper.getUnit(card) != null) {
                        String name = Mapper.getUnit(card).getName();
                        buttons.add(Buttons.green(
                                player.factionButtonChecker() + prefix + card,
                                name,
                                Mapper.getUnit(card).getUnitEmoji()));
                    } else {
                        MessageHelper.sendMessageToChannel(
                                player.getCorrectChannel(),
                                "Error: (report to fin) could not find unit for card ID: " + card);
                    }
                }
            }
        }
        if (!game.getStoredValue("engineerACSplice").startsWith("remove") && !prefix.contains("manipulate")) {
            if (!player.hasTech("wavelength")) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + prefix + "wavelength", "Wavelength", TechEmojis.GenericTF));
            }
            if (!player.hasTech("antimatter")) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + prefix + "antimatter", "Antimatter", TechEmojis.GenericTF));
            }
        }
        return buttons;
    }

    public static void sendSpliceDeck(Game game, String type, ButtonInteractionEvent event) {
        List<String> cards = getDeckForSplicing(game, type, 200, true);
        if (cards.isEmpty()) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), deckEmpty(game, type));
            return;
        }
        List<MessageEmbed> embeds = new ArrayList<>();
        if ("ability".equalsIgnoreCase(type)) {
            for (String card : cards) {
                embeds.add(Mapper.getTech(card).getRepresentationEmbed());
            }
        }
        if ("genome".equalsIgnoreCase(type) || "paradigm".equalsIgnoreCase(type)) {
            for (String card : cards) {
                embeds.add(Mapper.getLeader(card).getRepresentationEmbed(false, true, false, false, true));
            }
        }
        if ("units".equalsIgnoreCase(type)) {
            for (String card : cards) {
                UnitModel unit = Mapper.getUnit(card);
                if (unit != null) {
                    embeds.add(unit.getRepresentationEmbed());
                }
            }
        }
        String message = text(
                game,
                Msg.of("common.twilightsFall.deck.left")
                        .with("count", cards.size())
                        .with("type", type));
        if (game.isVeiledHeartMode()) {
            int veiledCount = VeiledHeartService.countVeiledCards(game, type);
            if (veiledCount > 0) {
                int deckCount = cards.size() - veiledCount;
                if (deckCount > 0) {
                    message = text(
                            game,
                            Msg.of("common.twilightsFall.deck.withVeiled")
                                    .with("deck", deckCount)
                                    .with("veiled", veiledCount)
                                    .with("total", cards.size())
                                    .with("type", type));
                } else {
                    message = text(
                            game,
                            Msg.of("common.twilightsFall.deck.onlyVeiled")
                                    .with("veiled", veiledCount)
                                    .with("type", type));
                }
            }
        }
        String threadName =
                text(game, Msg.of("common.twilightsFall.deck.threadName").with("type", type));
        MessageHelper.sendMessageToThread(event.getChannel(), threadName, message);
        MessageHelper.sendMessageEmbedsToThread(event.getChannel(), threadName, embeds);
    }

    public static List<MessageEmbed> getSpliceEmbeds(Game game, String type, List<String> cards, Player player) {
        List<MessageEmbed> embeds = new ArrayList<>();
        if ("ability".equalsIgnoreCase(type)) {
            for (String card : cards) {
                embeds.add(Mapper.getTech(card).getRepresentationEmbed());
            }
        }
        if ("genome".equalsIgnoreCase(type)) {
            for (String card : cards) {
                embeds.add(Mapper.getLeader(card).getRepresentationEmbed(false, true, false, false, true));
            }
        }
        if ("units".equalsIgnoreCase(type)) {
            for (String card : cards) {
                UnitModel unit = Mapper.getUnit(card);
                if (unit != null) {
                    embeds.add(unit.getRepresentationEmbed());
                }
            }
        }
        if (player != null && !player.hasTech("wavelength")) {
            embeds.add(Mapper.getTech("wavelength").getRepresentationEmbed());
        }
        if (player != null && !player.hasTech("antimatter")) {
            embeds.add(Mapper.getTech("antimatter").getRepresentationEmbed());
        }
        return embeds;
    }

    @ButtonHandler("radicalAdvancementStart")
    public static void startRadicalAdvancement(Game game, Player player, GenericInteractionCreateEvent event) {
        List<Button> buttons = new ArrayList<>();
        ButtonHelper.deleteMessage(event);
        for (String tech : player.getTechs()) {
            if ("antimatter".equalsIgnoreCase(tech) || "wavelength".equalsIgnoreCase(tech)) {
                continue;
            }
            buttons.add(discardButton(
                    game, "radAdvancementStep2_" + tech, Mapper.getTech(tech).getName()));
        }
        String msg = text(
                game, Msg.of("common.twilightsFall.radicalAdvancement.choose").with("player", nameArg(player)));
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
    }

    @ButtonHandler("radAdvancementStep2")
    public static void radAdvancementStep2(ButtonInteractionEvent event, Game game, String buttonID, Player player) {

        String cardID = buttonID.split("_")[1];
        MessageHelper.sendMessageToChannelWithEmbed(
                player.getCorrectChannel(),
                cardChange(
                        game,
                        "common.twilightsFall.card.lost",
                        player.getRepresentation(),
                        "ability",
                        Mapper.getTech(cardID).getName()),
                Mapper.getTech(cardID).getRepresentationEmbed());
        TechnologyType type = Mapper.getTech(cardID).getFirstType();

        List<MessageEmbed> embeds = new ArrayList<>();

        List<String> allCards = game.getAbilitySpliceDeck(false);
        Msg searched = Msg.of("common.twilightsFall.radicalAdvancement.searched")
                .with("player", nameArg(player))
                .with("found", "no")
                .with("card", Arg.raw(""));
        for (String card : allCards) {
            embeds.add(Mapper.getTech(card).getRepresentationEmbed());
            if (Mapper.getTech(card).getFirstType() == type) {
                player.addTech(card);
                searched = searched.with("found", "yes")
                        .with("card", Arg.raw(Mapper.getTech(card).getRepresentation(false)));
                break;
            }
        }
        String msg = text(game, searched);
        MessageHelper.sendMessageToChannelWithEmbeds(player.getCorrectChannel(), msg, embeds);
        player.removeTech(cardID);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("discardSpliceCard")
    public static void discardSpliceCard(Game game, String buttonID, Player player) {
        String type = buttonID;
        if (buttonID.contains("_")) {
            type = buttonID.split("_")[1];
        }

        if (game.isVeiledHeartMode()) {
            VeiledHeartService.sendVeiledButtons(VeiledHeartService.VeiledCardAction.DISCARD, type, player);
        }

        List<Button> buttons = new ArrayList<>();
        if ("ability".equalsIgnoreCase(type)) {
            for (String tech : player.getTechs()) {
                if ("antimatter".equalsIgnoreCase(tech) || "wavelength".equalsIgnoreCase(tech)) {
                    continue;
                }
                buttons.add(discardButton(
                        game,
                        "discardSpecificSpliceCard_" + type + "_" + tech,
                        Mapper.getTech(tech).getName()));
            }
        }
        if ("genome".equalsIgnoreCase(type)) {
            for (String leader : player.getLeaderIDs()) {
                if (!leader.contains("agent")) {
                    continue;
                }
                buttons.add(discardButton(
                        game,
                        "discardSpecificSpliceCard_" + type + "_" + leader,
                        Mapper.getLeader(leader).getTFNameIfAble()));
            }
        }
        if ("units".equalsIgnoreCase(type)) {
            for (String unit : player.getUnitsOwned()) {
                if (!Mapper.getUnit(unit).getIsUpgrade()) {
                    continue;
                }
                buttons.add(discardButton(
                        game,
                        "discardSpecificSpliceCard_" + type + "_" + unit,
                        Mapper.getUnit(unit).getName()));
            }
        }
        String msg = text(game, Msg.of("common.twilightsFall.discard.choose").with("player", nameArg(player)));
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
    }

    @ButtonHandler("discardSpecificSpliceCard")
    public static void discardSpecificSpliceCard(
            ButtonInteractionEvent event, Game game, String buttonID, Player player) {
        String type = buttonID.split("_")[1];

        String cardID = buttonID.split("_")[2];
        if ("ability".equalsIgnoreCase(type)) {
            player.removeTech(cardID);
            MessageHelper.sendMessageToChannelWithEmbed(
                    player.getCorrectChannel(),
                    cardChange(
                            game,
                            "common.twilightsFall.card.lost",
                            player.getRepresentation(),
                            "ability",
                            Mapper.getTech(cardID).getName()),
                    Mapper.getTech(cardID).getRepresentationEmbed());
        }
        if ("genome".equalsIgnoreCase(type)) {
            player.removeLeader(cardID);
            MessageHelper.sendMessageToChannelWithEmbed(
                    player.getCorrectChannel(),
                    cardChange(
                            game,
                            "common.twilightsFall.card.lost",
                            player.getRepresentation(),
                            "genome",
                            Mapper.getLeader(cardID).getTFNameIfAble()),
                    Mapper.getLeader(cardID).getRepresentationEmbed(false, true, false, false, true));
        }
        if ("units".equalsIgnoreCase(type)) {
            player.removeOwnedUnitByID(cardID);
            UnitModel u = Mapper.getUnit(cardID);
            if (u.getUnitType() != UnitType.Flagship && u.getUnitType() != UnitType.Mech) {
                String replacementUnit = u.getBaseType();
                player.addOwnedUnitByID(replacementUnit);
            }
            MessageHelper.sendMessageToChannelWithEmbed(
                    player.getCorrectChannel(),
                    cardChange(
                            game,
                            "common.twilightsFall.card.lost",
                            player.getRepresentation(),
                            "unitUpgrade",
                            Mapper.getUnit(cardID).getName()),
                    Mapper.getUnit(cardID).getRepresentationEmbed());
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("searchSpliceDeck")
    public static void searchSpliceDeck(Game game, String buttonID, Player player, ButtonInteractionEvent event) {
        String type = buttonID;
        if (buttonID.contains("_")) {
            type = buttonID.split("_")[1];
        }
        List<Button> buttons = new ArrayList<>();
        List<String> cards = getDeckForSplicing(game, type, 100, false);
        for (String card : cards) {
            String name = "ability".equalsIgnoreCase(type)
                    ? Mapper.getTech(card).getName()
                    : "genome".equalsIgnoreCase(type)
                            ? Mapper.getLeader(card).getName()
                            : Mapper.getUnit(card).getName();
            buttons.add(Buttons.green(
                    "drawSingularNewSpliceCard_" + type + "_" + card,
                    Msg.of("common.twilightsFall.search.draw.button").with("card", Arg.raw(name)),
                    Lang.of(game)));
        }
        MessageChannel channel = player.getCorrectChannel();
        if (game.isVeiledHeartMode()) {
            String msg = text(
                    game,
                    Msg.of("common.twilightsFall.search.searching")
                            .with("player", Arg.raw(player.getRepresentationNoPing()))
                            .with("type", type));
            MessageHelper.sendMessageToChannel(channel, msg);
            channel = player.getCardsInfoThread();
        }
        String msg = text(game, Msg.of("common.twilightsFall.search.choose").with("player", nameArg(player)));
        MessageHelper.sendMessageToChannelWithButtons(channel, msg, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("keepUnit_")
    public static void keepUnit(Game game, String buttonID, Player player, GenericInteractionCreateEvent event) {
        String cardID = buttonID.split("_")[1];
        UnitModel unitModel = Mapper.getUnit(cardID);
        String asyncId = unitModel.getAsyncId();
        if (!"fs".equalsIgnoreCase(asyncId) && !"mf".equalsIgnoreCase(asyncId)) {
            List<UnitModel> unitsToRemove = player.getUnitsByAsyncID(asyncId).stream()
                    .filter(unit -> unit.getFaction().isEmpty()
                            || unit.getUpgradesFromUnitId().isEmpty())
                    .toList();
            for (UnitModel u : unitsToRemove) {
                player.removeOwnedUnitByID(u.getId());
            }
        }
        player.addOwnedUnitByID(cardID);
        MessageHelper.sendMessageToChannelWithEmbed(
                player.getCorrectChannel(),
                cardChange(
                        game,
                        "common.twilightsFall.card.reacquired",
                        player.getRepresentation(),
                        "unitUpgrade",
                        Mapper.getUnit(cardID).getName()),
                Mapper.getUnit(cardID).getRepresentationEmbed());
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("drawSingularNewSpliceCard")
    public static void drawSingularNewSpliceCard(
            Game game, String buttonID, Player player, GenericInteractionCreateEvent event) {
        String type = buttonID;
        if (buttonID.contains("_")) {
            type = buttonID.split("_")[1];
        }
        if (buttonID.contains("sentient")) {
            player.setTg(player.getTg() - 4);
            ButtonHelper.deleteMessage(event);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    text(
                            game,
                            Msg.of("common.twilightsFall.sentientDatapool.paid")
                                    .with("player", Arg.raw(player.getRepresentationNoPing()))));
        }
        List<String> cardsToDraw = getDeckForSplicing(game, type, 1);
        if (cardsToDraw.isEmpty()) {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), deckEmpty(game, type));
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
            return;
        }
        String cardID = cardsToDraw.getFirst();
        if (buttonID.split("_").length > 2 && !buttonID.contains("pinktfmech") && !buttonID.contains("sentient")) {
            cardID = buttonID.split("_")[2];
            ButtonHelper.deleteMessage(event);
        }
        if (!game.isVeiledHeartMode()) {
            if ("ability".equalsIgnoreCase(type)) {
                player.addTech(cardID);
                MessageHelper.sendMessageToChannelWithEmbed(
                        player.getCorrectChannel(),
                        cardChange(
                                game,
                                "common.twilightsFall.card.acquired",
                                player.getRepresentationNoPing(),
                                "ability",
                                Mapper.getTech(cardID).getName()),
                        Mapper.getTech(cardID).getRepresentationEmbed());
            }
            if ("genome".equalsIgnoreCase(type)) {
                player.addLeader(cardID);
                MessageHelper.sendMessageToChannelWithEmbed(
                        player.getCorrectChannel(),
                        cardChange(
                                game,
                                "common.twilightsFall.card.acquired",
                                player.getRepresentationNoPing(),
                                "genome",
                                Mapper.getLeader(cardID).getName()),
                        Mapper.getLeader(cardID).getRepresentationEmbed(true));
            }
            if ("units".equalsIgnoreCase(type)) {
                UnitModel unitModel = Mapper.getUnit(cardID);
                String asyncId = unitModel.getAsyncId();
                if (!"fs".equalsIgnoreCase(asyncId) && !"mf".equalsIgnoreCase(asyncId)) {
                    List<UnitModel> unitsToRemove = player.getUnitsByAsyncID(asyncId).stream()
                            .filter(unit -> unit.getFaction().isEmpty()
                                    || unit.getUpgradesFromUnitId().isEmpty())
                            .toList();
                    for (UnitModel u : unitsToRemove) {
                        if (u.getAlias().contains("tf-") || u.getAlias().contains("tk-")) {
                            List<Button> buttons = new ArrayList<>();
                            buttons.add(keepUnitButton(game, u));
                            buttons.add(
                                    Buttons.red("deleteButtons", Msg.of("common.game.keepUnit.button"), Lang.of(game)));
                            MessageHelper.sendMessageToChannel(
                                    player.getCorrectChannel(),
                                    lostUpgrade(game, player.getRepresentationNoPing(), u),
                                    buttons);
                        }
                        if ("tf-floatingfactory".equalsIgnoreCase(u.getAlias())) {
                            for (Tile tile :
                                    ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Spacedock)) {
                                for (UnitHolder uh : tile.getPlanetUnitHolders()) {
                                    if (uh.getUnitCount(UnitType.Spacedock, player) > 0) {
                                        RemoveUnitService.removeUnit(
                                                event, tile, game, player, uh, UnitType.Spacedock, 1, false);
                                        AddUnitService.addUnits(event, tile, game, player.getColor(), "sd");
                                    }
                                }
                            }
                            MessageHelper.sendMessageToChannel(
                                    player.getCorrectChannel(), floatingFactories(game, player));
                        }
                        player.removeOwnedUnitByID(u.getId());
                    }
                }
                player.addOwnedUnitByID(cardID);
                MessageHelper.sendMessageToChannelWithEmbed(
                        player.getCorrectChannel(),
                        cardChange(
                                game,
                                "common.twilightsFall.card.acquired",
                                player.getRepresentationNoPing(),
                                "unitUpgrade",
                                Mapper.getUnit(cardID).getName()),
                        Mapper.getUnit(cardID).getRepresentationEmbed());
            }
        } else {
            VeiledHeartService.doAction(VeiledHeartService.VeiledCardAction.DRAW, type, player, cardID);
        }
        if (buttonID.contains("pinktfmech")) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    text(
                            game,
                            Msg.of("common.twilightsFall.pinkMech.removeMech").with("player", nameArg(player))),
                    ButtonHelperModifyUnits.getRemoveThisTypeOfUnitButton(player, game, "mech", true));
        }
    }

    public static void drawAbilityFromDeck(Game game, Player player) {
        List<String> deck = game.getAbilitySpliceDeck(false);
        if (deck.isEmpty()) {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), deckEmpty(game, "ability"));
            return;
        }

        String drawnCard = deck.getFirst();
        if (!game.isVeiledHeartMode()) {
            player.addTech(drawnCard);
            TechnologyModel model = Mapper.getTech(drawnCard);
            String msg = cardChange(
                    game, "common.twilightsFall.card.acquired", player.getRepresentation(), "ability", model.getName());
            MessageHelper.sendMessageToChannelWithEmbed(
                    player.getCorrectChannel(), msg, model.getRepresentationEmbed());
        } else {
            VeiledHeartService.doAction(
                    VeiledHeartService.VeiledCardAction.DRAW,
                    VeiledHeartService.VeiledCardType.ABILITY,
                    player,
                    drawnCard);
        }
    }

    public static List<String> getDeckForSplicing(Game game, String type, int size) {
        return getDeckForSplicing(game, type, size, false);
    }

    private static List<String> getDeckForSplicing(Game game, String type, int size, boolean includeVeiledCards) {
        List<String> cards = new ArrayList<>();
        List<String> allCards = new ArrayList<>();
        if ("ability".equalsIgnoreCase(type)) {
            allCards = game.getAbilitySpliceDeck(includeVeiledCards);
        } else if ("genome".equalsIgnoreCase(type)) {
            allCards = game.getGenomeSpliceDeck(includeVeiledCards);
        } else if ("units".equalsIgnoreCase(type)) {
            allCards = game.getUnitSpliceDeck(includeVeiledCards);
        } else if ("paradigm".equalsIgnoreCase(type)) {
            allCards = game.getParadigmSpliceDeck(includeVeiledCards);
        }

        for (int i = 0; i < size && !allCards.isEmpty(); i++) {
            cards.add(allCards.removeFirst());
        }

        return cards;
    }

    private static void setNewSpliceCards(Game game, String type, int size) {
        List<String> cards = getDeckForSplicing(game, type, size);
        game.removeStoredValue("savedSpliceCards");
        for (String card : cards) {
            if (game.getStoredValue("savedSpliceCards").isEmpty()) {
                game.setStoredValue("savedSpliceCards", card);
            } else {
                game.setStoredValue("savedSpliceCards", game.getStoredValue("savedSpliceCards") + "_" + card);
            }
        }
    }

    public static String addSpliceCardToSplice(Game game, String type) {
        List<String> cards = getDeckForSplicing(game, type, 100);
        for (String card : cards) {
            if (game.getStoredValue("savedSpliceCards").contains(card)) {
                continue;
            }
            if (game.getStoredValue("savedSpliceCards").isEmpty()) {
                game.setStoredValue("savedSpliceCards", card);
            } else {
                game.setStoredValue("savedSpliceCards", game.getStoredValue("savedSpliceCards") + "_" + card);
            }
            return card;
        }
        return "nothing";
    }

    private static String text(Game game, Msg msg) {
        return build(msg, Lang.of(game));
    }

    private static String cardChange(Game game, String key, String player, String kind, String card) {
        return text(
                game,
                Msg.of(key).with("player", Arg.raw(player)).with("kind", kind).with("card", Arg.raw(card)));
    }

    private static String spliced(Game game, Player player, String kind, String card) {
        return text(
                game,
                Msg.of("common.twilightsFall.splice.splicedIn")
                        .with("player", nameArg(player))
                        .with("kind", kind)
                        .with("card", Arg.raw(card)));
    }

    private static String deckEmpty(Game game, String type) {
        return text(game, Msg.of("common.twilightsFall.deck.empty").with("type", type));
    }

    private static Button discardButton(Game game, String id, String card) {
        return Buttons.red(
                id, Msg.of("common.twilightsFall.discard.button").with("card", Arg.raw(card)), Lang.of(game));
    }

    private static Button keepUnitButton(Game game, UnitModel unit) {
        return Buttons.green(
                "keepUnit_" + unit.getAlias(),
                Msg.of("common.twilightsFall.keepUnit.button").with("unit", Arg.raw(unit.getName())),
                Lang.of(game));
    }

    private static String lostUpgrade(Game game, String player, UnitModel unit) {
        return text(
                game,
                Msg.of("common.twilightsFall.unitUpgrade.autoLost")
                        .with("player", Arg.raw(player))
                        .with("unit", Arg.raw(unit.getNameRepresentation())));
    }

    private static String floatingFactories(Game game, Player player) {
        return text(game, Msg.of("common.twilightsFall.floatingFactory.moved").with("player", nameArg(player)));
    }

    public static void startInauguralSplice(Game game) {
        // The inaugural splice uses the seating order, so it's set here already
        if (!game.isFowMode()) {
            Helper.setOrder(game);
        }
        game.setBagDraft(new InauguralSpliceFrankenDraft(game));
        FrankenDraftBagService.startDraft(game);
    }
}
