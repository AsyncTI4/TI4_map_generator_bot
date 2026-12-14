package ti4.service.tech;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.components.ComponentInteraction;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.contest.replay.service.CombatReplayService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.DoneButtonKind;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.dream.DreamFactionTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.netrunners.NetrunnersAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.netrunners.NetrunnersPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.netrunners.NetrunnersTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.netrunners.NetrunnersUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta.TaFactionTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.UydaiTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.jotunn.JotunnTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.tfbr.WhiteTfUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumPrimordialTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kryxos.KryxosPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.tyris.TyrisAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.vyserix.VyserixLeaderHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.zephyrion.ZephyrionBountyHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsTEButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.WftvMonumentsHandler;
import ti4.discord.interactions.buttons.ids.ExhaustTechIds;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.AliasHandler;
import ti4.helpers.BlueReverieHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperActionCards;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.ButtonHelperCommanders;
import ti4.helpers.ButtonHelperExplore;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.CombatTempModHelper;
import ti4.helpers.ComponentActionHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.PatternHelper;
import ti4.helpers.StringHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.helpers.bluereverie.BlueReverieTechHelper;
import ti4.helpers.ignis_aurora.IgnisAuroraHelperTechs;
import ti4.helpers.thundersedge.DSHelperBreakthroughs;
import ti4.helpers.thundersedge.TeHelperActionCards;
import ti4.helpers.thundersedge.TeHelperTechs;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.GameMessageManager;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.model.TemporaryCombatModifierModel;
import ti4.model.UnitModel;
import ti4.model.metadata.TechSummariesMetadataManager;
import ti4.service.RemoveCommandCounterService;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.breakthrough.VisionariaSelectService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ColorEmojis;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.agent.AgentLifecycle;
import ti4.service.leader.agent.modules.JolNarAgent;
import ti4.service.leader.agent.modules.homebrew.MirvedaAgent;
import ti4.service.leader.agent.modules.homebrew.VeldyrAgent;
import ti4.service.leader.agent.modules.homebrew.ZealotsAgent;
import ti4.service.leader.agent.modules.homebrew.beans.NetrunnersAgent;
import ti4.service.leader.genome.ExperimentalGenome;
import ti4.service.tactical.TacticalActionService;
import ti4.service.turn.EndTurnService;
import ti4.service.turn.StartTurnService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.settings.users.UserSettingsManager;
import ti4.spring.context.SpringContext;
import ti4.spring.service.gameevent.GameEventDraft;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;
import ti4.spring.service.gameevent.GameSubEvent;
import ti4.spring.service.gameevent.TurnActionLog;

@UtilityClass
public class PlayerTechService {

    public static void addTech(GenericInteractionCreateEvent event, Game game, Player player, String techID) {
        String resolvedTechId = AliasHandler.resolveTech(techID);
        if (player.hasAbility("forbidden_knowledge")
                && !player.hasTech(resolvedTechId)
                && ArcanumPrimordialTechHandler.isPrimordialTechnology(resolvedTechId)
                && !ArcanumPrimordialTechHandler.canGainPrimordialTechnology(player, resolvedTechId)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    player.getRepresentationNoPing()
                            + " cannot gain that primordial technology until they own 4 technologies of its color.");
            return;
        }
        boolean gainedTech = !player.hasTech(techID);
        player.addTech(techID);
        if (gainedTech) CommanderUnlockCheckService.checkAllPlayersInGame(game, "netrunners");
        BlueReverieHelper.checkXinHarmony(game, player);
        if (gainedTech) {
            WhiteTfUnitHandler.offerMechRemoval(event, game, player, techID);
        }
        ButtonHelperCommanders.resolveNekroCommanderCheck(player, techID, game);
        NetrunnersAbilityHandler.resolveNeuralInstrumentsDebt(player, game, event);
        NetrunnersTechHandler.resolveDataMining(event, game, player, techID);
        String message = player.getRepresentation() + " added technology: "
                + Mapper.getTech(techID).getRepresentation(false) + ".";
        if ("iihq".equalsIgnoreCase(AliasHandler.resolveTech(techID))) {
            message += "\nAutomatically added the Custodia Vigilia planet.";
        }
        if ("cr2".equalsIgnoreCase(AliasHandler.resolveTech(techID))) {
            if (player.hasUnlockedBreakthrough("mentakbt")) {
                message += "\nAutomatically flipped _The Table's Grace_ and applied Corsair cruisers.";
            }
        }
        if ("dn2".equalsIgnoreCase(AliasHandler.resolveTech(techID))) {
            if (player.hasUnlockedBreakthrough("kortalibt")) {
                message += "\nAutomatically flipped _The Queens’ Wrath_ and applied Tribune dreadnoughts.";
            }
        }
        if ("thkairng".equalsIgnoreCase(AliasHandler.resolveTech(techID))) {
            message += "\nYour commodities are now " + player.getCommoditiesTotal();
        }
        if ("thveylorg".equalsIgnoreCase(AliasHandler.resolveTech(techID))) {
            message += "\nAdded _Inner Sanctum_ and its planet cards to your play area.";
        }
        if ("tharcanumpmy".equalsIgnoreCase(AliasHandler.resolveTech(techID))) {
            message += "\nAdded _Fabricate Station_ and its planet cards to your play area.";
        }
        CommanderUnlockCheckService.checkPlayer(
                player, "mirveda", "jolnar", "nekro", "dihmohn", "kryxos", "arcanum", "revenantvanguard");
        MessageHelper.sendMessageToEventChannel(event, message);
        if (gainedTech) {
            NetrunnersAgent.offerAfterGainingTech(event, game, player, techID);
            NetrunnersUnitHandler.offerNimdaDeploy(game, player);
        }
    }

    @ButtonHandler("removeSingularity")
    @ButtonHandler("removeValefar")
    public static void removeTech(GenericInteractionCreateEvent event, Player player, String componentID) {
        boolean exhaustNewest = false;
        if (componentID.contains("removeSingularity")) {
            componentID = componentID.split("_")[1];
            exhaustNewest = true;
        }
        if (componentID.contains("removeValefar")) {
            componentID = componentID.split("_")[1];
            exhaustNewest = true;
        }

        exhaustNewest &= player.getExhaustedTechs().contains(componentID);
        player.removeTech(componentID);

        if (Mapper.getTech(componentID) != null) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    player.getRepresentation(false, false) + " removed technology: "
                            + Mapper.getTech(componentID).getRepresentation(false) + ".");
        } else {
            MessageHelper.sendMessageToEventChannel(
                    event, player.getRepresentation(false, false) + " removed technology: " + componentID + ".");
        }

        boolean singularity = player.removeSingularityTech(componentID);
        if (event instanceof ButtonInteractionEvent bevent && singularity) {
            ButtonHelper.deleteMessage(bevent);
        }

        if (exhaustNewest) {
            String newestTech = null;
            if (singularity) {
                List<String> singularityTechs = player.getSingularityTechs();
                if (!singularityTechs.isEmpty()) {
                    newestTech = singularityTechs.getLast();
                }
            } else {
                for (String nekroTech : player.getTechs()) {
                    if ("vax".equalsIgnoreCase(nekroTech) || "vay".equalsIgnoreCase(nekroTech)) {
                        continue;
                    }
                    TechnologyModel techModel = Mapper.getTech(AliasHandler.resolveTech(nekroTech));
                    if (!techModel.getFaction().orElse("").isEmpty()) {
                        newestTech = nekroTech;
                    }
                }
            }

            if (newestTech != null) {
                player.exhaustTech(newestTech);
                TechnologyModel techModel = Mapper.getTech(AliasHandler.resolveTech(newestTech));
                String techName = techModel.getName() == null ? "the new technology" : "_" + techModel.getName() + "_";
                String message = player.getRepresentation(false, false)
                        + ", since the removed technology was exhausted, then by moving the "
                        + (singularity ? "Singularity" : "Valefar") + " token, " + techName + " will also be exhausted."
                        + "\n-# If " + techName
                        + " does not have an exhaust ability, then this will have little effect, unless you move the "
                        + (singularity ? "Singularity" : "Valefar") + " token again before it readies.";
                MessageHelper.sendMessageToEventChannel(event, message);
            }
        }
    }

    public static void purgeTech(GenericInteractionCreateEvent event, Player player, String techID) {
        player.purgeTech(techID);
        MessageHelper.sendMessageToEventChannel(
                event,
                player.getRepresentation(false, false) + " purged technology: "
                        + Mapper.getTech(techID).getRepresentation(false) + ".");
        DSHelperBreakthroughs.doLanefirBtCheck(player.getGame(), player);
    }

    public static void unpurgeTech(GenericInteractionCreateEvent event, Player player, String techID) {
        player.unpurgeTech(techID);
        MessageHelper.sendMessageToEventChannel(
                event,
                player.getRepresentation(false, false) + " un-purged technology: "
                        + Mapper.getTech(techID).getRepresentation(false) + ".");
    }

    public static void refreshTech(GenericInteractionCreateEvent event, Player player, String techID) {
        player.refreshTech(techID);
        MessageHelper.sendMessageToEventChannel(
                event,
                player.getRepresentation(false, false) + " readied technology: "
                        + Mapper.getTech(techID).getRepresentation(false) + ".");
    }

    public static void exhaustTechAndResolve(
            GenericInteractionCreateEvent event, Game game, Player player, String techWithMarker) {
        ExhaustTechIds.Parsed exhaustId = ExhaustTechIds.parse(techWithMarker);
        String tech = exhaustId.tech();
        String pos = "";
        String hyphalMigrationTarget = "";
        String wardstoneLatticeContext = "";
        if (tech.contains("dskortg")) {
            String[] splitTech = tech.split("_");
            if (splitTech.length > 1) {
                pos = splitTech[1];
            }
            tech = "dskortg";
        }
        if (tech.startsWith("aws_")) {
            pos = tech.substring("aws_".length());
            tech = "aws";
        }
        if (tech.startsWith("bebloomg_")) {
            hyphalMigrationTarget = tech.substring("bebloomg_".length());
            tech = "bebloomg";
        }
        if (tech.startsWith("aojotunnwl_")) {
            wardstoneLatticeContext = tech.substring("aojotunnwl_".length());
            tech = "aojotunnwl";
        }
        String inf = "";
        if (tech.contains("_inf") && tech.contains("absol_aida")) {
            tech = tech.replace("_inf", "");
            inf = "inf";
        }
        TechnologyModel techModel = Mapper.getTech(tech);
        if (!player.getTechs().contains(tech)) {
            boolean hasSub = false;
            for (String tech2 : player.getTechs()) {
                if (tech2.contains(tech)) {
                    hasSub = true;
                    break;
                }
            }
            if (!hasSub) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + " does not own the _" + techModel.getName() + "_ (`"
                                + techModel.getAlias() + "`) technology.");
                return;
            }
        }
        if ("tharcanumbg".equals(tech) && !ArcanumTechHandler.canUseSealOfRevelation(game)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.game.exploreReturn"), Lang.of(game), game));
            return;
        }
        if ("thobliviong".equals(tech) && !OblivionTechHandler.canUseMirroredMemories(game, player)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(Msg.of("common.playerTech.noEligibleComponentActionCard"), Lang.of(game), game));
            return;
        }
        if ("tharcanumpmb".equals(tech) && !ArcanumPrimordialTechHandler.canUsePowerWordPlaneShift(game, player)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.game.planeShift"), Lang.of(game), game));
            return;
        }
        if ("bebloomg".equals(tech)
                && !hyphalMigrationTarget.isEmpty()
                && event instanceof ButtonInteractionEvent buttonEvent
                && !canResolveHyphalMigration(game, player, hyphalMigrationTarget)) {
            deleteIfButtonEvent(buttonEvent);
            return;
        }
        if ("frmiscxyrixg".equals(tech) && !player.hasTechReady(tech)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentationNoPing() + " has already exhausted _Intergalactic Library Loans_.");
            return;
        }
        if ("dsuydag".equals(tech)
                && (!"action".equalsIgnoreCase(game.getPhaseOfGame()) || !player.hasTechReady(tech))) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    "_Messiah Protocols_ must be ready and can only be exhausted during the action phase.");
            return;
        }
        String exhaustMessage = player.getRepresentation(false, false) + " exhausted technology "
                + techModel.getRepresentation(false) + ".";
        game.setStoredValue(
                "currentActionSummary" + player.getFaction(),
                game.getStoredValue("currentActionSummary" + player.getFaction()) + " Exhausted the _"
                        + techModel.getName() + "_ technology.");
        if (game.isShowFullComponentTextEmbeds()) {
            MessageHelper.sendMessageToChannelWithEmbed(
                    player.getCorrectChannel(), exhaustMessage, techModel.getRepresentationEmbed());
        } else {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), exhaustMessage);
        }

        player.exhaustTech(tech);
        if (isComponentActionTech(game, player, techModel)) {
            TurnActionLog.recordComponent(game, "tech");
        }
        if (!GameEventDraft.stage(game, new GameSubEvent.TechExhausted(player.getFaction(), tech))) {
            GameEventService.commit(game, GameEventType.CARD_PLAY_TECH_EXHAUST, player, Map.of("cardId", tech));
        }

        NetrunnersAbilityHandler.resolveNeuralInstrumentsDebt(player, game, event);

        // Handle Ignis Aurora Techs
        if (tech.startsWith("baldrick_")) {
            IgnisAuroraHelperTechs.handleExhaustIgnisAuroraTech(event, game, player, tech);
            return;
        }

        switch (tech) {
            case "aojotunnwl" ->
                JotunnTechHandler.resolveWardstoneLattice(event, game, player, wardstoneLatticeContext);
            case "frmiscxyrixg" -> XyrixTechHandler.offerIntergalacticLibraryLoans(game, player);
            case "bedeepg" -> DeepTechHandler.resolveItLooksBack(event, game, player);
            case "bebloomg" -> {
                if (event instanceof ButtonInteractionEvent buttonEvent && !hyphalMigrationTarget.isEmpty()) {
                    BloomTechHandler.resolveHyphalMigration(buttonEvent, game, player, hyphalMigrationTarget);
                    deleteIfButtonEvent(buttonEvent);
                }
            }
            case "ththurvialig" -> {
                ThurvialiTechHandler.resolveRestructuring(game, player);
                deleteTheOneButtonIfButtonEvent(event);
            }
            case "thmorphag" -> {
                List<Button> buttons = ActionCardHelper.getDiscardActionCardButtonsWithSuffix(player, "hydromorphic");
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        player.getRepresentationUnfogged()
                                + ", discard 1 Action Card to draw 1 Action Card and 1 Hydromorphic card.",
                        buttons);
                deleteTheOneButtonIfButtonEvent(event);
            }
            case "benetrunnersmo" -> NetrunnersTechHandler.resolveMimeticOverride(event, game, player);
            case "ththurvialib" -> {
                ThurvialiTechHandler.resolveMutualism(game, player);
                deleteTheOneButtonIfButtonEvent(event);
            }
            case "aws" -> BlueReverieTechHelper.offerAtmanWeaveSuppressorsPlanets(event, game, player, pos);
            case "tharcanumbg" -> {
                ArcanumTechHandler.resolveSealOfRevelation(event, game, player);
                deleteTheOneButtonIfButtonEvent(event);
            }
            case "betaqr" -> TaFactionTechHandler.resolveQuantumRestructuring(event, game, player);
            case "bedreamneg" -> DreamFactionTechHandler.activateNonEuclideanGeometries(event, game, player);
            case "thobliviong" -> {
                OblivionTechHandler.offerACPlayFromDiscardButtons(event, player, game);
                deleteTheOneButtonIfButtonEvent(event);
            }
            case "bs" -> { // Bio-stims
                ButtonHelper.sendAllTechsNTechSkipPlanetsToReady(game, event, player, false);
                deleteTheOneButtonIfButtonEvent(event);
            }
            case "dsbelky" -> {
                ButtonHelper.sendAllAgentsAndAbilitiesToReady(event, player);
                deleteTheOneButtonIfButtonEvent(event);
            }
            case "gls" -> { // Graviton
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.getRepresentation()
                                + " exhausted _Graviton Laser System_. The auto-assign hits button for SPACE CANNON OFFENSE fire will now kill fighters last.");
                if (event instanceof ButtonInteractionEvent buttonEvent) {
                    SpringContext.getBean(CombatReplayService.class)
                            .mirrorGravitonExhausted(
                                    game, player, buttonEvent.getChannel().getName());
                }
                game.setStoredValue(player.getFaction() + "graviton", "true");
                deleteTheOneButtonIfButtonEvent(event);
            }

            case "dsbenty" -> {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation()
                                + " exhausted _Merged Replicators_ to increase the PRODUCTION value of one of their units by 2, or to match the largest PRODUCTION value on the game board.");
                deleteTheOneButtonIfButtonEvent(event);
            }
            case "dsmortr" -> {
                startGlimmersRedTech(player);
                deleteTheOneButtonIfButtonEvent(event);
            }
            case "dsceldr" -> {
                ButtonHelper.celdauriRedTech(player, game, event);
                deleteTheOneButtonIfButtonEvent(event);
            }

            case "dscymiy" -> {
                List<Tile> tiles = new ArrayList<>();
                for (Tile tile : game.getTileMap().values()) {
                    if (FoWHelper.playerHasUnitsInSystem(player, tile)
                            && !tile.isHomeSystem(game)
                            && !tile.isMecatol(game)) {
                        tiles.add(tile);
                    }
                }
                ButtonHelperFactionSpecific.resolveEdynAgendaStuffStep1(player, game, tiles);
                deleteTheOneButtonIfButtonEvent(event);
            }
            case "absol_bs" -> { // Bio-stims
                ButtonHelper.sendAllTechsNTechSkipPlanetsToReady(game, event, player, true);
                deleteTheOneButtonIfButtonEvent(event);
            }
            case "absol_x89" -> { // Absol X-89
                ButtonHelper.sendAbsolX89NukeOptions(game, event, player);
                deleteTheOneButtonIfButtonEvent(event);
            }
            case "absol_dxa" -> { // Dacxive
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(Msg.of("common.playerTech.useButtonsDrop2Infantry"), Lang.of(game), game),
                        Helper.getPlanetPlaceUnitButtons(player, game, "2gf", "placeOneNDone_skipbuild"));
                deleteTheOneButtonIfButtonEvent(event);
            }
            case "dsvadey" -> {
                deleteTheOneButtonIfButtonEvent(event);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.getFactionEmoji()
                                + " is destroying a unit that sustained damage by using _Krovoz Strike Teams_. The owner should destroy the unit with the assign hits button.");
            }
            case "absol_nm" -> { // Absol's Neural Motivator
                ButtonHelper.deleteTheOneButton(event);
                Button draw2ACButton = Buttons.gray(
                        player.factionButtonChecker() + "draw2 AC", "Draw 2 Action Cards", CardEmojis.getACEmoji(game));
                MessageHelper.sendMessageToChannelWithButton(event.getMessageChannel(), "", draw2ACButton);
                // sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "dskortg" -> {
                Tile tile = null;
                if (!pos.isEmpty()) {
                    tile = game.getTileByPosition(pos);
                } else if (!game.getActiveSystem().isEmpty()) {
                    tile = game.getTileByPosition(game.getActiveSystem());
                }
                if (tile != null) {
                    String tileRep = tile.getRepresentationForButtons(game, player);
                    String ident = player.getFactionEmoji();
                    String msg = ident + " removed command token from " + tileRep + ".";
                    MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
                    RemoveCommandCounterService.fromTile(player.getColor(), tile, game);
                }
                if (game.isTwilightDS()) {
                    player.exhaustTech("tf-dskortg");
                }
            }
            case "td", "absol_td" -> // Transit Diodes
                ButtonHelper.resolveTransitDiodesStep1(game, player);
            case "batyriy" -> // Temporal Displacement
                TyrisAbilityHandler.resolveTemporalDisplacementStep1(game, player);
            case "miltymod_hm" -> { // MiltyMod Hyper Metabolism (Gain a CC)
                Button gainCC = Buttons.green(
                        player.factionButtonChecker() + "gain_CCdeletethismessage", "Gain Command Tokens");
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getFactionEmojiOrColor() + " use button to gain 1 command token.",
                        List.of(gainCC));
            }
            case "absol_hm" -> { // MiltyMod Hyper Metabolism (Gain a CC)
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "gain_CCdeletethismessage", "Gain Command Tokens"));
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getFactionEmojiOrColor() + " use button to gain 1 command token.",
                        buttons);
            }
            case "aida", "sar", "htp", "absol_aida" -> {
                if (event instanceof ButtonInteractionEvent buttonEvent) {
                    tech = tech.replace("absol_", "");
                    ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(buttonEvent);
                    if (exhaustId.countsResources(buttonEvent.getButton().getLabel())) {
                        player.addSpentThing(tech + "_");
                    } else {
                        player.addSpentThing(tech);
                    }
                    if (inf.isEmpty()) {
                        inf = "res";
                    }
                    String exhaustedMessage = Helper.buildSpentThingsMessage(player, game, inf);
                    buttonEvent
                            .getMessage()
                            .editMessage(exhaustedMessage)
                            .queue(Consumers.nop(), BotLogger::catchRestError);
                }
            }
            case "tf-singularitypoint" -> {
                deleteTheOneButtonIfButtonEvent(event);
                List<Button> buttons = new ArrayList<>();
                Adjacency adjacency = Adjacency.of(game, player).withSelf();
                for (Tile tile : game.getTileMap().values()) {
                    boolean adjToUnits = false;
                    for (String pos2 : adjacency.into(tile.getPosition())) {
                        Tile tile2 = game.getTileByPosition(pos2);
                        if (tile2.containsPlayersUnits(player)) {
                            adjToUnits = true;
                            break;
                        }
                    }
                    if (adjToUnits) {
                        buttons.add(Buttons.green(
                                "nivynMechStep2_" + tile.getPosition(),
                                tile.getRepresentationForButtons(game, player)));
                    }
                }
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged()
                                + ", please choose the system where you wish to place the **Wound** token.",
                        buttons);
            }
            case "pi", "absol_pi", "tf-predictivecommand" -> { // Predictive Intelligence
                deleteTheOneButtonIfButtonEvent(event);
                Button deleteButton =
                        Buttons.red("FFCC_" + player.getFaction() + "_deleteButtons", "Delete These Buttons");
                String message = player.getRepresentation(false, true) + " use buttons to redistribute";
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(), message, List.of(Buttons.REDISTRIBUTE_CCs, deleteButton));
            }
            case "dsvadeb" -> ButtonHelperFactionSpecific.resolveVadenTgForSpeed(player, event);
            case "bazephy" -> ZephyrionBountyHandler.offerBountyButtons(game, player);
            case "tf-mercenarycaptains" -> TeHelperActionCards.beginPirates(game, player, "resolveNokarBt", 0, false);
            case "tf-radiantsigils" ->
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation()
                                + " unfortunately at this time I am too lazy to offer an elegant solution to this tech. Use ./add_token token:sigil tile_name: to add the sigil, and /remove_token if you're moving it from somewhere.");
            case "tf-oracularalgorithms" -> {
                List<Button> buttons = new ArrayList<>();
                for (int loc = 1; loc <= game.getPublicObjectives1Peekable().size(); loc++) {
                    String id = player.factionButtonChecker() + "foretellPeak_1_" + loc + "_oracular";
                    String label = "Stage 1, Position " + loc;
                    buttons.add(Buttons.green(id, label, CardEmojis.Public1alt));
                }
                for (int loc = 1; loc <= game.getPublicObjectives2Peekable().size(); loc++) {
                    String id = player.factionButtonChecker() + "foretellPeak_2_" + loc + "_oracular";
                    String label = "Stage 2, Position " + loc;
                    buttons.add(Buttons.blue(id, label, CardEmojis.Public2alt));
                }
                buttons.add(Buttons.DONE_DELETE_BUTTONS.withLabel("Done Peeking"));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentationNoPing() + " use buttons to resolve.",
                        buttons);
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(),
                        "## A rules note: the speaker can choose which objective to reveal during status phase. Normally this doesnt matter, but if certain objectives have been peeked at, the speaker can purposely choose to reveal or not reveal those particular objectives (provided there are other valid options to choose from).");
            }
            case "mi" -> { // Mageon
                deleteIfButtonEvent(event);
                List<Button> buttons = getMageonImplantsButtons(game, player);
                String message = player.getRepresentationUnfogged()
                        + ", please choose who you wish to target with _Mageon Implants_.";
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "baarvag" -> { // Mageon
                deleteIfButtonEvent(event);
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.DRAW_1_ACTION_CARD_DELETE);
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        player.getRepresentationUnfogged() + ", use buttons to discard.",
                        ActionCardHelper.getDiscardActionCardButtons(player, false));
                String message = player.getRepresentationUnfogged()
                        + ", after discarding an action card, use this button to draw an action card.";
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "dslaneb", "tf-dslaneb" -> {
                deleteIfButtonEvent(event);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.playerTech.purgingRelicFragmentOrSpending"),
                                        Lang.of(game),
                                        game));
                ButtonHelperAgents.moveShipToAdjacentSystemStep1(game, player, null);
            }
            case "executiveorder", "executiveorder_br" -> TeHelperTechs.postExecutiveOrderButtons(event, game, player);
            case "nekroc4r", "nanomachines", "tf-nanomachines" -> {
                List<Button> buttons = ButtonHelperFactionSpecific.getc4RedTechButtons(player);
                String message = player.getRepresentation() + ", please choose one of the options for this technology:";
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "dsuydag" -> {
                UydaiTechHandler.resolveMessiahProtocols(event, game, player);
            }
            case "dsuydab" -> {
                game.setDominusOrb(true);
                ButtonHelper.deleteMessage(event);
                String message = "Please choose a system to move from.";
                List<Button> systemButtons = TacticalActionService.getTilesToMoveFrom(player, game, event);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, systemButtons);
            }
            case "dsaxisy" -> {
                deleteIfButtonEvent(event);
                List<Button> buttons = Helper.getPlanetPlaceUnitButtons(player, game, "sd", "placeOneNDone_skipbuild");
                String message = player.getRepresentationUnfogged()
                        + ", please choose the planet you wish to place or move a space dock to.";
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "dskolly" -> {
                deleteIfButtonEvent(event);
                if (event instanceof ButtonInteractionEvent bevent) {
                    ButtonHelperActionCards.resolveSeizeArtifactStep1(player, game, bevent, "yes");
                }
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "dsolrar", "tf-dsolrar" -> {
                ButtonHelper.deleteTheOneButton(event);
                String message = player.getRepresentationUnfogged()
                        + " is using false flag operations to exhaust a planet and ready a planet.";
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
                message = player.getRepresentationUnfogged() + ", please choose the planet you wish to ready.";
                List<Button> buttons = new ArrayList<>();
                for (String planet : player.getExhaustedPlanets()) {
                    if (game.getTileFromPlanet(planet) == player.getHomeSystemTile()
                            || "mrte".equalsIgnoreCase(planet)) {
                        continue;
                    }
                    buttons.add(Buttons.gray(
                            "khraskHeroStep4Ready_" + player.getFaction() + "_" + planet,
                            Helper.getPlanetRepresentation(planet, game)));
                }
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
                buttons = new ArrayList<>();
                for (String planet : player.getReadiedPlanets()) {
                    buttons.add(Buttons.gray(
                            "reparationsStep3_" + player.getFaction() + "_" + planet,
                            Helper.getPlanetRepresentation(planet, game)));
                }
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged() + ", please choose the planet you wish to exhaust.",
                        buttons);
            }
            case "dskolug" -> {
                deleteIfButtonEvent(event);
                String message = player.getRepresentationUnfogged() + " stalled using _Applied Biothermics_.";
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "vtx", "absol_vtx" -> { // Vortex
                deleteIfButtonEvent(event);
                List<Button> buttons = ButtonHelperFactionSpecific.getUnitButtonsForVortex(player, game);
                String message = player.getRepresentationUnfogged() + ", please choose which unit you wish to capture.";
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "wg" -> { // Wormhole Generator
                deleteIfButtonEvent(event);
                List<Button> buttons = new ArrayList<>(ButtonHelperFactionSpecific.getCreussIFFTypeOptions());
                String message =
                        player.getRepresentationUnfogged() + ", please choose the type of wormhole you wish to drop.";
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "absol_wg" -> { // Absol's Wormhole Generator
                deleteIfButtonEvent(event);
                List<Button> buttons = new ArrayList<>(ButtonHelperFactionSpecific.getCreussIFFTypeOptions());
                String message =
                        player.getRepresentationUnfogged() + ", please choose the type of wormhole you wish to drop.";
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "pm" -> { // Production Biomes
                deleteIfButtonEvent(event);
                ButtonHelperFactionSpecific.resolveProductionBiomesStep1(player, game, event);
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "lgf" -> { // Lazax Gate Folding
                if (CollectionUtils.containsAny(player.getPlanetsAllianceMode(), game.mecatols())) {
                    deleteIfButtonEvent(event);
                    AddUnitService.addUnits(event, game.getMecatolTile(), game, player.getColor(), "inf mr");
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            player.getFactionEmoji() + " added 1 infantry to Mecatol Rex using Lazax Gate Folding");
                    sendNextActionButtonsIfButtonEvent(event, game, player);
                } else {
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(), player.getRepresentation() + " You do not control Mecatol Rex");
                    player.refreshTech("lgf");
                }
            }
            case "planesplitter-obs" -> TeHelperTechs.initializePlanesplitterStep1(game, player);
            case "det", "absol_det" -> {
                deleteIfButtonEvent(event);
                ButtonHelper.starChartStep1(game, player, "unknown");
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "x89", "x89c4" -> {
                deleteIfButtonEvent(event);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getRepresentationUnfogged() + ", please choose the planet you wish to annihilate.",
                        ButtonHelper.getButtonsForConventions(player, game));
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "sr", "absol_sar" -> { // Sling Relay or Absol Self Assembley Routines
                deleteIfButtonEvent(event);
                String msg = "Please choose the system in which you wish to produce a ship.";
                List<Button> buttons = getSlingRelayButtons(game, player);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "dsdihmy" -> { // Impressment Programs
                List<Button> buttons = ButtonHelper.getButtonsToExploreReadiedPlanets(player, game);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean().render(Msg.of("common.game.explorePlanet"), Lang.of(game), game),
                        buttons);
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "betaro" -> // Resource Optimization
                TaFactionTechHandler.resolveResOp(event, game, player);
            case "tharcanumpmg" -> { // Power Word: Miracle
                ArcanumPrimordialTechHandler.resolvePowerWordMiracle(event, game, player);
                deleteTheOneButtonIfButtonEvent(event);
            }
            case "tharcanumpmb" -> { // Power Word: Plane Shift
                ArcanumPrimordialTechHandler.resolvePowerWordPlaneShift(event, game, player);
                deleteTheOneButtonIfButtonEvent(event);
            }
            case "gd_br" -> {
                BlueReverieTechHelper.exhaustGravityDrive(game, player);
                deleteTheOneButtonIfButtonEvent(event);
            }
            case "is_br" -> {
                BlueReverieTechHelper.offerInheritanceSystemsBr(event, game, player);
                deleteTheOneButtonIfButtonEvent(event);
            }
            case "bevalhavng" -> {
                List<Button> pdsPlanets = new ArrayList<>();
                for (Tile tile : game.getTileMap().values()) {
                    for (Planet planet : tile.getPlanetUnitHolders()) {
                        if (planet.getUnitCount(UnitType.Pds, player) > 0) {
                            pdsPlanets.add(Buttons.green(
                                    player.factionButtonChecker() + "refresh_" + planet.getName(),
                                    "Ready " + Helper.getPlanetRepresentation(planet.getName(), game)));
                        }
                    }
                }
                pdsPlanets.add(
                        Buttons.red("deleteButtons_spitItOut", Msg.of("common.game.readyDone.button"), Lang.of(game)));

                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentation()
                                + ", please select which planet containing your PDS that you would like to ready using _Völundr Protocol_.",
                        pdsPlanets);
                ComponentActionHelper.serveNextComponentActionButtons(event, game, player);
            }
            case "bedeepy" -> {
                DeepTechHandler.startAbyssalGenesis(event, game, player);
            }
            case "aobrynfolkhb" -> {
                game.setStoredValue("hearthcallMoveBonus", player.getFaction());
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentationNoPing()
                                + " is applying +1 to the MOVE value of each of their ships during this tactical action.");
                ButtonHelper.deleteMessage(event);
            }
            case "aobrynfolkrg" -> {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.getRepresentation()
                                + " is ignoring PLANETARY SHIELD until the end of this tactical action due to exhausting _Roar of the Gjallarhorn_.");
                ButtonHelper.deleteTheOneButton(event);
            }
            default ->
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), "> This technology is not automated. Please resolve manually.");
        }
    }

    public static List<Button> getSlingRelayButtons(Game game, Player player) {
        Set<Tile> tiles = new HashSet<>(
                ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Spacedock, UnitType.PlenaryOrbital));
        if (player.hasUnit("ghoti_flagship")) {
            tiles.addAll(ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, Units.UnitType.Flagship));
        }

        List<Button> buttons = new ArrayList<>();
        List<String> pos2 = new ArrayList<>();
        for (Tile tile : tiles) {
            if (!pos2.contains(tile.getPosition())) {
                String buttonID = "produceOneUnitInTile_" + tile.getPosition() + "_sling";
                Button tileButton = Buttons.green(buttonID, tile.getRepresentationForButtons(game, player));
                buttons.add(tileButton);
                pos2.add(tile.getPosition());
            }
        }
        return buttons;
    }

    public static List<Button> getMageonImplantsButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player || p2.getAcCount() == 0) continue;

            String id = player.factionButtonChecker() + "getACFrom_" + p2.getFaction();
            String label = p2.getFactionModel().getShortName();
            String emoji = p2.getFactionEmoji();

            if (game.isFowMode()) {
                label = p2.getColor();
                emoji = ColorEmojis.getColorEmoji(p2.getColor()).toString();
            }

            buttons.add(Buttons.gray(id, label, emoji));
        }
        return buttons;
    }

    private static boolean isComponentActionTech(Game game, Player player, TechnologyModel techModel) {
        return "action".equalsIgnoreCase(game.getPhaseOfGame())
                && player.isActivePlayer()
                && techModel.getText().contains("ACTION");
    }

    public static void checkAndApplyCombatMods(GenericInteractionCreateEvent event, Player player, String techID) {
        TemporaryCombatModifierModel possibleCombatMod =
                CombatTempModHelper.getPossibleTempModifier(Constants.TECH, techID, player.getNumberOfTurns());
        if (possibleCombatMod != null) {
            player.addNewTempCombatMod(possibleCombatMod);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(Msg.of("common.game.nextRoll"), Lang.of(player.getGame()), player.getGame()));
        }
    }

    private static void deleteIfButtonEvent(GenericInteractionCreateEvent event) {
        if (event instanceof ButtonInteractionEvent) {
            ((ComponentInteraction) event).getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    private static boolean canResolveHyphalMigration(Game game, Player player, String hyphalMigrationTarget) {
        String[] payload = hyphalMigrationTarget.split("\\|", 3);
        Player committer = payload.length == 3 ? game.getPlayerFromColorOrFaction(payload[0]) : null;
        Tile destination = payload.length == 3 ? game.getTileByPosition(payload[1]) : null;
        String planetName = payload.length == 3 ? payload[2] : null;
        return BloomTechHandler.canResolveHyphalMigration(game, player, committer, destination, planetName);
    }

    private static void sendNextActionButtonsIfButtonEvent(
            GenericInteractionCreateEvent event, Game game, Player player) {
        if (event instanceof ButtonInteractionEvent) {
            ComponentActionHelper.serveNextComponentActionButtons(event, game, player);
        }
    }

    public static void deleteTheOneButtonIfButtonEvent(GenericInteractionCreateEvent event) {
        if (event instanceof ButtonInteractionEvent) {
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        }
    }

    public static void getTech(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String ident = player.getRepresentationNoPing();
        boolean isResearch = !buttonID.contains("__comp");
        boolean isStrat = !buttonID.contains("__comp");
        boolean paymentRequired = !buttonID.contains("__noPay");
        boolean shareKnowledge = false;
        boolean dwsBreakthrough = false;

        List<String> buttonIDComponents = Arrays.asList(PatternHelper.DOUBLE_UNDERSCORE_PATTERN.split(buttonID));
        buttonID = buttonIDComponents.getFirst();
        String paymentType = buttonIDComponents.size() > 1 ? buttonIDComponents.get(1) : "res";

        if (buttonIDComponents.contains("comp")) {
            isResearch = false;
            isStrat = false;
        }
        if (buttonIDComponents.contains("shareKnowledge")) {
            paymentRequired = false;
            shareKnowledge = true;
            isResearch = false;
            isStrat = false;
        }
        if (buttonIDComponents.contains("dwsbt")) {
            paymentRequired = true;
            paymentType = "tgsonly";
            isResearch = true;
            isStrat = false;
            dwsBreakthrough = true;
        }

        String techID = StringUtils.substringAfter(buttonID, "getTech_");
        techID = AliasHandler.resolveTech(techID);
        if (!Mapper.isValidTech(techID)) {
            BotLogger.warning(
                    new LogOrigin(event), "`ButtonHelper.getTech` Invalid TechID in 'getTech_' Button: " + techID);
            return;
        }
        TechnologyModel techM = Mapper.getTech(techID);
        if (isResearch
                && "arcanum".equalsIgnoreCase(techM.getFaction().orElse(""))
                && !ListTechService.isTechResearchable(techM, player)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + " does not meet the prerequisites for "
                            + techM.getNameRepresentation()
                            + ".");
            return;
        }
        StringBuilder message = new StringBuilder(ident)
                .append(" acquired the technology ")
                .append(techM.getRepresentation(false))
                .append(".");

        if (techM.getRequirements().isPresent() && techM.getRequirements().get().length() > 1) {
            CommanderUnlockCheckService.checkPlayer(player, "zealots");
        }
        player.addTech(techID);
        CommanderUnlockCheckService.checkAllPlayersInGame(game, "netrunners");
        BlueReverieHelper.checkXinHarmony(game, player);
        NetrunnersAbilityHandler.resolveNeuralInstrumentsDebt(player, game, event);
        NetrunnersTechHandler.resolveDataMining(event, game, player, techID);
        NetrunnersAgent.offerAfterGainingTech(event, game, player, techID);
        NetrunnersUnitHandler.offerNimdaDeploy(game, player);
        if (isResearch) {
            MonumentsTEButtonHandler.offerEpiphanyResearchButtons(game, player, techM);
            WftvMonumentsHandler.offerGnawedSchematics(game, player, techM);
            VyserixLeaderHandler.resolveCommanderOnResearch(game, player, techM);
            MigoAbilityHandler.offerCerebralArchive(game, player, techM);
        }
        if (player.hasTech("dxa_br") && !player.hasTechReady("dxa_br")) {
            player.refreshTech("dxa_br");
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + " gained a technology, and so has readied _Daxcive Animators_.");
        }
        String researchSource = shareKnowledge
                ? "SHARE_KNOWLEDGE"
                : dwsBreakthrough ? "BREAKTHROUGH" : !isResearch ? "COMPONENT" : "RESEARCH";
        GameEventService.commit(
                game,
                GameEventType.TECH_RESEARCHED,
                player,
                Map.of(
                        "techId",
                        techID,
                        "paymentType",
                        paymentType,
                        "paymentRequired",
                        paymentRequired,
                        "source",
                        researchSource));
        if (buttonIDComponents.contains("scrollOfAscension")) {
            ArcanumPromissoryHandler.offerScrollOwnerTechGain(game, player, techID);
        }
        if (techM.isUnitUpgrade()) {
            if (isResearch) {
                if (player.hasRelic("beans_buried_supercomputer")) {
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCorrectChannel(),
                            player.getRepresentation()
                                    + ", you may purge _Buried Supercomputer_ to ignore 1 prerequisite for "
                                    + techM.getNameRepresentation() + ".",
                            List.of(
                                    Buttons.gray(
                                            player.factionButtonChecker() + "beansUseSupercomputer",
                                            "Use Buried Supercomputer"),
                                    Buttons.DECLINE_DELETE_BUTTONS));
                }
                TheodisiMonumentsHandler.offerWarzoneLaboratory(game, player, techM);
                UnitModel upgradedUnit = Mapper.getUnitModelByTechUpgrade(techID);
                if (player.hasPlayablePromissoryInHand("thpnkryxos")
                        && !player.ownsPromissoryNote("thpnkryxos")
                        && upgradedUnit != null
                        && !upgradedUnit.getIsStructure()) {
                    KryxosPromissoryHandler.getEvolutionaryEdictButton(player, techM);
                }
            }
            if (player.hasUnexhaustedLeader("mirvedaagent") && player.getStrategicCC() > 0) {
                List<Button> buttons = new ArrayList<>();
                buttons.add(MirvedaAgent.button(player));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        player.getRepresentationUnfogged()
                                + " you may use "
                                + (player.hasUnexhaustedLeader("yssarilagent") ? "Clever Clever " : "")
                                + "Logic Machina, the Mirveda"
                                + (player.hasUnexhaustedLeader("yssarilagent") ? "/Yssaril" : "")
                                + " agent, by spending 1 command token from your strategy pool"
                                + " to research a technology of the same color as a prerequisite of the unit upgrade you just got.",
                        buttons);
            }
            if (player.hasAbility("obsessive_designs")
                    && paymentRequired
                    && "action".equalsIgnoreCase(game.getPhaseOfGame())) {
                String msg = player.getRepresentation()
                        + " due to your **Obsessive Designs** ability, you may use the PRODUCTION ability of a space dock in your home system"
                        + " to build units of the type you just upgraded, reducing the total cost by 2.";
                String generalMsg = player.getFactionEmojiOrColor()
                        + " has an opportunity to use their **Obsessive Designs** ability to build " + techM.getName()
                        + " at home";
                List<Button> buttons;
                Tile tile = game.getTile(AliasHandler.resolveTile(player.getFaction()));
                if (player.hasAbility("mobile_command")
                        && !CheckUnitContainmentService.getTilesContainingPlayersUnits(
                                        game, player, Units.UnitType.Flagship)
                                .isEmpty()) {
                    tile = CheckUnitContainmentService.getTilesContainingPlayersUnits(
                                    game, player, Units.UnitType.Flagship)
                            .getFirst();
                }
                if (tile == null) {
                    tile = player.getHomeSystemTile();
                }
                if (tile == null) {
                    MessageHelper.sendMessageToChannel(
                            player.getCardsInfoThread(),
                            Texts.getBean()
                                    .render(Msg.of("common.playerTech.couldNotFindHomeSystem"), Lang.of(game), game));
                    return;
                }
                buttons = Helper.getPlaceUnitButtons(event, player, game, tile, "obsessivedesigns", "place");
                int val = Helper.getProductionValue(player, game, tile, true);
                String message2 = msg + ButtonHelper.getListOfStuffAvailableToSpend(player, game, tile) + "\n"
                        + "You have " + val + " PRODUCTION value in this system.";
                if (val > 0 && game.playerHasLeaderUnlockedOrAlliance(player, "cabalcommander")) {
                    message2 = message2
                            + ". You also have the That Which Molds Flesh, the Vuil'raith commander,"
                            + " which allows you to produce 2 fighters/infantry that don't count towards the PRODUCTION limit";
                }
                if (val > 0 && IsPlayerElectedService.isPlayerElected(game, player, "prophecy")) {
                    message2 +=
                            ". And reminder that you have _Prophecy of Ixth_ and should produce 2 fighters if you wish to keep it. Its removal is not automated.";
                }
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), generalMsg);
                MessageHelper.sendSpendSummaryToChannel(player.getCorrectChannel(), message2 + ".");
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        Texts.getBean().render(Msg.of("common.game.produce"), Lang.of(game), game),
                        buttons);
            }
        }

        if (player.hasUnexhaustedLeader("zealotsagent")) {
            ZealotsAgent.button(game, player)
                    .ifPresent(button -> MessageHelper.sendMessageToChannelWithButtons(
                            player.getCardsInfoThread(),
                            player.getRepresentationUnfogged()
                                    + " you may use " + AgentLifecycle.agentNameForHolder(game, player, "zealotsagent")
                                    + ", to produce 1 ship at home or in a system where you have a technology specialty planet.",
                            List.of(button)));
        }

        if (shareKnowledge) {
            game.setStoredValue("ShareKnowledge_" + player.getFaction(), techID);
            message.append(" - This tech will be automatically removed at the end of the next status phase");
        }
        if (isResearch) {
            if (techM.getFirstType() == TechnologyType.UNITUPGRADE) {
                CommanderUnlockCheckService.checkPlayer(player, "dihmohn");
            }
            ButtonHelperFactionSpecific.resolveResearchAgreementCheck(player, techID, game);
        }
        ButtonHelperCommanders.resolveNekroCommanderCheck(player, techID, game);
        if ("iihq".equalsIgnoreCase(techID)) {
            message.append("\n Automatically added the Custodia Vigilia planet");
        }
        if ("cm".equalsIgnoreCase(techID)
                && game.getActivePlayer() != null
                && game.getActivePlayerID().equalsIgnoreCase(player.getUserID())
                && !player.getSCs().contains(7)) {
            if (!game.isFowMode()) {
                GameMessageManager.remove(game.getName(), GameMessageType.TURN)
                        .ifPresent(messageId -> game.getMainGameChannel()
                                .deleteMessageById(messageId)
                                .queue(Consumers.nop(), BotLogger::catchRestError));
            }
            String text = player.getRepresentationUnfogged() + ", it is now your turn (your "
                    + StringHelper.ordinal(player.getInRoundTurnCount()) + " turn of round " + game.getRound() + ").";
            Player nextPlayer = EndTurnService.findNextUnpassedPlayer(game, player);
            if (nextPlayer != null && !game.isFowMode()) {
                if (nextPlayer == player) {
                    text +=
                            "\n-# All other players are passed; you will take consecutive turns until you pass, ending the Action Phase.";
                } else {
                    String ping =
                            UserSettingsManager.get(nextPlayer.getUserID()).isPingOnNextTurn()
                                    ? nextPlayer.getRepresentationUnfogged()
                                    : nextPlayer.getRepresentationNoPing();
                    int numUnpassed = -2;
                    boolean anyPassed = false;
                    for (Player p2 : game.getRealPlayers()) {
                        numUnpassed += p2.isPassed() || p2.isEliminated() ? 0 : 1;
                        anyPassed |= p2.isPassed() || p2.isEliminated();
                    }
                    text += "\n-# " + ping + " will start their turn once you've ended yours. ";
                    if (!anyPassed) {
                        text += "All players are yet to pass.";
                    } else if (numUnpassed == 0) {
                        text += "No other players are unpassed.";
                    } else {
                        text += numUnpassed + " other player" + (numUnpassed == 1 ? " is" : "s are")
                                + " still unpassed.";
                    }
                }
            }
            String buttonText = "Use buttons to do your turn. ";
            if ("pbd1000".equalsIgnoreCase(game.getName()) || "pbd100two".equalsIgnoreCase(game.getName())) {
                buttonText += "Your strategy card initiative number is "
                        + player.getSCs().toArray()[0] + ".";
            }
            List<Button> buttons = StartTurnService.getStartOfTurnButtons(player, game, true, event);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), text);
            MessageHelper.sendTurnButtonsToChannel(player.getCorrectChannel(), buttonText, buttons);
        }
        CommanderUnlockCheckService.checkPlayer(player, "jolnar", "nekro", "mirveda", "kryxos", "arcanum");

        if (game.isTwilightsFallMode()
                && game.getRound() == 1
                && player.getSCs().isEmpty()
                && player.getPlanets().size() < 4) {
            // dont send a message for inaugural splice picks
        } else {
            if (!isStrat || game.isComponentAction() || !"action".equalsIgnoreCase(game.getPhaseOfGame())) {
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message.toString());
            } else {
                ButtonHelper.sendMessageToRightStratThread(player, game, message.toString(), "technology");
                TechSummariesMetadataManager.addTech(game, player, techID, false);
            }
        }
        if (paymentRequired) {
            payForTech(game, player, event, techID, paymentType, isResearch);
        } else {
            if (player.hasLeader("zealotshero")
                    && player.getLeader("zealotshero").get().isActive()) {
                if (game.getStoredValue("zealotsHeroTechs").isEmpty()) {
                    game.setStoredValue("zealotsHeroTechs", techID);
                } else {
                    game.setStoredValue("zealotsHeroTechs", game.getStoredValue("zealotsHeroTechs") + "-" + techID);
                }
            }
            if (game.isTwilightsFallMode()
                    && !"wavelength".equalsIgnoreCase(techID)
                    && !"antimatter".equalsIgnoreCase(techID)
                    && (player.hasTech("tf-singularityx")
                            || player.hasTech("tf-singularityy")
                            || player.hasTech("tf-singularityz"))) {
                String prev = game.getStoredValue(player.getFaction() + "singularityTechs");
                if (!prev.isEmpty()) {
                    prev += "_";
                }
                game.setStoredValue(player.getFaction() + "singularityTechs", prev + techID);
                if (player.getSingularityTechs().size() > player.getSingularities()) {
                    String msg = player.getRepresentation()
                            + " you have more copied abilities than you have Singularities. Please remove a copied ability with these buttons.";
                    List<Button> buttons = new ArrayList<>();
                    for (String tech : player.getSingularityTechs()) {
                        buttons.add(Buttons.gray(
                                "removeSingularity_" + tech,
                                Mapper.getTech(tech).getName()));
                    }
                    MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg, buttons);
                }
            }
        }
        if (dwsBreakthrough) {
            VisionariaSelectService.resolveTechResearch(game, player, techID);
        }
        if (player.hasUnit("augers_mech") && ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "mech") < 4) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getFactionEmoji()
                            + " has the opportunity to DEPLOY an Iledrith (Ilyxum mech) on a legendary planet or planet with a technology specialty.");
            String message2 = player.getRepresentationUnfogged()
                    + ", please use buttons to drop 1 mech on a legendary planet or planet with a technology specialty.";
            List<Button> buttons2 =
                    new ArrayList<>(Helper.getPlanetPlaceUnitButtons(player, game, "mech", "placeOneNDone_skipbuild"));
            MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), message2, buttons2);
        }

        ButtonHelper.deleteMessage(event);
    }

    private static void payForTech(
            Game game, Player player, ButtonInteractionEvent event, String tech, String payWith, boolean isResearch) {
        String trueIdentity = player.getRepresentationUnfogged();
        String message2 = trueIdentity + ", please choose the planets you wish to exhaust. ";
        String payType = payWith != null ? payWith : "res";
        if (!"res".equals(payType) && !"inf".equals(payType) && !"tgsonly".equals(payType)) {
            payType = "res";
        }
        List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, payType + "tech");
        TechnologyModel techM = Mapper.getTechs().get(AliasHandler.resolveTech(tech));
        if (isResearch && !techM.isUnitUpgrade() && player.hasRelic("beans_research_grant") && "res".equals(payType)) {
            buttons.add(
                    Buttons.gray(player.factionButtonChecker() + "beansResearchGrant_" + tech, "Use Research Grant"));
        }
        List<Button> dwsCommanders = game.getPlayers().values().stream()
                .filter(p1 -> p1 != player)
                .filter(p1 -> game.playerHasLeaderUnlockedOrAlliance(p1, "deepwroughtcommander"))
                .map(p1 -> Buttons.gray(
                        "useDwsDiscount_" + p1.getFaction(),
                        "Use Aello Discount, Generating Money For "
                                + (!game.isFowMode() || FoWHelper.canSeeStatsOfPlayer(game, p1, player)
                                        ? p1.getFaction()
                                        : "Somebody"),
                        p1.getFactionEmoji()))
                .toList();
        if (techM.isUnitUpgrade() && player.hasTechReady("aida")) {
            Button aiDEVButton = Buttons.red(ExhaustTechIds.plain("aida"), "Exhaust AI Development Algorithm");
            buttons.add(aiDEVButton);
        }
        if (techM.isUnitUpgrade() && player.hasTechReady("absol_aida")) {
            String inf = "";
            if ("inf".equalsIgnoreCase(payType)) {
                inf = "_inf";
            }
            Button aiDEVButton =
                    Buttons.red(ExhaustTechIds.plain("absol_aida" + inf), "Exhaust AI Development Algorithm");
            buttons.add(aiDEVButton);
        }
        if (NetrunnersPromissoryHandler.canUseSharedNetworkAccess(player, techM)) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "useSharedNetworkAccess_" + tech, "Use Shared Network Access"));
        }
        buttons.addAll(ArcanumUnitHandler.getRuneboundPrerequisiteSkipButtons(game, player, tech, payType));
        if ("res".equals(payType)) {
            buttons.addAll(dwsCommanders);
        }
        if (!techM.isUnitUpgrade() && player.hasAbility("iconoclasm")) {
            int culturalFragments = ButtonHelperExplore.getNormalFragmentCount(player, Constants.CULTURAL);
            int industrialFragments = ButtonHelperExplore.getNormalFragmentCount(player, Constants.INDUSTRIAL);
            int hazardousFragments = ButtonHelperExplore.getNormalFragmentCount(player, Constants.HAZARDOUS);
            int frontierFragments = ButtonHelperExplore.getNormalFragmentCount(player, Constants.FRONTIER);
            for (int x = 1; x < culturalFragments + 1; x++) {
                Button transact = Buttons.blue(
                        "purge_Frags_CRF_" + x, "Purge Cultural Fragments (" + x + ")", ExploreEmojis.CFrag);
                buttons.add(transact);
            }

            for (int x = 1; (x < industrialFragments + 1 && x < 4); x++) {
                Button transact = Buttons.green(
                        "purge_Frags_IRF_" + x, "Purge Industrial Fragments (" + x + ")", ExploreEmojis.IFrag);
                buttons.add(transact);
            }

            for (int x = 1; (x < hazardousFragments + 1 && x < 4); x++) {
                Button transact = Buttons.red(
                        "purge_Frags_HRF_" + x, "Purge Hazardous Fragments (" + x + ")", ExploreEmojis.HFrag);
                buttons.add(transact);
            }

            for (int x = 1; x < frontierFragments + 1; x++) {
                Button transact = Buttons.gray(
                        "purge_Frags_URF_" + x, "Purge Frontier Fragments (" + x + ")", ExploreEmojis.UFrag);
                buttons.add(transact);
            }
            buttons.addAll(ButtonHelperExplore.getSupermassiveFragmentPurgeButtons(player, ""));
            buttons.addAll(TheodisiMonumentsHandler.getAsterithPurgeButtons(game, player, buttons));
        }
        if (player.hasTechReady("is")) {
            Button inheritanceSystemsButton =
                    Buttons.gray("exhaustTech_is", Msg.of("common.game.inheritance.button"), Lang.of(game));
            buttons.add(inheritanceSystemsButton);
        }
        if (player.hasTechReady("is_br")) {
            Button inheritanceSystemsButton = Buttons.gray(
                    "exhaustTech_is_br", Msg.of("common.game.inheritance.button"), Lang.of(game), FactionEmojis.L1Z1X);
            buttons.add(inheritanceSystemsButton);
        }
        if (player.hasRelicReady("prophetstears")) {
            buttons.add(Buttons.red("prophetsTears_AC", Msg.of("common.game.prophet.button"), Lang.of(game)));
            buttons.add(Buttons.red(
                    "prophetsTears_TechSkip",
                    Msg.of("common.playerTech.exhaustProphetSTearsTechnology.button"),
                    Lang.of(game)));
        }
        if (player.hasUnexhaustedLeader("jolnaragent")) {
            buttons.add(JolNarAgent.button(player));
        }
        if (player.hasUnexhaustedLeader("experimentalagent")) {
            buttons.add(ExperimentalGenome.button(player));
        }
        if (player.hasUnexhaustedLeader("veldyragent")) {
            buttons.add(VeldyrAgent.button(player));
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "yincommander")) {
            buttons.add(Buttons.gray(
                    "yinCommanderStep1_", Msg.of("common.game.yinCommander.button"), Lang.of(game), FactionEmojis.Yin));
        }
        buttons.add(DoneButtonKind.EXHAUSTING.red("technology"));
        if (!player.hasAbility("propagation")) {
            MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message2, buttons);
        }
        if (ButtonHelper.isLawInPlay(game, "revolution")) {
            MessageHelper.sendMessageToChannelWithButton(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + ", due to the _Anti-Intellectual Revolution_ law, you now have to destroy a non-fighter ship (if you __researched__ the technology you just acquired).",
                    Buttons.gray("getModifyTiles", Msg.of("common.game.modify.button"), Lang.of(game)));
        }
    }

    private static void startGlimmersRedTech(Player player) {
        Set<Units.UnitType> allowedUnits = Set.of(
                Units.UnitType.Fighter,
                Units.UnitType.Destroyer,
                Units.UnitType.Cruiser,
                Units.UnitType.Carrier,
                Units.UnitType.Dreadnought,
                Units.UnitType.Flagship,
                Units.UnitType.Warsun);

        List<Button> buttons = new ArrayList<>();
        for (Units.UnitType unit : allowedUnits) {
            String unitName = unit.plainName();
            buttons.add(Buttons.green("endGlimmersRedTech_" + unitName, unitName, unit.getUnitTypeEmoji()));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", please choose the unit that was destroyed, and that you will be placing via _Fractal Plating_.",
                buttons);
    }
}
