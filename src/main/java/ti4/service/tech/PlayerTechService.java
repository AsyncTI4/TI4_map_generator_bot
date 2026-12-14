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
import ti4.i18n.SupportedLanguage;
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
                    Texts.getBean()
                            .render(
                                    Msg.of("common.techAction.primordial")
                                            .with("player", player.getRepresentationNoPing()),
                                    Lang.of(game),
                                    game));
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
        String message = Texts.getBean()
                .render(
                        Msg.of("common.techAction.added")
                                .with("player", player.getRepresentation())
                                .with("technology", Mapper.getTech(techID).getRepresentation(false, Lang.of(game))),
                        Lang.of(game),
                        game);
        if ("iihq".equalsIgnoreCase(AliasHandler.resolveTech(techID))) {
            message += Texts.getBean().render(Msg.of("common.techAction.custodia"), Lang.of(game), game);
        }
        if ("cr2".equalsIgnoreCase(AliasHandler.resolveTech(techID))) {
            if (player.hasUnlockedBreakthrough("mentakbt")) {
                message += Texts.getBean().render(Msg.of("common.techAction.corsair"), Lang.of(game), game);
            }
        }
        if ("dn2".equalsIgnoreCase(AliasHandler.resolveTech(techID))) {
            if (player.hasUnlockedBreakthrough("kortalibt")) {
                message += Texts.getBean().render(Msg.of("common.techAction.tribune"), Lang.of(game), game);
            }
        }
        if ("thkairng".equalsIgnoreCase(AliasHandler.resolveTech(techID))) {
            message += Texts.getBean()
                    .render(
                            Msg.of("common.techAction.commodities").with("count", player.getCommoditiesTotal()),
                            Lang.of(game),
                            game);
        }
        if ("thveylorg".equalsIgnoreCase(AliasHandler.resolveTech(techID))) {
            message += Texts.getBean().render(Msg.of("common.techAction.sanctum"), Lang.of(game), game);
        }
        if ("tharcanumpmy".equalsIgnoreCase(AliasHandler.resolveTech(techID))) {
            message += Texts.getBean().render(Msg.of("common.techAction.station"), Lang.of(game), game);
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
                    Texts.getBean()
                            .render(
                                    Msg.of("common.techAction.removed")
                                            .with("player", player.getRepresentation(false, false))
                                            .with(
                                                    "technology",
                                                    Mapper.getTech(componentID)
                                                            .getRepresentation(false, Lang.of(player.getGame()))),
                                    Lang.of(player.getGame()),
                                    player.getGame()));
        } else {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.techAction.removed")
                                            .with("player", player.getRepresentation(false, false))
                                            .with("technology", componentID),
                                    Lang.of(player.getGame()),
                                    player.getGame()));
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
                String techName = techModel.getName() == null
                        ? Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.newTech"),
                                        Lang.of(player.getGame()),
                                        player.getGame())
                        : "_" + techModel.localizedName(Lang.of(player)) + "_";
                String message = Texts.getBean()
                        .render(
                                Msg.of("common.techAction.move")
                                        .with("player", player.getRepresentation(false, false))
                                        .with("token", (singularity ? "Singularity" : "Valefar"))
                                        .with("technology", techName)
                                        .with("techName", techName)
                                        .with("movedToken", (singularity ? "Singularity" : "Valefar")),
                                Lang.of(player.getGame()),
                                player.getGame());
                MessageHelper.sendMessageToEventChannel(event, message);
            }
        }
    }

    public static void purgeTech(GenericInteractionCreateEvent event, Player player, String techID) {
        player.purgeTech(techID);
        MessageHelper.sendMessageToEventChannel(
                event,
                Texts.getBean()
                        .render(
                                Msg.of("common.techAction.purged")
                                        .with("player", player.getRepresentation(false, false))
                                        .with(
                                                "technology",
                                                Mapper.getTech(techID)
                                                        .getRepresentation(false, Lang.of(player.getGame()))),
                                Lang.of(player.getGame()),
                                player.getGame()));
        DSHelperBreakthroughs.doLanefirBtCheck(player.getGame(), player);
    }

    public static void unpurgeTech(GenericInteractionCreateEvent event, Player player, String techID) {
        player.unpurgeTech(techID);
        MessageHelper.sendMessageToEventChannel(
                event,
                Texts.getBean()
                        .render(
                                Msg.of("common.techAction.restored")
                                        .with("player", player.getRepresentation(false, false))
                                        .with(
                                                "technology",
                                                Mapper.getTech(techID)
                                                        .getRepresentation(false, Lang.of(player.getGame()))),
                                Lang.of(player.getGame()),
                                player.getGame()));
    }

    public static void refreshTech(GenericInteractionCreateEvent event, Player player, String techID) {
        player.refreshTech(techID);
        MessageHelper.sendMessageToEventChannel(
                event,
                Texts.getBean()
                        .render(
                                Msg.of("common.techAction.readied")
                                        .with("player", player.getRepresentation(false, false))
                                        .with(
                                                "technology",
                                                Mapper.getTech(techID)
                                                        .getRepresentation(false, Lang.of(player.getGame()))),
                                Lang.of(player.getGame()),
                                player.getGame()));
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
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.missing")
                                                .with("player", player.getRepresentation())
                                                .with("technology", techModel.localizedName(Lang.of(game)))
                                                .with("alias", techModel.getAlias()),
                                        Lang.of(game),
                                        game));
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
                    Texts.getBean()
                            .render(
                                    Msg.of("common.techAction.loans").with("player", player.getRepresentationNoPing()),
                                    Lang.of(game),
                                    game));
            return;
        }
        if ("dsuydag".equals(tech)
                && (!"action".equalsIgnoreCase(game.getPhaseOfGame()) || !player.hasTechReady(tech))) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.techAction.messiah"), Lang.of(game), game));
            return;
        }
        String exhaustMessage = Texts.getBean()
                .render(
                        Msg.of("common.techAction.exhausted")
                                .with("player", player.getRepresentation(false, false))
                                .with("technology", techModel.getRepresentation(false, Lang.of(game))),
                        Lang.of(game),
                        game);
        game.setStoredValue(
                "currentActionSummary" + player.getFaction(),
                game.getStoredValue("currentActionSummary" + player.getFaction()) + " "
                        + Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.summary")
                                                .with("name", techModel.localizedName(Lang.of(game))),
                                        Lang.of(game),
                                        game));
        if (game.isShowFullComponentTextEmbeds()) {
            MessageHelper.sendMessageToChannelWithEmbed(
                    player.getCorrectChannel(),
                    exhaustMessage,
                    techModel.getRepresentationEmbed(false, false, Lang.of(game)));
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
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.discard")
                                                .with("player", player.getRepresentationUnfogged()),
                                        Lang.of(game),
                                        game),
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
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.graviton").with("player", player.getRepresentation()),
                                        Lang.of(game),
                                        game));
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
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.replicators")
                                                .with("player", player.getRepresentation()),
                                        Lang.of(game),
                                        game));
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
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.strike").with("player", player.getFactionEmoji()),
                                        Lang.of(game),
                                        game));
            }
            case "absol_nm" -> { // Absol's Neural Motivator
                ButtonHelper.deleteTheOneButton(event);
                Button draw2ACButton = Buttons.gray(
                        player.factionButtonChecker() + "draw2 AC",
                        Texts.getBean().render(Msg.of("common.techAction.drawCards"), Lang.of(game), game),
                        CardEmojis.getACEmoji(game));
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
                    String msg = Texts.getBean()
                            .render(
                                    Msg.of("common.techAction.token")
                                            .with("player", ident)
                                            .with("system", tileRep),
                                    Lang.of(game),
                                    game);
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
                        player.factionButtonChecker() + "gain_CCdeletethismessage",
                        Texts.getBean().render(Msg.of("common.techAction.gainTokens"), Lang.of(game), game));
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.gain")
                                                .with("player", player.getFactionEmojiOrColor()),
                                        Lang.of(game),
                                        game),
                        List.of(gainCC));
            }
            case "absol_hm" -> { // MiltyMod Hyper Metabolism (Gain a CC)
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "gain_CCdeletethismessage",
                        Texts.getBean().render(Msg.of("common.techAction.gainTokens"), Lang.of(game), game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.gain")
                                                .with("player", player.getFactionEmojiOrColor()),
                                        Lang.of(game),
                                        game),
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
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.wound")
                                                .with("player", player.getRepresentationUnfogged()),
                                        Lang.of(game),
                                        game),
                        buttons);
            }
            case "pi", "absol_pi", "tf-predictivecommand" -> { // Predictive Intelligence
                deleteTheOneButtonIfButtonEvent(event);
                Button deleteButton = Buttons.red(
                        "FFCC_" + player.getFaction() + "_deleteButtons",
                        Msg.of("common.deleteTheseButtons.button"),
                        Lang.of(game));
                String message = Texts.getBean()
                        .render(
                                Msg.of("common.techAction.redistribute")
                                        .with("player", player.getRepresentation(false, true)),
                                Lang.of(game),
                                game);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(), message, List.of(Buttons.REDISTRIBUTE_CCs, deleteButton));
            }
            case "dsvadeb" -> ButtonHelperFactionSpecific.resolveVadenTgForSpeed(player, event);
            case "bazephy" -> ZephyrionBountyHandler.offerBountyButtons(game, player);
            case "tf-mercenarycaptains" -> TeHelperActionCards.beginPirates(game, player, "resolveNokarBt", 0, false);
            case "tf-radiantsigils" ->
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.sigil").with("player", player.getRepresentation()),
                                        Lang.of(game),
                                        game));
            case "tf-oracularalgorithms" -> {
                List<Button> buttons = new ArrayList<>();
                for (int loc = 1; loc <= game.getPublicObjectives1Peekable().size(); loc++) {
                    String id = player.factionButtonChecker() + "foretellPeak_1_" + loc + "_oracular";
                    String label = Texts.getBean()
                            .render(
                                    Msg.of("common.techAction.position")
                                            .with("stage", 1)
                                            .with("position", loc),
                                    Lang.of(game),
                                    game);
                    buttons.add(Buttons.green(id, label, CardEmojis.Public1alt));
                }
                for (int loc = 1; loc <= game.getPublicObjectives2Peekable().size(); loc++) {
                    String id = player.factionButtonChecker() + "foretellPeak_2_" + loc + "_oracular";
                    String label = Texts.getBean()
                            .render(
                                    Msg.of("common.techAction.position")
                                            .with("stage", 2)
                                            .with("position", loc),
                                    Lang.of(game),
                                    game);
                    buttons.add(Buttons.blue(id, label, CardEmojis.Public2alt));
                }
                buttons.add(Buttons.DONE_DELETE_BUTTONS.withLabel(
                        Texts.getBean().render(Msg.of("common.techAction.done"), Lang.of(game), game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.resolve")
                                                .with("player", player.getRepresentationNoPing()),
                                        Lang.of(game),
                                        game),
                        buttons);
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(),
                        Texts.getBean().render(Msg.of("common.techAction.speaker"), Lang.of(game), game));
            }
            case "mi" -> { // Mageon
                deleteIfButtonEvent(event);
                List<Button> buttons = getMageonImplantsButtons(game, player);
                String message = Texts.getBean()
                        .render(
                                Msg.of("common.techAction.mageon").with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "baarvag" -> { // Mageon
                deleteIfButtonEvent(event);
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.DRAW_1_ACTION_CARD_DELETE);
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.drop")
                                                .with("player", player.getRepresentationUnfogged()),
                                        Lang.of(game),
                                        game),
                        ActionCardHelper.getDiscardActionCardButtons(player, false));
                String message = Texts.getBean()
                        .render(
                                Msg.of("common.techAction.draw").with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game);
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
                String message = Texts.getBean()
                        .render(
                                Msg.of("common.techAction.option").with("player", player.getRepresentation()),
                                Lang.of(game),
                                game);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "dsuydag" -> {
                UydaiTechHandler.resolveMessiahProtocols(event, game, player);
            }
            case "dsuydab" -> {
                game.setDominusOrb(true);
                ButtonHelper.deleteMessage(event);
                String message = Texts.getBean().render(Msg.of("common.techAction.origin"), Lang.of(game), game);
                List<Button> systemButtons = TacticalActionService.getTilesToMoveFrom(player, game, event);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, systemButtons);
            }
            case "dsaxisy" -> {
                deleteIfButtonEvent(event);
                List<Button> buttons = Helper.getPlanetPlaceUnitButtons(player, game, "sd", "placeOneNDone_skipbuild");
                String message = Texts.getBean()
                        .render(
                                Msg.of("common.techAction.dock").with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game);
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
                String message = Texts.getBean()
                        .render(
                                Msg.of("common.techAction.falseFlag")
                                        .with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game);
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
                message = Texts.getBean()
                        .render(
                                Msg.of("common.techAction.readyPlanet")
                                        .with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game);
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
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.exhaustPlanet")
                                                .with("player", player.getRepresentationUnfogged()),
                                        Lang.of(game),
                                        game),
                        buttons);
            }
            case "dskolug" -> {
                deleteIfButtonEvent(event);
                String message = Texts.getBean()
                        .render(
                                Msg.of("common.techAction.stall").with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game);
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "vtx", "absol_vtx" -> { // Vortex
                deleteIfButtonEvent(event);
                List<Button> buttons = ButtonHelperFactionSpecific.getUnitButtonsForVortex(player, game);
                String message = Texts.getBean()
                        .render(
                                Msg.of("common.techAction.capture").with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "wg" -> { // Wormhole Generator
                deleteIfButtonEvent(event);
                List<Button> buttons = new ArrayList<>(ButtonHelperFactionSpecific.getCreussIFFTypeOptions(game));
                String message = Texts.getBean()
                        .render(
                                Msg.of("common.techAction.wormhole").with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "absol_wg" -> { // Absol's Wormhole Generator
                deleteIfButtonEvent(event);
                List<Button> buttons = new ArrayList<>(ButtonHelperFactionSpecific.getCreussIFFTypeOptions(game));
                String message = Texts.getBean()
                        .render(
                                Msg.of("common.techAction.wormhole").with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game);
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
                            Texts.getBean()
                                    .render(
                                            Msg.of("common.techAction.lazax").with("player", player.getFactionEmoji()),
                                            Lang.of(game),
                                            game));
                    sendNextActionButtonsIfButtonEvent(event, game, player);
                } else {
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("common.techAction.mecatol")
                                                    .with("player", player.getRepresentation()),
                                            Lang.of(game),
                                            game));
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
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.annihilate")
                                                .with("player", player.getRepresentationUnfogged()),
                                        Lang.of(game),
                                        game),
                        ButtonHelper.getButtonsForConventions(player, game));
                sendNextActionButtonsIfButtonEvent(event, game, player);
            }
            case "sr", "absol_sar" -> { // Sling Relay or Absol Self Assembley Routines
                deleteIfButtonEvent(event);
                String msg = Texts.getBean().render(Msg.of("common.techAction.produce"), Lang.of(game), game);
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
                                    Texts.getBean()
                                            .render(
                                                    Msg.of("common.techAction.ready")
                                                            .with(
                                                                    "planet",
                                                                    Helper.getPlanetRepresentation(
                                                                            planet.getName(), game)),
                                                    Lang.of(game),
                                                    game)));
                        }
                    }
                }
                pdsPlanets.add(
                        Buttons.red("deleteButtons_spitItOut", Msg.of("common.game.readyDone.button"), Lang.of(game)));

                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.volundr").with("player", player.getRepresentation()),
                                        Lang.of(game),
                                        game),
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
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.speed")
                                                .with("player", player.getRepresentationNoPing()),
                                        Lang.of(game),
                                        game));
                ButtonHelper.deleteMessage(event);
            }
            case "aobrynfolkrg" -> {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.shield").with("player", player.getRepresentation()),
                                        Lang.of(game),
                                        game));
                ButtonHelper.deleteTheOneButton(event);
            }
            default ->
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean().render(Msg.of("common.techAction.manual"), Lang.of(game), game));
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
                    Texts.getBean()
                            .render(
                                    Msg.of("common.techAction.requirements")
                                            .with("player", player.getRepresentation())
                                            .with("technology", techM.getNameRepresentation(Lang.of(game))),
                                    Lang.of(game),
                                    game));
            return;
        }
        StringBuilder message = new StringBuilder(Texts.getBean()
                .render(
                        Msg.of("common.techAction.acquired")
                                .with("player", ident)
                                .with("technology", techM.getRepresentation(false, Lang.of(game))),
                        Lang.of(game),
                        game));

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
                    Texts.getBean()
                            .render(
                                    Msg.of("common.techAction.daxcive").with("player", player.getRepresentation()),
                                    Lang.of(game),
                                    game));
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
                            Texts.getBean()
                                    .render(
                                            Msg.of("common.techAction.computer")
                                                    .with("player", player.getRepresentation())
                                                    .with("technology", techM.getNameRepresentation(Lang.of(game))),
                                            Lang.of(game),
                                            game),
                            List.of(
                                    Buttons.gray(
                                            player.factionButtonChecker() + "beansUseSupercomputer",
                                            Texts.getBean()
                                                    .render(
                                                            Msg.of("common.techAction.supercomputer"),
                                                            Lang.of(game),
                                                            game)),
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
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.agent")
                                                .with("player", player.getRepresentationUnfogged())
                                                .with(
                                                        "prefix",
                                                        (player.hasUnexhaustedLeader("yssarilagent")
                                                                ? "Clever Clever "
                                                                : ""))
                                                .with(
                                                        "faction",
                                                        (player.hasUnexhaustedLeader("yssarilagent")
                                                                ? "/Yssaril"
                                                                : "")),
                                        Lang.of(game),
                                        game),
                        buttons);
            }
            if (player.hasAbility("obsessive_designs")
                    && paymentRequired
                    && "action".equalsIgnoreCase(game.getPhaseOfGame())) {
                String msg = Texts.getBean()
                        .render(
                                Msg.of("common.techAction.designs").with("player", player.getRepresentation()),
                                Lang.of(game),
                                game);
                String generalMsg = Texts.getBean()
                        .render(
                                Msg.of("common.techAction.general")
                                        .with("player", player.getFactionEmojiOrColor())
                                        .with("unit", techM.localizedName(Lang.of(game))),
                                Lang.of(game),
                                game);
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
                String message2 = Texts.getBean()
                        .render(
                                Msg.of("common.techAction.production")
                                        .with("message", msg)
                                        .with(
                                                "spending",
                                                ButtonHelper.getListOfStuffAvailableToSpend(player, game, tile))
                                        .with("production", val),
                                Lang.of(game),
                                game);
                if (val > 0 && game.playerHasLeaderUnlockedOrAlliance(player, "cabalcommander")) {
                    message2 = Texts.getBean()
                            .render(
                                    Msg.of("common.techAction.commander").with("message", message2),
                                    Lang.of(game),
                                    game);
                }
                if (val > 0 && IsPlayerElectedService.isPlayerElected(game, player, "prophecy")) {
                    message2 += " " + Texts.getBean().render(Msg.of("common.techAction.prophecy"), Lang.of(game), game);
                }
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), generalMsg);
                MessageHelper.sendSpendSummaryToChannel(player.getCorrectChannel(), message2);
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
                            Texts.getBean()
                                    .render(
                                            Msg.of("common.techAction.ship")
                                                    .with("player", player.getRepresentationUnfogged())
                                                    .with(
                                                            "agent",
                                                            AgentLifecycle.agentNameForHolder(
                                                                    game, player, "zealotsagent")),
                                            Lang.of(game),
                                            game),
                            List.of(button)));
        }

        if (shareKnowledge) {
            game.setStoredValue("ShareKnowledge_" + player.getFaction(), techID);
            message.append(Texts.getBean().render(Msg.of("common.techAction.expires"), Lang.of(game), game));
        }
        if (isResearch) {
            if (techM.getFirstType() == TechnologyType.UNITUPGRADE) {
                CommanderUnlockCheckService.checkPlayer(player, "dihmohn");
            }
            ButtonHelperFactionSpecific.resolveResearchAgreementCheck(player, techID, game);
        }
        ButtonHelperCommanders.resolveNekroCommanderCheck(player, techID, game);
        if ("iihq".equalsIgnoreCase(techID)) {
            message.append(Texts.getBean().render(Msg.of("common.techAction.addedPlanet"), Lang.of(game), game));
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
            String text = Texts.getBean()
                    .render(
                            Msg.of("common.techAction.turn")
                                    .with("player", player.getRepresentationUnfogged())
                                    .with(
                                            "turn",
                                            Lang.of(game) == SupportedLanguage.RU
                                                    ? String.valueOf(player.getInRoundTurnCount())
                                                    : StringHelper.ordinal(player.getInRoundTurnCount()))
                                    .with("round", game.getRound()),
                            Lang.of(game),
                            game);
            Player nextPlayer = EndTurnService.findNextUnpassedPlayer(game, player);
            if (nextPlayer != null && !game.isFowMode()) {
                if (nextPlayer == player) {
                    text += Texts.getBean().render(Msg.of("common.techAction.passed"), Lang.of(game), game);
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
                    text += Texts.getBean()
                                    .render(Msg.of("common.techAction.next").with("player", ping), Lang.of(game), game)
                            + " ";
                    if (!anyPassed) {
                        text += Texts.getBean().render(Msg.of("common.techAction.noPass"), Lang.of(game), game);
                    } else if (numUnpassed == 0) {
                        text += Texts.getBean().render(Msg.of("common.techAction.noMore"), Lang.of(game), game);
                    } else {
                        text += Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.remaining").with("count", numUnpassed),
                                        Lang.of(game),
                                        game);
                    }
                }
            }
            String buttonText = Texts.getBean().render(Msg.of("common.techAction.turnButtons"), Lang.of(game), game);
            if ("pbd1000".equalsIgnoreCase(game.getName()) || "pbd100two".equalsIgnoreCase(game.getName())) {
                buttonText += " "
                        + Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.initiative")
                                                .with("number", player.getSCs().toArray()[0]),
                                        Lang.of(game),
                                        game);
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
                    String msg = Texts.getBean()
                            .render(
                                    Msg.of("common.techAction.copies").with("player", player.getRepresentation()),
                                    Lang.of(game),
                                    game);
                    List<Button> buttons = new ArrayList<>();
                    for (String tech : player.getSingularityTechs()) {
                        buttons.add(Buttons.gray(
                                "removeSingularity_" + tech,
                                Mapper.getTech(tech).localizedName(Lang.of(game))));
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
                    Texts.getBean()
                            .render(
                                    Msg.of("common.techAction.deploy").with("player", player.getFactionEmoji()),
                                    Lang.of(game),
                                    game));
            String message2 = Texts.getBean()
                    .render(
                            Msg.of("common.techAction.mech").with("player", player.getRepresentationUnfogged()),
                            Lang.of(game),
                            game);
            List<Button> buttons2 =
                    new ArrayList<>(Helper.getPlanetPlaceUnitButtons(player, game, "mech", "placeOneNDone_skipbuild"));
            MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), message2, buttons2);
        }

        ButtonHelper.deleteMessage(event);
    }

    private static void payForTech(
            Game game, Player player, ButtonInteractionEvent event, String tech, String payWith, boolean isResearch) {
        String trueIdentity = player.getRepresentationUnfogged();
        String message2 = Texts.getBean()
                .render(Msg.of("common.techAction.planets").with("player", trueIdentity), Lang.of(game), game);
        String payType = payWith != null ? payWith : "res";
        if (!"res".equals(payType) && !"inf".equals(payType) && !"tgsonly".equals(payType)) {
            payType = "res";
        }
        List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, payType + "tech");
        TechnologyModel techM = Mapper.getTechs().get(AliasHandler.resolveTech(tech));
        if (isResearch && !techM.isUnitUpgrade() && player.hasRelic("beans_research_grant") && "res".equals(payType)) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "beansResearchGrant_" + tech,
                    Texts.getBean().render(Msg.of("common.techAction.grant"), Lang.of(game), game)));
        }
        List<Button> dwsCommanders = game.getPlayers().values().stream()
                .filter(p1 -> p1 != player)
                .filter(p1 -> game.playerHasLeaderUnlockedOrAlliance(p1, "deepwroughtcommander"))
                .map(p1 -> Buttons.gray(
                        "useDwsDiscount_" + p1.getFaction(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.discount")
                                                .with(
                                                        "player",
                                                        !game.isFowMode()
                                                                        || FoWHelper.canSeeStatsOfPlayer(
                                                                                game, p1, player)
                                                                ? p1.getFaction()
                                                                : Texts.getBean()
                                                                        .render(
                                                                                Msg.of("common.techAction.someone"),
                                                                                Lang.of(game),
                                                                                game)),
                                        Lang.of(game),
                                        game),
                        p1.getFactionEmoji()))
                .toList();
        if (techM.isUnitUpgrade() && player.hasTechReady("aida")) {
            Button aiDEVButton = Buttons.red(
                    ExhaustTechIds.plain("aida"),
                    Texts.getBean().render(Msg.of("common.techAction.ai"), Lang.of(game), game));
            buttons.add(aiDEVButton);
        }
        if (techM.isUnitUpgrade() && player.hasTechReady("absol_aida")) {
            String inf = "";
            if ("inf".equalsIgnoreCase(payType)) {
                inf = "_inf";
            }
            Button aiDEVButton = Buttons.red(
                    ExhaustTechIds.plain("absol_aida" + inf),
                    Texts.getBean().render(Msg.of("common.techAction.ai"), Lang.of(game), game));
            buttons.add(aiDEVButton);
        }
        if (NetrunnersPromissoryHandler.canUseSharedNetworkAccess(player, techM)) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "useSharedNetworkAccess_" + tech,
                    Texts.getBean().render(Msg.of("common.techAction.network"), Lang.of(game), game)));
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
                        "purge_Frags_CRF_" + x,
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.purgeCultural")
                                                .with("count", x),
                                        Lang.of(game),
                                        game),
                        ExploreEmojis.CFrag);
                buttons.add(transact);
            }

            for (int x = 1; (x < industrialFragments + 1 && x < 4); x++) {
                Button transact = Buttons.green(
                        "purge_Frags_IRF_" + x,
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.purgeIndustrial")
                                                .with("count", x),
                                        Lang.of(game),
                                        game),
                        ExploreEmojis.IFrag);
                buttons.add(transact);
            }

            for (int x = 1; (x < hazardousFragments + 1 && x < 4); x++) {
                Button transact = Buttons.red(
                        "purge_Frags_HRF_" + x,
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.purgeHazardous")
                                                .with("count", x),
                                        Lang.of(game),
                                        game),
                        ExploreEmojis.HFrag);
                buttons.add(transact);
            }

            for (int x = 1; x < frontierFragments + 1; x++) {
                Button transact = Buttons.gray(
                        "purge_Frags_URF_" + x,
                        Texts.getBean()
                                .render(
                                        Msg.of("common.techAction.purgeFrontier")
                                                .with("count", x),
                                        Lang.of(game),
                                        game),
                        ExploreEmojis.UFrag);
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
                    Texts.getBean()
                            .render(
                                    Msg.of("common.techAction.law").with("player", player.getRepresentation()),
                                    Lang.of(game),
                                    game),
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
                Texts.getBean()
                        .render(
                                Msg.of("common.techAction.fractal").with("player", player.getRepresentation()),
                                Lang.of(player.getGame()),
                                player.getGame()),
                buttons);
    }
}
