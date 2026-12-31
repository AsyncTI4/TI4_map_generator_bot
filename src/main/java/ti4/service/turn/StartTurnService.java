package ti4.service.turn;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.WarGamesBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.BorrowedTimeLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.PoliticalMarriageLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.explore.beans.BeansExploreHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.ghoti.GhotiPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.lizho.LizhoUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.mirveda.MirvedaPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.vaylerian.VaylerianUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ashen.AshenUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir.ChoirBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir.ChoirLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.crystellum.CrystellumTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.crystellum.CrystellumUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.dream.DreamBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta.TaAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.AquatransferenceHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kairn.KairnLeadershandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesThroneHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.xytheris.XytherisAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.tyris.TyrisLeaderHandler;
import ti4.discord.interactions.buttons.handlers.relics.ignisaurora.VisionOfElepharHandler;
import ti4.discord.interactions.buttons.handlers.relics.theodisi.LostLegaciesRelicHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsBRButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsDSButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsPoKButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TwilightsFallMonumentsButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.ButtonHelperTacticalAction;
import ti4.helpers.ComponentActionHelper;
import ti4.helpers.DisplayType;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.thirtyk.ThirtyKExploreHooks;
import ti4.helpers.thirtyk.ThirtyKRelicHooks;
import ti4.helpers.thirtyk.ThirtyKSecretHooks;
import ti4.helpers.thundersedge.TeHelperActionCards;
import ti4.helpers.thundersedge.TeHelperTechs;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.image.card.BannerGenerator;
import ti4.image.map.MapRenderPipeline;
import ti4.logging.BotLogger;
import ti4.message.GameMessage;
import ti4.message.GameMessageManager;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.model.metadata.AutoPingMetadataManager;
import ti4.service.actioncard.SabotageService;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.breakthrough.EidolonMaximumService;
import ti4.service.breakthrough.VisionariaSelectService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.LeaderEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.TechEmojis;
import ti4.service.fow.FowCommunicationThreadService;
import ti4.service.fow.GMService;
import ti4.service.fow.UserOverridenGenericInteractionCreateEvent;
import ti4.service.fow.WhisperService;
import ti4.service.game.MonumentsService;
import ti4.service.info.CardsInfoService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.agent.modules.HacanAgent;
import ti4.service.leader.agent.modules.NekroAgent;
import ti4.service.leader.agent.modules.homebrew.FlorzenAgent;
import ti4.service.leader.agent.modules.homebrew.KolleccAgent;
import ti4.service.leader.agent.modules.homebrew.PharadnAgent;
import ti4.service.leader.agent.modules.homebrew.VadenAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.ArcanumAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.HopeOfTheCosmosAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.OblivionAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.RevenantScrapyardAgent;
import ti4.service.leader.genome.homebrew.tknova.DeploymentGenome;
import ti4.service.leader.genome.homebrew.tknova.RecursiveGenome;
import ti4.service.map.PlayerAreaWarningService;
import ti4.service.map.RefractureRulesService;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.relic.QuantumEntanglerService;
import ti4.service.strategycard.PlayStrategyCardService;
import ti4.service.strategycard.StrategyCardMessageService;
import ti4.settings.users.UserSettingsManager;

@UtilityClass
public class StartTurnService {

    private static final String FOW_FOLLOW_REMINDERS = "fowFollowReminders";

    public static void turnStart(GenericInteractionCreateEvent event, Game game, Player player) {
        VaylerianUnitHandler.clearAll(game);
        WarGamesBrActionCardHandler.clear(game);
        player.setInRoundTurnCount(player.getInRoundTurnCount() + 1);
        VanguardPromissoryHandler.returnGuildCallAtOwnerTurnStart(event, game, player);
        PoliticalMarriageLLButtonHandler.clearExpiredRestriction(game, player);
        if (BorrowedTimeLLButtonHandler.skipTurnIfNecessary(event, game, player)) {
            return;
        }
        game.removeStoredValue("currentActionSummary" + player.getFaction());
        game.removeStoredValue("stonebornTempusUsedAction_" + player.getFaction());
        StonebornUnitHandler.resetStalactiumTurnUse(game, player);
        StonebornUnitHandler.resetGolemExplore(game, player);

        CommanderUnlockCheckService.checkPlayer(player, "hacan");
        Map<String, String> maps = new HashMap<>(game.getStoredValueMap());
        for (String id : maps.keySet()) {
            if (id.contains("combatRoundTracker")) {
                game.removeStoredValue(id);
            }
        }

        game.removeStoredValue("fortuneSeekers");
        ButtonHelperTacticalAction.resetStoredValuesForTacticalAction(game);
        LostLegaciesRelicHandler.clearHornOfTheAbyssState(game);
        QuantumEntanglerService.clearPendingQuantumEntanglers(game);
        RevenantLeadersHandler.clearRedLeaderTacticalState(game);
        AeternaAbilityHandler.clearMoonReturnStoredValues(game);
        ArcanumAbilityHandler.clearRitualOfAscensionStoredValues(game);
        KairnLeadershandler.clearKairnHeroStoredValues(game);
        game.setStoredValue(player.getFaction() + "planetsExplored", "");
        game.setStoredValue("lawsDisabled", "no");
        game.removeStoredValue("audioSent");
        Game.checkSOLimit(player);
        CardsInfoService.sendVariousAdditionalButtons(game, player);
        EidolonMaximumService.sendEidolonMaximumFlipButtons(game, player);
        boolean goingToPass = false;
        if (game.getStoredValue("Pre Pass " + player.getFaction()) != null
                && game.getStoredValue("Pre Pass " + player.getFaction()).contains(player.getFaction())) {
            if (game.getStoredValue("Pre Pass " + player.getFaction()).contains(player.getFaction())
                    && !player.isPassed()) {
                game.setStoredValue("Pre Pass " + player.getFaction(), "");
                goingToPass = true;
            }
        }

        if (player.isNpc()) {
            boolean hadAnyUnplayedSCs = false;
            for (Integer SC : player.getSCs()) {
                if (!game.getPlayedSCs().contains(SC)) {
                    hadAnyUnplayedSCs = true;
                }
            }
            if (!hadAnyUnplayedSCs) {
                goingToPass = true;
            }
        }

        List<Msg> text = new ArrayList<>();
        text.add(TurnMessages.turnStartHeader(player, player.getInRoundTurnCount(), game.getRound()));
        Player nextPlayer = EndTurnService.findNextUnpassedPlayer(game, player);
        if (nextPlayer == player && FoWHelper.isFogQol01(game)) {
            offerProveEnduranceQueue(game, player);
        }
        if (nextPlayer != null && !game.isFowMode()) {
            if (nextPlayer == player) {
                text.add(TurnMessages.allOthersPassed());
                offerProveEnduranceQueue(game, player);
            } else {
                boolean pingNext =
                        UserSettingsManager.get(nextPlayer.getUserID()).isPingOnNextTurn();
                int numUnpassed = -2;
                boolean anyPassed = false;
                for (Player p2 : game.getRealPlayers()) {
                    numUnpassed += p2.isPassed() || p2.isEliminated() ? 0 : 1;
                    anyPassed |= p2.isPassed() || p2.isEliminated();
                }
                text.add(TurnMessages.nextPlayerNote(nextPlayer, pingNext, anyPassed, numUnpassed));
            }
        }

        Object initiative = null;
        if ("pbd1000".equalsIgnoreCase(game.getName()) || "pbd100two".equalsIgnoreCase(game.getName())) {
            initiative = player.getSCs().toArray()[0];
        }
        Msg buttonText = TurnMessages.turnButtonsPrompt(initiative);
        List<Button> buttons = getStartOfTurnButtons(player, game, false, event, Lang.of(player));
        MessageChannel gameChannel =
                game.getMainGameChannel() == null ? event.getMessageChannel() : game.getMainGameChannel();

        game.updateActivePlayer(player);
        game.setPhaseOfGame("action");
        BeansExploreHandler.offerEnigmaAtTurnStart(game, player);
        PlayerAreaWarningService.warnPlayer(game, player);
        AeternaPromissoryHandler.offerStasisFighterPlacement(event, game, player);
        GhotiPromissoryHandler.offerAtTurnStart(player);
        MirvedaPromissoryHandler.offerAtTurnStart(player);
        ThirtyKSecretHooks.onTurnStart(game, player);
        ThirtyKRelicHooks.onTurnStart(game, player);
        VisionOfElepharHandler.offerAtStartOfTurn(game, player);
        ButtonHelperFactionSpecific.resolveMilitarySupportCheck(player, game);
        SabotageService.startOfTurnSaboWindowReminders(game, player);
        boolean isFowPrivateGame = game.isFowMode();

        if (game.isShowBanners()) {
            BannerGenerator.drawFactionBanner(player);
        }
        game.removeStoredValue("violatedSystems");
        if (isFowPrivateGame) {
            FoWHelper.pingAllPlayersWithFullStats(game, event, player, TurnMessages.statsChangedStartedTurn(player));
            if (FoWHelper.isFogQol01(game)) {
                remindOtherPlayersOfUnfollowedSCs(game, player);
                GMService.logPlayerActivity(
                        game,
                        player,
                        player.getRepresentationNoPing() + " started turn " + player.getInRoundTurnCount()
                                + " of round " + game.getRound() + ".");
            }

            boolean finalGoingToPass = goingToPass;
            Runnable sendTurnPrompt = () -> {
                SupportedLanguage lang = Lang.of(player);
                MessageHelper.sendMessageToChannel(player.getPrivateChannel(), TurnMessages.build(text, lang));
                if (!finalGoingToPass) {
                    MessageHelper.sendTurnButtonsToChannel(player.getPrivateChannel(), buttonText, lang, buttons);
                }
            };
            if (!postFogMapThen(event, game, player, sendTurnPrompt)) {
                sendTurnPrompt.run();
            }
            if (!goingToPass) {
                FowCommunicationThreadService.checkNewCommPartners(game, player);
            }
            sendMissedSCFollows(player.getPrivateChannel(), game, player, Lang.of(player));
            reviveInfantryII(player);
            game.resetListOfTilesPinged();

        } else {
            SupportedLanguage lang = Lang.of(game);
            MessageHelper.sendMessageToChannel(gameChannel, TurnMessages.build(text, lang));
            sendMissedSCFollows(gameChannel, game, player, lang);
            reviveInfantryII(player);
            if (!goingToPass) {
                MessageHelper.sendTurnButtonsToChannel(gameChannel, buttonText, lang, buttons);
            }
        }
        if (player.hasUnit("ashen_mech")) {
            AshenUnitHandler.resolveAshenMechCheck(player, game);
        }
        if (player.hasAbility("planetary_reconfiguration")) {
            TaAbilityHandler.sendPlanetaryReconfigurationStatus(player, game);
        }
        if (game.isMonumentsMode()) {
            for (Player affectedPlayer : game.getRealPlayers()) {
                game.removeStoredValue("kjalengardMonumentUsed_" + affectedPlayer.getFaction());
            }
        }
        ButtonHelperFactionSpecific.resolveMykoMechCheck(player, game);
        ButtonHelperFactionSpecific.resolveKolleccAbilities(player, game);
        if (player.hasLeaderUnlocked("tyrishero")) {
            TyrisLeaderHandler.offerHeroAtStartOfTurn(game, player);
        }
        if (!game.getStoredValue("futureMessageFor" + player.getFaction()).isEmpty()) {
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    player,
                    StartTurnMessages.futureMessageToSelf(
                            player, game.getStoredValue("futureMessageFor" + player.getFaction())));
            game.setStoredValue("futureMessageFor" + player.getFaction(), "");
        }
        for (Player p2 : game.getRealPlayers()) {
            if (!game.getStoredValue("futureMessageFor_" + player.getFaction() + "_" + p2.getFaction())
                    .isEmpty()) {
                String msg2 = StartTurnMessages.futureMessageFromThePast(
                                game.getStoredValue("futureMessageFor_" + player.getFaction() + "_" + p2.getFaction()))
                        .build(player);
                MessageHelper.sendMessageToPlayerCardsInfoThread(p2, StartTurnMessages.futureMessageDelivered(p2));
                WhisperService.sendWhisper(game, p2, player, msg2, "n", p2.getCardsInfoThread(), event.getGuild());
                game.setStoredValue("futureMessageFor_" + player.getFaction() + "_" + p2.getFaction(), "");
            }
        }

        if (!game.isFowMode()
                && (game.playerHasLeaderUnlockedOrAlliance(player, "redcreusscommander")
                        || game.playerHasLeaderUnlockedOrAlliance(player, "crimsoncommander"))
                && player.getCommodities() > 0) {
            for (Player p2 : game.getRealPlayers()) {
                if (!p2.equals(player)
                        && !p2.getAllianceMembers().contains(player.getFaction())
                        && (game.playerHasLeaderUnlockedOrAlliance(p2, "redcreusscommander")
                                || game.playerHasLeaderUnlockedOrAlliance(p2, "crimsoncommander"))
                        && p2.getCommodities() > 0
                        && player.getNeighbouringPlayers(true).contains(p2)) {
                    SupportedLanguage washLang = Lang.of(player);
                    List<Button> buttonsRedCreuss = new ArrayList<>();
                    buttonsRedCreuss.add(Buttons.green(
                            player.factionButtonChecker() + "redCreussWashFull_" + p2.getUserID(),
                            StartTurnMessages.fullWashButton(),
                            washLang,
                            MiscEmojis.Wash));
                    buttonsRedCreuss.add(Buttons.blue(
                            player.factionButtonChecker() + "redCreussWashPartial_" + p2.getUserID(),
                            StartTurnMessages.partialWashButton(),
                            washLang,
                            MiscEmojis.Wash));
                    buttonsRedCreuss.add(Buttons.declineDeleteButtons(washLang));
                    MessageHelper.sendMessageToCorrectChannelWithButtons(
                            player, StartTurnMessages.redCreussWashPrompt(player, p2), buttonsRedCreuss);
                }
            }
        }
        TeHelperActionCards.resolvePresetTurnStartCards(event, game, player);

        if (goingToPass) {
            PassService.passPlayerForRound(event, game, player, true);
        } else {
            if (player.isNpc()) {

                for (Integer SC : player.getSCs()) {
                    if (!game.getPlayedSCs().contains(SC)) {
                        PlayStrategyCardService.playSC(event, SC, game, game.getMainGameChannel(), player);
                        return;
                    }
                }
            }
        }
    }

    private static void reviveInfantryII(Player player) {
        Game game = player.getGame();
        if (player.getStasisInfantry() > 0 && !player.hasUnit("tf-yinclone") && player.hasInf2Tech()) {
            if (!ButtonHelper.getPlaceStatusInfButtons(game, player).isEmpty()) {
                List<Button> buttons = ButtonHelper.getPlaceStatusInfButtons(game, player);
                MessageHelper.sendMessageToCorrectChannelWithButtons(
                        player, StartTurnMessages.reviveInfantryPrompt(player.getStasisInfantry()), buttons);
            } else {
                MessageHelper.sendMessageToCorrectChannel(
                        player, StartTurnMessages.reviveInfantryLost(player, player.hasTech("dsqhetinf")));
                player.setStasisInfantry(0);
            }
        }

        if (!game.getStoredValue("pathOf" + player.getFaction()).isEmpty()) {
            SupportedLanguage lang = Lang.of(player);
            MessageHelper.sendMessageToCorrectChannel(
                    player,
                    StartTurnMessages.pathPointsTowards(player, game.getStoredValue("pathOf" + player.getFaction())));
            List<Button> buttons = new ArrayList<>();
            game.removeStoredValue("pathOf" + player.getFaction());
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "acceptPath", StartTurnMessages.acceptPathButton(), lang));
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "declinePath", StartTurnMessages.refusePathButton(), lang));
            MessageHelper.sendMessageToCorrectChannelWithButtons(player, StartTurnMessages.pathPrompt(player), buttons);
        }
    }

    private static void sendMissedSCFollows(MessageChannel channel, Game game, Player player, SupportedLanguage lang) {
        String missedFollows = getMissedSCFollowsText(game, player, lang);
        if (missedFollows != null && !missedFollows.isEmpty()) {
            MessageHelper.sendMessageToChannel(channel, missedFollows);
        }
    }

    public static String getMissedSCFollowsText(Game game, Player player) {
        return getMissedSCFollowsText(game, player, Lang.of(player));
    }

    public static String getMissedSCFollowsText(Game game, Player player, SupportedLanguage lang) {
        if (!game.isStratPings()) return null;
        boolean sendReminder = false;

        if (!player.isRealPlayer()) return "";

        StringBuilder sb = new StringBuilder();
        sb.append(StartTurnMessages.missedFollowsHeader(player).build(lang));
        sb.append('\n');

        Map<Long, String> thingsToFollow = new LinkedHashMap<>();
        for (int sc : game.getPlayedSCsInOrder(player)) {
            if (game.getStrategyCardModelByInitiative(sc)
                    .map(strat -> "te6warfare".equals(strat.getAlias()))
                    .orElse(false)) {
                if (player != game.getActivePlayer() && game.getActivePlayer() == game.getPlayerFromSC(6)) {
                    // skip warning for warfare if we are presently resolving warfare
                    continue;
                }
            }
            if ("pbd1000".equalsIgnoreCase(game.getName()) || "pbd100two".equalsIgnoreCase(game.getName())) {
                String num = sc + "";
                num = num.substring(num.length() - 1);
                for (Integer sc2 : player.getSCs()) {
                    String num2 = sc2 + "";
                    num2 = num2.substring(num2.length() - 1);
                    if (!num2.equalsIgnoreCase(num) && !player.hasFollowedSC(sc)) {
                        player.addFollowedSC(sc);
                    }
                }
            }
            if (MegagameGroupService.isActive(game)
                    && !MegagameGroupService.sameGroup(game, player, sc)
                    && !player.hasFollowedSC(sc)) {
                player.addFollowedSC(sc);
            }

            if (!player.hasFollowedSC(sc)) {
                String msg = "> " + game.getSCEmojiWordRepresentation(sc);
                GameMessage scMessage = StrategyCardMessageService.getStrategyCardMessage(
                                game.getName(), game.getRound(), sc)
                        .orElse(null);
                if (scMessage != null) {
                    msg += " " + scMessage.asJumpLink(game.getMainGameChannel()) + "\n";
                    Long id = Long.parseLong(scMessage.messageId());
                    thingsToFollow.put(id, msg);
                } else {
                    sb.append(msg).append('\n');
                }
                sendReminder = true;
            }
        }
        for (Player dws : game.getPlayersFromBreakthrough("deepwroughtbt")) {
            if (dws.isBreakthroughExhausted("deepwroughtbt")) {
                if (!VisionariaSelectService.hasRespondedToVisionaria(game, player)) {
                    GameMessage gm = GameMessageManager.getOne(game.getName(), GameMessageType.VISIONARIA)
                            .orElse(null);
                    String msgPart = "> " + VisionariaSelectService.visionariaRep(game);
                    if (gm != null) {
                        Long id = Long.parseLong(gm.messageId());
                        String jumplink = gm.asJumpLink(game.getMainGameChannel());
                        thingsToFollow.put(id, msgPart + " " + jumplink + "\n");
                    } else {
                        sb.append(msgPart).append('\n');
                    }
                    sendReminder = true;
                }
                break;
            }
        }

        thingsToFollow.entrySet().stream()
                .sorted(Entry.comparingByKey())
                .map(Entry::getValue)
                .forEach(sb::append);
        appendStrategyPoolReminderIfHelpful(sb, game, player, lang);
        return sendReminder ? sb.toString() : null;
    }

    private static void offerProveEnduranceQueue(Game game, Player player) {
        if (!player.getSecretsUnscored().containsKey("pe")
                || !"".equals(game.getStoredValue("autoProveEndurance_" + player.getFaction()))) {
            return;
        }
        SupportedLanguage lang = Lang.of(player);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                "autoProveEndurance_yes",
                StartTurnMessages.proveEnduranceQueueButton(),
                lang,
                CardEmojis.SecretObjectiveAlt));
        buttons.add(Buttons.red("autoProveEndurance_no", StartTurnMessages.proveEnduranceDeclineButton(), lang, "🙅"));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), StartTurnMessages.proveEnduranceQueuePrompt(player), lang, buttons);
    }

    private static boolean postFogMapThen(
            GenericInteractionCreateEvent event, Game game, Player player, Runnable afterMap) {
        MessageChannel privateChannel = player.getPrivateChannel();
        if (!FoWHelper.isFogQol01(game)
                || event == null
                || privateChannel == null
                || player.getMember() == null
                || !player.getUserSettings().isFogMapOnTurnStart()) {
            return false;
        }
        GenericInteractionCreateEvent asPlayer =
                new UserOverridenGenericInteractionCreateEvent(event, player.getMember());
        AtomicBoolean promptSent = new AtomicBoolean();
        Runnable sendPromptOnce = () -> {
            if (promptSent.compareAndSet(false, true)) afterMap.run();
        };
        MapRenderPipeline.queue(game, asPlayer, DisplayType.all, fileUpload -> {
            MessageHelper.sendFileUploadToChannel(privateChannel, fileUpload);
            sendPromptOnce.run();
        });
        CompletableFuture.delayedExecutor(45, TimeUnit.SECONDS).execute(sendPromptOnce);
        return true;
    }

    private static void remindOtherPlayersOfUnfollowedSCs(Game game, Player activePlayer) {
        if (!game.isStratPings()) return;
        String roundPrefix = game.getRound() + ";";
        String sent = game.getStoredValue(FOW_FOLLOW_REMINDERS);
        if (!sent.startsWith(roundPrefix)) sent = roundPrefix;
        for (int sc : activePlayer.getSCs()) {
            if (!activePlayer.getExhaustedSCs().contains(sc)) continue;
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == activePlayer || p2.hasFollowedSC(sc)) continue;
                String token = sc + ":" + p2.getFaction();
                if (Arrays.asList(sent.substring(roundPrefix.length()).split(","))
                        .contains(token)) continue;
                sent += "," + token;
                game.setStoredValue(FOW_FOLLOW_REMINDERS, sent);

                SupportedLanguage lang = Lang.of(p2);
                StringBuilder sb = new StringBuilder(StartTurnMessages.followReminder(p2, Helper.getSCName(sc, game))
                        .build(lang));
                appendMessageLink(sb, game, sc, lang);
                appendStrategyPoolReminderIfHelpful(sb, game, p2, lang);
                MessageHelper.sendMessageToChannel(p2.getCardsInfoThread(), sb.toString());
            }
        }
    }

    private static void appendMessageLink(StringBuilder sb, Game game, int sc, SupportedLanguage lang) {
        StrategyCardMessageService.getStrategyCardMessage(game.getName(), game.getRound(), sc)
                .ifPresent(scMessage -> appendMessageLink(sb, game, scMessage, lang));
    }

    private static void appendMessageLink(StringBuilder sb, Game game, GameMessage message, SupportedLanguage lang) {
        sb.append(' ')
                .append(StartTurnMessages.messageLink(message.asJumpLink(game.getMainGameChannel()))
                        .build(lang))
                .append('\n');
    }

    public static void appendStrategyPoolReminderIfHelpful(StringBuilder sb, Game game, Player player) {
        appendStrategyPoolReminderIfHelpful(sb, game, player, SupportedLanguage.EN);
    }

    public static void appendStrategyPoolReminderIfHelpful(
            StringBuilder sb, Game game, Player player, SupportedLanguage lang) {
        if (shouldSkipStrategyPoolReminder(game, player)) {
            return;
        }
        sb.append(
                StartTurnMessages.strategyPoolReminder(player.getStrategicCC()).build(lang));
    }

    private static boolean shouldSkipStrategyPoolReminder(Game game, Player player) {
        List<Integer> unfollowedSCs = player.getUnfollowedSCs();
        return player.getStrategicCC() == 0
                && unfollowedSCs.size() == 1
                && game.getStrategyCardModelByInitiative(unfollowedSCs.getFirst())
                        .map(scModel -> scModel.usesAutomationForSCID("pok1leadership"))
                        .orElse(false);
    }

    public static List<Button> getStartOfTurnButtons(
            Player player, Game game, boolean doneActionThisTurn, GenericInteractionCreateEvent event) {
        return getStartOfTurnButtons(player, game, doneActionThisTurn, event, false, Lang.of(player));
    }

    public static List<Button> getStartOfTurnButtons(
            Player player,
            Game game,
            boolean doneActionThisTurn,
            GenericInteractionCreateEvent event,
            SupportedLanguage lang) {
        return getStartOfTurnButtons(player, game, doneActionThisTurn, event, false, lang);
    }

    public static List<Button> getStartOfTurnButtons(
            Player player,
            Game game,
            boolean doneActionThisTurn,
            GenericInteractionCreateEvent event,
            boolean confirmed2ndAction) {
        return getStartOfTurnButtons(player, game, doneActionThisTurn, event, confirmed2ndAction, Lang.of(player));
    }

    public static List<Button> getStartOfTurnButtons(
            Player player,
            Game game,
            boolean doneActionThisTurn,
            GenericInteractionCreateEvent event,
            boolean confirmed2ndAction,
            SupportedLanguage lang) {
        if (doneActionThisTurn) {
            RevenantLeadersHandler.clearPurpleLeaderActionState(game);
            TwilightsFallMonumentsButtonHandler.clearOrangeTfMonumentMechs(game);
        }
        if (!doneActionThisTurn) {
            for (Player p2 : game.getRealPlayers()) {
                if (!game.getStoredValue(p2.getFaction() + "graviton").isEmpty()) {
                    game.setStoredValue(p2.getFaction() + "graviton", "");
                }
            }
        }
        String factionChecker = player.factionButtonChecker();
        game.setDominusOrb(false);
        List<Button> startButtons = new ArrayList<>();
        if (!doneActionThisTurn && player.hasTech("resdwsb")) {
            startButtons.add(AquatransferenceHandler.startButton(player));
        }
        Button cenotaphCircuitButton = ChoirBreakthroughHandler.getCenotaphCircuitButton(game, player);
        if (cenotaphCircuitButton != null) {
            startButtons.add(cenotaphCircuitButton);
        }
        Button lyraOfTheCryptButton = ChoirLeadersHandler.getLyraOfTheCryptStartTurnButton(game, player);
        if (lyraOfTheCryptButton != null) {
            startButtons.add(lyraOfTheCryptButton);
        }
        if (!doneActionThisTurn && RefractureRulesService.canDoubleDemeterCapacity(game, player)) {
            startButtons.add(Buttons.gray(
                    factionChecker + "refractureDemeterDoubleCapacity",
                    Msg.of("turn.options.demeter.button"),
                    lang,
                    MiscEmojis.LegendaryPlanet));
        }
        if (RefractureRulesService.canOfferMaahes(game, player)) {
            startButtons.add(Buttons.gray(
                    factionChecker + "refractureMaahesStart",
                    Msg.of("turn.options.maahes.button"),
                    lang,
                    MiscEmojis.LegendaryPlanet));
        }
        if (RefractureRulesService.canUseExperiment(game, player)) {
            startButtons.add(Buttons.gray(
                    factionChecker + "refractureExperimentStart",
                    Msg.of("common.experiment.button"),
                    lang,
                    MiscEmojis.LegendaryPlanet));
        }
        Button economicBoonButton = LostLegaciesRelicHandler.getEconomicBoonStartTurnButton(game, player);
        if (economicBoonButton != null) startButtons.add(economicBoonButton);
        if (!doneActionThisTurn) {
            Button adaptiveButton = StonebornAbilityHandler.getAdaptiveStartTurnButton(game, player);
            if (adaptiveButton != null) {
                startButtons.add(adaptiveButton);
            }
        }
        if (!doneActionThisTurn) startButtons.addAll(ThirtyKExploreHooks.getStartOfTurnButtons(player));
        if (!doneActionThisTurn
                && player.hasRelicReady("waxing_moonphase")
                && AeternaAbilityHandler.canReturnCapturedNeutralUnits(game, player, 2)) {
            startButtons.add(AeternaAbilityHandler.getWaxingMoonButton(player));
        }
        if (!doneActionThisTurn) {
            Button veylaButton = ArcanumAgent.startTurnButton(game, player);
            if (veylaButton != null) {
                startButtons.add(veylaButton);
            }
        }
        if (!doneActionThisTurn && player.hasUnit("crystellum_fighter3")) {
            startButtons.add(CrystellumUnitHandler.addShardSwarmStartTurnButton(player));
        }
        if (!doneActionThisTurn && player.hasTechReady("becrysta")) {
            CrystellumTechHandler.addAtomizationButton(startButtons, game, player);
        }
        if (!doneActionThisTurn && player.hasTechReady("bedeepg")) {
            startButtons.add(DeepTechHandler.getItLooksBackButton(player));
        }
        if (!doneActionThisTurn
                && game.isMonumentsMode()
                && player.hasUnit("orangetf_monument")
                && MonumentsService.isMonumentOnBoard(game, player, "orangetf_monument")) {
            startButtons.add(TwilightsFallMonumentsButtonHandler.getOrangeTfMonumentButton(player));
        }
        if (!doneActionThisTurn && game.isMonumentsMode()) {
            if (MonumentsService.isMonumentOnBoard(game, player, "nomad_monument")) {
                startButtons.add(MonumentsPoKButtonHandler.getLodestarButton(player));
            }
            if (MonumentsDSButtonHandler.canUseFlorzenStasisProduction(game, player)) {
                startButtons.add(MonumentsDSButtonHandler.getFlorzenStasisProductionButton(player));
            }
            Button dawnstarHqButton = MonumentsDSButtonHandler.getDawnstarHqButton(game, player);
            if (MonumentsService.isMonumentOnBoard(game, player, "tnelis_monument") && dawnstarHqButton != null) {
                startButtons.add(dawnstarHqButton);
            }
            if (MonumentsService.isMonumentOnBoard(game, player, "gledge_monument")
                    && MonumentsDSButtonHandler.hasTwoReadiedCorePlanets(player, game)
                    && !game.getLaws().isEmpty()) {
                startButtons.add(MonumentsDSButtonHandler.getVerdantHaloButton(player));
            }
            Tile oasisTile = MonumentsService.getMonumentTile(game, player, "uydai_monument");
            if (MonumentsService.isMonumentOnBoard(game, player, "uydai_monument")
                    && MonumentsService.isMonumentReady(game, player, "uydai_monument")
                    && oasisTile != null
                    && oasisTile.hasPlayerCC(player)) {
                Button oasisButton = MonumentsBRButtonHandler.getOasisButton(game, player);
                if (oasisButton != null) {
                    startButtons.add(oasisButton);
                }
            }
        }
        if (!doneActionThisTurn) {
            Button thurvialiAgentButton = HopeOfTheCosmosAgent.startTurnButton(game, player);
            if (thurvialiAgentButton != null) {
                startButtons.add(thurvialiAgentButton);
            }
        }
        if (!doneActionThisTurn && player.hasTech("beironmf")) {
            startButtons.add(Buttons.gray(
                    player.factionButtonChecker() + "ironUseModularFleet",
                    Msg.of("turn.options.modular.button"),
                    lang,
                    FactionEmojis.iron));
        }
        if (player.hasAbility("sting_of_the_hive") && XytherisAbilityHandler.hasStingOfTheHiveMines(game)) {
            startButtons.add(XytherisAbilityHandler.getStingOfTheHiveMineLedgerButton(player));
        }
        if (player.hasAbility("reflections_of_the_void") && OblivionAbilityHandler.hasReflections(game)) {
            startButtons.add(OblivionAbilityHandler.getReflectionLedgerButton(player));
        }
        if (player.hasUnexhaustedLeader("revenantscrapyardagent")) {
            startButtons.add(RevenantScrapyardAgent.startTurnButton(player));
        }
        if (player.hasPlanet("skarnath")
                && !player.getExhaustedPlanetsAbilities().contains("skarnath")) {
            startButtons.add(ThronesThroneHandler.getSkarnathButton(player));
        }
        if (player.hasPlanet("cineron")
                && !player.getExhaustedPlanetsAbilities().contains("cineron")) {
            startButtons.add(ThronesThroneHandler.getCineronButton(player));
        }
        if (player.hasTechReady("dsbelky")) {
            startButtons.add(Buttons.gray(
                    factionChecker + "exhaustTech_dsbelky",
                    Msg.of("common.synchronyMatrix.button"),
                    lang,
                    TechEmojis.CyberneticTech));
        }
        if (!doneActionThisTurn
                && player.hasPlanet("alfheim")
                && !player.getExhaustedPlanetsAbilities().contains("alfheim")) {
            startButtons.add(Buttons.gray(
                    factionChecker + "planetAbilityExhaust_alfheim",
                    Msg.of("turn.options.spritely.button"),
                    lang,
                    MiscEmojis.LegendaryPlanet));
        }
        if (!doneActionThisTurn
                && player.hasPlanet("asgard")
                && !player.getExhaustedPlanetsAbilities().contains("asgard")) {
            startButtons.add(Buttons.gray(
                    factionChecker + "planetAbilityExhaust_asgard",
                    Msg.of("turn.options.bifrost.button"),
                    lang,
                    MiscEmojis.LegendaryPlanet));
        }
        if (!doneActionThisTurn
                && player.hasPlanet("vanaheim")
                && !player.getExhaustedPlanetsAbilities().contains("vanaheim")) {
            startButtons.add(Buttons.gray(
                    factionChecker + "planetAbilityExhaust_vanaheim",
                    Msg.of("turn.options.freyr.button"),
                    lang,
                    MiscEmojis.LegendaryPlanet));
        }
        if (MonumentsService.isMonumentReady(game, player, "l1z1x_monument")) {
            startButtons.add(MonumentsButtonHandler.getL1MonumentButton(player));
        }
        if (!doneActionThisTurn && MonumentsService.isMonumentReady(game, player, "mentak_monument")) {
            startButtons.add(MonumentsButtonHandler.getMentakMonumentButton(player));
        }
        boolean hadAnyUnplayedSCs = false;

        if (doneActionThisTurn && (player.hasTech("fl") || TyrisLeaderHandler.isHeroActiveThisRound(game, player))) {
            confirmed2ndAction = true;
        }
        if (!doneActionThisTurn || confirmed2ndAction) {
            Button tacticalAction = Buttons.green(
                    factionChecker + "tacticalAction",
                    StartTurnMessages.tacticalActionButton(player.getTacticalCC()),
                    lang);
            List<Button> acButtons = ActionCardHelper.getActionPlayActionCardButtons(player);
            int numOfComponentActions = ComponentActionHelper.getAllPossibleCompButtons(game, player, event)
                            .size()
                    - 2
                    - acButtons.size();
            if (game.isFowMode()) {
                numOfComponentActions += acButtons.size();
            } else {
                for (String pn : player.getPromissoryNotes().keySet()) {
                    PromissoryNoteModel prom = Mapper.getPromissoryNote(pn);
                    if (pn != null
                            && prom != null
                            && prom.getOwner() != null
                            && game.getPNOwner(pn) != player
                            && !prom.getOwner().equalsIgnoreCase(player.getFaction())
                            && !prom.getOwner().equalsIgnoreCase(player.getColor())
                            && !player.getPromissoryNotesInPlayArea().contains(pn)
                            && prom.getText() != null) {
                        String pnText = prom.getText();
                        if (pnText.toLowerCase().contains("action:")
                                && !"bmf".equalsIgnoreCase(pn)
                                && !"acq".equalsIgnoreCase(pn)
                                && !"bapnconc".equalsIgnoreCase(pn)) {
                            numOfComponentActions--;
                        }
                    }
                }
            }

            Button componentAction = Buttons.green(
                    factionChecker + "componentAction",
                    StartTurnMessages.componentActionButton(numOfComponentActions),
                    lang);

            startButtons.add(tacticalAction);
            startButtons.add(componentAction);

            for (Integer SC : player.getSCs()) {
                if (!game.getPlayedSCs().contains(SC)) {
                    hadAnyUnplayedSCs = true;
                    String name = Helper.getSCName(SC, game);
                    Msg playLabel = "pbd1000".equalsIgnoreCase(game.getName())
                            ? StartTurnMessages.playNumberedStrategyCardButton(name, SC)
                            : StartTurnMessages.playStrategyCardButton(name);
                    Button strategicAction = Buttons.green(
                            factionChecker + "strategicAction_" + SC,
                            playLabel,
                            lang,
                            CardEmojis.getSCFrontFromInteger(SC));
                    startButtons.add(strategicAction);
                }
            }
            if (player.hasReadyBreakthrough("dreambt") && DreamBreakthroughHandler.hasDreamBtNexusMove(game, player)) {
                startButtons.add(Buttons.gray(
                        factionChecker + "componentActionRes_exhaustBT_dreambt",
                        Msg.of("turn.options.dream.button"),
                        lang,
                        FactionEmojis.dream));
            }
            String prefix = "componentActionRes_";
            for (Leader leader : player.getLeaders()) {
                if (!leader.isExhausted() && !leader.isLocked()) {
                    String leaderID = leader.getId();
                    LeaderModel leaderModel = Mapper.getLeader(leaderID);
                    if (leaderModel == null) {
                        continue;
                    }
                    TI4Emoji leaderEmoji = LeaderEmojis.getLeaderEmoji(leader);
                    if (leaderModel.hasActionWindow() || leaderModel.isSsruu()) {
                        if (leaderModel.isSsruu()) {
                            String led = "naaluagent";
                            if (player.hasExternalAccessToLeader(led)) {
                                Button lButton = Buttons.gray(
                                        factionChecker + prefix + "leader_" + led,
                                        StartTurnMessages.useLeaderAsNaaluAgentButton(leaderID),
                                        lang,
                                        leaderEmoji);
                                startButtons.add(lButton);
                            }
                        } else {
                            if ("naaluagent".equalsIgnoreCase(leaderID)) {
                                Button lButton = Buttons.gray(
                                        factionChecker + prefix + "leader_" + leaderID,
                                        StartTurnMessages.useLeaderButton(leaderID),
                                        lang,
                                        leaderEmoji);
                                startButtons.add(lButton);
                            }
                        }
                    } else if (("mahactcommander".equalsIgnoreCase(leaderID)
                                    || "mahactcommander_y".equalsIgnoreCase(leaderID))
                            && player.getTacticalCC() > 0
                            && !ButtonHelper.getTilesWithYourCC(player, game, event)
                                    .isEmpty()) {
                        Button lButton = Buttons.gray(
                                factionChecker + "mahactCommander",
                                StartTurnMessages.mahactCommanderButton(),
                                lang,
                                leaderEmoji);
                        startButtons.add(lButton);
                    }
                }
            }
        }

        if (!hadAnyUnplayedSCs && !doneActionThisTurn) {
            if (player.hasLeaderUnlocked("ralnelhero")) {
                if (game.getStoredValue("ralnelHero").isEmpty()) {
                    SupportedLanguage cardsInfoLang = Lang.of(player);
                    List<Button> ralnelHeroButtons = new ArrayList<>();
                    ralnelHeroButtons.add(Buttons.blue(
                            "resolvePreassignment_ralnelHero",
                            StartTurnMessages.ralNelHeroPresetButton(),
                            cardsInfoLang));
                    ralnelHeroButtons.add(Buttons.deleteButtons(cardsInfoLang));
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCardsInfoThread(),
                            StartTurnMessages.ralNelHeroPrompt(),
                            cardsInfoLang,
                            ralnelHeroButtons);
                }
            }

            if (player.getPlayableActionCards().contains("puppetsonastring")) {
                SupportedLanguage cardsInfoLang = Lang.of(player);
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        "resolvePreassignment_Puppets On A String",
                        StartTurnMessages.puppetsPrePlayButton(),
                        cardsInfoLang));
                buttons.add(Buttons.declineDeleteButtons(cardsInfoLang));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(), StartTurnMessages.puppetsPrePlayPrompt(), cardsInfoLang, buttons);
            }

            startButtons.add(ButtonHelper.getPassButton(game, player));
        }

        // Send notifications for exhausted SCs & other important things
        if (!doneActionThisTurn && !game.isFowMode()) {
            for (Player p2 : game.getRealPlayers()) {
                for (int sc : player.getSCs()) {
                    if (!player.getExhaustedSCs().contains(sc) || p2.hasFollowedSC(sc)) continue;

                    SupportedLanguage pingLang = Lang.of(p2);
                    StringBuilder sb = new StringBuilder(
                            StartTurnMessages.exhaustedStrategyCardPing(p2, Helper.getSCName(sc, game))
                                    .build(pingLang));
                    appendMessageLink(sb, game, sc, pingLang);
                    appendStrategyPoolReminderIfHelpful(sb, game, p2, pingLang);
                    MessageHelper.sendMessageToChannel(p2.getCardsInfoThread(), sb.toString());
                }
                if (player.hasBreakthrough("deepwroughtbt") && player.isBreakthroughExhausted("deepwroughtbt")) {
                    SupportedLanguage pingLang = Lang.of(p2);
                    StringBuilder sb = new StringBuilder(
                            StartTurnMessages.visionariaPing(p2, VisionariaSelectService.visionariaRep(game))
                                    .build(pingLang));
                    GameMessageManager.getOne(game.getName(), GameMessageType.VISIONARIA)
                            .ifPresent(gm -> appendMessageLink(sb, game, gm, pingLang));
                    sb.append(StartTurnMessages.visionariaPingTradeGoods(p2.getTg())
                            .build(pingLang));
                    if (!VisionariaSelectService.hasRespondedToVisionaria(game, p2)) {
                        MessageHelper.sendMessageToChannel(p2.getCardsInfoThread(), sb.toString());
                    }
                }
            }
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "uydaicommander")) {
            startButtons.add(
                    Buttons.gray("uydaiCommander", Msg.of("turn.options.uydai.button"), lang, FactionEmojis.uydai));
        }
        if (player.getPathTokenCounter() > 0) {
            startButtons.add(
                    Buttons.gray("redistributePath", Msg.of("turn.options.path.button"), lang, FactionEmojis.uydai));
        }
        if (doneActionThisTurn) {
            ButtonHelperFactionSpecific.checkBlockadeStatusOfEverything(player, game, event);
            startButtons.add(ButtonHelper.getEndTurnButton(game, player));
            if (IsPlayerElectedService.isPlayerElected(game, player, "minister_war")) {
                startButtons.add(
                        Buttons.gray(factionChecker + "ministerOfWar", StartTurnMessages.ministerOfWarButton(), lang));
            }
            if (!game.isJustPlayedComponentAC()) {
                AutoPingMetadataManager.setupQuickPing(game.getName());
            }
            if (player.hasAbility("matters_of_state")) {
                String message2 = Msg.of("scs.reminder.balance")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(lang);
                List<Button> buttons2 = ButtonHelper.getBalanceButtons(player);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message2, buttons2);
            }
        } else {
            game.setJustPlayedComponentAC(false);
            if (player.hasUnit("lizho_mech")) {
                startButtons.add(LizhoUnitHandler.startTurnButton(player));
            }
            Player nomad = Helper.getPlayerFromUnlockedBreakthrough(game, "nomadbt");
            if (nomad != null && (!game.isFowMode() || player.hasUnlockedBreakthrough("nomadbt"))) {
                startButtons.add(Buttons.gray(
                        "startThundersParadox",
                        StartTurnMessages.thundersParadoxButton(player == nomad),
                        lang,
                        FactionEmojis.Nomad));
            }
            if (player.hasTech("parasite-obs") || player.hasTech("tf-neuralparasite")) {
                if (!TeHelperTechs.neuralParasiteButtons(game, player).isEmpty()) {
                    startButtons.add(Buttons.gray(
                            "startNeuralParasite",
                            StartTurnMessages.neuralParasiteButton(),
                            lang,
                            FactionEmojis.Obsidian));
                }
            }

            if (player.hasTech("cm") || player.hasTech("tf-chaos")) {
                startButtons.add(Buttons.gray(
                        factionChecker + "startChaosMapping",
                        StartTurnMessages.chaosMappingButton(),
                        lang,
                        FactionEmojis.Saar));
            }

            if (player.ownsUnit("tf-ahksylfier")
                    && ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "cruiser", false) > 0) {
                startButtons.add(Buttons.gray(
                        "creussTFCruiserStep1_", StartTurnMessages.ahkSylFierButton(), lang, CardEmojis.MixedWormhole));
            }
            if (player.hasUnit("redtf_flagship")
                    && ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "flagship", true) < 1) {
                startButtons.add(Buttons.gray(
                        factionChecker + "startRedTFDeploy",
                        StartTurnMessages.deployFlagshipButton(),
                        lang,
                        FactionEmojis.redtf));
            }
            if (game.isOrdinianC1Mode()
                    && !ButtonHelper.isCoatlHealed(game)
                    && player == ButtonHelper.getPlayerWhoControlsCoatl(game)) {
                startButtons.add(Buttons.gray(
                        factionChecker + "healCoatl", Msg.of("turn.options.heal.button"), lang, FactionEmojis.Argent));
            }
            if (player.hasTech("dspharinf")
                    && !ButtonHelperFactionSpecific.getPharadnInf2ReleaseButtons(player, game)
                            .isEmpty()) {
                startButtons.add(Buttons.gray(
                        factionChecker + "startPharadnInfRevive",
                        Msg.of("turn.options.deploy.button"),
                        lang,
                        FactionEmojis.pharadn));
            }
            if (player.hasUnit("tf-vortexer")
                    && !ButtonHelperFactionSpecific.getVortexerReleaseButtons(player, game)
                            .isEmpty()) {
                startButtons.add(Buttons.gray(
                        factionChecker + "startVortexerRevive",
                        StartTurnMessages.releaseVortexerButton(),
                        lang,
                        FactionEmojis.Cabal));
            }
            if (player.hasTech("dscymiy") && !player.getExhaustedTechs().contains("dscymiy")) {
                startButtons.add(Buttons.gray(
                        factionChecker + "exhaustTech_dscymiy",
                        Msg.of("turn.options.worm.button"),
                        lang,
                        FactionEmojis.cymiae));
            }
            if (player.hasUnexhaustedLeader("florzenagent")) {
                FlorzenAgent.button(game, player).ifPresent(startButtons::add);
            }
            if (player.hasUnexhaustedLeader("vadenagent")) {
                startButtons.add(VadenAgent.button(player));
            }
            if (player.hasAbility("laws_order") && !game.getLaws().isEmpty()) {
                startButtons.add(Buttons.gray(
                        player.factionButtonChecker() + "useLawsOrder",
                        StartTurnMessages.payToIgnoreLawsButton(),
                        lang,
                        FactionEmojis.Keleres));
            }
            if ((player.hasTech("td") && !player.getExhaustedTechs().contains("td"))
                    || (player.hasTech("absol_td")
                            && !player.getExhaustedTechs().contains("absol_td"))) {
                startButtons.add(Buttons.gray(
                        factionChecker + "exhaustTech_td",
                        StartTurnMessages.transitDiodesButton(),
                        lang,
                        TechEmojis.CyberneticTech));
            }
            if (player.hasTech("batyriy") && !player.getExhaustedTechs().contains("batyriy")) {
                startButtons.add(Buttons.gray(
                        factionChecker + "exhaustTech_batyriy",
                        Msg.of("turn.options.temporal.button"),
                        lang,
                        TechEmojis.CyberneticTech));
            }
            if (player.hasTech("dsolrar")
                    && !player.getExhaustedTechs().contains("dsolrar")
                    && !game.isTwilightsFallMode()) {
                startButtons.add(Buttons.gray(
                        factionChecker + "exhaustTech_dsolrar",
                        Msg.of("turn.options.flag.button"),
                        lang,
                        FactionEmojis.olradin));
            }
            if (player.hasTech("tf-dsolrar") && !player.getExhaustedTechs().contains("tf-dsolrar")) {
                startButtons.add(Buttons.gray(
                        factionChecker + "exhaustTech_tf-dsolrar",
                        Msg.of("turn.options.flag.button"),
                        lang,
                        FactionEmojis.olradin));
            }
            if (player.hasUnexhaustedLeader("kolleccagent")) {
                startButtons.add(KolleccAgent.button(player));
            }
            if (player.hasUnexhaustedLeader("oblivionagent")) {
                startButtons.add(OblivionAgent.startTurnButton(player));
            }

            DeploymentGenome.startOfTurnOffer(player).ifPresent(startButtons::add);
        }
        if (player.hasTech("pa")
                && ButtonHelper.getPsychoTechPlanets(game, player).size() > 1) {
            startButtons.add(Buttons.green(
                    factionChecker + "getPsychoButtons",
                    StartTurnMessages.psychoarcheologyButton(),
                    lang,
                    TechEmojis.BioticTech));
        }
        if (player.hasTech("tf-predictivecommand")
                && !player.getExhaustedTechs().contains("tf-predictivecommand")) {
            startButtons.add(Buttons.gray(
                    factionChecker + "exhaustTech_tf-predictivecommand",
                    Msg.of("common.exhaustPredictiveCommand.button"),
                    lang,
                    FactionEmojis.mykomentori));
        }
        if (player.hasTech("tf-radiantsigils") && !player.getExhaustedTechs().contains("tf-radiantsigils")) {
            startButtons.add(Buttons.gray(
                    "exhaustTech_tf-radiantsigils",
                    Msg.of("common.exhaustRadiantSigils.button"),
                    lang,
                    FactionEmojis.edyn));
        }
        if (player.hasTechReady("dsuydag")) {
            startButtons.add(Buttons.green(
                    factionChecker + "exhaustTech_dsuydag",
                    Msg.of("common.exhaustMessiahProtocols.button"),
                    lang,
                    TechEmojis.BioticTech));
        }

        Button transaction = Buttons.transaction(lang);
        startButtons.add(transaction);
        Button modify = Buttons.gray("getModifyTiles", StartTurnMessages.modifyUnitsButton(), lang);
        startButtons.add(modify);
        if (player.hasUnexhaustedLeader("hacanagent")) {
            startButtons.add(HacanAgent.button(player));
        }
        if (player.hasUnlockedBreakthrough("titansbt")) {
            startButtons.add(Buttons.gray(
                    "selectPlayerToSleeper", StartTurnMessages.sleeperTokenButton(), lang, MiscEmojis.Sleeper));
        }
        if (player.hasRelicReady("superweaponavailyn")) {
            startButtons.add(Buttons.gray(
                    factionChecker + "exhaustSuperweapon_availyn",
                    Msg.of("common.produce3FightersAvailyn.button"),
                    lang,
                    FactionEmojis.belkosea));
        }
        if (player.hasUnexhaustedLeader("pharadnagent")) {
            startButtons.add(PharadnAgent.button(player));
        }
        if (player.hasReadyBreakthrough("pharadnbt")) {
            startButtons.add(Buttons.gray(
                    player.factionButtonChecker() + "hiddenVaultsDestroy",
                    Msg.of("common.destroyUnits.button"),
                    lang,
                    FactionEmojis.pharadn));
        }
        if (player.hasRelicReady("e6-g0_network")) {
            startButtons.add(
                    Buttons.green(factionChecker + "exhauste6g0network", Msg.of("turn.options.relic.button"), lang));
        }
        if (player.hasUnexhaustedLeader("nekroagent") && player.getAcCount() > 0) {
            startButtons.add(NekroAgent.button(player));
        }
        if (player.hasUnexhaustedLeader("tknovarecursiveagent")) {
            startButtons.add(RecursiveGenome.button(player));
        }
        if (player.hasReadyBreakthrough("lanefirbt")) {
            startButtons.add(Buttons.gray(
                    "useLanefirBt", Msg.of("common.lanefirBreakthrough.button"), lang, FactionEmojis.lanefir));
        }
        if (player.hasUnexhaustedLeader("hyperagent")) {
            startButtons.add(Buttons.gray(
                    "getAgentSelection_hyperagent", StartTurnMessages.hyperGenomeButton(), lang, FactionEmojis.Mentak));
        }
        if (player.hasTechReady("l4_br")) {
            startButtons.add(Buttons.gray(
                    "repairUnitsL4", Msg.of("common.repairAllDamagedUnits.button"), lang, FactionEmojis.Letnev));
        }

        if (game.isVeiledHeartMode()
                && !game.getStoredValue("veiledCards" + player.getFaction()).isEmpty()) {
            startButtons.add(Buttons.green("revealVeiledCards", Msg.of("common.revealVeiledCards.button"), lang));
        }

        GameMessageManager.remove(game.getName(), GameMessageType.TURN)
                .ifPresent(messageId -> game.getMainGameChannel()
                        .deleteMessageById(messageId)
                        .queue(Consumers.nop(), BotLogger::catchRestError));
        if (game.isFowMode()) {
            startButtons.add(Buttons.gray("showGameAgain", StartTurnMessages.refreshMapButton(), lang));
        } else {
            startButtons.add(Buttons.gray("showMap", StartTurnMessages.showMapButton(), lang));
            startButtons.add(Buttons.gray("showPlayerAreas", StartTurnMessages.showPlayerAreasButton(), lang));
        }

        if (!confirmed2ndAction && doneActionThisTurn) {
            startButtons.add(
                    Buttons.red(factionChecker + "confirmSecondAction", StartTurnMessages.anotherActionButton(), lang));
        }
        return startButtons;
    }
}
