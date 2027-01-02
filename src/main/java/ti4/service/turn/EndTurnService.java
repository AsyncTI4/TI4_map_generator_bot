package ti4.service.turn;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.WarGamesBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.explore.theodisi.LostLegciesExploreHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir.ChoirAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau.NatauAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.valhavn.ValhavnAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.valhavn.ValhavnPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.KaltrimUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.TnelisUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.UydaiUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaUnitsHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa.OnyxxaTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.tyris.TyrisAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.vyserix.VyserixAbilityHandler;
import ti4.discord.interactions.buttons.handlers.planet.IxthLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsDSButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperTacticalAction;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.RegexHelper;
import ti4.helpers.bluereverie.BlueReverieTechHelper;
import ti4.helpers.thirtyk.ThirtyKTurnState;
import ti4.helpers.thundersedge.TeHelperGeneral;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.message.GameMessageManager;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.service.actioncard.DisableService;
import ti4.service.breakthrough.AxisBreakthroughService;
import ti4.service.breakthrough.FlorzenBreakthroughService;
import ti4.service.breakthrough.GheminaBreakthroughService;
import ti4.service.fow.FowCommunicationThreadService;
import ti4.service.fow.GMService;
import ti4.service.game.EndPhaseService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.PlayHeroService;
import ti4.service.leader.agent.modules.homebrew.EdynAgent;
import ti4.service.leader.agent.modules.homebrew.beans.ValhavnAgent;
import ti4.service.map.RefractureRulesService;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.objectives.CustomObjective;
import ti4.service.objectives.fog.FogSecretHooks;
import ti4.service.option.FOWOptionService.FOWOption;
import ti4.service.planet.AsgardLegendaryService;
import ti4.service.planet.JotunheimLegendaryService;
import ti4.service.tactical.postmovement.AtokeraHeroButton;
import ti4.service.transaction.SendPromissoryService;
import ti4.settings.users.UserSettingsManager;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;
import ti4.spring.service.gameevent.TurnActionLog;

@UtilityClass
public class EndTurnService {

    public static Player findNextUnpassedPlayer(Game game, Player currentPlayer) {
        List<Player> turnOrder = game.getActionPhaseTurnOrder();
        if (turnOrder.isEmpty()) {
            return null;
        }
        while (!turnOrder.getLast().equals(currentPlayer) && turnOrder.contains(currentPlayer)) {
            Collections.rotate(turnOrder, 1);
        }
        for (Player p : turnOrder) {
            if (!p.isPassed() && !p.isEliminated()) {
                return p;
            }
        }
        return null;
    }

    private static void sendFogTurnSummary(Game game, Player player) {
        String summary = game.getStoredValue("currentActionSummary" + player.getFaction());
        if (summary.isEmpty()) return;
        String turn = "(Turn " + player.getInRoundTurnCount() + ", Round " + game.getRound() + ") ";
        GMService.postToActivityThread(game, turn + player.getRepresentationNoPing() + summary);
        MessageHelper.sendPrivateMessageToPlayer(
                player, game, TurnMessages.fogTurnSummary(player.getInRoundTurnCount(), game.getRound(), summary));
        game.removeStoredValue("currentActionSummary" + player.getFaction());
    }

    public static void endTurnAndUpdateMap(GenericInteractionCreateEvent event, Game game, Player player) {
        MigoAbilityHandler.clearPseudomorphism(game);
        NatauAbilityHandler.clearCommanderAnomaly(game, player);
        ValhavnAbilityHandler.clearReaveTurnUse(game);
        TheodisiMonumentsHandler.clearThrone(game, player);
        DeepBreakthroughHandler.clearEventHorizon(game, player);
        ChoirAbilityHandler.syncMorbidHarmony(player);
        ValhavnAgent.offerAtEndOfTurn(game, player);
        WarGamesBrActionCardHandler.clear(game);
        DisableService.clear(game);
        KaltrimUnitHandler.clearShrineInfantryRemovalState(game);
        UydaiUnitHandler.offerDeathCommandosPlacement(event, game, player);
        if (StringUtils.isNotEmpty(game.getCurrentActiveSystem())
                && game.getStoredValue(ButtonHelperTacticalAction.TACTICAL_ACTION_LOGGED)
                        .isEmpty()) {
            ButtonHelperTacticalAction.logTacticalAction(game, player);
        }
        if (player.getPromissoryNotesInPlayArea().contains("bepnchoir") && !player.ownsPromissoryNote("bepnchoir")) {
            Player choirPlayer = game.getPNOwner("bepnchoir");
            if (choirPlayer != null && choirPlayer != player) {
                SendPromissoryService.returnPromissoryFromPlayAreaToOwner(
                        event, game, player, choirPlayer, "bepnchoir");
            }
        }
        game.removeStoredValue(ButtonHelperTacticalAction.TACTICAL_ACTION_LOGGED);
        LostLegciesExploreHandler.resolveBattleworldEndOfTurn(event, game, player);
        IxthLegendaryButtonHandler.resolveEthanAtEndOfTurn(event, game, player);
        for (Tile tile : game.getTileMap().values()) {
            TeHelperGeneral.addStationsToPlayArea(event, game, tile);
        }
        GameEventService.commit(game, GameEventType.TURN, player, TurnActionLog.turnPayload(game, false));
        pingNextPlayer(event, game, player);
        CommanderUnlockCheckService.checkPlayer(player, "naaz");
        if (!game.isFowMode()) {
            ButtonHelper.updateMap(
                    game,
                    event,
                    TurnMessages.endOfTurnMapCaption(player, player.getInRoundTurnCount(), game.getRound()));
        } else if (game.getFowOption(FOWOption.GM_TURN_MAP)) {
            GMService.refreshMapInActivityThread(game);
        }
    }

    public static void pingNextPlayer(GenericInteractionCreateEvent event, Game game, Player mainPlayer) {
        pingNextPlayer(event, game, mainPlayer, false);
    }

    private static void resetStoredValuesEndOfTurn(GenericInteractionCreateEvent event, Game game, Player player) {
        FlorzenBreakthroughService.clearOnTurnEnd(game, player);
        AxisBreakthroughService.returnBorrowedTechnologies(game, player);
        GheminaBreakthroughService.clearSelection(game, player);
        ValhavnPromissoryHandler.returnEinherjarAtEndOfTurn(event, game, player);
        AtokeraHeroButton.returnCommittedShips(event, game, player);
        AeternaAbilityHandler.clearCycleOfReclamationActionCaptures(game);
        AeternaLeadersHandler.clearAeternaCommanderActionState(game);
        AeternaUnitsHandler.clearCryptActionState(game);
        AeternaUnitsHandler.clearGraveyardActionState(game);
        RevenantLeadersHandler.clearPurpleLeaderActionState(game);
        MonumentsDSButtonHandler.clearForbiddenLibraryActionState(game, player);
        MonumentsDSButtonHandler.clearMirrorforgeActionState(game, player);
        BlueReverieTechHelper.clearProductionBiomes(game, player);
        TnelisUnitHandler.clearDeployState(game, player);
        if (player.hasAbility("phantom_energy")) {
            TyrisAbilityHandler.cleanupPhantomEnergy(game, player);
        }
        game.removeStoredValue("fortuneSeekers");
        game.setStoredValue("lawsDisabled", "no");
        game.removeStoredValue("endTurnWhenSCFinished");
        game.removeStoredValue("endTurnWhenSpliceEnds");
        game.removeStoredValue("fleetLogWhenSCFinished");
        ButtonHelperAbilities.oceanBoundCheck(game);
        TeHelperGeneral.checkCoexistTransfer(game);
        game.removeStoredValue("mahactHeroTarget");
        game.removeStoredValue("possiblyUsedRift");
        AsgardLegendaryService.clearBifrostBridge(game, player);
        JotunheimLegendaryService.clear(game, player);
        RefractureRulesService.clearDemeterCapacity(game, player);
        RefractureRulesService.clearPendingMaahes(game, player);
        game.removeStoredValue("safeHarborUsed");
        game.removeStoredValue("heartWarnedThisTurn");
        ThirtyKTurnState.clearEndOfTurn(game);
        FogSecretHooks.onTurnEnd(game, player);
        game.removeStoredValue(LostLegciesExploreHandler.IMMEDIATE_ASSEMBLY_PRODUCTION + player.getFaction());
        String fieldTestTech = game.getStoredValue("fieldTestTech" + player.getFaction());
        if (!fieldTestTech.isEmpty()) {
            player.removeTech(fieldTestTech);
            game.removeStoredValue("fieldTestTech" + player.getFaction());
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing()
                            + " lost temporary access to their _Field Test_ technology at the end of their turn.");
        }
        OnyxxaTechHandler.clearSacrificialCommandUses(game);
        game.setActiveSystem("");
    }

    public static void pingNextPlayer(
            GenericInteractionCreateEvent event, Game game, Player mainPlayer, boolean justPassed) {
        MonumentsButtonHandler.offerFireflyReplacement(game, mainPlayer);
        resetStoredValuesEndOfTurn(event, game, mainPlayer);

        var userSettings = UserSettingsManager.get(mainPlayer.getUserID());

        if ("No Preference".equalsIgnoreCase(userSettings.getSandbagPref())) {
            SupportedLanguage lang = Lang.of(mainPlayer);
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green("sandbagPref_bot", TurnMessages.sandbagAllowButton(), lang));
            buttons.add(Buttons.red("sandbagPref_manual", TurnMessages.sandbagManualButton(), lang));
            MessageHelper.sendMessageToChannelWithButtons(
                    mainPlayer.getCardsInfoThread(), TurnMessages.sandbagPrompt(mainPlayer), lang, buttons);
        }

        if (mainPlayer.hasTech("tf-treasurehunters")) {
            game.shuffleExplores();
            MessageHelper.sendMessageToCorrectChannel(mainPlayer, TurnMessages.treasureHuntersShuffled());
        }

        if (mainPlayer.hasAbility("scattered_legions")) {
            VyserixAbilityHandler.checkScatteredLegions(game, mainPlayer);
        }

        CommanderUnlockCheckService.checkPlayer(mainPlayer, "sol", "hacan");
        for (Player player : game.getRealPlayers()) {
            for (Player player_ : game.getRealPlayers()) {
                if (player_ == player) {
                    continue;
                }
                String key = player.getFaction() + "whisperHistoryTo" + player_.getFaction();
                if (!game.getStoredValue(key).isEmpty()) {
                    game.setStoredValue(key, "");
                }
            }
        }
        if (game.isFowMode()) {
            FowCommunicationThreadService.checkNewCommPartners(game, mainPlayer);
            MessageHelper.sendMessageToChannel(
                    mainPlayer.getPrivateChannel(),
                    TurnMessages.fogEndOfTurnHeader(mainPlayer, mainPlayer.getInRoundTurnCount(), game.getRound()),
                    Lang.of(mainPlayer));
        } else {
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), TurnMessages.endedTurn(mainPlayer), game);
            if ("statushomework".equalsIgnoreCase(game.getPhaseOfGame())) {
                return;
            }
        }

        MessageChannel gameChannel =
                game.getMainGameChannel() == null ? event.getMessageChannel() : game.getMainGameChannel();

        // MAKE ALL NON-REAL PLAYERS PASSED
        for (Player player : game.getPlayers().values()) {
            if (!player.isRealPlayer()) {
                player.setPassed(true);
            }
        }

        // First, check for the ralnel hero and play it if it has been preset
        if (game.getRealPlayers().stream().allMatch(Player::isPassed)
                && !game.getStoredValue("ralnelHero").isEmpty()) {
            String value = game.getStoredValue("ralnelHero");
            Matcher matcher = Pattern.compile(RegexHelper.factionRegex(game)).matcher(value);
            if (matcher.find()) {
                game.removeStoredValue("ralnelHero");
                String faction = matcher.group("faction");
                Player ralnel = game.getPlayerFromColorOrFaction(faction);
                Leader hero =
                        ralnel == null ? null : ralnel.getLeader("ralnelhero").orElse(null);
                if (hero != null) PlayHeroService.playHero(event, game, ralnel, hero);
            }
        }
        if (game.getRealPlayers().stream().allMatch(Player::isPassed) && game.isMuaatManiaMode()) {
            for (Player player : game.getRealPlayers()) {
                if (player.getPlanets().contains("styx")) {
                    if (game.getStoredValue("styxHolderMM").contains(player.getFaction())) {
                        Integer poIndex = game.addCustomPO(CustomObjective.STYX_WIN, 20);
                        game.scorePublicObjective(player.getUserID(), poIndex);
                        MessageHelper.sendMessageToCorrectChannel(player, TurnMessages.styxWin(player));
                        Helper.checkEndGame(game, mainPlayer);
                        return;
                    } else {
                        game.setStoredValue("styxHolderMM", player.getFaction());
                    }
                }
            }
        }

        // Next, check if puppets on a string has been pre-played
        if (game.getRealPlayers().stream().allMatch(Player::isPassed)
                && !game.getStoredValue("Puppets On A String").isEmpty()) {
            String value = game.getStoredValue("Puppets On A String").split("_")[0];
            Player puppeteer = game.getPlayerFromColorOrFaction(value);
            if (puppeteer != null && puppeteer.getPlayableActionCards().contains("puppetsonastring")) {
                game.removeStoredValue("Puppets On A String");
                ActionCardHelper.playAC(event, game, puppeteer, "puppetsonastring", game.getMainGameChannel());
                SupportedLanguage lang = Lang.of(puppeteer);
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.red("startScoring", TurnMessages.puppetsSabotagedButton(), lang));
                buttons.add(Buttons.gray("deleteButtons", TurnMessages.puppetsNotSabotagedButton(), lang));
                MessageHelper.sendMessageToCorrectChannelWithButtons(puppeteer, TurnMessages.puppetsPrompt(), buttons);
                return;
            }
        }

        if (justPassed && MegagameGroupService.isLastToPassInGroup(game, mainPlayer)) {
            CommanderUnlockCheckService.checkPlayer(mainPlayer, "ralnel");
        }
        Player nextPlayer = findNextUnpassedPlayer(game, mainPlayer);
        if (nextPlayer == null) {
            if (mainPlayer.getSecretsUnscored().containsKey("pe")) {
                MessageHelper.sendMessageToPlayerCardsInfoThread(mainPlayer, TurnMessages.proveEnduranceLastPass());
            }
            CommanderUnlockCheckService.checkPlayer(mainPlayer, "ralnel");
            if (!EdynAgent.triggerPresetOnPass(game, mainPlayer, mainPlayer, event)) {
                EndPhaseService.EndActionPhase(event, game, gameChannel);
                game.updateActivePlayer(null);
                EdynAgent.endPresetAction(game, event);
            }

            return;
        }
        if (!game.isFowMode()) {
            GameMessageManager.remove(game.getName(), GameMessageType.TURN)
                    .ifPresent(messageId -> game.getMainGameChannel()
                            .deleteMessageById(messageId)
                            .queue(Consumers.nop(), BotLogger::catchRestError));
        }
        boolean isFowPrivateGame = FoWHelper.isPrivateGame(game);
        if (isFowPrivateGame) {
            game.removeStoredValue("ghostagent_active");
            FoWHelper.pingAllPlayersWithFullStats(
                    game, event, mainPlayer, TurnMessages.statsChangedEndedTurn(mainPlayer));
        }
        ButtonHelper.checkFleetInEveryTile(mainPlayer, game);
        if (mainPlayer != nextPlayer) {
            ButtonHelper.checkForPrePassing(game, mainPlayer);
        }
        CommanderUnlockCheckService.checkPlayer(nextPlayer, "sol");
        if (!game.isFowMode()
                && !game.getStoredValue("currentActionSummary" + mainPlayer.getFaction())
                        .isEmpty()) {
            for (ThreadChannel summary : game.getActionsChannel().getThreadChannels()) {
                if ("Turn Summary".equalsIgnoreCase(summary.getName())) {
                    MessageHelper.sendMessageToChannel(
                            summary,
                            TurnMessages.turnSummaryLine(
                                    mainPlayer,
                                    mainPlayer.getInRoundTurnCount(),
                                    game.getStoredValue("currentActionSummary" + mainPlayer.getFaction())),
                            game);
                    game.removeStoredValue("currentActionSummary" + mainPlayer.getFaction());
                }
            }
        }
        if (FoWHelper.isFogQol01(game)) {
            sendFogTurnSummary(game, mainPlayer);
        }
        if (justPassed) {
            if (!EdynAgent.triggerPresetOnPass(game, mainPlayer, nextPlayer, event)) {
                StartTurnService.turnStart(event, game, nextPlayer);
            }
        } else {
            if (!EdynAgent.endPresetAction(game, event)) {
                StartTurnService.turnStart(event, game, nextPlayer);
            }
        }
    }
}
