package ti4.service.strategycard;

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
                isOverrule ? "overruled" : "played");
    }

    public static void playSC(
            GenericInteractionCreateEvent event,
            Integer scToPlay,
            Game game,
            MessageChannel mainGameChannel,
            Player player,
            boolean winnuHero,
            boolean isOverrule,
            String playVerb) {
        String stratCardName = Helper.getSCName(scToPlay, game);
        boolean scGroups = MegagameGroupService.isActive(game);
        if (game.getPlayedSCs().contains(scToPlay) && !winnuHero) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), "**" + stratCardName + "** has already been played previously.");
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
                    String message =
                            "Use buttons to end turn, or, if _Coup D'etat_ is Sabo'd, play **" + stratCardName + "**.";
                    MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, systemButtons);
                    game.setStoredValue("Coup", "");
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            player.getRepresentation()
                                    + " you have been Coup'd due to attempting to play **" + stratCardName
                                    + "**. If this is a mistake or the _Coup D'etat_ is Sabo'd, feel free to play **"
                                    + stratCardName
                                    + "**. Otherwise, please end turn after doing any end of turn abilities you wish to perform.");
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

        StringBuilder message = new StringBuilder();
        message.append(game.getSCEmojiWordRepresentation(scToPlay)).append(" ").append(playVerb);
        if (!game.isFowMode()) {
            message.append(" by ").append(player.getRepresentation());
        }
        message.append(".\n\n");

        MessageCreateBuilder baseMessageObject = new MessageCreateBuilder();

        StrategyCardModel scModel =
                game.getStrategyCardModelByInitiative(scToPlay).orElse(null);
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

            String pingRequest = gamePing + ", please indicate your choice with these buttons.";
            if (winnuHero || gamePing.isEmpty()) {
                message.append("Please indicate your choice with these buttons.");
            } else if (message.length() + pingRequest.length() <= Message.MAX_CONTENT_LENGTH) {
                message.append(pingRequest);
            } else {
                separatePing = gamePing.toString();
                message.append("Please indicate your choice with these buttons.");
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
                            game, "**" + stratCardName + "** played by " + player.getRepresentationNoPing());
                }
                if (game.getPhaseOfGame().contains("action")) {
                    TurnActionLog.record(game, TurnActionLog.STRATEGIC);
                }
                GameEventService.commit(
                        game, GameEventType.SC_PLAYED, player, Map.of("scNumber", scToPlay, "scName", stratCardName));
                BeansRelicHandler.offerTemporalDissidence(game, player, scToPlay);
                scoreMaterCalyxaSovereignCrown(event, game, player, scModel);
                // SEND IMAGE OR SEND EMBED IF IMAGE DOES NOT EXIST
                if (scModel.hasImageFile()) {
                    MessageHelper.sendMessageToChannel(mainGameChannel, scModel.getImageFileUrl());
                } else {
                    baseMessageObject.addEmbeds(scModel.getRepresentationEmbed());
                }
            }
        }

        baseMessageObject.addContent(message.toString());

        // GET BUTTONS
        List<Button> scButtons = new ArrayList<>(getSCButtons(scToPlay, game, winnuHero, isOverrule, player));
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
                        "Get Command Tokens",
                        FactionEmojis.Nekro));
            }

            Player zealousPlayer = Helper.getPlayerFromAbility(game, "zealousds");
            if (zealousPlayer != null && scModel.usesAutomationForSCID("tf6") && !game.isFowMode()) {
                scButtons.add(Buttons.gray(
                        zealousPlayer.factionButtonChecker() + "primaryOfWarfare",
                        "Do Zealous",
                        zealousPlayer.getFactionEmoji()));
            }

            Player titansMechPlayer = Helper.getPlayerFromUnit(game, "titans_mech");
            if (titansMechPlayer != null) {
                boolean shouldAddTitansMechDeployButton = allowsTitansMechDeploy(game, scModel) && !game.isFowMode();
                if (shouldAddTitansMechDeployButton) {
                    String ffcc = titansMechPlayer.factionButtonChecker();
                    scButtons.add(Buttons.gray(
                            ffcc + "titansConstructionMechDeployStep1",
                            "Deploy Titan Mech + Infantry",
                            FactionEmojis.Titans));
                }
            }

            if (FoWHelper.isFogQol01(game)) {
                offerFactionFollowButtonsPrivately(game, scModel);
            }

            scButtons.add(Buttons.gray("requestAllFollow_" + scToPlay, "Request All Resolve Now"));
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
            String assignSpeakerMessage = player.getRepresentation()
                    + ", please, __before__ you draw your action cards or look at agendas, choose a faction below to receive the Speaker token."
                    + MiscEmojis.SpeakerToken;

            List<Button> assignSpeakerActionRow = getPoliticsAssignSpeakerButtons(game, player);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(), assignSpeakerMessage, assignSpeakerActionRow);
            if (ButtonHelper.isLawInPlay(game, "sanctions") && !game.isAbsolMode()) {
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(),
                        "## Friendly reminder that _Executive Sanctions_ is a law in play, and so the action card hand limit is 3 instead of 7.");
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
                    player.getRepresentation()
                            + " this is a reminder that this strategy card is Kyro Cursed and therefore you should only do 1 of its clauses. ");
        }

        // Politics Agenda Draw Buttons
        if (scModel.usesAutomationForSCID("pok3politics") || scModel.usesAutomationForSCID("cryypter_3")) {
            String drawAgendasMessage = player.getRepresentation()
                    + " __after__ assigning speaker, use this button to look at the top agendas, which will be shown to you in your `#cards-info` thread.";
            Button draw2Agenda =
                    Buttons.green(player.factionButtonChecker() + "drawAgenda_2", "Draw 2 Agendas", CardEmojis.Agenda);
            if (!game.isTwilightsFallMode()) {
                MessageHelper.sendMessageToChannelWithButton(
                        player.getCorrectChannel(), drawAgendasMessage, draw2Agenda);
            }
        }

        // Cryypter's Additional Look at Top Agenda Buttons
        if (scModel.usesAutomationForSCID("cryypter_3")) {
            String lookAtTopMessage = player.getRepresentation()
                    + " after placing the drawn agendas on top/bottom, you must look a the top two cards of the agenda deck.";
            Button draw2Agenda = Buttons.green(
                    player.factionButtonChecker() + "agendaLookAt[count:2][lookAtBottom:false]",
                    "Look at top 2 Agendas",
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
            String assignSpeakerMessage2 = player.getRepresentation()
                    + " you may force players to replenish commodities. This is normally done in order to trigger a _Trade Agreement_ or because of a pre-existing deal."
                    + " This is not required, and not advised if you are offering them a conditional replenishment. If you're offering them a conditional replenishment, it is advised to let them press replenish (or replenish and wash) themselves, since them pressing that can act as their acceptance of the deal. The bot will not auto-deduct a strategy command token.";
            List<Button> forceRefresh = ButtonHelper.getForcedRefreshButtons(game, player, playersToFollow);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(), assignSpeakerMessage2, forceRefresh);

            for (Player p2 : playersToFollow) {
                if (!game.isTwilightsFallMode() && !p2.getPromissoryNotes().containsKey(p2.getColor() + "_ta")) {
                    String message2 = "Heads up, " + p2.getRepresentationUnfogged()
                            + ", **Trade** has just been played and this is a reminder that you do not hold your _Trade Agreement_.";
                    MessageHelper.sendMessageToChannel(p2.getCardsInfoThread(), message2);
                    for (Player p3 : game.getRealPlayers()) {
                        if (p2 == p3) {
                            continue;
                        }
                        if (p3.getPromissoryNotes().containsKey(p2.getColor() + "_ta")) {
                            String message3 = "Heads up, " + p3.getRepresentationUnfogged()
                                    + ", **Trade** has just been played and this is a reminder that you hold the _Trade Agreement_ of "
                                    + p2.getColor() + ". ";
                            if (p3 == player) {
                                message3 +=
                                        "If you force that player to replenish commodities, then you will be prompted to play the _Trade Agreement_.";
                            } else {
                                message3 += "If you work out a deal with the **Trade** holder,"
                                        + " they may force the player to replenish commodities, and then you will be prompted to play the _Trade Agreement_.";
                            }
                            MessageHelper.sendMessageToChannel(p3.getCardsInfoThread(), message3);
                        }
                    }
                }
            }
        }

        if (scModel.usesAutomationForSCID("tf6")) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    "## " + game.getPing()
                            + " Dane has said that if you are using the secondary to produce at home, you do not need to spend the 4 resources.");
        }

        Player obsidian = Helper.getPlayerFromAbility(game, "marionettes");
        if (obsidian != null
                && obsidian.getPuppetedFactionsForPlot("enervate").contains(player.getFaction())
                && MegagameGroupService.allowsTarget(game, obsidian, player)) {
            if (scModel.usesAutomationForSCID("pok1leadership")) {
                String enervateMsg = obsidian.getRepresentation()
                        + ", your _Enervate_ puppet has played **Leadership**, so you can resolve the primary instead of the secondary. ";
                MessageHelper.sendMessageToChannel(obsidian.getCorrectChannel(), enervateMsg);
            } else {
                String enervateMsg = obsidian.getRepresentation()
                        + ", your _Enervate_ puppet has played a strategy card, so you have been marked as following for free. ";
                MessageHelper.sendMessageToChannel(obsidian.getCorrectChannel(), enervateMsg);
                obsidian.addFollowedSC(scToPlay, event);
            }
        }
        if (scModel.usesAutomationForSCID("pok7technology") && !winnuHero && !isOverrule) {
            for (Player player3 : game.getRealPlayers()) {
                if (IsPlayerElectedService.isPlayerElected(game, player3, "minister_sciences")) {
                    MessageHelper.sendMessageToChannel(
                            player3.getCardsInfoThread(),
                            player3.getRepresentation()
                                    + ", you have been elected as Minister of Sciences, so you do not need to pay resources to research off of technology. ");
                }
            }
        }

        if (!scModel.usesAutomationForSCID("pok1leadership") && !winnuHero && !isOverrule) {
            for (Player sacrificialPlayer : playersToFollow) {
                if (sacrificialPlayer.hasTech(OnyxxaTechHandler.SACRIFICIAL_COMMAND)) {
                    OnyxxaTechHandler.serveSacrificialCommandButtons(game, sacrificialPlayer, scToPlay);
                }
            }
            String sillySpelling = RelicHelper.sillySpelling();
            Button emelpar = Buttons.red("scepterE_follow_" + scToPlay, "Exhaust " + sillySpelling);
            Button cognitiveParallax =
                    Buttons.green("thardentiag_follow_" + scToPlay, "Exhaust Cognitive Parallax Engine");
            Button alexandria = Buttons.green("alexandria_follow_" + scToPlay, "Exhaust Iterative Indexing");
            for (Player player3 : playersToFollow) {
                if (player3 == player) {
                    continue;
                }
                if (IsPlayerElectedService.isPlayerElected(game, player3, "tk-endorse")) {
                    MessageHelper.sendMessageToChannel(
                            player3.getCardsInfoThread(),
                            player3.getRepresentationUnfogged() + ", you may follow **" + stratCardName
                                    + "** without spending a token because of _Endorse_.");
                    continue;
                }

                MindsieveService.serveMindsieveButtons(game, player3, scToPlay);
                StoneEmbraceService.serveStoneEmbraceButtons(game, player3, scToPlay);
                List<Button> empNMahButtons = new ArrayList<>();
                Button deleteB = Buttons.DELETE_BUTTONS;
                empNMahButtons.add(deleteB);
                if (player3.hasRelic("emelpar") && !player3.getExhaustedRelics().contains("emelpar")) {
                    empNMahButtons.addFirst(emelpar);
                    MessageHelper.sendMessageToChannelWithButtons(
                            player3.getCardsInfoThread(),
                            player3.getRepresentationUnfogged() + ", you may follow **" + stratCardName
                                    + "** with the _" + sillySpelling + "_.",
                            empNMahButtons);
                }
                if (player3.hasTechReady("thardentiag")) {
                    empNMahButtons.addFirst(cognitiveParallax);
                    MessageHelper.sendMessageToChannelWithButtons(
                            player3.getCardsInfoThread(),
                            player3.getRepresentationUnfogged() + ", you may follow **" + stratCardName
                                    + "** with _Cognitive Parallax Engine_",
                            empNMahButtons);
                }
                if (player3.hasPlanet("alexandria")
                        && !player3.getExhaustedPlanetsAbilities().contains("alexandria")
                        && player3.getTacticalCC() + player3.getFleetCC() + player3.getStrategicCC() > 0) {
                    MessageHelper.sendMessageToChannelWithButtons(
                            player3.getCardsInfoThread(),
                            player3.getRepresentationUnfogged() + ", you may follow **" + stratCardName
                                    + "** with _Iterative Indexing_.",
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
                            player3.getRepresentationUnfogged() + " You may follow **" + stratCardName + "** with "
                                    + (player3.hasUnexhaustedLeader("yssarilagent") ? "Clever Clever " : "")
                                    + "Jae Mir Kan, the Mahact"
                                    + (player.hasUnexhaustedLeader("yssarilagent") ? "/Yssaril" : "") + " agent.",
                            empNMahButtons);
                }
            }
        }

        List<Button> conclusionButtons = new ArrayList<>();
        conclusionButtons.add(ButtonHelper.getEndTurnButton(game, player));
        conclusionButtons.add(Buttons.red(player.factionButtonChecker() + "doAnotherAction", "Do Another Action"));

        if (game.isTwilightsFallMode() && (scToPlay == 2 || scToPlay == 6 || scToPlay == 7)) {
            conclusionButtons.add(Buttons.blue(
                    player.factionButtonChecker() + "endTurnWhenSpliceEnds_" + scToPlay, "End Turn When Splice Ends"));
        } else {
            conclusionButtons.add(Buttons.red(
                    player.factionButtonChecker() + "endTurnWhenAllReactedTo_" + scToPlay,
                    "End Turn When All Have Reacted"));
            if (player.hasTech("fl")) {
                conclusionButtons.add(Buttons.red(
                        player.factionButtonChecker() + "fleetLogWhenAllReactedTo_" + scToPlay,
                        "Use Fleet Logistics When All Have Reacted"));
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
                            player.getRepresentation() + " choose whose command counter should go in "
                                    + tile.getRepresentationForButtons(),
                            buttons);
                }
            }
        }

        if (scToPlay == 4
                && "evenfall_sc".equalsIgnoreCase(game.getScSetID())
                && ButtonHelper.doesPlayerControlRexOrOpponentHS(player, game)) {
            String warfareDone2 = player.getRepresentationUnfogged()
                    + ", a mech and 3 infantry have been added to every home system planet you own and rex.";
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
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), "Use the buttons to end turn or take another action.", conclusionButtons);
        if (!game.isHomebrewSCMode()
                && player.hasAbility("grace")
                && !player.getExhaustedAbilities().contains("grace")
                && ButtonHelperAbilities.getGraceButtons(game, player, scToPlay).size() > 2) {
            List<Button> graceButtons = new ArrayList<>();
            graceButtons.add(
                    Buttons.green(player.factionButtonChecker() + "resolveGrace_" + scToPlay, "Resolve Grace Ability"));
            graceButtons.add(Buttons.DECLINE_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged() + " you may resolve **Grace** with the buttons.",
                    graceButtons);
        }
        OnyxxaAbilityHandler.onStrategyCardPlayed(game, player, scToPlay);
        if (player.hasAbility("matters_of_state")) {
            String message2 = player.getRepresentationUnfogged() + " please gain or flip 1 balance token.";
            List<Button> buttons2 = ButtonHelper.getBalanceButtons(player);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message2, buttons2);
        }
        if (scModel.usesAutomationForSCID("anarchy8")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + " to resolve the 3rd primary effect, "
                            + "a tactical action, we advise you just click the \"Do Another Action\" button, and when you do the primary of **Warfare**, gain an extra command token "
                            + "into your tactic pool, to account for the tactical action spending from reinforcements.");
        }
        if (player.ownsPromissoryNote("acq")
                && !scModel.usesAutomationForSCID("pok1leadership")
                && !winnuHero
                && !isOverrule) {
            for (Player player2 : playersToFollow) {
                if (!player2.getPromissoryNotes().isEmpty()) {
                    for (String pn : player2.getPromissoryNotes().keySet()) {
                        if (!player2.ownsPromissoryNote("acq") && "acq".equalsIgnoreCase(pn)) {
                            String acqMessage = player2.getRepresentationUnfogged()
                                    + " you may use this button to play _Acquiescence_ to perform the secondary without spending a command token from your strategy pool.";
                            List<Button> buttons = new ArrayList<>();
                            buttons.add(Buttons.green("winnuPNPlay_" + scToPlay, "Use Acquiescence"));
                            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
                            MessageHelper.sendMessageToChannelWithButtons(
                                    player2.getCardsInfoThread(), acqMessage, buttons);
                        }
                    }
                }
            }
        }
        if (player.hasRelicReady("new_moonphase")) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation() + " may use _New Moon_ after performing this strategic action.",
                    List.of(AeternaAbilityHandler.getNewMoonButton(player), Buttons.DECLINE_DELETE_BUTTONS));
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
        Integer objectiveId = game.getRevealedPublicObjectives().get(Constants.SOVEREIGN_CROWN);
        if (objectiveId == null) {
            objectiveId = game.addCustomPO(Constants.SOVEREIGN_CROWN, 1);
        }
        ScorePublicObjectiveService.scorePO(event, game, player, objectiveId);
    }

    public static String getSCFollowSummary(Game game, int scID, boolean ping) {
        StringBuilder followSummary = new StringBuilder("## __Following Summary__\n");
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
                    followSummary.append(representation).append(" played the SC");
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
                    MessageHelper.sendMessageToChannel(
                            p2.getCardsInfoThread(),
                            "You were automatically marked as not following **" + stratCardName
                                    + "**, because the bot believes you can't follow due to a lack of command tokens in your strategy pool.");
                } else {
                    if (scToPlay == 6
                            && !p2.hasUnit("ghoti_flagship")
                            && !game.isTwilightsFallMode()
                            && !CheckUnitContainmentService.getTilesContainingPlayersUnits(
                                            game, p2, Units.UnitType.Spacedock)
                                    .contains(p2.getHomeSystemTile())) {
                        markPlayerAsAutoFollowing(playersToReact, game, p2, 6, event);
                        MessageHelper.sendMessageToChannel(
                                p2.getCardsInfoThread(),
                                "You were automatically marked as not following **"
                                        + stratCardName
                                        + "** because the bot does not believe you have a space dock in your home system.");
                    }
                }
                if (!applyPreDecline(playersToReact, game, p2, scToPlay, stratCardName, event)) {
                    if (scToPlay == 8
                            && p2.getSoScored() == p2.getMaxSOCount()
                            && !game.isTwilightsFallMode()
                            && !game.isSecretsOnlyMode()) {
                        markPlayerAsAutoFollowing(playersToReact, game, p2, 8, event);
                        MessageHelper.sendMessageToChannel(
                                p2.getCardsInfoThread(),
                                "You were automatically marked as not following **" + stratCardName
                                        + "** because the bot believes you have already scored all "
                                        + p2.getSoScored() + " of your secret objectives.");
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
                    player, game, "Strategy card played. " + reactionEmoji.getFormatted());
            return;
        }

        String threadName = getStrategyCardThreadName(game.getName(), playRound, scModel.getName());
        if (scGroups) {
            threadName = MegagameScThreads.threadName(threadName, scToPlay);
        }
        ThreadChannelAction threadChannel = game.getMainGameChannel().createThreadChannel(threadName, message.getId());
        threadChannel = threadChannel.setAutoArchiveDuration(ThreadChannel.AutoArchiveDuration.TIME_24_HOURS);
        threadChannel.queue(m5 -> {
            if (Constants.VERBOSITY_VERBOSE.equals(game.getOutputVerbosity())
                    && scModel.hasImageFile()
                    && player.getSCs().contains(scToPlay)) {
                MessageHelper.sendMessageToChannel(m5, scModel.getImageFileUrl());
                if (ShouldPrintFollowOrder(game, scModel)) {
                    List<Player> playersInOrder = getPlayersInFollowOrder(game, player);
                    StringBuilder playerOrder = new StringBuilder("__Order for performing the secondary ability:__\n");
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
                Button transaction = Buttons.TRANSACTION;
                scButtons.add(transaction);
                scButtons.add(Buttons.green("sendTradeHolder_tg_" + player.getFaction(), "Send 1 Trade Good"));
                String label = "Send 1 Debt";
                scButtons.add(Buttons.gray("sendTradeHolder_debt_" + player.getFaction(), label));
            }

            MessageHelper.sendMessageToChannelWithButtons(m5, "These buttons will work inside the thread.", scButtons);
            MessageHelper.sendSCFollowMessageToChannel(m5, getSCFollowSummary(game, scToPlay, false), game, scToPlay);

            if (scModel.usesAutomationForSCID("pok5trade")) {
                if (player.hasAbility("guild_ships")) {
                    MessageHelper.sendMessageToChannel(
                            m5,
                            "The **Trade** player has the **Guild Ships** ability, and thus may perform transactions with all players.");
                } else if (player.getPromissoryNotesInPlayArea().contains("convoys")
                        || player.getPromissoryNotesInPlayArea().contains("sigma_trade_convoys")
                        || player.getPromissoryNotesInPlayArea().contains("viability_trade_convoys")) {
                    MessageHelper.sendMessageToChannel(
                            m5,
                            "The **Trade** player has _Trade Convoys_, and thus may perform transactions with all players.");
                } else if (game.isAgeOfCommerceMode()) {
                    MessageHelper.sendMessageToChannel(
                            m5,
                            "The Age of Commerce Galactic event is in play, and thus the **Trade** player may perform transactions with all players.");
                } else {
                    StringBuilder neighborsMsg = new StringBuilder("__Are__ neighbors with the **Trade** holder:");
                    StringBuilder notNeighborsMsg = new StringBuilder("__Not__ neighbors with the **Trade** holder:");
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
                                m5, "The **Trade** player is neighbors with __all__ other players.");
                    } else if (!anyNeighbours) {
                        MessageHelper.sendMessageToChannel(
                                m5, "The **Trade** player is neighbors with __no__ other players.");
                    } else {
                        MessageHelper.sendMessageToChannel(m5, neighborsMsg + "\n" + notNeighborsMsg);
                    }
                    if (player.hasSpaceStation() && !allNeighbours) {
                        MessageHelper.sendMessageToChannel(
                                m5,
                                "The **Trade** player has a space station and can transact with players who also have a space station ("
                                        + spaceStation + ").");
                    }
                }
            }
        });
    }

    private static String getStrategyCardThreadName(String gameName, int round, String strategyCardName) {
        return gameName + "-round-" + round + "-" + strategyCardName;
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
                            "Do Zealous",
                            zealousPlayer.getFactionEmoji()));
        }
        Player titansMechPlayer = Helper.getPlayerFromUnit(game, "titans_mech");
        if (titansMechPlayer != null && allowsTitansMechDeploy(game, scModel)) {
            offerPrivateFollowButton(
                    titansMechPlayer,
                    scModel,
                    Buttons.gray(
                            titansMechPlayer.factionButtonChecker() + "titansConstructionMechDeployStep1",
                            "Deploy Titan Mech + Infantry",
                            FactionEmojis.Titans));
        }
    }

    private static void offerPrivateFollowButton(Player player, StrategyCardModel scModel, Button button) {
        if (player.getPrivateChannel() == null) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getPrivateChannel(),
                player.getRepresentationUnfogged() + ", **" + scModel.getName()
                        + "** was played. You may use your faction ability with this button.",
                List.of(button, Buttons.DONE_DELETE_BUTTONS));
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
                && !p2.hasTech(OnyxxaTechHandler.SACRIFICIAL_COMMAND)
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
        MessageHelper.sendMessageToChannel(
                p2.getCardsInfoThread(),
                "You were automatically marked as not following **"
                        + stratCardName
                        + "** because you told the bot earlier that you wished to pass on it.");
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

    private static List<Button> getSCButtons(int sc, Game game, boolean winnuHero, boolean isOverrule, Player player) {
        StrategyCardModel scModel = game.getStrategyCardModelByInitiative(sc).orElse(null);
        if (scModel == null) {
            return getGenericButtons(sc);
        }

        if (!isOverrule && "pok8imperial".equals(scModel.getBotSCAutomationID())) {
            if (MegagameGroupService.isActive(game) && !winnuHero) {
                MegagameImperialQueue.prepare(game, sc);
            } else {
                handleSOQueueing(game, winnuHero);
            }
        }
        return getStrategyCardButtons(sc, game, player);
    }

    public static List<Button> getStrategyCardButtons(int sc, Game game, Player player) {
        StrategyCardModel scModel = game.getStrategyCardModelByInitiative(sc).orElse(null);
        if (scModel == null) {
            return getGenericButtons(sc);
        }

        String scAutomationID = scModel.getBotSCAutomationID();
        return switch (scAutomationID) {
            case "pok1leadership" -> getLeadershipButtons(sc);
            case "pok2diplomacy" -> getDiplomacyButtons(sc, player);
            case "pok3politics" -> getPoliticsButtons(sc);
            case "pok4construction" -> getConstructionButtons(sc, game);
            case "pok5trade" -> getTradeButtons(sc);
            case "pok6warfare" -> getWarfareButtons(sc);
            case "anarchy1" -> getAnarchy1Buttons(sc);
            case "anarchy2" -> getAnarchy2Buttons(sc);
            case "tf2" -> getTF2Buttons(sc, player);

            case "tf6" -> getTF6Buttons(sc, player);
            case "tf7" -> getTF7Buttons(sc, player);
            case "tf8" -> getTF8Buttons(sc, player);

            case "luminous1" -> getLuminous1Buttons(sc);
            case "luminous9" -> getLuminous9Buttons(sc, player);
            case "luminous2" -> getLuminous2Buttons(sc, player);
            case "luminous7" -> getLuminous7Buttons(sc);
            case "te4construction" -> getThundersEdgeConstructionButtons(sc, game);
            case "te6warfare" -> getThundersEdgeWarfareButtons(sc);
            case "anarchy3" -> getAnarchy3Buttons(sc, player);
            case "anarchy7" -> getAnarchy7Buttons(sc);
            case "anarchy8" -> getAnarchy8Buttons(sc);
            case "anarchy10" -> getAnarchy10Buttons(sc);
            case "anarchy11" -> getAnarchy11Buttons(sc);
            case "pok7technology" -> getTechnologyButtons(sc);
            case "pok8imperial" -> getImperialButtons(sc, game);

            // add your own special button resolutions here as additional cases
            // ignis aurora
            case "ignisaurora3" -> getGenericButtons(sc); // TODO: do it
            case "ignisaurora2" -> getIgnisAuroraSC8Buttons(sc);

            // cryypter
            case "cryypter_3" -> CryypterHelper.getCryypterSC3Buttons(sc);

            case "evenfall3" -> getEvenFall3Buttons(sc);

            // monuments
            case "monuments4construction" -> getMonumentsConstructionButtons(sc, game);
            case "monumentstf4" -> getMonumentsConstructionButtons(sc, game);

            // riftset
            case "riftset_9" -> RiftSetModeService.getSacrificeButtons();

            // unhandled
            default -> getGenericButtons(sc);
        };
    }

    private static List<Button> getThundersEdgeConstructionButtons(int sc, Game game) {
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button buildButton = Buttons.green("constructionPrimary_produce", "[Primary] Use Production");
        Button sdButton = Buttons.CONSTRUCTION_PLACE_1_SPACE_DOCK;
        Button pdsButton = Buttons.CONSTRUCTION_PLACE_1_PDS;
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        if (game.isMonumentToTheAgesMode()) {
            Button facilityButton = Buttons.CONSTRUCTION_PLACE_A_MONUMENT;
            return List.of(followButton, buildButton, sdButton, pdsButton, facilityButton, noFollowButton);
        }
        return List.of(followButton, buildButton, sdButton, pdsButton, noFollowButton);
    }

    private static List<Button> getThundersEdgeWarfareButtons(int sc) {
        Button warfarePrimary = Buttons.blue("primaryOfTeWarfare", "Warfare Tactical Action");
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button homeBuild = Buttons.WARFARE_TE_BUILD_AT_HOME;
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        return List.of(warfarePrimary, followButton, homeBuild, noFollowButton);
    }

    public static void handleSOQueueing(Game game, boolean winnuHero) {
        if (winnuHero) {
            String message =
                    "### No queuing will occur if secrets are drawn off of this. Handle timing yourselves if relevant.";
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message);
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

    private static List<Button> getLeadershipButtons(int sc) {
        Button leadershipGenerateCCButtons = Buttons.SPEND_AND_GAIN_COMMAND_TOKENS;
        // Button exhaust = Buttons.red("leadershipExhaust", "Spend");
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        return List.of(leadershipGenerateCCButtons, noFollowButton);
    }

    private static List<Button> getAnarchy1Buttons(int sc) {
        Button leadershipGenerateCCButtons = Buttons.SPEND_AND_GAIN_COMMAND_TOKENS;
        Button an1 = Buttons.green("primaryOfAnarchy1", "Resolve A Chosen And Unexhausted Secondary");
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        return List.of(leadershipGenerateCCButtons, an1, noFollowButton);
    }

    private static List<Button> getDiplomacyButtons(int sc, Player player) {
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button diploSystemButton = Buttons.blue(player.factionButtonChecker() + "diploSystem", "Diplo A System");
        Button refreshButton = Buttons.DIPLO_READY_2_PLANETS;
        Button noFollowButton = Buttons.red("sc_no_follow_" + sc, "Not Following");
        return List.of(followButton, diploSystemButton, refreshButton, noFollowButton);
    }

    private static List<Button> getTF2Buttons(int sc, Player player) {
        Button start = Buttons.red(player.factionButtonChecker() + "startSplice_2", "Start Splice");
        Button refreshButton = Buttons.green(player.factionButtonChecker() + "diploRefresh2", "Ready 2 Planets");
        Button participate = Buttons.blue("participateInSplice_2", "Participate In Splice");

        Button noFollowButton = Buttons.red("sc_no_follow_" + sc, "Not Following");
        return List.of(start, refreshButton, participate, noFollowButton);
    }

    private static List<Button> getTF6Buttons(int sc, Player player) {
        Button start = Buttons.red(player.factionButtonChecker() + "startSplice_6", "Start Splice");
        Button refreshButton =
                Buttons.green(player.factionButtonChecker() + "primaryOfAnarchy7", "Resolve PRODUCTION In A System");
        Button participate = Buttons.blue("participateInSplice_6", "Participate In Splice");
        Button homeBuild = Buttons.WARFARE_TE_BUILD_AT_HOME;

        Button noFollowButton = Buttons.red("sc_no_follow_" + sc, "Not Following");
        return List.of(start, refreshButton, homeBuild, participate, noFollowButton);
    }

    private static List<Button> getTF7Buttons(int sc, Player player) {
        Button start = Buttons.red(player.factionButtonChecker() + "startSplice_7", "Start Splice");
        Button refreshButton = Buttons.green(
                player.factionButtonChecker() + "addMagusSpliceCard", "Spend 3R And 3I To Add A Splice Card");
        Button participate = Buttons.blue("participateInSplice_7", "Participate In Splice");
        Button noFollowButton = Buttons.red("sc_no_follow_" + sc, "Not Following");
        return List.of(start, refreshButton, participate, noFollowButton);
    }

    private static List<Button> getAnarchy2Buttons(int sc) {
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button diploSystemButton = Buttons.READY_A_COMPONENT;
        Button refreshButton = Buttons.DIPLO_READY_PLANETS;

        Button noFollowButton = Buttons.red("sc_no_follow_" + sc, "Not Following");
        return List.of(followButton, diploSystemButton, refreshButton, noFollowButton);
    }

    private static List<Button> getLuminous1Buttons(int sc) {
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button diploSystemButton = Buttons.gray("anarchy2secondary", "Ready A Relic, Technology, Or Agent.");
        Button refreshButton = Buttons.DIPLO_READY_PLANETS;
        Button redi = Buttons.green("redistributeCCButtons", "Redistribute Command Tokens");
        Button noFollowButton = Buttons.red("sc_no_follow_" + sc, "Not Following");
        return List.of(followButton, redi, diploSystemButton, refreshButton, noFollowButton);
    }

    private static List<Button> getAnarchy3Buttons(int sc, Player player) {
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button diploSystemButton = Buttons.blue(player.factionButtonChecker() + "diploSystem", "Diplo A System");
        Button refreshButton = Buttons.gray("anarchy3secondary", "Perform Unchosen Or Exhausted Secondary");

        Button noFollowButton = Buttons.red("sc_no_follow_" + sc, "Not Following");
        return List.of(followButton, diploSystemButton, refreshButton, noFollowButton);
    }

    private static List<Button> getLuminous2Buttons(int sc, Player player) {
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button diploSystemButton = Buttons.blue(player.factionButtonChecker() + "diploSystem", "Diplo A System");
        Button draw1AC = Buttons.gray("lumiACdraw", "Draw 1 Action Card", CardEmojis.getACEmoji(player));
        Button refreshButton = Buttons.gray("exploreAPlanet", "Explore a planet");
        Button noFollowButton = Buttons.red("sc_no_follow_" + sc, "Not Following");
        return List.of(followButton, diploSystemButton, draw1AC, refreshButton, noFollowButton);
    }

    private static List<Button> getLuminous9Buttons(int sc, Player player) {
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button scoreAnObjective =
                Buttons.gray(player.factionButtonChecker() + "scoreAnObjective", "Score A Public", CardEmojis.Public1);
        Button refreshButton = Buttons.gray("anarchy3secondary", "Perform Exhausted Secondary");

        Button noFollowButton = Buttons.red("sc_no_follow_" + sc, "Not Following");
        return List.of(followButton, scoreAnObjective, refreshButton, noFollowButton);
    }

    private static List<Button> getPoliticsButtons(int sc) {
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        Button draw2AC = Buttons.SC_DRAW_2_ACTION_CARDS;
        return List.of(followButton, noFollowButton, draw2AC);
    }

    private static List<Button> getEvenFall3Buttons(int sc) {
        Button primaryButton = Buttons.green("resolveEvenFall3Primary", "Resolve Primary", ExploreEmojis.Relic);
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        Button draw2AC = Buttons.SC_DRAW_2_ACTION_CARDS;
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
    private static List<Button> getConstructionButtons(int sc, Game game) {
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button sdButton = Buttons.CONSTRUCTION_PLACE_1_SPACE_DOCK;
        Button pdsButton = Buttons.CONSTRUCTION_PLACE_1_PDS;
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        if (game.isFacilitiesMode()) {
            Button facilityButton = Buttons.green("construction_facility", "Place A Facility");
            return List.of(followButton, sdButton, pdsButton, facilityButton, noFollowButton);
        }
        if (game.isMonumentToTheAgesMode()) {
            Button facilityButton = Buttons.CONSTRUCTION_PLACE_A_MONUMENT;
            return List.of(followButton, sdButton, pdsButton, facilityButton, noFollowButton);
        }
        return List.of(followButton, sdButton, pdsButton, noFollowButton);
    }

    private static List<Button> getTradeButtons(int sc) {
        // Button tradePrimary = Buttons.green("trade_primary", "Resolve Primary");
        Button followButton = Buttons.green("sc_trade_follow", "Spend A Strategy Token");
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        Button refreshAndWash = Buttons.gray("sc_refresh_and_wash", "Replenish and Wash", MiscEmojis.Wash);
        Button refresh = Buttons.REPLENISH_COMMODITIES;
        return List.of(followButton, noFollowButton, refresh, refreshAndWash);
    }

    private static List<Button> getWarfareButtons(int sc) {
        Button warfarePrimary = Buttons.blue("primaryOfWarfare", "Do Warfare Primary");
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button homeBuild = Buttons.WARFARE_BUILD_AT_HOME;
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        return List.of(warfarePrimary, followButton, homeBuild, noFollowButton);
    }

    private static List<Button> getAnarchy8Buttons(int sc) {
        Button warfarePrimary = Buttons.blue("primaryOfWarfare", "Do Warfare Primary");
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button homeBuild = Buttons.green("resolveAnarchy8Secondary", "Lift a token");
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        return List.of(warfarePrimary, followButton, homeBuild, noFollowButton);
    }

    private static List<Button> getAnarchy7Buttons(int sc) {
        Button warfarePrimary = Buttons.blue("primaryOfAnarchy7", "Resolve PRODUCTION in a system");
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button homeBuild = Buttons.WARFARE_BUILD_AT_HOME;
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        return List.of(warfarePrimary, followButton, homeBuild, noFollowButton);
    }

    private static List<Button> getLuminous7Buttons(int sc) {
        Button warfarePrimary = Buttons.blue("primaryOfWarfare", "Do Warfare Primary");
        Button warfarePrimary2 = Buttons.blue("primaryOfLumi7", "Resolve PRODUCTION in a system");
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button homeBuild = Buttons.WARFARE_BUILD_AT_HOME;
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        return List.of(warfarePrimary, warfarePrimary2, followButton, homeBuild, noFollowButton);
    }

    private static List<Button> getTechnologyButtons(int sc) {
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        Button getTech = Buttons.green("acquireATechWithSC_first", "Get a Technology");
        return List.of(followButton, getTech, noFollowButton);
    }

    private static List<Button> getImperialButtons(int sc, Game game) {
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        Button drawSo = Buttons.SC_DRAW_SECRET_OBJECTIVE;
        Button scoreImperial = Buttons.gray("score_imperial", "Score Imperial", PlanetEmojis.Mecatol);
        if ("evenfall_sc".equalsIgnoreCase(game.getScSetID())) {
            scoreImperial = Buttons.gray("drawRelic_sc", "Draw Relic", ExploreEmojis.Relic);
        }
        Button scoreAnObjective = Buttons.gray("scoreAnObjective", "Score A Public", CardEmojis.Public1);
        return List.of(followButton, noFollowButton, drawSo, scoreImperial, scoreAnObjective);
    }

    private static List<Button> getTF8Buttons(int sc, Player player) {
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        Button drawSo = Buttons.SC_DRAW_SECRET_OBJECTIVE;
        Button drawP = Buttons.gray("drawParadigm", "Draw Paradigm");
        Button scoreImperial =
                Buttons.gray(player.factionButtonChecker() + "score_imperial", "Score Imperial", PlanetEmojis.Mecatol);
        Button scoreAnObjective =
                Buttons.gray(player.factionButtonChecker() + "scoreAnObjective", "Score A Public", CardEmojis.Public1);
        return List.of(followButton, noFollowButton, drawSo, drawP, scoreImperial, scoreAnObjective);
    }

    private static List<Button> getAnarchy10Buttons(int sc) {
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        Button drawSo = Buttons.gray("anarchy10PeekStart", "Peek at Public", CardEmojis.Public1);
        Button scoreAnObjective = Buttons.gray("scoreAnObjective", "Score A Public", CardEmojis.Public1);
        return List.of(followButton, noFollowButton, drawSo, scoreAnObjective);
    }

    private static List<Button> getAnarchy11Buttons(int sc) {
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        Button drawSo = Buttons.SC_DRAW_SECRET_OBJECTIVE;
        Button scoreImperial = Buttons.gray("score_imperial", "Score Imperial", PlanetEmojis.Mecatol);
        Button scoreAnObjective = Buttons.blue("get_so_score_buttons", "Score A Secret Objective");
        Button reverseOrder = Buttons.gray("reverseSpeakerOrder", "Reverse Speaker Order", MiscEmojis.SpeakerToken);
        return List.of(followButton, noFollowButton, drawSo, scoreImperial, scoreAnObjective, reverseOrder);
    }

    private static List<Button> getGenericButtons(int sc) {
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        return List.of(followButton, noFollowButton);
    }

    private static List<Button> getIgnisAuroraSC8Buttons(int sc) {
        Button primary = Buttons.blue("ignisAuroraSC8Primary", "[Primary] Gain Relic & Reveal Event");
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button secondary = Buttons.green("ignisAuroraSC8Secondary", "Draw Unknown Relic Fragment", ExploreEmojis.UFrag);
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        return List.of(primary, followButton, secondary, noFollowButton);
    }

    /**
     * @return buttons which hit {@link ButtonHelperSCs#construction}
     */
    private static List<Button> getMonumentsConstructionButtons(int sc, Game game) {
        Button followButton = Buttons.green("sc_follow_" + sc, "Spend A Strategy Token");
        Button buildButton = Buttons.green("constructionPrimary_produce", "[Primary] Use Production");
        Button sdButton = Buttons.CONSTRUCTION_PLACE_1_SPACE_DOCK;
        Button pdsButton = Buttons.CONSTRUCTION_PLACE_1_PDS;
        Button monumentButton = Buttons.green("construction_monument", "Place 1 Monument", UnitEmojis.Monument);
        Button noFollowButton = Buttons.blue("sc_no_follow_" + sc, "Not Following");
        List<Button> buttons = new ArrayList<>(List.of(followButton, buildButton, sdButton, pdsButton, monumentButton));
        if (game.isFacilitiesMode()) {
            buttons.add(Buttons.green("construction_facility", "Place A Facility"));
        }
        if (game.isMonumentToTheAgesMode()) {
            buttons.add(Buttons.CONSTRUCTION_PLACE_A_MONUMENT);
        }
        buttons.add(noFollowButton);
        return buttons;
    }
}
