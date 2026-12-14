package ti4.helpers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import org.jetbrains.annotations.NotNull;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.DoneButtonKind;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.AdministrativeExemptionLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.TheodisiAgendaResolver;
import ti4.discord.interactions.buttons.handlers.commandcounter.CommandCounterButtonHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomStrainHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ardentia.ArdentiaPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa.OnyxxaAbilityHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.BeansMonumentHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsBRButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsPoKButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsTEButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TwilightsFallMonumentsButtonHandler;
import ti4.discord.interactions.buttons.ids.ConstructionPlacementIds;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.helpers.thirtyk.ThirtyKRelicHooks;
import ti4.helpers.thirtyk.ThirtyKSecretHooks;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.GameMessage;
import ti4.message.GameMessageManager;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.PublicObjectiveModel;
import ti4.model.StrategyCardModel;
import ti4.service.actioncard.LieInWaitService;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.button.ReactionService;
import ti4.service.emoji.CardEmojis;
import ti4.service.fow.GMService;
import ti4.service.game.MonumentsService;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.service.leader.RefreshLeaderService;
import ti4.service.leader.agent.modules.homebrew.bluereverie.KaltrimAgent;
import ti4.service.megagame.MegagameFollowGuard;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.objectives.ScorePublicObjectiveService;
import ti4.service.strategycard.PlayStrategyCardService;
import ti4.service.strategycard.StrategyCardMessageService;
import ti4.service.unit.AddUnitService;

public final class ButtonHelperSCs {

    @ButtonHandler("constructionPrimary_produce")
    public static void resolveConstructionPrimaryTE(Game game, Player player) {
        List<Tile> tiles = ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Spacedock);

        String prefix = player.factionButtonChecker() + "constructionBuild_";
        List<Button> buttons = new ArrayList<>();
        tiles.forEach(
                t -> buttons.add(Buttons.blue(prefix + t.getPosition(), t.getRepresentationForButtons(game, player))));

        MessageHelper.sendMessageToCorrectChannelWithButtons(
                player, StrategyCardFollowMessages.chooseProductionSystem(player), buttons);
    }

    @ButtonHandler("constructionBuild_")
    public static void resolveConstructionBuild(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String pos = buttonID.replace("constructionBuild_", "");
        Tile tile = game.getTileByPosition(pos);

        ButtonHelper.sendMessageToRightStratThread(
                player,
                game,
                StrategyCardFollowMessages.render(
                        StrategyCardFollowMessages.constructionBuilding(player, tile.getRepresentation()),
                        Lang.of(game),
                        game),
                "construction");

        List<Button> buttons = Helper.getPlaceUnitButtons(event, player, game, tile, "construction", "place");
        int productionVal = Helper.getProductionValue(player, game, tile, true);
        SupportedLanguage lang = Lang.forCorrectChannel(player);
        String message = productionPrompt(
                StrategyCardFollowMessages.productionPromptConstruction(
                        player, ButtonHelper.getListOfStuffAvailableToSpend(player, game, tile)),
                player,
                game,
                productionVal,
                Helper.getProductionValue(player, game, tile, false) > productionVal,
                lang);

        ButtonHelper.deleteMessage(event);
        MessageHelper.sendSpendSummaryToChannel(player.getCorrectChannel(), message);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(), StrategyCardFollowMessages.produceUnits(), lang, game, buttons);
        offerProductionBiomes(game, player, tile);
    }

    private static String productionPrompt(
            Msg opening,
            Player player,
            Game game,
            int productionValue,
            boolean onlyOneSpaceDockCounts,
            SupportedLanguage lang) {
        List<Msg> lines = new ArrayList<>();
        lines.add(opening);
        lines.add(StrategyCardFollowMessages.productionValue(productionValue));
        if (onlyOneSpaceDockCounts) {
            lines.add(StrategyCardFollowMessages.oneSpaceDock());
        }
        if (productionValue > 0 && game.playerHasLeaderUnlockedOrAlliance(player, "cabalcommander")) {
            lines.add(StrategyCardFollowMessages.cabalCommander());
        }
        if (productionValue > 0 && IsPlayerElectedService.isPlayerElected(game, player, "prophecy")) {
            lines.add(StrategyCardFollowMessages.prophecyOfIxth());
        }
        List<String> rendered = new ArrayList<>();
        for (Msg line : lines) {
            rendered.add(StrategyCardFollowMessages.render(line, lang, game));
        }
        return String.join("\n", rendered);
    }

    private static void offerProductionBiomes(Game game, Player player, Tile tile) {
        if (!player.hasUnit("tf-productionbiomes")
                || !ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Spacedock)
                        .contains(tile)) {
            return;
        }
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.USE_PRODUCTION_BIOMES);
        MessageHelper.sendMessageToCorrectChannelWithButtons(
                player, StrategyCardFollowMessages.productionBiomes(player), buttons);
    }

    @ButtonHandler("warfareTeBuild")
    private static void warfareSecondaryThundersEdge(ButtonInteractionEvent event, Game game, Player player) {
        StrategyCardModel warfare = Mapper.getStrategyCard("te6warfare");
        if (warfare == null) return;
        String messageID = event.getMessageId();
        boolean used = addUsedSCPlayer(messageID, game, player);
        if (!used
                && !player.getFollowedSCs().contains(warfare.getInitiative())
                && game.getPlayedSCs().contains(warfare.getInitiative())) {
            int scNum = warfare.getInitiative();
            player.addFollowedSC(scNum, event);
            ButtonHelperFactionSpecific.resolveVadenSCDebt(player, scNum, game, event);
            if (player.getStrategicCC() > 0) {
                ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event, "followed **Warfare**");
            }
            String message = deductCC(game, player, scNum);
            ReactionService.addReaction(event, game, player, message);
        }

        sendWarfareButtons(event, game, player, warfare);
    }

    private static void sendWarfareButtons(
            ButtonInteractionEvent event, Game game, Player player, StrategyCardModel model) {
        boolean singleDock = !model.usesAutomationForSCID("te6warfare");

        Tile tile = player.getHomeSystemTile();
        if (tile == null) {
            MessageHelper.sendMessageToCorrectChannel(player, StrategyCardFollowMessages.warfareNoHomeSystem(player));
            return;
        }
        List<Button> buttons = Helper.getPlaceUnitButtons(event, player, game, tile, "warfare", "place");
        int productionValue = Helper.getProductionValue(player, game, tile, singleDock);
        SupportedLanguage lang = Lang.of(player);
        String message = productionPrompt(
                StrategyCardFollowMessages.productionPrompt(
                        player, ButtonHelper.getListOfStuffAvailableToSpend(player, game, tile, true)),
                player,
                game,
                productionValue,
                false,
                lang);
        MessageChannel channel = game.isFowMode() ? player.getPrivateChannel() : player.getCardsInfoThread();
        MessageHelper.sendSpendSummaryToChannel(channel, message);
        MessageHelper.sendMessageToChannelWithButtons(
                channel, StrategyCardFollowMessages.produceUnits(), lang, game, buttons);
        offerProductionBiomes(game, player, tile);
    }

    @ButtonHandler("diploRefresh2")
    public static void diploRefresh2(Game game, Player player, ButtonInteractionEvent event) {
        if (MegagameFollowGuard.refusesPressOnOtherGroupsCard(event, game, player)) {
            return;
        }
        String messageID = event.getMessageId();
        boolean used = addUsedSCPlayer(messageID, game, player);
        StrategyCardModel scModel = null;
        for (int scNum : player.getUnfollowedSCs()) {
            if (game.getStrategyCardModelByInitiative(scNum).get().usesAutomationForSCID("pok2diplomacy")) {
                scModel = game.getStrategyCardModelByInitiative(scNum).get();
            }
        }
        if (scModel == null) {
            scModel = MegagameGroupService.strategyCardByName(game, player, "diplomacy");
        }
        if (scModel == null) {
            scModel = game.getStrategyCardModelByAnyId("tf2").orElse(null);
        }
        if (!used
                && scModel != null
                && scModel.usesAutomationForSCID("pok2diplomacy")
                && !player.getFollowedSCs().contains(scModel.getInitiative())
                && game.getPlayedSCs().contains(scModel.getInitiative())) {
            int scNum = scModel.getInitiative();
            player.addFollowedSC(scNum, event);
            boolean followsForFree = player.hasAbility("diplomatic_immunity");
            ButtonHelperFactionSpecific.resolveVadenSCDebt(player, scNum, game, event);
            if (!followsForFree) {
                if (player.getStrategicCC() > 0) {
                    ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event, "followed **Diplomacy**");
                }
                String message = deductCC(game, player, scNum);
                ReactionService.addReaction(event, game, player, message);
            } else {
                ReactionService.addReaction(
                        event,
                        game,
                        player,
                        reactionText(StrategyCardFollowMessages.diplomaticImmunity(), player, game));
            }
        }
        if (scModel != null && !player.getFollowedSCs().contains(scModel.getInitiative())) {
            ButtonHelperFactionSpecific.resolveVadenSCDebt(player, scModel.getInitiative(), game, event);
        }
        ReactionService.addReaction(event, game, player);
        Msg message = StrategyCardFollowMessages.choosePlanetsToReady(player);

        if (game.isMonumentsMode()) {
            if (scModel != null
                    && scModel.usesAutomationForSCID("pok2diplomacy")
                    && game.getPlayedSCs().contains(scModel.getInitiative())
                    && MonumentsService.isMonumentOnBoard(game, player, "olradin_monument")) {
                Planet monumentPlanet = MonumentsService.getPlayerMonumentPlanet(game, player);
                if (monumentPlanet != null) {
                    player.refreshPlanet(monumentPlanet.getName());

                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            player.getRepresentation()
                                    + " readied "
                                    + monumentPlanet.getRepresentation(game)
                                    + " due to _Diplomatic Enclave_.");
                }
            }
        }

        List<Button> buttons = Helper.getPlanetRefreshButtons(player, game);
        SupportedLanguage lang = game.isFowMode() ? Lang.of(event, game) : Lang.of(game);
        buttons.add(StrategyCardFollowMessages.doneReadying(player, lang));
        if (game.isFowMode()) {
            MessageHelper.sendMessageToEventChannelWithEphemeralButtons(
                    event, StrategyCardFollowMessages.render(message, lang, game), buttons);
        } else {
            ButtonHelper.sendMessageToRightStratThread(
                    player, game, StrategyCardFollowMessages.render(message, lang, game), "diplomacy", buttons);
        }
        if (player.hasAbility("peace_accords") && !game.isTwilightsFallMode()) {
            List<Button> buttons2 = ButtonHelperAbilities.getXxchaPeaceAccordsButtons(
                    game, player, event, player.factionButtonChecker());
            if (!buttons2.isEmpty()) {
                buttons2.add(Buttons.DECLINE_DELETE_BUTTONS);
                MessageHelper.sendMessageToCorrectChannelWithButtons(
                        player, StrategyCardFollowMessages.peaceAccords(player), buttons2);
            }
        }
    }

    @ButtonHandler("nekroFollowTech")
    public static void nekroFollowTech(Game game, Player player, ButtonInteractionEvent event) {
        if (MegagameFollowGuard.refusesPressOnOtherGroupsCard(event, game, player)) {
            return;
        }
        boolean used = addUsedSCPlayer(event.getMessageId(), game, player);
        StrategyCardModel scModel = null;
        for (int scNum : player.getUnfollowedSCs()) {
            if (game.getStrategyCardModelByInitiative(scNum).get().usesAutomationForSCID("pok7technology")) {
                scModel = game.getStrategyCardModelByInitiative(scNum).get();
            }
        }
        if (scModel == null) {
            scModel = MegagameGroupService.strategyCardByName(game, player, "technology");
        }

        if (!used
                && scModel != null
                && scModel.usesAutomationForSCID("pok7technology")
                && !player.getFollowedSCs().contains(scModel.getInitiative())
                && game.getPlayedSCs().contains(scModel.getInitiative())) {

            int scNum = scModel.getInitiative();
            player.addFollowedSC(scNum, event);
            ButtonHelperFactionSpecific.resolveVadenSCDebt(player, scNum, game, event);
            if (player.getStrategicCC() > 0) {
                ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event, "followed **Technology**");
            }
            String message = deductCC(game, player, scNum);
            if (game.isFowMode()) {
                reactToStrategyCardMessage(game, player, scNum, message);
            } else {
                ReactionService.addReaction(event, game, player, message);
            }
        }
        SupportedLanguage lang = Lang.of(player);
        game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
        List<Button> buttons = StrategyCardFollowMessages.gainCommandTokenButtons("", lang);
        buttons.add(DoneButtonKind.GAINING_CC.red("technology"));
        buttons.add(StrategyCardFollowMessages.resetCommandTokens(player, lang));
        List<Button> buttons2 = Collections.singletonList(StrategyCardFollowMessages.exhaustPlanets(lang));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                StrategyCardFollowMessages.currentCommandTokens(player),
                lang,
                game,
                List.copyOf(buttons));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                StrategyCardFollowMessages.exhaustPlanetsPrompt(player),
                lang,
                game,
                buttons2);
    }

    @ButtonHandler("preDeclineSC_")
    public static void preDeclineSC(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String sc = buttonID.split("_")[1];
        String decision = buttonID.split("_")[2];
        SupportedLanguage lang = Lang.of(player);
        String cardName = game.getStrategyCardModelByInitiative(Integer.parseInt(sc))
                .get()
                .getName();
        List<Button> scButtons = new ArrayList<>();
        scButtons.add(StrategyCardFollowMessages.undoPreDecline(Integer.parseInt(sc), lang));
        Msg msg;
        if ("no".equalsIgnoreCase(decision)) {
            msg = StrategyCardFollowMessages.decidingLater(cardName);
        } else {
            msg = StrategyCardFollowMessages.prePassing(cardName);
            game.setStoredValue("prePassOnSC" + sc + "Round" + game.getRound() + player.getFaction(), "yes");
        }
        event.getMessage()
                .editMessage(StrategyCardFollowMessages.render(msg, lang, game))
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(scButtons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("getPreDeclineSCButtons_")
    public static void getPreDeclineSCButtons(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        int sc = Integer.parseInt(buttonID.split("_")[1]);
        game.removeStoredValue("prePassOnSC" + sc + "Round" + game.getRound() + player.getFaction());
        SupportedLanguage lang = Lang.of(player);
        List<Button> scButtons = new ArrayList<>();
        scButtons.add(StrategyCardFollowMessages.dontFollow(
                sc, game.getStrategyCardModelByInitiative(sc).get().getName(), lang));
        scButtons.add(StrategyCardFollowMessages.decideLater(sc, lang));
        event.getMessage()
                .editMessage(StrategyCardFollowMessages.render(StrategyCardFollowMessages.decideAgain(), lang, game))
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(scButtons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("score_imperial")
    public static void scoreImperial(Game game, Player player, ButtonInteractionEvent event) {
        if (player == null || game == null) return;
        if (!player.controlsMecatol(true) && !TheodisiAgendaResolver.hasSeatOfPower(game, player)) {
            MessageHelper.sendMessageToCorrectChannel(player, StrategyCardFollowMessages.notMecatolController());
            return;
        }
        boolean used = addUsedSCPlayer(event.getMessageId() + "score_imperial", game, player);
        if (used) return;
        ButtonHelperFactionSpecific.keleresIIHQCCGainCheck(player, game);
        int pointsBefore = player.getTotalVictoryPoints();
        ScorePublicObjectiveService.scorePO(event, game, player, 0);
        if (player.getTotalVictoryPoints() > pointsBefore) ThirtyKSecretHooks.onImperialPointScored(game, player);
    }

    @ButtonHandler("sc_trade_follow")
    @ButtonHandler("sc_follow_trade")
    public static void followTrade(Game game, Player player, ButtonInteractionEvent event) {
        if (MegagameFollowGuard.refusesPressOnOtherGroupsCard(event, game, player)) {
            return;
        }
        boolean used = addUsedSCPlayer(event.getMessageId(), game, player);
        StrategyCardModel scModel = null;
        for (int scNum : player.getUnfollowedSCs()) {
            if (game.getStrategyCardModelByInitiative(scNum).get().usesAutomationForSCID("pok5trade")) {
                scModel = game.getStrategyCardModelByInitiative(scNum).get();
            }
        }
        if (scModel == null) {
            scModel = MegagameGroupService.strategyCardByName(game, player, "trade");
        }
        if (scModel == null) {
            scModel = game.getStrategyCardModelByAnyId("tf5").orElse(null);
        }
        int scNum = scModel.getInitiative();
        if ((used || player.getFollowedSCs().contains(scNum))
                && OnyxxaAbilityHandler.trySpendForStrategicFluidity(game, player, event, scNum)) {
            return;
        }
        if (used) {
            return;
        }
        OnyxxaAbilityHandler.checkSilentAccord(game, player, event, scNum);

        boolean firstFollow = !player.getFollowedSCs().contains(scNum);
        if (player.getStrategicCC() > 0) {
            ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event, "followed **Trade**");
        }
        String message = deductCC(game, player, scNum);
        if (firstFollow) {
            ButtonHelperFactionSpecific.resolveVadenSCDebt(player, scNum, game, event);
        }
        player.addFollowedSC(scNum, event);
        ButtonHelperStats.replenishComms(event, game, player, true);
        resolveBrTradeFollowBenefits(game, player, scModel, firstFollow);

        ReactionService.addReaction(event, game, player, message);
        ReactionService.addReaction(
                event, game, player, reactionText(StrategyCardFollowMessages.replenished(), player, game));
    }

    @ButtonHandler("sc_draw_so")
    public static void scDrawSO(Game game, Player player, ButtonInteractionEvent event) {
        if (MegagameFollowGuard.refusesPressOnOtherGroupsCard(event, game, player)) {
            return;
        }
        String messageID = event.getMessageId();
        boolean used = addUsedSCPlayer(messageID, game, player);
        StrategyCardModel scModel = null;
        for (int scNum : player.getUnfollowedSCs()) {
            if (game.getStrategyCardModelByInitiative(scNum).get().usesAutomationForSCID("pok8imperial")
                    || game.getStrategyCardModelByInitiative(scNum).get().usesAutomationForSCID("tf8")) {
                scModel = game.getStrategyCardModelByInitiative(scNum).get();
            }
        }
        if (scModel == null) {
            scModel = MegagameGroupService.strategyCardByName(game, player, "imperial");
        }
        if (scModel == null) {
            scModel = game.getStrategyCardModelByAnyId("tf8").orElse(null);
        }
        if (!game.getPhaseOfGame().contains("agenda")
                && !used
                && (scModel.usesAutomationForSCID("pok8imperial") || scModel.usesAutomationForSCID("tf8"))
                && !player.getFollowedSCs().contains(scModel.getInitiative())
                && game.getPlayedSCs().contains(scModel.getInitiative())) {
            int scNum = scModel.getInitiative();
            player.addFollowedSC(scNum, event);
            ButtonHelperFactionSpecific.resolveVadenSCDebt(player, scNum, game, event);
            if (player.getStrategicCC() > 0) {
                ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event, "followed **Imperial**");
            }
            String message = deductCC(game, player, scNum);
            ReactionService.addReaction(event, game, player, message);
        }
        if (!player.getFollowedSCs().contains(scModel.getInitiative())) {
            ButtonHelperFactionSpecific.resolveVadenSCDebt(player, scModel.getInitiative(), game, event);
        }
        boolean used2 = addUsedSCPlayer(messageID + "so", game, player);
        if (used2) return;

        Player imperialHolder = Helper.getPlayerWithThisSC(game, scModel.getInitiative());
        if (game.getPhaseOfGame().contains("agenda")) {
            imperialHolder = game.getPlayer(game.getSpeakerUserID());
        }
        List<Player> players = PlayStrategyCardService.getPlayersInFollowOrder(game, imperialHolder);
        String key2 = "queueToDrawSOs";
        String key3 = "potentialBlockers";
        SupportedLanguage lang = Lang.forCorrectChannel(player);
        String message = reactionText(StrategyCardFollowMessages.drewSecret(), player, game);
        for (Player player2 : players) {
            if (player2 == player) {
                game.drawSecretObjective(player.getUserID());
                if (player.hasAbility("plausible_deniability")) {
                    game.drawSecretObjective(player.getUserID());
                    message += " "
                            + StrategyCardFollowMessages.render(
                                    StrategyCardFollowMessages.drewSecondSecret(), lang, game);
                }
                if (player.hasAbility("multitasking")) {
                    LunariumAbilityHandler.offerFactionSheetCCButtons(game, player);
                }
                if (player.hasUnlockedBreakthrough("lunariumbt")) {
                    LunariumBreakthroughHandler.offerDarkSideExploitationButtons(game, player);
                }
                SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player, event);
                break;
            }
            if (game.getStoredValue(key3).contains(player2.getFaction() + "*")) {
                message = StrategyCardFollowMessages.render(StrategyCardFollowMessages.secretQueued(), lang, game);
                if (!game.isFowMode()) {
                    message += "\n"
                            + StrategyCardFollowMessages.render(
                                    StrategyCardFollowMessages.secretQueueWaitingOn(player2), lang, game);
                    if (player2.getSecretsCountedTowardLimit() >= player2.getMaxSOCount()) {
                        message += " "
                                + StrategyCardFollowMessages.render(
                                        StrategyCardFollowMessages.secretQueueMustDiscard(), lang, game);
                    }
                }
                if (FoWHelper.isFogQol01(game)) {
                    GMService.logPlayerActivity(
                            game,
                            player2,
                            StrategyCardFollowMessages.render(
                                    StrategyCardFollowMessages.blockingSecretQueue(player2), Lang.of(game), game));
                }
                game.setStoredValue(key2, game.getStoredValue(key2) + player.getFaction() + "*");
                break;
            }
        }
        ReactionService.addReaction(event, game, player, message);
    }

    @ButtonHandler("sc_refresh")
    public static void refresh(Game game, Player player, ButtonInteractionEvent event) {
        if (MegagameFollowGuard.refusesPressOnOtherGroupsCard(event, game, player)) {
            return;
        }
        resolveRefresh(game, player, event);
    }

    private static boolean resolveRefresh(Game game, Player player, ButtonInteractionEvent event) {
        StrategyCardModel scModel = null;
        for (int scNum : player.getUnfollowedSCs()) {
            StrategyCardModel model =
                    game.getStrategyCardModelByInitiative(scNum).orElse(null);
            if (model != null && model.usesAutomationForSCID("pok5trade")) {
                scModel = model;
                break;
            }
        }
        if (scModel == null) {
            scModel = MegagameGroupService.strategyCardByName(game, player, "trade");
        }
        if (scModel == null) {
            scModel = game.getStrategyCardModelByAnyId("tf5").orElse(null);
        }
        if (scModel == null) {
            MessageHelper.sendMessageToCorrectChannel(player, StrategyCardFollowMessages.tradeNotFound());
            return false;
        }
        if (!payForBrTradeFollow(game, player, event, scModel)) {
            return false;
        }
        boolean used = addUsedSCPlayer(event.getMessageId(), game, player);
        if (used) {
            return false;
        }
        int initComm = player.getCommodities();
        player.setCommodities(player.getCommodities() + player.getCommoditiesTotal());
        int tradeInitiative = scModel.getInitiative();
        boolean firstFollow = !player.getFollowedSCs().contains(tradeInitiative);
        if (firstFollow) {
            ButtonHelperFactionSpecific.resolveVadenSCDebt(player, tradeInitiative, game, event);
        }
        player.addFollowedSC(tradeInitiative, event);
        resolveBrTradeFollowBenefits(game, player, scModel, firstFollow);
        ReactionService.addReaction(
                event, game, player, reactionText(StrategyCardFollowMessages.replenished(), player, game));
        ButtonHelper.resolveMinisterOfCommerceCheck(game, player, event);
        ButtonHelperAgents.cabalAgentInitiation(game, player);
        BloomStrainHandler.resolveRhizomaticActive(player, game);
        ButtonHelperStats.afterGainCommsChecks(game, player, player.getCommodities() - initComm);
        ButtonHelperStats.offerBountyBrokerageAfterReplenish(game, player);
        return true;
    }

    @ButtonHandler("non_sc_refresh")
    private static boolean resolveNonTradeRefresh(Game game, Player player, ButtonInteractionEvent event) {
        int initComm = player.getCommodities();
        player.setCommodities(player.getCommodities() + player.getCommoditiesTotal());

        MessageHelper.sendMessageToCorrectChannel(player, StrategyCardFollowMessages.replenishedWithoutTrade(player));
        ButtonHelper.resolveMinisterOfCommerceCheck(game, player, event);
        ButtonHelperAgents.cabalAgentInitiation(game, player);
        BloomStrainHandler.resolveRhizomaticActive(player, game);
        ButtonHelperStats.afterGainCommsChecks(game, player, player.getCommodities() - initComm);
        ButtonHelperStats.offerBountyBrokerageAfterReplenish(game, player);
        return true;
    }

    @ButtonHandler("sc_refresh_and_wash")
    public static void refreshAndWash(Game game, Player player, ButtonInteractionEvent event) {
        if (MegagameFollowGuard.refusesPressOnOtherGroupsCard(event, game, player)) {
            return;
        }
        resolveRefreshAndWash(game, player, event);
    }

    private static boolean resolveRefreshAndWash(Game game, Player player, ButtonInteractionEvent event) {
        String messageID = event.getMessageId();
        if (player.hasAbility("military_industrial_complex")) {
            MessageHelper.sendMessageToCorrectChannel(
                    player, StrategyCardFollowMessages.washMilitaryIndustrialComplex(player));
            return false;
        }

        if (player.getSCs().contains(5) && !game.isHomebrewSCMode()) {
            MessageHelper.sendMessageToCorrectChannel(player, StrategyCardFollowMessages.washWhileHoldingTrade(player));
            return false;
        }

        if (!game.isTwilightsFallMode() && !player.getPromissoryNotes().containsKey(player.getColor() + "_ta")) {
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    player, StrategyCardFollowMessages.washWithoutTradeAgreement(player));
            return false;
        }

        StrategyCardModel scModel = null;
        for (int scNum : player.getUnfollowedSCs()) {
            StrategyCardModel model =
                    game.getStrategyCardModelByInitiative(scNum).orElse(null);
            if (model != null && model.usesAutomationForSCID("pok5trade")) {
                scModel = model;
                break;
            }
        }
        if (scModel == null) {
            scModel = MegagameGroupService.strategyCardByName(game, player, "trade");
        }
        if (scModel == null) {
            scModel = game.getStrategyCardModelByAnyId("tf5").orElse(null);
        }
        if (scModel == null) {
            MessageHelper.sendMessageToCorrectChannel(player, StrategyCardFollowMessages.tradeNotFound());
            return false;
        }
        if (!payForBrTradeFollow(game, player, event, scModel)) {
            return false;
        }
        boolean used = addUsedSCPlayer(messageID, game, player);
        if (used) {
            return false;
        }
        int commoditiesTotal = player.getCommoditiesTotal();
        int washedCommsPower = commoditiesTotal + player.getTg();
        int tg = player.getTg();
        player.setTg(tg + commoditiesTotal);
        ButtonHelperAbilities.pillageCheck(player, game);
        if (!game.isAgeOfCommerceMode()) {
            player.setCommodities(0);
        }
        int tradeInitiative = scModel.getInitiative();
        boolean firstFollow = !player.getFollowedSCs().contains(tradeInitiative);
        if (firstFollow) {
            ButtonHelperFactionSpecific.resolveVadenSCDebt(player, tradeInitiative, game, event);
        }
        player.addFollowedSC(tradeInitiative, event);
        for (Player p2 : game.getRealPlayers()) {
            if (p2.getSCs().contains(tradeInitiative) && p2.getCommodities() > 0) {
                if (!game.isTwilightsFallMode() && !p2.getPromissoryNotes().containsKey(p2.getColor() + "_ta")) {
                    continue;
                }
                int ogComms = p2.getCommodities();
                int ogTG = p2.getTg();
                if (p2.getCommodities() > washedCommsPower) {
                    p2.setTg(p2.getTg() + washedCommsPower);
                    p2.setCommodities(p2.getCommodities() - washedCommsPower);
                    ButtonHelperAbilities.pillageCheck(p2, game);
                    MessageHelper.sendMessageToCorrectChannel(
                            p2, StrategyCardFollowMessages.commoditiesWashedSome(p2, washedCommsPower, player));
                } else {
                    p2.setTg(p2.getTg() + p2.getCommodities());
                    p2.setCommodities(0);
                    ButtonHelperAbilities.pillageCheck(p2, game);
                    MessageHelper.sendMessageToCorrectChannel(
                            p2, StrategyCardFollowMessages.commoditiesWashed(p2, player));
                }
                if (p2.getPromissoryNotesInPlayArea().contains("dark_pact")
                        && !player.getPromissoryNotesOwned().contains("dark_pact")) {
                    MessageHelper.sendMessageToCorrectChannel(p2, StrategyCardFollowMessages.darkPactUndo(p2));
                    p2.setTg(ogTG);
                    p2.setCommodities(ogComms);
                }
                ButtonHelperFactionSpecific.resolveDarkPactCheck(game, player, p2, commoditiesTotal);
                ButtonHelperFactionSpecific.resolveDarkPactCheck(game, p2, player, p2.getCommoditiesTotal());
            } else {
                if (p2.getSCs().contains(tradeInitiative)) {
                    ButtonHelperFactionSpecific.resolveDarkPactCheck(game, player, p2, commoditiesTotal);
                }
            }
            if (p2.getSCs().contains(tradeInitiative)) {
                TransactionHelper.checkTransactionLegality(game, player, p2);
                LieInWaitService.check(player, p2, game);
            }
        }

        ReactionService.addReaction(
                event, game, player, reactionText(StrategyCardFollowMessages.replenishingAndWashing(), player, game));
        ButtonHelper.resolveMinisterOfCommerceCheck(game, player, event);
        ButtonHelperAgents.cabalAgentInitiation(game, player);
        BloomStrainHandler.resolveRhizomaticActive(player, game);
        ButtonHelperStats.afterGainCommsChecks(game, player, commoditiesTotal);
        if (commoditiesTotal > 0) {
            ButtonHelperStats.offerBountyBrokerageAfterTradeWash(game, player);
        }
        resolveBrTradeFollowBenefits(game, player, scModel, firstFollow);
        return true;
    }

    private static boolean payForBrTradeFollow(
            Game game, Player player, ButtonInteractionEvent event, StrategyCardModel scModel) {
        int tradeInitiative = scModel.getInitiative();
        if (!"br5trade".equals(scModel.getId()) || player.getFollowedSCs().contains(tradeInitiative)) {
            return true;
        }

        if (player.getStrategicCC() > 0) {
            ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event, "followed **Trade**");
        }

        FollowTokenSpend spend = spendFollowToken(game, player, tradeInitiative);
        ReactionService.addReaction(event, game, player, spend.text());
        return spend.outcome() != FollowTokenSpend.Outcome.NO_TOKEN;
    }

    private static void resolveBrTradeFollowBenefits(
            Game game, Player player, StrategyCardModel scModel, boolean firstFollow) {
        if (!firstFollow || !"br5trade".equals(scModel.getId())) {
            return;
        }
        Player tradeOwner = game.getPlayerFromSC(scModel.getInitiative());
        if (tradeOwner == null || tradeOwner == player) {
            return;
        }
        String tradeGoodChange = player.gainTG(2, true);
        ButtonHelperAgents.resolveArtunoCheck(player, 2);
        ButtonHelperAbilities.pillageCheck(player, game);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("scs.options.trade")
                                        .with("player", player.getRepresentation())
                                        .with("change", tradeGoodChange),
                                Lang.of(game),
                                game));

        int oldCommodities = tradeOwner.getCommodities();
        tradeOwner.gainCommodities(1);
        int commoditiesGained = tradeOwner.getCommodities() - oldCommodities;
        ButtonHelperStats.afterGainCommsChecks(game, tradeOwner, commoditiesGained);
        MessageHelper.sendMessageToChannel(
                tradeOwner.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("scs.options.comms")
                                        .with("owner", tradeOwner.getRepresentation())
                                        .with("count", commoditiesGained)
                                        .with("player", player.getRepresentationNoPing()),
                                Lang.of(game),
                                game));
    }

    @ButtonHandler("anarchy7Build_")
    public static void anarchy7Build(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.split("_")[1];
        List<Button> buttons;
        buttons =
                Helper.getPlaceUnitButtons(event, player, game, game.getTileByPosition(pos), "anarchy7Build", "place");
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                StrategyCardFollowMessages.productionPromptUnits(player),
                Lang.forCorrectChannel(player),
                game,
                buttons);
        offerProductionBiomes(game, player, game.getTileByPosition(pos));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("lumi7Build_")
    public static void lumi7Build(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.split("_")[1];
        game.setStoredValue("lumi7System", pos);
        List<Button> buttons;
        buttons = Helper.getPlaceUnitButtons(event, player, game, game.getTileByPosition(pos), "lumi7Build", "place");
        String message = Texts.getBean()
                .render(Msg.of("scs.options.produce").with("player", player.getRepresentation()), Lang.of(game), game);
        MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message, buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static List<Button> getAnarchy7Buttons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : ButtonHelper.getTilesOfUnitsWithProduction(player, game)) {
            buttons.add(Buttons.green(
                    "anarchy7Build_" + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
        }
        return buttons;
    }

    private static List<Button> getLumi7Buttons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : ButtonHelper.getTilesOfUnitsWithProduction(player, game)) {
            buttons.add(
                    Buttons.green("lumi7Build_" + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
        }
        return buttons;
    }

    private static List<Button> getAnarchy3SecondaryButtons(Game game) {
        List<Button> scButtons = new ArrayList<>();
        if (!Helper.getRemainingSCs(game).contains(1)
                || (game.getScPlayed().get(1) != null && game.getScPlayed().get(1))) {
            scButtons.add(Buttons.SPEND_AND_GAIN_COMMAND_TOKENS.withLabel(
                    Texts.getBean().render(Msg.of("scs.controls.leadership.button"), Lang.of(game), game)));
        }
        if (!Helper.getRemainingSCs(game).contains(2)
                || (game.getScPlayed().get(2) != null && game.getScPlayed().get(2))) {
            scButtons.add(Buttons.READY_A_COMPONENT.withLabel(
                    Texts.getBean().render(Msg.of("scs.controls.component.button"), Lang.of(game), game)));
            scButtons.add(Buttons.DIPLO_READY_PLANETS.withLabel(
                    Texts.getBean().render(Msg.of("scs.controls.planets.button"), Lang.of(game), game)));
        }
        if (!Helper.getRemainingSCs(game).contains(4)
                || (game.getScPlayed().get(4) != null && game.getScPlayed().get(4))) {
            scButtons.add(Buttons.gray(
                    "draw2 AC", Msg.of("scs.controls.drawTwo.button"), Lang.of(game), CardEmojis.ActionCard));
        }
        if (!Helper.getRemainingSCs(game).contains(5)
                || (game.getScPlayed().get(5) != null && game.getScPlayed().get(5))) {
            scButtons.add(Buttons.CONSTRUCTION_PLACE_1_SPACE_DOCK.withLabel(
                    Texts.getBean().render(Msg.of("scs.controls.dock.button"), Lang.of(game), game)));
            scButtons.add(Buttons.CONSTRUCTION_PLACE_1_PDS.withLabel(
                    Texts.getBean().render(Msg.of("scs.controls.pds.button"), Lang.of(game), game)));
        }
        if (!Helper.getRemainingSCs(game).contains(6)
                || (game.getScPlayed().get(6) != null && game.getScPlayed().get(6))) {
            scButtons.add(Buttons.REPLENISH_COMMODITIES.withLabel(
                    Texts.getBean().render(Msg.of("scs.controls.replenish.button"), Lang.of(game), game)));
        }
        if (!Helper.getRemainingSCs(game).contains(7)
                || (game.getScPlayed().get(7) != null && game.getScPlayed().get(7))) {
            scButtons.add(Buttons.WARFARE_BUILD_AT_HOME.withLabel(
                    Texts.getBean().render(Msg.of("scs.controls.build.button"), Lang.of(game), game)));
        }
        if (!Helper.getRemainingSCs(game).contains(8)
                || (game.getScPlayed().get(8) != null && game.getScPlayed().get(8))) {
            scButtons.add(
                    Buttons.green("resolveAnarchy8Secondary", Msg.of("scs.secondary.lift.button"), Lang.of(game)));
        }
        if (!Helper.getRemainingSCs(game).contains(9)
                || (game.getScPlayed().get(9) != null && game.getScPlayed().get(9))) {
            scButtons.add(Buttons.GET_A_TECH.withLabel(
                    Texts.getBean().render(Msg.of("scs.technology.getTechnology.button"), Lang.of(game), game)));
        }
        if (!Helper.getRemainingSCs(game).contains(11)
                || (game.getScPlayed().get(11) != null && game.getScPlayed().get(11))) {
            scButtons.add(Buttons.NON_SC_DRAW_SECRET_OBJECTIVE.withLabel(
                    Texts.getBean().render(Msg.of("scs.controls.drawSecret.button"), Lang.of(game), game)));
        }
        scButtons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));

        return scButtons;
    }

    @ButtonHandler("anarchy2ReadyAgent_")
    public static void resolveTCSExhaust(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("absol_jr", "absoljr");
        String agent = buttonID.split("_")[1];
        String faction = buttonID.split("_")[2];
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        if (p2 == null) return;
        Leader playerLeader = p2.getLeader(agent).orElse(null);
        if (playerLeader == null) {
            if (agent.contains("titanprototype")) {
                p2.removeExhaustedRelic("titanprototype");
                notifyPreparation(game, player, p2, agent, event);
            }
            if (agent.contains("absol")) {
                p2.removeExhaustedRelic("absol_jr");
                notifyPreparation(game, player, p2, agent, event);
            }
            return;
        }
        RefreshLeaderService.refreshLeader(p2, playerLeader, game);

        notifyPreparation(game, player, p2, agent, event);
    }

    private static void notifyPreparation(
            Game game, Player player, Player owner, String agent, ButtonInteractionEvent event) {
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("scs.options.prepared")
                                        .with("player", player.getFactionEmoji())
                                        .with("agent", agent)
                                        .with("owner", owner.getColor()),
                                Lang.of(game),
                                game));
        if (owner != player) {
            MessageHelper.sendMessageToChannel(
                    owner.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("scs.options.owner")
                                            .with("owner", owner.getRepresentationUnfogged())
                                            .with("player", player.getColor())
                                            .with("agent", agent),
                                    Lang.of(game),
                                    game));
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static List<Button> getAnarchy2ReadyComponentButtons(Game game, Player player) {

        List<Button> buttons = new ArrayList<>(ButtonHelper.getAllTechsToReady(player));
        for (Player p2 : game.getRealPlayers()) {
            for (String leader : p2.getLeaderIDs()) {
                if (!p2.hasUnexhaustedLeader(leader)) {
                    LeaderModel leaderM = Mapper.getLeader(leader);
                    buttons.add(Buttons.green(
                            "anarchy2ReadyAgent_" + leader + "_" + p2.getFaction(),
                            Msg.of("scs.options.ready.button").with("name", leaderM.getName()),
                            Lang.of(game)));
                }
            }
        }
        for (String relic : player.getExhaustedRelics()) {
            String relicName = relic;
            if (Mapper.getRelic(relic) != null) {
                relicName = Mapper.getRelic(relic).getName();
            }
            buttons.add(Buttons.green(
                    "anarchy2ReadyRelic_" + relic,
                    Msg.of("scs.options.ready.button").with("name", relicName),
                    Lang.of(game)));
        }

        return buttons;
    }

    @ButtonHandler("anarchy2secondary")
    public static void secondaryOfAnarchy2(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = getAnarchy2ReadyComponentButtons(game, player);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("scs.options.ready").with("player", player.getRepresentation(true, true)),
                                Lang.of(game),
                                game),
                buttons);
    }

    private static List<Button> getAnarchy1PrimaryButtons(Game game) {
        List<Button> scButtons = new ArrayList<>();
        Button followButton = Buttons.green("sc_follow_12", Msg.of("scs.follow.spendToken.button"), Lang.of(game));
        scButtons.add(followButton);
        if (Helper.getRemainingSCs(game).contains(2)
                && (game.getScPlayed().get(2) == null || !game.getScPlayed().get(2))) {
            scButtons.add(Buttons.READY_A_COMPONENT.withLabel(
                    Texts.getBean().render(Msg.of("scs.controls.component.button"), Lang.of(game), game)));
            scButtons.add(Buttons.DIPLO_READY_PLANETS.withLabel(
                    Texts.getBean().render(Msg.of("scs.controls.planets.button"), Lang.of(game), game)));
        }
        if (Helper.getRemainingSCs(game).contains(3)
                && (game.getScPlayed().get(3) == null || !game.getScPlayed().get(3))) {
            scButtons.add(Buttons.gray("anarchy3secondary", Msg.of("scs.actions.unchosen.button"), Lang.of(game)));
        }
        if (Helper.getRemainingSCs(game).contains(4)
                && (game.getScPlayed().get(4) == null || !game.getScPlayed().get(4))) {
            scButtons.add(Buttons.gray(
                    "draw2 AC", Msg.of("scs.controls.drawTwo.button"), Lang.of(game), CardEmojis.ActionCard));
        }
        if (Helper.getRemainingSCs(game).contains(5)
                && (game.getScPlayed().get(5) == null || !game.getScPlayed().get(5))) {
            scButtons.add(Buttons.CONSTRUCTION_PLACE_1_SPACE_DOCK.withLabel(
                    Texts.getBean().render(Msg.of("scs.controls.dock.button"), Lang.of(game), game)));
            scButtons.add(Buttons.CONSTRUCTION_PLACE_1_PDS.withLabel(
                    Texts.getBean().render(Msg.of("scs.controls.pds.button"), Lang.of(game), game)));
        }
        if (Helper.getRemainingSCs(game).contains(6)
                && (game.getScPlayed().get(6) == null || !game.getScPlayed().get(6))) {
            scButtons.add(Buttons.REPLENISH_COMMODITIES.withLabel(
                    Texts.getBean().render(Msg.of("scs.controls.replenish.button"), Lang.of(game), game)));
        }
        if (Helper.getRemainingSCs(game).contains(7)
                && (game.getScPlayed().get(7) == null || !game.getScPlayed().get(7))) {
            scButtons.add(Buttons.WARFARE_BUILD_AT_HOME.withLabel(
                    Texts.getBean().render(Msg.of("scs.controls.build.button"), Lang.of(game), game)));
        }
        if (Helper.getRemainingSCs(game).contains(8)
                && (game.getScPlayed().get(8) == null || !game.getScPlayed().get(8))) {
            scButtons.add(
                    Buttons.green("resolveAnarchy8Secondary", Msg.of("scs.secondary.lift.button"), Lang.of(game)));
        }
        if (Helper.getRemainingSCs(game).contains(9)
                && (game.getScPlayed().get(9) == null || !game.getScPlayed().get(9))) {
            scButtons.add(Buttons.GET_A_TECH.withLabel(
                    Texts.getBean().render(Msg.of("scs.technology.getTechnology.button"), Lang.of(game), game)));
        }
        if (Helper.getRemainingSCs(game).contains(11)
                && (game.getScPlayed().get(11) == null || !game.getScPlayed().get(11))) {
            scButtons.add(Buttons.NON_SC_DRAW_SECRET_OBJECTIVE.withLabel(
                    Texts.getBean().render(Msg.of("scs.controls.drawSecret.button"), Lang.of(game), game)));
        }
        scButtons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));

        return scButtons;
    }

    @ButtonHandler("reverseSpeakerOrder")
    public static void reverseSpeakerOrder(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        Helper.reverseSpeakerOrder(game);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("scs.options.reverse").with("player", player.getFactionEmoji()),
                                Lang.of(game),
                                game));
    }

    @ButtonHandler("primaryOfAnarchy1")
    public static void primaryOfAnarchy1(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = getAnarchy1PrimaryButtons(game);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("scs.options.spend").with("player", player.getRepresentation(true, true)),
                                Lang.of(game),
                                game),
                buttons);
    }

    @ButtonHandler("anarchy3secondary")
    public static void anarchy3secondary(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = getAnarchy3SecondaryButtons(game);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("scs.options.secondary").with("player", player.getRepresentation(true, true)),
                                Lang.of(game),
                                game),
                buttons);
    }

    @ButtonHandler("primaryOfAnarchy7")
    public static void primaryOfAnarchy7(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = getAnarchy7Buttons(game, player);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("scs.options.build").with("player", player.getRepresentation(true, true)),
                                Lang.of(game),
                                game),
                buttons);
    }

    @ButtonHandler("resolveManifest")
    public static void resolveManifest(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = getAnarchy7Buttons(game, player);
        game.setStoredValue("manifestDiscount", player.getFaction());
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("scs.options.build").with("player", player.getRepresentation(true, true)),
                                Lang.of(game),
                                game),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("primaryOfLumi7")
    public static void primaryOfLumi7(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = getLumi7Buttons(game, player);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("scs.options.build").with("player", player.getRepresentation(true, true)),
                                Lang.of(game),
                                game),
                buttons);
    }

    @ButtonHandler("resolveAnarchy8Secondary")
    public static void resolveUnexpectedAction(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = ButtonHelper.getButtonsToRemoveYourCC(player, game, event, "unexpected");
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("scs.options.remove").with("player", player.getRepresentation()),
                                Lang.of(game),
                                game),
                buttons);
    }

    @ButtonHandler("warfareBuild")
    public static void warfareBuild(Game game, Player player, ButtonInteractionEvent event) {
        if (MegagameFollowGuard.refusesPressOnOtherGroupsCard(event, game, player)) {
            return;
        }
        String messageID = event.getMessageId();
        List<Button> buttons;
        boolean used = addUsedSCPlayer(messageID, game, player);
        StrategyCardModel scModel = null;
        for (int scNum : player.getUnfollowedSCs()) {
            if (game.getStrategyCardModelByInitiative(scNum).get().usesAutomationForSCID("pok6warfare")) {
                scModel = game.getStrategyCardModelByInitiative(scNum).get();
            }
        }
        if (scModel == null) {
            scModel = MegagameGroupService.strategyCardByName(game, player, "warfare");
        }
        if (scModel == null) {
            scModel = game.getStrategyCardModelByAnyId("tf6").orElse(null);
        }
        if (!used
                && scModel != null
                && scModel.usesAutomationForSCID("pok6warfare")
                && !player.getFollowedSCs().contains(scModel.getInitiative())
                && game.getPlayedSCs().contains(scModel.getInitiative())) {
            int scNum = scModel.getInitiative();
            player.addFollowedSC(scNum, event);
            ButtonHelperFactionSpecific.resolveVadenSCDebt(player, scNum, game, event);
            if (player.getStrategicCC() > 0) {
                ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event, "followed **Warfare**");
            }
            String message = deductCC(game, player, scNum);
            ReactionService.addReaction(event, game, player, message);
        }
        Tile tile = player.getHomeSystemTile();
        boolean singleDock = !game.isTwilightsFallMode() && !game.isThundersEdge();
        buttons = Helper.getPlaceUnitButtons(event, player, game, tile, "warfare", "place");
        int val = Helper.getProductionValue(player, game, tile, singleDock);
        SupportedLanguage lang = Lang.of(player);
        String message = productionPrompt(
                StrategyCardFollowMessages.productionPrompt(
                        player, ButtonHelper.getListOfStuffAvailableToSpend(player, game, tile, true)),
                player,
                game,
                val,
                false,
                lang);

        MessageHelper.sendSpendSummaryToChannel(player.getCardsInfoThread(), message);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), StrategyCardFollowMessages.produceUnits(), lang, game, buttons);
    }

    @ButtonHandler("construction_")
    public static void construction(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        if (MegagameFollowGuard.refusesPressOnOtherGroupsCard(event, game, player)) {
            return;
        }
        String messageID = event.getMessageId();
        boolean used = addUsedSCPlayer(messageID, game, player);
        StrategyCardModel scModel = null;
        for (int scNum : player.getUnfollowedSCs()) {
            if (game.getStrategyCardModelByInitiative(scNum).get().usesAutomationForSCID("pok4construction")
                    || game.getStrategyCardModelByInitiative(scNum).get().usesAutomationForSCID("te4construction")
                    || game.getStrategyCardModelByInitiative(scNum)
                                    .get()
                                    .usesAutomationForSCID("monuments4construction")
                            && game.isMonumentsMode()
                    || game.getStrategyCardModelByInitiative(scNum).get().usesAutomationForSCID("monumentstf4")
                            && game.isMonumentsMode()) {
                scModel = game.getStrategyCardModelByInitiative(scNum).get();
            }
        }
        if (scModel == null) {
            scModel = game.getPlayedSCs().stream()
                    .map(game::getStrategyCardModelByInitiative)
                    .flatMap(java.util.Optional::stream)
                    .filter(model -> model.usesAutomationForSCID("pok4construction")
                            || model.usesAutomationForSCID("te4construction")
                            || (game.isMonumentsMode()
                                    && (model.usesAutomationForSCID("monuments4construction")
                                            || model.usesAutomationForSCID("monumentstf4"))))
                    .findFirst()
                    .orElse(null);
        }
        if (scModel == null) {
            scModel = MegagameGroupService.strategyCardByName(game, player, "construction");
        }
        if (scModel == null) {
            scModel = game.getStrategyCardModelByAnyId("tf4", "monumentstf4").orElse(null);
        }
        int scNum = scModel.getInitiative();
        boolean automationExists = scModel.usesAutomationForSCID("pok4construction")
                || scModel.usesAutomationForSCID("te4construction")
                || (game.isMonumentsMode()
                        && (scModel.usesAutomationForSCID("monuments4construction")
                                || scModel.usesAutomationForSCID("monumentstf4")));
        if (!used
                && !player.getFollowedSCs().contains(scNum)
                && automationExists
                && game.getPlayedSCs().contains(scNum)) {
            player.addFollowedSC(scNum, event);
            ButtonHelperFactionSpecific.resolveVadenSCDebt(player, scNum, game, event);
            if (player.getStrategicCC() > 0) {
                ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event, "followed **Construction**");
            }
            String message = deductCC(game, player, scNum);
            ReactionService.addReaction(event, game, player, message);
        }
        ReactionService.addReaction(event, game, player);
        String unit = buttonID.replace("construction_", "");
        if ("facility".equalsIgnoreCase(unit)) {
            String message = Texts.getBean()
                    .render(
                            Msg.of("scs.options.facility").with("player", player.getRepresentationUnfogged()),
                            Lang.of(game),
                            game);
            if (!player.getSCs().contains(4)
                    && !"te4construction".equals(scModel.getBotSCAutomationID())
                    && (!game.isMonumentsMode()
                            || (!"monuments4construction".equals(scModel.getBotSCAutomationID())
                                    && !"monumentstf4".equals(scModel.getBotSCAutomationID())))) {
                message += Texts.getBean().render(Msg.of("scs.options.token"), Lang.of(game), game) + " ";
            }
            List<Button> buttons = getPossibleFacilities(game, player);
            MessageHelper.sendMessageToEventChannelWithEphemeralButtons(event, message, buttons);
        } else {
            if ("agesmonument".equalsIgnoreCase(unit)) {
                if (player.getTg() < 5) {
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("scs.options.cost")
                                                    .with("player", player.getRepresentationUnfogged()),
                                            Lang.of(game),
                                            game));
                    return;
                }
                if (ButtonHelper.getNumberOfUnitsOnTheBoard(
                                game, game.getPlayerFromColorOrFaction("neutral"), "sd", true)
                        > 2) {
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("scs.options.full")
                                                    .with("player", player.getRepresentationUnfogged()),
                                            Lang.of(game),
                                            game));
                    return;
                }
                String message = Texts.getBean()
                        .render(
                                Msg.of("scs.options.monument").with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game);
                if (!player.getSCs().contains(4)
                        && !"te4construction".equals(scModel.getBotSCAutomationID())
                        && (!game.isMonumentsMode()
                                || (!"monuments4construction".equals(scModel.getBotSCAutomationID())
                                        && !"monumentstf4".equals(scModel.getBotSCAutomationID())))) {
                    message += "\n"
                            + Texts.getBean()
                                    .render(Msg.of("scs.construction.placesCommandToken"), Lang.of(game), game);
                }
                List<Button> buttons = new ArrayList<>();
                for (String planet : player.getPlanetsAllianceMode()) {
                    if (game.getUnitHolderFromPlanet(planet) != null
                            && !game.getUnitHolderFromPlanet(planet).isHomePlanet(game)
                            && !game.getUnitHolderFromPlanet(planet).isSpaceStation()) {
                        buttons.add(Buttons.green(
                                "placeAgesMonument_" + planet, Helper.getPlanetRepresentation(planet, game)));
                    }
                }
                MessageHelper.sendMessageToEventChannelWithEphemeralButtons(event, message, buttons);
            } else {
                if (game.isMonumentsMode() && "monument".equalsIgnoreCase(unit) && player.hasUnit("sarcosa_monument")) {
                    List<Button> buttons = MonumentsBRButtonHandler.getSarcosaMonumentPlacementButtons(game, player);
                    if (buttons.isEmpty()) {
                        MessageHelper.sendEphemeralMessageToEventChannel(
                                event, Texts.getBean().render(Msg.of("scs.options.noRaider"), Lang.of(game), game));
                        return;
                    }
                    MessageHelper.sendMessageToEventChannelWithEphemeralButtons(
                            event,
                            Texts.getBean()
                                    .render(
                                            Msg.of("scs.options.raider")
                                                    .with("player", player.getRepresentationNoPing()),
                                            Lang.of(game),
                                            game),
                            buttons);
                    return;
                }
                if (game.isMonumentsMode()
                        && "monument".equalsIgnoreCase(unit)
                        && (player.hasUnit("dream_monument")
                                || MonumentsService.isMonumentOnBoard(game, player, "dream_monument"))) {
                    List<Button> buttons = BeansMonumentHandler.getDreamMonumentPlacementButtons(game, player);
                    if (buttons.isEmpty()) {
                        MessageHelper.sendEphemeralMessageToEventChannel(
                                event, Texts.getBean().render(Msg.of("scs.options.noPlateau"), Lang.of(game), game));
                        return;
                    }
                    String message = Texts.getBean()
                            .render(
                                    Msg.of("scs.options.space")
                                            .with("player", player.getRepresentationNoPing())
                                            .with("name", "Plateau of Leng"),
                                    Lang.of(game),
                                    game);
                    MessageHelper.sendMessageToEventChannelWithEphemeralButtons(
                            event,
                            message,
                            NewStuffHelper.buttonPagination(
                                    buttons, player.factionButtonChecker() + "placeDreamMonument_", 0));
                    return;
                }
                if (game.isMonumentsMode()
                        && "monument".equalsIgnoreCase(unit)
                        && (player.hasUnit("deep_monument")
                                || MonumentsService.isMonumentOnBoard(game, player, "deep_monument"))) {
                    List<Button> buttons = BeansMonumentHandler.getDeepMonumentPlacementButtons(game, player);
                    if (buttons.isEmpty()) {
                        MessageHelper.sendEphemeralMessageToEventChannel(
                                event, Texts.getBean().render(Msg.of("scs.options.noAnchor"), Lang.of(game), game));
                        return;
                    }
                    String message = Texts.getBean()
                            .render(
                                    Msg.of("scs.options.space")
                                            .with("player", player.getRepresentationNoPing())
                                            .with("name", "Ether Anchor"),
                                    Lang.of(game),
                                    game);
                    MessageHelper.sendMessageToEventChannelWithEphemeralButtons(
                            event,
                            message,
                            NewStuffHelper.buttonPagination(
                                    buttons, player.factionButtonChecker() + "placeDeepMonument_", 0));
                    return;
                }
                if (game.isMonumentsMode()
                        && "monument".equalsIgnoreCase(unit)
                        && (player.hasUnit("bastion_monument")
                                || MonumentsService.isMonumentOnBoard(game, player, "bastion_monument"))) {
                    List<Button> buttons = MonumentsTEButtonHandler.getSDCPlacementButtons(game, player);
                    if (buttons.isEmpty()) {
                        MessageHelper.sendEphemeralMessageToEventChannel(
                                event, Texts.getBean().render(Msg.of("scs.options.noCenter"), Lang.of(game), game));
                        return;
                    }
                    String message = Texts.getBean()
                            .render(
                                    Msg.of("scs.options.space")
                                            .with("player", player.getRepresentationNoPing())
                                            .with("name", "Seraph Data Center"),
                                    Lang.of(game),
                                    game);
                    MessageHelper.sendMessageToEventChannelWithEphemeralButtons(
                            event,
                            message,
                            NewStuffHelper.buttonPagination(
                                    buttons, player.factionButtonChecker() + "placeSeraphDataCenter_", 0));
                    return;
                }
                if (game.isMonumentsMode()
                        && "monument".equalsIgnoreCase(unit)
                        && player.hasUnit("empyrean_monument")) {
                    List<Button> buttons = MonumentsPoKButtonHandler.getPanopticonPlacementButtons(game, player);
                    if (buttons.isEmpty()) {
                        MessageHelper.sendEphemeralMessageToEventChannel(
                                event, Texts.getBean().render(Msg.of("scs.options.noPanopticon"), Lang.of(game), game));
                        return;
                    }
                    String message = Texts.getBean()
                            .render(
                                    Msg.of("scs.options.panopticon").with("player", player.getRepresentationNoPing()),
                                    Lang.of(game),
                                    game);
                    MessageHelper.sendMessageToEventChannelWithEphemeralButtons(
                            event,
                            message,
                            NewStuffHelper.buttonPagination(
                                    buttons, player.factionButtonChecker() + "placePanopticon_", 0));
                    return;
                }
                if (game.isMonumentsMode()
                        && "monument".equalsIgnoreCase(unit)
                        && player.hasUnit("purpletf_monument")) {
                    List<Button> buttons =
                            TwilightsFallMonumentsButtonHandler.getPurpleTfMonumentPlacementButtons(game, player);
                    if (buttons.isEmpty()) {
                        MessageHelper.sendEphemeralMessageToEventChannel(
                                event, Texts.getBean().render(Msg.of("scs.options.noCortex"), Lang.of(game), game));
                        return;
                    }
                    MessageHelper.sendMessageToEventChannelWithEphemeralButtons(
                            event,
                            Texts.getBean()
                                    .render(
                                            Msg.of("scs.options.cortex")
                                                    .with("player", player.getRepresentationUnfogged()),
                                            Lang.of(game),
                                            game),
                            buttons);
                    return;
                }
                UnitKey unitKey = Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColorID());
                if ("monument".equalsIgnoreCase(unit) && player.getUnitByBaseType("monument") == null) {
                    MessageHelper.sendEphemeralMessageToEventChannel(
                            event, Texts.getBean().render(Msg.of("scs.options.noMonument"), Lang.of(game), game));
                    return;
                }
                if (unitKey == null) {
                    MessageHelper.sendEphemeralMessageToEventChannel(
                            event, StrategyCardFollowMessages.unknownUnit(), game);
                    return;
                }
                SupportedLanguage lang = Lang.of(event, game);
                String message = StrategyCardFollowMessages.render(
                        StrategyCardFollowMessages.constructionChoosePlanet(player, unitKey.unitName()), lang, game);
                if (!player.getSCs().contains(4)
                        && !"te4construction".equals(scModel.getBotSCAutomationID())
                        && (!game.isMonumentsMode()
                                || (!"monuments4construction".equals(scModel.getBotSCAutomationID())
                                        && !"monumentstf4".equals(scModel.getBotSCAutomationID())))) {
                    message += "\n"
                            + StrategyCardFollowMessages.render(
                                    StrategyCardFollowMessages.placesCommandToken(), lang, game);
                }
                List<Button> buttons = ConstructionPlacementIds.forConstructionPrompt(
                        Helper.getPlanetPlaceUnitButtons(player, game, unit, "place"));
                if (buttons.isEmpty()) {
                    MessageHelper.sendEphemeralMessageToEventChannel(
                            event, StrategyCardFollowMessages.noEligiblePlanet(), game);
                    return;
                }
                MessageHelper.sendMessageToEventChannelWithEphemeralButtons(event, message, buttons);
            }
        }
    }

    @ButtonHandler("placeAgesMonument_")
    public static void placeAgesMonument(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String planet = buttonID.split("_")[1];
        AddUnitService.addUnits(event, game.getTileFromPlanet(planet), game, game.getNeutralColor(), "1 sd " + planet);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("scs.options.placed")
                                        .with("player", player.getRepresentation(true, false))
                                        .with("planet", Helper.getPlanetRepresentation(planet, game)),
                                Lang.of(game),
                                game));
        player.setTg(player.getTg() - 5);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static List<String> findUsedFacilities(Game game, Player player) {
        List<String> facilities = new ArrayList<>();
        for (String planet : player.getPlanets()) {
            Planet uH = game.getUnitHolderFromPlanet(planet);
            if (uH != null) {
                for (String token : uH.getTokenList()) {
                    if (token.contains("facility")) {
                        facilities.add(token.replace(".png", "").replace("attachment_", ""));
                    }
                }
            }
        }
        return facilities;
    }

    @ButtonHandler("startFacilityPlacement_")
    public static void startFacilityPlacement(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        ButtonHelper.deleteMessage(event);
        String facility = buttonID.split("_")[1];
        List<String> planets = findUsablePlanetsForFacility(game, player, facility);
        List<Button> buttons = new ArrayList<>();
        for (String planet : planets) {
            buttons.add(Buttons.green(
                    "addFacility_" + planet + "_" + facility, Helper.getPlanetRepresentation(planet, game)));
        }
        String message = Texts.getBean()
                .render(
                        Msg.of("scs.options.planet").with("player", player.getRepresentationUnfogged()),
                        Lang.of(game),
                        game);
        MessageHelper.sendMessageToEventChannelWithEphemeralButtons(event, message, buttons);
    }

    private static List<Button> getPossibleFacilities(Game game, Player player) {
        List<Button> facilities = new ArrayList<>();
        List<String> usedFacilities = findUsedFacilities(game, player);
        String facilityID = "facilitycorefactory";
        if (!usedFacilities.contains(facilityID)) {
            facilities.add(Buttons.green("startFacilityPlacement_" + facilityID, "Core Factory"));
        }
        facilityID = "facilitytransitnode";
        if (!usedFacilities.contains(facilityID)) {
            facilities.add(Buttons.green("startFacilityPlacement_" + facilityID, "Transit Node"));
        }
        facilityID = "facilityresearchlab";
        if (!usedFacilities.contains(facilityID)) {
            facilities.add(Buttons.green("startFacilityPlacement_" + facilityID, "Research Lab"));
        }
        facilityID = "facilitynavalbase";
        if (!usedFacilities.contains(facilityID)) {
            facilities.add(Buttons.green("startFacilityPlacement_" + facilityID, "Naval Base"));
        }
        facilityID = "facilitylogisticshub";
        if (!usedFacilities.contains(facilityID)) {
            facilities.add(Buttons.green("startFacilityPlacement_" + facilityID, "Logistics Hub"));
        }
        facilityID = "facilityembassy";
        boolean hasEmbassy = false;
        for (String fac : usedFacilities) {
            if (fac.contains("facilityembassy")) {
                hasEmbassy = true;
                break;
            }
        }
        if (!hasEmbassy) {
            facilities.add(Buttons.green("startFacilityPlacement_" + facilityID, "Embassy"));
        }
        int colonies = 0;
        facilityID = "facilitycolony";
        for (String fac : usedFacilities) {
            if (fac.contains(facilityID)) {
                colonies++;
            }
        }
        if (colonies < 2) {
            facilities.add(Buttons.green("startFacilityPlacement_" + facilityID, "Colony"));
        }
        colonies = 0;
        facilityID = "facilityrefinery";
        for (String fac : usedFacilities) {
            if (fac.contains(facilityID)) {
                colonies++;
            }
        }
        if (colonies < 2) {
            facilities.add(Buttons.green("startFacilityPlacement_" + facilityID, "Refinery"));
        }
        return facilities;
    }

    private static List<String> findUsablePlanetsForFacility(Game game, Player player, String facility) {
        List<String> planets = new ArrayList<>();
        for (String planet : player.getPlanetsAllianceMode()) {
            Planet uH = game.getUnitHolderFromPlanet(planet);
            if (uH != null) {
                if (uH.getPlanetTypes().contains("industrial") && !facility.contains("research")) {
                    planets.add(planet);
                } else if (uH.getPlanetTypes().contains("cultural")
                        && !facility.contains("research")
                        && !facility.contains("corefactory")) {
                    planets.add(planet);
                } else if (uH.getPlanetTypes().contains("hazardous")
                        && !facility.contains("research")
                        && !facility.contains("embassy")
                        && !facility.contains("naval")) {
                    planets.add(planet);
                } else if ("mr".equalsIgnoreCase(planet)
                        && !facility.contains("research")
                        && !facility.contains("logistics")) {
                    planets.add(planet);
                } else if (!uH.getTechSpecialities().isEmpty() && facility.contains("research")) {
                    planets.add(planet);
                } else if (uH.isLegendary()
                        && !facility.contains("research")
                        && !facility.contains("embassy")
                        && !facility.contains("core")
                        && !facility.contains("logistics")) {
                    planets.add(planet);
                }
            }
        }
        return planets;
    }

    // TODO: counts with the placing player's vision rules (e.g. Creuss links alpha/beta); should it be board adjacency?
    public static int getNearbyEmbassyCount(Game game, Tile tile, Player player) {
        int embassy = 0;
        for (String pos : Adjacency.of(game, player).forVision().withSelf().from(tile.getPosition())) {
            Tile tile2 = game.getTileByPosition(pos);
            for (UnitHolder uH : tile2.getPlanetUnitHolders()) {
                for (String token : uH.getTokenList()) {
                    if (token.contains("facilityembassy")) {
                        embassy++;
                    }
                }
            }
        }
        return embassy;
    }

    public static void updateEmbassies(Game game, Player player, Tile tile) {
        // TODO: every nearby embassy gets this tile's count; should each count around its own tile?
        int count = getNearbyEmbassyCount(game, tile, player);
        for (String pos : Adjacency.of(game, player).forVision().withSelf().from(tile.getPosition())) {
            Tile tile2 = game.getTileByPosition(pos);
            for (UnitHolder uH : tile2.getPlanetUnitHolders()) {
                Set<String> tokens = new HashSet<>(uH.getTokenList());
                for (String token : tokens) {
                    if (token.contains("facilityembassy")) {
                        uH.removeToken(token);
                        uH.addToken("attachment_facilityembassy" + count + ".png");
                    }
                }
            }
        }
    }

    @ButtonHandler("addFacility_")
    public static void addFacility(Game game, Player player, String buttonID, GenericInteractionCreateEvent event) {
        String planet = buttonID.split("_")[1];
        String facility = buttonID.split("_")[2];
        Planet plan = game.getUnitHolderFromPlanet(planet);
        String facilityName = facility.replace("facility", "");
        if (plan != null) {
            if (!facility.contains("embassy")) {
                plan.addToken("attachment_" + facility + ".png");
            } else {
                int embassy = getNearbyEmbassyCount(game, game.getTileFromPlanet(planet), player);
                plan.addToken("attachment_" + facility + (embassy + 1) + ".png");
                updateEmbassies(game, player, game.getTileFromPlanet(planet));
            }
        }
        String message = plan == null
                ? Texts.getBean()
                        .render(
                                Msg.of("scs.options.added")
                                        .with("player", player.getRepresentation())
                                        .with("facility", facilityName),
                                Lang.of(game),
                                game)
                : Texts.getBean()
                        .render(
                                Msg.of("scs.options.addedTo")
                                        .with("player", player.getRepresentation())
                                        .with("facility", facilityName)
                                        .with("planet", Helper.getPlanetRepresentation(planet, game)),
                                Lang.of(game),
                                game);
        if (plan != null && facility.contains("logistics")) {
            message += " " + Texts.getBean().render(Msg.of("scs.options.logistics"), Lang.of(game), game);
        }

        if (event instanceof ButtonInteractionEvent bEvent) {
            bEvent.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            if (!buttonID.contains("_dont")) {
                ButtonHelper.sendMessageToRightStratThread(player, game, message, "construction");
            } else {
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
            }
            if (!player.getSCs().contains(4) && !buttonID.contains("_dont")) {
                CommandCounterButtonHandler.reinforcementsCCPlacement(
                        event, game, player, "reinforcements_cc_placement_" + planet);
            }
        } else {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        }
    }

    @ButtonHandler("anarchy10PeekStart")
    public static void anarchy10PeekStart(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = peekButtons(game);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Texts.getBean()
                        .render(
                                Msg.of("scs.options.peek").with("player", player.getRepresentation()),
                                Lang.of(game),
                                game),
                buttons);
    }

    static List<Button> peekButtons(Game game) {
        List<Button> buttons = new ArrayList<>();
        for (int x = 0; x < game.getPublicObjectives1Peekable().size(); x++) {
            buttons.add(Buttons.green(
                    "anarchy10PeekAt_" + game.getPublicObjectives1Peekable().get(x),
                    Msg.of("scs.options.position.button").with("stage", 1).with("position", x + 1),
                    Lang.of(game)));
        }
        for (int x = 0; x < game.getPublicObjectives2Peekable().size(); x++) {
            buttons.add(Buttons.blue(
                    "anarchy10PeekAt_" + game.getPublicObjectives2Peekable().get(x),
                    Msg.of("scs.options.position.button").with("stage", 2).with("position", x + 1),
                    Lang.of(game)));
        }
        return buttons;
    }

    @ButtonHandler("anarchy10PeekAt")
    public static void anarchy10PeekAt(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        String objID = buttonID.replace("anarchy10PeekAt_", "");
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("scs.options.peeked").with("player", player.getFactionEmoji()),
                                Lang.of(game),
                                game));
        PublicObjectiveModel po = Mapper.getPublicObjective(objID);
        player.getCardsInfoThread()
                .sendMessageEmbeds(po.getRepresentationEmbed())
                .queue(m -> m.pin().queue(Consumers.nop(), BotLogger::catchRestError));
        buttons.add(Buttons.green("cutTape_" + objID, Msg.of("scs.options.reveal.button"), Lang.of(game)));
        buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Texts.getBean()
                        .render(
                                Msg.of("scs.options.decision").with("player", player.getRepresentation()),
                                Lang.of(game),
                                game),
                buttons);
    }

    @ButtonHandler("leadershipGenerateCCButtons")
    public static void leadershipButtons(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (MegagameFollowGuard.refusesPressOnOtherGroupsCard(event, game, player)) {
            return;
        }
        StrategyCardModel scModel = null;
        for (int scNum : player.getUnfollowedSCs()) {
            if (game.getStrategyCardModelByInitiative(scNum).get().usesAutomationForSCID("pok1leadership")) {
                scModel = game.getStrategyCardModelByInitiative(scNum).get();
            }
        }
        boolean unfinished = false;
        if (!game.getStoredValue("ledSpend" + player.getFaction()).isEmpty()
                && !player.getSpentThingsThisWindow().isEmpty()) {
            unfinished = true;
            game.setStoredValue("resetSpend", "yes");
        }
        if (scModel == null) {
            scModel = MegagameGroupService.strategyCardByName(game, player, "leadership");
        }
        if (scModel == null) {
            scModel = game.getStrategyCardModelByInitiative(1).get();
        }
        int leadershipInitiative = scModel.getInitiative();

        if (!player.getFollowedSCs().contains(leadershipInitiative)) {
            ButtonHelperFactionSpecific.resolveVadenSCDebt(player, leadershipInitiative, game, event);
        }
        player.addFollowedSC(leadershipInitiative, event);
        SupportedLanguage lang = Lang.of(player);
        String message = StrategyCardFollowMessages.render(
                StrategyCardFollowMessages.choosePlanetsToExhaust(player), lang, game);
        List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "inf");
        if (unfinished) {
            message = Helper.buildSpentThingsMessage(player, game, "inf");
        } else {
            game.setStoredValue("ledSpend" + player.getFaction(), "Yes");
        }
        Button doneExhausting = DoneButtonKind.EXHAUSTING.red("leadership");
        buttons.add(doneExhausting);
        if (player.hasPlayablePromissoryInHand("thpnardentia")) {
            buttons.add(ArdentiaPromissoryHandler.getUsurpersLeaseButton(player));
        }
        int ccCount = Helper.getCCCount(game, player.getColor());
        int limit = player.getCommandTokenLimit();
        MessageChannel leadershipChannel = game.isFowMode() ? player.getPrivateChannel() : player.getCardsInfoThread();
        MessageHelper.sendMessageToChannel(
                leadershipChannel,
                StrategyCardFollowMessages.reinforcements(limit - ccCount, player.getTg()),
                lang,
                game);
        MessageHelper.sendMessageToChannelWithButtons(leadershipChannel, message, buttons);
        // MessageHelper.sendMessageToEventChannelWithEphemeralButtons(event, message, buttons);
        ReactionService.addReaction(event, game, player);
        game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
        ThirtyKRelicHooks.onLeadershipGain(game, player);
        List<Button> buttons2 = StrategyCardFollowMessages.gainCommandTokenButtons(player.factionButtonChecker(), lang);
        buttons2.add(DoneButtonKind.GAINING_CC.red(player.factionButtonChecker(), "leadership"));
        buttons2.add(StrategyCardFollowMessages.resetCommandTokens(player, lang));
        // MessageHelper.sendMessageToEventChannelWithEphemeralButtons(event, message, buttons2);
        MessageHelper.sendMessageToChannelWithButtons(
                leadershipChannel,
                StrategyCardFollowMessages.currentCommandTokens(player),
                lang,
                game,
                List.copyOf(buttons2));
    }

    public static boolean addUsedSCPlayer(String messageID, Game game, Player player) {
        String players = game.getStoredValue(messageID + "SCReacts");
        boolean contains = players.contains(player.getFaction());
        game.setStoredValue(messageID + "SCReacts", players + "_" + player.getFaction());
        return contains;
    }

    static OptionalInt followedScNumber(String buttonID, String label) {
        OptionalInt fromId = parseScNumber(StringUtils.substringAfterLast(buttonID, "_"));
        return fromId.isPresent() ? fromId : legacyScNumberFromLabel(label);
    }

    private static OptionalInt legacyScNumberFromLabel(String label) {
        if (label == null) return OptionalInt.empty();
        return parseScNumber(StringUtils.right(label, 2).replace("#", ""));
    }

    private static OptionalInt parseScNumber(String text) {
        try {
            return OptionalInt.of(Integer.parseInt(text));
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }
    }

    @ButtonHandler("scepterE_follow_")
    @ButtonHandler("thardentiag_follow_")
    public static void scepterAndCognitiveParallaxFollow(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        OptionalInt followedSc = followedScNumber(buttonID, event.getButton().getLabel());
        boolean setStatus = followedSc.isPresent();
        int scNum = followedSc.orElse(1);
        if (setStatus) {
            if (!player.getFollowedSCs().contains(scNum)) {
                ButtonHelperFactionSpecific.resolveVadenSCDebt(player, scNum, game, event);
            }
            player.addFollowedSC(scNum, event);
        }
        MessageChannel channel = ButtonHelper.getSCFollowChannel(game, player, scNum);
        if (buttonID.contains("scepterE")) {
            MessageHelper.sendMessageToChannel(
                    channel,
                    Texts.getBean()
                            .render(
                                    Msg.of("scs.options.exhausted")
                                            .with("player", player.getRepresentationUnfogged())
                                            .with("name", RelicHelper.sillySpelling())
                                            .with("card", Helper.getSCName(scNum, game)),
                                    Lang.of(game),
                                    game));
            player.addExhaustedRelic("emelpar");
            if (game.isTwilightsFallMode() && (scNum == 2 || scNum == 6 || scNum == 7)) {
                MessageHelper.sendMessageToChannel(
                        channel,
                        Texts.getBean()
                                .render(
                                        Msg.of("scs.options.splice").with("player", player.getRepresentation()),
                                        Lang.of(game),
                                        game));
            }
        } else {
            MessageHelper.sendMessageToChannel(
                    channel,
                    Texts.getBean()
                            .render(
                                    Msg.of("scs.options.exhausted")
                                            .with("player", player.getRepresentationUnfogged())
                                            .with("name", "Cognitive Parallax Engine")
                                            .with("card", Helper.getSCName(scNum, game)),
                                    Lang.of(game),
                                    game));
            player.exhaustTech("thardentiag");
        }
        if (game.isFowMode()) {
            reactToStrategyCardMessage(game, player, scNum, null);
            ButtonHelper.deleteMessage(event);
            return;
        }
        reactToFollowedStrategyCard(game, player, channel);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("alexandria_follow_")
    public static void offerAlexandriaFollow(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        int scNum = parseStrategyCardNumber(buttonID);
        if (!player.hasPlanet("alexandria")
                || player.getExhaustedPlanetsAbilities().contains("alexandria")) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("scs.options.notReady"), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }
        player.exhaustPlanetAbility("alexandria");
        String pendingKey = "alexandriaFollowPending_" + player.getFaction();
        String promptId = event.getMessageId();
        game.setStoredValue(pendingKey, promptId + "_" + scNum);
        List<Button> buttons = new ArrayList<>();
        if (player.getTacticalCC() > 0) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "alexandriaFollowSpend_" + promptId + "_" + scNum + "_tactic",
                    Msg.of("scs.options.tactic.button"),
                    Lang.of(game)));
        }
        if (player.getFleetCC() > 0) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "alexandriaFollowSpend_" + promptId + "_" + scNum + "_fleet",
                    Msg.of("scs.options.fleet.button"),
                    Lang.of(game)));
        }
        if (player.getStrategicCC() > 0) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "alexandriaFollowSpend_" + promptId + "_" + scNum + "_strategy",
                    Msg.of("scs.options.strategy.button"),
                    Lang.of(game)));
        }
        if (buttons.isEmpty()) {
            game.removeStoredValue(pendingKey);
            player.refreshPlanet("alexandria");
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("scs.options.empty"), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("scs.options.pool")
                                        .with("player", player.getRepresentationUnfogged())
                                        .with("card", Helper.getSCName(scNum, game)),
                                Lang.of(game),
                                game),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("alexandriaFollowSpend_")
    public static void resolveAlexandriaFollow(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.replace("alexandriaFollowSpend_", "").split("_", 3);
        if (parts.length != 3) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        int scNum = parseStrategyCardNumber(parts[1]);
        String pendingKey = "alexandriaFollowPending_" + player.getFaction();
        if (!(parts[0] + "_" + scNum).equals(game.getStoredValue(pendingKey))
                || !player.hasPlanet("alexandria")
                || !player.getExhaustedPlanetsAbilities().contains("alexandria")) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("scs.options.expired"), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (!spendAlexandriaCommandToken(player, parts[2])) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("scs.options.noToken"), Lang.of(game), game));
            return;
        }
        game.removeStoredValue(pendingKey);
        if (!player.getFollowedSCs().contains(scNum)) {
            ButtonHelperFactionSpecific.resolveVadenSCDebt(player, scNum, game, event);
        }
        player.addFollowedSC(scNum, event);
        if ("strategy".equals(parts[2])) {
            VanguardBreakthroughHandler.offerTrainingDummiesInfantry(game, player, scNum);
            TheodisiAgendaResolver.offerMinisterRelations(game, player, scNum);
            if (player.hasAbility("strategic_fluidity")) {
                OnyxxaAbilityHandler.markFollowTokenPaid(game, player, scNum);
            }
            ButtonHelperCommanders.resolveMuaatCommanderCheck(
                    player, game, event, "followed **" + Helper.getSCName(scNum, game) + "**");
        }
        MessageChannel channel = ButtonHelper.getSCFollowChannel(game, player, scNum);
        MessageHelper.sendMessageToChannel(
                channel,
                Texts.getBean()
                        .render(
                                Msg.of("scs.options.paid")
                                        .with("player", player.getRepresentationUnfogged())
                                        .with("pool", parts[2])
                                        .with("card", Helper.getSCName(scNum, game)),
                                Lang.of(game),
                                game));
        if (game.isFowMode()) {
            reactToStrategyCardMessage(game, player, scNum, null);
        } else {
            reactToFollowedStrategyCard(game, player, channel);
        }
        ButtonHelper.deleteMessage(event);
    }

    private static int parseStrategyCardNumber(String value) {
        try {
            return Integer.parseInt(StringUtils.substringAfterLast(value, "_"));
        } catch (NumberFormatException e) {
            return Integer.parseInt(value);
        }
    }

    private static boolean spendAlexandriaCommandToken(Player player, String pool) {
        return switch (pool) {
            case "tactic" -> {
                if (player.getTacticalCC() < 1) yield false;
                player.setTacticalCC(player.getTacticalCC() - 1);
                yield true;
            }
            case "fleet" -> {
                if (player.getFleetCC() < 1) yield false;
                player.setFleetCC(player.getFleetCC() - 1);
                yield true;
            }
            case "strategy" -> {
                if (player.getStrategicCC() < 1) yield false;
                player.setStrategicCC(player.getStrategicCC() - 1);
                yield true;
            }
            default -> false;
        };
    }

    public static void reactToFollowedStrategyCard(Game game, Player player, MessageChannel channel) {
        Emoji emojiToUse = Emoji.fromFormatted(player.getFactionEmoji());

        if (channel instanceof ThreadChannel) {
            game.getActionsChannel()
                    .addReactionById(channel.getId(), emojiToUse)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        } else {
            MessageHelper.sendMessageToChannel(
                    channel, StrategyCardFollowMessages.reactFailed(), Lang.forCorrectChannel(player), game);
        }
    }

    public static void reactToStrategyCardMessage(Game game, Player player, int scNum, String message) {
        StrategyCardMessageService.getStrategyCardMessage(game.getName(), game.getRound(), scNum)
                .ifPresentOrElse(
                        scMessage ->
                                ReactionService.addReaction(player, false, message, null, scMessage.messageId(), game),
                        () -> MessageHelper.sendPrivateMessageToPlayer(player, game, message));
    }

    @ButtonHandler("sc_no_follow_")
    public static void scNoFollow(Game game, Player player, @NotNull ButtonInteractionEvent event, String buttonID) {
        String messageID = event.getMessageId();
        Msg notFollowing = StrategyCardFollowMessages.notFollowing();
        OptionalInt followedSc = followedScNumber(buttonID, event.getButton().getLabel());
        boolean setStatus = followedSc.isPresent();
        int scNum = followedSc.orElse(1);
        if (setStatus && MegagameFollowGuard.refusesCard(event, game, player, scNum)) {
            return;
        }
        if (setStatus) {
            player.addFollowedSC(scNum, event, false);
            notFollowing = StrategyCardFollowMessages.notFollowing(Helper.getSCName(scNum, game));
        }

        if (game.isTwilightsFallMode()) {
            if (scNum == 2 || scNum == 6 || scNum == 7) {
                game.setStoredValue(
                        "willParticipateInSplice",
                        game.getStoredValue("willParticipateInSplice")
                                .replace("_" + player.getFaction(), "")
                                .replace(player.getFaction(), ""));
            }
        }
        ReactionService.addReaction(event, game, player, reactionText(notFollowing, player, game));
        String players = game.getStoredValue(messageID + "SCReacts");

        game.setStoredValue(messageID + "SCReacts", players.replace(player.getFaction(), ""));

        StrategyCardModel scModel = game.getStrategyCardModelByInitiative(scNum).orElse(null);
        if (scModel == null) {
            return;
        }
        if ("pok8imperial".equals(scModel.getBotSCAutomationID())) { // HANDLE SO QUEUEING
            String key = "queueToDrawSOs";
            if (game.getStoredValue(key).contains(player.getFaction() + "*")) {
                game.setStoredValue(key, game.getStoredValue(key).replace(player.getFaction() + "*", ""));
            }
            key = "factionsThatAreNotDiscardingSOs";
            if (!game.getStoredValue(key).contains(player.getFaction() + "*")) {
                game.setStoredValue(key, game.getStoredValue(key) + player.getFaction() + "*");
            }
            key = "potentialBlockers";
            if (game.getStoredValue(key).contains(player.getFaction() + "*")) {
                game.setStoredValue(key, game.getStoredValue(key).replace(player.getFaction() + "*", ""));
                Helper.resolveQueueSavingFirst(game, "Imperial queue drawn after declining to follow");
            }
        }
        int scNum2 = scNum;
        GameMessage gameMessage = GameMessageManager.getOne(
                        game.getName(), GameMessageType.STRATEGY_FOLLOW, game.getRound() + "_" + scNum2)
                .orElse(null);
        if (gameMessage != null) {
            ThreadChannel chan = ButtonHelper.getStratThreadForSc(game, scNum2);
            if (chan != null) {
                String followSummary = PlayStrategyCardService.getSCFollowSummary(game, scNum2, true);
                chan.retrieveMessageById(gameMessage.messageId())
                        .queue(mainMessage ->
                                mainMessage.editMessage(followSummary).queue());
            }
        }
    }

    @ButtonHandler("sc_follow_")
    public static void scFollow(Game game, Player player, @NotNull ButtonInteractionEvent event, String buttonID) {
        String messageID = event.getMessageId();
        OptionalInt followedSc = followedScNumber(buttonID, event.getButton().getLabel());
        boolean setStatus = followedSc.isPresent();
        int scNum = followedSc.orElse(1);
        if (setStatus && MegagameFollowGuard.refusesCard(event, game, player, scNum)) {
            return;
        }
        if (player != null
                && player.getSCs().contains(scNum)
                && !OnyxxaAbilityHandler.isDetachmentCard(game, player, scNum)) {
            MessageHelper.sendMessageToCorrectChannel(player, StrategyCardFollowMessages.holdsCard(player));
            return;
        }
        boolean used = addUsedSCPlayer(messageID, game, player);
        if ((used || player.getFollowedSCs().contains(scNum))
                && OnyxxaAbilityHandler.trySpendForStrategicFluidity(game, player, event, scNum)) {
            return;
        }
        if (!used
                && !player.getFollowedSCs().contains(scNum)
                && game.getPlayedSCs().contains(scNum)) {
            OnyxxaAbilityHandler.checkSilentAccord(game, player, event, scNum);
            StrategyCardModel scModel =
                    game.getStrategyCardModelByInitiative(scNum).orElse(null);
            boolean followsDiplomacyForFree = player.hasAbility("diplomatic_immunity")
                    && scModel != null
                    && (scModel.usesAutomationForSCID("pok2diplomacy")
                            || "pok2diplomacy".equalsIgnoreCase(scModel.getId())
                            || "diplomacy".equalsIgnoreCase(scModel.getId())
                            || "noctis".equalsIgnoreCase(scModel.getId())
                            || "diplomacy".equalsIgnoreCase(scModel.getName())
                            || "noctis".equalsIgnoreCase(scModel.getName()));
            String message;
            if (followsDiplomacyForFree) {
                message = reactionText(StrategyCardFollowMessages.diplomaticImmunity(), player, game);
            } else {
                FollowTokenSpend spend = spendFollowToken(game, player, scNum);
                message = spend.text();
                if (spend.outcome() == FollowTokenSpend.Outcome.SPENT) {
                    ButtonHelperCommanders.resolveMuaatCommanderCheck(
                            player, game, event, "followed **" + Helper.getSCName(scNum, game) + "**");
                }
            }

            if (setStatus) {
                if (!player.getFollowedSCs().contains(scNum)) {
                    ButtonHelperFactionSpecific.resolveVadenSCDebt(player, scNum, game, event);
                }
                player.addFollowedSC(scNum, event);
            }
            ReactionService.addReaction(event, game, player, message);
        }
    }

    @NotNull
    public static String deductCC(Game game, Player player, int scNum) {
        return spendFollowToken(game, player, scNum).text();
    }

    static String reactionText(Msg msg, Player player, Game game) {
        return StrategyCardFollowMessages.render(msg, Lang.forCorrectChannel(player), game);
    }

    static FollowTokenSpend spendFollowToken(Game game, Player player, int scNum) {
        String card = scNum == -1 ? null : Helper.getSCName(scNum, game);
        FollowTokenSpend.Outcome outcome = spendFollowTokenOutcome(game, player, scNum);
        Msg msg = outcome.key() == null
                ? StrategyCardFollowMessages.noFollowToken()
                : StrategyCardFollowMessages.followToken(outcome.key(), card);
        String text = reactionText(msg, player, game);
        if (outcome == FollowTokenSpend.Outcome.NO_TOKEN) {
            GMService.logPlayerActivity(
                    game,
                    player,
                    player.getRepresentationUnfoggedNoPing()
                            + StrategyCardFollowMessages.render(msg, Lang.of(game), game));
        }
        return new FollowTokenSpend(outcome, text);
    }

    private static FollowTokenSpend.Outcome spendFollowTokenOutcome(Game game, Player player, int scNum) {
        if (AdministrativeExemptionLLButtonHandler.useExemption(game, player)) {
            return FollowTokenSpend.Outcome.ADMINISTRATIVE_EXEMPTION;
        }

        if (player.isElected("tk-endorse")) {
            return FollowTokenSpend.Outcome.ENDORSE;
        }

        StrategyCardModel strategyCard = scNum == -1
                ? null
                : game.getStrategyCardModelByInitiative(scNum).orElse(null);
        if (ButtonHelper.isLawInPlay(game, "freemarketcapitalism")
                && strategyCard != null
                && strategyCard.usesAutomationForSCID("pok5trade")) {
            return FollowTokenSpend.Outcome.FREE_MARKET_CAPITALISM;
        }

        if (game.playerHasLeaderUnlockedOrAlliance(player, "netrunnerscommander") && scNum == 7) {
            return FollowTokenSpend.Outcome.NET_RUNNERS_COMMANDER;
        }

        int strategicCC = player.getStrategicCC();
        if (strategicCC == 0) {
            return FollowTokenSpend.Outcome.NO_TOKEN;
        }

        strategicCC--;
        player.setStrategicCC(strategicCC);
        VanguardBreakthroughHandler.offerTrainingDummiesInfantry(game, player, scNum);
        TheodisiAgendaResolver.offerMinisterRelations(game, player, scNum);
        if (scNum != -1 && player.hasAbility("strategic_fluidity")) {
            OnyxxaAbilityHandler.markFollowTokenPaid(game, player, scNum);
        }
        return FollowTokenSpend.Outcome.SPENT;
    }

    @ButtonHandler("sc_ac_draw")
    public static void scACDraw(Game game, Player player, ButtonInteractionEvent event) {
        if (MegagameFollowGuard.refusesPressOnOtherGroupsCard(event, game, player)) {
            return;
        }
        String messageID = event.getMessageId();
        boolean used2 = addUsedSCPlayer(messageID + "ac", game, player);
        if (used2) {
            return;
        }
        boolean used = addUsedSCPlayer(messageID, game, player);
        StrategyCardModel scModel = null;
        for (int scNum : player.getUnfollowedSCs()) {
            if (game.getStrategyCardModelByInitiative(scNum).get().usesAutomationForSCID("pok3politics")) {
                scModel = game.getStrategyCardModelByInitiative(scNum).get();
            }
        }
        if (scModel == null) {
            scModel = MegagameGroupService.strategyCardByName(game, player, "politics");
        }
        if (scModel == null) {
            scModel = game.getStrategyCardModelByAnyId("tf3").orElse(null);
        }
        boolean followedPolitics = !used
                && scModel != null
                && scModel.usesAutomationForSCID("pok3politics")
                && !player.getFollowedSCs().contains(scModel.getInitiative())
                && game.getPlayedSCs().contains(scModel.getInitiative());
        if (followedPolitics) {
            int scNum = scModel.getInitiative();
            player.addFollowedSC(scNum, event);
            ButtonHelperFactionSpecific.resolveVadenSCDebt(player, scNum, game, event);
            if (player.getStrategicCC() > 0) {
                ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event, "followed **Politics**");
            }
            String message = deductCC(game, player, scNum);
            ReactionService.addReaction(event, game, player, message);
        }
        Msg message = player.hasAbility("autonetic_memory")
                ? StrategyCardFollowMessages.autoneticMemory(player)
                : StrategyCardFollowMessages.drewActionCards(player.hasAbility("scheming"));
        ReactionService.addReaction(event, game, player, reactionText(message, player, game));
        ActionCardHelper.drawActionCardsSilent(player, 2);
        if (followedPolitics) {
            KaltrimAgent.offerAfterPoliticsSecondary(game, player);
        }

        if (player.hasAbility("contagion")) {
            List<Button> buttons2 =
                    ButtonHelperAbilities.getKyroContagionButtons(game, player, event, player.factionButtonChecker());
            if (!buttons2.isEmpty()) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        Texts.getBean()
                                .render(
                                        Msg.of("scs.options.contagion")
                                                .with("player", player.getRepresentationUnfogged()),
                                        Lang.of(game),
                                        game),
                        buttons2);

                if (Helper.getDateDifference(game.getCreationDate(), Helper.getDateRepresentation(1711997257707L))
                        > 0) {
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCardsInfoThread(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("scs.options.again")
                                                    .with("player", player.getRepresentationUnfogged()),
                                            Lang.of(game),
                                            game),
                            buttons2);
                }
            }
        }
    }

    @ButtonHandler("lumiACdraw")
    public static void lumiACDraw(Game game, Player player, ButtonInteractionEvent event) {
        String messageID = event.getMessageId();
        boolean used2 = addUsedSCPlayer(messageID + "ac", game, player);
        if (used2) {
            return;
        }
        boolean used = addUsedSCPlayer(messageID, game, player);
        StrategyCardModel scModel = null;
        for (int scNum : player.getUnfollowedSCs()) {
            if (game.getStrategyCardModelByInitiative(scNum).get().usesAutomationForSCID("luminous2")) {
                scModel = game.getStrategyCardModelByInitiative(scNum).get();
            }
        }
        if (!used
                && scModel != null
                && scModel.usesAutomationForSCID("luminous2")
                && !player.getFollowedSCs().contains(scModel.getInitiative())
                && game.getPlayedSCs().contains(scModel.getInitiative())) {
            int scNum = scModel.getInitiative();
            player.addFollowedSC(scNum, event);
            ButtonHelperFactionSpecific.resolveVadenSCDebt(player, scNum, game, event);
            if (player.getStrategicCC() > 0) {
                ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event, "followed **Diplomacy**");
            }
            String message = deductCC(game, player, scNum);
            ReactionService.addReaction(event, game, player, message);
        }
        boolean hasSchemingAbility = player.hasAbility("scheming");
        Msg message = player.hasAbility("autonetic_memory")
                ? StrategyCardFollowMessages.autoneticMemory(player)
                : hasSchemingAbility ? Msg.of("scs.options.scheming") : Msg.of("scs.options.drew");
        ReactionService.addReaction(event, game, player, reactionText(message, player, game));
        ActionCardHelper.drawActionCardsSilent(player, 2);
    }
}
