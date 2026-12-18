package ti4.service.turn;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir.ChoirAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.SarcosaHeroHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.UydaiUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.verydith.VerydithAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.tyris.TyrisBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.planet.MnemosyneLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.planet.NiflheimLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.planet.RefractureLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsDSButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperActionCards;
import ti4.helpers.ButtonHelperCommanders;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.DiscordantStarsHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.SecretObjectiveHelper;
import ti4.helpers.StatusHelper;
import ti4.helpers.Units.UnitType;
import ti4.helpers.omega_phase.PriorityTrackHelper;
import ti4.helpers.thirtyk.ThirtyKSecretHooks;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.game.MonumentsService;
import ti4.service.leader.agent.modules.homebrew.theodisi.RevenantArcanumAgent;
import ti4.service.unit.AddUnitService;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;
import ti4.spring.service.gameevent.TurnActionLog;

@UtilityClass
public class PassService {

    public static void passPlayerForRound(
            GenericInteractionCreateEvent event, Game game, Player player, boolean autoPass) {
        if (game.isFowMode() && !player.isActivePlayer() && !autoPass) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    TurnMessages.notActivePlayerToPass(),
                    Lang.forCorrectChannel(player),
                    game);
            return;
        }
        UydaiUnitHandler.offerDeathCommandosPlacement(event, game, player);

        ChoirAbilityHandler.syncMorbidHarmony(player);
        player.setPassed(true);
        XyrixPromissoryHandler.placeFrontierTokenOnPass(game, player);
        TheodisiMonumentsHandler.resolveTempleOfTheVoid(game, player);
        MigoAbilityHandler.offerCerebralArchiveResearch(game, player);
        ThirtyKSecretHooks.onPassed(game, player);
        GameEventService.commit(game, GameEventType.TURN, player, TurnActionLog.turnPayload(game, true));
        ButtonHelperFactionSpecific.offerDeathBinding(game, player);
        SarcosaHeroHandler.offerPassAbility(game, player);
        NiflheimLegendaryButtonHandler.offerHvergelmirsHaze(event, game, player);
        RefractureLegendaryButtonHandler.offerLekythoi(game, player);
        MnemosyneLegendaryButtonHandler.offerOnPass(game, player);
        VerydithAbilitiesHandler.getMandateButtons(event, player, game);
        RevenantArcanumAgent.offerAfterPass(game, player);
        if (game.playerHasLeaderUnlockedOrAlliance(player, "olradincommander")) {
            ButtonHelperCommanders.olradinCommanderStep1(player, game);
        }
        ButtonHelperActionCards.checkForPlayingBountyContracts(game, player);
        ButtonHelperActionCards.checkForPlayingStrategicFocus(game, player);
        if (player.getPlanets().contains("petra")
                && !player.getExhaustedPlanetsAbilities().contains("petra")) {
            SupportedLanguage lang = Lang.forCorrectChannel(player);
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "planetAbilityExhaust_petra",
                    TurnMessages.petraButton(Mapper.getPlanet("petra").getLegendaryAbilityName()),
                    lang));
            buttons.add(Buttons.declineDeleteButtons(lang));

            MessageHelper.sendMessageToCorrectChannelWithButtons(player, TurnMessages.petraPrompt(player), buttons);
        }
        game.setStoredValue(
                "currentActionSummary" + player.getFaction(),
                game.getStoredValue("currentActionSummary" + player.getFaction()) + " Passed.");

        List<Msg> text = new ArrayList<>();
        text.add(TurnMessages.passed(player, autoPass));
        if (autoPass
                && player.getPlanets().contains("ordinian")
                && !player.getExhaustedPlanetsAbilities().contains("ordinian")) {
            text.add(TurnMessages.ordinianUnused());
        }

        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(), TurnMessages.build(text, Lang.forCorrectChannel(player)));
        if (player.hasTech("absol_aida")) {
            MessageHelper.sendMessageToCorrectChannel(player, TurnMessages.aiDevelopmentAlgorithmOffer(player));
            if (!player.hasAbility("propagation")) {
                MessageHelper.sendMessageToCorrectChannelWithButtons(
                        player,
                        TurnMessages.aiDevelopmentAlgorithmButtonPrompt(player),
                        Collections.singletonList(Buttons.getAUnitTechWithInf(Lang.of(game))));
            } else {
                List<Button> buttons = ButtonHelper.getGainCCButtons(player);
                MessageHelper.sendMessageToCorrectChannelWithButtons(
                        player,
                        TurnMessages.aiDevelopmentAlgorithmPropagation(player, player.getCCRepresentation()),
                        buttons);
                game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
            }
        }
        if (player.hasAbility("deliberate_action")
                && (player.getTacticalCC() == 0 || player.getStrategicCC() == 0 || player.getFleetCC() == 0)) {
            MessageHelper.sendMessageToCorrectChannel(player, TurnMessages.deliberateActionOffer(player));
            List<Button> buttons = ButtonHelper.getGainCCButtons(player);
            MessageHelper.sendMessageToCorrectChannelWithButtons(
                    player, TurnMessages.deliberateActionTokens(player, player.getCCRepresentation()), buttons);
        }
        if (player.hasTech("lgf_br")) {
            String mecatol = game.mecatols().stream()
                    .filter(planet -> "mr".equals(planet) || "mrte".equals(planet))
                    .findFirst()
                    .orElse(null);
            UnitHolder planetHolder = mecatol == null ? null : game.getUnitHolderFromPlanet(mecatol);
            boolean canCoexist = planetHolder != null
                    && game.getRealPlayers().stream()
                            .filter(otherPlayer -> !otherPlayer.equals(player))
                            .anyMatch(otherPlayer -> FoWHelper.playerHasUnitsOnPlanet(otherPlayer, planetHolder));
            if (canCoexist && mecatol != null) {
                String priorCoexistenceFlag = game.getStoredValue("coexistFlag");
                game.setStoredValue("coexistFlag", "yes");
                try {
                    int infantryBefore = planetHolder.getUnitCount(UnitType.Infantry, player.getColor());
                    AddUnitService.addUnits(
                            event, game.getTileFromPlanet(mecatol), game, player.getColor(), "2 infantry " + mecatol);
                    if (planetHolder.getUnitCount(UnitType.Infantry, player.getColor()) == infantryBefore + 2) {
                        MessageHelper.sendMessageToCorrectChannel(player, TurnMessages.lazaxGateFoldingPlaced(player));
                    } else {
                        MessageHelper.sendMessageToCorrectChannel(player, TurnMessages.lazaxGateFoldingFailed(player));
                    }
                } finally {
                    if (priorCoexistenceFlag.isEmpty()) {
                        game.removeStoredValue("coexistFlag");
                    } else {
                        game.setStoredValue("coexistFlag", priorCoexistenceFlag);
                    }
                }
            } else {
                MessageHelper.sendMessageToCorrectChannel(player, TurnMessages.lazaxGateFoldingNoOtherUnits(player));
            }
        }
        // if (player.hasAbility("bestow")) {
        //     String msg = player.getRepresentation() + ", since you have the _Bestow_ Honor card,"
        //             + " you can allow your neighbors to each gain 2 commodities with the below button. If you do, for
        // each one that does you will gain 1 commodity.";
        //     MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        //     List<Button> buttons = new ArrayList<>();
        //     buttons.add(Buttons.green("startBestow", "Allow Neighbors To Gain 2 Commodities"));
        //     buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
        //     MessageHelper.sendMessageToChannelWithButtons(
        //             player.getCorrectChannel(), "Use buttons to resolve.", buttons);
        // }
        if (player.hasTech("dskolug")) {
            int oldComm = player.getCommodities();
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player) {
                    continue;
                }
                if (p2.isPassed()) {
                    player.setCommodities(Math.min(player.getCommoditiesTotal(), player.getCommodities() + 1));
                }
            }
            if (player.getCommodities() > oldComm) {
                MessageHelper.sendMessageToCorrectChannel(
                        player, TurnMessages.appliedBiothermics(player, oldComm, player.getCommodities()));
            }
        }
        if (game.isMonumentsMode() && MonumentsService.isMonumentOnBoard(game, player, "arborec_monument")) {
            List<Button> buttons = MonumentsButtonHandler.getArborecMonumentPlacementButtons(game, player);
            if (!buttons.isEmpty()) {
                MessageHelper.sendMessageToCorrectChannelWithButtons(
                        player, TurnMessages.flaahOrbitals(player), buttons);
            }
        }
        MonumentsDSButtonHandler.offerKolumeMonumentButton(game, player);

        if (game.hasAnyPriorityTrackMode()) {
            PriorityTrackHelper.AssignPlayerToPriority(game, player, null);
        }

        DiscordantStarsHelper.checkKjalengardMechs(event, player, game);

        if ("yes".equals(game.getStoredValue("autoProveEndurance_" + player.getFaction()))) {
            for (Map.Entry<String, Integer> so : player.getSecrets().entrySet()) {
                if ("pe".equals(so.getKey())) {
                    boolean wonGame = SecretObjectiveHelper.scoreSO(
                            event,
                            game,
                            player,
                            so.getValue(),
                            (game.isFowMode() ? player.getPrivateChannel() : game.getMainGameChannel()));
                    if (wonGame) {
                        return;
                    }

                    break;
                }
            }
        }

        Player tyris =
                game.getPlayersFromBreakthrough("tyrisbt").stream().findFirst().orElse(null);
        if (tyris != null && tyris.hasUnlockedBreakthrough("tyrisbt")) {
            TyrisBreakthroughHandler.handlePlayerPassed(game, tyris);
        }
        EndTurnService.pingNextPlayer(event, game, player, true);
        if (!autoPass) {
            StatusHelper.offerPreScoringButtons(game, player);
        }
        ButtonHelper.updateMap(
                game, event, TurnMessages.passMapCaption(player, player.getInRoundTurnCount(), game.getRound()));
    }
}
