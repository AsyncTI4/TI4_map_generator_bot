package ti4.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir.ChoirAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.verydith.VerydithUnitHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.AgendaWhensAftersHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.PromissoryNoteHelper;
import ti4.helpers.SpinRingsHelper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.model.TechnologyModel;
import ti4.service.info.ListPlayerInfoService;
import ti4.service.leader.agent.modules.homebrew.frmisc.XyrixAgent;
import ti4.service.map.SpinService;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.player.RefreshCardsService;
import ti4.service.strategycard.StrategyCardThreads;

@UtilityClass
public class StatusCleanupService {

    public void runStatusCleanup(Game game) {
        ChoirAbilityHandler.snapshotDeathsRefrainDamagedUnits(game);
        game.removeStoredValue("deflectedSC");
        game.removeStoredValue("pharadnPNUsed");
        game.removeStoredValue("willParticipateInSplice");
        game.removeStoredValue("Puppets On A String");
        Map<String, Tile> tileMap = game.getTileMap();
        for (Tile tile : tileMap.values()) {
            for (Player player : game.getRealPlayers()) {
                if (CommandCounterHelper.hasCC(player, tile)) {
                    VerydithUnitHandler.offerMechChoice(game, player, tile);
                }
            }
            for (Player toldar : game.getRealPlayers()) {
                if (ButtonHelper.doesPlayerHaveFSHere("toldar_flagship", toldar, tile)) {
                    for (Player player : game.getRealPlayers()) {
                        if (player == toldar) {
                            continue;
                        }
                        if (CommandCounterHelper.hasCC(player, tile)) {
                            String msg =
                                    player.getRepresentation() + ", in order to remove your command token from tile "
                                            + tile.getRepresentationForButtons(Lang.of(game))
                                            + " you need to first spend 1 command token from your command sheet, due to the ability of the Errant, the Toldar flagship."
                                            + " If you don't wish to spend this command token, then your token will stay in the system. Use buttons to decide.";
                            List<Button> buttons = new ArrayList<>();
                            buttons.add(Buttons.gray(
                                    "placeCCBack_" + tile.getPosition(),
                                    Msg.of("status.cleanup.dontSpend.button").build(game)));
                            buttons.add(
                                    Buttons.red("lose1CC", Msg.of("common.game.commandSpend.button"), Lang.of(game)));
                            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
                        }
                    }
                }
            }
            tile.removeAllCC();
            Map<String, UnitHolder> unitHolders = tile.getUnitHolders();
            for (UnitHolder unitHolder : unitHolders.values()) {
                unitHolder.removeAllCC();
                Player wsdamage = null;
                if (game.isMuaatManiaMode()) {
                    for (Player p : game.getRealPlayers()) {
                        if (!p.getTechs().contains("ws")
                                && unitHolder.getDamagedUnitCount(UnitType.Warsun, p.getColorID()) > 0) {
                            wsdamage = p;
                        }
                    }
                }
                unitHolder.removeAllUnitDamage();
                if (unitHolder.getTokenList().contains(Constants.TOKEN_SEVERED)) {
                    unitHolder.removeToken(Constants.TOKEN_SEVERED);
                }
                if (wsdamage != null) {
                    unitHolder.addDamagedUnit(Mapper.getUnitKey("ws", wsdamage.getColorID()), 1);
                }
            }
        }
        game.removeStoredValue("galacticThreatUsed");
        game.removeStoredValue("conspiratorsUsed");
        game.removeStoredValue("violatedSystems");
        Map<Integer, Boolean> scPlayed = game.getScPlayed();
        for (Map.Entry<Integer, Boolean> sc : scPlayed.entrySet()) {
            sc.setValue(false);
        }
        closeRoundThreads(game);
        if (ButtonHelper.isLawInPlay(game, "tf-censure")) {
            game.removeLaw("tf-censure");
        }
        if (ButtonHelper.isLawInPlay(game, "tk-endorse")) {
            game.removeLaw("tk-endorse");
        }

        game.setCurrentACDrawStatusInfo("");
        if (!game.isFowMode() || FoWHelper.isFogQol01(game)) {
            drawStatusActionCards(game);
        }

        for (Player player : game.getRealAndEliminatedAndDummyPlayers()) {

            XyrixBreakthroughHandler.clearRoundState(player);
            XyrixPromissoryHandler.clearPendingFrontierExplore(game, player);
            XyrixTechHandler.clearRoundState(game, player);
            XyrixAgent.clearPendingState(game, player);

            game.removeStoredValue("theodisiMinisterRelationsExhausted_" + player.getFaction());
            game.removeStoredValue("theodisiSeatOfPowerExhausted_" + player.getFaction());

            player.setPassed(false);
            Set<Integer> SCs = player.getSCs();
            for (int sc : SCs) {
                game.setScTradeGood(sc, 0);
            }
            player.setInRoundTurnCount(0);
            player.clearSCs();
            player.clearFollowedSCs();
            for (String id : player.getBreakthroughIDs()) player.setBreakthroughExhausted(id, false);
            RefreshCardsService.refreshPlayerCards(game, player, true);
            game.removeStoredValue("passOnAllWhensNAfters" + player.getFaction());
            game.removeStoredValue(player.getFaction() + "scpickqueue");

            if (player.isRealPlayer()
                    && game.getStoredValue("Pre Pass " + player.getFaction()) != null
                    && game.getStoredValue("Pre Pass " + player.getFaction()).contains(player.getFaction())) {
                if (game.getStoredValue("Pre Pass " + player.getFaction()).contains(player.getFaction())
                        && !player.isPassed()) {
                    game.setStoredValue("Pre Pass " + player.getFaction(), "");
                }
            }
            if (player.getPromissoryNotesInPlayArea().contains("sigma_cyber")) {
                for (String planet : game.getPlanets()) {
                    game.getPlanetsInfo().get(planet).removeToken("attachment_sigma_cyber.png");
                }
                player.removePromissoryNote("sigma_cyber");
                Player nonActivePlayer = game.getPNOwner("sigma_cyber");
                nonActivePlayer.setPromissoryNote("sigma_cyber");
                PromissoryNoteHelper.sendPromissoryNoteInfo(game, nonActivePlayer, false);
                PromissoryNoteHelper.sendPromissoryNoteInfo(game, player, false);
                PromissoryNoteModel pnModel = Mapper.getPromissoryNotes().get("sigma_cyber");
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(), "_" + pnModel.getName() + "_ has been returned.");
            }
            if (game.isCustodiansScored() && !game.isTwilightsFallMode()) {
                List<String> whens = AgendaWhensAftersHelper.getPossibleWhenNames(player);
                List<String> afters = AgendaWhensAftersHelper.getPossibleAfterNames(player);
                if ((player.isAutoPassOnWhensAfters() && whens.isEmpty() && afters.isEmpty()) || player.isNpc()) {
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.red(
                            "undoPassOnAllWhensNAfters", Msg.of("common.game.undoPass.button"), Lang.of(game)));
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCardsInfoThread(),
                            Msg.of("common.statusCleanup.autoPassed")
                                    .with("player", player.getRepresentation())
                                    .build(player),
                            buttons);
                    game.setStoredValue("passOnAllWhensNAfters" + player.getFaction(), "Yes");
                } else {
                    AgendaWhensAftersHelper.offerPlayerPassOnWhensNAfters(player);
                }
            }
        }
        for (int x = 0; x < 13; x++) {
            if (!game.getStoredValue("exhaustedSC" + x).isEmpty()) {
                game.setStoredValue("exhaustedSC" + x, "");
            }
        }
        game.setStoredValue("agendaCount", "0");
        game.removeStoredValue("absolMOW");
        game.removeStoredValue("naaluPNUser");
        game.removeStoredValue("politicalStabilityFaction");
        game.removeStoredValue("forcedScoringOrder");
        game.removeStoredValue("Public Disgrace");
        game.removeStoredValue("Public Disgrace Only");
        game.removeStoredValue("edynAgentPreset");
        game.removeStoredValue("hiredGunsInPlay");
        game.removeStoredValue("allianceModeSimultaneousAction");
        game.removeStoredValue("Coup");
        game.removeStoredValue("ExtremeDuress");
        game.removeStoredValue("PublicExecution");
        game.removeStoredValue("VisionariaResponded");
        game.setHasHadAStatusPhase(true);
        if (game.getSpinMode() != null && !"OFF".equalsIgnoreCase(game.getSpinMode())) {
            if ("ON".equalsIgnoreCase(game.getSpinMode())) {
                SpinRingsHelper.spinRings(game);
            } else {
                SpinService.executeSpinsForTrigger(game, SpinService.AutoTrigger.STATUS);
            }
        }
        TextChannel tableTalkChannel = game.getTableTalkChannel();
        if (!game.isFowMode() && tableTalkChannel != null && !game.isOmegaPhaseMode()) {
            MessageHelper.sendMessageToChannel(
                    tableTalkChannel,
                    Msg.of("common.statusCleanup.scoringInfo")
                            .with("round", game.getRound())
                            .build(game));
            ListPlayerInfoService.displayerScoringProgression(game, true, tableTalkChannel, "both");
        }
        game.clearAllEmptyStoredValues();
        ChoirAbilityHandler.offerDeathsRefrain(game);
        if (game.isErwansGambitMode()) {
            Player mentak = game.getPlayerFromColorOrFaction("mentak");
            if (mentak != null && mentak.isRealPlayer()) {
                String msg = mentak.getRepresentation()
                        + ", reminder to draw and reveal 1 heist objective if you have not done so already.";
                MessageHelper.sendMessageToChannel(mentak.getCardsInfoThread(), msg);
            }
        }
    }

    private static void drawStatusActionCards(Game game) {
        if (!MegagameGroupService.hasTagOutsideFog(game)) {
            for (Player p : game.getActionPhaseTurnOrder()) {
                ButtonHelper.drawStatusACs(game, p, null);
            }
            return;
        }
        List<String> drawLines = new ArrayList<>();
        for (Player p : game.getActionPhaseTurnOrder()) {
            String line = ButtonHelper.drawStatusACsForSummary(game, p);
            if (line != null) {
                drawLines.add(line);
            }
        }
        if (!drawLines.isEmpty()) {
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), String.join("\n", drawLines));
        }
    }

    public static void returnEndStatusPNs(Game game) {
        Map<String, Player> players = game.getPlayers();
        for (Player player : players.values()) {
            List<String> pns = new ArrayList<>(player.getPromissoryNotesInPlayArea());
            for (String pn : pns) {
                // MessageHelper.sendMessageToChannel(player.getCorrectChannel(), "Checking a new pn");
                Player pnOwner = game.getPNOwner(pn);
                if (pnOwner == null || !pnOwner.isRealPlayer()) {
                    continue;
                }
                PromissoryNoteModel pnModel = Mapper.getPromissoryNotes().get(pn);
                if (pnModel.returnsAtEndOfStatusPhase()) {
                    player.removePromissoryNote(pn);
                    pnOwner.setPromissoryNote(pn);
                    PromissoryNoteHelper.sendPromissoryNoteInfo(game, pnOwner, false);
                    PromissoryNoteHelper.sendPromissoryNoteInfo(game, player, false);
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            Msg.of("common.statusCleanup.promissoryReturned")
                                    .with("note", pnModel.localizedName(Lang.of(game)))
                                    .with("owner", pnOwner.getRepresentationNoPing())
                                    .build(game));
                }
                if ("shareknowledge".equalsIgnoreCase(pn)) {
                    String shareKnowledgeConst = "ShareKnowledge_" + player.getFaction();
                    String sharedKnowledge = game.getStoredValue(shareKnowledgeConst);
                    player.removePromissoryNote(pn);
                    pnOwner.setPromissoryNote(pn);
                    PromissoryNoteHelper.sendPromissoryNoteInfo(game, pnOwner, false);
                    PromissoryNoteHelper.sendPromissoryNoteInfo(game, player, false);
                    TechnologyModel tech = Mapper.getTech(sharedKnowledge);
                    if (player.isRealPlayer()
                            && sharedKnowledge != null
                            && !sharedKnowledge.isEmpty()
                            && tech != null) {
                        game.removeStoredValue(shareKnowledgeConst);
                        player.removeTech(sharedKnowledge);
                        String msg = player.getRepresentation() + ", " + tech.getRepresentation(false)
                                + " has been removed, and _Share Knowledge_ has been returned to "
                                + (game.isFrankenGame() ? "the owner" : "the Deepwrought player") + ".";
                        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
                    }
                }
            }
        }
    }

    private static void closeRoundThreads(Game game) {
        String threadName = StrategyCardThreads.roundMarker(game.getRound());
        try {
            TextChannel main = game.getMainGameChannel();
            for (ThreadChannel thread : main.getThreadChannels()) {
                if (thread.getName().contains(threadName)) {
                    thread.getManager().setArchived(true).queueAfter(10, TimeUnit.SECONDS);
                }
            }
        } catch (Exception _) {
        }
    }
}
