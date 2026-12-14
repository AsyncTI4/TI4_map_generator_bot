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
import ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament.PlotCardsService;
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
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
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
import ti4.service.objectives.CustomObjective;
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

    private static final String NOT_SCORING_PUBLIC = "status.scoring.notScoringPublic";
    private static final String NOT_SCORING_SECRET = "status.scoring.notScoringSecret";

    private static String text(Msg msg, SupportedLanguage lang, Game game) {
        return Texts.getBean().render(msg, lang, game);
    }

    private static Msg withPlayer(String key, Player player, PlayerForm form) {
        return Msg.of(key).with("player", Arg.player(player, form));
    }

    private static void sendToCardsInfo(Game game, Player player, Msg msg) {
        MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), msg, Lang.of(player), game);
    }

    private static void sendToCardsInfo(Game game, Player player, Msg msg, List<Button> buttons) {
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, Lang.of(player), game, buttons);
    }

    public static void announceStatusPhase(Game game) {
        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), Msg.of("status.allPassed"), game);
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
                    if (ButtonHelperHeroes.isToldarHeroObjective(game, obbie)) {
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
            SupportedLanguage lang = Lang.of(player);
            if (!buttons.isEmpty() && Helper.canPlayerScorePOs(game, player)) {
                buttons.add(Buttons.declineDeleteButtons(lang));
                sendToCardsInfo(
                        game,
                        player,
                        withPlayer("status.preScore.public.prompt", player, PlayerForm.REPRESENTATION),
                        buttons);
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
                buttons.add(Buttons.declineDeleteButtons(lang));
                sendToCardsInfo(
                        game,
                        player,
                        withPlayer("status.preScore.secret.prompt", player, PlayerForm.REPRESENTATION),
                        buttons);
            } else {
                var userSettings = UserSettingsManager.get(player.getUserID());
                if (userSettings.getSandbagPref().contains("bot")) {
                    buttons.add(Buttons.gray("sandbagPref_manual", Msg.of("status.sandbag.manual.button"), lang));
                    buttons.add(Buttons.gray("deleteButtons", Msg.of("status.sandbag.keep.button"), lang));
                    sendToCardsInfo(
                            game,
                            player,
                            withPlayer("status.sandbag.botDecides", player, PlayerForm.REPRESENTATION_NO_PING),
                            buttons);
                } else {
                    buttons.add(Buttons.green("sandbagPref_bot", Msg.of("status.sandbag.bot.button"), lang));
                    buttons.add(Buttons.gray("deleteButtons", Msg.of("status.sandbag.keep.button"), lang));
                    sendToCardsInfo(
                            game,
                            player,
                            withPlayer("status.sandbag.manualDecides", player, PlayerForm.REPRESENTATION_NO_PING),
                            buttons);
                }
            }
            if (player.hasLeaderUnlocked("ralnelhero")) {
                if (game.getStoredValue("ralnelHero").isEmpty()) {
                    List<Button> ralnelHeroButtons = new ArrayList<>();
                    ralnelHeroButtons.add(Buttons.blue(
                            "resolvePreassignment_ralnelHero", Msg.of("turn.start.ralNelHero.preset.button"), lang));
                    ralnelHeroButtons.add(Buttons.deleteButtons(lang));
                    sendToCardsInfo(game, player, Msg.of("status.preScore.ralNelHero.prompt"), ralnelHeroButtons);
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
        KaloraAbilityHandler.firstToScoreMessage(game);
        GameEventService.commit(game, GameEventType.PHASE_STARTED, null, Map.of("phase", "status"));
        PlayerAreaWarningService.warnAllPlayers(game);
        GameEventDraft.open(game);
        game.setStoredValue("startTimeOfRound" + game.getRound() + "StatusScoring", System.currentTimeMillis() + "");
        GMService.logActivity(
                game,
                Texts.getBean()
                        .render(
                                Msg.of("status.window.log.StatusScoring").with("round", game.getRound()),
                                Lang.of(game),
                                game),
                true);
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
                MessageHelper.sendMessageToCorrectChannel(
                        player,
                        withPlayer("status.start.geneticResearch", player, PlayerForm.UNFOGGED)
                                .with("tradeGoods", Arg.count(maxNum)));
            }
            SupportedLanguage channelLang = Lang.forCorrectChannel(player);
            if (player.hasTech("tf-radicaladvancement")) {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "radicalAdvancementStart",
                        Msg.of("status.start.radicalAdvancement.button"),
                        channelLang));
                buttons.add(Buttons.red(
                        player.factionButtonChecker() + "deleteButtons", Msg.of("common.decline.button"), channelLang));
                MessageHelper.sendMessageToCorrectChannelWithButtons(
                        player,
                        withPlayer("status.start.radicalAdvancement.offer", player, PlayerForm.UNFOGGED),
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
                MessageHelper.sendMessageToCorrectChannelWithButtons(
                        player,
                        withPlayer("status.start.radicalAdvancement.choose", player, PlayerForm.UNFOGGED),
                        buttons);
            }
            if (player.getPromissoryNotes().containsKey("dspnuyda")
                    && !player.getPromissoryNotesOwned().contains("dspnuyda")) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        player.getRepresentationUnfogged()
                                + Texts.getBean().render(Msg.of("status.window.eerie"), Lang.of(game), game));
            }
            if (player.hasAbility("ignorant_discoveries") && player.getStrategicCC() > 0) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentation()
                                + Texts.getBean().render(Msg.of("status.window.ignorant"), Lang.of(game), game),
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
        SupportedLanguage gameLang = Lang.of(game);
        if (game.isZealousOrthodoxyMode()
                || (game.getHighestScore() + 4 > game.getVp() && !game.isCivilizedSocietyMode())) {
            game.setStoredValue("forcedScoringOrder", "true");
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.red(
                    "turnOffForcedScoring", Msg.of("status.start.forcedScoringOrder.off.button"), gameLang));
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    Msg.of("status.start.forcedScoringOrder").with("ping", Arg.raw(game.getPing())),
                    gameLang,
                    game,
                    buttons);
            for (Player player : getPlayersInScoringOrder(game)) {
                game.setStoredValue(key3, game.getStoredValue(key3) + player.getFaction() + "*");
                game.setStoredValue(key3b, game.getStoredValue(key3b) + player.getFaction() + "*");
            }
        }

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
                    if (ButtonHelperHeroes.isToldarHeroObjective(game, obbie)) {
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
                sendToCardsInfo(
                        game,
                        player,
                        publicScoringReminder(
                                player, scorables, canScorePublicObjectives, scarTechnologyCouldEnableScoring));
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
                    sendToCardsInfo(
                            game,
                            player,
                            withPlayer("status.scoring.secret.reminder", player, PlayerForm.REPRESENTATION)
                                    .with("count", Arg.count(count))
                                    .with("objectives", Arg.raw(message3a.toString())));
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
                    sendToCardsInfo(
                            game, player, withPlayer("status.scoring.secret.none", player, PlayerForm.REPRESENTATION));
                }
            }
            if (Helper.checkEndGame(game, player)) {
                break;
            }
            ActionCardHelper.sendPlotCardInfo(game, player);
        }
        sendNotScoringSummary(game, notScoringPublic, notScoringSecret);

        List<Button> poButtons = getScoreObjectiveButtons(game);
        Button noPOScoring = Buttons.red(Constants.PO_NO_SCORING, Msg.of("status.scoring.noPublic.button"), gameLang);
        Button noSOScoring = Buttons.red(Constants.SO_NO_SCORING, Msg.of("status.scoring.noSecret.button"), gameLang);
        Button scoreAnObjective =
                Buttons.blue("get_so_score_buttons", Msg.of("status.scoring.scoreSecret.button"), gameLang);
        poButtons.add(noPOScoring);
        poButtons.add(scoreAnObjective);
        poButtons.add(noSOScoring);
        if (!game.getStoredValue("newStatusScoringMode").isEmpty() && !game.isFowMode()) {
            poButtons.add(
                    Buttons.gray("refreshStatusSummary", Msg.of("status.scoring.refreshSummary.button"), gameLang));
        }

        if (game.getActionCards().size() > 130) {
            Player hacan = game.getPlayerFromColorOrFaction("hacan");
            if (hacan != null
                    && !ButtonHelper.getButtonsToSwitchWithAllianceMembers(hacan, game, false)
                            .isEmpty()) {
                poButtons.add(Buttons.gray("getSwapButtons_", Msg.of("status.scoring.swap.button"), gameLang));
            }
        }
        poButtons.removeIf(Objects::isNull);
        String messageText =
                text(Msg.of("status.scoring.prompt").with("ping", Arg.raw(game.getPing())), gameLang, game);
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

    private static Msg publicScoringReminder(
            Player player,
            List<String> scorables,
            boolean canScorePublicObjectives,
            boolean scarTechnologyCouldEnableScoring) {
        if (scarTechnologyCouldEnableScoring) {
            return withPlayer("status.scoring.public.afterScar", player, PlayerForm.REPRESENTATION);
        }
        if (scorables.isEmpty()) {
            return withPlayer("status.scoring.public.none", player, PlayerForm.REPRESENTATION);
        }
        if (!canScorePublicObjectives) {
            return withPlayer("status.scoring.public.noHomeSystem", player, PlayerForm.REPRESENTATION);
        }
        return withPlayer("status.scoring.public.reminder", player, PlayerForm.REPRESENTATION)
                .with("count", Arg.count(scorables.size()))
                .with("objectives", Arg.raw(String.join("\n", scorables)));
    }

    private static void announceNotScoring(Game game, Player player, List<Player> batch, String key) {
        if (!batchesStatusNotices(game)) {
            MessageHelper.sendMessageToCorrectChannel(player, withPlayer(key, player, PlayerForm.REPRESENTATION));
            return;
        }
        batch.add(player);
    }

    // TODO: batching would also spare any big non-fog game a line per player; megagame-only until agreed upstream.
    static boolean batchesStatusNotices(Game game) {
        return MegagameGroupService.hasTagOutsideFog(game);
    }

    private static void sendNotScoringSummary(Game game, List<Player> notScoringPublic, List<Player> notScoringSecret) {
        String summary = notScoringSummary(namesOf(notScoringPublic), namesOf(notScoringSecret), Lang.of(game), game);
        if (!summary.isEmpty()) {
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), summary);
        }
    }

    private static List<String> namesOf(List<Player> players) {
        return players.stream().map(Player::getRepresentationNoPing).toList();
    }

    static String notScoringSummary(
            List<String> notScoringPublic, List<String> notScoringSecret, SupportedLanguage lang, Game game) {
        List<String> lines = new ArrayList<>();
        if (!notScoringPublic.isEmpty()) {
            lines.add(text(
                    Msg.of("status.scoring.notScoringPublic.summary")
                            .with("players", Arg.raw(String.join(", ", notScoringPublic))),
                    lang,
                    game));
        }
        if (!notScoringSecret.isEmpty()) {
            lines.add(text(
                    Msg.of("status.scoring.notScoringSecret.summary")
                            .with("players", Arg.raw(String.join(", ", notScoringSecret))),
                    lang,
                    game));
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
                            + Texts.getBean().render(Msg.of("status.window.debts"), Lang.of(game), game)
                            + " " + Texts.getBean().render(Msg.of("status.window.loans"), Lang.of(game), game);
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green(
                            "bindingDebtsRes_" + vaden.getFaction(),
                            Msg.of("status.window.pay.button"),
                            Lang.of(game)));
                    buttons.add(Buttons.red("deleteButtons", Msg.of("status.window.stay.button"), Lang.of(game)));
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
                if (pnModel.returnsAtStartOfStatusPhase()) {
                    player.removePromissoryNote(pn);
                    pnOwner.setPromissoryNote(pn);
                    PromissoryNoteHelper.sendPromissoryNoteInfo(game, pnOwner, false);
                    PromissoryNoteHelper.sendPromissoryNoteInfo(game, player, false);
                    MessageHelper.sendMessageToCorrectChannel(
                            player,
                            Msg.of("status.middle.promissoryReturned")
                                    .with("note", Arg.raw(pnModel.getName()))
                                    .with("owner", Arg.player(pnOwner, PlayerForm.REPRESENTATION_NO_PING)));
                }
            }
            SupportedLanguage channelLang = Lang.forCorrectChannel(player);
            if (player.hasTech("dsauguy") && player.getTg() > 2) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged()
                                + Texts.getBean().render(Msg.of("status.window.datapool"), Lang.of(game), game),
                        List.of(Buttons.GET_A_TECH, Buttons.DONE_DELETE_BUTTONS));
            }

            if (player.hasTech("dsaugug")) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged()
                                + Texts.getBean().render(Msg.of("status.window.psychographics"), Lang.of(game), game));
            }
            if (player.hasTech("tf-sentientdatapool") && player.getTg() > 3) {
                MessageHelper.sendMessageToCorrectChannelWithButtons(
                        player,
                        withPlayer("status.middle.sentientDatapool.ability", player, PlayerForm.UNFOGGED),
                        List.of(
                                Buttons.green(
                                        "drawSingularNewSpliceCard_ability_sentient",
                                        Msg.of("status.middle.sentientDatapool.ability.button"),
                                        channelLang),
                                Buttons.doneDeleteButtons(channelLang)));
            }
            Leader playerLeader = player.getLeader("kyrohero").orElse(null);
            if (player.hasLeader("kyrohero")
                    && player.getLeaderByID("kyrohero").isPresent()
                    && playerLeader != null
                    && !playerLeader.isLocked()) {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green("kyroHeroInitiation", Msg.of("status.window.kyro.button"), Lang.of(game)));
                buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        player.getRepresentation()
                                + Texts.getBean().render(Msg.of("status.window.kyro"), Lang.of(game), game),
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
                            sendToCardsInfo(
                                    game,
                                    player,
                                    withPlayer("status.middle.crown.notYet", player, PlayerForm.REPRESENTATION));
                        } else {
                            sendToCardsInfo(
                                    game,
                                    player,
                                    withPlayer("status.middle.crown.window", player, PlayerForm.REPRESENTATION));
                            sendToCardsInfo(
                                    game,
                                    player,
                                    withPlayer("status.middle.crown.resolve", player, PlayerForm.REPRESENTATION),
                                    ButtonHelper.getCrownButtons(Lang.of(game)));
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
            sendToCardsInfo(
                    game,
                    p2,
                    withPlayer("status.middle.endOfRoundThoughts", p2, PlayerForm.REPRESENTATION),
                    List.of(editSummary));

            PlotCardsService.resolveSeetheAtStatusPhase(game, p2);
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
                buttons.add(Buttons.gray(
                        "deleteButtons",
                        Msg.of("status.middle.removeBreaches.done.button"),
                        Lang.forCorrectChannel(p)));
                MessageHelper.sendMessageToCorrectChannelWithButtons(
                        p, withPlayer("status.middle.removeBreaches", p, PlayerForm.REPRESENTATION), buttons);
            }
        }
    }

    private static void sendNeuralParasiteButtons(Game game) {
        for (Player player : game.getRealPlayers()) {
            if (player.hasTech("parasite-firm")) {
                Tile home = player.getHomeSystemTile();
                if (home != null) {
                    List<Button> buttons = new ArrayList<>();
                    for (Planet planet : home.getPlanetUnitHolders()) {
                        String id = player.factionButtonChecker() + "placeOneNDone_skipbuild_gf_" + planet.getName();
                        String label = Helper.getUnitHolderRepresentation(home, planet.getName(), game, player);
                        buttons.add(Buttons.green(id, label, PlanetEmojis.getPlanetEmoji(planet.getName())));
                    }
                    TechnologyModel parasiteModel = Mapper.getTech("parasite-firm");
                    MessageHelper.sendMessageToCorrectChannelWithButtons(
                            player,
                            withPlayer("status.middle.neuralParasite", player, PlayerForm.UNFOGGED)
                                    .with("tech", Arg.raw(parasiteModel.getNameRepresentation())),
                            buttons);
                }
            }
        }
    }

    private static void sendMitosisButtons(Game game) {
        Player arborec = Helper.getPlayerFromAbility(game, "mitosis");
        if (arborec == null) return;

        sendToCardsInfo(
                game,
                arborec,
                withPlayer("status.middle.mitosis", arborec, PlayerForm.UNFOGGED),
                ButtonHelperAbilities.getMitosisOptions(game, arborec));
    }

    private static void sendYinCloneButtons(Game game) {
        for (Player player : game.getRealPlayers()) {
            if (player.getStasisInfantry() > 0 && player.hasUnit("tf-yinclone")) {
                if (!ButtonHelper.getPlaceStatusInfButtons(game, player).isEmpty()) {
                    List<Button> buttons = ButtonHelper.getPlaceStatusInfButtons(game, player);
                    MessageHelper.sendMessageToCorrectChannelWithButtons(
                            player,
                            withPlayer("status.middle.yinClone.revive", player, PlayerForm.REPRESENTATION)
                                    .with("count", Arg.count(player.getStasisInfantry())),
                            buttons);
                } else {
                    MessageHelper.sendMessageToCorrectChannel(
                            player, withPlayer("status.middle.yinClone.lost", player, PlayerForm.REPRESENTATION));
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
            buttons.add(
                    Buttons.gray("deleteButtons", Msg.of("common.noThanks.button"), Lang.forCorrectChannel(player)));

            int ccs = player.getStrategicCC();
            int techs = buttons.size() - 1;
            for (int i = 0; i < entry.getValue(); i++) {
                if (game.isTwilightsFallMode() && (techs == 0 || i > techs - 1)) {
                    if (player.hasRelicReady("emelpar") || player.hasRelicReady("absol_emelpar")) {
                        MessageHelper.sendMessageToCorrectChannel(
                                player, withPlayer("status.middle.entropicScar.emelpar", player, PlayerForm.UNFOGGED));
                        player.setStrategicCC(player.getStrategicCC() + 2);
                        player.addExhaustedRelic("emelpar");
                        player.addExhaustedRelic("absol_emelpar");
                    } else if (player.getStrategicCC() > 0) {
                        MessageHelper.sendMessageToCorrectChannel(
                                player,
                                withPlayer("status.middle.entropicScar.commandToken", player, PlayerForm.UNFOGGED));
                        player.setStrategicCC(player.getStrategicCC() + 1);
                        ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, null, "Entropic Scar");
                    }
                    continue;
                }
                if (i > techs - 1) {
                    continue;
                }
                boolean emelparReady = player.hasRelicReady("emelpar") || player.hasRelicReady("absol_emelpar");
                Msg scarMessage = i > 0
                        ? Msg.of("status.middle.entropicScar.another")
                        : withPlayer("status.middle.entropicScar.offer", player, PlayerForm.UNFOGGED)
                                .with("tokens", Arg.count(ccs))
                                .with("relic", Arg.raw(emelparReady ? RelicHelper.sillySpelling() : "none"));
                MessageHelper.sendMessageToCorrectChannelWithButtons(player, scarMessage, buttons);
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
                        MessageHelper.sendMessageToCorrectChannel(
                                player, withPlayer("status.middle.solFlagship", player, PlayerForm.UNFOGGED));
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
                            Msg.of("status.window.drawInstead.button"),
                            Lang.of(game),
                            FactionEmojis.edyn),
                    Buttons.DONE_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getPrivateChannel(),
                    player.getRepresentationUnfogged()
                            + Texts.getBean().render(Msg.of("status.window.kadryn"), Lang.of(game), game),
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
                String englishName = CustomObjective.englishName(key);
                if (integer != null
                        && !englishName.toLowerCase().contains("custodian")
                        && !englishName.toLowerCase().contains("imperial")
                        && !englishName.contains(CustomObjective.SHARD_OF_THE_THRONE.legacyName())
                        && !englishName.contains("Seed of an")
                        && !englishName.contains("Mutiny")
                        && !englishName.contains(CustomObjective.STELLAR_ATOMICS.legacyName())
                        && !englishName.contains("(Plotted)")
                        && !englishName.contains("Crown of Emphidia")
                        && !englishName.contains(CustomObjective.VOICE_OF_THE_COUNCIL.legacyName())) {
                    poName = englishName;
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
                        Msg.of("status.window.drawInstead.button"),
                        Lang.of(game),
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
                    event.getMessage()
                            .editMessage(scoringPromptWithSummary(game))
                            .queue(Consumers.nop(), BotLogger::catchRestError);
                }
            } catch (Exception e) {
                if (event != null) {
                    BotLogger.error(new LogOrigin(event, player), "Could not parse PO ID: " + poID, e);
                    event.getChannel()
                            .sendMessage(parseFailed("status.scoring.parseFailed.public", poID, event, game))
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
                message = " " + Texts.getBean().render(Msg.of("status.window.queued"), Lang.of(game), game) + " ";
                if (!game.isFowMode()) {
                    message += player2.getRepresentationUnfogged() + " "
                            + Texts.getBean().render(Msg.of("status.window.waiting"), Lang.of(game), game);
                }
                if (FoWHelper.isFogQol01(game)) {
                    GMService.logPlayerActivity(
                            game,
                            player2,
                            player2.getRepresentationNoPing() + " "
                                    + Texts.getBean()
                                            .render(Msg.of("status.window.blockingPublic"), Lang.of(game), game));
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
                            .sendMessage(parseFailed("status.scoring.parseFailed.public", poID, event, game))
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
            event.getMessage()
                    .editMessage(scoringPromptWithSummary(game))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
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
                        SupportedLanguage lang = Lang.forCorrectChannel(player);
                        message = text(
                                withPlayer("status.scoring.secretQueued", player, PlayerForm.REPRESENTATION),
                                lang,
                                game);
                        if (!game.isFowMode()) {
                            message += text(
                                    withPlayer("status.scoring.waitingOn", player2, PlayerForm.UNFOGGED), lang, game);
                        }
                        if (FoWHelper.isFogQol01(game)) {
                            GMService.logPlayerActivity(
                                    game,
                                    player2,
                                    player2.getRepresentationNoPing() + " "
                                            + Texts.getBean()
                                                    .render(
                                                            Msg.of("status.window.blockingSecret"),
                                                            Lang.of(game),
                                                            game));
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
                            .sendMessage(parseFailed("status.scoring.parseFailed.secret", soID, event, game))
                            .queue(Consumers.nop(), BotLogger::catchRestError);
                    return;
                }
            }
        } else {
            if (event != null) {
                event.getChannel()
                        .sendMessage(text(Msg.of("status.scoring.noChannel"), Lang.of(event, game), game))
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
        }
        ButtonHelper.deleteMessage(event);
        ReactionCheckService.checkForAllReactions(event, game);
    }

    public static String scoringPromptWithSummary(Game game) {
        return text(Msg.of("status.scoring.promptShort"), Lang.of(game), game) + "\n"
                + Helper.getNewStatusScoringRepresentation(game);
    }

    private static String parseFailed(String key, String id, GenericInteractionCreateEvent event, Game game) {
        return text(Msg.of(key).with("id", Arg.raw(id)), Lang.of(event, game), game);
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
        List<GameSubEvent> subEvents = GameEventDraft.drain(game);
        KaloraAbilityHandler.resolveStatusPhaseScoring(game, subEvents);
        if (subEvents.isEmpty()) {
            return;
        }
        GameEventService.commit(
                game, GameEventType.STATUS_SCORING, null, Map.of("subEvents", GameEventDraft.toJsonNode(subEvents)));
    }
}
