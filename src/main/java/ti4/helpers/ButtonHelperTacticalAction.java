package ti4.helpers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.utils.FileUpload;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.FrameShiftBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.PirateHordeBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.CombatInitiativeLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.PoliticalMarriageLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.RetrofittingLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.RiggedExplosivesLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.TacticalRetreatLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.TransitRiderLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.crystellum.CrystellumTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.dream.DreamFactionTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.dream.DreamPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.dream.DreamUnitsHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.iron.IronUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoHarvestHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau.NatauBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau.NatauPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta.TaBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta.TaUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.valhavn.ValhavnAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.KaltrimTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.KaltrimUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.SarcosaCommanderHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.SarcosaHeroHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinCommanderHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.jotunn.JotunnBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaUnitsHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumPrimordialTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ardentia.ArdentiaTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ardentia.ArdentiaUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kairn.KairnAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kairn.KairnPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kairn.KairnTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kairn.KairnUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kryxos.KryxosBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.morpha.HydromorphicCardHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.morpha.MorphaAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.morpha.MorphaUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.myrr.MyrrTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.myrr.MyrrUnitsHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ponthous.PonthousUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardLeaderHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.xytheris.XytherisAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.xytheris.XytherisLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.xytheris.XytherisUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.arvaxi.ArvaxiLeaderHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.arvaxi.ArvaxiUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa.OnyxxaBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.zephyrion.ZephyrionAbilityHandler;
import ti4.discord.interactions.buttons.handlers.planet.IxthLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.planet.TheodisiLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.relics.bluereverie.BlueReverieArtifactRelicHandler;
import ti4.discord.interactions.buttons.handlers.relics.theodisi.BlueReverieRelicHandler;
import ti4.discord.interactions.buttons.handlers.relics.theodisi.LostLegaciesRelicHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.BeansMonumentHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsDSButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsPoKButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsTEButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TwilightsFallMonumentsButtonHandler;
import ti4.discord.interactions.commands.tokens.AddTokenCommand;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.helpers.bluereverie.BlueReverieTechHelper;
import ti4.helpers.thirtyk.ThirtyKSecretHooks;
import ti4.helpers.thundersedge.TeHelperAbilities;
import ti4.helpers.thundersedge.TeHelperGeneral;
import ti4.helpers.thundersedge.TeHelperPromissories;
import ti4.helpers.thundersedge.TeHelperTechs;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.image.tile.SystemContextImage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.breakthrough.EidolonMaximumService;
import ti4.service.breakthrough.VoidTetherService;
import ti4.service.combat.CombatEventRecorder;
import ti4.service.combat.SpaceCannonOffenceWindow;
import ti4.service.combat.StartCombatService;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.PlanetEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.fow.FOWPlusService;
import ti4.service.fow.LoreService;
import ti4.service.fow.RiftSetModeService;
import ti4.service.game.MonumentsService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.UydaiHeroService;
import ti4.service.leader.agent.AgentLifecycle;
import ti4.service.leader.agent.modules.EmpyreanAgent;
import ti4.service.leader.agent.modules.L1z1xAgent;
import ti4.service.leader.agent.modules.homebrew.CeldauriAgent;
import ti4.service.leader.agent.modules.homebrew.beans.DreamAgent;
import ti4.service.leader.agent.modules.homebrew.beans.NatauAgent;
import ti4.service.leader.agent.modules.homebrew.bluereverie.QhetAgent;
import ti4.service.leader.agent.modules.homebrew.goose.BrynfolkAgent;
import ti4.service.leader.agent.modules.homebrew.goose.VaettirAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.MyrrAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.RevenantVerydithAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.ScrapyardAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.XytherisAgent;
import ti4.service.map.RefractureRulesService;
import ti4.service.objectives.fog.FogSecretHooks;
import ti4.service.relic.AlluringThroneService;
import ti4.service.tactical.TacticalActionService;
import ti4.service.tactical.TacticalMessages;
import ti4.service.tactical.movement.RealityFieldImpactorService;
import ti4.service.turn.StartTurnService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.settings.users.UserSettingsManager;
import ti4.spring.service.gameevent.GameEventDraft;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;
import ti4.spring.service.gameevent.GameSubEvent;
import ti4.spring.service.gameevent.TurnActionLog;

public final class ButtonHelperTacticalAction {

    public static final String TACTICAL_ACTION_LOGGED = "gameEventTacticalLogged";

    private static String text(Msg msg, Player player, Game game) {
        return TacticalMessages.render(msg, player, game);
    }

    private static Button noThanksButton(Player player) {
        return Buttons.DONE_DELETE_BUTTONS.withLabel(text(Msg.of("common.noThanks.button"), player, player.getGame()));
    }

    public static void endOfTacticalActionThings(Player player, Game game, ButtonInteractionEvent event) {
        TheodisiMonumentsHandler.clearThrone(game, player);
        logTacticalAction(game, player);
        ThurvialiUnitHandler.destroyBlockadedFlightStructures(event, game, player);
        ScrapyardAbilitiesHandler.resolveEndOfTacticalAction(game, player, event);
        ScrapyardLeaderHandler.clearCommanderModifiers(game);
        ScrapyardTechHandler.clearHotswapping(game);
        SarcosaCommanderHandler.clearAdjacency(game, player);
        DreamFactionTechHandler.clearNonEuclideanGeometries(game, player);
        NatauAgent.clearAgentAdjacency(game, player);
        NatauPromissoryHandler.returnRupture(event, game, player);
        CommanderUnlockCheckService.checkPlayer(player, "natau");
        UydaiHeroService.clear(game);
        XinCommanderHandler.clearCombat(game);
        XinTechHandler.clearVeiledNetworkingStarProduction(game, player);
        QhetAgent.returnTemporaryUnitUpgrades(game);
        RealityFieldImpactorService.clear(game);
        LostLegaciesRelicHandler.clearNaturesBoon(game, player);
        RevenantVerydithAgent.resolvePending(game, player, event);
        RetrofittingLLButtonHandler.returnRetrofittedTechs(game);
        XytherisAbilityHandler.clearStingOfTheHiveRollState(game);
        OblivionAbilityHandler.offerReflectionExplore(event, game);
        TheodisiLegendaryButtonHandler.offerEndOfTacticalActionAbilities(game, player);
        TheodisiMonumentsHandler.offerAccordsSanctuary(game, player);
        JotunnBreakthroughHandler.offerGlacialDrift(game, player);
        OnyxxaBreakthroughHandler.drawRelicsForFracturePlanetsTaken(event, game);
        BrynfolkAgent.offerAtEndOfTacticalAction(game, player);
        VaettirAgent.offerAtEndOfTacticalAction(game, player);
        VaettirAbilityHandler.offerTakeRoot(game);
        if (player.getPlanets().contains("petraunleashed")
                && !player.getExhaustedPlanetsAbilities().contains("petraunleashed")) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "planetAbilityExhaust_petraunleashed",
                    "Use " + Mapper.getPlanet("petraunleashed").getLegendaryAbilityName(),
                    FactionEmojis.stoneborn));
            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);

            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("tactical.finish.petra").with("player", player.getRepresentation()),
                                    Lang.of(game),
                                    game),
                    buttons);
        }
        Tile activeTile = game.getTileByPosition(game.getActiveSystem());
        BeansMonumentHandler.offerMigoMonumentExplore(game, player);
        if (DeepUnitHandler.hasArbiterInSystem(player, activeTile)) {
            ButtonHelper.resolveFullFrontierExplore(game, player, activeTile, event);
        }
        if (!game.isL1Hero() && !FOWPlusService.isVoid(game, game.getActiveSystem())) {
            if (player.hasUnit("lunarium_carrier2")) {
                LunariumAbilityHandler.resolveCrypticHaulerIIFighters(
                        event, game, player, game.getTileByPosition(game.getActiveSystem()));
            }
            RiftSetModeService.concludeTacticalAction(player, game, event);
            ButtonHelper.exploreDET(player, game, event);
            ButtonHelperFactionSpecific.cleanCavUp(game, event);
            if (player.hasAbility("cunning")) {
                List<Button> trapButtons = new ArrayList<>();
                for (UnitHolder uH : game.getTileByPosition(game.getActiveSystem())
                        .getUnitHolders()
                        .values()) {
                    if (uH instanceof Planet) {
                        String planet = uH.getName();
                        trapButtons.add(
                                Buttons.gray("setTrapStep3_" + planet, Helper.getPlanetRepresentation(planet, game)));
                    }
                }
                trapButtons.add(Buttons.DECLINE_DELETE_BUTTONS);
                String msg = Texts.getBean()
                        .render(
                                Msg.of("tactical.finish.trap").with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game);
                if (trapButtons.size() > 1) {
                    MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, trapButtons);
                }
            }
            if (player.hasUnexhaustedLeader("celdauriagent")) {
                CeldauriAgent.button(game, player)
                        .ifPresent(button -> MessageHelper.sendMessageToChannelWithButtons(
                                player.getCorrectChannel(),
                                player.getRepresentationUnfogged()
                                        + " you may use "
                                        + AgentLifecycle.agentNameForHolder(game, player, "celdauriagent")
                                        + " to place 1 space dock for 2 trade goods or 2 commodities.",
                                List.of(button, Buttons.DECLINE_DELETE_BUTTONS)));
            }
            if (player.hasAbility("miniaturization")
                    || player.hasUnit("tk-keshnu")
                    || player.hasAbility("radiant_grafting_flight")) {
                String msg = text(
                        TacticalActionMessages.representation("tactical.end.miniaturization", player), player, game);
                if (player.hasAbility("radiant_grafting_flight")) {
                    msg = player.getRepresentation()
                            + ", you may use _Radiant Grafting: Flight_ to land any of your structures in space areas onto planets you control in their respective systems.";
                } else if (player.hasUnit("tk-keshnu")) {
                    msg = player.getRepresentation() + ", you may land any of your " + UnitEmojis.pds + " "
                            + FactionEmojis.Ralnel + " _Kesh Nu_ units onto planets you control in this system.";
                }
                List<Button> buttons = TeHelperAbilities.miniLandingButtons(game, player);
                if (!buttons.isEmpty()) {
                    MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
                }
            }

            int mechsInSystem = game.getTileByPosition(game.getActiveSystem()).getUnitHolders().values().stream()
                    .mapToInt(holder -> holder.getUnitCount(UnitType.Mech, player))
                    .sum();
            if (player.hasAnyUnit("iron_spacedock", "iron_spacedock2") && mechsInSystem >= 2) {
                IronUnitHandler.offerTideyardDeploy(game, player, game.getTileByPosition(game.getActiveSystem()));
            }

            if (player.hasUnlockedBreakthrough("argentbt")
                    && !game.getStoredValue("argentBTUse").isEmpty()) {
                game.removeStoredValue("argentBTUse");
                String msg =
                        text(TacticalActionMessages.representation("tactical.end.wingTransfer", player), player, game);
                List<Button> buttons = ButtonHelperHeroes.argentBreakthroughStep1(
                        game, player, game.getTileByPosition(game.getActiveSystem()));
                if (buttons.size() > 2) {
                    MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
                }
            }
            if (player.hasTech("thkairny")
                    && player.hasTechReady("thkairny")
                    && !KairnTechHandler.hasUsedSurveyorsLens(game, player)) {
                MessageHelper.sendMessageToChannelWithButton(
                        player.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("tactical.finish.lens").with("player", player.getRepresentation()),
                                        Lang.of(game),
                                        game),
                        KairnTechHandler.getSurveyorsLensButton(player));
            }
            if (player.hasTechReady("ththronesb")) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("tactical.finish.step").with("player", player.getRepresentation()),
                                        Lang.of(game),
                                        game),
                        ThronesTechHandler.getSpecterStepButtons(player));
            }
            if (player.hasAbility("colony_outposts")
                    && player.getStrategicCC() > 0
                    && !game.getStoredValue(player.getFaction() + "planetsExplored")
                            .isEmpty()) {
                MessageHelper.sendMessageToChannelWithButton(
                        player.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("tactical.finish.outpost").with("player", player.getRepresentation()),
                                        Lang.of(game),
                                        game),
                        KairnAbilityHandler.offerColonyOutposts(player));
            }
            Tile activeSystem = game.getTileByPosition(game.getActiveSystem());
            if (!activeSystem.isHomeSystem() && player.getCommodities() >= 1) {
                KairnAbilityHandler.offerSharedDiscoveries(game, player);
            }
            if (player.ownsUnit("kairn_mech")) {
                if (activeSystem != null) {
                    List<Button> excavatorPlanets = new ArrayList<>();
                    for (Planet planet : activeSystem.getPlanetUnitHolders()) {
                        if (planet.getUnitCount(UnitType.Mech, player) == 2) {
                            if (planet.getPlanetTypes().isEmpty()) {
                                continue;
                            }
                            excavatorPlanets.add(KairnUnitHandler.getExcavatorButtons(player, game, planet));
                        }
                    }

                    if (!excavatorPlanets.isEmpty()
                            && !"yes".equals(game.getStoredValue(player.getFaction() + "usedExcavatorThisAction"))) {
                        excavatorPlanets.add(Buttons.DECLINE_DELETE_BUTTONS);
                        MessageHelper.sendMessageToChannelWithButtons(
                                player.getCorrectChannel(),
                                Texts.getBean()
                                        .render(
                                                Msg.of("tactical.finish.excavators")
                                                        .with("player", player.getRepresentation()),
                                                Lang.of(game),
                                                game),
                                excavatorPlanets);
                    }
                }
            }
            if (!game.isAbsolMode()
                    && player.getRelics().contains("emphidia")
                    && !player.getExhaustedRelics().contains("emphidia")
                    && !ButtonHelper.getButtonsToExploreAllPlanets(player, game).isEmpty()) {
                String message =
                        text(TacticalActionMessages.representation("tactical.end.emphidia", player), player, game);
                List<Button> systemButtons2 = new ArrayList<>();
                systemButtons2.add(Buttons.green(
                        "crownofemphidiaexplore",
                        Msg.of("tactical.end.emphidia.button"),
                        TacticalMessages.lang(player)));
                systemButtons2.add(Buttons.DECLINE_DELETE_BUTTONS);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, systemButtons2);
            }
            if (game.isWarfareAction()
                    && game.getStoredValue("ardentiaSubjugate").isEmpty()) {
                Button redistro = Buttons.blue(
                        player.factionButtonChecker() + "redistributeCCButtons_deleteThisButton",
                        Msg.of("tactical.end.redistribute.button"),
                        TacticalMessages.lang(player));
                String warfareDone =
                        text(TacticalActionMessages.unfogged("tactical.end.warfareDone", player), player, game);
                MessageHelper.sendMessageToChannelWithButton(player.getCorrectChannel(), warfareDone, redistro);
                if ("evenfall_sc".equalsIgnoreCase(game.getScSetID())
                        && ButtonHelper.doesPlayerControlRexOrOpponentHS(player, game)) {
                    String warfareDone2 = Texts.getBean()
                            .render(
                                    Msg.of("tactical.finish.warfare")
                                            .with("player", player.getRepresentationUnfogged()),
                                    Lang.of(game),
                                    game);
                    for (Tile tile : game.getTileMap().values()) {
                        boolean control = false;
                        if (tile.isHomeSystem(game)
                                && player.getHomeSystemTile() != tile
                                && !FoWHelper.otherPlayersHaveShipsInSystem(player, tile, game)) {
                            for (UnitHolder planet : tile.getPlanetUnitHolders()) {
                                if (player.getPlanets().contains(planet.getName())) {
                                    control = true;
                                    break;
                                }
                            }
                        }
                        if (tile.isMecatol(game) && !FoWHelper.otherPlayersHaveShipsInSystem(player, tile, game)) {
                            for (UnitHolder planet : tile.getPlanetUnitHolders()) {
                                if (player.getPlanets().contains(planet.getName())) {
                                    control = true;
                                    break;
                                }
                            }
                        }
                        if (control) {
                            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), warfareDone2);
                            AddUnitService.addUnits(event, tile, game, player.getColor(), "dn, cr, 2 ff");
                        }
                    }
                }
            }
            if (player.hasAbility("dream_nexus")) {
                DreamUnitsHandler.offerLiturgyButtons(event, game, player);
            }
            resetStoredValuesForTacticalAction(game);
        }
        MonumentsTEButtonHandler.offerRalNelMonumentStructureMove(game, player);
        MorphaUnitHandler.clearOozeDeploy(game);
        ArdentiaTechHandler.clearOverlordMatrixGalvanization(game);
        ArcanumBreakthroughHandler.clearPowerWordWish(game);
        CrystellumTechHandler.clearResonanceDrive(game);
        ArcanumPrimordialTechHandler.clearPowerWordPlaneShift(game);
        IxthLegendaryButtonHandler.clearHoraceAnomalies(game);
        ArcanumTechHandler.clearSigilOfTransmutation(game);
        AeternaLeadersHandler.clearAeternaCommanderActionState(game);
        AeternaUnitsHandler.clearCryptActionState(game);
        AeternaUnitsHandler.clearGraveyardActionState(game);
        KairnTechHandler.clearSurveyorsLensFragmentWindows(game);
        KryxosBreakthroughHandler.clearPrototypeInnovators(game);
        MyrrAgent.clearProduction(game);
        ThronesUnitHandler.clearPendingGholaWindows(game);
        RevenantLeadersHandler.clearRedLeaderTacticalState(game);
        ThronesTechHandler.clearRiftTouchedBastion(game);
        FrameShiftBrActionCardHandler.clear(game);
        PirateHordeBrActionCardHandler.completeTacticalAction(event, game, player);
        game.removeStoredValue("vanguardReinforce" + player.getFaction());
        TheodisiLegendaryButtonHandler.clearRemoteFactory(game, player);
        IxthLegendaryButtonHandler.clearHoraceAnomaly(game, player);
        game.removeStoredValue("safeHarborUsed");
        game.setStoredValue(TACTICAL_ACTION_LOGGED, "yes");
        SarcosaHeroHandler.completeNeutralTacticalAction(game, player);
        BlueReverieArtifactRelicHandler.clearUnknownArtifactMoveRestriction(game);
        DeepBreakthroughHandler.clearEventHorizon(game, player);
    }

    @ButtonHandler("doneWithTacticalAction")
    public static void concludeTacticalAction(Player player, Game game, ButtonInteractionEvent event) {
        endOfTacticalActionThings(player, game, event);
        XyrixTechHandler.clearCrepuscularCopy(game);

        if (SarcosaHeroHandler.consumeNeutralTacticalActionContinuation(game, player)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        if (game.isNaaluAgent()) {
            player = game.getPlayer(game.getActivePlayerID());
        }

        game.removeStoredValue("producedUnitCostFor" + player.getFaction());
        String message = text(TacticalActionMessages.unfogged("tactical.end.endTurn", player), player, game);
        List<Button> systemButtons = StartTurnService.getStartOfTurnButtons(player, game, true, event);
        MessageChannel channel = event.getMessageChannel();
        LoreService.showSpaceBattleLore(player, game, game.getActiveSystem());
        LoreService.showSystemLore(player, game, game.getActiveSystem(), LoreService.TRIGGER.CONTROLLED);
        if (game.isFowMode()) {
            channel = player.getPrivateChannel();
        }
        MessageHelper.sendMessageToChannelWithButtons(channel, message, systemButtons);
        ButtonHelper.deleteMessage(event);
        player.resetOlradinPolicyFlags();
    }

    @ButtonHandler("tacticalActionBuild_")
    public static void buildWithTacticalAction(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.replace("tacticalActionBuild_", "");
        List<Button> buttons =
                Helper.getPlaceUnitButtons(event, player, game, game.getTileByPosition(pos), "tacticalAction", "place");
        String message =
                text(TacticalActionMessages.representation("scs.production.promptUnits", player), player, game);
        String message3 = text(
                        Msg.of("scs.production.value")
                                .with(
                                        "value",
                                        String.valueOf(Helper.getProductionValue(
                                                player, game, game.getTileByPosition(pos), false))),
                        player,
                        game)
                + "\n";
        String fleetSummary = ButtonHelper.fleetAndCapacitySummary(player, game, game.getTileByPosition(pos));
        if (!fleetSummary.isEmpty()) {
            message3 += fleetSummary + "\n";
        }
        if (player.hasUnit("myrr_dreadnought") || player.hasUnit("myrr_dreadnought2")) {
            message3 += MyrrUnitsHandler.getReplicatorProductionReminder(player, game.getTileByPosition(pos));
        }
        if (Helper.getProductionValue(player, game, game.getTileByPosition(pos), false) > 0
                && game.playerHasLeaderUnlockedOrAlliance(player, "cabalcommander")) {
            message3 = message3
                    + text(
                            TacticalActionMessages.cabalCommander(
                                    UnitEmojis.fighter.toString(), UnitEmojis.infantry.toString()),
                            player,
                            game)
                    + "\n";
        }
        if (Helper.getProductionValue(player, game, game.getTileByPosition(pos), false) > 0
                && IsPlayerElectedService.isPlayerElected(game, player, "prophecy")) {
            message3 += text(Msg.of("tactical.build.prophecy"), player, game) + "\n";
        }
        MessageHelper.sendSpendSummaryToChannel(
                event.getChannel(), message3 + ButtonHelper.getListOfStuffAvailableToSpend(player, game, true));

        MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message, buttons);
        if (player.hasUnit("tf-productionbiomes")
                && ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Spacedock)
                        .contains(game.getTileByPosition(pos))) {
            String msg = text(
                    TacticalActionMessages.representation("scs.production.productionBiomes", player), player, game);
            List<Button> buttons2 = new ArrayList<>();
            buttons2.add(Buttons.USE_PRODUCTION_BIOMES);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons2);
        }
        ButtonHelper.deleteMessage(event);
    }

    public static void resolveAfterMovementEffects(
            ButtonInteractionEvent event, Game game, Player player, Tile tile, boolean unitsWereMoved) {
        if (player != game.getActivePlayer()
                && player.hasAbility("hired_guns")
                && !game.getStoredValue("hiredGunsInPlay").isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getFactionEmoji()
                            + " moved the ships to the active system. If a combat is underway,"
                            + " press refresh picture to see the ships. \nWhen the active player rolls dice or assigns hits, they should be able to use these hired ships. "
                            + "\nWhen the player concludes the tactical action, these ships will automatically be replaced with the active players.");
            return;
        }
        if (unitsWereMoved && tile.getPlanetUnitHolders().isEmpty() && player.hasUnexhaustedLeader("empyreanagent")) {
            List<Button> empyButtons = new ArrayList<>();
            empyButtons.add(EmpyreanAgent.button(player));
            empyButtons.add(Buttons.DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    text(
                            TacticalActionMessages.empyreanAgent(player, player.hasUnexhaustedLeader("yssarilagent")),
                            player,
                            game),
                    empyButtons);
        }
        boolean infMoved = game.getTacticalActionDisplacement().values().stream()
                .anyMatch(m -> m.containsKey(Units.getUnitKey(UnitType.Infantry, player.getColor())));
        if (tile.getSpaceUnitHolder().getUnitCount(UnitType.Infantry, player) > 0) {
            infMoved = true;
        }
        if (unitsWereMoved && player.hasUnit("tf-yssarilinfantry") && infMoved) {
            for (Player p2 : game.getRealPlayersExcludingThis(player)) {
                if (p2.getAcCount() == 0) {
                    continue;
                }
                if (FoWHelper.playerHasUnitsInSystem(p2, tile)) {
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "getACFrom_" + p2.getFaction(),
                            TacticalActionMessages.takeActionCardButton(p2.getColor()),
                            TacticalMessages.lang(player)));
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            text(
                                    TacticalActionMessages.representation("tactical.afterMove.guildAgents", player),
                                    player,
                                    game),
                            buttons);
                }
            }
        }
        if (unitsWereMoved
                && (tile.getPlanetUnitHolders().isEmpty())
                && player.getPlanets().contains("ghoti")) {
            player.setCommodities(player.getCommodities() + 1);
            String msg = player.getRepresentation()
                    + " gained 1 commodity due to the legendary ability of Ghoti. Your commodities are now "
                    + player.getCommodities() + ".";
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        }

        if (unitsWereMoved && game.isCallOfTheVoidMode() && tile.isFracture()) {
            String msg = player.getRepresentation() + " "
                    + Texts.getBean().render(Msg.of("tactical.activation.void"), Lang.of(game), game);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
            List<Button> buttons = ButtonHelper.getGainCCButtons(player);
            String trueIdentity = player.getRepresentationUnfogged();
            String message2 =
                    trueIdentity + Texts.getBean().render(Msg.of("tactical.activation.tokens"), Lang.of(game), game)
                            + " " + player.getCCRepresentation()
                            + Texts.getBean().render(Msg.of("tactical.activation.gain"), Lang.of(game), game);
            MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message2, buttons);
            game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
        }
        boolean flagshipMoved = game.getTacticalActionDisplacement().values().stream()
                .anyMatch(m -> m.containsKey(Units.getUnitKey(UnitType.Flagship, player.getColor())));
        if (tile.getSpaceUnitHolder().getUnitCount(UnitType.Flagship, player) > 0) {
            flagshipMoved = true;
        }
        if (unitsWereMoved && flagshipMoved && player.hasUnit("dihmohn_flagship")) {
            Button produce = Buttons.blue(
                    "dihmohnfs_" + game.getActiveSystem(), Msg.of("tactical.activation.produce.button"), Lang.of(game));
            String msg = player.getRepresentation()
                    + Texts.getBean().render(Msg.of("tactical.activation.maximus"), Lang.of(game), game);
            MessageHelper.sendMessageToChannelWithButton(player.getCorrectChannel(), msg, produce);
        }
        if (unitsWereMoved && player.hasUnit("ta_flagship")) {
            TaUnitHandler.resolveWorldshaperOnMove(event, game, player, tile);
        }
        if (FoWHelper.playerHasShipsInSystem(player, tile)
                && player.hasUnit("morpha_flagship")
                && ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "fs", true) < player.getUnitCap("fs")
                && player.getActionCards().size() >= 1
                && game.getStoredValue("oozeDeployed_" + player.getFaction()).isBlank()) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "deployOoze_" + tile.getPosition(),
                    Msg.of("tactical.activation.ooze.button"),
                    Lang.of(game),
                    FactionEmojis.morpha));
            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + Texts.getBean().render(Msg.of("tactical.activation.ooze"), Lang.of(game), game)
                            + Texts.getBean().render(Msg.of("tactical.activation.return"), Lang.of(game), game),
                    buttons);
        }
        EidolonMaximumService.sendEidolonMaximumFlipButtons(game, player);
        if (unitsWereMoved && player.hasUnexhaustedLeader("myrragent")) {
            MyrrAgent.offerAfterMove(game, player, tile);
        }
        if (unitsWereMoved) {
            CommanderUnlockCheckService.checkPlayer(
                    player,
                    "nivyn",
                    "ghoti",
                    "zelian",
                    "gledge",
                    "mortheus",
                    "tyris",
                    "lunarium",
                    "zephyrion",
                    "vyserix",
                    "myrr",
                    "oblivion",
                    "thrones",
                    "deep");
            CommanderUnlockCheckService.checkAllPlayersInGame(game, "empyrean");
            CommanderUnlockCheckService.checkAllPlayersInGame(game, "cabal");
            CommanderUnlockCheckService.checkAllPlayersInGame(game, "naalu");
            for (Player nonActivePlayer : game.getRealPlayers()) {
                if (player == nonActivePlayer) {
                    continue;
                }
                if (nonActivePlayer.ownsUnit("xytheris_mech")
                        && ButtonHelper.doesPlayerOwnAPlanetInThisSystem(tile, nonActivePlayer, game)
                        && nonActivePlayer.getTg() > 0) {
                    XytherisUnitHandler.offerHexanButtons(game, nonActivePlayer, tile);
                }
                if (nonActivePlayer.hasTech("vw") && FoWHelper.playerHasUnitsInSystem(nonActivePlayer, tile)) {

                    if (game.isFowMode()) {
                        MessageHelper.sendMessageToChannel(
                                nonActivePlayer.getCorrectChannel(),
                                text(
                                        TacticalActionMessages.representation(
                                                "tactical.afterMove.voidwatchTriggered", nonActivePlayer),
                                        nonActivePlayer,
                                        game));
                    }
                    List<Button> stuffToTransButtons =
                            ButtonHelper.getForcedPNSendButtons(game, nonActivePlayer, player);
                    String message2 = TacticalMessages.render(
                            TacticalActionMessages.unfogged("tactical.afterMove.voidwatchChoose", player),
                            Lang.of(player),
                            game);
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCardsInfoThread(), message2, stuffToTransButtons);
                    if (game.isFowMode()) {
                        MessageHelper.sendMessageToChannel(
                                player.getCorrectChannel(),
                                text(
                                        TacticalActionMessages.representation(
                                                "tactical.afterMove.voidwatchOweUnknown", player),
                                        player,
                                        game));
                    } else {
                        MessageHelper.sendMessageToChannel(
                                player.getCorrectChannel(),
                                text(TacticalActionMessages.voidwatchOwe(player, nonActivePlayer), player, game));
                    }
                }
            }
            ButtonHelper.resolveEmpyCommanderCheck(player, game, tile, event);
            ButtonHelper.sendEBSWarning(player, game, tile.getPosition());
            ButtonHelper.checkForIonStorm(tile, player);
            ButtonHelperFactionSpecific.checkForStymie(game, player, tile);
            ButtonHelper.checkFleetInEveryTile(player, game);
            if (!game.isFowMode()) {
                ButtonHelper.updateMap(game, event, "Post Movement For " + player.getFactionEmoji());
            }
            XytherisAbilityHandler.offerStingOfTheHiveAfterMovement(event, game, tile);
            OblivionAbilityHandler.offerReflectionPlacement(event, game, player, tile);
            MyrrTechHandler.offerSegmentedStructuring(event, game, player, tile);
            MyrrUnitsHandler.offerIronboundGuardianDeploy(event, game, player, tile);
            MonumentsPoKButtonHandler.checkIfPanopticonIsBlockaded(game, event);
            MonumentsTEButtonHandler.checkSeraphDataCenterBlockade(event, game);
            BeansMonumentHandler.checkSpaceMonumentBlockades(game, event);
        }
    }

    public static void tacticalActionSpaceCannonOffenceStep(
            Game game, Player player, List<Player> playersWithPds2, Tile tile) {
        if (game.isFowMode()) {
            ZephyrionAbilityHandler.offerMercenaryShipCount(game, playersWithPds2);
            if (playersWithPds2.size() > 1 || !playersWithPds2.contains(player)) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        spaceCannonTitle(player, game)
                                + text(
                                        TacticalActionMessages.spaceCannonPlayerCount(playersWithPds2.size()),
                                        player,
                                        game));
            }
            for (Player playerWithPds : playersWithPds2) {
                if (playerWithPds.isDummy() || playerWithPds.isNpc()) {
                    offerDummySpaceCannonOffence(game, player, playerWithPds, tile);
                    continue;
                }
                List<Button> spaceCannonButtons = StartCombatService.getSpaceCannonButtons(game, player, tile);
                spaceCannonButtons.add(Buttons.red(
                        "declinePDS_" + tile.getTileID() + "_" + player.getFaction(),
                        Msg.of("tactical.spaceCannon.decline.button"),
                        TacticalMessages.lang(playerWithPds)));
                MessageHelper.sendMessageToChannelWithButtons(
                        playerWithPds.getCorrectChannel(),
                        spaceCannonTitle(playerWithPds, game)
                                + text(
                                        TacticalActionMessages.spaceCannonCoverage(
                                                playerWithPds, tile.getRepresentation(), tile.getPosition()),
                                        playerWithPds,
                                        game),
                        spaceCannonButtons);
            }
        } else {
            StartCombatService.sendSpaceCannonButtonsToThread(player.getCorrectChannel(), game, player, tile);
        }
    }

    private static String spaceCannonTitle(Player recipient, Game game) {
        return text(TacticalActionMessages.spaceCannonTitle(UnitEmojis.pds.toString()), recipient, game) + "\n";
    }

    private static void offerDummySpaceCannonOffence(Game game, Player activePlayer, Player dummy, Tile tile) {
        String rollId = "combatRoll_" + tile.getPosition() + "_space_spacecannonoffence";
        List<Button> buttons = List.of(
                StartCombatService.spaceCannonForDummyButton(dummy, rollId, TacticalMessages.lang(activePlayer)),
                Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                activePlayer.getCorrectChannel(),
                spaceCannonTitle(activePlayer, game)
                        + text(
                                TacticalActionMessages.dummySpaceCannonCoverage(
                                        dummy.isNeutral(), tile.getRepresentation(), tile.getPosition()),
                                activePlayer,
                                game),
                buttons);
    }

    @ButtonHandler("useSafeHarbor")
    public static void useSafeHarbor(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(), player.getRepresentationNoPing() + " is using their safe harbor ability");

        for (Player p : game.getRealPlayersExcludingThis(player)) {
            if (FoWHelper.playerHasUnitsInSystem(player, tile)) {
                if ("letnev".equalsIgnoreCase(p.getFaction())) {
                    continue;
                }
                game.setStoredValue("safeHarborUsed", "yes");
                if ("saar".equalsIgnoreCase(p.getFaction())) {
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            player.getRepresentationNoPing() + " does not need to pay Saar due to their brotherhood.");
                    continue;
                }
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(), player.getRepresentation() + " spent 2tg for the purpose.");
                player.setTg(player.getTg() - 2);
                if ("jolnar".equalsIgnoreCase(p.getFaction())) {
                    MessageHelper.sendMessageToChannelWithButton(
                            p.getCorrectChannel(),
                            p.getRepresentation()
                                    + " you can use this button to research a tech that Mentak owns for 2tg.",
                            Buttons.GET_A_TECH);
                }
            }
        }
    }

    @ButtonHandler("tacticalAction")
    public static void selectRingThatActiveSystemIsIn(Player player, Game game, ButtonInteractionEvent event) {
        if (!player.isActivePlayer() && game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    text(TacticalActionMessages.factionEmoji("tactical.start.notActive", player), player, game));
            return;
        }
        if (player.getTacticalCC() < 1) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    text(TacticalActionMessages.factionEmoji("tactical.start.noTacticTokens", player), player, game));
            return;
        }
        resetStoredValuesForTacticalAction(game);
        game.removeStoredValue("fortuneSeekers");
        beginTacticalAction(game, player);
    }

    public static void resetStoredValuesForTacticalAction(Game game) {
        ValhavnAbilityHandler.clearReaveActionUse(game);
        ValhavnAbilityHandler.clearBloodlustActionUse(game);
        MigoTechHandler.clearLaghMetalAttractorsMovementBonus(game);
        ZephyrionAbilityHandler.clearMercenaryDefenseContract(game);
        VanguardUnitHandler.clearBulwarkSustain(game);
        VanguardBreakthroughHandler.clearTrainingDummiesState(game);
        game.setNaaluAgent(false);
        game.setWarfareAction(false);
        game.setL1Hero(false);
        game.removeStoredValue(TACTICAL_ACTION_LOGGED);
        game.removeStoredValue("violatedSystems");
        game.removeStoredValue("mercenarycaptaintrigged");
        game.removeStoredValue("vaylerianHeroActive");
        UydaiHeroService.clear(game);
        game.removeStoredValue(ArvaxiLeaderHandler.HERO_ACTIVE_KEY);
        game.removeStoredValue("tnelisCommanderTracker");
        TwilightsFallMonumentsButtonHandler.clearBlueTfMonumentCapacity(game);
        TwilightsFallMonumentsButtonHandler.clearOrangeTfMonumentMechs(game);
        TwilightsFallMonumentsButtonHandler.clearYellowTfMonumentHitContexts(game);
        MonumentsService.clearNaaluMonumentCoexistence(game);
        for (Player player : game.getRealPlayers()) {
            game.removeStoredValue("ASN" + player.getFaction());
            game.removeStoredValue("dihmohnCyclotron_" + player.getFaction());
        }
        game.removeStoredValue("planetsTakenThisRound");
        game.removeStoredValue("hiredGunsInPlay");
        game.removeStoredValue("allianceModeSimultaneousAction");
        game.removeStoredValue("absolLux");
        game.removeStoredValue("borrowedAuthorityColor");
        for (Player player : game.getRealPlayers()) {
            game.removeStoredValue(CombatInitiativeLLButtonHandler.STATE + player.getFaction());
            game.removeStoredValue(TransitRiderLLButtonHandler.STATE + player.getFaction());
        }
        game.removeStoredValue("ardentiaSubjugate");
        game.removeStoredValue("mentakHero");
        game.removeStoredValue("ghostagent_active");
        game.removeStoredValue("gyraxisActive");
        game.removeStoredValue("hearthcallMoveBonus");
        RiggedExplosivesLLButtonHandler.clearRiggedExplosives(game);
        TacticalRetreatLLButtonHandler.clearTacticalRetreat(game);
        XytherisLeadersHandler.clearMyrixAgentEffects(game);
        XytherisLeadersHandler.clearHeroUnitAbilityRoll(game);
        XytherisAbilityHandler.clearStingOfTheHiveRollState(game);
        PonthousUnitHandler.clearOldGlorySustain(game);
        ArcanumBreakthroughHandler.clearPowerWordWish(game);
        ArcanumPrimordialTechHandler.clearPowerWordPlaneShift(game);
        IxthLegendaryButtonHandler.clearHoraceAnomalies(game);
        ArcanumTechHandler.clearSigilOfTransmutation(game);
        KairnTechHandler.clearSurveyorsLensFragmentWindows(game);
        KairnUnitHandler.clearExcavatorMechExplore(game);
        KryxosBreakthroughHandler.clearPrototypeInnovators(game);
        MyrrAgent.clearProduction(game);
        ThronesUnitHandler.clearPendingGholaWindows(game);
        FrameShiftBrActionCardHandler.clear(game);
        MyrrTechHandler.clearSegmentedStructuring(game);
        ArdentiaUnitHandler.clearIronClawDeployUsed(game);
        DreamAgent.clearIgnoredAnomaly(game);
        TaBreakthroughHandler.clearSafeHavens(game);
        RevenantLeadersHandler.clearRedLeaderTacticalWindow(game);
        RevenantTechHandler.clearLazarusProduction(game);
        ThronesTechHandler.clearRiftTouchedBastion(game);
        MorphaUnitHandler.clearOozeDeploy(game);
        MorphaUnitHandler.clearCytoplasmicTransports(game);
        MorphaAbilityHandler.clearHydrosphericExtraction(game);
        HydromorphicCardHandler.clearTacticalActionEffects(game);
        BeansMonumentHandler.clearNatauMonumentAnomaly(game);
        RefractureRulesService.clearTacticalState(game);
        GameEventDraft.clear(game);

        game.getTacticalActionDisplacement().clear();
        for (Tile tile : game.getTileMap().values()) {
            TeHelperGeneral.addStationsToPlayArea(null, game, tile);
        }
    }

    public static void logTacticalAction(Game game, Player player) {
        Map<String, Object> payload = new HashMap<>();
        addIfNotEmpty(payload, "activeSystem", game.getActiveSystem());
        addIfNotEmpty(payload, "planetsTaken", game.getStoredValue("planetsTakenThisRound"));
        addIfNotEmpty(payload, "combat", game.getStoredValue("factionsInCombat"));
        addIfNotEmpty(payload, "summary", game.getStoredValue("currentActionSummary" + player.getFaction()));
        List<GameSubEvent> subEvents = CombatEventRecorder.withOutcomes(game, player, GameEventDraft.drain(game));
        if (!subEvents.isEmpty()) {
            payload.put("subEvents", GameEventDraft.toJsonNode(subEvents));
        }
        String movementState = GameEventDraft.drainMovement(game);
        TurnActionLog.record(game, TurnActionLog.TACTICAL);
        GameEventService.commit(game, GameEventType.TACTICAL_ACTION, player, payload, movementState);
    }

    private static void addIfNotEmpty(Map<String, Object> payload, String key, String value) {
        if (value != null && !value.isEmpty()) {
            payload.put(key, value);
        }
    }

    public static void beginTacticalAction(Game game, Player player) {
        TheodisiMonumentsHandler.remindThrone(game, player);
        TwilightsFallMonumentsButtonHandler.sendBlueTfMonumentButton(game, player);
        boolean prefersDistanceBasedTacticalActions =
                UserSettingsManager.get(player.getUserID()).isPrefersDistanceBasedTacticalActions();
        if (!game.isFowMode() && game.getRingCount() < 5 && prefersDistanceBasedTacticalActions) {
            alternateWayOfOfferingTiles(player, game);
        } else {
            String message = text(Msg.of("tactical.start.chooseRing"), player, game);
            if (!game.isFowMode()) {
                message += " " + text(Msg.of("tactical.activate.ringReminder"), player, game);
            }
            if (player.hasTech("fsd")) {
                message += Texts.getBean().render(Msg.of("tactical.activation.fractal"), Lang.of(game), game);
            }
            List<Button> ringButtons = ButtonHelper.getPossibleRings(player, game);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, ringButtons);
        }
    }

    private static void alternateWayOfOfferingTiles(Player player, Game game) {
        Map<String, Integer> distances =
                CheckDistanceHelper.getTileDistancesRelativeToAllYourUnlockedTiles(game, player);
        List<String> initialOffering =
                new ArrayList<>(CheckDistanceHelper.getAllTilesACertainDistanceAway(game, player, distances, 0));
        int maxDistance = 0;
        List<Button> buttons = new ArrayList<>();
        String messageKey = "tactical.start.chooseNearbySystem";
        if (initialOffering.size()
                        + CheckDistanceHelper.getAllTilesACertainDistanceAway(game, player, distances, 1)
                                .size()
                < 6) {
            initialOffering.addAll(CheckDistanceHelper.getAllTilesACertainDistanceAway(game, player, distances, 1));
            maxDistance = 1;
            messageKey = "tactical.start.chooseNearbyOrAdjacentSystem";
        }
        String message = text(Msg.of(messageKey), player, game);
        SupportedLanguage lang = TacticalMessages.lang(player);
        for (String pos : initialOffering) {
            Tile tile = game.getTileByPosition(pos);
            if (ButtonHelper.canActivateTile(game, player, tile)) {
                buttons.add(Buttons.green(
                        "ringTile_" + pos, tile.getRepresentationForButtons(game, player), tile.getTileEmoji(player)));
            }
        }
        buttons.add(Buttons.gray(
                "getTilesThisFarAway_" + (maxDistance + 1),
                TacticalActionMessages.tilesAwayButton(maxDistance + 1),
                lang));
        if (Constants.prisonerOneId.equals(player.getUserID()))
            buttons.addAll(ButtonHelper.getPossibleRings(player, game)); // TODO: Add option for this
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    @ButtonHandler("getTilesThisFarAway_")
    public static void getTilesThisFarAway(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        int desiredDistance = Integer.parseInt(buttonID.split("_")[1]);
        Map<String, Integer> distances =
                CheckDistanceHelper.getTileDistancesRelativeToAllYourUnlockedTiles(game, player);
        List<Button> buttons = new ArrayList<>();
        SupportedLanguage lang = TacticalMessages.lang(player);

        List<Integer> allDistances =
                (new HashSet<>(distances.values())).stream().sorted().toList();
        int distIndx =
                allDistances.stream().filter(i -> i <= desiredDistance).toList().size() - 1;
        int prevDistIndx = distIndx - 1;
        int nextDistIndx = distIndx + 1;
        if (prevDistIndx >= 0) {
            Integer prevDist = allDistances.get(prevDistIndx);
            buttons.add(Buttons.gray(
                    "getTilesThisFarAway_" + prevDist, TacticalActionMessages.tilesAwayButton(prevDist), lang));
        }
        for (String pos :
                CheckDistanceHelper.getAllTilesACertainDistanceAway(game, player, distances, desiredDistance)) {
            Tile tile = game.getTileByPosition(pos);
            String tileRepresentation = tile.getRepresentationForButtons(game, player);
            if (ButtonHelper.canActivateTile(game, player, tile)) {
                buttons.add(Buttons.green("ringTile_" + pos, tileRepresentation, tile.getTileEmoji(player)));
            }
        }

        if (nextDistIndx >= 0 && nextDistIndx < allDistances.size()) {
            Integer nextDist = allDistances.get(nextDistIndx);
            if (nextDist < 100) {
                buttons.add(Buttons.gray(
                        "getTilesThisFarAway_" + nextDist, TacticalActionMessages.tilesAwayButton(nextDist), lang));
            }
            if (desiredDistance >= 3 && allDistances.stream().anyMatch(i -> i.equals(100))) {
                buttons.add(
                        Buttons.red("getTilesThisFarAway_" + 100, Msg.of("tactical.start.farAway.button"), lang, "⚠️"));
            }
        }

        String message = text(Msg.of("tactical.start.chooseSystem"), player, game);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("ringTile_")
    public static void selectActiveSystem(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.replace("ringTile_", "");
        Tile tile = FOWPlusService.isVoid(game, pos) ? FOWPlusService.voidTile(pos) : game.getTileByPosition(pos);
        if (PoliticalMarriageLLButtonHandler.blocksActivation(game, player, tile)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("tactical.activation.marriage"), Lang.of(game), game));
            return;
        }
        if (!game.getStoredValue("borrowedAuthorityColor").isEmpty()
                && !ButtonHelper.canActivateTile(game, player, tile)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("tactical.activation.authority"), Lang.of(game), game));
            return;
        }
        if (TransitRiderLLButtonHandler.isActive(game, player)
                && (!ButtonHelper.canActivateTile(game, player, tile)
                        || !ButtonHelper.getOtherPlayersWithUnitsInTheSystem(player, game, tile)
                                .isEmpty())) {
            if (TransitRiderLLButtonHandler.fizzleOnUnseenOccupiedSystem(event, game, player, tile)) return;
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("tactical.activation.transit"), Lang.of(game), game));
            return;
        }
        if (!game.getStoredValue("ardentiaSubjugate").isEmpty() && tile.isHomeSystem(game)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("tactical.activation.subjugate"), Lang.of(game), game));
            return;
        }
        NatauAgent.clearAgentAdjacency(game, player);
        game.setActiveSystem(pos);
        SpaceCannonOffenceWindow.open(game);
        XyrixTechHandler.offerCrepuscularCopy(game, player, tile);
        BloomAbilityHandler.snapshotCoexistingPlanetsAtAction(game);
        MigoHarvestHandler.offerBlueHarvest(game, player);
        ThirtyKSecretHooks.onSystemActivated(game, player);
        FogSecretHooks.onSystemActivated(game, player);
        TacticalActionService.spendAndPlaceTokenIfNecessary(event, game, player, tile);
        VaettirUnitHandler.offerGrovewardenDeploy(game, player, tile);
        CrystellumTechHandler.offerResonanceDrive(player);
        DreamFactionTechHandler.offerNonEuclideanGeometries(game, player);
        if (RefractureRulesService.canUseFenrir(game, player)) {
            MessageHelper.sendMessageToChannelWithButton(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing()
                            + Texts.getBean().render(Msg.of("tactical.activation.engines"), Lang.of(game), game),
                    Buttons.green(
                            player.factionButtonChecker() + "planetAbilityExhaust_fenrir",
                            Msg.of("tactical.activation.engines.button"),
                            Lang.of(game),
                            PlanetEmojis.getPlanetEmojiOrNull("fenrir")));
        }
        if (ButtonHelper.isLawInPlay(game, "lightspeedregulations")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + Texts.getBean().render(Msg.of("tactical.activation.speed"), Lang.of(game), game));
        }
        DeepUnitHandler.offerDrown(game, player, tile);
        DeepBreakthroughHandler.offerEventHorizon(game, player);
        MigoTechHandler.offerLaghMetalAttractors(game, player, tile);
        NatauBreakthroughHandler.offerTetherOnActivation(game, player, tile);
        BlueReverieTechHelper.offerNetworkedConstructors(game, tile);
        BlueReverieArtifactRelicHandler.offerUnknownArtifact(game, player);
        TheodisiLegendaryButtonHandler.offerActivationAbility(game, player);
        IxthLegendaryButtonHandler.onSystemActivated(game, player);
        ArvaxiUnitHandler.offerWrathOfTheCovenantDiscard(game, player, tile);
        BlueReverieHelper.offerShameixBanePrompts(game, player, tile);
        BlueReverieRelicHandler.offerAendsTorch(game, player, tile);
        SarcosaCommanderHandler.offerAdjacencySelection(game, player);
        ThurvialiLeadersHandler.offerMendingLightButtons(game, tile);
        VanguardUnitHandler.offerBulwarkButton(game, player);
        ScrapyardAbilitiesHandler.offerActivationRigButtons(game, player);
        ScrapyardUnitHandler.offerFuelCellButton(game, player);
        ScrapyardTechHandler.offerHotswapping(game, tile, player);
        LostLegaciesRelicHandler.offerNaturesBoon(game, player);
        if (player.hasPlanet("jotunheim")
                && !player.getExhaustedPlanetsAbilities().contains("jotunheim")) {
            MessageHelper.sendMessageToChannelWithButton(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing()
                            + Texts.getBean().render(Msg.of("tactical.activation.husk"), Lang.of(game), game),
                    Buttons.green(
                            player.factionButtonChecker() + "planetAbilityExhaust_jotunheim",
                            Msg.of("tactical.activation.husk.button"),
                            Lang.of(game),
                            PlanetEmojis.getPlanetEmojiOrNull("jotunheim")));
        }
        for (Player valhavnPlayer : game.getRealPlayers()) {
            if (player != valhavnPlayer
                    && valhavnPlayer.hasUnit("valhavn_mech")
                    && tile.getUnitHolders().values().stream()
                            .anyMatch(holder -> holder.getUnitCount(UnitType.Pds, valhavnPlayer) > 0)) {
                List<Button> buttons = new ArrayList<>();
                for (Planet planet : tile.getPlanetUnitHolders()) {
                    if (planet.getUnitCount(UnitType.Pds, valhavnPlayer) > 0) {
                        buttons.add(Buttons.green(
                                valhavnPlayer.factionButtonChecker()
                                        + "placeOneNDone_skipbuild_mech_"
                                        + planet.getName(),
                                Texts.getBean().render(Msg.of("tactical.activation.mech"), Lang.of(game), game) + " "
                                        + Helper.getPlanetRepresentation(planet.getName(), game)));
                    }
                }

                MessageHelper.sendMessageToChannelWithButtons(
                        valhavnPlayer.getCorrectChannel(),
                        valhavnPlayer.getRepresentationNoPing() + ", "
                                + (game.isFowMode()
                                        ? Texts.getBean()
                                                .render(Msg.of("tactical.activation.anonymous"), Lang.of(game), game)
                                        : player.getRepresentationNoPing())
                                + " " + Texts.getBean().render(Msg.of("tactical.activation.pds"), Lang.of(game), game),
                        buttons);
            }
        }
        for (Player deepPlayer : game.getRealPlayers()) {
            if (player != deepPlayer
                    && game.playerHasLeaderUnlockedOrAlliance(deepPlayer, "deepcommander")
                    && FoWHelper.playerHasShipsInSystem(deepPlayer, tile)
                    && tile.getPlanetUnitHolders().isEmpty()) {
                List<Button> buttons = new ArrayList<>();
                buttons.addAll(ButtonHelper.getExhaustButtonsWithTG(game, player, "inf"));
                buttons.add(Buttons.DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT);
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentation()
                                + Texts.getBean().render(Msg.of("tactical.activation.influence"), Lang.of(game), game),
                        buttons);
            }
        }
        if (player.hasTechReady("aobrynfolkhb") && tile.containsPlayersUnits(player)) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "exhaustTech_aobrynfolkhb",
                    Msg.of("tactical.activation.beacon.button"),
                    Lang.of(game),
                    FactionEmojis.brynfolk));
            buttons.add(Buttons.DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + Texts.getBean().render(Msg.of("tactical.activation.beacon"), Lang.of(game), game),
                    buttons);
        }
        if (game.isMonumentsMode()) {
            BeansMonumentHandler.offerNatauMonumentAnomaly(game, player, tile);
            BeansMonumentHandler.offerValhavnMonumentPdsMove(game, player, tile);
            for (Player monumentOwner : game.getRealPlayers()) {
                if (MonumentsService.isMonumentOnBoard(game, monumentOwner, "creuss_monument")
                        && tile == MonumentsService.getMonumentTile(game, monumentOwner, "creuss_monument")) {
                    MonumentsButtonHandler.sendRevenantCircuitButtons(game, tile, monumentOwner);
                }
                if (MonumentsService.isMonumentOnBoard(game, monumentOwner, "firmament_monument")
                        && tile == MonumentsService.getMonumentTile(game, monumentOwner, "firmament_monument")) {
                    MonumentsTEButtonHandler.placeEpiphanyControlToken(game, monumentOwner, player);
                }
                if (MonumentsService.isMonumentOnBoard(game, monumentOwner, "obsidian_monument")
                        && tile == MonumentsService.getMonumentTile(game, monumentOwner, "obsidian_monument")
                        && monumentOwner.isOtherPlayerPuppeted(player)) {
                    MessageHelper.sendMessageToChannelWithButton(
                            monumentOwner.getCorrectChannel(),
                            monumentOwner.getRepresentation()
                                    + ", the puppeted player " + player.getRepresentationNoPing()
                                    + " has activated the system containing _Epiphany Hollow_. You may replace 2 infantry on a planet they control with your infantry, they enter coexistence.",
                            MonumentsTEButtonHandler.sendEpiphanyHollowButton(monumentOwner, player));
                }
                if (MonumentsService.isMonumentOnBoard(game, monumentOwner, "cymiae_monument")
                        && tile == MonumentsService.getMonumentTile(game, monumentOwner, "cymiae_monument")
                        && player != monumentOwner) {
                    ActionCardHelper.sendACDiscardButtons(player);

                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            player.getRepresentation()
                                    + Texts.getBean().render(Msg.of("tactical.activation.palace"), Lang.of(game), game)
                                    + Texts.getBean()
                                            .render(Msg.of("tactical.activation.discard"), Lang.of(game), game));
                }
                if (monumentOwner == player
                        && MonumentsService.isMonumentOnBoard(game, player, "dihmohn_monument")
                        && MonumentsService.isMonumentReady(game, player, "dihmohn_monument")) {
                    MessageHelper.sendMessageToChannelWithButton(
                            player.getCorrectChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("tactical.finish.cyclotron")
                                                    .with("player", player.getRepresentation())
                                                    .with(
                                                            "system",
                                                            MonumentsService.getMonumentTile(
                                                                            game, player, "dihmohn_monument")
                                                                    .getRepresentation()),
                                            Lang.of(game),
                                            game),
                            MonumentsDSButtonHandler.offerCyclotronButton(player));
                }
                if (monumentOwner == player && MonumentsService.isMonumentOnBoard(game, player, "ghoti_monument")) {
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("tactical.finish.empty")
                                                    .with(
                                                            "system",
                                                            MonumentsService.getMonumentTile(
                                                                            game, player, "ghoti_monument")
                                                                    .getRepresentation()),
                                            Lang.of(game),
                                            game));
                }
                if (MonumentsService.isMonumentOnBoard(game, monumentOwner, "lizho_monument")
                        && tile == MonumentsService.getMonumentTile(game, monumentOwner, "lizho_monument")) {
                    MessageHelper.sendMessageToChannelWithButtons(
                            monumentOwner.getCorrectChannel(),
                            monumentOwner.getRepresentation()
                                    + ", " + player.getRepresentationNoPing()
                                    + " activated the system containing _Nightfall Fortress_. "
                                    + "You may either remove 1 other player's token from this system, or gain 1 command token.",
                            MonumentsDSButtonHandler.getNightfallButtons(player, monumentOwner, game, tile));
                }
                if (MonumentsService.isMonumentOnBoard(game, monumentOwner, "rhodun_monument")
                        && tile == MonumentsService.getMonumentTile(game, monumentOwner, "rhodun_monument")) {
                    MessageHelper.sendMessageToChannelWithButtons(
                            monumentOwner.getCorrectChannel(),
                            monumentOwner.getRepresentation()
                                    + ", " + (player == monumentOwner ? " you " : player.getRepresentation())
                                    + " "
                                    + Texts.getBean().render(Msg.of("tactical.activation.vault"), Lang.of(game), game),
                            MonumentsDSButtonHandler.getVaultFlipButtons(monumentOwner));
                }
                if (monumentOwner != player
                        && MonumentsService.isMonumentOnBoard(game, monumentOwner, "kaltrim_monument")
                        && tile == MonumentsService.getMonumentTile(game, monumentOwner, "kaltrim_monument")) {
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCorrectChannel(),
                            player.getRepresentation() + " "
                                    + Texts.getBean().render(Msg.of("tactical.activation.cost"), Lang.of(game), game),
                            ButtonHelper.getLoseCCButtons(player));
                }
                if (MonumentsService.isMonumentOnBoard(game, monumentOwner, "xin_monument")
                        && tile == MonumentsService.getMonumentTile(game, monumentOwner, "xin_monument")) {
                    MessageHelper.sendMessageToChannelWithButtons(
                            monumentOwner.getCorrectChannel(),
                            monumentOwner.getRepresentation()
                                    + ", " + (player == monumentOwner ? " you" : player.getRepresentationNoPing())
                                    + " activated the system containing _Celestial Court_, and thus may either gain or flip 1 balance token.",
                            ButtonHelper.getBalanceButtons(monumentOwner));
                }
            }
        }
        for (Player consulateOwner : game.getRealPlayers()) {
            if (consulateOwner.ownsUnit("kaltrim_pds")
                    && consulateOwner.getAbilityNeighbours().contains(player)
                    && KaltrimUnitHandler.canDeployConsulate(consulateOwner, game)) {
                KaltrimUnitHandler.offerConsulateDeploy(consulateOwner, player, game);
            }
            if (consulateOwner.hasTech("dskaltpds")
                    && player != consulateOwner
                    && ButtonHelper.doesPlayerHaveUnitHere("kaltrim_pds2", consulateOwner, tile)) {
                KaltrimUnitHandler.offerButtonsToCaptureConsulateInf(game, consulateOwner, player, tile);
            }
        }
        KaltrimUnitHandler.offerShrineInfantryRemoval(game, player, tile);
        KaltrimTechHandler.offerKaldurArrestField(player, game, tile);
        Player agentOwner = game.getPlayerFromLeader("scrapyardagent");
        if (agentOwner != null && agentOwner.hasUnexhaustedLeader("scrapyardagent")) {
            ScrapyardAgent.offer(player, agentOwner);
        }
        DreamPromissoryHandler.returnVisionsOnSystemActivation(event, game, player, tile);
        AlluringThroneService.offerIllustrionLegendaryAbility(game, tile, player);
        ArcanumTechHandler.offerSigilOfTransmutation(event, game, player, tile);
        XytherisAgent.offerAfterActivation(game, player);
        game.setStoredValue("possiblyUsedRift", "");
        ThronesTechHandler.offerRiftTouchedBastion(game, tile);
        game.setStoredValue("lastActiveSystem", pos);
        List<Button> systemButtons = TacticalActionService.getTilesToMoveFrom(player, game, event);
        FileUpload file = SystemContextImage.upload(game, event, 1, tile.getPosition(), player);

        StringBuilder message = new StringBuilder(text(
                TacticalActionMessages.activated(player, tile.getRepresentationForButtons(game, player)),
                player,
                game));

        LoreService.showSystemLore(player, game, pos, LoreService.TRIGGER.ACTIVATED);
        if (!game.isFowMode()) {
            for (Player player_ : game.getRealPlayers()) {
                if (!game.isL1Hero()
                        && !player.getFaction().equalsIgnoreCase(player_.getFaction())
                        && !player_.isPlayerMemberOfAlliance(player)
                        && FoWHelper.playerHasUnitsInSystem(player_, tile)) {
                    message.append('\n')
                            .append(text(
                                    TacticalActionMessages.representation("tactical.activation.unitsPresent", player_),
                                    player,
                                    game));
                }
            }
            for (UnitHolder planet : tile.getPlanetUnitHolders()) {
                if (player.getPlanets().contains(planet.getName())) {
                    continue;
                }
                for (String attachment : planet.getTokenList()) {
                    if (attachment.contains("sigma_weirdway")) {
                        message.append(
                                Texts.getBean().render(Msg.of("tactical.activation.weirdway"), Lang.of(game), game));
                        break;
                    }
                }
            }
        } else {
            for (Player player_ : game.getRealPlayers()) {
                if (player_ == player
                        || !FoWHelper.getTilePositionsToShow(game, player_).contains(pos)) {
                    continue;
                }
                String playerMessage = TacticalMessages.render(
                        TacticalActionMessages.activationFogNotice(
                                player_, tile.getRepresentationForButtons(game, player_), player),
                        Lang.of(player_),
                        game);
                MessageHelper.sendPrivateMessageToPlayer(player_, game, playerMessage);
            }
            ButtonHelper.resolveOnActivationEnemyAbilities(game, tile, player, false, event);
        }
        game.setStoredValue(
                "currentActionSummary" + player.getFaction(),
                game.getStoredValue("currentActionSummary" + player.getFaction()) + " "
                        + Texts.getBean().render(Msg.of("tactical.activation.summaryActivated"), Lang.of(game), game)
                        + " " + tile.getRepresentationForButtons(game, player) + ".");
        GameEventDraft.open(game);
        if ((game.playerHasLeaderUnlockedOrAlliance(player, "celdauricommander") || player.hasTech("tf-starbasewebway"))
                && CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Spacedock)
                        .contains(tile)) {
            List<Button> buttons = new ArrayList<>();
            Button getCommButton = Buttons.GAIN_1_COMMODITY;
            buttons.add(getCommButton);
            String msg = player.getRepresentation()
                    + " you have Henry Storcher, the Celdauri Commander, and activated a system with your space dock. Please use the button to get a commodity.";
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
        }

        List<Player> playersWithPds2 = ButtonHelper.getPlayersWithPds2Cover(player, game, pos);
        if (!game.isFowMode() && !playersWithPds2.isEmpty() && !game.isL1Hero()) {
            Tile pdsTile = game.getTileByPosition(pos);
            Map<String, PdsCoverage> pdsCoverage =
                    pdsTile == null ? null : PdsCoverageHelper.calculatePdsCoverage(game, pdsTile);
            List<String> mentions = new ArrayList<>();
            int totalDice = 0;
            for (Player playerWithPds : playersWithPds2) {
                if (playerWithPds == player) {
                    continue;
                }
                PdsCoverage coverage = pdsCoverage == null ? null : pdsCoverage.get(playerWithPds.getFaction());
                if (coverage == null) {
                    mentions.add(playerWithPds.getRepresentationNoPing());
                    continue;
                }
                totalDice += coverage.getCount();
                mentions.add(
                        text(TacticalActionMessages.spaceCannonDice(playerWithPds, coverage.getCount()), player, game));
            }
            if (!mentions.isEmpty()) {
                String total = mentions.size() > 1 && totalDice > 0
                        ? text(TacticalActionMessages.spaceCannonTotal(totalDice), player, game)
                        : "";
                message.append('\n')
                        .append(text(
                                TacticalActionMessages.spaceCannonRange(player, String.join(", ", mentions), total),
                                player,
                                game));
            }
        }

        if (tile.getPlanetUnitHolders().isEmpty()
                && ButtonHelper.doesPlayerHaveFSHere("mortheus_flagship", player, tile)
                && !tile.getUnitHolders().get("space").getTokenList().contains(Mapper.getTokenID(Constants.FRONTIER))) {
            String msg = player.getRepresentationUnfogged()
                    + " automatically added 1 frontier token to the system due to the Particle Sieve (the Mortheus flagship).";
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
            AddTokenCommand.addToken(event, tile, Constants.FRONTIER, game);
        }

        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message.toString());

        List<Button> button3 = L1z1xAgent.buttons(game, tile, player);
        if (player.hasUnexhaustedLeader("l1z1xagent") && !button3.isEmpty() && !game.isL1Hero()) {
            String msg = text(
                    TacticalActionMessages.l1z1xAgent(
                            player, AgentLifecycle.agentNameForHolder(game, player, "l1z1xagent")),
                    player,
                    game);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, button3);
        }

        List<Button> button4 = ButtonHelperAgents.getTFAwakenButtons(game, tile, player);
        if (player.hasTech("tf-awaken") && !button3.isEmpty() && !game.isL1Hero()) {
            String msg = text(TacticalActionMessages.unfogged("tactical.activation.awaken", player), player, game);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, button4);
        }

        if (tile.isAnomaly() && player.getPlayableActionCards().contains("harness")) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    TacticalMessages.render(
                            TacticalActionMessages.representation("tactical.activation.harnessEnergy", player),
                            Lang.of(player),
                            game));
        }

        if (FoWHelper.otherPlayersHaveShipsInSystem(player, tile, game)
                && player.getPlayableActionCards().contains("rally")) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    TacticalMessages.render(
                            TacticalActionMessages.representation("tactical.activation.rally", player),
                            Lang.of(player),
                            game));
        }

        if (player.hasUnlockedBreakthrough("argentbt")
                && !FoWHelper.otherPlayersHaveUnitsInSystem(player, tile, game)
                && FoWHelper.playerHasUnitsInSystem(player, tile)) {
            game.setStoredValue("argentBTUse", "yes");
            List<Button> button2 = ButtonHelper.argentBreakthroughResolution(player, tile, game);
            if (ButtonHelper.argentBreakthroughResolution(player, tile, game).size() > 1) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        text(
                                TacticalActionMessages.representation("tactical.activation.wingTransfer", player),
                                player,
                                game),
                        button2);
            }
        }

        ArcanumBreakthroughHandler.offerPowerWordWish(event, game, player);

        List<Button> button2 = ButtonHelper.scanlinkResolution(player, tile, game);
        if ((player.hasTech("sdn") || player.hasTech("absol_sdn") || player.hasTech("wavelength"))
                && !button2.isEmpty()
                && !game.isL1Hero()) {
            if (game.isTwilightsFallMode()) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        text(
                                TacticalActionMessages.representation("tactical.activation.wavelength", player),
                                player,
                                game),
                        button2);
            } else {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        text(
                                TacticalActionMessages.representation("tactical.activation.scanlink", player),
                                player,
                                game),
                        button2);
            }
        }
        if (!game.isL1Hero()) {
            Tile activeSystem = tile;

            for (Player archive : game.getRealPlayers()) {
                if (!archive.ownsUnit("tk-visionariaarchive")) continue;
                if (!ButtonHelper.getTilesOfPlayersSpecificUnits(game, archive, UnitType.Spacedock)
                        .contains(activeSystem)) continue;

                String id = player.factionButtonChecker() + "useVisionariaArchive_" + archive.getColor();
                Button use = Buttons.red(
                        id, Msg.of("tactical.activation.archive.button"), Lang.of(game), MiscEmojis.tf_ability);
                String msg = player.getRepresentation() + " "
                        + Texts.getBean().render(Msg.of("tactical.activation.archive"), Lang.of(game), game);
                if (player != archive) {
                    msg += " "
                            + Texts.getBean()
                                    .render(
                                            Msg.of("tactical.activation.also")
                                                    .with("player", archive.getRepresentationNoPing()),
                                            Lang.of(game),
                                            game);
                }
                msg += Texts.getBean()
                        .render(Msg.of("tactical.activation.goods").with("count", player.getTg()), Lang.of(game), game);

                List<Button> buttons = List.of(
                        use,
                        Buttons.DONE_DELETE_BUTTONS.withLabel(
                                Texts.getBean().render(Msg.of("tactical.activation.decline"), Lang.of(game), game)));
                MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(archive.getCorrectChannel(), msg, buttons);
            }

            for (Player remnant : game.getRealPlayers()) {
                if (!remnant.ownsUnit("tk-saturnremnant")) continue;
                if (!ButtonHelper.getTilesOfPlayersSpecificUnits(game, remnant, UnitType.Pds)
                                .contains(activeSystem)
                        || FoWHelper.otherPlayersHaveShipsInSystem(remnant, activeSystem, game)) {
                    continue;
                }
                UnitKey key = Units.getUnitKey(UnitType.Cruiser, remnant.getColor());
                if (ButtonHelperFactionSpecific.vortexButtonAvailable(game, key)) {
                    String id = remnant.factionButtonChecker() + "placeOneNDone_skipbuild_cruiser_"
                            + activeSystem.getPosition();
                    String label = Texts.getBean().render(Msg.of("tactical.activation.deploy"), Lang.of(game), game);
                    Button deploy = Buttons.green(id, label, FactionEmojis.Titans);
                    String msg = remnant.getRepresentationUnfogged()
                            + Texts.getBean().render(Msg.of("tactical.activation.saturn"), Lang.of(game), game);
                    List<Button> buttons = List.of(
                            deploy,
                            Buttons.DONE_DELETE_BUTTONS.withLabel(Texts.getBean()
                                    .render(Msg.of("tactical.activation.decline"), Lang.of(game), game)));
                    MessageHelper.sendMessageToChannelWithButtons(remnant.getCorrectChannel(), msg, buttons);
                }
            }

            for (Player flaah : game.getRealPlayers()) {
                if (ButtonHelper.doesPlayerHaveUnitHere("tk-flaahhyphae", flaah, activeSystem)) {
                    List<Button> buttons = new ArrayList<>();
                    String buildID = flaah.factionButtonChecker() + "umbatTile_" + activeSystem.getPosition();
                    int amt = activeSystem.getSpaceUnitHolder().getUnitCount(UnitType.Carrier, flaah) * 2;
                    buttons.add(Buttons.green(
                            buildID,
                            Msg.of("tactical.activation.flaah.button").with("count", amt),
                            Lang.of(game),
                            FactionEmojis.Arborec));
                    buttons.add(Buttons.DONE_DELETE_BUTTONS.withLabel(
                            Texts.getBean().render(Msg.of("tactical.activation.decline"), Lang.of(game), game)));
                    MessageHelper.sendMessageToChannelWithButtons(
                            flaah.getCorrectChannel(),
                            flaah.getRepresentation() + " "
                                    + Texts.getBean().render(Msg.of("tactical.activation.build"), Lang.of(game), game),
                            buttons);
                }
            }
            if (player.hasAbility("safe_harbor") && FoWHelper.otherPlayersHaveUnitsInSystem(player, tile, game)) {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "useSafeHarbor_" + pos,
                        Msg.of("tactical.activation.harbor.button"),
                        Lang.of(game)));
                buttons.add(Buttons.DONE_DELETE_BUTTONS.withLabel(
                        Texts.getBean().render(Msg.of("tactical.activation.no"), Lang.of(game), game)));
                String msg = player.getRepresentation()
                        + Texts.getBean().render(Msg.of("tactical.activation.harbor"), Lang.of(game), game);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
            }

            Set<String> tokens = activeSystem.getSpaceUnitHolder().getTokenList();
            if (player.hasAbility("incursion")
                    && (tokens.contains(Constants.TOKEN_BREACH_ACTIVE)
                            || tokens.contains(Constants.TOKEN_BREACH_INACTIVE))) {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "flipBreach_" + pos,
                        TacticalActionMessages.flipBreachButton(tokens.contains(Constants.TOKEN_BREACH_ACTIVE)),
                        TacticalMessages.lang(player)));
                buttons.add(noThanksButton(player));
                String msg = text(
                        TacticalActionMessages.representation("tactical.activation.flipBreach", player), player, game);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
            }
            if (player.hasPlayablePromissoryInHand("nanolink")
                    && !activeSystem.getPlanetUnitHolders().isEmpty()
                    && FoWHelper.playerHasPlanetsInSystem(player, activeSystem)) {
                SupportedLanguage cardsInfoLang = Lang.of(player);
                String msg = TacticalMessages.render(
                        TacticalActionMessages.representation("tactical.activation.nanoLink", player),
                        cardsInfoLang,
                        game);
                List<Button> buttons = List.of(
                        Buttons.green(
                                "startCourierTransport_" + pos,
                                Msg.of("tactical.activation.nanoLink.button"),
                                cardsInfoLang),
                        Buttons.DONE_DELETE_BUTTONS.withLabel(
                                TacticalMessages.render(Msg.of("common.noThanks.button"), cardsInfoLang, game)));
                if (TeHelperPromissories.getCourierTransportButtons(game, player, pos)
                                .size()
                        > 1) {
                    MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
                }
            }
            if (player.hasTech("tf-couriertransport")
                    && !activeSystem.getPlanetUnitHolders().isEmpty()
                    && FoWHelper.playerHasPlanetsInSystem(player, activeSystem)) {
                SupportedLanguage cardsInfoLang = Lang.of(player);
                String msg = TacticalMessages.render(
                        TacticalActionMessages.representation("tactical.activation.courierTransport", player),
                        cardsInfoLang,
                        game);
                List<Button> buttons = List.of(
                        Buttons.green(
                                "startCourierTransport_" + pos,
                                Msg.of("tactical.activation.courierTransport.button"),
                                cardsInfoLang),
                        Buttons.DONE_DELETE_BUTTONS.withLabel(
                                TacticalMessages.render(Msg.of("common.noThanks.button"), cardsInfoLang, game)));
                if (TeHelperPromissories.getCourierTransportButtons(game, player, pos)
                                .size()
                        > 1) {
                    MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
                }
            }
        }
        if (player.hasAbility("awaken")
                || player.hasUnit("titans_flagship")
                || player.hasUnit("sigma_ul_flagship_1")
                || player.hasUnit("sigma_ul_flagship_2")) {
            ButtonHelper.resolveTitanShenanigansOnActivation(player, game, tile, event);
        }
        if (player.hasAbility("plague_reservoir") && player.hasTech("dxa")) {
            for (Planet planetUH : tile.getPlanetUnitHolders()) {
                String planet = planetUH.getName();
                if (player.getPlanetsAllianceMode().contains(planetUH.getName()) && !planetUH.isSpaceStation()) {
                    String msg10 = player.getRepresentationUnfogged()
                            + " when you get to the invasion step of the tactical action, you may have an opportunity to use _Dacxive Animators_ on "
                            + Helper.getPlanetRepresentation(planet, game)
                            + ". Only use this on one planet, per the **Plague Reservoir** ability.";
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCorrectChannel(), msg10, ButtonHelper.getDacxiveButtons(planet, player));
                }
            }
        }

        if (player.hasAbility("plague_reservoir") && player.hasTech("dsvaylr")) {
            for (Planet planetUH : tile.getPlanetUnitHolders()) {
                String planet = planetUH.getName();
                if (player.getPlanetsAllianceMode().contains(planetUH.getName())) {
                    String msg10 = player.getRepresentationUnfogged()
                            + " when you get to the invasion step of the tactical action, you may have an opportunity to use _Scavenger Exos_ on "
                            + Helper.getPlanetRepresentation(planet, game)
                            + ". Only use this on one planet, per the **Plague Reservoir** ability.";
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCorrectChannel(), msg10, ButtonHelper.getScavengerExosButtons(player));
                    break;
                }
            }
        }
        if (!game.isL1Hero()
                && player.hasUnexhaustedLeader("dreamagent")
                && !DreamAgent.anomalyTiles(game).isEmpty()) {
            DreamAgent.offerBeforeTacticalAction(game, player, player);
        }
        NatauAgent.offerAfterActivation(game, player);
        NatauPromissoryHandler.offerRupture(game, player);
        KairnPromissoryHandler.offerArchaeologicalOutpostExplore(game, tile);

        // Send buttons to move

        // send ephemeral image
        if (!game.isFowMode()) {
            MessageHelper.sendEphemeralFileInResponseToButtonPressComplete(file, event);
        }
        String moveFromMessage =
                text(TacticalActionMessages.noPing("tactical.activation.chooseFirstSystem", player), player, game);
        String activeSystemFleetSummary = ButtonHelper.fleetAndCapacitySummary(player, game, tile);
        if (!activeSystemFleetSummary.isEmpty()) {
            moveFromMessage +=
                    "\n" + text(TacticalActionMessages.activeSystemFleet(activeSystemFleetSummary), player, game);
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), moveFromMessage, systemButtons);

        // Resolve other abilities
        if (player.hasAbility("recycled_materials")) {
            List<Button> buttons = ButtonHelperFactionSpecific.getRohDhnaRecycleButtons(game, tile, player);
            if (!buttons.isEmpty()) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        Texts.getBean().render(Msg.of("tactical.activation.recycle"), Lang.of(game), game),
                        buttons);
            }
        }
        if (player.hasRelic("absol_plenaryorbital")
                && !tile.isHomeSystem(game)
                && !tile.isMecatol(game)
                && !player.hasUnit("plenaryorbital")) {
            List<Button> buttons4 = ButtonHelper.getAbsolOrbitalButtons(game, tile, player);
            if (!buttons4.isEmpty()) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        Texts.getBean().render(Msg.of("tactical.activation.orbital"), Lang.of(game), game),
                        buttons4);
            }
        }
        if (VoidTetherService.meetsCriteria(game, player, tile)) {
            VoidTetherService.postInitialButtons(game, player, tile);
        }

        if (!game.isFowMode() && !game.isL1Hero()) {
            ButtonHelper.resolveOnActivationEnemyAbilities(game, tile, player, false, event);
        }
        if (!game.isL1Hero()) {
            resolveMagenOnActivation(game, tile);
        }
        game.removeStoredValue("crucibleBoost");
        game.removeStoredValue("flankspeedBoost");
        game.removeStoredValue("baldrickGDboost");
        game.removeStoredValue("tempestaUsed");
        ButtonHelper.deleteMessage(event);
    }

    private static void resolveMagenOnActivation(Game game, Tile activeSystem) {
        for (Player magenPlayer : game.getPlayers().values()) {
            boolean has = activeSystem.containsPlayersUnitsWithModelCondition(magenPlayer, UnitModel::getIsStructure);
            if (magenPlayer.hasAbility("byssus")) {
                for (UnitHolder planet : activeSystem.getPlanetUnitHolders()) {
                    if (planet.getUnitCount(UnitType.Mech, magenPlayer) > 0) {
                        has = true;
                    }
                }
            }
            for (UnitHolder p : activeSystem.getPlanetUnitHolders()) {
                for (String token : p.getTokenList()) {
                    if (magenPlayer.getPlanets().contains(p.getName()) && token.contains("superweapon")) {
                        has = true;
                        break;
                    }
                }
            }
            if (!has || !magenPlayer.hasTech("md")) continue;
            TeHelperTechs.resolveMagen(game, magenPlayer, activeSystem, false);
        }

        for (Player btb : game.getRealPlayers()) {
            if (!btb.ownsUnit("tk-blacktrenchbulwark")) continue;
            if (!ButtonHelper.getTilesOfPlayersSpecificUnits(game, btb, UnitType.Pds)
                    .contains(activeSystem)) continue;
            TeHelperTechs.resolveMagen(game, btb, activeSystem, true);
        }
    }

    public static List<Button> getButtonsForAllUnitsInSystem(Player player, Game game, Tile tile, String moveOrRemove) {
        String factionChecker = player.factionButtonChecker();
        SupportedLanguage lang = TacticalMessages.lang(player);
        List<Button> buttons = new ArrayList<>();
        List<UnitType> movableFromPlanets = new ArrayList<>(List.of(UnitType.Infantry, UnitType.Mech));
        if (player.hasTech("ffac2") || player.hasUnit("tf-floatingfactory") || player.hasUnit("saar_spacedock")) {
            movableFromPlanets.add(UnitType.Spacedock);
        }
        if (player.hasAbility("miniaturization")) {
            movableFromPlanets.addAll(List.of(UnitType.Spacedock, UnitType.Pds, UnitType.Monument));
        }
        if (player.hasUnlockedBreakthrough("xytherisbt") && player.hasUpgradedUnit("pds2")) {
            movableFromPlanets.add(UnitType.Pds);
        }
        if (game.isMonumentsMode() && player.hasUnit("pinktf_monument")) {
            movableFromPlanets.add(UnitType.Monument);
        }

        boolean remove = "remove".equalsIgnoreCase(moveOrRemove);
        Map<String, String> planetRepresentations = Mapper.getPlanetRepresentations();
        for (Entry<String, UnitHolder> entry : tile.getUnitHolders().entrySet()) {
            String name = entry.getKey();
            String planetName = planetRepresentations.get(name);
            if (planetName == null) {
                planetName = name;
            }
            UnitHolder unitHolder = entry.getValue();
            for (UnitKey unitKey : unitHolder.getUnitKeys()) {
                if (!player.unitBelongsToPlayer(unitKey)) {
                    boolean belongsToUnlockedAlly = false;
                    UnitType uT = unitKey.unitType();
                    if (uT == UnitType.Infantry || uT == UnitType.Fighter || uT == UnitType.Mech) {
                        for (Player p2 : game.getRealPlayers()) {
                            if (p2.unitBelongsToPlayer(unitKey)
                                    && player.getAllianceMembers().contains(p2.getFaction())
                                    && !tile.hasPlayerCC(p2)) {
                                belongsToUnlockedAlly = true;
                            }
                        }
                    }
                    if (!belongsToUnlockedAlly) {
                        continue;
                    }
                }
                UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                if (PirateHordeBrActionCardHandler.isActive(game, player)
                        && (unitModel == null || !unitModel.getIsShip())) {
                    continue;
                }
                boolean isFlightStructure =
                        player.hasAbility("radiant_grafting_flight") && unitModel != null && unitModel.getIsStructure();
                if (unitHolder instanceof Planet
                        && !movableFromPlanets.contains(unitKey.unitType())
                        && !isFlightStructure) continue;

                List<Integer> states = unitHolder.getUnitsByState().get(unitKey);
                for (UnitState state : UnitState.values()) {
                    int amt = UnitHolder.getUnitStateCount(states, state);
                    for (int x = 1; x <= Math.min(2, amt); x++) {
                        Button move = ButtonHelper.buildMoveUnitButton(
                                player, tile, unitHolder, state, unitKey, x, false, remove);
                        buttons.add(move);
                    }
                }
            }
        }

        if ("Remove".equalsIgnoreCase(moveOrRemove)) {
            buttons.add(Buttons.gray(
                    factionChecker + "unitTacticalRemove_" + tile.getPosition() + "_removeAllShips",
                    Msg.of("combat.unitPick.removeAllShips.button"),
                    lang));
            buttons.add(Buttons.gray(
                    factionChecker + "unitTacticalRemove_" + tile.getPosition() + "_removeAll",
                    Msg.of("combat.unitPick.removeAllUnits.button"),
                    lang));
            buttons.add(
                    Buttons.blue(factionChecker + "doneRemoving", Msg.of("tactical.units.doneRemoving.button"), lang));
            return buttons;
        } else {
            if (game.playerHasLeaderUnlockedOrAlliance(player, "tneliscommander")
                    && game.getStoredValue("tnelisCommanderTracker").isEmpty())
                buttons.add(Buttons.blue(
                        "declareUse_Tnelis Commander_" + tile.getPosition(),
                        "Use Tnelis Commander",
                        FactionEmojis.tnelis));

            if (!PirateHordeBrActionCardHandler.isActive(game, player)) {
                buttons.add(Buttons.gray(
                        factionChecker + "unitTacticalMove_" + tile.getPosition() + "_moveAll",
                        Msg.of("tactical.units.moveAll.button"),
                        lang));
            }
            buttons.add(Buttons.blue(
                    factionChecker + "doneWithOneSystem_" + tile.getPosition(),
                    Msg.of("tactical.units.doneWithSystem.button"),
                    lang));
        }

        Map<String, Map<UnitKey, List<Integer>>> displacedUnits = game.getTacticalActionDisplacement();
        for (UnitHolder uh : tile.getUnitHolders().values()) {
            String uhKey = tile.getPosition() + "-" + uh.getName();
            if (!displacedUnits.containsKey(uhKey)) continue;

            Map<UnitKey, List<Integer>> unitsMovedFromUnitHolder = displacedUnits.get(uhKey);
            for (Entry<UnitKey, List<Integer>> entry : unitsMovedFromUnitHolder.entrySet()) {
                List<Integer> states = entry.getValue();
                if (states == null) continue;
                for (UnitState state : UnitState.values()) {
                    int amt = UnitHolder.getUnitStateCount(states, state);
                    for (int x = 1; x <= Math.min(2, amt); x++) {
                        Button reverse = ButtonHelper.buildMoveUnitButton(
                                player, tile, uh, state, entry.getKey(), x, true, false);
                        buttons.add(reverse);
                    }
                }
            }
        }
        if (!displacedUnits.isEmpty()) {
            Button validTile2 = Buttons.green(
                    factionChecker + "unitTacticalMove_" + tile.getPosition() + "_reverseAll",
                    Msg.of("tactical.units.undoAll.button"),
                    lang);
            buttons.add(validTile2);
        }
        return buttons;
    }
}
