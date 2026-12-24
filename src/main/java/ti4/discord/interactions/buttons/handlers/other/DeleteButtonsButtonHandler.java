package ti4.discord.interactions.buttons.handlers.other;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.DoneButtonKind;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.EmergencyAppropriationsLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.PriorityRequisitionLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.SharedResourcesLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.WildlifePreservationLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.commandcounter.CommandTokenChangeMessage;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.axis.AxisPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.ghoti.GhotiTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.ghoti.GhotiUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.nokar.NokarTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir.ChoirTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.iron.IronBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoHarvestHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirRootCardHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.valdyrjur.ValdyrjurAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.valdyrjur.ValdyrjurLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ardentia.ArdentiaAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.myrr.MyrrAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.myrr.MyrrBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesThroneHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament.ObsidianPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.planet.IxthLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.planet.SvartalfheimLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsDSButtonHandler;
import ti4.discord.interactions.buttons.ids.ExhaustTechIds;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperCommanders;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.ButtonHelperModifyUnits;
import ti4.helpers.ButtonHelperTacticalAction;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.Helper;
import ti4.helpers.PromissoryNoteHelper;
import ti4.helpers.bluereverie.BlueReverieTechHelper;
import ti4.helpers.thirtyk.ThirtyKExploreHooks;
import ti4.helpers.thirtyk.ThirtyKRelicHooks;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.message.SpendSummaries;
import ti4.service.abilities.MahactTokenService;
import ti4.service.breakthrough.AutoFactoriesService;
import ti4.service.breakthrough.EidolonMaximumService;
import ti4.service.breakthrough.ParticleSynthesisService;
import ti4.service.breakthrough.TheIconService;
import ti4.service.combat.StartCombatService;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.TechEmojis;
import ti4.service.fow.LoreService;
import ti4.service.game.MonumentsService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.agent.AgentLifecycle;
import ti4.service.leader.agent.modules.MercerAgent;
import ti4.service.leader.agent.modules.WinnuAgent;
import ti4.service.leader.agent.modules.homebrew.GhotiAgent;
import ti4.service.leader.agent.modules.homebrew.GledgeAgent;
import ti4.service.leader.agent.modules.homebrew.LunariumAgent;
import ti4.service.leader.agent.modules.homebrew.MortheusAgent;
import ti4.service.leader.agent.modules.homebrew.RohDhnaAgent;
import ti4.service.tactical.TacticalMessages;
import ti4.service.turn.StartTurnService;
import ti4.spring.service.gameevent.GameEventDraft;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;
import ti4.spring.service.gameevent.GameSubEvent;

@UtilityClass
class DeleteButtonsButtonHandler {

    private static boolean isCommandTokenKind(DoneButtonKind kind) {
        return kind == DoneButtonKind.GAINING_CC
                || kind == DoneButtonKind.REDISTRIBUTING_CC
                || kind == DoneButtonKind.LOSING_CC
                || kind == DoneButtonKind.LOSING_FLEET;
    }

    @ButtonHandler("deleteButtons")
    public static void deleteButtons(ButtonInteractionEvent event, String buttonID, Game game, Player player) {
        DoneButtonKind kind = DoneButtonKind.resolve(buttonID, event.getButton().getLabel());
        buttonID = DoneButtonKind.toLegacyHandlerId(buttonID).replace("deleteButtons_", "");
        String editedMessage = event.getMessage().getContentRaw();
        if (kind == DoneButtonKind.EXHAUSTING) {
            GhotiTechHandler.offerSecondSystem(game, player, buttonID);
        }
        Optional<CommandTokenChangeMessage.Change> ccChange = isCommandTokenKind(kind)
                ? CommandTokenChangeMessage.find(game, player, event.getMessageId(), editedMessage)
                : Optional.empty();
        if (ccChange.isPresent()) {

            String finalCCs = player.getTacticalCC() + "/" + player.getFleetCC() + "/" + player.getStrategicCC();
            String shortCCs = ccChange.get().originalCCs();
            boolean showsNetGain = ccChange.get().showsNetGain();
            int netGain = 0;
            if (showsNetGain) {
                boolean cyber = false;
                boolean malevolency = ObsidianPromissoryHandler.losesFleetTokenToMalevolency(player);
                netGain = ButtonHelper.checkNetGain(player, shortCCs);
                for (String pn : player.getPromissoryNotes().keySet()) {
                    if (!player.ownsPromissoryNote("ce") && "ce".equalsIgnoreCase(pn)) {
                        cyber = true;
                    }
                }
                if ("statusHomework".equalsIgnoreCase(game.getPhaseOfGame())) {
                    if (malevolency && !player.getMahactCC().isEmpty()) {
                        malevolency = false;
                        MahactTokenService.removeFleetCC(game, player, "due to _Malevolency_");
                    }
                    if (player.hasAbility("versatile")
                            || player.hasTech("hm")
                            || cyber
                            || malevolency
                            || player.hasTech("tf-inheritancesystems")) {
                        int properGain = 2;
                        String reasons = "";
                        if (player.hasAbility("versatile")) {
                            properGain += 1;
                            reasons = "**Versatile**";
                        }
                        if (player.hasTech("hm")) {
                            properGain += 1;
                            reasons += (properGain == 3 ? "" : ", ") + "_Hyper Metabolism_";
                        }
                        if (player.hasTech("tf-inheritancesystems")) {
                            properGain += 1;
                            reasons += (properGain == 3 ? "" : ", ") + "_Inheritance Systems_";
                        }
                        if (game.playerHasLeaderUnlockedOrAlliance(player, "ardentiacommander")) {
                            properGain += 1;
                            reasons += (properGain == 3 ? "" : ", ") + "_Serisi Sithis_, the Ardentia Commander";
                        }
                        if (malevolency) {
                            properGain -= 1;
                            reasons += (properGain == 1 ? "" : ", ") + "_Malevolency_";
                        }
                        if (cyber) {
                            properGain += 1;
                            reasons += (properGain == 3 ? "" : ", ") + "_Cybernetic Enhancements_";
                        }
                        if (netGain != properGain) {
                            MessageHelper.sendMessageToChannel(
                                    player.getCorrectChannel(),
                                    TacticalMessages.build(
                                            Msg.of("tactical.done.tokens.expectedGain")
                                                    .with("player", Arg.player(player, PlayerForm.UNFOGGED))
                                                    .with("count", Arg.count(properGain))
                                                    .with("reasons", Arg.raw(reasons)),
                                            player));
                        } else {
                            if (netGain > 2 && cyber) {
                                PromissoryNoteHelper.resolvePNPlay("ce", player, game, event);
                            }
                        }
                    }
                    if (game.isFowMode()) {
                        MessageHelper.sendMessageToChannel(
                                player.getPrivateChannel(),
                                TacticalMessages.build(
                                        Msg.of("tactical.done.homeworkReminder")
                                                .with("agenda", game.isCustodiansScored() ? "yes" : "no")
                                                .with(
                                                        "url",
                                                        Arg.raw(game.getMainGameChannel()
                                                                .getJumpUrl())),
                                        player));
                    }
                }
                player.setTotalExpenses(player.getTotalExpenses() + netGain * 3);
            }

            boolean leadership = "leadership".equalsIgnoreCase(buttonID);
            boolean showsInitial = kind == DoneButtonKind.REDISTRIBUTING_CC || leadership;
            String allocation = TacticalMessages.build(
                    Msg.of(showsInitial ? "tactical.done.tokens.redistributed" : "tactical.done.tokens.final")
                            .with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                            .with("initial", Arg.raw(shortCCs))
                            .with("final", Arg.raw(finalCCs))
                            .with("showGain", showsNetGain ? "yes" : "no")
                            .with("gain", Arg.count(netGain)),
                    player);
            if (kind != DoneButtonKind.REDISTRIBUTING_CC && leadership) {
                game.setStoredValue("ledSpend" + player.getFaction(), "");
                ButtonHelper.sendMessageToRightStratThread(player, game, allocation, "leadership");
            } else {
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), allocation);
            }
            ButtonHelper.checkFleetInEveryTile(player, game);
        }
        if (kind == DoneButtonKind.GAINING_CC && "leadership".equalsIgnoreCase(buttonID)) {
            MonumentsDSButtonHandler.offerFreeSystemsMonumentPromissoryReveal(game, player);
        }
        if (kind == DoneButtonKind.PRODUCING && buttonID.startsWith("florzenMonument_")) {
            MonumentsDSButtonHandler.resolveFlorzenStasisProduction(game, player, buttonID);
            ButtonHelper.deleteMessage(event);
            return;
        }
        if ((kind == DoneButtonKind.EXHAUSTING || kind == DoneButtonKind.PRODUCING)) {
            Tile tile = null;
            if (kind == DoneButtonKind.PRODUCING && buttonID.contains("_")) {
                String pos = buttonID.split("_")[1];
                buttonID = buttonID.split("_")[0];
                tile = game.getTileByPosition(pos);
                game.setStoredValue(
                        "currentActionSummary" + player.getFaction(),
                        game.getStoredValue("currentActionSummary" + player.getFaction()) + " Produced units in "
                                + tile.getRepresentationForButtons() + ".");
                if (MyrrBreakthroughHandler.usedUnitProduction(buttonID)) {
                    game.setStoredValue(
                            MyrrBreakthroughHandler.PRODUCTION_USED_KEY + player.getFaction(), buttonID + "|" + pos);
                }
                BlueReverieTechHelper.offerProductionBiomes(game, player);
            }
            if (kind == DoneButtonKind.EXHAUSTING
                    && player.hasAbility("amalgamation")
                    && !game.getStoredValue("amalgAmount").isEmpty()) {
                editedMessage = Helper.buildSpentThingsMessage(player, game, "res");
            }
            if (kind != DoneButtonKind.PRODUCING) {
                ButtonHelper.sendMessageToRightStratThread(player, game, editedMessage, buttonID);
            }
            if ("skarnathBuild".equalsIgnoreCase(buttonID)) {
                ThronesThroneHandler.clearSkarnathDiscount(game, player);
            }
            if (kind == DoneButtonKind.PRODUCING && buttonID.startsWith("thurvialiHeroPlacement_")) {
                ThurvialiLeadersHandler.finishThurvialiHeroPlacement(event, game, player);
                ButtonHelper.deleteMessage(event);
                return;
            }
            if (kind == DoneButtonKind.PRODUCING && "valdyrjurHero".equalsIgnoreCase(buttonID)) {
                ValdyrjurLeadersHandler.offerHeroProductionOrHallow(game, player);
            }
            if (kind == DoneButtonKind.PRODUCING) {
                NokarTechHandler.finish(event, game, player, tile, buttonID);
                CommanderUnlockCheckService.checkPlayer(player, "revenantponthous");
                RevenantLeadersHandler.offerRevPonthousCommander(game, player, tile);
                SvartalfheimLegendaryButtonHandler.offerAndvarisArtificing(event, game, player);
                if (game.isMonumentsMode()) {
                    if (MonumentsService.isMonumentOnBoard(game, player, "sol_monument")) {
                        MonumentsButtonHandler.offerCenotaphAfterProduction(game, player);
                    }
                    if (MonumentsService.isMonumentOnBoard(game, player, "axis_monument")
                            && MonumentsDSButtonHandler.producedNonFighterShipInMonumentSystem(game, player)) {
                        player.gainTG(1, true);

                        MessageHelper.sendMessageToChannel(
                                player.getCorrectChannel(),
                                player.getRepresentation()
                                        + ", gained 1 trade good due to producing at least 1 non-fighter ship in the system containing _Anvil of Atlas_.");
                    }
                }
                event.getChannel().getHistory().retrievePast(2).queue(messageHistory -> {
                    Message previousMessage = messageHistory.get(1);
                    if (SpendSummaries.isSpendSummary(game, previousMessage)) {
                        previousMessage.delete().queue(Consumers.nop(), BotLogger::catchRestError);
                        SpendSummaries.untag(game, previousMessage);
                    }
                });
                AutoFactoriesService.resolveAutoFactories(game, player, buttonID);
                ThirtyKRelicHooks.afterProduction(game, player);
                ThirtyKExploreHooks.afterProduction(event, game, player);
                VaettirAbilityHandler.offerCommunion(game, player, tile);
                TheIconService.checkAndSendIconButton(event, game, player, buttonID);
                EidolonMaximumService.sendEidolonMaximumFlipButtons(game, player);
                int cost = Helper.calculateCostOfProducedUnits(player, game, true, false);
                cost = ThurvialiLeadersHandler.applyThurvialiHeroProductionDiscount(game, player, cost);
                cost = IronBreakthroughHandler.applyHyperstaticRelayProductionDiscount(game, player, cost);
                cost = MigoHarvestHandler.applyYellowHarvestProductionDiscount(game, player, cost);
                cost = VaettirRootCardHandler.applyIndustrialRootProductionDiscount(game, player, cost);
                cost = ValdyrjurAbilityHandler.applyLonghouseProductionDiscount(game, player, cost);
                cost = ThirtyKRelicHooks.applyProductionDiscount(player, cost);
                Map<String, Integer> unitsMap = new HashMap<>();
                for (Map.Entry<String, Integer> entry :
                        player.getCurrentProducedUnits().entrySet()) {
                    String unitId = entry.getKey().split("_")[0];
                    unitsMap.merge(unitId, entry.getValue(), Integer::sum);
                }
                if (unitsMap.values().stream().anyMatch(count -> count > 0)) {
                    GhotiTechHandler.offerParallelProduction(game, player);
                    GhotiUnitHandler.offerMechPlacement(game, player, tile, unitsMap);
                }
                if (unitsMap.isEmpty()) {
                    ButtonHelper.sendMessageToRightStratThread(player, game, editedMessage, buttonID);
                } else {
                    ButtonHelper.sendMessageToRightStratThread(player, game, editedMessage, buttonID);
                }
                // Only tactical-action builds belong to the tactical draft; the draft is game-global, so an
                // unscoped stage would swallow other players' warfare/construction builds into the active
                // player's tactical action.
                boolean tacticalBuild = buttonID.contains("tacticalAction");
                if (tacticalBuild || !unitsMap.isEmpty()) {
                    GameSubEvent.Production produced = new GameSubEvent.Production(
                            tile == null ? null : tile.getPosition(), unitsMap, cost, buttonID);
                    if (!tacticalBuild || !GameEventDraft.stage(game, produced)) {
                        Map<String, Object> payload = new HashMap<>();
                        if (produced.tile() != null) {
                            payload.put("tile", produced.tile());
                        }
                        payload.put("units", produced.units());
                        payload.put("cost", produced.cost());
                        payload.put("source", produced.source());
                        GameEventService.commit(game, GameEventType.PRODUCTION, player, payload);
                    }
                }
                game.setStoredValue("producedUnitCostFor" + player.getFaction(), "" + cost);
                player.setTotalExpenses(player.getTotalExpenses() + cost);
                SupportedLanguage lang = TacticalMessages.lang(player);
                String message2 = TacticalMessages.build(
                        Msg.of("tactical.production.choosePlanetsToPay")
                                .with("player", Arg.player(player, PlayerForm.UNFOGGED))
                                .with("cost", String.valueOf(cost)),
                        lang);
                boolean warM = player.getSpentThingsThisWindow().contains("warmachine");
                boolean industrySecrets =
                        player.getSpentThingsThisWindow().contains(AxisPromissoryHandler.PRODUCTION_MARKER);

                List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "res");

                if (player.hasTechReady("htp")
                        && !"muaatagent".equalsIgnoreCase(buttonID)
                        && !"arboHeroBuild".equalsIgnoreCase(buttonID)
                        && !"solBtBuild".equalsIgnoreCase(buttonID)) {
                    buttons.add(Buttons.red(
                            ExhaustTechIds.plain("htp"),
                            Msg.of("tactical.production.hegemonicTradePolicy.button"),
                            lang,
                            FactionEmojis.Winnu));
                }
                if ((game.playerHasLeaderUnlockedOrAlliance(player, "titanscommander")
                                || player.hasTech("tf-abundance"))
                        && !"muaatagent".equalsIgnoreCase(buttonID)
                        && !"arboHeroBuild".equalsIgnoreCase(buttonID)
                        && !buttonID.contains("integrated")
                        && !"solBtBuild".equalsIgnoreCase(buttonID)
                        && !buttonID.contains("generic")) {
                    ButtonHelperCommanders.titansCommanderUsage(event, game, player);
                }
                if (player.hasTechReady("dsbenty")
                        && !"muaatagent".equalsIgnoreCase(buttonID)
                        && !"arboHeroBuild".equalsIgnoreCase(buttonID)
                        && !"solBtBuild".equalsIgnoreCase(buttonID)
                        && !buttonID.contains("integrated")) {
                    buttons.add(Buttons.green(
                            "exhaustTech_dsbenty",
                            Msg.of("common.game.replicators.button"),
                            Lang.of(game),
                            FactionEmojis.bentor));
                }
                if (ButtonHelper.getNumberOfUnitUpgrades(player) > 0
                        && player.hasTechReady("aida")
                        && !"muaatagent".equalsIgnoreCase(buttonID)
                        && !"arboHeroBuild".equalsIgnoreCase(buttonID)
                        && !"solBtBuild".equalsIgnoreCase(buttonID)
                        && !buttonID.contains("integrated")) {
                    buttons.add(Buttons.red(
                            ExhaustTechIds.countingResources("aida"),
                            Msg.of("tactical.production.aiDevelopmentAlgorithm.button")
                                    .with("count", String.valueOf(ButtonHelper.getNumberOfUnitUpgrades(player))),
                            lang,
                            TechEmojis.WarfareTech));
                }
                if (player.hasTech("st")
                        && !"muaatagent".equalsIgnoreCase(buttonID)
                        && !"arboHeroBuild".equalsIgnoreCase(buttonID)
                        && !"solBtBuild".equalsIgnoreCase(buttonID)
                        && !buttonID.contains("integrated")) {
                    buttons.add(Buttons.red(
                            "useTech_st",
                            Msg.of("tactical.production.sarweenTools.button"),
                            lang,
                            TechEmojis.CyberneticTech));
                }
                if (IxthLegendaryButtonHandler.canUseImperialShipyard(player, tile)) {
                    buttons.add(Buttons.red(
                            "useAlpertCostReduction", Msg.of("common.game.shipyard.button"), Lang.of(game)));
                }
                if (player.hasTechReady("tf-sledfactories")
                        && !"muaatagent".equalsIgnoreCase(buttonID)
                        && !"arboHeroBuild".equalsIgnoreCase(buttonID)
                        && !"solBtBuild".equalsIgnoreCase(buttonID)
                        && !buttonID.contains("integrated")) {
                    buttons.add(Buttons.red(
                            "useTech_tf-sledfactories",
                            Msg.of("tactical.production.sledFactories.button"),
                            lang,
                            TechEmojis.CyberneticTech));
                }
                if (player.hasRelic("boon_of_the_cerulean_god")) {
                    buttons.add(Buttons.red("useRelic_boon", Msg.of("common.game.cerulean.button"), Lang.of(game)));
                }
                if (player.hasTechReady("absol_st")) {
                    buttons.add(Buttons.red("useTech_absol_st", Msg.of("common.game.sarween.button"), Lang.of(game)));
                }
                if (player.hasUnexhaustedLeader("winnuagent")
                        && !"muaatagent".equalsIgnoreCase(buttonID)
                        && !"solBtBuild".equalsIgnoreCase(buttonID)
                        && !"arboHeroBuild".equalsIgnoreCase(buttonID)
                        && !buttonID.contains("integrated")) {
                    buttons.add(WinnuAgent.button(player));
                }
                if (player.hasUnexhaustedLeader("lunariumagent")
                        && !"muaatagent".equalsIgnoreCase(buttonID)
                        && !"solBtBuild".equalsIgnoreCase(buttonID)
                        && !"arboHeroBuild".equalsIgnoreCase(buttonID)
                        && !buttonID.contains("integrated")) {
                    buttons.add(LunariumAgent.button(player));
                }
                if (player.hasUnexhaustedLeader("gledgeagent")
                        && !"muaatagent".equalsIgnoreCase(buttonID)
                        && !"arboHeroBuild".equalsIgnoreCase(buttonID)
                        && !"solBtBuild".equalsIgnoreCase(buttonID)
                        && !buttonID.contains("integrated")) {
                    buttons.add(GledgeAgent.button(player));
                }

                if (player.hasUnexhaustedLeader("ghotiagent")) {
                    buttons.add(GhotiAgent.button(player));
                }

                if (player.hasUnexhaustedLeader("mortheusagent")) {
                    buttons.add(MortheusAgent.button(player));
                }
                if (player.hasUnexhaustedLeader("rohdhnaagent")
                        && !"muaatagent".equalsIgnoreCase(buttonID)
                        && !"solBtBuild".equalsIgnoreCase(buttonID)
                        && !"arboHeroBuild".equalsIgnoreCase(buttonID)) {
                    buttons.add(RohDhnaAgent.button(player));
                }
                ChoirTechHandler.addTombResonancePaymentButtons(buttons, game, player, tile);
                if (player.hasLeaderUnlocked("hacanhero")
                        && !"muaatagent".equalsIgnoreCase(buttonID)
                        && !"arboHeroBuild".equalsIgnoreCase(buttonID)
                        && !"solBtBuild".equalsIgnoreCase(buttonID)
                        && !buttonID.contains("integrated")) {
                    buttons.add(Buttons.red(
                            "purgeHacanHero",
                            Msg.of("tactical.production.hacanHero.button"),
                            lang,
                            FactionEmojis.Hacan));
                }
                Button doneExhausting;
                if (!buttonID.contains("deleteButtons")) {
                    doneExhausting = DoneButtonKind.EXHAUSTING.red(buttonID, lang);
                } else {
                    doneExhausting = Buttons.doneExhaustingPlanets(lang);
                }
                if (warM) {
                    player.addSpentThing("warmachine");
                }
                if (industrySecrets) {
                    AxisPromissoryHandler.applyProduction(player);
                }
                if (!game.getStoredValue("manifestDiscount").isEmpty()) {
                    player.addSpentThing("manifest");
                    game.removeStoredValue("manifestDiscount");
                }
                ParticleSynthesisService.applyProductionDiscount(game, player, tile);
                buttons.add(doneExhausting);
                String paymentPrompt = Helper.paymentPromptWithSpentThings(message2, player, game, "res");
                MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), paymentPrompt, buttons);
                if (tile != null
                        && player.hasAbility("rally_to_the_cause")
                        && player.getHomeSystemTile() == tile
                        && !ButtonHelperAbilities.getTilesToRallyToTheCause(game, player)
                                .isEmpty()) {
                    String msg = player.getRepresentation()
                            + " due to your **Rally to the Cause** ability, if you just produced a ship in your home system,"
                            + " you may produce up to 2 ships in a system that contains a planet with a trait,"
                            + " but does not contain a legendary planet or another player's units. Please use the button to resolve.";
                    List<Button> buttons2 = new ArrayList<>();
                    buttons2.add(Buttons.green("startRallyToTheCause", "Rally To The Cause"));
                    buttons2.add(Buttons.DECLINE_DELETE_BUTTONS);
                    MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons2);
                }
                if (player.hasTech("tf-rallythehorde")) {
                    ButtonHelperModifyUnits.offerRallyTheHorde(player, game);
                }
            }
        }
        if (kind == DoneButtonKind.PRODUCING && "myrrBt".equalsIgnoreCase(buttonID)) {
            game.removeStoredValue(MyrrBreakthroughHandler.REMOTE_WORKFORCE_KEY + player.getFaction());
        }
        if (kind == DoneButtonKind.PRODUCING && "lazarusPods".equalsIgnoreCase(buttonID)) {
            RevenantTechHandler.clearLazarusProduction(game, player);
        }
        if (kind == DoneButtonKind.EXHAUSTING) {
            MyrrAbilitiesHandler.resolveEchoOfTheAnvil(player);
            EmergencyAppropriationsLLButtonHandler.clear(game, player);
            PriorityRequisitionLLButtonHandler.clear(game, player);
            SharedResourcesLLButtonHandler.clear(game, player);
            WildlifePreservationLLButtonHandler.clear(game, player);
            if (player.hasTech("asn")
                    && game.getStoredValue("ASN" + player.getFaction()).isEmpty()
                    && (buttonID.contains("tacticalAction")
                            || buttonID.contains("warfare")
                            || buttonID.contains("construction")
                            || buttonID.contains("anarchy7Build")
                            || buttonID.contains("lumi7Build")
                            || buttonID.contains("ministerBuild"))) {
                ButtonHelperFactionSpecific.offerASNButtonsStep1(game, player, buttonID);
            }
            String myrrProduction =
                    game.getStoredValue(MyrrBreakthroughHandler.PRODUCTION_USED_KEY + player.getFaction());
            String[] myrrProductionContext = myrrProduction.split("\\|", 2);
            if (player.hasReadyBreakthrough("myrrbt")
                    && myrrProductionContext.length == 2
                    && buttonID.equals(myrrProductionContext[0])) {
                MyrrBreakthroughHandler.offerRemoteWorkforce(event, game, player, myrrProductionContext[1]);
            }
            game.removeStoredValue(MyrrBreakthroughHandler.PRODUCTION_USED_KEY + player.getFaction());
            ArcanumBreakthroughHandler.clearPowerWordWishProductionContext(game, player, buttonID);
            player.resetSpentThings();
            game.removeStoredValue("producedUnitCostFor" + player.getFaction());
            ChoirTechHandler.clearTombResonanceProductionContext(game, player);
            if (player.hasAbility("amalgamation")) {
                game.removeStoredValue("amalgAmount");
                game.removeStoredValue("amalgFf");
                game.removeStoredValue("amalgInf");
            }
            if (buttonID.contains("lumi7Build")) {
                if (!game.getStoredValue("lumi7System").isEmpty()) {
                    Tile tile = game.getTileByPosition(game.getStoredValue("lumi7System"));
                    CommandCounterHelper.addCC(event, player, tile);
                    String message =
                            player.getFactionEmojiOrColor() + " placed 1 command token from reinforcements in the "
                                    + tile.getRepresentation() + " system.";
                    MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
                }
            }
            if (buttonID.contains("tacticalAction")
                    && game.getStoredValue("ASN" + player.getFaction()).isEmpty()) {
                ButtonHelperTacticalAction.endOfTacticalActionThings(player, game, event);
                List<Button> systemButtons2;
                systemButtons2 = new ArrayList<>();
                if (player.hasUnexhaustedLeader("nomadagentmercer")) {
                    String message = TacticalMessages.build(
                            Msg.of("tactical.done.mercerAgent")
                                    .with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                                    .with(
                                            "agent",
                                            Arg.raw(AgentLifecycle.agentNameForHolder(
                                                    game, player, "nomadagentmercer"))),
                            player);
                    systemButtons2.addAll(MercerAgent.buttons(game, player));
                    systemButtons2.add(Buttons.declineDeleteButtons(TacticalMessages.lang(player)));
                    MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, systemButtons2);
                }

                if (game.isNaaluAgent()) {
                    player = game.getPlayer(game.getActivePlayerID());
                }

                LoreService.showSpaceBattleLore(player, game, game.getActiveSystem());
                LoreService.showSystemLore(player, game, game.getActiveSystem(), LoreService.TRIGGER.CONTROLLED);

                game.removeStoredValue("producedUnitCostFor" + player.getFaction());

                String message = TacticalMessages.build(
                        Msg.of("tactical.end.endTurn").with("player", Arg.player(player, PlayerForm.UNFOGGED)), player);
                List<Button> systemButtons = StartTurnService.getStartOfTurnButtons(player, game, true, event);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, systemButtons);
                player.resetOlradinPolicyFlags();
            }
            if (buttonID.contains("contingency")) {
                Tile tile = game.getTileByPosition(game.getActiveSystem());
                if (tile != null) {
                    StartCombatService.combatCheck(game, event, tile);
                }
            }
            if ("leadership".equalsIgnoreCase(buttonID) && player.hasAbility("seize_command")) {
                ArdentiaAbilityHandler.useSeizeCommand(event, player, game);
            }
        }
        if ("diplomacy".equalsIgnoreCase(buttonID)) {
            ButtonHelper.sendMessageToRightStratThread(player, game, editedMessage, "diplomacy", null);
        }
        if ("spitItOut".equalsIgnoreCase(buttonID) && kind != DoneButtonKind.EXHAUSTING) {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), editedMessage);
        }
        ButtonHelper.deleteMessage(event);
    }
}
