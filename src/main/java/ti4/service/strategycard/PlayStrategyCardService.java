package ti4.service.strategycard;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.requests.restaction.ThreadChannelAction;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.AdministrativeExemptionLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.BeansRelicHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.verydith.VerydithPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.verydith.VerydithTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa.OnyxxaAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa.OnyxxaTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament.PlotCardsService;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ActionCardTargets;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperActionCards;
import ti4.helpers.ButtonHelperSCs;
import ti4.helpers.Constants;
import ti4.helpers.CryypterHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.RandomHelper;
import ti4.helpers.RelicHelper;
import ti4.helpers.Units;
import ti4.helpers.thundersedge.TeHelperTechs;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.GameMessageManager;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.StrategyCardModel;
import ti4.model.metadata.AutoPingMetadataManager;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.breakthrough.MindsieveService;
import ti4.service.breakthrough.StoneEmbraceService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.PlanetEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.UnitEmojis;
import ti4.service.fow.FowAutoDeclineService;
import ti4.service.fow.RiftSetModeService;
import ti4.service.game.SpeakerService;
import ti4.service.leader.agent.modules.MahactAgent;
import ti4.service.megagame.MegagameFactionRoles;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.megagame.MegagameImperialQueue;
import ti4.service.megagame.MegagameScOverviewService;
import ti4.service.megagame.MegagameScThreads;
import ti4.service.objectives.CustomObjective;
import ti4.service.objectives.ScorePublicObjectiveService;
import ti4.service.turn.EndTurnService;
import ti4.service.turn.StartTurnService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.settings.users.UserSettingsManager;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;
import ti4.spring.service.gameevent.TurnActionLog;

@UtilityClass
public class PlayStrategyCardService {

    public static void playSC(
            GenericInteractionCreateEvent event,
            Integer scToPlay,
            Game game,
            MessageChannel mainGameChannel,
            Player player) {
        playSC(event, scToPlay, game, mainGameChannel, player, false, false);
    }

    public static void playSC(
            GenericInteractionCreateEvent event,
            Integer scToPlay,
            Game game,
            MessageChannel mainGameChannel,
            Player player,
            boolean winnuHero,
            boolean isOverrule) {
        playSC(
                event,
                scToPlay,
                game,
                mainGameChannel,
                player,
                winnuHero,
                isOverrule,
                isOverrule ? StrategyCardPlayKind.OVERRULED : StrategyCardPlayKind.PLAYED);
    }

    public static void playSC(
            GenericInteractionCreateEvent event,
            Integer scToPlay,
            Game game,
            MessageChannel mainGameChannel,
            Player player,
            boolean winnuHero,
            boolean isOverrule,
            StrategyCardPlayKind playKind) {
        String stratCardName = Helper.getSCName(scToPlay, game);
        StrategyCardModel scModel =
                game.getStrategyCardModelByInitiative(scToPlay).orElse(null);
        boolean scGroups = MegagameGroupService.isActive(game);
        SupportedLanguage lang = Lang.of(game);
        SupportedLanguage turnLang = Lang.forCorrectChannel(player);
        String turnCardName = scModel == null ? stratCardName : scModel.localizedName(turnLang);
        Texts texts = Texts.getBean();
        if (game.getPlayedSCs().contains(scToPlay) && !winnuHero) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), StrategyCardPlayMessages.alreadyPlayed(turnCardName), turnLang, game);
            return;
        }

        // HANDLE COUP
        if (!winnuHero && !isOverrule && game.getStoredValue("Coup").contains("_" + scToPlay)) {
            for (Player p2 : game.getRealPlayers()) {
                if (game.getStoredValue("Coup").contains(p2.getFaction())
                        && p2.getPlayableActionCards().contains("coup")) {
                    if (p2 == player) {
                        continue;
                    }
                    ActionCardHelper.playAC(event, game, p2, "coup", game.getMainGameChannel());
                    ActionCardTargets.record(game, "Coup d'Etat", p2, player);
                    List<Button> systemButtons = StartTurnService.getStartOfTurnButtons(player, game, true, event);
                    game.setJustPlayedComponentAC(true);
                    MessageHelper.sendTurnButtonsToChannel(
                            event.getMessageChannel(),
                            StrategyCardPlayMessages.coupEndTurnPrompt(turnCardName),
                            turnLang,
                            game,
                            systemButtons);
                    game.setStoredValue("Coup", "");
                    MessageHelper.sendMessageToCorrectChannel(
                            player, StrategyCardPlayMessages.coupNotice(player, turnCardName));
                    return;
                }
            }
        }

        game.setStoredValue(
                "currentActionSummary" + player.getFaction(),
                game.getStoredValue("currentActionSummary" + player.getFaction()) + " played "
                        + game.getSCEmojiWordRepresentation(scToPlay));
        if (!winnuHero && !isOverrule) {
            XyrixBreakthroughHandler.offerStrategicAction(game, player, scToPlay, false);
        }
        ThurvialiAbilityHandler.clearCelestialEnvoysUsed(game);

        String cardRepresentation = scModel == null
                ? game.getSCEmojiWordRepresentation(scToPlay)
                : scModel.getEmojiWordRepresentation(lang);
        StringBuilder message = new StringBuilder(texts.render(
                        StrategyCardPlayMessages.header(cardRepresentation, playKind, player, game.isFowMode()),
                        lang,
                        game))
                .append("\n\n");

        MessageCreateBuilder baseMessageObject = new MessageCreateBuilder();

        List<Player> playersToFollow = isOverrule ? Collections.emptyList() : game.getRealPlayers();
        String separatePing = "";
        if (!isOverrule) {
            StringBuilder gamePing = new StringBuilder(game.getPing());
            if (!"All".equals(scModel.getGroup().orElse(""))
                    && ("pbd1000".equalsIgnoreCase(game.getName()) || "pbd100two".equalsIgnoreCase(game.getName()))) {
                playersToFollow = new ArrayList<>();
                String num = scToPlay + "";
                num = num.substring(num.length() - 1);
                gamePing = new StringBuilder();
                for (Player p2 : game.getRealPlayers()) {
                    for (Integer sc : p2.getSCs()) {
                        String num2 = sc + "";
                        num2 = num2.substring(num2.length() - 1);
                        if (num2.equalsIgnoreCase(num) || "0".equalsIgnoreCase(num) || "0".equalsIgnoreCase(num2)) {
                            gamePing.append(gamePing.isEmpty() ? "" : ", ").append(p2.getRepresentation());
                            playersToFollow.add(p2);
                        }
                    }
                }
            }

            if (scGroups) {
                playersToFollow = MegagameGroupService.groupMembersForSc(game, scToPlay);
                gamePing = new StringBuilder(MegagameFactionRoles.ping(game, playersToFollow));
            }

            String pingRequest =
                    texts.render(StrategyCardPlayMessages.chooseWithButtons(gamePing.toString()), lang, game);
            String plainRequest = texts.render(StrategyCardPlayMessages.chooseWithButtons(), lang, game);
            if (winnuHero || gamePing.isEmpty()) {
                message.append(plainRequest);
            } else if (message.length() + pingRequest.length() <= Message.MAX_CONTENT_LENGTH) {
                message.append(pingRequest);
            } else {
                separatePing = gamePing.toString();
                message.append(plainRequest);
            }

            if (!winnuHero) {
                for (Player player2 : playersToFollow) {
                    player2.removeFollowedSC(scToPlay);
                    player2.getCardsInfoThread(); // force thread to open if closed
                }
                if (scGroups) {
                    for (Player outsider : MegagameGroupService.outsidersOfScGroup(game, scToPlay)) {
                        outsider.addFollowedSC(scToPlay);
                    }
                }

                game.setSCPlayed(scToPlay, Boolean.TRUE);
                if (scGroups) {
                    MegagameScOverviewService.update(
                            game,
                            texts.render(
                                    StrategyCardPlayMessages.groupOverview(scModel.localizedName(lang), player),
                                    lang,
                                    game));
                }
                if (game.getPhaseOfGame().contains("action")) {
                    TurnActionLog.record(game, TurnActionLog.STRATEGIC);
                }
                GameEventService.commit(
                        game, GameEventType.SC_PLAYED, player, Map.of("scNumber", scToPlay, "scName", stratCardName));
                BeansRelicHandler.offerTemporalDissidence(game, player, scToPlay);
                scoreMaterCalyxaSovereignCrown(event, game, player, scModel);
                if (!sendStrategyCardImage(mainGameChannel, scModel, lang)) {
                    baseMessageObject.addEmbeds(scModel.getRepresentationEmbed(false, lang));
                }
            }
        }

        baseMessageObject.addContent(message.toString());

        // GET BUTTONS
        List<Button> scButtons = new ArrayList<>(getSCButtons(scToPlay, game, winnuHero, isOverrule, player, lang));
        if (isOverrule || winnuHero) {
            removeFollowButtons(scButtons);
        }
        if ("br5trade".equals(scModel.getId())) {
            scButtons.add(BRTradeStrategyCardService.getPlaceOrMoveStationButton(player));
        }
        if (isOverrule) {
            String ffcc = player.factionButtonChecker();
            scButtons.replaceAll(button -> {
                String id = button.getCustomId();
                if (id != null && !id.startsWith(ffcc)) {
                    return button.withCustomId(ffcc + id);
                }
                return button;
            });
        } else {
            Player propagationPlayer = Helper.getPlayerFromAbility(game, "propagation");
            if (propagationPlayer != null && scModel.usesAutomationForSCID("pok7technology") && !game.isFowMode()) {
                scButtons.add(Buttons.gray(
                        propagationPlayer.factionButtonChecker() + "nekroFollowTech",
                        Msg.of("scs.followWith.nekroPropagation.button"),
                        lang,
                        FactionEmojis.Nekro));
            }

            Player zealousPlayer = Helper.getPlayerFromAbility(game, "zealousds");
            if (zealousPlayer != null && scModel.usesAutomationForSCID("tf6") && !game.isFowMode()) {
                scButtons.add(Buttons.gray(
                        zealousPlayer.factionButtonChecker() + "primaryOfWarfare",
                        Msg.of("scs.actions.zealous.button"),
                        lang,
                        zealousPlayer.getFactionEmoji()));
            }

            Player titansMechPlayer = Helper.getPlayerFromUnit(game, "titans_mech");
            if (titansMechPlayer != null) {
                boolean shouldAddTitansMechDeployButton = allowsTitansMechDeploy(game, scModel) && !game.isFowMode();
                if (shouldAddTitansMechDeployButton) {
                    scButtons.add(titansMechDeployButton(titansMechPlayer, lang));
                }
            }

            if (FoWHelper.isFogQol01(game)) {
                offerFactionFollowButtonsPrivately(game, scModel);
            }

            scButtons.add(
                    Buttons.gray("requestAllFollow_" + scToPlay, Msg.of("scs.play.requestAllFollow.button"), lang));
        }

        // set the action rows
        baseMessageObject.addComponents(ButtonHelper.turnButtonListIntoActionRowList(scButtons));
        if (!game.isTwilightsFallMode() || (scToPlay != 6 && scToPlay != 2 && scToPlay != 7)) {
            AutoPingMetadataManager.setupQuickPing(game.getName());
        }
        sendPingWithoutCuttingMentions(game.getMainGameChannel(), separatePing);
        sendAndHandleMessageResponse(baseMessageObject.build(), game, player, event, scToPlay, scModel, scButtons);

        // Trade Primary
        if (scModel.usesAutomationForSCID("pok5trade")
                && !OnyxxaAbilityHandler.isDetachmentCard(game, player, scToPlay)) {
            TradeStrategyCardService.doPrimary(game, event, player);
        }

        // Politics Assign Speaker Buttons
        if (scModel.usesAutomationForSCID("pok3politics") || scModel.usesAutomationForSCID("cryypter_3")) {
            game.setStoredValue("hasntSetSpeaker", "waiting");
            List<Button> assignSpeakerActionRow = getPoliticsAssignSpeakerButtons(game, player);
            MessageHelper.sendMessageToCorrectChannelWithButtons(
                    player,
                    StrategyCardPlayMessages.politicsChooseSpeaker(player, MiscEmojis.SpeakerToken),
                    assignSpeakerActionRow);
            if (ButtonHelper.isLawInPlay(game, "sanctions") && !game.isAbsolMode()) {
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(), StrategyCardPlayMessages.executiveSanctionsReminder(), game);
            }
            if (player.isNpc()) {
                SpeakerService.assignSpeaker(null, player, player.getFaction(), game);
            }
        }

        if (scModel.usesAutomationForSCID("tf7")
                || scModel.usesAutomationForSCID("tf2")
                || scModel.usesAutomationForSCID("tf6")) {
            for (Player p : game.getRealPlayers()) {
                ButtonHelperActionCards.checkForPlayingSpliceCards(game, p);
            }
        }

        // Handle Kyro Hero
        if (scToPlay == ButtonHelper.getKyroHeroSC(game)
                && !player.getFaction().equalsIgnoreCase(game.getStoredValue("kyroHeroPlayer"))) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("scs.reminder.kyro").with("player", player.getRepresentation()),
                                    lang,
                                    game));
        }

        // Politics Agenda Draw Buttons
        if (scModel.usesAutomationForSCID("pok3politics") || scModel.usesAutomationForSCID("cryypter_3")) {
            SupportedLanguage playerChannelLang = Lang.forCorrectChannel(player);
            Button draw2Agenda = Buttons.green(
                    player.factionButtonChecker() + "drawAgenda_2",
                    Msg.of("scs.politics.drawAgendas.button"),
                    playerChannelLang,
                    CardEmojis.Agenda);
            if (!game.isTwilightsFallMode()) {
                MessageHelper.sendMessageToCorrectChannelWithButtons(
                        player, StrategyCardPlayMessages.politicsDrawAgendas(player), List.of(draw2Agenda));
            }
        }

        // Cryypter's Additional Look at Top Agenda Buttons
        if (scModel.usesAutomationForSCID("cryypter_3")) {
            String lookAtTopMessage = Texts.getBean()
                    .render(Msg.of("scs.reminder.agendas").with("player", player.getRepresentation()), lang, game);
            Button draw2Agenda = Buttons.green(
                    player.factionButtonChecker() + "agendaLookAt[count:2][lookAtBottom:false]",
                    Msg.of("scs.actions.agendas.button"),
                    lang,
                    CardEmojis.Agenda);
            MessageHelper.sendMessageToChannelWithButton(player.getCorrectChannel(), lookAtTopMessage, draw2Agenda);
        }

        // Red Tape Diplomacy
        if (scToPlay == 2 && game.isRedTapeMode()) {
            ButtonHelper.offerRedTapeButtons(game, player);
        }

        if (scToPlay == 9 && RiftSetModeService.isActive(game)) {
            RiftSetModeService.resolveSacrifice(event, game, player);
        }
        if (player.hasTech("planesplitter-obs")) {
            TeHelperTechs.initializePlanesplitterStep1(game, player);
        }

        if (!isOverrule && scModel.usesAutomationForSCID("pok5trade")) {
            List<Button> forceRefresh = ButtonHelper.getForcedRefreshButtons(game, player, playersToFollow);
            MessageHelper.sendMessageToCorrectChannelWithButtons(
                    player, StrategyCardPlayMessages.tradeForceReplenish(player), forceRefresh);

            for (Player p2 : playersToFollow) {
                if (!game.isTwilightsFallMode() && !p2.getPromissoryNotes().containsKey(p2.getColor() + "_ta")) {
                    MessageHelper.sendMessageToPlayerCardsInfoThread(
                            p2, StrategyCardPlayMessages.tradeOwnAgreementElsewhere(p2));
                    for (Player p3 : game.getRealPlayers()) {
                        if (p2 == p3) {
                            continue;
                        }
                        if (p3.getPromissoryNotes().containsKey(p2.getColor() + "_ta")) {
                            MessageHelper.sendMessageToPlayerCardsInfoThread(
                                    p3, StrategyCardPlayMessages.tradeHoldAgreement(p3, p2.getColor(), p3 == player));
                        }
                    }
                }
            }
        }

        if (scModel.usesAutomationForSCID("tf6")) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    StrategyCardPlayMessages.twilightsFallWarfareNote(game.getPing()),
                    lang,
                    game);
        }

        PlotCardsService.resolveEnervate(event, game, player, scModel, scToPlay);
        if (scModel.usesAutomationForSCID("pok7technology") && !winnuHero && !isOverrule) {
            for (Player player3 : game.getRealPlayers()) {
                if (IsPlayerElectedService.isPlayerElected(game, player3, "minister_sciences")) {
                    MessageHelper.sendMessageToPlayerCardsInfoThread(
                            player3, StrategyCardPlayMessages.ministerOfSciences(player3));
                }
            }
        }

        if (!scModel.usesAutomationForSCID("pok1leadership") && !winnuHero && !isOverrule) {
            for (Player sacrificialPlayer : playersToFollow) {
                if (OnyxxaTechHandler.hasSacrificialCommand(sacrificialPlayer)) {
                    OnyxxaTechHandler.serveSacrificialCommandButtons(game, sacrificialPlayer, scToPlay);
                }
            }
            String sillySpelling = RelicHelper.sillySpelling();
            Button cognitiveParallax =
                    Buttons.green("thardentiag_follow_" + scToPlay, Msg.of("scs.actions.parallax.button"), lang);
            Button alexandria =
                    Buttons.green("alexandria_follow_" + scToPlay, Msg.of("scs.actions.indexing.button"), lang);
            for (Player player3 : playersToFollow) {
                if (player3 == player) {
                    continue;
                }
                if (IsPlayerElectedService.isPlayerElected(game, player3, "tk-endorse")) {
                    MessageHelper.sendMessageToChannel(
                            player3.getCardsInfoThread(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("scs.follow.offer.endorse")
                                                    .with("player", player3.getRepresentationUnfogged())
                                                    .with("card", stratCardName),
                                            Lang.of(player3),
                                            game));
                    continue;
                }

                MindsieveService.serveMindsieveButtons(game, player3, scToPlay);
                StoneEmbraceService.serveStoneEmbraceButtons(game, player3, scToPlay);
                SupportedLanguage followerLang = Lang.of(player3);
                List<Button> empNMahButtons = new ArrayList<>();
                Button deleteB = Buttons.deleteButtons(lang);
                empNMahButtons.add(deleteB);
                if (player3.hasRelic("emelpar") && !player3.getExhaustedRelics().contains("emelpar")) {
                    empNMahButtons.addFirst(Buttons.red(
                            "scepterE_follow_" + scToPlay,
                            Msg.of("scs.followWith.emelpar.button").with("relic", sillySpelling),
                            followerLang));
                    MessageHelper.sendMessageToChannelWithButtons(
                            player3.getCardsInfoThread(),
                            StrategyCardPlayMessages.followWithEmelpar(player3, stratCardName, sillySpelling),
                            followerLang,
                            game,
                            empNMahButtons);
                }
                if (player3.hasTechReady("thardentiag")) {
                    empNMahButtons.addFirst(cognitiveParallax);
                    MessageHelper.sendMessageToChannelWithButtons(
                            player3.getCardsInfoThread(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("scs.follow.offer.cognitive")
                                                    .with("player", player3.getRepresentationUnfogged())
                                                    .with("card", stratCardName),
                                            Lang.of(player3),
                                            game),
                            empNMahButtons);
                }
                if (player3.hasPlanet("alexandria")
                        && !player3.getExhaustedPlanetsAbilities().contains("alexandria")
                        && player3.getTacticalCC() + player3.getFleetCC() + player3.getStrategicCC() > 0) {
                    MessageHelper.sendMessageToChannelWithButtons(
                            player3.getCardsInfoThread(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("scs.follow.offer.iterative")
                                                    .with("player", player3.getRepresentationUnfogged())
                                                    .with("card", stratCardName),
                                            Lang.of(player3),
                                            game),
                            List.of(alexandria, deleteB));
                }
                if (player3.hasUnexhaustedLeader("mahactagent")) {
                    List<Tile> tilesWithPrimaryPlayersCC = ButtonHelper.getTilesWithYourCC(player, game, event);
                    boolean primaryPlayerHasAnyCCInPlay = !tilesWithPrimaryPlayersCC.isEmpty();
                    boolean primaryPlayerHasExactlyOneCCInPlay = tilesWithPrimaryPlayersCC.size() == 1;
                    boolean nothingToRemove = !primaryPlayerHasAnyCCInPlay
                            || scModel.usesAutomationForSCID("pok6warfare") && primaryPlayerHasExactlyOneCCInPlay;
                    if (nothingToRemove && !game.isFowMode()) {
                        continue;
                    }
                    empNMahButtons.addFirst(MahactAgent.followButton(player3, scToPlay));
                    MessageHelper.sendMessageToChannelWithButtons(
                            player3.getCardsInfoThread(),
                            StrategyCardPlayMessages.followWithMahactAgent(
                                    player3,
                                    stratCardName,
                                    player3.hasUnexhaustedLeader("yssarilagent"),
                                    player.hasUnexhaustedLeader("yssarilagent")),
                            followerLang,
                            game,
                            empNMahButtons);
                }
            }
        }

        List<Button> conclusionButtons = new ArrayList<>();
        conclusionButtons.add(ButtonHelper.getEndTurnButton(game, player));
        conclusionButtons.add(Buttons.red(
                player.factionButtonChecker() + "doAnotherAction",
                Msg.of("scs.play.doAnotherAction.button"),
                turnLang));

        if (game.isTwilightsFallMode() && (scToPlay == 2 || scToPlay == 6 || scToPlay == 7)) {
            conclusionButtons.add(Buttons.blue(
                    player.factionButtonChecker() + "endTurnWhenSpliceEnds_" + scToPlay,
                    Msg.of("scs.play.endTurnWhenSpliceEnds.button"),
                    turnLang));
        } else {
            conclusionButtons.add(Buttons.red(
                    player.factionButtonChecker() + "endTurnWhenAllReactedTo_" + scToPlay,
                    Msg.of("scs.play.endTurnWhenAllReacted.button"),
                    turnLang));
            if (player.hasTech("fl")) {
                conclusionButtons.add(Buttons.red(
                        player.factionButtonChecker() + "fleetLogWhenAllReactedTo_" + scToPlay,
                        Msg.of("scs.play.fleetLogisticsWhenAllReacted.button"),
                        turnLang));
            }
        }

        if (scToPlay == 2 && "evenfall_sc".equalsIgnoreCase(game.getScSetID())) {
            for (String planet : player.getPlanets()) {
                Tile tile = game.getTileFromPlanet(planet);
                Planet uH = game.getUnitHolderFromPlanet(planet);
                if (tile != null && uH != null && uH.isLegendary()) {
                    List<Button> buttons = new ArrayList<>();
                    for (Player p2 : game.getRealPlayersExcludingThis(player)) {
                        buttons.add(Buttons.gray(
                                player.getFactionCheckerPrefix() + "signalJammingStep4_" + p2.getFaction() + "_"
                                        + tile.getPosition(),
                                p2.getFactionNameOrColor()));
                    }
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            Msg.of("scs.reminder.counter")
                                    .with("player", player.getRepresentation())
                                    .with("system", tile.getRepresentationForButtons()),
                            game,
                            buttons);
                }
            }
        }

        if (scToPlay == 4
                && "evenfall_sc".equalsIgnoreCase(game.getScSetID())
                && ButtonHelper.doesPlayerControlRexOrOpponentHS(player, game)) {
            String warfareDone2 = player.getRepresentationUnfogged()
                    + Texts.getBean().render(Msg.of("scs.follow.evenfall"), Lang.of(game), game);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), warfareDone2);
            for (Tile tile : game.getTileMap().values()) {
                if (tile.isHomeSystem(game)) {
                    for (UnitHolder planet : tile.getPlanetUnitHolders()) {
                        if (player.getPlanets().contains(planet.getName())) {
                            AddUnitService.addUnits(
                                    event,
                                    tile,
                                    game,
                                    player.getColor(),
                                    "3 inf " + planet.getName() + ", mech " + planet.getName());
                        }
                    }
                }
                if (tile.isMecatol(game)) {
                    for (UnitHolder planet : tile.getPlanetUnitHolders()) {
                        if (player.getPlanets().contains(planet.getName())
                                && !"avernus".equalsIgnoreCase(planet.getName())) {
                            AddUnitService.addUnits(
                                    event,
                                    tile,
                                    game,
                                    player.getColor(),
                                    "3 inf " + planet.getName() + ", mech " + planet.getName());
                        }
                    }
                }
            }
        }
        MessageHelper.sendTurnButtonsToChannel(
                event.getMessageChannel(),
                StrategyCardPlayMessages.endTurnOrAnotherAction(),
                turnLang,
                game,
                conclusionButtons);
        if (!game.isHomebrewSCMode()
                && player.hasAbility("grace")
                && !player.getExhaustedAbilities().contains("grace")
                && ButtonHelperAbilities.getGraceButtons(game, player, scToPlay).size() > 2) {
            List<Button> graceButtons = new ArrayList<>();
            graceButtons.add(Buttons.green(
                    player.factionButtonChecker() + "resolveGrace_" + scToPlay,
                    Msg.of("scs.actions.grace.button"),
                    lang));
            graceButtons.add(Buttons.declineDeleteButtons(lang));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("scs.reminder.grace").with("player", player.getRepresentationUnfogged()),
                                    lang,
                                    game),
                    graceButtons);
        }
        OnyxxaAbilityHandler.onStrategyCardPlayed(game, player, scToPlay);
        if (player.hasAbility("matters_of_state")) {
            String message2 = Texts.getBean()
                    .render(
                            Msg.of("scs.reminder.balance").with("player", player.getRepresentationUnfogged()),
                            lang,
                            game);
            List<Button> buttons2 = ButtonHelper.getBalanceButtons(player);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message2, buttons2);
        }
        if (scModel.usesAutomationForSCID("anarchy8")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("scs.reminder.warfare").with("player", player.getRepresentation()),
                    game);
        }
        if (player.ownsPromissoryNote("acq")
                && !scModel.usesAutomationForSCID("pok1leadership")
                && !winnuHero
                && !isOverrule) {
            for (Player player2 : playersToFollow) {
                if (!player2.getPromissoryNotes().isEmpty()) {
                    for (String pn : player2.getPromissoryNotes().keySet()) {
                        if (!player2.ownsPromissoryNote("acq") && "acq".equalsIgnoreCase(pn)) {
                            SupportedLanguage holderLang = Lang.of(player2);
                            List<Button> buttons = new ArrayList<>();
                            buttons.add(Buttons.green(
                                    "winnuPNPlay_" + scToPlay,
                                    Msg.of("scs.followWith.acquiescence.button"),
                                    holderLang));
                            buttons.add(Buttons.declineDeleteButtons(holderLang));
                            MessageHelper.sendMessageToChannelWithButtons(
                                    player2.getCardsInfoThread(),
                                    StrategyCardPlayMessages.followWithAcquiescence(player2),
                                    holderLang,
                                    game,
                                    buttons);
                        }
                    }
                }
            }
        }
        if (player.hasRelicReady("new_moonphase")) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(Msg.of("scs.reminder.moon").with("player", player.getRepresentation()), lang, game),
                    List.of(AeternaAbilityHandler.getNewMoonButton(player), Buttons.declineDeleteButtons(lang)));
        }
        if (player.hasPlayablePromissoryInHand("thpnverydith")) {
            VerydithPromissoryHandler.usePactRenewed(player);
        }
        if (player.hasTechReady("thverydithg")) {
            VerydithTechHandler.getBilateralNexusButton(event, player, game);
        }

        if (player.isNpc()) {
            EndTurnService.endTurnAndUpdateMap(event, game, player);
        }
    }

    private static void scoreMaterCalyxaSovereignCrown(
            GenericInteractionCreateEvent event, Game game, Player player, StrategyCardModel scModel) {
        if (!game.isRefractureMode()
                || !player.getPlanets().contains("matercalyxa")
                || !(scModel.usesAutomationForSCID("pok8imperial") || scModel.usesAutomationForSCID("tf8"))) {
            return;
        }
        Integer objectiveId = game.revealedIndex(CustomObjective.SOVEREIGN_CROWN);
        if (objectiveId == null) {
            objectiveId = game.addCustomPO(CustomObjective.SOVEREIGN_CROWN, 1);
        }
        ScorePublicObjectiveService.scorePO(event, game, player, objectiveId);
    }

    public static String getSCFollowSummary(Game game, int scID, boolean ping) {
        SupportedLanguage lang = Lang.of(game);
        Texts texts = Texts.getBean();
        StringBuilder followSummary = new StringBuilder(
                        texts.render(StrategyCardPlayMessages.followSummaryHeader(), lang, game))
                .append('\n');
        if (ping) {
            if (!game.getStoredValue("pingedSC" + scID + "_" + game.getRound()).isEmpty()) {
                ping = false;
            } else {
                game.setStoredValue("pingedSC" + scID + "_" + game.getRound(), "yes");
            }
        }
        Player scHolder = game.getPlayerFromSC(scID);
        if (scHolder == null) {
            scHolder = game.getRealPlayers().getFirst();
        }
        List<Player> summaryOrder = MegagameGroupService.isActive(game)
                ? MegagameGroupService.followOrderForSc(game, scID, scHolder)
                : Helper.getSpeakerOrFullPriorityOrderFromPlayer(scHolder, game);
        for (Player p : summaryOrder) {
            String representation = ping ? p.getRepresentation() : p.getRepresentationNoPing();
            var userSettings = UserSettingsManager.get(p.getUserID());
            if (!userSettings.isPrefersStrategyThreadJoining()) {
                representation = p.getRepresentationNoPing();
            }
            if (p.hasFollowedSC(scID)) {
                if (p.getSCs().contains(scID)) {
                    followSummary.append(texts.render(
                            StrategyCardPlayMessages.followSummaryPlayedTheCard(representation), lang, game));
                } else {
                    if (game.getStoredValue("followedSC" + scID + "_" + game.getRound())
                            .contains(p.getFaction())) {
                        followSummary.append(representation).append(" ✅ ");
                    } else {
                        followSummary.append(representation).append(" ❌ ");
                    }
                }

            } else {
                followSummary.append(representation).append("❓");
            }
            followSummary.append("\n");
        }
        return followSummary.toString();
    }

    private static void sendPingWithoutCuttingMentions(MessageChannel channel, String ping) {
        pingMessages(ping).forEach(part -> MessageHelper.sendMessageToChannel(channel, part));
    }

    static List<String> pingMessages(String ping) {
        if (ping.isEmpty()) {
            return List.of();
        }
        return MessageHelper.packBlocksIntoMessages(
                Arrays.asList(ping.split("(?<=[,>] )")), Message.MAX_CONTENT_LENGTH);
    }

    private static void sendAndHandleMessageResponse(
            MessageCreateData toSend,
            Game game,
            Player player,
            GenericInteractionCreateEvent event,
            int scToPlay,
            StrategyCardModel scModel,
            List<Button> scButtons) {
        String stratCardName = Helper.getSCName(scToPlay, game);
        List<Player> playersToReact = new ArrayList<>();
        boolean isDetachmentCard = OnyxxaAbilityHandler.isDetachmentCard(game, player, scToPlay);
        if (!isDetachmentCard) {
            playersToReact.add(player);
            player.addFollowedSC(scToPlay, event);
        }
        boolean isSpecialPbdGame =
                "pbd1000".equalsIgnoreCase(game.getName()) || "pbd100two".equalsIgnoreCase(game.getName());
        if (!game.isFowMode() && !isSpecialPbdGame && !game.isHomebrewSCMode()) {
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player) {
                    continue;
                }
                if (p2.isNpc()) {
                    markPlayerAsAutoFollowing(playersToReact, game, p2, scToPlay, event);
                    continue;
                }
                if (scToPlay == 5) {
                    continue;
                }
                if (lacksStrategyTokensToFollow(game, player, p2, scToPlay, scModel)) {
                    markPlayerAsAutoFollowing(playersToReact, game, p2, scToPlay, event);
                    MessageHelper.sendMessageToPlayerCardsInfoThread(
                            p2, StrategyCardPlayMessages.autoNoFollowNoStrategyTokens(stratCardName));
                } else {
                    if (scToPlay == 6
                            && !p2.hasUnit("ghoti_flagship")
                            && !game.isTwilightsFallMode()
                            && !CheckUnitContainmentService.getTilesContainingPlayersUnits(
                                            game, p2, Units.UnitType.Spacedock)
                                    .contains(p2.getHomeSystemTile())) {
                        markPlayerAsAutoFollowing(playersToReact, game, p2, 6, event);
                        MessageHelper.sendMessageToPlayerCardsInfoThread(
                                p2, StrategyCardPlayMessages.autoNoFollowNoHomeSpaceDock(stratCardName));
                    }
                }
                if (!applyPreDecline(playersToReact, game, p2, scToPlay, stratCardName, event)) {
                    if (scToPlay == 8
                            && p2.getSoScored() == p2.getMaxSOCount()
                            && !game.isTwilightsFallMode()
                            && !game.isSecretsOnlyMode()) {
                        markPlayerAsAutoFollowing(playersToReact, game, p2, 8, event);
                        MessageHelper.sendMessageToPlayerCardsInfoThread(
                                p2,
                                StrategyCardPlayMessages.autoNoFollowAllSecretsScored(stratCardName, p2.getSoScored()));
                    }
                }
            }
        }
        if (FoWHelper.isFogQol01(game) && !isSpecialPbdGame && !game.isHomebrewSCMode() && scToPlay != 5) {
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player || applyPreDecline(playersToReact, game, p2, scToPlay, stratCardName, event)) {
                    continue;
                }
                if (lacksStrategyTokensToFollow(game, player, p2, scToPlay, scModel)) {
                    FowAutoDeclineService.schedule(game, p2, scToPlay);
                }
            }
        }
        for (Player p2 : game.getRealPlayers()) {
            if (!game.getStoredValue("scPlayPingCount" + scToPlay + p2.getFaction())
                    .isEmpty()) {
                game.removeStoredValue("scPlayPingCount" + scToPlay + p2.getFaction());
            }
        }
        int playRound = game.getRound();
        game.getMainGameChannel()
                .sendMessage(toSend)
                .queue(
                        message -> handleScMessageResponse(
                                message,
                                game,
                                player,
                                scToPlay,
                                playRound,
                                scModel,
                                scButtons,
                                playersToReact,
                                isDetachmentCard),
                        BotLogger::catchRestError);
    }

    static boolean sendStrategyCardImage(MessageChannel channel, StrategyCardModel card, SupportedLanguage language) {
        String localizedPath = card.getLocalizedImageFilePath(language);
        if (localizedPath != null) {
            MessageHelper.sendFileToChannel(channel, new File(localizedPath));
            return true;
        }
        if (!card.hasImageFile()) return false;

        MessageHelper.sendMessageToChannel(channel, card.getImageFileUrl());
        return true;
    }

    private static void handleScMessageResponse(
            Message message,
            Game game,
            Player player,
            int scToPlay,
            int playRound,
            StrategyCardModel scModel,
            List<Button> scButtons,
            List<Player> playersToReact,
            boolean isDetachmentCard) {
        boolean scGroups = MegagameGroupService.isActive(game);
        long messageCreationTime = message.getTimeCreated().toInstant().toEpochMilli();
        StrategyCardMessageService.replaceStrategyCardMessage(
                game.getName(), message.getId(), playRound, scToPlay, messageCreationTime);
        if (isDetachmentCard) {
            OnyxxaAbilityHandler.sendDetachmentReminder(game, player, scToPlay);
        }
        for (Player reactingPlayer : playersToReact) {
            Emoji reactionEmoji = Helper.getPlayerReactionEmoji(game, reactingPlayer, message);
            message.addReaction(reactionEmoji).queue(Consumers.nop(), BotLogger::catchRestError);
            GameMessageManager.addReaction(game.getName(), reactingPlayer.getFaction(), message.getId());
        }
        if (scGroups) {
            for (Player outsider : MegagameGroupService.outsidersOfScGroup(game, scToPlay)) {
                GameMessageManager.addReaction(game.getName(), outsider.getFaction(), message.getId());
            }
        }
        if (game.isFowMode()) {
            Emoji reactionEmoji = Helper.getPlayerReactionEmoji(game, player, message);
            MessageHelper.sendPrivateMessageToPlayer(
                    player, game, StrategyCardPlayMessages.fogPlayed(reactionEmoji.getFormatted()));
            return;
        }

        String threadName = StrategyCardThreads.threadName(game.getName(), playRound, scModel);
        if (scGroups) {
            threadName = MegagameScThreads.threadName(threadName, scToPlay);
        }
        SupportedLanguage lang = Lang.of(game);
        Texts texts = Texts.getBean();
        ThreadChannelAction threadChannel = game.getMainGameChannel().createThreadChannel(threadName, message.getId());
        threadChannel = threadChannel.setAutoArchiveDuration(ThreadChannel.AutoArchiveDuration.TIME_24_HOURS);
        threadChannel.queue(m5 -> {
            if (Constants.VERBOSITY_VERBOSE.equals(game.getOutputVerbosity())
                    && player.getSCs().contains(scToPlay)
                    && sendStrategyCardImage(m5, scModel, lang)) {
                if (ShouldPrintFollowOrder(game, scModel)) {
                    List<Player> playersInOrder = getPlayersInFollowOrder(game, player);
                    StringBuilder playerOrder = new StringBuilder(
                                    texts.render(StrategyCardPlayMessages.secondaryOrderHeader(), lang, game))
                            .append('\n');
                    for (int i = 0; i < playersInOrder.size(); i++) {
                        playerOrder.append('`').append(i + 1).append(".` ");
                        if (game.hasFullPriorityTrackMode() && "action".equals(game.getPhaseOfGame())) {
                            int lowestSC = playersInOrder.get(i).getLowestSC();
                            TI4Emoji scEmoji = CardEmojis.getSCFrontFromInteger(lowestSC);
                            playerOrder.append(scEmoji);
                        }
                        playerOrder.append(playersInOrder.get(i).getRepresentationNoPing());
                        if (playersInOrder.get(i).isSpeaker()) {
                            playerOrder.append(MiscEmojis.SpeakerToken);
                        }
                        playerOrder.append('\n');
                    }
                    MessageHelper.sendMessageToChannel(m5, playerOrder.toString());
                }
            }

            if (scModel.usesAutomationForSCID("pok5trade")) {
                Button transaction = Buttons.transaction(lang);
                scButtons.add(transaction);
                scButtons.add(Buttons.green(
                        "sendTradeHolder_tg_" + player.getFaction(), Msg.of("scs.trade.sendTradeGood.button"), lang));
                scButtons.add(Buttons.gray(
                        "sendTradeHolder_debt_" + player.getFaction(), Msg.of("scs.trade.sendDebt.button"), lang));
            }

            MessageHelper.sendMessageToChannelWithButtons(
                    m5, StrategyCardPlayMessages.buttonsWorkInThread(), lang, game, scButtons);
            MessageHelper.sendSCFollowMessageToChannel(m5, getSCFollowSummary(game, scToPlay, false), game, scToPlay);

            if (scModel.usesAutomationForSCID("pok5trade")) {
                if (player.hasAbility("guild_ships")) {
                    MessageHelper.sendMessageToChannel(m5, StrategyCardPlayMessages.tradeGuildShips(), lang, game);
                } else if (player.getPromissoryNotesInPlayArea().contains("convoys")
                        || player.getPromissoryNotesInPlayArea().contains("sigma_trade_convoys")
                        || player.getPromissoryNotesInPlayArea().contains("viability_trade_convoys")) {
                    MessageHelper.sendMessageToChannel(m5, StrategyCardPlayMessages.tradeConvoys(), lang, game);
                } else if (game.isAgeOfCommerceMode()) {
                    MessageHelper.sendMessageToChannel(m5, StrategyCardPlayMessages.tradeAgeOfCommerce(), lang, game);
                } else {
                    StringBuilder neighborsMsg = new StringBuilder(
                            texts.render(StrategyCardPlayMessages.tradeNeighborsHeader(), lang, game));
                    StringBuilder notNeighborsMsg = new StringBuilder(
                            texts.render(StrategyCardPlayMessages.tradeNotNeighborsHeader(), lang, game));
                    boolean anyNeighbours = false;
                    boolean allNeighbours = true;
                    StringBuilder spaceStation = new StringBuilder();
                    for (Player p2 : game.getRealPlayers()) {
                        if (player != p2) {
                            if (player.getNeighbouringPlayers(true).contains(p2)) {
                                neighborsMsg.append(' ').append(p2.getFactionEmoji());
                                anyNeighbours = true;
                            } else {
                                notNeighborsMsg.append(' ').append(p2.getFactionEmoji());
                                allNeighbours = false;
                            }
                            if (p2.hasSpaceStation()) {
                                spaceStation.append(' ').append(p2.getFactionEmoji());
                            }
                        }
                    }
                    if (allNeighbours) {
                        MessageHelper.sendMessageToChannel(
                                m5, StrategyCardPlayMessages.tradeNeighborsWithAll(), lang, game);
                    } else if (!anyNeighbours) {
                        MessageHelper.sendMessageToChannel(
                                m5, StrategyCardPlayMessages.tradeNeighborsWithNone(), lang, game);
                    } else {
                        MessageHelper.sendMessageToChannel(m5, neighborsMsg + "\n" + notNeighborsMsg);
                    }
                    if (player.hasSpaceStation() && !allNeighbours) {
                        MessageHelper.sendMessageToChannel(
                                m5, StrategyCardPlayMessages.tradeSpaceStation(spaceStation.toString()), lang, game);
                    }
                }
            }
        });
    }

    private static boolean allowsTitansMechDeploy(Game game, StrategyCardModel scModel) {
        return (scModel.usesAutomationForSCID("pok4construction")
                        || scModel.usesAutomationForSCID("te4construction")
                        || (game.isMonumentsMode()
                                && (scModel.usesAutomationForSCID("monuments4construction")
                                        || scModel.usesAutomationForSCID("monumentstf4"))))
                && !ButtonHelper.isLawInPlay(game, "articles_war");
    }

    private static void offerFactionFollowButtonsPrivately(Game game, StrategyCardModel scModel) {
        Player zealousPlayer = Helper.getPlayerFromAbility(game, "zealousds");
        if (zealousPlayer != null && scModel.usesAutomationForSCID("tf6")) {
            offerPrivateFollowButton(
                    zealousPlayer,
                    scModel,
                    Buttons.gray(
                            zealousPlayer.factionButtonChecker() + "primaryOfWarfare",
                            Msg.of("scs.actions.zealous.button"),
                            Lang.of(game),
                            zealousPlayer.getFactionEmoji()));
        }
        Player titansMechPlayer = Helper.getPlayerFromUnit(game, "titans_mech");
        if (titansMechPlayer != null && allowsTitansMechDeploy(game, scModel)) {
            offerPrivateFollowButton(
                    titansMechPlayer, scModel, titansMechDeployButton(titansMechPlayer, Lang.of(titansMechPlayer)));
        }
    }

    private static Button titansMechDeployButton(Player titansMechPlayer, SupportedLanguage lang) {
        return Buttons.gray(
                titansMechPlayer.factionButtonChecker() + "titansConstructionMechDeployStep1",
                Msg.of("scs.followWith.titansMech.button"),
                lang,
                FactionEmojis.Titans);
    }

    private static void offerPrivateFollowButton(Player player, StrategyCardModel scModel, Button button) {
        if (player.getPrivateChannel() == null) return;
        SupportedLanguage lang = Lang.of(player);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getPrivateChannel(),
                StrategyCardPlayMessages.privateFollowOffer(player, scModel.localizedName(lang)),
                lang,
                player.getGame(),
                List.of(button, Buttons.doneDeleteButtons(lang)));
    }

    public static boolean lacksStrategyTokensToFollow(
            Game game, Player primary, Player p2, int scToPlay, StrategyCardModel scModel) {
        List<Integer> unfollowedSCs = p2.getUnfollowedSCs();
        return !primary.ownsPromissoryNote("acq")
                && p2.getStrategicCC() == 0
                && !unfollowedSCs.contains(1)
                && (!p2.getTechs().contains("iihq") || !unfollowedSCs.contains(8))
                && !p2.hasRelicReady("absol_emelpar")
                && !p2.hasRelicReady("emelpar")
                && !p2.hasUnexhaustedLeader("mahactagent")
                && !p2.hasUnexhaustedLeader("yssarilagent")
                && !AdministrativeExemptionLLButtonHandler.hasExemption(game, p2)
                && !MindsieveService.canUseMindsieve(p2, primary, scModel)
                && !OnyxxaTechHandler.hasSacrificialCommand(p2)
                && !StoneEmbraceService.canUseStoneEmbrace(p2, primary, scModel)
                && scToPlay != 1;
    }

    private static boolean applyPreDecline(
            List<Player> playersToReact,
            Game game,
            Player p2,
            int scToPlay,
            String stratCardName,
            GenericInteractionCreateEvent event) {
        String key = "prePassOnSC" + scToPlay + "Round" + game.getRound() + p2.getFaction();
        if (p2.hasFollowedSC(scToPlay) || game.getStoredValue(key).isEmpty()) {
            return false;
        }
        game.removeStoredValue(key);
        markPlayerAsAutoFollowing(playersToReact, game, p2, scToPlay, event);
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                p2, StrategyCardPlayMessages.autoNoFollowPreDeclined(stratCardName));
        return true;
    }

    private static void markPlayerAsAutoFollowing(
            List<Player> playersToReact, Game game, Player player, int scToPlay, GenericInteractionCreateEvent event) {
        playersToReact.add(player);
        player.addFollowedSC(scToPlay, event, false);
        handleAutoNoFollowForImperial(game, player, scToPlay);
    }

    private static void handleAutoNoFollowForImperial(Game game, Player player, int scToPlay) {
        if (scToPlay != 8) {
            return;
        }
        String key3 = "potentialBlockers";
        if (game.getStoredValue(key3).contains(player.getFaction() + "*")) {
            game.setStoredValue(key3, game.getStoredValue(key3).replace(player.getFaction() + "*", ""));
        }

        String key = "factionsThatAreNotDiscardingSOs";
        game.setStoredValue(key, game.getStoredValue(key) + player.getFaction() + "*");
    }

    private static void removeFollowButtons(List<Button> scButtons) {
        scButtons.removeIf(button -> {
            String id = button.getCustomId();
            return id != null
                    && (id.startsWith("sc_follow_") || "sc_trade_follow".equals(id) || id.startsWith("sc_no_follow_"));
        });
    }

    private static List<Button> getSCButtons(
            int sc, Game game, boolean winnuHero, boolean isOverrule, Player player, SupportedLanguage lang) {
        StrategyCardModel scModel = game.getStrategyCardModelByInitiative(sc).orElse(null);
        if (scModel == null) {
            return getGenericButtons(sc, lang);
        }

        if (!isOverrule && "pok8imperial".equals(scModel.getBotSCAutomationID())) {
            if (MegagameGroupService.isActive(game) && !winnuHero) {
                MegagameImperialQueue.prepare(game, sc);
            } else {
                handleSOQueueing(game, winnuHero);
            }
        }
        return getStrategyCardButtons(sc, game, player, lang);
    }

    public static List<Button> getStrategyCardButtons(int sc, Game game, Player player) {
        return getStrategyCardButtons(sc, game, player, Lang.of(game));
    }

    private static List<Button> getStrategyCardButtons(int sc, Game game, Player player, SupportedLanguage lang) {
        StrategyCardModel scModel = game.getStrategyCardModelByInitiative(sc).orElse(null);
        if (scModel == null) {
            return getGenericButtons(sc, lang);
        }

        String scAutomationID = scModel.getBotSCAutomationID();
        return switch (scAutomationID) {
            case "pok1leadership" -> getLeadershipButtons(sc, lang);
            case "pok2diplomacy" -> getDiplomacyButtons(sc, player, lang);
            case "pok3politics" -> getPoliticsButtons(sc, lang);
            case "pok4construction" -> getConstructionButtons(sc, game, lang);
            case "pok5trade" -> getTradeButtons(sc, lang);
            case "pok6warfare" -> getWarfareButtons(sc, lang);
            case "anarchy1" -> getAnarchy1Buttons(sc, lang);
            case "anarchy2" -> getAnarchy2Buttons(sc, lang);
            case "tf2" -> getTF2Buttons(sc, player, lang);

            case "tf6" -> getTF6Buttons(sc, player, lang);
            case "tf7" -> getTF7Buttons(sc, player, lang);
            case "tf8" -> getTF8Buttons(sc, player, lang);

            case "luminous1" -> getLuminous1Buttons(sc, lang);
            case "luminous9" -> getLuminous9Buttons(sc, player, lang);
            case "luminous2" -> getLuminous2Buttons(sc, player, lang);
            case "luminous7" -> getLuminous7Buttons(sc, lang);
            case "te4construction" -> getThundersEdgeConstructionButtons(sc, game, lang);
            case "te6warfare" -> getThundersEdgeWarfareButtons(sc, lang);
            case "anarchy3" -> getAnarchy3Buttons(sc, player, lang);
            case "anarchy7" -> getAnarchy7Buttons(sc, lang);
            case "anarchy8" -> getAnarchy8Buttons(sc, lang);
            case "anarchy10" -> getAnarchy10Buttons(sc, lang);
            case "anarchy11" -> getAnarchy11Buttons(sc, lang);
            case "pok7technology" -> getTechnologyButtons(sc, lang);
            case "pok8imperial" -> getImperialButtons(sc, game, lang);

            // add your own special button resolutions here as additional cases
            // ignis aurora
            case "ignisaurora3" -> getGenericButtons(sc, lang); // TODO: do it
            case "ignisaurora2" -> getIgnisAuroraSC8Buttons(sc, lang);

            // cryypter
            case "cryypter_3" -> CryypterHelper.getCryypterSC3Buttons(sc, lang);

            case "evenfall3" -> getEvenFall3Buttons(sc, lang);

            // monuments
            case "monuments4construction" -> getMonumentsConstructionButtons(sc, game, lang);
            case "monumentstf4" -> getMonumentsConstructionButtons(sc, game, lang);

            // riftset
            case "riftset_9" -> RiftSetModeService.getSacrificeButtons();

            // unhandled
            default -> getGenericButtons(sc, lang);
        };
    }

    private static List<Button> getThundersEdgeConstructionButtons(int sc, Game game, SupportedLanguage lang) {
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button buildButton =
                Buttons.green("constructionPrimary_produce", Msg.of("scs.construction.useProduction.button"), lang);
        Button sdButton =
                Buttons.green("construction_spacedock", Msg.of("scs.controls.dock.button"), lang, UnitEmojis.spacedock);
        Button pdsButton = Buttons.green("construction_pds", Msg.of("scs.controls.pds.button"), lang, UnitEmojis.pds);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        if (game.isMonumentToTheAgesMode()) {
            Button facilityButton =
                    Buttons.green("construction_agesmonument", Msg.of("scs.controls.monument.button"), lang);
            return List.of(followButton, buildButton, sdButton, pdsButton, facilityButton, noFollowButton);
        }
        return List.of(followButton, buildButton, sdButton, pdsButton, noFollowButton);
    }

    private static List<Button> getThundersEdgeWarfareButtons(int sc, SupportedLanguage lang) {
        Button warfarePrimary = Buttons.blue("primaryOfTeWarfare", Msg.of("scs.warfare.tacticalAction.button"), lang);
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button homeBuild = Buttons.green("warfareTeBuild", Msg.of("scs.controls.build.button"), lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        return List.of(warfarePrimary, followButton, homeBuild, noFollowButton);
    }

    public static void handleSOQueueing(Game game, boolean winnuHero) {
        if (winnuHero) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(), StrategyCardPlayMessages.noQueueingForWinnuHero(), game);
            return;
        }
        Player imperialHolder = Helper.getPlayerWithThisSC(game, 8);
        if (game.getPhaseOfGame().contains("agenda")) {
            imperialHolder = game.getPlayer(game.getSpeakerUserID());
        }
        String key = "factionsThatAreNotDiscardingSOs";
        String key2 = "queueToDrawSOs";
        String key3 = "potentialBlockers";
        game.setStoredValue(key, "");
        game.setStoredValue(key2, "");
        game.setStoredValue(key3, "");
        List<Player> players = getPlayersInFollowOrder(game, imperialHolder);
        if (game.isQueueSO()) {
            for (Player player : players) {
                if (player.getSecretsCountedTowardLimit() < player.getMaxSOCount()
                        || (player.getSoScored() == player.getMaxSOCount() && !game.isSecretsOnlyMode())
                        || (player == imperialHolder
                                && player.controlsMecatol(true)
                                && !game.getPhaseOfGame().contains("agenda"))) {
                    game.setStoredValue(key, game.getStoredValue(key) + player.getFaction() + "*");
                } else {
                    game.setStoredValue(key3, game.getStoredValue(key3) + player.getFaction() + "*");
                }
            }
        }
    }

    public static List<Player> getPlayersInFollowOrder(Game game, Player player) {
        List<Player> players;
        if (MegagameGroupService.isActive(game)
                && !game.getPhaseOfGame().contains("agenda")
                && MegagameGroupService.groupOf(game, player) != null) {
            players = MegagameGroupService.followOrderFromPlayer(game, player);
        } else if (!game.hasFullPriorityTrackMode()) {
            players = Helper.getSpeakerOrFullPriorityOrderFromPlayer(player, game);
        } else {
            if (game.getPhaseOfGame().contains("agenda")) {
                players = Helper.getSpeakerOrFullPriorityOrder(game);
            } else {
                players = game.getActionPhaseTurnOrder();
            }
            Collections.rotate(players, -players.indexOf(player));
        }
        return players;
    }

    private static boolean ShouldPrintFollowOrder(Game game, StrategyCardModel scModel) {
        if (game.hasFullPriorityTrackMode()) return true;

        if (scModel.usesAutomationForSCID("pok7technology")) {
            Player raOwner = game.getPNOwner("ra");
            return raOwner != null;
        }

        return false;
    }

    private static List<Button> getLeadershipButtons(int sc, SupportedLanguage lang) {
        Button leadershipGenerateCCButtons =
                Buttons.green("leadershipGenerateCCButtons", Msg.of("scs.controls.leadership.button"), lang);
        // Button exhaust = Buttons.red("leadershipExhaust", "Spend");
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        return List.of(leadershipGenerateCCButtons, noFollowButton);
    }

    private static List<Button> getAnarchy1Buttons(int sc, SupportedLanguage lang) {
        Button leadershipGenerateCCButtons =
                Buttons.green("leadershipGenerateCCButtons", Msg.of("scs.controls.leadership.button"), lang);
        Button an1 = Buttons.green("primaryOfAnarchy1", Msg.of("scs.actions.chosen.button"), lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        return List.of(leadershipGenerateCCButtons, an1, noFollowButton);
    }

    private static List<Button> getDiplomacyButtons(int sc, Player player, SupportedLanguage lang) {
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button diploSystemButton = Buttons.blue(
                player.factionButtonChecker() + "diploSystem", Msg.of("scs.diplomacy.diploSystem.button"), lang);
        Button refreshButton = Buttons.green("diploRefresh2", Msg.of("scs.controls.readyTwo.button"), lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonRed(sc, lang);
        return List.of(followButton, diploSystemButton, refreshButton, noFollowButton);
    }

    private static List<Button> getTF2Buttons(int sc, Player player, SupportedLanguage lang) {
        Button start = Buttons.red(
                player.factionButtonChecker() + "startSplice_2", Msg.of("scs.twilightsFall.startSplice.button"), lang);
        Button refreshButton = Buttons.green(
                player.factionButtonChecker() + "diploRefresh2",
                Msg.of("scs.twilightsFall.ready2Planets.button"),
                lang);
        Button participate =
                Buttons.blue("participateInSplice_2", Msg.of("scs.twilightsFall.participateInSplice.button"), lang);

        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonRed(sc, lang);
        return List.of(start, refreshButton, participate, noFollowButton);
    }

    private static List<Button> getTF6Buttons(int sc, Player player, SupportedLanguage lang) {
        Button start = Buttons.red(
                player.factionButtonChecker() + "startSplice_6", Msg.of("scs.twilightsFall.startSplice.button"), lang);
        Button refreshButton = Buttons.green(
                player.factionButtonChecker() + "primaryOfAnarchy7",
                Msg.of("scs.twilightsFall.resolveProduction.button"),
                lang);
        Button participate =
                Buttons.blue("participateInSplice_6", Msg.of("scs.twilightsFall.participateInSplice.button"), lang);
        Button homeBuild = Buttons.green("warfareTeBuild", Msg.of("scs.controls.build.button"), lang);

        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonRed(sc, lang);
        return List.of(start, refreshButton, homeBuild, participate, noFollowButton);
    }

    private static List<Button> getTF7Buttons(int sc, Player player, SupportedLanguage lang) {
        Button start = Buttons.red(
                player.factionButtonChecker() + "startSplice_7", Msg.of("scs.twilightsFall.startSplice.button"), lang);
        Button refreshButton = Buttons.green(
                player.factionButtonChecker() + "addMagusSpliceCard",
                Msg.of("scs.twilightsFall.addSpliceCard.button"),
                lang);
        Button participate =
                Buttons.blue("participateInSplice_7", Msg.of("scs.twilightsFall.participateInSplice.button"), lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonRed(sc, lang);
        return List.of(start, refreshButton, participate, noFollowButton);
    }

    private static List<Button> getAnarchy2Buttons(int sc, SupportedLanguage lang) {
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button diploSystemButton = Buttons.gray("anarchy2secondary", Msg.of("scs.controls.component.button"), lang);
        Button refreshButton = Buttons.green("diploRefresh2", Msg.of("scs.controls.planets.button"), lang);

        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonRed(sc, lang);
        return List.of(followButton, diploSystemButton, refreshButton, noFollowButton);
    }

    private static List<Button> getLuminous1Buttons(int sc, SupportedLanguage lang) {
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button diploSystemButton = Buttons.gray("anarchy2secondary", Msg.of("scs.actions.ready.button"), lang);
        Button refreshButton = Buttons.green("diploRefresh2", Msg.of("scs.controls.planets.button"), lang);
        Button redi = Buttons.green("redistributeCCButtons", Msg.of("scs.actions.redistribute.button"), lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonRed(sc, lang);
        return List.of(followButton, redi, diploSystemButton, refreshButton, noFollowButton);
    }

    private static List<Button> getAnarchy3Buttons(int sc, Player player, SupportedLanguage lang) {
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button diploSystemButton = Buttons.blue(
                player.factionButtonChecker() + "diploSystem", Msg.of("scs.actions.diplomacy.button"), lang);
        Button refreshButton = Buttons.gray("anarchy3secondary", Msg.of("scs.actions.unchosen.button"), lang);

        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonRed(sc, lang);
        return List.of(followButton, diploSystemButton, refreshButton, noFollowButton);
    }

    private static List<Button> getLuminous2Buttons(int sc, Player player, SupportedLanguage lang) {
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button diploSystemButton = Buttons.blue(
                player.factionButtonChecker() + "diploSystem", Msg.of("scs.actions.diplomacy.button"), lang);
        Button draw1AC =
                Buttons.gray("lumiACdraw", Msg.of("scs.actions.draw.button"), lang, CardEmojis.getACEmoji(player));
        Button refreshButton = Buttons.gray("exploreAPlanet", Msg.of("scs.actions.explore.button"), lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonRed(sc, lang);
        return List.of(followButton, diploSystemButton, draw1AC, refreshButton, noFollowButton);
    }

    private static List<Button> getLuminous9Buttons(int sc, Player player, SupportedLanguage lang) {
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button scoreAnObjective = Buttons.gray(
                player.factionButtonChecker() + "scoreAnObjective",
                Msg.of("scs.actions.public.button"),
                lang,
                CardEmojis.Public1);
        Button refreshButton = Buttons.gray("anarchy3secondary", Msg.of("scs.actions.exhausted.button"), lang);

        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonRed(sc, lang);
        return List.of(followButton, scoreAnObjective, refreshButton, noFollowButton);
    }

    private static List<Button> getPoliticsButtons(int sc, SupportedLanguage lang) {
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        Button draw2AC = Buttons.gray("sc_ac_draw", Msg.of("scs.controls.drawTwo.button"), lang, CardEmojis.ActionCard);
        return List.of(followButton, noFollowButton, draw2AC);
    }

    private static List<Button> getEvenFall3Buttons(int sc, SupportedLanguage lang) {
        Button primaryButton = Buttons.green(
                "resolveEvenFall3Primary", Msg.of("scs.actions.primary.button"), lang, ExploreEmojis.Relic);
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        Button draw2AC = Buttons.gray("sc_ac_draw", Msg.of("scs.controls.drawTwo.button"), lang, CardEmojis.ActionCard);
        return List.of(primaryButton, followButton, noFollowButton, draw2AC);
    }

    public static List<Button> getPoliticsAssignSpeakerButtons(Game game, Player politicsHolder) {
        List<Button> assignSpeakerButtons = new ArrayList<>();
        List<Player> players = new ArrayList<>(game.getRealPlayers());
        if (game.isFowMode()) {
            Collections.shuffle(players, RandomHelper.current());
        }
        String politicsGroup =
                MegagameGroupService.isActive(game) ? MegagameGroupService.groupOf(game, politicsHolder) : null;
        boolean scGroups = politicsGroup != null;
        if (scGroups) {
            players = new ArrayList<>(MegagameGroupService.members(game, politicsGroup));
            players.remove(MegagameGroupService.groupSpeaker(game, politicsGroup));
        }
        for (Player player : players) {
            if (scGroups || !player.isSpeaker() || game.isFowMode()) {
                String faction = player.getFaction();
                if (Mapper.isValidFaction(faction)) {
                    Button button = Buttons.gray(
                            politicsHolder.factionButtonChecker()
                                    + Constants.SC3_ASSIGN_SPEAKER_BUTTON_ID_PREFIX
                                    + faction,
                            player.getFactionNameOrColor(),
                            player.getFactionEmojiOrColor());

                    assignSpeakerButtons.add(button);
                }
            }
        }
        return assignSpeakerButtons;
    }

    /**
     * @return buttons which hit {@link ButtonHelperSCs#construction}
     */
    private static List<Button> getConstructionButtons(int sc, Game game, SupportedLanguage lang) {
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button sdButton =
                Buttons.green("construction_spacedock", Msg.of("scs.controls.dock.button"), lang, UnitEmojis.spacedock);
        Button pdsButton = Buttons.green("construction_pds", Msg.of("scs.controls.pds.button"), lang, UnitEmojis.pds);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        if (game.isFacilitiesMode()) {
            Button facilityButton = Buttons.green("construction_facility", Msg.of("scs.actions.facility.button"), lang);
            return List.of(followButton, sdButton, pdsButton, facilityButton, noFollowButton);
        }
        if (game.isMonumentToTheAgesMode()) {
            Button facilityButton =
                    Buttons.green("construction_agesmonument", Msg.of("scs.controls.monument.button"), lang);
            return List.of(followButton, sdButton, pdsButton, facilityButton, noFollowButton);
        }
        return List.of(followButton, sdButton, pdsButton, noFollowButton);
    }

    private static List<Button> getTradeButtons(int sc, SupportedLanguage lang) {
        // Button tradePrimary = Buttons.green("trade_primary", "Resolve Primary");
        Button followButton = StrategyCardPlayMessages.tradeFollowButton(lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        Button refreshAndWash =
                Buttons.gray("sc_refresh_and_wash", Msg.of("scs.trade.replenishAndWash.button"), lang, MiscEmojis.Wash);
        Button refresh = Buttons.gray("sc_refresh", Msg.of("scs.controls.replenish.button"), lang, MiscEmojis.comm);
        return List.of(followButton, noFollowButton, refresh, refreshAndWash);
    }

    private static List<Button> getWarfareButtons(int sc, SupportedLanguage lang) {
        Button warfarePrimary = Buttons.blue("primaryOfWarfare", Msg.of("scs.warfare.primary.button"), lang);
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button homeBuild = Buttons.green("warfareBuild", Msg.of("scs.controls.build.button"), lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        return List.of(warfarePrimary, followButton, homeBuild, noFollowButton);
    }

    private static List<Button> getAnarchy8Buttons(int sc, SupportedLanguage lang) {
        Button warfarePrimary = Buttons.blue("primaryOfWarfare", Msg.of("scs.actions.warfare.button"), lang);
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button homeBuild = Buttons.green("resolveAnarchy8Secondary", Msg.of("scs.actions.token.button"), lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        return List.of(warfarePrimary, followButton, homeBuild, noFollowButton);
    }

    private static List<Button> getAnarchy7Buttons(int sc, SupportedLanguage lang) {
        Button warfarePrimary = Buttons.blue("primaryOfAnarchy7", Msg.of("scs.actions.production.button"), lang);
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button homeBuild = Buttons.green("warfareBuild", Msg.of("scs.controls.build.button"), lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        return List.of(warfarePrimary, followButton, homeBuild, noFollowButton);
    }

    private static List<Button> getLuminous7Buttons(int sc, SupportedLanguage lang) {
        Button warfarePrimary = Buttons.blue("primaryOfWarfare", Msg.of("scs.actions.warfare.button"), lang);
        Button warfarePrimary2 = Buttons.blue("primaryOfLumi7", Msg.of("scs.actions.production.button"), lang);
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button homeBuild = Buttons.green("warfareBuild", Msg.of("scs.controls.build.button"), lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        return List.of(warfarePrimary, warfarePrimary2, followButton, homeBuild, noFollowButton);
    }

    private static List<Button> getTechnologyButtons(int sc, SupportedLanguage lang) {
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        Button getTech = Buttons.green("acquireATechWithSC_first", Msg.of("scs.technology.getTechnology.button"), lang);
        return List.of(followButton, getTech, noFollowButton);
    }

    private static List<Button> getImperialButtons(int sc, Game game, SupportedLanguage lang) {
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        Button drawSo =
                Buttons.gray("sc_draw_so", Msg.of("scs.controls.drawSecret.button"), lang, CardEmojis.SecretObjective);
        Button scoreImperial =
                Buttons.gray("score_imperial", Msg.of("scs.imperial.scoreImperial.button"), lang, PlanetEmojis.Mecatol);
        if ("evenfall_sc".equalsIgnoreCase(game.getScSetID())) {
            scoreImperial = Buttons.gray("drawRelic_sc", Msg.of("scs.actions.relic.button"), lang, ExploreEmojis.Relic);
        }
        Button scoreAnObjective =
                Buttons.gray("scoreAnObjective", Msg.of("scs.imperial.scorePublic.button"), lang, CardEmojis.Public1);
        return List.of(followButton, noFollowButton, drawSo, scoreImperial, scoreAnObjective);
    }

    private static List<Button> getTF8Buttons(int sc, Player player, SupportedLanguage lang) {
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        Button drawSo =
                Buttons.gray("sc_draw_so", Msg.of("scs.controls.drawSecret.button"), lang, CardEmojis.SecretObjective);
        Button drawP = Buttons.gray("drawParadigm", Msg.of("scs.twilightsFall.drawParadigm.button"), lang);
        Button scoreImperial = Buttons.gray(
                player.factionButtonChecker() + "score_imperial",
                Msg.of("scs.imperial.scoreImperial.button"),
                lang,
                PlanetEmojis.Mecatol);
        Button scoreAnObjective = Buttons.gray(
                player.factionButtonChecker() + "scoreAnObjective",
                Msg.of("scs.imperial.scorePublic.button"),
                lang,
                CardEmojis.Public1);
        return List.of(followButton, noFollowButton, drawSo, drawP, scoreImperial, scoreAnObjective);
    }

    private static List<Button> getAnarchy10Buttons(int sc, SupportedLanguage lang) {
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        Button drawSo = Buttons.gray("anarchy10PeekStart", Msg.of("scs.actions.peek.button"), lang, CardEmojis.Public1);
        Button scoreAnObjective =
                Buttons.gray("scoreAnObjective", Msg.of("scs.actions.public.button"), lang, CardEmojis.Public1);
        return List.of(followButton, noFollowButton, drawSo, scoreAnObjective);
    }

    private static List<Button> getAnarchy11Buttons(int sc, SupportedLanguage lang) {
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        Button drawSo =
                Buttons.gray("sc_draw_so", Msg.of("scs.controls.drawSecret.button"), lang, CardEmojis.SecretObjective);
        Button scoreImperial =
                Buttons.gray("score_imperial", Msg.of("scs.actions.imperial.button"), lang, PlanetEmojis.Mecatol);
        Button scoreAnObjective = Buttons.blue("get_so_score_buttons", Msg.of("scs.actions.secret.button"), lang);
        Button reverseOrder = Buttons.gray(
                "reverseSpeakerOrder", Msg.of("scs.actions.reverse.button"), lang, MiscEmojis.SpeakerToken);
        return List.of(followButton, noFollowButton, drawSo, scoreImperial, scoreAnObjective, reverseOrder);
    }

    private static List<Button> getGenericButtons(int sc, SupportedLanguage lang) {
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        return List.of(followButton, noFollowButton);
    }

    private static List<Button> getIgnisAuroraSC8Buttons(int sc, SupportedLanguage lang) {
        Button primary = Buttons.blue("ignisAuroraSC8Primary", Msg.of("scs.actions.event.button"), lang);
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button secondary = Buttons.green(
                "ignisAuroraSC8Secondary", Msg.of("scs.actions.fragment.button"), lang, ExploreEmojis.UFrag);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        return List.of(primary, followButton, secondary, noFollowButton);
    }

    /**
     * @return buttons which hit {@link ButtonHelperSCs#construction}
     */
    private static List<Button> getMonumentsConstructionButtons(int sc, Game game, SupportedLanguage lang) {
        Button followButton = StrategyCardPlayMessages.followButton(sc, lang);
        Button buildButton = Buttons.green("constructionPrimary_produce", Msg.of("scs.actions.produce.button"), lang);
        Button sdButton =
                Buttons.green("construction_spacedock", Msg.of("scs.controls.dock.button"), lang, UnitEmojis.spacedock);
        Button pdsButton = Buttons.green("construction_pds", Msg.of("scs.controls.pds.button"), lang, UnitEmojis.pds);
        Button monumentButton = Buttons.green(
                "construction_monument", Msg.of("scs.actions.monument.button"), lang, UnitEmojis.Monument);
        Button noFollowButton = StrategyCardPlayMessages.noFollowButtonBlue(sc, lang);
        List<Button> buttons = new ArrayList<>(List.of(followButton, buildButton, sdButton, pdsButton, monumentButton));
        if (game.isFacilitiesMode()) {
            buttons.add(Buttons.green("construction_facility", Msg.of("scs.actions.facility.button"), lang));
        }
        if (game.isMonumentToTheAgesMode()) {
            buttons.add(Buttons.green("construction_agesmonument", Msg.of("scs.controls.monument.button"), lang));
        }
        buttons.add(noFollowButton);
        return buttons;
    }
}
