package ti4.helpers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.valdyrjur.ValdyrjurPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.verydith.VerydithPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor.VeylorAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.kalora.KaloraAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumLeaderHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsPoKButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.async.RoundSummaryHelper;
import ti4.helpers.omega_phase.PriorityTrackHelper;
import ti4.helpers.thundersedge.TeHelperTechs;
import ti4.image.card.BannerGenerator;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.service.breakthrough.SowingReapingService;
import ti4.service.breakthrough.ValefarZService;
import ti4.service.button.ReactionCheckService;
import ti4.service.button.ReactionService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.PlanetEmojis;
import ti4.service.fow.FowScoringStatusService;
import ti4.service.fow.GMService;
import ti4.service.info.ListPlayerInfoService;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.service.map.PlayerAreaWarningService;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.objectives.ScorePublicObjectiveService;
import ti4.service.planet.EronousPlanetService;
import ti4.service.tech.EntropicScarService;
import ti4.service.turn.StartTurnService;
import ti4.settings.users.UserSettingsManager;
import ti4.spring.service.gameevent.GameEventDraft;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;
import ti4.spring.service.gameevent.GameSubEvent;

@UtilityClass
public final class StatusHelper {

    private static final String NOT_SCORING_PUBLIC =
            " cannot score any public objectives according to the bot, and has been marked as not scoring a public objective.";
    private static final String NOT_SCORING_SECRET =
            " has opted not to score a secret objective at this point in time.";

    public static void announceStatusPhase(Game game) {
        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), "All players have passed.");
        VaettirLeadersHandler.resolveCommander(game);
        VaettirPromissoryHandler.returnRatatoskrsGuidance(game);
        ValdyrjurPromissoryHandler.returnValkyriesFavor(game);
        if (game.isShowBanners()) {
            BannerGenerator.drawPhaseBanner(
                    "status", game.getRound(), game.getActionsChannel(), game.isOmegaPhaseMode() ? "omega" : null);
        }
    }

    public static void offerPreScoringButtons(Game game, Player player) {
        if (game.getPhaseOfGame().contains("action")) {
            List<Button> buttons = new ArrayList<>();
            for (String obbie : game.getRevealedPublicObjectives().keySet()) {
                List<String> scoredPlayerList =
                        game.getScoredPublicObjectives().computeIfAbsent(obbie, key -> new ArrayList<>());
                if (player.isRealPlayer()
                        && !scoredPlayerList.contains(player.getUserID())
                        && Mapper.getPublicObjective(obbie) != null) {
                    int threshold = ListPlayerInfoService.getObjectiveThreshold(obbie, game);
                    int playerProgress = ListPlayerInfoService.getPlayerProgressOnObjective(obbie, game, player);
                    boolean toldarHero = false;
                    if (Mapper.getPublicObjective(obbie)
                            .getName()
                            .equalsIgnoreCase(game.getStoredValue("toldarHeroObj"))) {
                        if (!game.getStoredValue("toldarHeroPlayer").equalsIgnoreCase(player.getFaction())
                                && AgendaHelper.getPlayersWithLeastPoints(game).contains(player)) {
                            toldarHero = true;
                        }
                    }
                    if ((playerProgress >= threshold && threshold > 0) || toldarHero) {
                        buttons.add(Buttons.green(
                                "preScoreObbie_PO_"
                                        + game.getRevealedPublicObjectives().get(obbie),
                                Mapper.getPublicObjective(obbie).getName()));
                    }
                }
            }
            if (!buttons.isEmpty() && Helper.canPlayerScorePOs(game, player)) {
                buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
                String msg = player.getRepresentation()
                        + ", you may use these buttons to queue a public objective to score, to speed up the status phase.";
                MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), msg, buttons);
            }

            buttons = new ArrayList<>();
            Map<String, Integer> secretsUnscored = player.getSecretsUnscored();
            for (Map.Entry<String, Integer> entry : secretsUnscored.entrySet()) {
                String soID = entry.getKey();
                if (ListPlayerInfoService.getObjectiveThreshold(soID, game) > 0
                        && ListPlayerInfoService.getPlayerProgressOnObjective(soID, game, player)
                                > (ListPlayerInfoService.getObjectiveThreshold(soID, game) - 1)
                        && !"dp".equalsIgnoreCase(soID)) {

                    buttons.add(Buttons.green(
                            "preScoreObbie_SO_" + entry.getValue(),
                            Mapper.getSecretObjective(soID).getName()));
                }
            }
            if (!buttons.isEmpty()) {
                buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
                String msg = player.getRepresentation()
                        + ", you may use these buttons to queue a secret objective to score, to speed up the status phase.";
                MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), msg, buttons);
            } else {
                var userSettings = UserSettingsManager.get(player.getUserID());
                if (userSettings.getSandbagPref().contains("bot")) {
                    String message = player.getRepresentationNoPing()
                            + ", the bot will auto pass on scoring a secret objective this round for you (if you're still unable to score one when scoring occurs)."
                            + " Click this button to change it and do it manually."
                            + " You will be asked every round like this when you pass early, so no decision is final.";
                    buttons.add(Buttons.gray("sandbagPref_manual", "Manually Say No Scoring"));
                    buttons.add(Buttons.gray("deleteButtons", "Keep Current Setting"));
                    MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), message, buttons);
                } else {
                    String message = player.getRepresentationNoPing()
                            + ", the bot will let you manually decide whether to score a secret objective this round."
                            + " Click this button to change it and auto pass on scoring this round (if you still have no secrets to score when scoring occurs)."
                            + " You will be asked every round like this when you pass early, so no decision is final.";
                    buttons.add(Buttons.green("sandbagPref_bot", "Auto Say No Scoring"));
                    buttons.add(Buttons.gray("deleteButtons", "Keep Current Setting"));
                    MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), message, buttons);
                }
            }
            if (player.hasLeaderUnlocked("ralnelhero")) {
                if (game.getStoredValue("ralnelHero").isEmpty()) {
                    String presetRalnelHero =
                            "You have Director Nel, the Ral Nel hero, unlocked. You can use the preset button to automatically use your hero when the last player passes."
                                    + " Don't worry, you can always unset the preset later if you decide you don't want to use it.";

                    List<Button> ralnelHeroButtons = new ArrayList<>();
                    ralnelHeroButtons.add(Buttons.blue("resolvePreassignment_ralnelHero", "Preset Ral Nel Hero"));
                    ralnelHeroButtons.add(Buttons.DELETE_BUTTONS);
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCardsInfoThread(), presetRalnelHero, ralnelHeroButtons);
                }
            }
        }
    }

    public static void beginScoring(GenericInteractionCreateEvent event, Game game, MessageChannel gameChannel) {
        // On a re-entered scoring phase, commit the previously staged scores instead of letting open() wipe them.
        commitStatusScoringEvent(game);
        game.setPhaseOfGame("statusScoring");
        VeylorAbilitiesHandler.returnUnassignedTightSchedulingAgendas(game);
        VerydithPromissoryHandler.returnPactRenewedAtStartOfStatus(game);
        RevenantPromissoryHandler.returnRebrithAtStartOfStatus(game);
        GameEventService.commit(game, GameEventType.PHASE_STARTED, null, Map.of("phase", "status"));
        PlayerAreaWarningService.warnAllPlayers(game);
        GameEventDraft.open(game);
        game.setStoredValue("startTimeOfRound" + game.getRound() + "StatusScoring", System.currentTimeMillis() + "");
        GMService.logActivity(game, "**StatusScoring** Phase for Round " + game.getRound() + " started.", true);
        for (Player player : game.getRealPlayers()) {
            SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);
            List<String> relics = new ArrayList<>(player.getRelics());
            for (String relic : relics) {
                if (player.getExhaustedRelics().contains(relic) && relic.contains("axisorder")) {
                    player.removeRelic(relic);
                }
            }
        }

        int maxVP = 0;
        for (Player player : game.getRealPlayers()) {
            if (player.getTotalVictoryPoints() > maxVP) {
                maxVP = player.getTotalVictoryPoints();
            }
            if (game.playerHasLeaderUnlockedOrAlliance(player, "vadencommander")) {
                int numScoredSOs = player.getSoScored();
                int numScoredPos = player.getPublicVictoryPoints(false);
                player.setTg(player.getTg() + numScoredSOs);
                if (numScoredSOs > 0) {
                    ButtonHelperAbilities.pillageCheck(player, game);
                    ButtonHelperAgents.resolveArtunoCheck(player, numScoredSOs);
                }
                player.setCommodities(player.getCommodities() + numScoredPos);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged() + " you gained "
                                + StringHelper.pluralize(numScoredSOs, "trade good") + " and " + numScoredPos
                                + " commodit" + (numScoredSOs == 1 ? "y" : "ies")
                                + " due to Komdar Borodin, the Vaden Commander.");
            }
            if (player.hasTech("hydrothermal")) {
                int oceans = 0;
                for (Player p2 : game.getRealPlayers()) {
                    oceans = Math.max(oceans, p2.getOceans().size());
                }
                if (oceans > 0) {
                    player.setTg(player.getTg() + oceans);
                    ButtonHelperAbilities.pillageCheck(player, game);
                    ButtonHelperAgents.resolveArtunoCheck(player, oceans);
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            player.getRepresentationUnfogged() + ", you gained "
                                    + StringHelper.pluralize(oceans, "trade good") + " due to _ Hydrothermal Mining_.");
                }
            }
            if (player.hasTech("tf-geneticresearch")) {
                int maxNum = 0;
                for (TechnologyType type : TechnologyType.mainFour) {
                    maxNum = Math.max(maxNum, ButtonHelper.getNumberOfCertainTypeOfTech(player, type));
                }
                player.setTg(player.getTg() + maxNum);
                ButtonHelperAbilities.pillageCheck(player, game);
                ButtonHelperAgents.resolveArtunoCheck(player, maxNum);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged() + ", you gained "
                                + StringHelper.pluralize(maxNum, "trade good") + " due to _Genetic Research_.");
            }
            if (player.hasTech("tf-radicaladvancement")) {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(player.factionButtonChecker() + "radicalAdvancementStart", "Replace a tech"));
                buttons.add(Buttons.red(player.factionButtonChecker() + "deleteButtons", "Decline"));
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged()
                                + " , please choose if you wish to use _Radical Advancement_.",
                        buttons);
            }
            if (player.hasTech("radical")) {
                List<Button> buttons = new ArrayList<>();
                for (String tech : player.getTechs()) {
                    TechnologyModel techModel = Mapper.getTech(tech);
                    if (techModel != null && !techModel.isUnitUpgrade()) {
                        buttons.add(Buttons.green(
                                "jnHeroSwapOut_" + tech, techModel.getName(), techModel.getCondensedReqsEmojis(true)));
                    }
                }
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged()
                                + ", please choose a technology to replace via _Radical Advancement_.",
                        buttons);
            }
            if (player.getPromissoryNotes().containsKey("dspnuyda")
                    && !player.getPromissoryNotesOwned().contains("dspnuyda")) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        player.getRepresentationUnfogged()
                                + ", a reminder this is the window to use the _Eerie Predictions_.");
            }
            if (player.hasAbility("ignorant_discoveries") && player.getStrategicCC() > 0) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentation()
                                + ", you may use the button below to resolve _Ignorant Discoveries_. A strategy token will automatically be deducted.",
                        OblivionAbilityHandler.getIgnorantDiscoveriesButtons(event, player));
            }
        }
        String key2 = "queueToScorePOs";
        String key3 = "potentialScorePOBlockers";
        String key2b = "queueToScoreSOs";
        String key3b = "potentialScoreSOBlockers";

        game.setStoredValue(key2, "");
        game.setStoredValue(key3, "");
        game.setStoredValue(key2b, "");
        game.setStoredValue(key3b, "");
        if (game.isZealousOrthodoxyMode()
                || (game.getHighestScore() + 4 > game.getVp() && !game.isCivilizedSocietyMode())) {
            game.setStoredValue("forcedScoringOrder", "true");
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.red("turnOffForcedScoring", "Turn Off Forced Scoring Order"));
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    game.getPing()
                            + ", players will be forced to score in order. Any preemptive scores will be queued. In the event of a bug, you may turn this off at any time by pressing this button, which will score everything still in the queue.",
                    buttons);
            for (Player player : getPlayersInScoringOrder(game)) {
                game.setStoredValue(key3, game.getStoredValue(key3) + player.getFaction() + "*");
                game.setStoredValue(key3b, game.getStoredValue(key3b) + player.getFaction() + "*");
            }
        }

        String messageText;
        List<Player> notScoringPublic = new ArrayList<>();
        List<Player> notScoringSecret = new ArrayList<>();
        for (Player player : game.getActionPhaseTurnOrder()) {
            List<String> scorables = new ArrayList<>();
            List<Integer> scorableInts = new ArrayList<>();
            String keyV = player.getFaction() + "Round" + game.getRound() + "PreScoredPO";

            if (game.getStoredValue("BountyContracts").contains(player.getFaction())
                    && player.getPlayableActionCards().contains("bounty_contracts")) {
                ActionCardHelper.playAC(event, game, player, "bounty_contracts", game.getMainGameChannel());
            }
            for (String obbie : game.getRevealedPublicObjectives().keySet()) {
                List<String> scoredPlayerList =
                        game.getScoredPublicObjectives().computeIfAbsent(obbie, key -> new ArrayList<>());
                if (player.isRealPlayer()
                        && !scoredPlayerList.contains(player.getUserID())
                        && Mapper.getPublicObjective(obbie) != null) {
                    int threshold = ListPlayerInfoService.getObjectiveThreshold(obbie, game);
                    int playerProgress = ListPlayerInfoService.getPlayerProgressOnObjective(obbie, game, player);
                    boolean toldarHero = false;
                    if (Mapper.getPublicObjective(obbie)
                            .getName()
                            .equalsIgnoreCase(game.getStoredValue("toldarHeroObj"))) {
                        if (!game.getStoredValue("toldarHeroPlayer").equalsIgnoreCase(player.getFaction())
                                && AgendaHelper.getPlayersWithLeastPoints(game).contains(player)) {
                            toldarHero = true;
                        }
                    }
                    if ((playerProgress >= threshold && threshold > 0) || toldarHero) {
                        scorables.add(Mapper.getPublicObjective(obbie).getRepresentation(false));
                        scorableInts.add(game.getRevealedPublicObjectives().get(obbie));
                    }
                }
            }

            boolean canScorePublicObjectives = Helper.canPlayerScorePOs(game, player);
            boolean scarTechnologyCouldEnableScoring = scorables.isEmpty()
                    && canScorePublicObjectives
                    && EntropicScarService.couldScorePublicObjectiveAfterScar(game, player);

            if (!game.getStoredValue(keyV).isEmpty()
                    && canScorePublicObjectives
                    && scorableInts.contains(Integer.parseInt(game.getStoredValue(keyV)))) {
                poScoring(null, player, game.getStoredValue(keyV), game, player.getCorrectChannel());
            } else {
                if (scarTechnologyCouldEnableScoring) {
                    messageText = player.getRepresentation()
                            + ", you may become eligible to score a public objective after resolving Entropic Scar. Resolve that choice before choosing whether to score a public objective.";
                } else if (scorables.isEmpty()) {
                    messageText = player.getRepresentation()
                            + ", the bot does not believe that you can score any public objectives.";
                } else {
                    if (canScorePublicObjectives) {
                        messageText = player.getRepresentation()
                                + ", as a reminder, the bot believes you are capable of scoring the following public objective"
                                + (scorables.size() == 1 ? "" : "s") + ":\n";
                        messageText += String.join("\n", scorables);
                    } else {
                        messageText = player.getRepresentation()
                                + ", you cannot score public objectives because you do not control your home system.";
                    }
                }
                MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), messageText);
            }

            if (shouldAutoMarkNoPublicObjective(
                    !scorables.isEmpty(), canScorePublicObjectives, scarTechnologyCouldEnableScoring)) {
                announceNotScoring(game, player, notScoringPublic, NOT_SCORING_PUBLIC);
                game.setStoredValue(player.getFaction() + "round" + game.getRound() + "PO", "None");
                key2 = "queueToScorePOs";
                key3 = "potentialScorePOBlockers";
                if (game.getStoredValue(key2).contains(player.getFaction() + "*")) {
                    game.setStoredValue(key2, game.getStoredValue(key2).replace(player.getFaction() + "*", ""));
                }
                if (game.getStoredValue(key3).contains(player.getFaction() + "*")) {
                    game.setStoredValue(key3, game.getStoredValue(key3).replace(player.getFaction() + "*", ""));
                }
            }

            int count = 0;
            StringBuilder message3a = new StringBuilder();
            List<Integer> sos = new ArrayList<>();
            Map<String, Integer> secretsUnscored = player.getSecretsUnscored();
            for (Map.Entry<String, Integer> entry : secretsUnscored.entrySet()) {
                String soID = entry.getKey();
                if (ListPlayerInfoService.getObjectiveThreshold(soID, game) > 0
                        && ListPlayerInfoService.getPlayerProgressOnObjective(soID, game, player)
                                > (ListPlayerInfoService.getObjectiveThreshold(soID, game) - 1)
                        && !"dp".equalsIgnoreCase(soID)) {
                    message3a
                            .append('\n')
                            .append(Mapper.getSecretObjective(soID).getRepresentation(false));
                    count++;
                    sos.add(entry.getValue());
                }
            }
            var userSettings = UserSettingsManager.get(player.getUserID());
            keyV = player.getFaction() + "Round" + game.getRound() + "PreScoredSO";

            if (!game.getStoredValue(keyV).isEmpty() && sos.contains(Integer.parseInt(game.getStoredValue(keyV)))) {
                soScoreFromHand(
                        null,
                        game.getStoredValue(keyV),
                        game,
                        player,
                        player.getCorrectChannel(),
                        gameChannel,
                        gameChannel);
            } else {
                if (count > 0 && player.isRealPlayer() && !player.isNpc()) {
                    message3a.insert(
                            0,
                            player.getRepresentation()
                                    + ", as a reminder, the bot believes you are capable of scoring the following secret objective"
                                    + (count == 1 ? "" : "s") + ":");
                    MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), message3a.toString());
                } else if (player.getSo() == 0
                        || player.isNpc()
                        || userSettings.getSandbagPref().contains("bot")) {
                    game.setStoredValue(player.getFaction() + "round" + game.getRound() + "SO", "None");
                    announceNotScoring(game, player, notScoringSecret, NOT_SCORING_SECRET);
                    key2 = "queueToScoreSOs";
                    key3 = "potentialScoreSOBlockers";
                    if (game.getStoredValue(key2).contains(player.getFaction() + "*")) {
                        game.setStoredValue(key2, game.getStoredValue(key2).replace(player.getFaction() + "*", ""));
                    }
                    if (game.getStoredValue(key3).contains(player.getFaction() + "*")) {
                        game.setStoredValue(key3, game.getStoredValue(key3).replace(player.getFaction() + "*", ""));
                    }
                } else if (player.isRealPlayer()) {
                    MessageHelper.sendMessageToChannel(
                            player.getCardsInfoThread(),
                            player.getRepresentation()
                                    + ", the bot does not believe that you can score any of your secret objectives.");
                }
            }
            if (Helper.checkEndGame(game, player)) {
                break;
            }
            ActionCardHelper.sendPlotCardInfo(game, player);
        }
        sendNotScoringSummary(game, notScoringPublic, notScoringSecret);

        List<Button> poButtons = getScoreObjectiveButtons(game);
        Button noPOScoring = Buttons.red(Constants.PO_NO_SCORING, "No Public Objective Scored");
        Button noSOScoring = Buttons.red(Constants.SO_NO_SCORING, "No Secret Objective Scored");
        Button scoreAnObjective = Buttons.blue("get_so_score_buttons", "Score A Secret Objective");
        poButtons.add(noPOScoring);
        poButtons.add(scoreAnObjective);
        poButtons.add(noSOScoring);
        if (!game.getStoredValue("newStatusScoringMode").isEmpty() && !game.isFowMode()) {
            poButtons.add(Buttons.gray("refreshStatusSummary", "Refresh Summary"));
        }

        if (game.getActionCards().size() > 130) {
            Player hacan = game.getPlayerFromColorOrFaction("hacan");
            if (hacan != null
                    && !ButtonHelper.getButtonsToSwitchWithAllianceMembers(hacan, game, false)
                            .isEmpty()) {
                poButtons.add(Buttons.gray("getSwapButtons_", "Swap"));
            }
        }
        poButtons.removeIf(Objects::isNull);
        messageText = "Please score objectives, " + game.getPing() + ".";
        if (!game.isFowMode()) {
            game.setStoredValue("newStatusScoringMode", "Yes");
            messageText += "\n\n" + Helper.getNewStatusScoringRepresentation(game);
        }
        MessageHelper.sendMessageToChannelWithPersistentReacts(
                gameChannel, messageText, game, poButtons, GameMessageType.STATUS_SCORING);
        if (FoWHelper.isFogQol01(game)) {
            offerEdynCommanderDrawPrivately(game);
            FowScoringStatusService.postForAllPlayers(game);
        }

        boolean allReacted = true;
        for (Player player : game.getRealPlayers()) {
            String po = game.getStoredValue(player.getFaction() + "round" + game.getRound() + "PO");
            String so = game.getStoredValue(player.getFaction() + "round" + game.getRound() + "SO");
            if (po.isEmpty()
                    || so.isEmpty()
                    || game.getPhaseOfGame().contains("action")
                    || game.getPhaseOfGame().contains("agenda")) {
                allReacted = false;
            }
        }
        if (allReacted) {
            ReactionCheckService.respondAllHaveScored(game);
        }
        if (game.isOmegaPhaseMode()) {
            // Show the effects of the Agendas while scoring
            ButtonHelper.updateMap(game, event, "After Agendas, Round " + game.getRound() + ".");
        }
    }

    private static void announceNotScoring(Game game, Player player, List<Player> batch, String message) {
        if (!batchesStatusNotices(game)) {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), player.getRepresentation() + message);
            return;
        }
        batch.add(player);
    }

    // TODO: batching would also spare any big non-fog game a line per player; megagame-only until agreed upstream.
    static boolean batchesStatusNotices(Game game) {
        return MegagameGroupService.hasTagOutsideFog(game);
    }

    private static void sendNotScoringSummary(Game game, List<Player> notScoringPublic, List<Player> notScoringSecret) {
        String summary = notScoringSummary(namesOf(notScoringPublic), namesOf(notScoringSecret));
        if (!summary.isEmpty()) {
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), summary);
        }
    }

    private static List<String> namesOf(List<Player> players) {
        return players.stream().map(Player::getRepresentationNoPing).toList();
    }

    static String notScoringSummary(List<String> notScoringPublic, List<String> notScoringSecret) {
        List<String> lines = new ArrayList<>();
        if (!notScoringPublic.isEmpty()) {
            lines.add("Marked as not scoring a public objective, as the bot believes they cannot score one: "
                    + String.join(", ", notScoringPublic) + ".");
        }
        if (!notScoringSecret.isEmpty()) {
            lines.add("Opted not to score a secret objective at this point in time: "
                    + String.join(", ", notScoringSecret) + ".");
        }
        return String.join("\n", lines);
    }

    static boolean shouldAutoMarkNoPublicObjective(
            boolean hasScorableObjectives, boolean canScorePublicObjectives, boolean scarTechnologyCouldEnableScoring) {
        return !canScorePublicObjectives || (!hasScorableObjectives && !scarTechnologyCouldEnableScoring);
    }

    public static List<Player> getPlayersInScoringOrder(Game game) {
        if (game.hasFullPriorityTrackMode()) {
            return PriorityTrackHelper.getPriorityTrack(game).stream()
                    .filter(Objects::nonNull)
                    .toList();
        } else if (game.getPlanets().contains(EronousPlanetService.CANTRIS_ID)) {
            return EronousPlanetService.resolveCantrisScoringOrder(game);
        }
        return game.getActionPhaseTurnOrder();
    }

    public static void handleStatusPhaseMiddle(Game game) {
        Player vaden = Helper.getPlayerFromAbility(game, "binding_debts");
        if (vaden != null) {
            for (Player p2 : vaden.getAbilityNeighbours()) {
                if (p2.getTg() > 0 && vaden.getDebtTokenCount(p2.getColor(), Constants.VADEN_DEBT_POOL) > 0) {
                    String msg = p2.getRepresentationUnfogged()
                            + ", you have the opportunity to pay off **Binding Debts** here."
                            + " You may pay 1 trade good to get 2 debt tokens forgiven, from the \"Shark Loans\" pool.";
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green("bindingDebtsRes_" + vaden.getFaction(), "Pay 1 Trade Good"));
                    buttons.add(Buttons.red("deleteButtons", "Stay Indebted"));
                    MessageHelper.sendMessageToChannelWithButtons(p2.getCardsInfoThread(), msg, buttons);
                }
            }
        }
        MonumentsPoKButtonHandler.sendSpireOfIxthButtons(game);

        for (Player player : game.getRealPlayers()) {
            List<String> pns = new ArrayList<>(player.getPromissoryNotesInPlayArea());
            for (String pn : pns) {
                Player pnOwner = game.getPNOwner(pn);
                if (pnOwner == null || !pnOwner.isRealPlayer()) {
                    continue;
                }
                PromissoryNoteModel pnModel = Mapper.getPromissoryNotes().get(pn);
                if (pnModel.getText().contains("eturn this card")
                        && (pnModel.getText().contains("start of the status phase")
                                || pnModel.getText().contains("beginning of the status phase"))) {
                    player.removePromissoryNote(pn);
                    pnOwner.setPromissoryNote(pn);
                    PromissoryNoteHelper.sendPromissoryNoteInfo(game, pnOwner, false);
                    PromissoryNoteHelper.sendPromissoryNoteInfo(game, player, false);
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            "_" + pnModel.getName() + "_ has been returned to " + pnOwner.getRepresentationNoPing()
                                    + ".");
                }
            }
            if (player.hasTech("dsauguy") && player.getTg() > 2) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged()
                                + ", you may use the button to pay 3 trade goods and get a technology, using _Sentient Datapool_.",
                        List.of(Buttons.GET_A_TECH, Buttons.DONE_DELETE_BUTTONS));
            }

            if (player.hasTech("dsaugug")) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged()
                                + ", this is a reminder that you can score an additional public objective instead of a secret objective due to your Psychographics.");
            }
            if (player.hasTech("tf-sentientdatapool") && player.getTg() > 3) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged()
                                + ", you may use the button to pay 4 trade goods and get an ability, using _Sentient Datapool_.",
                        List.of(
                                Buttons.green("drawSingularNewSpliceCard_ability_sentient", "Pay 4tg for Ability"),
                                Buttons.DONE_DELETE_BUTTONS));
            }
            Leader playerLeader = player.getLeader("kyrohero").orElse(null);
            if (player.hasLeader("kyrohero")
                    && player.getLeaderByID("kyrohero").isPresent()
                    && playerLeader != null
                    && !playerLeader.isLocked()) {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green("kyroHeroInitiation", "Play Kyro Hero"));
                buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        player.getRepresentation()
                                + ", a reminder this is the window to play Speygh, the Kyro hero. You may use the buttons to start the process.",
                        buttons);
            }

            if (player.getRelics() != null && (player.hasRelic("emphidia") || player.hasRelic("absol_emphidia"))) {
                for (String pl : player.getPlanetsAllianceMode()) {
                    Tile tile = game.getTile(AliasHandler.resolveTile(pl));
                    if (tile == null) {
                        continue;
                    }
                    UnitHolder unitHolder = tile.getUnitHolders().get(pl);
                    if (unitHolder != null
                            && unitHolder.getTokenList() != null
                            && unitHolder.getTokenList().contains("attachment_tombofemphidia.png")) {
                        if (player.hasRelic("emphidia")) {
                            MessageHelper.sendMessageToChannel(
                                    player.getCardsInfoThread(),
                                    player.getRepresentation()
                                            + ", a reminder this is __not__ the window to use _The Crown of Emphidia_."
                                            + " You may purge _The Crown of Emphidia_ in the status homework phase, which is when buttons will appear.");
                        } else {
                            MessageHelper.sendMessageToChannel(
                                    player.getCardsInfoThread(),
                                    player.getRepresentation()
                                            + ", a reminder this is the window to use _The Crown of Emphidia_.");
                            MessageHelper.sendMessageToChannelWithButtons(
                                    player.getCardsInfoThread(),
                                    player.getRepresentation()
                                            + ", you may use these buttons to resolve _The Crown of Emphidia_.",
                                    ButtonHelper.getCrownButtons());
                        }
                    }
                }
            }
        }

        List<String> missedFollows = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            String ms2 = StartTurnService.getMissedSCFollowsText(game, p2);
            if (ms2 != null && !"".equalsIgnoreCase(ms2)) {
                if (batchesStatusNotices(game)) {
                    missedFollows.add(ms2);
                } else {
                    MessageHelper.sendMessageToChannel(p2.getCorrectChannel(), ms2);
                }
            }

            Button editSummary = RoundSummaryHelper.editSummaryButton(game, p2, game.getRound());
            String endOfRoundMessage = p2.getRepresentation();
            endOfRoundMessage +=
                    ", you may write down your end of round thoughts, to be shared at the end of the game.";
            endOfRoundMessage +=
                    " Good things to share are highlights, plots, current relations with neighbors, or really anything you want (or nothing).";
            MessageHelper.sendMessageToChannelWithButton(p2.getCardsInfoThread(), endOfRoundMessage, editSummary);

            Player obsidian = Helper.getPlayerFromAbility(game, "marionettes");
            if (obsidian != null
                    && obsidian.getPuppetedFactionsForPlot("seethe").contains(p2.getFaction())) {
                String seetheMsg = obsidian.getRepresentation() + ", please destroy one infantry belonging to "
                        + p2.getRepresentation() + ", using _Seethe_.";
                List<Button> removeButtons = ButtonHelperModifyUnits.getRemoveThisTypeOfUnitButton(p2, game, "gf");
                MessageHelper.sendMessageToChannel(obsidian.getCorrectChannel(), seetheMsg, removeButtons);
            }
        }
        if (!missedFollows.isEmpty()) {
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), String.join("\n", missedFollows));
        }

        // Optional abilities
        sendMitosisButtons(game);
        handleMonumentToTheAges(game);
        sendYinCloneButtons(game);
        sendHoldingCompanyButtons(game);
        sendEntropicScarButtons(game);
        sendNeuralParasiteButtons(game);
        SowingReapingService.sendTheSowingButtons(game);
        SowingReapingService.resolveTheReaping(game);

        // Obligatory abilities
        resolveSolFlagship(game);
    }

    public static void sendRemoveBreachButtons(Game game) {
        Predicate<Tile> hasBreach = t -> t.getSpaceUnitHolder().getTokenList().contains(Constants.TOKEN_BREACH_ACTIVE);
        Function<Player, Predicate<Tile>> hasPlayerShips = p -> (t -> FoWHelper.playerHasActualShipsInSystem(p, t));
        for (Player p : game.getRealPlayers()) {
            List<Button> buttons = ButtonHelper.getTilesWithPredicateForAction(
                    p, game, "statusRemoveBreach", hasBreach.and(hasPlayerShips.apply(p)), false);
            if (!buttons.isEmpty()) {
                buttons.add(Buttons.DONE_DELETE_BUTTONS.withLabel("Done removing"));
                String msg = p.getRepresentation()
                        + ", you may remove active Breaches from systems that contain your ships.";
                MessageHelper.sendMessageToChannelWithButtons(p.getCorrectChannel(), msg, buttons);
            }
        }
    }

    private static void sendNeuralParasiteButtons(Game game) {
        for (Player player : game.getRealPlayers()) {
            boolean hasFrankenFirmParasite = game.isFrankenGame() && player.hasTech("parasite-firm_y");
            boolean hasBaseFirmParasite = !game.isFrankenGame() && player.hasTech("parasite-firm");

            if (hasFrankenFirmParasite || hasBaseFirmParasite) {
                Tile home = player.getHomeSystemTile();
                if (home != null) {
                    List<Button> buttons = new ArrayList<>();
                    String infantryAmount = hasFrankenFirmParasite ? "4gf" : "gf";
                    for (Planet planet : home.getPlanetUnitHolders()) {
                        String id = player.factionButtonChecker() + "placeOneNDone_skipbuild_" + infantryAmount + "_"
                                + planet.getName();
                        String label = Helper.getUnitHolderRepresentation(home, planet.getName(), game, player);
                        buttons.add(Buttons.green(id, label, PlanetEmojis.getPlanetEmoji(planet.getName())));
                    }
                    String parasiteAlias = hasFrankenFirmParasite ? "parasite-firm_y" : "parasite-firm";
                    TechnologyModel parasiteModel = Mapper.getTech(parasiteAlias);
                    String parasiteMsg = player.getRepresentationUnfogged() + ", a reminder to do "
                            + parasiteModel.getNameRepresentation() + ".";
                    MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), parasiteMsg, buttons);
                }
            }

            if (game.isFrankenGame()
                    && player.hasTech("parasite-obs_y")
                    && TeHelperTechs.playerHasInfantryOnMap(game, player)) {
                List<Button> buttons = TeHelperTechs.neuralParasiteButtons(game, player);
                if (!buttons.isEmpty()) {
                    TechnologyModel parasiteModel = Mapper.getTech("parasite-obs_y");
                    String parasiteMsg = player.getRepresentationUnfogged() + ", a reminder to do "
                            + parasiteModel.getNameRepresentation() + ".";
                    MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), parasiteMsg, buttons);
                }
            }
        }
    }

    private static void sendMitosisButtons(Game game) {
        Player arborec = Helper.getPlayerFromAbility(game, "mitosis");
        if (arborec == null) return;

        String mitosisMessage = arborec.getRepresentationUnfogged() + ", a reminder to do **Mitosis**.";
        MessageHelper.sendMessageToChannelWithButtons(
                arborec.getCardsInfoThread(), mitosisMessage, ButtonHelperAbilities.getMitosisOptions(game, arborec));
    }

    private static void sendYinCloneButtons(Game game) {
        for (Player player : game.getRealPlayers()) {
            if (player.getStasisInfantry() > 0 && player.hasUnit("tf-yinclone")) {
                if (!ButtonHelper.getPlaceStatusInfButtons(game, player).isEmpty()) {
                    List<Button> buttons = ButtonHelper.getPlaceStatusInfButtons(game, player);
                    String msg = player.getRepresentation() + ", please use these buttons to revive infantry. You have "
                            + player.getStasisInfantry() + " infantry left to revive.";
                    MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
                } else {
                    String msg = player.getRepresentation() + ", you had infantry II to be revived, but";
                    msg += " the bot couldn't find any planets you control in your home system to place them on";
                    msg += ", so per the rules they now disappear into the ether.";
                    MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
                    player.setStasisInfantry(0);
                }
            }
        }
    }

    private static void handleMonumentToTheAges(Game game) {
        if (!game.isMonumentToTheAgesMode()) {
            return;
        }
        Player neutral = game.getNeutral();
        for (Tile tile : game.getTileMap().values()) {
            for (Planet planet : tile.getPlanetUnitHolders()) {
                if (planet.getUnitCount(UnitType.Spacedock, neutral) > 0) {

                    int remaining = game.changeCommsOnPlanet(1, planet.getName());

                    String msg = "A commodity was placed upon the Monument to the Ages at " + planet.getName() + ".";
                    // TODO FOG LEAK: unconditionally reveals this planet's identity/location to
                    // game.getMainGameChannel()
                    // even in FoW games, regardless of what any player has actually explored. Should route through a
                    // fog-aware channel helper (e.g. GMService/FoWHelper) when game.isFowMode().
                    MessageHelper.sendMessageToChannel(game.getMainGameChannel(), msg);
                    if (remaining % 3 == 0) {
                        String msg2 = "The Monument to the Ages on the planet of "
                                + Helper.getPlanetRepresentation(planet.getName(), game)
                                + " has reached a multiple of 3 commodities, so the owner has earned a VP!";
                        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), msg2);
                        String customPOName = "Monument on " + Helper.getPlanetName(planet.getName());
                        int vp = 1;
                        if (game.getCustomPublicVP().containsKey(customPOName)) {
                            vp = game.getCustomPublicVP().get(customPOName) + 1;
                            game.removeCustomPO(customPOName);
                        }
                        Player p1 = neutral;
                        for (Player p : game.getRealPlayers()) {
                            if (p.getPlanets().contains(planet.getName())) {
                                p1 = p;
                                break;
                            }
                        }
                        Integer poIndex = game.addCustomPO(customPOName, vp);
                        game.scorePublicObjective(p1.getUserID(), poIndex);
                        Helper.checkEndGame(game, p1);
                    }
                }
            }
        }
    }

    private static void sendEntropicScarButtons(Game game) {
        Map<Player, Integer> scars = new HashMap<>();
        for (Tile t : game.getTileMap().values()) {
            boolean isAurelionSystem = t.getSpaceUnitHolder().getUnitKeys().stream()
                    .anyMatch(unitKey -> unitKey.unitType() == UnitType.Aurelion);
            if (t.isScar() || isAurelionSystem) {
                for (Player p : game.getRealPlayers()) {
                    if (Tile.tileHasPlayerShips(p).test(t)) {
                        scars.put(p, scars.getOrDefault(p, 0) + 1);
                    }
                }
            }
        }
        for (Map.Entry<Player, Integer> entry : scars.entrySet()) {
            Player player = entry.getKey();
            List<String> factionTechs = EntropicScarService.getAvailableTechnologies(game, player);
            List<Button> buttons = new ArrayList<>(factionTechs.stream()
                    .map(tech -> {
                        TechnologyModel model = Mapper.getTech(tech);
                        return Buttons.green(
                                player.factionButtonChecker() + "entropicScar_" + tech,
                                model.getName(),
                                model.getCondensedReqsEmojis(true));
                    })
                    .toList());
            buttons.add(Buttons.DONE_DELETE_BUTTONS.withLabel("No Thanks"));

            int ccs = player.getStrategicCC();
            int techs = buttons.size() - 1;
            for (int i = 0; i < entry.getValue(); i++) {
                if (game.isTwilightsFallMode() && (techs == 0 || i > techs - 1)) {
                    if (player.hasRelicReady("emelpar") || player.hasRelicReady("absol_emelpar")) {
                        MessageHelper.sendMessageToChannel(
                                player.getCorrectChannel(),
                                player.getRepresentationUnfogged()
                                        + ", you have ships in an Entropic Scar anomaly. However, you have no faction technologies left to gain."
                                        + " _Scepter of Emelpar_ has been exhausted and you have been given +2 command tokens in your strategy pool.");
                        player.setStrategicCC(player.getStrategicCC() + 2);
                        player.addExhaustedRelic("emelpar");
                        player.addExhaustedRelic("absol_emelpar");
                    } else if (player.getStrategicCC() > 0) {
                        MessageHelper.sendMessageToChannel(
                                player.getCorrectChannel(),
                                player.getRepresentationUnfogged()
                                        + ", you have ships in an Entropic Scar anomaly. However, you have no faction technologies left to gain."
                                        + " You have been given net +1 command tokens in your strategy pool.");
                        player.setStrategicCC(player.getStrategicCC() + 1);
                        ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, null, "Entropic Scar");
                    }
                    continue;
                }
                if (i > techs - 1) {
                    continue;
                }
                String scarMessage = player.getRepresentationUnfogged()
                        + " You have ships in an Entropic Scar anomaly. You may use these buttons to spend a token from your strategy pool to gain one of your faction technologies.";
                scarMessage += "You currently have " + StringHelper.pluralize(ccs, "command token")
                        + " in your strategy pool.";
                if (player.hasRelicReady("emelpar") || player.hasRelicReady("absol_emelpar"))
                    scarMessage += "You also have the _" + RelicHelper.sillySpelling()
                            + "_ available to exhaust (this will be spent first).";

                if (i > 0) scarMessage = "Get another one!";
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), scarMessage, buttons);
            }
        }
    }

    private static void sendHoldingCompanyButtons(Game game) {
        Player veldyr = Helper.getPlayerFromAbility(game, "holding_company");
        if (veldyr == null) return;

        ButtonHelperFactionSpecific.offerHoldingCompanyButtons(veldyr, game);
    }

    private static void resolveSolFlagship(Game game) {
        for (Player player : game.getRealPlayers()) {
            if (!ValefarZService.hasFlagshipAbility(game, player, "sol_flagship")) continue;

            String colorID = Mapper.getColorID(player.getColor());
            UnitKey infKey = Mapper.getUnitKey("gf", colorID);
            for (Tile tile : game.getTileMap().values()) {
                for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
                    if (!unitHolder.hasUnits()) continue;
                    if (unitHolder.getUnitCount(UnitType.Flagship, colorID) > 0) {
                        unitHolder.addUnit(infKey, 1);
                        String genesisMessage = player.getRepresentationUnfogged()
                                + ", 1 infantry was added to the space area of the Genesis (the Sol flagship) automatically.";
                        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), genesisMessage);
                    }
                }
            }
        }
    }

    private static void offerEdynCommanderDrawPrivately(Game game) {
        for (Player player : game.getRealPlayers()) {
            if (!game.playerHasLeaderUnlockedOrAlliance(player, "edyncommander")
                    || player.getPrivateChannel() == null) {
                continue;
            }
            List<Button> buttons = List.of(
                    Buttons.gray(
                            player.factionButtonChecker() + "edynCommanderSODraw",
                            "Draw Secret Objective Instead of Scoring Public Objective",
                            FactionEmojis.edyn),
                    Buttons.DONE_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getPrivateChannel(),
                    player.getRepresentationUnfogged()
                            + ", you may use Kadryn, the Edyn commander, to draw a secret objective instead of scoring a public objective.",
                    buttons);
        }
    }

    private static List<Button> getScoreObjectiveButtons(Game game) {
        return getScoreObjectiveButtons(game, "");
    }

    public static List<Button> getScoreObjectiveButtons(Game game, String prefix) {
        Map<String, Integer> revealedPublicObjectives = game.getRevealedPublicObjectives();
        Map<String, String> publicObjectivesState1 = Mapper.getPublicObjectivesStage1();
        Map<String, String> publicObjectivesState2 = Mapper.getPublicObjectivesStage2();
        Map<String, Integer> customPublicVP = game.getCustomPublicVP();
        List<Button> poButtons = new ArrayList<>();
        List<Button> poButtons1 = new ArrayList<>();
        List<Button> poButtons2 = new ArrayList<>();
        List<Button> poButtonsCustom = new ArrayList<>();
        int poStatus;
        for (Map.Entry<String, Integer> objective : revealedPublicObjectives.entrySet()) {
            String key = objective.getKey();
            String poName = publicObjectivesState1.get(key);
            poStatus = 0;
            if (poName == null) {
                poName = publicObjectivesState2.get(key);
                poStatus = 1;
            }
            if (poName == null) {
                Integer integer = customPublicVP.get(key);
                if (integer != null
                        && !key.toLowerCase().contains("custodian")
                        && !key.toLowerCase().contains("imperial")
                        && !key.contains("Shard of the Throne")
                        && !key.contains("Seed of an")
                        && !key.contains("Mutiny")
                        && !key.contains("Stellar Atomics")
                        && !key.contains("(Plotted)")
                        && !key.contains("Crown of Emphidia")
                        && !key.contains(Constants.VOICE_OF_THE_COUNCIL_PO)) {
                    poName = key;
                    poStatus = 2;
                }
            }
            if (poName != null) {
                Integer value = objective.getValue();
                Button objectiveButton;
                if (poStatus == 0) { // Stage 1 Objectives
                    objectiveButton = Buttons.green(
                            prefix + Constants.PO_SCORING + value, "(" + value + ") " + poName, CardEmojis.Public1alt);
                    poButtons1.add(objectiveButton);
                } else if (poStatus == 1) { // Stage 2 Objectives
                    objectiveButton = Buttons.blue(
                            prefix + Constants.PO_SCORING + value, "(" + value + ") " + poName, CardEmojis.Public2alt);
                    poButtons2.add(objectiveButton);
                } else { // Other Objectives
                    objectiveButton = Buttons.gray(prefix + Constants.PO_SCORING + value, "(" + value + ") " + poName);
                    poButtonsCustom.add(objectiveButton);
                }
            }
        }

        poButtons.addAll(poButtons1);
        poButtons.addAll(poButtons2);
        poButtons.addAll(poButtonsCustom);
        for (Player player : game.getRealPlayers()) {
            if (game.playerHasLeaderUnlockedOrAlliance(player, "edyncommander") && !game.isFowMode()) {
                poButtons.add(Buttons.gray(
                        "edynCommanderSODraw",
                        "Draw Secret Objective Instead of Scoring Public Objective",
                        FactionEmojis.edyn));
                break;
            }
        }
        poButtons.removeIf(Objects::isNull);
        return poButtons;
    }

    public static void poScoring(
            ButtonInteractionEvent event, Player player, String buttonID, Game game, MessageChannel privateChannel) {
        if (!"true".equalsIgnoreCase(game.getStoredValue("forcedScoringOrder"))) {
            String poID = buttonID.replace(Constants.PO_SCORING, "");
            try {
                int poIndex = Integer.parseInt(poID);
                ScorePublicObjectiveService.scorePO(event, game, player, poIndex);
                ReactionService.addReaction(event, game, player);
                if (!game.getStoredValue("newStatusScoringMode").isEmpty() && event != null) {
                    String msg = "Please score objectives.";
                    msg += "\n" + Helper.getNewStatusScoringRepresentation(game);
                    event.getMessage().editMessage(msg).queue(Consumers.nop(), BotLogger::catchRestError);
                }
            } catch (Exception e) {
                if (event != null) {
                    BotLogger.error(new LogOrigin(event, player), "Could not parse PO ID: " + poID, e);
                    event.getChannel()
                            .sendMessage("Could not parse public objective ID: " + poID + ". Please score manually.")
                            .queue(Consumers.nop(), BotLogger::catchRestError);
                } else {
                    BotLogger.error("Hm", e);
                }
            }
            return;
        }
        String key2 = "queueToScorePOs";
        String key3 = "potentialScorePOBlockers";
        String key3b = "potentialScoreSOBlockers";
        String message;
        for (Player player2 : getPlayersInScoringOrder(game)) {
            if (player2 == player) {
                if (game.getStoredValue(key2).contains(player.getFaction() + "*")) {
                    game.setStoredValue(key2, game.getStoredValue(key2).replace(player.getFaction() + "*", ""));
                }

                String poID = buttonID.replace(Constants.PO_SCORING, "");
                int poIndex = Integer.parseInt(poID);
                ScorePublicObjectiveService.scorePO(event, game, player, poIndex);
                ReactionService.addReaction(event, game, player);
                if (game.getStoredValue(key3).contains(player.getFaction() + "*")) {
                    game.setStoredValue(key3, game.getStoredValue(key3).replace(player.getFaction() + "*", ""));
                    if (!game.getStoredValue(key3b).contains(player.getFaction() + "*")) {
                        Helper.resolvePOScoringQueue(game, event);
                    }
                }
                break;
            }
            if (game.getStoredValue(key3).contains(player2.getFaction() + "*")
                    || game.getStoredValue(key3b).contains(player2.getFaction() + "*")) {
                message = " has been queued to score a public objective. ";
                if (!game.isFowMode()) {
                    message += player2.getRepresentationUnfogged() + " is the one the game is currently waiting on.";
                }
                if (FoWHelper.isFogQol01(game)) {
                    GMService.logPlayerActivity(
                            game,
                            player2,
                            player2.getRepresentationNoPing() + " is blocking the public objective scoring queue.");
                }
                String poID = buttonID.replace(Constants.PO_SCORING, "");
                try {
                    int poIndex = Integer.parseInt(poID);
                    if (!"action".equalsIgnoreCase(game.getPhaseOfGame())) {
                        game.setStoredValue(player.getFaction() + "round" + game.getRound() + "PO", "Queued");
                        FowScoringStatusService.refresh(game, player);
                    }
                    game.setStoredValue(player.getFaction() + "queuedPOScore", "" + poIndex);
                } catch (Exception e) {
                    BotLogger.error(new LogOrigin(event, player), "Could not parse PO ID: " + poID, e);
                    event.getChannel()
                            .sendMessage("Could not parse public objective ID: " + poID + ". Please score manually.")
                            .queue(Consumers.nop(), BotLogger::catchRestError);
                }
                game.setStoredValue(key2, game.getStoredValue(key2) + player.getFaction() + "*");
                ReactionService.addReaction(event, game, player, message);
                break;
            }
        }
        if (!game.getStoredValue("newStatusScoringMode").isEmpty()
                && !"action".equalsIgnoreCase(game.getPhaseOfGame())
                && event != null
                && !game.isFowMode()) {
            String msg = "Please score objectives.";
            msg += "\n" + Helper.getNewStatusScoringRepresentation(game);
            event.getMessage().editMessage(msg).queue(Consumers.nop(), BotLogger::catchRestError);
        }
        if ("action".equalsIgnoreCase(game.getPhaseOfGame()) && event != null) {
            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    public static void soScoreFromHand(
            ButtonInteractionEvent event,
            String buttonID,
            Game game,
            Player player,
            MessageChannel privateChannel,
            MessageChannel mainGameChannel,
            MessageChannel actionsChannel) {
        String soID = buttonID.replace(Constants.SO_SCORE_FROM_HAND, "");
        MessageChannel channel;
        if (game.isFowMode()) {
            channel = privateChannel;
        } else if (game.isCommunityMode() && game.getMainGameChannel() != null) {
            channel = mainGameChannel;
        } else {
            channel = actionsChannel;
        }
        if (channel != null) {
            int soIndex2 = Integer.parseInt(soID);
            // String phase = "action";
            if (player.getSecret(soIndex2) != null
                    && "status".equalsIgnoreCase(player.getSecret(soIndex2).getPhase())
                    && "true".equalsIgnoreCase(game.getStoredValue("forcedScoringOrder"))) {
                String key2 = "queueToScoreSOs";
                String key3 = "potentialScoreSOBlockers";
                String key3b = "potentialScorePOBlockers";
                String message;
                for (Player player2 : getPlayersInScoringOrder(game)) {
                    if (player2 == player) {
                        int soIndex = Integer.parseInt(soID);
                        SecretObjectiveHelper.scoreSO(event, game, player, soIndex, channel);
                        if (game.getStoredValue(key2).contains(player.getFaction() + "*")) {
                            game.setStoredValue(key2, game.getStoredValue(key2).replace(player.getFaction() + "*", ""));
                        }
                        if (game.getStoredValue(key3).contains(player.getFaction() + "*")) {
                            if (LunariumLeaderHandler.isHeroActive(player)) {
                                LunariumLeaderHandler.offerDoneScoringSecretsButton(game, player);
                            } else {
                                game.setStoredValue(
                                        key3, game.getStoredValue(key3).replace(player.getFaction() + "*", ""));
                                if (!game.getStoredValue(key3b).contains(player.getFaction() + "*")) {
                                    Helper.resolvePOScoringQueue(game, event);
                                }
                            }
                        }

                        break;
                    }
                    if (game.getStoredValue(key3).contains(player2.getFaction() + "*")
                            || game.getStoredValue(key3b).contains(player2.getFaction() + "*")) {
                        message = player.getRepresentation() + " has been queued to score a secret objective. ";
                        if (!game.isFowMode()) {
                            message += player2.getRepresentationUnfogged()
                                    + " is the one the game is currently waiting on.";
                        }
                        if (FoWHelper.isFogQol01(game)) {
                            GMService.logPlayerActivity(
                                    game,
                                    player2,
                                    player2.getRepresentationNoPing()
                                            + " is blocking the secret objective scoring queue.");
                        }
                        if (!"action".equalsIgnoreCase(game.getPhaseOfGame())) {
                            game.setStoredValue(player.getFaction() + "round" + game.getRound() + "SO", "Queued");
                            FowScoringStatusService.refresh(game, player);
                        }
                        MessageHelper.sendMessageToChannel(channel, message);
                        int soIndex = Integer.parseInt(soID);
                        game.setStoredValue(player.getFaction() + "queuedSOScore", "" + soIndex);
                        game.setStoredValue(key2, game.getStoredValue(key2) + player.getFaction() + "*");
                        break;
                    }
                }
            } else {
                try {
                    int soIndex = Integer.parseInt(soID);
                    SecretObjectiveHelper.scoreSO(event, game, player, soIndex, channel);
                } catch (Exception e) {
                    BotLogger.error(new LogOrigin(event, player), "Could not parse SO ID: " + soID, e);
                    event.getChannel()
                            .sendMessage("Could not parse secret objective ID: " + soID + ". Please score manually.")
                            .queue(Consumers.nop(), BotLogger::catchRestError);
                    return;
                }
            }
        } else {
            if (event != null) {
                event.getChannel()
                        .sendMessage("Could not find channel to play card. Please ping Bothelper.")
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
        }
        ButtonHelper.deleteMessage(event);
        ReactionCheckService.checkForAllReactions(event, game);
    }

    public static boolean isStatusScoring(Game game) {
        return "statusScoring".equalsIgnoreCase(game.getPhaseOfGame());
    }

    /** Stages the score into the status-scoring draft when one is open, else commits a top-level event. */
    public static void recordObjectiveScored(Game game, Player player, String objectiveId, String category) {
        if (isStatusScoring(game)
                && GameEventDraft.stage(
                        game, new GameSubEvent.ObjectiveScored(player.getFaction(), objectiveId, category))) {
            return;
        }
        GameEventService.commit(
                game, GameEventType.OBJECTIVE_SCORED, player, Map.of("objectiveId", objectiveId, "category", category));
    }

    /**
     * Commits the staged scoring sub-events as one STATUS_SCORING event. Safe to call from any status-scoring exit
     * path: no-op outside the statusScoring phase (so it never drains an unrelated tactical draft) or when nothing
     * was staged.
     */
    public static void commitStatusScoringEvent(Game game) {
        if (!isStatusScoring(game)) {
            return;
        }
        KaloraAbilityHandler.resolveStatusPhaseScoring(game);
        List<GameSubEvent> subEvents = GameEventDraft.drain(game);
        if (subEvents.isEmpty()) {
            return;
        }
        GameEventService.commit(
                game, GameEventType.STATUS_SCORING, null, Map.of("subEvents", GameEventDraft.toJsonNode(subEvents)));
    }
}
