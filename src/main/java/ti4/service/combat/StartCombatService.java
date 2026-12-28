package ti4.service.combat;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.attribute.IThreadContainer;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.requests.restaction.ThreadChannelAction;
import net.dv8tion.jda.api.utils.FileUpload;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;
import ti4.ResourceHelper;
import ti4.contest.replay.core.CombatContestSettings;
import ti4.contest.replay.service.CombatReplayService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.WarGamesBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.MassHypnosisLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.PrecisionTargetingLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.RaisedMoraleLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.explore.theodisi.LostLegciesExploreHandler;
import ti4.discord.interactions.buttons.handlers.faction.base.yin.YinImpulseCoreButtonHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.cymiae.CymiaeUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.freesystems.FreeSystemsTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.ghemina.GheminaLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.ghemina.GheminaTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.kjalengard.KjalengardUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.tnelis.TnelisTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.vaylerian.VaylerianPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.vaylerian.VaylerianUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.veldyr.VeldyrTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.BeansRelicHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ashen.AshenAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomStrainHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir.ChoirLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir.ChoirTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir.ChoirUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.crystellum.CrystellumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.crystellum.CrystellumUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.dream.DreamAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.dream.DreamBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.iron.IronPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.iron.IronSalvageRelicHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.iron.IronUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau.NatauAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.netrunners.NetrunnersTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.valhavn.ValhavnLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.SarcosaPnHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.SarcosaUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.ToldarTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.UydaiFlagshipHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinCommanderHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.brynfolk.BrynfolkAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.brynfolk.BrynfolkUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.jotunn.JotunnAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.jotunn.JotunnLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirRootCardHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.valdyrjur.ValdyrjurAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.tfbr.WhiteTfUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaUnitsHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumPrimordialTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.morpha.MorphaBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ponthous.PonthousBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ponthous.PonthousPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ponthous.PonthousTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ponthous.PonthousUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardLeaderHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.arvaxi.ArvaxiLeaderHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.arvaxi.ArvaxiTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.kalora.KaloraAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.kalora.KaloraLeaderHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa.OnyxxaBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa.OnyxxaUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.xan.XanAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.zephyrion.ZephyrionAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.zephyrion.ZephyrionBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.relics.bluereverie.BlueReverieArtifactRelicHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.BeansMonumentHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsBRButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsDSButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsPoKButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsTEButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TwilightsFallMonumentsButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.ButtonHelperModifyUnits;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.helpers.bluereverie.BlueReverieTechHelper;
import ti4.helpers.thirtyk.ThirtyKActionCardHooks;
import ti4.helpers.thirtyk.ThirtyKSecretHooks;
import ti4.helpers.thundersedge.TeHelperUnits;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.image.tile.SystemContextImage;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.service.breakthrough.CymiaeBreakthroughService;
import ti4.service.breakthrough.DihmohnBreakthroughService;
import ti4.service.breakthrough.GheminaBreakthroughService;
import ti4.service.breakthrough.KyroBreakthroughService;
import ti4.service.breakthrough.MortheusBreakthroughService;
import ti4.service.breakthrough.TnelisBreakthroughService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.TechEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.fow.GMService;
import ti4.service.game.MonumentsService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.agent.modules.ExhaustOnlyAgents;
import ti4.service.leader.agent.modules.YinAgent;
import ti4.service.leader.agent.modules.homebrew.GheminaAgent;
import ti4.service.leader.agent.modules.homebrew.KjalengardAgent;
import ti4.service.leader.agent.modules.homebrew.KortaliAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.PonthousAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.ThronesAgent;
import ti4.service.leader.genome.homebrew.tknova.AristocraticGenome;
import ti4.service.leader.genome.homebrew.tknova.HumanGenome;
import ti4.service.leader.genome.homebrew.tknova.SplittingGenome;
import ti4.service.objectives.CustomObjective;
import ti4.service.planet.JotunheimLegendaryService;
import ti4.service.tech.BastionTechService;
import ti4.service.turn.StartTurnService;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.service.unit.GalvanizeService;
import ti4.service.unit.HallowedService;
import ti4.spring.context.SpringContext;
import ti4.spring.service.gameevent.GameEventDraft;
import ti4.spring.service.gameevent.GameSubEvent;

@UtilityClass
public class StartCombatService {

    private static final String COMBAT_ROUND_TRACKER = "combatRoundTracker";

    public record CurrentCombat(String tilePosition, String unitHolderName, int round, List<String> factions) {}

    public static CurrentCombat getCurrentCombat(Game game) {
        String factionsInCombat = game.getStoredValue("factionsInCombat");
        if (factionsInCombat.isBlank()) {
            return null;
        }
        List<String> factions = Arrays.stream(factionsInCombat.split("_"))
                .filter(f -> !f.isBlank())
                .toList();

        for (var entry : game.getStoredValueMap().entrySet()) {
            if (!entry.getKey().startsWith(COMBAT_ROUND_TRACKER)) continue;
            String suffix = entry.getKey().substring(COMBAT_ROUND_TRACKER.length());
            for (String faction : factions) {
                if (!suffix.startsWith(faction)) continue;
                String location = suffix.substring(faction.length());
                // Longest matching tile position wins so "30" doesn't shadow "305".
                String tilePosition = game.getTileMap().keySet().stream()
                        .filter(location::startsWith)
                        .max(Comparator.comparingInt(String::length))
                        .orElse(null);
                if (tilePosition == null) continue;
                String unitHolder = location.substring(tilePosition.length());
                int round = NumberUtils.toInt(entry.getValue(), 1);
                return new CurrentCombat(tilePosition, unitHolder.isBlank() ? null : unitHolder, round, factions);
            }
        }
        // Combat flagged but no tracker key yet (combat just declared).
        return new CurrentCombat(null, null, 1, factions);
    }

    public static void combatCheck(Game game, GenericInteractionCreateEvent event, Tile tile) {
        if (game.isErwansGambitMode() && !game.getStoredValue("safeHarborUsed").isEmpty()) {
            return;
        }
        spaceCombatCheck(game, tile, event);
        tile.getUnitHolders().values().stream()
                .filter(unitHolder -> !Constants.SPACE.equals(unitHolder.getName()))
                .forEach(unitHolder -> groundCombatCheck(game, unitHolder, tile, event));
    }

    private static void spaceCombatCheck(Game game, Tile tile, GenericInteractionCreateEvent event) {
        if (MonumentsTEButtonHandler.allowsPelagionSpaceCoexistence(game, tile)
                || MonumentsBRButtonHandler.preventsCharnelFaneSpaceCombat(game, tile)) {
            return;
        }
        List<Player> playersWithShipsInSystem = ButtonHelper.getPlayersWithShipsInTheSystem(game, tile);
        if (playersWithShipsInSystem.size() <= 1) {
            return;
        }
        Player player = playersWithShipsInSystem.contains(game.getActivePlayer())
                ? game.getActivePlayer()
                : playersWithShipsInSystem.getFirst();
        List<Player> enemies = playersWithShipsInSystem.stream()
                .filter(p -> player != p && !player.isPlayerMemberOfAlliance(p))
                .toList();
        enemies.stream()
                .filter(enemy -> FoWHelper.playerHasActualShipsInSystem(enemy, tile))
                .findFirst()
                .or(() -> enemies.stream().findFirst())
                .ifPresent(enemyPlayer -> startSpaceCombat(game, player, enemyPlayer, tile, event));
    }

    public static boolean onlyStructuresLeft(Player defender, UnitHolder unitHolder) {
        String color = defender.getColor();
        boolean pdsFights = unitHolder.getUnitCount(Units.UnitType.Pds, color) > 0
                && defender.hasAnyUnit("titans_pds", "titans_pds2", "jotunn_pds", "jotunn_pds2");
        boolean groundForces = unitHolder.getUnitCount(Units.UnitType.Mech, color) > 0
                || unitHolder.getUnitCount(Units.UnitType.Infantry, color) > 0;
        boolean structures = unitHolder.getUnitCount(Units.UnitType.Pds, color) > 0
                || unitHolder.getUnitCount(Units.UnitType.Spacedock, color) > 0
                || unitHolder.getUnitCount(Units.UnitType.Monument, color) > 0;
        return !pdsFights && !groundForces && structures;
    }

    public static boolean groundCombatCheck(
            Game game, UnitHolder unitHolder, Tile tile, GenericInteractionCreateEvent event) {
        List<Player> playersWithUnitsOnPlanet = ButtonHelper.getPlayersWithUnitsOnAPlanet(game, unitHolder);
        if (playersWithUnitsOnPlanet.size() <= 1) {
            return false;
        }
        if (game.getActivePlayer() != null
                && !playersWithUnitsOnPlanet.contains(game.getActivePlayer())
                && event instanceof ButtonInteractionEvent) {
            return false;
        }
        Player player = playersWithUnitsOnPlanet.contains(game.getActivePlayer())
                ? game.getActivePlayer()
                : playersWithUnitsOnPlanet.getFirst();
        Optional<Player> enemyPlayer = playersWithUnitsOnPlanet.stream()
                .filter(p -> player != p && !player.isPlayerMemberOfAlliance(p))
                .findFirst();
        if (enemyPlayer.isPresent()) {
            if (TwilightsFallMonumentsButtonHandler.preventsCoexistence(game, tile)) {
                startGroundCombat(player, enemyPlayer.get(), game, event, unitHolder, tile);
                return true;
            }
            String planetName = Helper.getPlanetRepresentation(unitHolder.getName(), game);
            SupportedLanguage lang = Lang.of(player);
            String msg = representation("combat.start.coexistOrFight", player)
                    .with("planet", Arg.raw(planetName))
                    .build(lang);
            List<Button> buttons = new ArrayList<>();
            buttons.add(
                    Buttons.red("startCombatOn_" + unitHolder.getName(), Msg.of("common.engageCombat.button"), lang));
            buttons.add(Buttons.green("deleteButtons", Msg.of("combat.start.coexisting.button"), lang));
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg, buttons);
            return true;
        }
        return false;
    }

    private static void startSpaceCombat(
            Game game, Player player, Player player2, Tile tile, GenericInteractionCreateEvent event) {
        startSpaceCombat(game, player, player2, tile, event, null);
    }

    public static void startSpaceCombat(
            Game game,
            Player player,
            Player player2,
            Tile tile,
            GenericInteractionCreateEvent event,
            String specialCombatTitle) {
        VaylerianUnitHandler.clearCombat(game, tile.getPosition());
        GheminaBreakthroughService.clearSelection(game, player);
        GheminaBreakthroughService.clearSelection(game, player2);
        if ("-war-games".equals(specialCombatTitle)) {
            WarGamesBrActionCardHandler.beginCombat(game, player, tile);
        } else {
            WarGamesBrActionCardHandler.clear(game);
        }
        ScrapyardLeaderHandler.clearCommanderModifiers(game);
        IronSalvageRelicHandler.clearCombatState(game);
        IronUnitHandler.clearDominionState(game);
        XinCommanderHandler.beginCombat(game, tile, Constants.SPACE);
        if (CombatContestSettings.isEnabledStatic()) {
            SpringContext.getBean(CombatReplayService.class).onSpaceCombatStarted(game, player, player2, tile);
        }
        String threadName = combatThreadName(game, player, player2, tile, specialCombatTitle);
        if (!game.isFowMode()) {
            findOrCreateCombatThread(
                    game, game.getActionsChannel(), player, player2, threadName, tile, event, "space", "space", true);
            game.setStoredValue(
                    "currentActionSummary" + player.getFaction(),
                    Msg.of("combat.startCombat.hadASpaceCombatInAgainst")
                            .with("faction", game.getStoredValue("currentActionSummary" + player.getFaction()))
                            .with("system", tile.getRepresentationForButtons(Lang.of(game)))
                            .with("faction2", player2.getFactionNameOrColor())
                            .build(game));
            GameEventDraft.stage(
                    game, new GameSubEvent.Combat("space", tile.getPosition(), null, player2.getFaction()));
            return;
        }
        findOrCreateCombatThread(
                game, player.getPrivateChannel(), player, player2, threadName, tile, event, "space", "space", true);
        if (player2.getPrivateChannel() != null) {
            findOrCreateCombatThread(
                    game,
                    player2.getPrivateChannel(),
                    player2,
                    player,
                    threadName,
                    tile,
                    event,
                    "space",
                    "space",
                    false);
        }
        for (Player player3 : game.getRealPlayers()) {
            if (player3 == player2 || player3 == player) {
                continue;
            }
            if (!tile.getRepresentationForButtons(game, player3).contains("(")) {
                continue;
            }
            createSpectatorThread(game, player3, threadName, tile, event, "space");
        }
    }

    public static void startGroundCombat(
            Player player,
            Player player2,
            Game game,
            GenericInteractionCreateEvent event,
            UnitHolder unitHolder,
            Tile tile) {
        GheminaBreakthroughService.clearSelection(game, player);
        GheminaBreakthroughService.clearSelection(game, player2);
        WarGamesBrActionCardHandler.clear(game);
        XinTechHandler.offerAstromanticCloakStarButtons(game, player, unitHolder, unitHolder.getName());
        ScrapyardLeaderHandler.clearCommanderModifiers(game);
        IronSalvageRelicHandler.clearCombatState(game);
        IronUnitHandler.clearDominionState(game);
        XinCommanderHandler.beginCombat(game, tile, unitHolder.getName());
        ThirtyKActionCardHooks.onGroundCombatStart(game, unitHolder);
        ThirtyKSecretHooks.onGroundCombatStart(game, unitHolder);
        String threadName = combatThreadName(game, player, player2, tile, null);
        game.setStoredValue(
                "currentActionSummary" + player.getFaction(),
                Msg.of("combat.startCombat.hadAGroundCombatOnAgainst")
                        .with("faction", game.getStoredValue("currentActionSummary" + player.getFaction()))
                        .with("planet", Helper.getPlanetRepresentation(unitHolder.getName(), game))
                        .with("faction2", player2.getFactionNameOrColor())
                        .build(game));
        GameEventDraft.stage(
                game,
                new GameSubEvent.Combat("ground", tile.getPosition(), unitHolder.getName(), player2.getFaction()));
        LostLegciesExploreHandler.offerBattleworldCombatReward(game, player, player2, tile, unitHolder);
        if (!game.isFowMode()) {
            findOrCreateCombatThread(
                    game,
                    game.getActionsChannel(),
                    player,
                    player2,
                    threadName,
                    tile,
                    event,
                    "ground",
                    unitHolder.getName(),
                    true);
            if (onlyStructuresLeft(player2, unitHolder)) {
                offerStructureRemoval(game, player, player2, tile, (Planet) unitHolder);
            }
        } else {
            findOrCreateCombatThread(
                    game,
                    player.getPrivateChannel(),
                    player,
                    player2,
                    threadName,
                    tile,
                    event,
                    "ground",
                    unitHolder.getName(),
                    true);
            if (player2.getPrivateChannel() != null) {
                findOrCreateCombatThread(
                        game,
                        player2.getPrivateChannel(),
                        player2,
                        player,
                        threadName,
                        tile,
                        event,
                        "ground",
                        unitHolder.getName(),
                        false);
            }
            for (Player player3 : game.getRealPlayers()) {
                if (player3 == player2 || player3 == player) {
                    continue;
                }
                if (!tile.getRepresentationForButtons(game, player3).contains("(")) {
                    continue;
                }
                createSpectatorThread(game, player3, threadName, tile, event, "ground");
            }
        }
        for (Player p : List.of(player, player2)) {
            OnyxxaBreakthroughHandler.offerGroundCombatMechButtons(game, p, unitHolder, tile);
        }
    }

    public static void offerStructureRemoval(Game game, Player invader, Player defender, Tile tile, Planet planet) {
        SupportedLanguage lang = Lang.of(defender);
        String message = representation("combat.start.removeStructures", defender)
                .with("planet", Arg.raw(planet.getName()))
                .build(lang);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red(
                defender.factionButtonChecker() + "removeAllStructures_" + planet.getName(),
                Msg.of("combat.start.removeStructures.button"),
                lang));
        MonumentsPoKButtonHandler.addSheConsumesWorldsButton(buttons, game, invader, tile, planet);
        buttons.add(Buttons.gray("deleteButtons", Msg.of("combat.start.keepStructures.button"), lang));
        MessageHelper.sendMessageToChannelWithButtons(defender.getCorrectChannel(), message, buttons);
    }

    private static void findOrCreateCombatThread(
            Game game,
            MessageChannel channel,
            Player player1,
            Player player2,
            String threadName,
            Tile tile,
            GenericInteractionCreateEvent event,
            String spaceOrGround,
            String unitHolderName,
            boolean firstCombatThread) {
        if (threadName == null) threadName = combatThreadName(game, player1, player2, tile, null);
        if (!game.isFowMode()) {
            channel = game.getMainGameChannel();
        }
        MassHypnosisLLButtonHandler.clearMassHypnosis(game);
        PrecisionTargetingLLButtonHandler.clearPrecisionTargeting(game);
        RaisedMoraleLLButtonHandler.clearRaisedMorale(game);
        PonthousUnitHandler.clearOldGlorySustain(game);
        PonthousPromissoryHandler.clearThunderbirdPrototype(game);
        PonthousTechHandler.clearThunderbirdProtocol(game);
        VanguardLeadersHandler.clearCommanderState(game);
        game.setStoredValue("factionsInCombat", player1.getFaction() + "_" + player2.getFaction());
        sendStartOfCombatSecretMessages(game, player1, player2, tile, spaceOrGround, unitHolderName);
        String combatName2 = COMBAT_ROUND_TRACKER + player1.getFaction() + tile.getPosition() + unitHolderName;
        game.setStoredValue(combatName2, "");
        combatName2 = COMBAT_ROUND_TRACKER + player2.getFaction() + tile.getPosition() + unitHolderName;
        game.setStoredValue(combatName2, "");
        ToldarTechHandler.clearCombat(game, player1, tile, unitHolderName);
        ToldarTechHandler.clearCombat(game, player2, tile, unitHolderName);
        AeternaTechHandler.resetThanatocyteLatticeForCombat(game, player1, tile, unitHolderName);
        AeternaTechHandler.resetThanatocyteLatticeForCombat(game, player2, tile, unitHolderName);
        if (firstCombatThread) {
            if (player1.hasLeader("aeternacommander") && !player1.hasLeaderUnlocked("aeternacommander")) {
                MessageHelper.sendMessageToChannelWithButton(
                        player1.getCardsInfoThread(),
                        Msg.of("combat.extra.vorun")
                                .withPlayer(player1, PlayerForm.REPRESENTATION)
                                .build(game),
                        AeternaLeadersHandler.offerAeternaCommanderUnlockButton(player1));
            }
            if (player2.hasLeader("aeternacommander") && !player2.hasLeaderUnlocked("aeternacommander")) {
                MessageHelper.sendMessageToChannelWithButton(
                        player2.getCardsInfoThread(),
                        Msg.of("combat.extra.vorun")
                                .withPlayer(player2, PlayerForm.REPRESENTATION)
                                .build(game),
                        AeternaLeadersHandler.offerAeternaCommanderUnlockButton(player2));
            }
            if ("ground".equalsIgnoreCase(spaceOrGround)) {
                offerVanguardCommanderUnlock(player1);
                offerVanguardCommanderUnlock(player2);
                VanguardBreakthroughHandler.offerTrainingDummiesGroundCombatReward(player1);
                VanguardBreakthroughHandler.offerTrainingDummiesGroundCombatReward(player2);
            }
        }

        TextChannel textChannel = (TextChannel) channel;
        List<Player> cannonCover = spaceCannonCover(game, player1, tile, spaceOrGround);

        // Use existing thread, if it exists
        for (ThreadChannel threadChannel_ : textChannel.getThreadChannels()) {
            if (threadChannel_.getName().equals(threadName)) {
                initializeCombatThread(
                        threadChannel_,
                        game,
                        player1,
                        player2,
                        tile,
                        event,
                        spaceOrGround,
                        null,
                        unitHolderName,
                        firstCombatThread,
                        cannonCover);
                CommanderUnlockCheckService.checkPlayer(player1, "redcreuss");
                CommanderUnlockCheckService.checkPlayer(player2, "redcreuss");
                return;
            }
        }

        if (tile.isMecatol(game)) {
            CommanderUnlockCheckService.checkPlayer(player1, "winnu");
            CommanderUnlockCheckService.checkPlayer(player2, "winnu");
        }

        FileUpload systemWithContext =
                SystemContextImage.upload(game, event, pdsImageContext(game, cannonCover), tile.getPosition(), player1);

        // Create the thread
        String finalThreadName = threadName;

        try {
            var threadMessage = channel.sendMessage(
                            Msg.of("combat.thread.starter").build(Lang.of(player1)))
                    .complete();
            ThreadChannelAction threadChannel = textChannel.createThreadChannel(finalThreadName, threadMessage.getId());
            if (game.isFowMode()) {
                threadChannel = threadChannel.setAutoArchiveDuration(ThreadChannel.AutoArchiveDuration.TIME_3_DAYS);
            } else {
                threadChannel = threadChannel.setAutoArchiveDuration(ThreadChannel.AutoArchiveDuration.TIME_24_HOURS);
            }
            // mutates game state, so much be done using complete rather than queue
            initializeCombatThread(
                    threadChannel.complete(),
                    game,
                    player1,
                    player2,
                    tile,
                    event,
                    spaceOrGround,
                    systemWithContext,
                    unitHolderName,
                    firstCombatThread,
                    cannonCover);
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(game), "Failed to create combat thread for game: " + game.getName(), e);
            MessageHelper.sendMessageToChannel(
                    channel,
                    Msg.of("combat.thread.failed")
                            .with("system", Arg.raw(tile.getRepresentationForButtons(game, player1)))
                            .build(Lang.of(player1)));
        }
        CommanderUnlockCheckService.checkPlayer(player1, "redcreuss");
        CommanderUnlockCheckService.checkPlayer(player2, "redcreuss");
    }

    private static void offerVanguardCommanderUnlock(Player player) {
        Button unlockButton = VanguardLeadersHandler.getCommanderUnlockButton(player);
        if (unlockButton == null) {
            return;
        }
        MessageHelper.sendMessageToChannelWithButton(
                player.getCardsInfoThread(),
                Msg.of("combat.extra.michael")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .build(player),
                unlockButton);
    }

    private static void initializeCombatThread(
            ThreadChannel threadChannel,
            Game game,
            Player player1,
            Player player2,
            Tile tile,
            GenericInteractionCreateEvent event,
            String spaceOrGround,
            FileUpload file,
            String unitHolderName,
            boolean firstCombatThread,
            List<Player> cannonCover) {
        SupportedLanguage lang = Lang.of(player1);
        String players = player1.getRepresentationUnfogged() + (game.isFowMode() ? "" : player2.getRepresentation());

        boolean isSpaceCombat = "space".equalsIgnoreCase(spaceOrGround);
        boolean isGroundCombat = "ground".equalsIgnoreCase(spaceOrGround);
        if (isSpaceCombat) {
            VaylerianPromissoryHandler.registerCombatThread(game, player1, player2, tile, threadChannel);
        }

        StringBuilder message = new StringBuilder();
        message.append(Msg.of("combat.thread.resolveHere")
                        .with("players", Arg.raw(players))
                        .build(lang))
                .append('\n');
        if (isSpaceCombat)
            message.append(Msg.of("combat.thread.spaceSteps").build(lang)).append('\n');
        if (isGroundCombat)
            message.append(Msg.of("combat.thread.groundSteps").build(lang)).append('\n');

        if (file == null) {
            int context =
                    CombatThreadNames.isBenediction(threadChannel.getName()) ? 0 : pdsImageContext(game, cannonCover);
            file = SystemContextImage.upload(game, event, context, tile.getPosition(), player1);
        }

        message.append('\n').append(Msg.of("combat.thread.systemImage").build(lang));
        MessageHelper.sendMessageWithFile(threadChannel, file, message.toString(), false);
        int amount = 0;
        for (Player p : game.getRealPlayers()) {
            if (FoWHelper.playerHasUnitsInSystem(p, tile)) {
                amount++;
            }
        }
        if (amount > 2 || tile.getNumberOfUnitsInSystem() > 2) {
            MessageHelper.sendMessageToChannel(
                    threadChannel,
                    ButtonHelper.getCombatTileSummaryMessage(
                            game, tile, event, spaceOrGround, unitHolderName, List.of(player1, player2)));
        }

        // Space Cannon Offense
        if (isSpaceCombat && !CombatThreadNames.isBenediction(threadChannel.getName())) {
            sendSpaceCannonButtonsToThread(threadChannel, game, player1, tile, cannonCover);
        }

        // Start of Space Combat Buttons
        if (isSpaceCombat) {
            sendStartOfSpaceCombatButtonsToThread(threadChannel, game, player1, player2, tile);
        }
        if (isGroundCombat) {
            sendStartOfGroundCombatButtonsToThread(threadChannel, game, player1, player2, tile, unitHolderName);
        }
        game.setStoredValue("solagent", "");
        game.setStoredValue("letnevagent", "");
        game.setStoredValue(HumanGenome.ID, "");
        game.setStoredValue(AristocraticGenome.ID, "");
        game.setStoredValue("classifiedWeapons", "");

        // sigma homebrew
        if (isSpaceCombat) {
            boolean sustain = false;
            UnitHolder space = tile.getUnitHolders().get(Constants.SPACE);
            for (Units.UnitKey unit : space.getUnits().keySet()) {
                Player player = game.getPlayerFromColorOrFaction(unit.getColor());
                UnitModel removedUnit = player.getPriorityUnitByAsyncID(unit.asyncID(), space);
                if (removedUnit.getIsShip() && removedUnit.getSustainDamage()) {
                    sustain = true;
                    break;
                }
            }
            for (Player player : game.getRealPlayers()) {
                if (sustain && player.hasTech("sigma_cow")) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.extra.changer")
                                    .withPlayer(player, PlayerForm.REPRESENTATION)
                                    .build(game));
                }
            }
        }

        // Ponthous PN
        if (isSpaceCombat) {
            PonthousPromissoryHandler.offerThunderbirdPrototypeAtSpaceCombatStart(
                    game, player1, player2, tile, threadChannel);
        }

        // AFB
        if (isSpaceCombat) {
            sendAFBButtonsToThread(
                    event, threadChannel, game, ButtonHelper.getPlayersWithUnitsInTheSystem(game, tile), tile);
        }

        // General Space Combat
        sendGeneralCombatButtonsToThread(
                threadChannel, game, player1, player2, tile, spaceOrGround, unitHolderName, event);
        boolean hasTwoMechsInSystem = tile.getUnitHolders().values().stream()
                        .mapToInt(holder -> holder.getUnitCount(UnitType.Mech, player1.getColor()))
                        .sum()
                >= 2;
        boolean opponentHasTwoMechsInSystem = tile.getUnitHolders().values().stream()
                        .mapToInt(holder -> holder.getUnitCount(UnitType.Mech, player2.getColor()))
                        .sum()
                >= 2;
        if (!game.isFowMode()) {
            if (player1.getPlayableActionCards().isEmpty()) {
                MessageHelper.sendMessageToChannel(
                        threadChannel,
                        representation("combat.thread.noActionCards", player2).build(lang));
            }
            if (player2.getPlayableActionCards().isEmpty()) {
                MessageHelper.sendMessageToChannel(
                        threadChannel,
                        representation("combat.thread.noActionCards", player1).build(lang));
            }
            if (game.isMonumentsMode()) {
                Planet player1MonumentPlanet = MonumentsService.getPlayerMonumentPlanet(game, player1);
                if (isGroundCombat
                        && MonumentsService.isMonumentOnBoard(game, player1, "mirveda_monument")
                        && player1MonumentPlanet != null
                        && player1MonumentPlanet.getName().equals(unitHolderName)) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.extra.citadel")
                                            .withPlayer(player2, PlayerForm.REPRESENTATION)
                                            .build(game)
                                    + Msg.of("combat.extra.manual").build(game));
                }
                Planet player2MonumentPlanet = MonumentsService.getPlayerMonumentPlanet(game, player2);
                if (isGroundCombat
                        && MonumentsService.isMonumentOnBoard(game, player2, "mirveda_monument")
                        && player2MonumentPlanet != null
                        && player2MonumentPlanet.getName().equals(unitHolderName)) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.extra.citadel")
                                            .withPlayer(player1, PlayerForm.REPRESENTATION)
                                            .build(game)
                                    + Msg.of("combat.extra.manual").build(game));
                }
            }
            if (player1.hasTech("nfc")) {
                BlueReverieTechHelper.sendNearFieldCloakingCombatMessages(threadChannel, game, player1, player2);
            }
            if (player2.hasTech("nfc")) {
                BlueReverieTechHelper.sendNearFieldCloakingCombatMessages(threadChannel, game, player2, player1);
            }
            String ms2 = StartTurnService.getMissedSCFollowsText(game, player1);
            if (ms2 != null && !"".equalsIgnoreCase(ms2)) {
                MessageHelper.sendMessageToChannel(threadChannel, ms2);
            }
            ms2 = StartTurnService.getMissedSCFollowsText(game, player2);
            if (ms2 != null && !"".equalsIgnoreCase(ms2)) {
                MessageHelper.sendMessageToChannel(threadChannel, ms2);
            }
            if (isSpaceCombat) {
                if (ButtonHelper.doesPlayerHaveFSHere("l1z1x_flagship", player2, tile)) {
                    UnitHolder space = tile.getUnitHolders().get("space");
                    int dreadCount = space.getUnitCount(UnitType.Dreadnought, player2.getColor());
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            representation("combat.thread.l1z1xFlagship", player1)
                                    .with("dreadnought", Arg.yesNo(dreadCount > 0))
                                    .build(lang));
                }
                if (ButtonHelper.doesPlayerHaveFSHere("l1z1x_flagship", player1, tile)) {
                    UnitHolder space = tile.getUnitHolders().get("space");
                    int dreadCount = space.getUnitCount(UnitType.Dreadnought, player1.getColor());
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            representation("combat.thread.l1z1xFlagship", player2)
                                    .with("dreadnought", Arg.yesNo(dreadCount > 0))
                                    .build(lang));
                }
                if (ButtonHelper.doesPlayerHaveFSHere("qhet_flagship", player2, tile)) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.extra.khage")
                                    .withPlayer(player1, PlayerForm.REPRESENTATION)
                                    .build(game));
                }
                if (ButtonHelper.doesPlayerHaveFSHere("qhet_flagship", player1, tile)) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.extra.khage")
                                    .withPlayer(player2, PlayerForm.REPRESENTATION)
                                    .build(game));
                }
                if (ButtonHelper.doesPlayerHaveFSHere("florzen_flagship", player2, tile)) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.extra.manOWar")
                                    .withPlayer(player1, PlayerForm.REPRESENTATION)
                                    .build(game));
                }
                if (ButtonHelper.doesPlayerHaveFSHere("florzen_flagship", player1, tile)) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.extra.manOWar")
                                    .withPlayer(player2, PlayerForm.REPRESENTATION)
                                    .build(game));
                }
                if (VaettirUnitHandler.getMimisBoughCombatBonus(player2, tile) > 0) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.extra.mimis")
                                    .withPlayer(player1, PlayerForm.REPRESENTATION)
                                    .build(game));
                }
                if (VaettirUnitHandler.getMimisBoughCombatBonus(player1, tile) > 0) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.extra.mimis")
                                    .withPlayer(player2, PlayerForm.REPRESENTATION)
                                    .build(game));
                }
                if (ButtonHelper.doesPlayerHaveMechHere("morpha_mech", player2, tile) && opponentHasTwoMechsInSystem) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.extra.vacuole")
                                    .withPlayer(player1, PlayerForm.REPRESENTATION)
                                    .build(game));
                }
                if (ButtonHelper.doesPlayerHaveMechHere("morpha_mech", player1, tile) && hasTwoMechsInSystem) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.extra.vacuole")
                                    .withPlayer(player2, PlayerForm.REPRESENTATION)
                                    .build(game));
                }
                if (ButtonHelper.doesPlayerHaveFSHere("migo_flagship", player2, tile)) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.extra.whisper")
                                    .withPlayer(player1, PlayerForm.REPRESENTATION)
                                    .build(game));
                }
                if (ButtonHelper.doesPlayerHaveFSHere("migo_flagship", player1, tile)) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.extra.whisper")
                                    .withPlayer(player2, PlayerForm.REPRESENTATION)
                                    .build(game));
                }
                if (player1.hasAbility("rime_shields")
                        && JotunnAbilityHandler.hasJotunnStructure(player1, game, tile)) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.extra.rime")
                                    .withPlayer(player2, PlayerForm.REPRESENTATION)
                                    .build(game));
                }
                if (player2.hasAbility("rime_shields")
                        && JotunnAbilityHandler.hasJotunnStructure(player2, game, tile)) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.extra.rime")
                                    .withPlayer(player1, PlayerForm.REPRESENTATION)
                                    .build(game));
                }
                if (isSpaceCombat
                        && player2.hasUnit("vaylerian_cruiser")
                        && ButtonHelperModifyUnits.getRetreatSystemButtons(
                                        player1, game, tile.getPosition(), false, false)
                                .isEmpty()
                        && ButtonHelper.doesPlayerHaveUnitHere("vaylerian_cruiser", player2, tile)) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            player1.getRepresentation()
                                    + ", your opponent has a _Raider I_ in this system and you have no legal retreat options. Therefore any hits produced by any _Raider I_ during this combat must be assigned to non-fighter ships, if able.");
                }
                if (isSpaceCombat
                        && player1.hasUnit("vaylerian_cruiser")
                        && ButtonHelperModifyUnits.getRetreatSystemButtons(
                                        player2, game, tile.getPosition(), false, false)
                                .isEmpty()
                        && ButtonHelper.doesPlayerHaveUnitHere("vaylerian_cruiser", player1, tile)) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            player2.getRepresentation()
                                    + ", your opponent has a _Raider I_ in this system and you have no legal retreat options. Therefore any hits produced by any _Raider I_ during this combat must be assigned to non-fighter ships, if able.");
                }
                if (player2.hasUnit("vaylerian_cruiser2")
                        && ButtonHelperModifyUnits.getRetreatSystemButtons(
                                        player1, game, tile.getPosition(), false, false)
                                .isEmpty()
                        && ButtonHelper.doesPlayerHaveUnitHere("vaylerian_cruiser2", player2, tile)) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            player1.getRepresentation()
                                    + ", your opponent has a _Raider II_ in this system and you have no legal retreat options. Therefore any hits produced by any _Raider II_ during this combat cannot be canceled and must be assigned to non-fighter ships, if able.");
                }
                if (player1.hasUnit("vaylerian_cruiser2")
                        && ButtonHelperModifyUnits.getRetreatSystemButtons(
                                        player2, game, tile.getPosition(), false, false)
                                .isEmpty()
                        && ButtonHelper.doesPlayerHaveUnitHere("vaylerian_cruiser2", player1, tile)) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            player2.getRepresentation()
                                    + ", your opponent has a _Raider II_ in this system and you have no legal retreat options. Therefore any hits produced by any _Raider II_ during this combat cannot be canceled and must be assigned to non-fighter ships, if able.");
                }
            }
        }

        if (isGroundCombat) {
            UnitHolder combatPlanet = tile.getUnitHolders().get(unitHolderName);
            if (!game.isFowMode() && ButtonHelper.doesPlayerHaveMechHere("khrask_mech", player2, tile)) {
                MessageHelper.sendMessageToChannel(
                        threadChannel,
                        player1.getRepresentation()
                                + ", your opponent has a _Megalith_ in this system, and as such only those mechs make combat rolls for the first round of combat on their planet.");
            }
            if (!game.isFowMode() && ButtonHelper.doesPlayerHaveMechHere("khrask_mech", player1, tile)) {
                MessageHelper.sendMessageToChannel(
                        threadChannel,
                        player2.getRepresentation()
                                + ", your opponent has a _Megalith_ in this system, and as such only those mechs make combat rolls for the first round of combat on their planet.");
            }
            sendDaxciveAnimatorsStartGroundCombatButton(event, player1, unitHolderName, game);
            sendDaxciveAnimatorsStartGroundCombatButton(event, player2, unitHolderName, game);
            if (player1.hasUnit("ponthous_mech")
                    && combatPlanet != null
                    && combatPlanet.getUnitKeysForPlayer(player1).stream()
                            .map(player1::getUnitFromUnitKey)
                            .anyMatch(unit -> unit != null && "ponthous_mech".equals(unit.getId()))) {
                PonthousUnitHandler.offerDragoonsReminder(threadChannel, player1);
            }
            if (player2.hasUnit("ponthous_mech")
                    && combatPlanet != null
                    && combatPlanet.getUnitKeysForPlayer(player2).stream()
                            .map(player2::getUnitFromUnitKey)
                            .anyMatch(unit -> unit != null && "ponthous_mech".equals(unit.getId()))) {
                PonthousUnitHandler.offerDragoonsReminder(threadChannel, player2);
            }
            if (ButtonHelper.doesPlayerHaveMechHere("morpha_mech", player2, tile) && opponentHasTwoMechsInSystem) {
                MessageHelper.sendMessageToChannel(
                        threadChannel,
                        Msg.of("combat.extra.vacuole")
                                .withPlayer(player1, PlayerForm.REPRESENTATION)
                                .build(game));
            }
            if (ButtonHelper.doesPlayerHaveMechHere("morpha_mech", player1, tile) && hasTwoMechsInSystem) {
                MessageHelper.sendMessageToChannel(
                        threadChannel,
                        Msg.of("combat.extra.vacuole")
                                .withPlayer(player2, PlayerForm.REPRESENTATION)
                                .build(game));
            }
        }

        if (isGroundCombat && !game.isFowMode()) {
            List<Button> autoButtons = new ArrayList<>();
            boolean thalnos = false;
            List<Player> playersWithX89 = new ArrayList<>();
            for (UnitHolder uH : tile.getPlanetUnitHolders()) {
                if (!uH.getName().equalsIgnoreCase(unitHolderName)) {
                    continue;
                }
                List<Player> playersWithGF = new ArrayList<>();
                for (Player player : game.getRealPlayersNDummies()) {
                    if (ButtonHelperModifyUnits.doesPlayerHaveGfOnPlanet(uH, player)) {
                        if (playersWithGF.isEmpty()
                                || !playersWithGF
                                        .getFirst()
                                        .getAllianceMembers()
                                        .contains(player.getFaction())) {
                            playersWithGF.add(player);
                        }
                    }
                }
                if (playersWithGF.size() > 1) {
                    Player p1 = playersWithGF.get(0);
                    Player p2 = playersWithGF.get(1);
                    if (game.getActivePlayer() != null && playersWithGF.contains(game.getActivePlayer())) {
                        p1 = game.getActivePlayer();
                        if (p2 == p1) {
                            p2 = playersWithGF.getFirst();
                        }
                    }
                    for (Player player : playersWithGF) {
                        if (player.getPlanets().contains(unitHolderName) && player != p1) {
                            p2 = player;
                        }
                    }

                    Button automate = Buttons.green(
                            "automateGroundCombat_" + p1.getFaction() + "_" + p2.getFaction() + "_" + unitHolderName
                                    + "_unconfirmed",
                            Msg.of("combat.automate.button")
                                    .with("planet", Arg.raw(Helper.getPlanetRepresentation(unitHolderName, game))),
                            lang);
                    autoButtons.add(automate);
                }
                for (Player player : playersWithGF) {
                    if (player.hasRelic("thalnos")) {
                        thalnos = true;
                    }
                    if (!playersWithX89.contains(player) && player.hasTech("x89c4")) {
                        playersWithX89.add(player);
                    }

                    if (player.hasUnit("tk-blacktrenchbulwark")) {
                        if (uH.getUnitCount(UnitType.Pds, player) > 0) {
                            MessageHelper.sendMessageToChannel(
                                    threadChannel, groundDefenseReminder(player, "Black Trench Bulwark", lang, game));
                        }
                    }
                    if ((player.hasTech("md") || player.hasTech("md_c1"))
                            && player.getPlanetsAllianceMode().contains(unitHolderName)) {
                        if (uH.getUnitCount(UnitType.Pds, player) > 0
                                || uH.getUnitCount(UnitType.Spacedock, player) > 0) {
                            MessageHelper.sendMessageToChannel(
                                    threadChannel,
                                    groundDefenseReminder(
                                            player,
                                            Mapper.getTech(player.hasTech("md") ? "md" : "md_c1")
                                                    .localizedName(lang),
                                            lang,
                                            game));
                        }
                    }
                }
            }
            if (!autoButtons.isEmpty()) {
                String automMessage = Msg.of(thalnos ? "combat.automate.offerThalnos" : "combat.automate.offer")
                        .build(lang);
                MessageHelper.sendMessageToChannelWithButtons(threadChannel, automMessage, autoButtons);
                for (Player p : playersWithX89) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.automate.x89")
                                    .with("player", Arg.player(p, PlayerForm.REPRESENTATION_NO_PING))
                                    .build(lang));
                }
            }
        }
        // DS Lanefir ATS Armaments
        if ((player1.hasTech("dslaner") && player1.getAtsCount() > 0)
                || (player2.hasTech("dslaner") && player2.getAtsCount() > 0)) {
            List<Button> lanefirATSButtons = ButtonHelperFactionSpecific.getLanefirATSButtons(player1, player2);
            MessageHelper.sendMessageToChannelWithButtons(
                    threadChannel, Msg.of("combat.extra.ats").build(game), lanefirATSButtons);
        }

        if (firstCombatThread) {
            for (Player p : game.getRealPlayers()) {
                // offer buttons for all crimson commander holders
                offerRedGhostCommanderButtons(p, game, tile);

                boolean inExileRange = FoWHelper.isTileInExileRange(game, tile, p);
                if (inExileRange) {
                    SupportedLanguage pLang = Lang.of(p);
                    String msg = representation("combat.breach.inRange", p).build(pLang);
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green(
                            p.factionButtonChecker() + "placeInactiveBreach_" + tile.getPosition(),
                            Msg.of("combat.breach.placeInactive.button"),
                            pLang));
                    buttons.add(Buttons.red(
                            p.factionButtonChecker() + "deleteButtons", Msg.of("combat.breach.decline.button"), pLang));
                    MessageHelper.sendMessageToChannel(p.getCorrectChannel(), msg, buttons);
                }

                boolean inUpgradedExileRange = FoWHelper.isTileInUpgradedExileRange(game, tile, p);
                if (inUpgradedExileRange) {
                    SupportedLanguage pLang = Lang.of(p);
                    String msg =
                            representation("combat.breach.inUpgradedRange", p).build(pLang);
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green(
                            p.factionButtonChecker() + "placeBreach_" + tile.getPosition() + "_destroyer",
                            Msg.of("combat.breach.placeActive.button"),
                            pLang));
                    buttons.add(Buttons.blue(
                            p.factionButtonChecker() + "placeInactiveBreach_" + tile.getPosition(),
                            Msg.of("combat.breach.placeInactive.button"),
                            pLang));
                    buttons.add(Buttons.red(
                            p.factionButtonChecker() + "deleteButtons", Msg.of("combat.breach.decline.button"), pLang));
                    MessageHelper.sendMessageToChannel(p.getCorrectChannel(), msg, buttons);
                }
            }
        }

        if (TeHelperUnits.affectedByQuietus(game, player2, tile)) {
            MessageHelper.sendMessageToChannel(
                    threadChannel,
                    representation("combat.thread.quietus", player2).build(lang));
        }
        if (TeHelperUnits.affectedByQuietus(game, player1, tile)) {
            MessageHelper.sendMessageToChannel(
                    threadChannel,
                    representation("combat.thread.quietus", player1).build(lang));
        }
        if (player1.hasUnlockedBreakthrough("qhetbt") && isGroundCombat) {
            MessageHelper.sendMessageToChannel(
                    threadChannel,
                    Msg.of("combat.extra.duranium")
                            .withPlayer(player1, PlayerForm.REPRESENTATION)
                            .build(game));
        }
        if (player2.hasUnlockedBreakthrough("qhetbt") && isGroundCombat) {
            MessageHelper.sendMessageToChannel(
                    threadChannel,
                    Msg.of("combat.extra.duranium")
                            .withPlayer(player2, PlayerForm.REPRESENTATION)
                            .build(game));
        }

        if (tile.isHomeSystem(game)
                && isGroundCombat
                && game.getStoredValue("audioSent").isEmpty()) {
            for (Player p3 : game.getRealPlayers()) {
                if (p3.getHomeSystemTile() == tile && game.getActivePlayer() != null) {
                    File audioFile = ResourceHelper.getFile("voices/" + p3.getFaction() + "/", "homedefense.mp3");
                    if (audioFile.exists()) {
                        MessageHelper.sendFileToChannel(threadChannel, audioFile);
                        game.setStoredValue("audioSent", "Yes");
                    }
                    Player invader = game.getActivePlayer();
                    File audioFile2 =
                            ResourceHelper.getFile("voices/" + invader.getFaction() + "/", "homeinvasion.mp3");
                    if (audioFile2.exists() && invader != p3) {
                        MessageHelper.sendFileToChannel(threadChannel, audioFile2);
                        game.setStoredValue("audioSent", "Yes");
                    }
                }
            }
        }

        GMService.logPlayerActivity(
                game,
                player1,
                player1.getRepresentationUnfoggedNoPing() + " VS " + player2.getRepresentationUnfoggedNoPing() + " "
                        + StringUtils.capitalize(spaceOrGround) + " combat began",
                threadChannel.getJumpUrl(),
                false);
    }

    public static void offerRedGhostCommanderButtons(Player player, Game game, Tile tile) {
        if (game.playerHasLeaderUnlockedOrAlliance(player, "redcreusscommander")
                || game.playerHasLeaderUnlockedOrAlliance(player, "crimsoncommander")) {
            String message = Msg.of("combat.rebellionCommander")
                    .with("player", Arg.player(player, PlayerForm.UNFOGGED))
                    .with("system", Arg.raw(tile.getRepresentationForButtons(Lang.of(game))))
                    .with("commodities", Arg.raw(player.getCommoditiesRepresentation()))
                    .build(Lang.of(player));
            List<Button> buttons = ButtonHelperFactionSpecific.gainOrConvertCommButtons(player, true, tile);
            MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), message, buttons);
        }
    }

    private static void createSpectatorThread(
            Game game,
            Player player,
            String threadName,
            Tile tile,
            GenericInteractionCreateEvent event,
            String spaceOrGround) {
        FileUpload systemWithContext = SystemContextImage.upload(game, event, 0, tile.getPosition(), player);

        // Use existing thread, if it exists
        TextChannel textChannel = player.getPrivateChannel();
        for (ThreadChannel threadChannel_ : textChannel.getThreadChannels()) {
            if (threadChannel_.getName().equals(threadName)) {
                initializeSpectatorThread(threadChannel_, game, player, tile, event, systemWithContext, spaceOrGround);
                return;
            }
        }

        MessageChannel channel = player.getPrivateChannel();
        channel.sendMessage(Msg.of("combat.spectate.starter").build(Lang.of(player)))
                .queue(m -> {
                    ThreadChannelAction threadChannel =
                            ((IThreadContainer) channel).createThreadChannel(threadName, m.getId());
                    threadChannel = threadChannel.setAutoArchiveDuration(ThreadChannel.AutoArchiveDuration.TIME_3_DAYS);
                    threadChannel.queue(tc ->
                            initializeSpectatorThread(tc, game, player, tile, event, systemWithContext, spaceOrGround));
                });
    }

    private static void initializeSpectatorThread(
            ThreadChannel threadChannel,
            Game game,
            Player player,
            Tile tile,
            GenericInteractionCreateEvent event,
            FileUpload systemWithContext,
            String spaceOrGround) {
        SupportedLanguage lang = Lang.of(player);
        StringBuilder message = new StringBuilder();
        message.append(Msg.of("combat.spectate.here")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(lang))
                .append('\n');
        String title = "ground".equals(spaceOrGround) ? "combat.spectate.invasion" : "combat.spectate.spaceCombat";
        message.append(Msg.of(title).build(lang));
        if (!game.isAllianceMode()) {
            message.append('\n')
                    .append(Msg.of("combat.spectate.noTalking").build(lang))
                    .append('\n');
        }
        message.append('\n').append(Msg.of("combat.thread.systemImage").build(lang));
        MessageHelper.sendMessageWithFile(threadChannel, systemWithContext, message.toString(), false);
        sendGeneralCombatButtonsToThread(threadChannel, game, player, player, tile, "justPicture", null, event);
    }

    public static void sendSpaceCannonButtonsToThread(
            MessageChannel threadChannel, Game game, Player activePlayer, Tile tile) {
        sendSpaceCannonButtonsToThread(
                threadChannel,
                game,
                activePlayer,
                tile,
                ButtonHelper.getPlayersWithPds2Cover(activePlayer, game, tile.getPosition()));
    }

    private static void sendSpaceCannonButtonsToThread(
            MessageChannel threadChannel, Game game, Player activePlayer, Tile tile, List<Player> playersWithPds2) {
        StringBuilder pdsMessage = new StringBuilder();
        SupportedLanguage lang = Lang.of(activePlayer);
        if (tile.isScar(game)) {
            MessageHelper.sendMessageToChannel(
                    threadChannel, Msg.of("combat.entropicScar").build(lang));
            return;
        }
        if (playersWithPds2.isEmpty() || (game.isFowMode() && !playersWithPds2.contains(activePlayer))) {
            return;
        }
        if (!playersWithPds2.contains(activePlayer) && !FoWHelper.playerHasActualShipsInSystem(activePlayer, tile)) {
            return;
        }
        if (!game.isFowMode()) {
            pdsMessage.append(Msg.of("combat.spaceCannon.coverage").build(lang)).append('\n');
            for (Player playerWithPds : playersWithPds2) {
                pdsMessage
                        .append("> ")
                        .append(playerWithPds.getRepresentation())
                        .append('\n');
                if (JotunnLeadersHandler.hasDeepFrostCoverage(game, playerWithPds)) {
                    pdsMessage.append(Msg.of("combat.extra.frost").build(game));
                }
            }
        }
        ZephyrionAbilityHandler.offerMercenaryShipCount(game, playersWithPds2);
        List<Button> spaceCannonButtons = getSpaceCannonButtons(game, activePlayer, tile, playersWithPds2);
        MessageHelper.sendMessageToChannelWithButtons(threadChannel, pdsMessage.toString(), spaceCannonButtons);
        MonumentsDSButtonHandler.sendPerditionArrayReminder(threadChannel, game, tile, activePlayer);
        if (!game.isFowMode()) {
            for (Player player : game.getRealPlayers()) {
                if (ButtonHelper.doesPlayerHaveFSHere("argent_flagship", player, tile)) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.spaceCannon.argentFlagship")
                                    .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                                    .build(lang));
                }
            }
            if (JotunheimLegendaryService.isActive(game, activePlayer)) {
                MessageHelper.sendMessageToChannel(
                        threadChannel,
                        Msg.of("combat.extra.husk")
                                .withPlayer(activePlayer, PlayerForm.FACTION_EMOJI_OR_COLOR)
                                .build(game));
            }
            if (game.isOrdinianC1Mode()
                    && (tile.getSpaceUnitHolder().getTokenList().contains("token_custc1.png")
                            || tile.getSpaceUnitHolder().getTokenList().contains("token_custvpc1.png"))) {
                MessageHelper.sendMessageToChannel(
                        threadChannel, Msg.of("combat.extra.coatl").build(game));
            }
        }
    }

    private static void sendStartOfSpaceCombatButtonsToThread(
            ThreadChannel threadChannel, Game game, Player player1, Player player2, Tile tile) {
        List<Button> startOfSpaceCombatButtons = getStartOfSpaceCombatButtons(game, player1, player2, tile);
        if (!startOfSpaceCombatButtons.isEmpty()) {
            MessageHelper.sendMessageToChannelWithButtons(
                    threadChannel,
                    Msg.of("combat.thread.startOfSpaceCombat").build(Lang.of(player1)),
                    startOfSpaceCombatButtons);
        }
    }

    private static void sendStartOfGroundCombatButtonsToThread(
            ThreadChannel threadChannel, Game game, Player player1, Player player2, Tile tile, String unitHolderName) {
        List<Button> startOfGroundCombatButtons = new ArrayList<>();
        BrynfolkUnitHandler.addTitheEaterDeployButton(startOfGroundCombatButtons, game, player1, tile, unitHolderName);
        if (player2 != player1) {
            BrynfolkUnitHandler.addTitheEaterDeployButton(
                    startOfGroundCombatButtons, game, player2, tile, unitHolderName);
        }
        if (!startOfGroundCombatButtons.isEmpty()) {
            MessageHelper.sendMessageToChannelWithButtons(
                    threadChannel,
                    Msg.of("combat.thread.startOfGroundCombat").build(Lang.of(player1)),
                    startOfGroundCombatButtons);
        }
    }

    private static void sendDaxciveAnimatorsStartGroundCombatButton(
            GenericInteractionCreateEvent event, Player player, String planet, Game game) {
        if (player.hasTech("dxa")) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Msg.of("combat.start.dacxiveReminder")
                            .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                            .with("planet", Arg.raw(Helper.getPlanetRepresentation(planet, game))),
                    Lang.of(player),
                    ButtonHelper.getDacxiveButtons(planet, player));
        }
        if (!player.hasTech("dxa_br") || !player.hasTechReady("dxa_br")) {
            return;
        }
        MessageHelper.sendMessageToChannelWithButton(
                game.isFowMode() ? player.getCorrectChannel() : event.getMessageChannel(),
                Msg.of("combat.extra.dax")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .build(game),
                Buttons.green(
                        player.factionButtonChecker() + "dxaBrStartGroundCombat_" + planet,
                        Helper.getPlanetRepresentation(planet, game)));
    }

    private static void sendStartOfCombatSecretMessages(
            Game game, Player p1, Player p2, Tile tile, String type, String unitHolderName) {
        List<Player> combatPlayers = new ArrayList<>();
        combatPlayers.add(p1);
        combatPlayers.add(p2);
        List<Button> buttons = new ArrayList<>();

        Player mentakOpponent = null;
        boolean mentakFound = false;
        for (Player player : combatPlayers) {
            Player otherPlayer = p1;
            if (otherPlayer == player) {
                otherPlayer = p2;
            }
            String msg = player.getRepresentation();
            if ("space".equalsIgnoreCase(type) && (!game.isFowMode() || player == p1)) {
                VaylerianPromissoryHandler.sendCombatReminder(game, player, tile);
            }
            if ("ground".equalsIgnoreCase(type) && (!game.isFowMode() || player == p1)) {
                TnelisBreakthroughService.sendCombatReminder(game, player, unitHolderName);
            }
            KyroBreakthroughService.sendCombatReminder(player, otherPlayer);
            IronPromissoryHandler.sendRetrofittingCombatButton(
                    game, player, otherPlayer, tile, "space".equalsIgnoreCase(type));
            ValdyrjurAbilityHandler.offerComposeAnEdda(game, player, tile);
            if (ButtonHelper.doesPlayerHaveFSHere("cymiae_flagship", player, tile)) {
                buttons.add(Buttons.green("resolveSpyStep1", Msg.of("combat.extra.cymiae.button"), Lang.of(game)));
                buttons.add(Buttons.deleteButtons(Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        Msg.of("combat.extra.cymiae")
                                .withPlayer(player, PlayerForm.REPRESENTATION)
                                .build(game),
                        buttons);
            }
            SupportedLanguage lang = Lang.of(player);
            List<Button> buttons2 = new ArrayList<>();
            buttons2.add(Buttons.red("get_so_score_buttons", Msg.of("common.scoreSecretObjective.button"), lang));
            if ("space".equalsIgnoreCase(type)
                    && player.getSecretsUnscored().containsKey("uf")
                    && tile.getUnitHolders().get("space").getUnitCount(Units.UnitType.Flagship, player.getColor())
                            > 0) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        representation("combat.reminder.unveilFlagship", player).build(lang),
                        buttons2);
            }
            if ("space".equalsIgnoreCase(type)
                    && player.getSecretsUnscored().containsKey("dtgs")
                    && (tile.getUnitHolders().get("space").getUnitCount(Units.UnitType.Flagship, otherPlayer.getColor())
                                    > 0
                            || tile.getUnitHolders()
                                            .get("space")
                                            .getUnitCount(Units.UnitType.Warsun, otherPlayer.getColor())
                                    > 0)) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        representation("combat.reminder.destroyTheirGreatestShip", player)
                                .build(lang),
                        buttons2);
            }
            GheminaLeadersHandler.offerCommander(game, player, tile, type, unitHolderName);
            if ("space".equalsIgnoreCase(type) && player.hasTechReady("dsghemg")) {
                GheminaTechHandler.offerWarSong(player);
            }
            if (player.hasAbility("phoenixstandard")) {
                MessageHelper.sendMessageToChannelWithButton(
                        player.getCardsInfoThread(),
                        representation("combat.reminder.phoenixStandard", player)
                                .build(lang),
                        GalvanizeService.phoenixStandardButton(player, tile, unitHolderName));
            }
            if (player.getSecretsUnscored().containsKey("sar")
                    && otherPlayer.getTotalVictoryPoints() == game.getHighestScore()) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        representation("combat.reminder.sparkARebellion", player)
                                .build(lang),
                        buttons2);
            }
            if (player.getSecretsUnscored().containsKey("btv") && tile.isAnomaly(game, player)) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        representation("combat.reminder.braveTheVoid", player).build(lang),
                        buttons2);
            }
            if (player.getSecretsUnscored().containsKey("dts")
                    && tile.isHomeSystem(game)
                    && tile != player.getHomeSystemTile()) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        representation("combat.reminder.darkenTheSkies", player).build(lang),
                        buttons2);
            }
            if (player.hasAbility("war_stories")) {
                String warStories = Msg.of("combat.extra.stories")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .build(game);
                buttons = new ArrayList<>();
                buttons.add(
                        Buttons.green("warStoriesPlanetExplore", Msg.of("combat.extra.explore.button"), Lang.of(game)));
                if (tile.getPlanetUnitHolders().isEmpty()) {
                    warStories += " " + Msg.of("combat.extra.frontierOption").build(game);
                    buttons.add(Buttons.gray(
                            "warStoriesFrontier_" + game.getActiveSystem(),
                            Msg.of("common.exploreFrontier.button"),
                            Lang.of(game)));
                }

                MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), warStories, buttons);
            }
            if (player.hasTech("thvanguardy")
                    && game.getStoredValue("vanguardReinforce" + player.getFaction())
                            .isEmpty()
                    && !game.getActiveSystem().isEmpty()) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        Msg.of("combat.extra.reinforce")
                                .withPlayer(player, PlayerForm.REPRESENTATION)
                                .build(game),
                        List.of(
                                Buttons.green(
                                        player.factionButtonChecker() + "useVanguardReinforce",
                                        Msg.of("combat.extra.reinforce.button"),
                                        Lang.of(game),
                                        FactionEmojis.vanguard),
                                Buttons.declineDeleteButtons(Lang.of(game))));
            }
            if (!"space".equalsIgnoreCase(type) && player.hasAbility("enhanced_fundamentals") && player.getTg() >= 2) {
                VanguardAbilitiesHandler.sendFundamentalsButton(player);
            }
            int capitalShips = ButtonHelper.checkFleetAndCapacity(player, game, tile, true, true)[0];
            if ("space".equalsIgnoreCase(type) && player.getSecretsUnscored().containsKey("dyp") && capitalShips >= 3) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        representation("combat.reminder.demonstrateYourPower", player)
                                .build(lang),
                        buttons2);
            }
            if (game.isErwansGambitMode()
                    && "space".equalsIgnoreCase(type)
                    && "mentak".equalsIgnoreCase(player.getFaction())
                    && capitalShips >= 2) {
                mentakFound = true;
            }
            if (!"mentak".equalsIgnoreCase(player.getFaction())) {
                mentakOpponent = player;
            }
            if (player.getPromissoryNotesInPlayArea().contains("dspnsarc")) {
                MessageHelper.sendMessageToChannelWithButton(
                        player.getCardsInfoThread(),
                        Msg.of("combat.extra.plunder")
                                .withPlayer(player, PlayerForm.REPRESENTATION)
                                .build(game),
                        SarcosaPnHandler.offerPlunderersButton(player, otherPlayer));
            }
            if ((player.hasAbility("primacy")
                            || player.hasAbility("edict")
                            || player.hasAbility("edict_y")
                            || player.hasAbility("imperia")
                            || player.hasAbility("imperia_y"))
                    && !player.getMahactCC().contains(otherPlayer.getColor())
                    && !"neutral".equalsIgnoreCase(otherPlayer.getFaction())) {
                buttons = new ArrayList<>();
                String factionChecker = player.factionButtonChecker();
                boolean primacy = player.hasAbility("primacy");
                buttons.add(Buttons.gray(
                        factionChecker + "mahactStealCC_" + otherPlayer.getColor(),
                        Msg.of("combat.reminder.mahactToken.button")
                                .with("primacy", Arg.yesNo(primacy))
                                .with("color", Arg.color(otherPlayer.getColor())),
                        lang,
                        FactionEmojis.Mahact));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        representation("combat.reminder.mahactToken", player)
                                .with("primacy", Arg.yesNo(primacy))
                                .with("color", Arg.color(otherPlayer.getColor()))
                                .build(lang),
                        buttons);
            }
            if (player.hasUnlockedBreakthrough("sardakkbt")) {
                buttons = new ArrayList<>();
                buttons.add(Buttons.gray(
                        player.factionButtonChecker() + "sardakkbtRes",
                        Msg.of("combat.reminder.norrSupremacy.button"),
                        lang,
                        FactionEmojis.Sardakk));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        representation("combat.reminder.norrSupremacy", player).build(lang),
                        buttons);
            }
            if ("space".equalsIgnoreCase(type) && player.hasUnexhaustedLeader("kaloraagent")) {
                KaloraLeaderHandler.offerKaloraAgentButtons(player, msg);
            }
            if ("space".equalsIgnoreCase(type) && OnyxxaUnitHandler.isFlagshipInOrAdjacentSystem(game, player, tile)) {
                OnyxxaUnitHandler.offerFlagshipButton(player, msg);
            }
            if (player.hasLeader("arvaxicommander")
                    || game.playerHasLeaderUnlockedOrAlliance(player, "arvaxicommander")) {
                ArvaxiLeaderHandler.sendCombatButtons(player, otherPlayer, game, msg);
            }
            if (player.hasTech("baarvay")) {
                ArvaxiTechHandler.offerWartimeInnovation(player, game, msg);
            }
            if ("space".equalsIgnoreCase(type)
                    && player.getPromissoryNotes().containsKey("bapnxan")
                    && !player.getPromissoryNotesOwned().contains("bapnxan")) {
                XanAbilityHandler.reminderWarlordsDecree(player, otherPlayer);
            }
            if (player.hasTechReady("dskortg") && CommandCounterHelper.hasCC(player, tile)) {
                buttons = new ArrayList<>();
                buttons.add(Buttons.gray(
                        "exhaustTech_dskortg_" + tile.getPosition(), "Tempest Drive", FactionEmojis.kortali));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        Msg.of("combat.extra.remove")
                                .withPlayer(player, PlayerForm.REPRESENTATION)
                                .build(game),
                        buttons);
            }
            if (player == p2
                    && player.hasReadyBreakthrough("dreambt")
                    && tile.getPosition().equals(game.getActiveSystem())
                    && CommandCounterHelper.hasCC(player, tile)
                    && DreamAbilitiesHandler.hasNexusTokenOrDreamFlagship(game, tile)) {
                DreamBreakthroughHandler.offerDreamBtRemoveCommandTokenButton(game, player, tile, msg);
            }
            if (ZephyrionBreakthroughHandler.hasUnlockedBreakthrough(player)
                    && "space".equalsIgnoreCase(type)
                    && ButtonHelper.isTileInOrAdjacentToPlayersHome(game, tile, otherPlayer, player)) {
                ZephyrionBreakthroughHandler.offerBtCombatButtons(player, otherPlayer, game, msg);
            }
            if (player.hasTechReady("bakalor") && "space".equalsIgnoreCase(type) && !tile.isHomeSystem(game)) {
                KaloraAbilityHandler.chitinShielding(player, otherPlayer, game);
            }
            if (player.hasAbility("technological_singularity")
                    && !otherPlayer.isDummy()
                    && (!ButtonHelperAbilities.getPossibleTechForNekroToGainFromPlayer(
                                            player, otherPlayer, new ArrayList<>(), game)
                                    .isEmpty()
                            || player.hasUnlockedBreakthrough("nekrobt"))) {
                Button steal = copyTechnologyButton(player, otherPlayer, lang);
                String message =
                        representation("combat.reminder.copyTechnology", player).build(lang);
                MessageHelper.sendMessageToChannelWithButton(player.getCardsInfoThread(), message, steal);
            }
            if (player.hasUnit("tk-maleagant") && "space".equalsIgnoreCase(type)) {
                String message = player.getRepresentation() + ", a reminder that when you first kill an opponent's";
                message += " unit this combat, you may use the button to resolve your ";
                message += Mapper.getUnit("tk-maleagant").getNameRepresentation() + " ability.";
                Button steal = Buttons.gray(
                        "maleagantBegin", Msg.of("combat.extra.ability.button"), Lang.of(game), UnitEmojis.fighter);
                MessageHelper.sendMessageToChannelWithButton(player.getCardsInfoThread(), message, steal);
            }
            if ((player.hasTech("tf-singularityz")
                            || player.hasTech("tf-singularityy")
                            || player.hasTech("tf-singularityx"))
                    && !otherPlayer.isDummy()) {
                Button steal = copyTechnologyButton(player, otherPlayer, lang);
                String message = representation("combat.reminder.copyTechnologySingularity", player)
                        .build(lang);
                MessageHelper.sendMessageToChannelWithButton(player.getCardsInfoThread(), message, steal);
            }
            if (player.hasUnit("ghemina_mech")
                    && "ground".equalsIgnoreCase(type)
                    && ButtonHelper.getUnitHolderFromPlanetName(unitHolderName, game)
                                    .getUnitCount(Units.UnitType.Mech, player)
                            == 2) {
                Button explore = Buttons.gray(
                        player.factionButtonChecker() + "gheminaMechStart_" + unitHolderName,
                        Msg.of("combat.extra.mech.button"),
                        Lang.of(game),
                        FactionEmojis.ghemina);
                String message = Msg.of("combat.extra.mech")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .build(game);
                MessageHelper.sendMessageToChannelWithButton(player.getCardsInfoThread(), message, explore);
            }
            if (player.hasUnlockedBreakthrough("obsidianbt") && player.isOtherPlayerPuppeted(otherPlayer)) {
                Button reap = Buttons.gray(
                        player.factionButtonChecker() + "theReapingAddTg",
                        Msg.of("combat.reminder.theReaping.button"),
                        lang,
                        FactionEmojis.Obsidian);
                String message =
                        representation("combat.reminder.theReaping", player).build(lang);
                MessageHelper.sendMessageToChannelWithButton(player.getCardsInfoThread(), message, reap);
            }

            boolean salvage = player.hasTech("so");
            salvage |= player.hasUnit("tk-salvagebarge")
                    & tile.getSpaceUnitHolder().getUnitCount(UnitType.Dreadnought, player) > 0;
            if ("space".equalsIgnoreCase(type) && salvage) {
                buttons = new ArrayList<>();
                // isTwilightKart is Deprecated. Once removed, just check for DestroyerCup here
                if (game.isTwilightKart() || game.isTkDestroyerCup()) {
                    buttons.add(
                            Buttons.gray("salvageOps_" + tile.getPosition(), "Salvage Barge", FactionEmojis.Mentak));
                } else {
                    buttons.add(Buttons.gray(
                            "salvageOps_" + tile.getPosition(),
                            Msg.of("combat.reminder.salvageOperations.button"),
                            lang,
                            FactionEmojis.Mentak));
                }
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        representation("combat.reminder.salvageOperations", player)
                                .build(lang),
                        buttons);
            }
            if ("space".equalsIgnoreCase(type) && game.playerHasLeaderUnlockedOrAlliance(player, "mentakcommander")) {
                String factionChecker = player.factionButtonChecker();
                buttons = new ArrayList<>();
                buttons.add(Buttons.gray(
                        factionChecker + "mentakCommander_" + otherPlayer.getColor(),
                        Msg.of("combat.reminder.mentakCommander.button")
                                .with("color", Arg.color(otherPlayer.getColor())),
                        lang,
                        FactionEmojis.Mentak));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        representation("combat.reminder.mentakCommander", player)
                                .build(lang),
                        buttons);
            }
            if (player.getLeader("qhethero").map(Leader::isActive).orElse(false)) {
                String factionChecker = player.factionButtonChecker();
                buttons = new ArrayList<>();
                buttons.add(Buttons.gray(
                        factionChecker + "qhetHero_" + tile.getPosition(),
                        Msg.of("combat.qhet.unlock.button")
                                .with("system", tile.getRepresentationForButtons(Lang.of(game)))
                                .build(game),
                        FactionEmojis.qhet));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        msg + ", a reminder that if you win the combat, "
                                + "you may use the button unlock the system, due to Tvor Khage, the Qhet hero.",
                        buttons);
            }
            if (player.hasAbility("black_ops") && player == game.getActivePlayer()) {
                int debt = player.getDebtTokenCount(otherPlayer.getColor());
                if (debt > 2) {
                    String factionChecker = player.factionButtonChecker();
                    buttons = new ArrayList<>();
                    buttons.add(Buttons.gray(
                            factionChecker + "blackOps_" + otherPlayer.getColor() + "_3",
                            "Turn in 3 Tokens",
                            FactionEmojis.qhet));
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCardsInfoThread(),
                            msg + ", a reminder that if you win the combat, you may use the button to"
                                    + " cash in 3 of the control tokens you hold in order to draw a secret objective,"
                                    + " or draw 2 action cards, or gain 1 command token.",
                            buttons);
                }
            }
            if (game.playerHasLeaderUnlockedOrAlliance(player, "qhetcommander") && player == game.getActivePlayer()) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        msg + ", a reminder that if you win a combat during this action "
                                + "you may take an additional action due to Ghaist Asmora, the Qhet commander.");
            }
            if (player.getPromissoryNotes().containsKey("dspnqhet")
                    && !player.getPromissoryNotesOwned().contains("dspnqhet")) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        Msg.of("combat.extra.alloy")
                                .withPlayer(player, PlayerForm.UNFOGGED)
                                .build(game));
            }
            if (player.hasAbility("moult") && player != game.getActivePlayer() && "space".equalsIgnoreCase(type)) {
                String factionChecker = player.factionButtonChecker();
                buttons = new ArrayList<>();
                buttons.add(
                        Buttons.gray(factionChecker + "moult_" + tile.getPosition(), "Moult", FactionEmojis.cheiran));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        msg
                                + ", a reminder that if you win the combat, you will be given buttons to resolve **Moult**, allowing you to produce 1 ship, reducing the cost"
                                + " by 1 for each non-fighter ship you will have lost in the combat.",
                        buttons);
            }
            if (player.getPromissoryNotes().containsKey("dspnmort")
                    && !player.getPromissoryNotesOwned().contains("dspnmort")
                    && player != game.getActivePlayer()
                    && "space".equalsIgnoreCase(type)) {
                String factionChecker = player.factionButtonChecker();
                buttons = new ArrayList<>();
                buttons.add(Buttons.gray(
                        factionChecker + "startFacsimile_" + tile.getPosition(),
                        Msg.of("combat.extra.secrets.button"),
                        Lang.of(game),
                        FactionEmojis.mortheus));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        msg
                                + ", a reminder that you may play _Secrets of the Weave_ here to spend influence equal to the cost of 1 of the opponent ships to "
                                + "place 1 of that type of ship in the system.",
                        buttons);
            }
            boolean techOrLegendary = false;
            for (UnitHolder planet : tile.getPlanetUnitHolders()) {
                if (ButtonHelper.checkForTechSkips(game, planet.getName()) || ButtonHelper.isTileLegendary(tile)) {
                    techOrLegendary = true;
                }
            }
            if (techOrLegendary
                    && player.getLeaderIDs().contains("augerscommander")
                    && !player.hasLeaderUnlocked("augerscommander")) {
                buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        "unlockCommander_augers",
                        Msg.of("combat.extra.ilyxum.button"),
                        Lang.of(game),
                        FactionEmojis.augers));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        Msg.of("combat.extra.ilyxum")
                                .withPlayer(player, PlayerForm.REPRESENTATION)
                                .build(game),
                        buttons);
            }
            if (player.getLeaderIDs().contains("qhetcommander") && !player.hasLeaderUnlocked("qhetcommander")) {
                buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        "unlockCommander_qhet", Msg.of("combat.extra.qhet.button"), Lang.of(game), FactionEmojis.qhet));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        Msg.of("combat.extra.qhet")
                                .withPlayer(player, PlayerForm.REPRESENTATION)
                                .build(game),
                        buttons);
            }
            if (player.getLeaderIDs().contains("belkoseahero")
                    && player.hasLeaderUnlocked("belkoseahero")
                    && !player.hasUnexhaustedLeader("belkoseahero")) {
                buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        "refreshBelkoseaHero",
                        Msg.of("combat.extra.belkosea.button"),
                        Lang.of(game),
                        FactionEmojis.belkosea));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        Msg.of("combat.extra.spike")
                                .withPlayer(player, PlayerForm.REPRESENTATION)
                                .build(game),
                        buttons);
            }
            if ("space".equalsIgnoreCase(type)
                    && player.ownsUnit("sarcosa_destroyer")
                    && ButtonHelper.doesPlayerHaveUnitHere("sarcosa_destroyer", player, tile)
                    && (ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "dd", true) < player.getUnitCap("dd"))) {
                buttons = new ArrayList<>();
                buttons.add(SarcosaUnitHandler.offerRavagerDeploy(player, tile));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        msg
                                + ", a reminder that if you win this combat, you may deploy one of your _Ravagers_ in the active system.",
                        buttons);
            }
            if ("space".equalsIgnoreCase(type)
                    && player.hasTech("dssarcdd")
                    && ButtonHelper.doesPlayerHaveUnitHere("sarcosa_destroyer2", player, tile)
                    && otherPlayer.getTg() > 0) {
                int ravagerIIs = SarcosaUnitHandler.getRavagerIICount(player, tile);
                buttons = new ArrayList<>();
                buttons.add(SarcosaUnitHandler.sendRavagerTGSteal(player, otherPlayer, tile));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        msg
                                + ", a reminder that if you win this combat, take up to 1 trade good from them for each of your "
                                + ravagerIIs
                                + " _Ravager II_ units in this system.",
                        buttons);
            }
            if (player.getLeaderIDs().contains("kortalicommander") && !player.hasLeaderUnlocked("kortalicommander")) {
                buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        "unlockCommander_kortali",
                        Msg.of("combat.extra.kortali.button"),
                        Lang.of(game),
                        FactionEmojis.kortali));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        msg
                                + ", a reminder that if you destroy all of the opponent's units in this system, you may use the button to unlock Queen Lorena, "
                                + "the Kortali commander.",
                        buttons);
            }
            if (!"space".equalsIgnoreCase(type) && player.hasTech("dxa_br") && !player.hasTechReady("dxa_br")) {
                buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "biostimsReady_tech_dxa_br",
                        Msg.of("combat.extra.readyDax.button"),
                        Lang.of(game),
                        TechEmojis.BioticTech));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        Msg.of("combat.extra.readyDax")
                                .withPlayer(player, PlayerForm.REPRESENTATION)
                                .build(game),
                        buttons);
            }
            if (!"space".equalsIgnoreCase(type) && player.hasTech("bevalhavng") && !player.hasTechReady("bevalhavng")) {
                buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "biostimsReady_tech_bevalhavng",
                        Msg.of("combat.extra.readyVol.button"),
                        Lang.of(game),
                        TechEmojis.BioticTech));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        Msg.of("combat.extra.readyVol")
                                .withPlayer(player, PlayerForm.REPRESENTATION)
                                .build(game),
                        buttons);
            }
            if (player.hasAbility("gald_tithe") && BrynfolkAbilityHandler.hasBlotCapacity(player)) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        Msg.of("combat.extra.blot")
                                .withPlayer(player, PlayerForm.REPRESENTATION)
                                .build(game),
                        BrynfolkAbilityHandler.selectBlotPlayer(player, game));
            }
            if (!"space".equalsIgnoreCase(type) && player.hasAbility("thrall_conscription")) {
                BrynfolkAbilityHandler.offerThrallConscription(player, game, unitHolderName);
            }
        }
        if (mentakFound) {
            Button steal = Buttons.gray(
                    mentakOpponent.factionButtonChecker() + "toggleGalvanize_" + tile.getPosition(),
                    Msg.of("combat.extra.bounty.button"),
                    Lang.of(game));
            String message = Msg.of("combat.extra.bounty")
                    .withPlayer(mentakOpponent, PlayerForm.REPRESENTATION)
                    .build(game);
            MessageHelper.sendMessageToChannelWithButton(mentakOpponent.getCardsInfoThread(), message, steal);
        }
        if ("space".equalsIgnoreCase(type)) {
            OnyxxaUnitHandler.offerFlagshipToNearbyOwners(game, tile, combatPlayers);
        }
    }

    private static void sendAFBButtonsToThread(
            GenericInteractionCreateEvent event,
            ThreadChannel threadChannel,
            Game game,
            List<Player> combatPlayers,
            Tile tile) {

        SupportedLanguage lang = threadLang(game, combatPlayers);
        if (tile.isScar(game)) {
            MessageHelper.sendMessageToChannel(
                    threadChannel, Msg.of("combat.entropicScar").build(lang));
            return;
        }

        List<Button> afbButtons = new ArrayList<>();
        afbButtons.add(Buttons.gray(
                "combatRoll_" + tile.getPosition() + "_space_afb", Msg.of("combat.afb.roll.button"), lang));
        for (Player player : combatPlayers) {
            if (player.isNpc() || player.isDummy()) {
                afbButtons.add(Buttons.green(
                        player.dummyPlayerSpoof() + "combatRoll_" + tile.getPosition() + "_space_afb",
                        Msg.of("combat.afb.rollForDummy.button"),
                        lang));
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                threadChannel, Msg.of("combat.afb.prompt").build(lang), afbButtons);
        if (!game.isFowMode()) {
            for (Player player : combatPlayers) {
                if (player.hasRelic("metalivoidarmaments")) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.extra.metali")
                                    .withPlayer(player, PlayerForm.UNFOGGED)
                                    .build(game));
                }
                if (player.hasTech("tf-projectionofpow")) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.extra.projection")
                                    .withPlayer(player, PlayerForm.UNFOGGED)
                                    .build(game));
                }
                if (player.hasAbility("projection_of_power")) {
                    boolean adj = false;
                    for (Tile tile2 : ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Spacedock)) {
                        if (FoWHelper.getAdjacentTiles(game, tile2.getPosition(), player, false, true)
                                .contains(tile.getPosition())) {
                            adj = true;
                            break;
                        }
                    }
                    if (adj) {
                        MessageHelper.sendMessageToChannel(
                                threadChannel,
                                Msg.of("combat.extra.projectionOne")
                                        .withPlayer(player, PlayerForm.UNFOGGED)
                                        .build(game));
                    }
                }
                if ((ButtonHelper.doesPlayerHaveMechHere("naalu_mech_omega", player, tile)
                                && !ButtonHelper.isLawInPlay(game, "articles_war"))
                        || ButtonHelper.doesPlayerHaveFSHere("sigma_naalu_flagship_1", player, tile)
                        || ButtonHelper.doesPlayerHaveFSHere("sigma_naalu_flagship_2", player, tile)) {
                    MessageHelper.sendMessageToChannel(
                            threadChannel,
                            Msg.of("combat.afb.naaluMech")
                                    .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                                    .build(lang));
                }
            }
        }
    }

    public static List<Button> getSpaceCannonButtons(Game game, Player activePlayer, Tile tile) {
        if (game.isFowMode()) return getSpaceCannonButtons(game, activePlayer, tile, List.of());
        return getSpaceCannonButtons(
                game, activePlayer, tile, ButtonHelper.getPlayersWithPds2Cover(activePlayer, game, tile.getPosition()));
    }

    private static List<Button> getSpaceCannonButtons(
            Game game, Player activePlayer, Tile tile, List<Player> shooters) {
        List<Button> spaceCannonButtons = new ArrayList<>();
        SupportedLanguage lang = Lang.of(activePlayer);
        String rollId = "combatRoll_" + tile.getPosition() + "_space_spacecannonoffence";
        spaceCannonButtons.add(Buttons.gray(rollId, Msg.of("common.rollSpaceCannonOffense.button"), lang));
        if (game.isFowMode()) return spaceCannonButtons;
        for (Player shooter : shooters) {
            if (shooter != activePlayer && (shooter.isDummy() || shooter.isNpc())) {
                spaceCannonButtons.add(spaceCannonForDummyButton(shooter, rollId, lang));
            }
        }
        spaceCannonButtons.add(
                Buttons.red("declinePDS_" + tile.getTileID(), Msg.of("combat.spaceCannon.decline.button"), lang));

        // Add Graviton Laser System button if applicable
        for (Player playerWithPds : shooters) {
            if (playerWithPds.hasTechReady("gls")) { // Graviton Laser Systems
                spaceCannonButtons.add(Buttons.gray(
                        "exhaustTech_gls",
                        Msg.of("common.exhaustGravitonLaserSystem.button"),
                        lang,
                        TechEmojis.CyberneticTech));
                break;
            }
        }
        return spaceCannonButtons;
    }

    private static boolean hasCendos(Player player, Tile tile) {
        if (!player.hasUnit("tk-cendos")) return false;
        int nonFighterShips = 0;
        boolean hasDestroyer = false;
        for (UnitKey unit : tile.getSpaceUnitHolder().getUnitKeysForPlayer(player)) {
            UnitModel model = player.getUnitFromUnitKey(unit);
            if (unit.unitType() == UnitType.Destroyer) {
                hasDestroyer = true;
            }
            if (model != null && model.isNonFighterShip()) {
                nonFighterShips += tile.getSpaceUnitHolder().getUnitCount(unit);
            }
        }
        return hasDestroyer && nonFighterShips >= 3;
    }

    private static List<Button> getStartOfSpaceCombatButtons(Game game, Player p1, Player p2, Tile tile) {
        List<Button> buttons = new ArrayList<>();
        VaylerianUnitHandler.addFlagshipButton(buttons, p1, p2, tile);
        if (!game.isFowMode() && p1 != p2) {
            VaylerianUnitHandler.addFlagshipButton(buttons, p2, p1, tile);
        }
        if (game.isFowMode()) return buttons;
        SupportedLanguage lang = Lang.of(game);

        // Assault Cannon
        if ((p1.hasTech("asc")
                        && (ButtonHelper.checkNumberNonFighterShips(p1, tile) >= 3
                                || ButtonHelper.doesPlayerHaveFSHere("nekro_flagship", p1, tile)
                                || ButtonHelper.doesPlayerHaveFSHere("sigma_nekro_flagship_2", p1, tile)))
                || (p2.hasTech("asc")
                        && (ButtonHelper.checkNumberNonFighterShips(p2, tile) >= 3
                                || ButtonHelper.doesPlayerHaveFSHere("nekro_flagship", p2, tile)
                                || ButtonHelper.doesPlayerHaveFSHere("sigma_nekro_flagship_2", p2, tile)))) {
            buttons.add(Buttons.blue(
                    "assCannonNDihmohn_asc_" + tile.getPosition(),
                    Msg.of("combat.startOfCombat.assaultCannon.button"),
                    lang,
                    TechEmojis.WarfareTech));
        }

        // Assault Escort
        if (hasCendos(p1, tile) || hasCendos(p2, tile)) {
            buttons.add(Buttons.blue(
                    "assCannonNDihmohn_assEsc_" + tile.getPosition(),
                    Msg.of("combat.extra.cendos.button"),
                    Lang.of(game),
                    UnitEmojis.destroyer));
        }

        // Dimensional Splicer
        if (FoWHelper.doesTileHaveWHs(game, tile.getPosition()) && (p1.hasTech("ds") || p2.hasTech("ds"))) {
            buttons.add(Buttons.blue(
                    "assCannonNDihmohn_ds_" + tile.getPosition(),
                    Msg.of("combat.startOfCombat.dimensionalSplicer.button"),
                    lang,
                    FactionEmojis.Ghost));
        }

        if ((p1.hasAbility("shroud_of_lith")
                        && ButtonHelperFactionSpecific.getKolleccReleaseButtons(p1, game)
                                        .size()
                                > 1)
                || (p2.hasAbility("shroud_of_lith")
                        && ButtonHelperFactionSpecific.getKolleccReleaseButtons(p2, game)
                                        .size()
                                > 1)) {
            buttons.add(Buttons.blue(
                    "shroudOfLithStart", Msg.of("common.shroudLith.button"), Lang.of(game), FactionEmojis.kollecc));
        }

        // Dihmohn Commander
        if ((game.playerHasLeaderUnlockedOrAlliance(p1, "dihmohncommander")
                        && ButtonHelper.checkNumberNonFighterShips(p1, tile) > 2)
                || (game.playerHasLeaderUnlockedOrAlliance(p2, "dihmohncommander")
                        && ButtonHelper.checkNumberNonFighterShips(p2, tile) > 2)) {
            buttons.add(Buttons.blue(
                    "assCannonNDihmohn_dihmohn_" + tile.getPosition(),
                    Msg.of("combat.extra.dihmohn.button"),
                    Lang.of(game),
                    FactionEmojis.dihmohn));
        }

        // Ambush
        if ((p1.hasAbility("ambush")) || p2.hasAbility("ambush")) {
            buttons.add(Buttons.gray(
                    "rollForAmbush_" + tile.getPosition(),
                    Msg.of("combat.startOfCombat.ambush.button"),
                    lang,
                    FactionEmojis.Mentak));
        }

        if ((p1.hasLeaderUnlocked("mentakhero")) || p2.hasLeaderUnlocked("mentakhero")) {
            buttons.add(Buttons.gray(
                    "purgeMentakHero_" + tile.getPosition(),
                    Msg.of("combat.startOfCombat.mentakHero.button"),
                    lang,
                    FactionEmojis.Mentak));
        }

        if ((p1.hasLeaderUnlocked("belkoseahero") && p1.hasUnexhaustedLeader("belkoseahero"))
                || (p2.hasLeaderUnlocked("belkoseahero") && p2.hasUnexhaustedLeader("belkoseahero"))) {
            buttons.add(Buttons.gray(
                    "exhaustBelkoseaHero",
                    Msg.of("combat.extra.exhaustHero.button"),
                    Lang.of(game),
                    FactionEmojis.belkosea));
        }

        if ((p1.hasAbility("facsimile") && p1 != game.getActivePlayer())
                || p2.hasAbility("facsimile") && p2 != game.getActivePlayer() && !game.isFowMode()) {
            buttons.add(Buttons.gray("startFacsimile_" + tile.getPosition(), "Facsimile", FactionEmojis.mortheus));
        }

        MortheusBreakthroughService.addCombatButton(buttons, p1, tile);
        if (!game.isFowMode() && p2 != p1) {
            MortheusBreakthroughService.addCombatButton(buttons, p2, tile);
        }

        // mercenaries
        Player florzen = Helper.getPlayerFromAbility(game, "mercenaries");
        if (florzen != null && FoWHelper.playerHasFightersInAdjacentSystems(florzen, tile, game)) {
            buttons.add(Buttons.gray(
                    florzen.factionButtonChecker() + "mercenariesStep1_" + tile.getPosition(),
                    "Mercenaries",
                    FactionEmojis.florzen));
        }

        // Ponthous
        Button oldGloryP1 = PonthousUnitHandler.getOldGlorySustainButton(p1, tile);
        if (oldGloryP1 != null) buttons.add(oldGloryP1);
        Button oldGloryP2 = PonthousUnitHandler.getOldGlorySustainButton(p2, tile);
        if (oldGloryP2 != null) buttons.add(oldGloryP2);
        Button thunderbirdProtocolP1 = PonthousTechHandler.getThunderbirdProtocolButton(game, p1, tile);
        if (thunderbirdProtocolP1 != null) buttons.add(thunderbirdProtocolP1);
        Button thunderbirdProtocolP2 = PonthousTechHandler.getThunderbirdProtocolButton(game, p2, tile);
        if (thunderbirdProtocolP2 != null) buttons.add(thunderbirdProtocolP2);

        Button impulseCoreP1 = YinImpulseCoreButtonHandler.getImpulseCoreButton(p1, tile);
        if (impulseCoreP1 != null) buttons.add(impulseCoreP1);
        Button impulseCoreP2 = YinImpulseCoreButtonHandler.getImpulseCoreButton(p2, tile);
        if (impulseCoreP2 != null) buttons.add(impulseCoreP2);

        // Aeterna Hero
        if (!tile.isHomeSystem() && p1.hasLeaderUnlocked("aeternahero")) {
            buttons.add(AeternaLeadersHandler.getGravecallButton(game, p1, tile));
        }
        if (!tile.isHomeSystem() && p2.hasLeaderUnlocked("aeternahero")) {
            buttons.add(AeternaLeadersHandler.getGravecallButton(game, p2, tile));
        }

        // Arcanum Disintegrate
        if (p1.hasTech("tharcanumpmr")) {
            buttons.addAll(
                    ArcanumPrimordialTechHandler.getDisintegrateCombatButtons(p1, p2, tile, tile.getSpaceUnitHolder()));
        }
        if (p2.hasTech("tharcanumpmr")) {
            buttons.addAll(
                    ArcanumPrimordialTechHandler.getDisintegrateCombatButtons(p2, p1, tile, tile.getSpaceUnitHolder()));
        }

        // Pieces of a Whole
        if (p1.hasAbility("pieces_of_a_whole")) {
            CrystellumAbilityHandler.addPiecesOfAWholeButton(buttons, p1, tile);
        }
        if (p2.hasAbility("pieces_of_a_whole")) {
            CrystellumAbilityHandler.addPiecesOfAWholeButton(buttons, p2, tile);
        }

        return buttons;
    }

    public static Button spaceCannonForDummyButton(Player dummy, String rollButtonId, SupportedLanguage lang) {
        return Buttons.gray(
                        dummy.dummyPlayerSpoof() + rollButtonId,
                        Msg.of("combat.spaceCannon.rollForDummy.button").with("neutral", Arg.yesNo(dummy.isNeutral())),
                        lang)
                .withEmoji(Emoji.fromFormatted(dummy.fogSafeEmoji()));
    }

    private static List<Player> spaceCannonCover(Game game, Player player1, Tile tile, String spaceOrGround) {
        if (!"space".equalsIgnoreCase(spaceOrGround)) return List.of();
        return ButtonHelper.getPlayersWithPds2Cover(player1, game, tile.getPosition());
    }

    private static int pdsImageContext(Game game, List<Player> cannonCover) {
        return game.isFowMode() || cannonCover.isEmpty() ? 0 : 1;
    }

    private static void sendGeneralCombatButtonsToThread(
            ThreadChannel threadChannel,
            Game game,
            Player player1,
            Player player2,
            Tile tile,
            String spaceOrGround,
            String unitHolderName,
            GenericInteractionCreateEvent event) {
        List<Button> buttons = getGeneralCombatButtons(game, tile.getPosition(), player1, player2, spaceOrGround);
        ScrapyardLeaderHandler.addCommanderButton(buttons, game, player1, tile, unitHolderName);
        if (!game.isFowMode()) {
            ScrapyardLeaderHandler.addCommanderButton(buttons, game, player2, tile, unitHolderName);
        }
        ScrapyardUnitHandler.addDregCombatButton(buttons, game, player1, player2, tile, "space".equals(spaceOrGround));
        if (!game.isFowMode()) {
            ScrapyardUnitHandler.addDregCombatButton(
                    buttons, game, player2, player1, tile, "space".equals(spaceOrGround));
        }
        RevenantLeadersHandler.addRevThronesHeroButton(buttons, game, player1, player2, tile, unitHolderName);
        if (!game.isFowMode()) {
            RevenantLeadersHandler.addRevThronesHeroButton(buttons, game, player2, player1, tile, unitHolderName);
        }
        if (game.isFowMode() && ButtonHelperAgents.getGloryTokenTiles(game).contains(tile)) {
            for (Player owner : game.getRealPlayers()) {
                if (owner != player1
                        && owner != player2
                        && owner.hasUnlockedBreakthrough("kjalengardbt")
                        && FoWHelper.getTilePositionsToShow(game, owner).contains(tile.getPosition())) {
                    MessageHelper.sendMessageToChannelWithButton(
                            owner.getCorrectChannel(),
                            Msg.of("combat.bannerhalls.reminder")
                                    .with("system", tile.getRepresentationForButtons(game, owner))
                                    .build(game),
                            Buttons.gray(
                                    owner.factionButtonChecker() + "readyKjalengardBannerhalls",
                                    Msg.of("combat.bannerhalls.ready.button").build(game),
                                    FactionEmojis.kjalengard));
                }
            }
        }
        if ("ground".equalsIgnoreCase(spaceOrGround)) {
            UnitHolder combatHolder = tile.getUnitHolders().get(unitHolderName);
            ValhavnLeadersHandler.addHearthCallButton(buttons, player1, tile, combatHolder);
            if (!game.isFowMode() && player2 != player1) {
                ValhavnLeadersHandler.addHearthCallButton(buttons, player2, tile, combatHolder);
            }
            TwilightsFallMonumentsButtonHandler.addGreenTfMonumentButtons(buttons, game, tile, unitHolderName);
            TwilightsFallMonumentsButtonHandler.addRedTfMonumentButtons(buttons, game, tile, unitHolderName);
            MonumentsDSButtonHandler.addDawnstarHqGroundCombatButton(buttons, game, tile, unitHolderName);
        }
        MessageHelper.sendMessageToChannelWithButtons(
                threadChannel, Msg.of("combat.thread.combatButtons").build(Lang.of(player1)), buttons);
    }

    // TODO: Break apart into: [all combats, space combat, ground combat] methods
    public static List<Button> getGeneralCombatButtons(
            Game game, String pos, Player p1, Player p2, String groundOrSpace) {
        Tile tile = game.getTileByPosition(pos);
        List<Button> buttons = new ArrayList<>();
        for (Player owner : game.getRealPlayers()) {
            if (owner.hasUnlockedBreakthrough("kjalengardbt") && (!game.isFowMode() || owner == p1)) {
                buttons.add(Buttons.gray(
                        owner.factionButtonChecker() + "readyKjalengardBannerhalls",
                        Msg.of("combat.bannerhalls.ready.button").build(game),
                        FactionEmojis.kjalengard));
            }
        }
        SupportedLanguage lang = Lang.of(p1);
        UnitHolder space = tile.getUnitHolders().get("space");
        boolean isSpaceCombat = "space".equalsIgnoreCase(groundOrSpace);
        KjalengardUnitHandler.addFlagshipButton(buttons, p1, tile);
        if (!game.isFowMode() && p2 != p1) {
            KjalengardUnitHandler.addFlagshipButton(buttons, p2, tile);
        }
        CurrentCombat currentCombat = getCurrentCombat(game);
        UnitHolder combatHolder = isSpaceCombat
                ? space
                : currentCombat != null
                                && pos.equals(currentCombat.tilePosition())
                                && currentCombat.unitHolderName() != null
                        ? tile.getUnitHolders().get(currentCombat.unitHolderName())
                        : null;
        UydaiFlagshipHandler.addCombatButton(buttons, game, tile, combatHolder, p1, p2, 0);
        boolean isGroundCombat = "ground".equalsIgnoreCase(groundOrSpace);
        if (isSpaceCombat || isGroundCombat) {
            DihmohnBreakthroughService.addCombatButton(buttons, p1, pos);
            GheminaBreakthroughService.addCombatButton(buttons, p1, pos);
            if (!game.isFowMode() && p2 != p1) {
                DihmohnBreakthroughService.addCombatButton(buttons, p2, pos);
                GheminaBreakthroughService.addCombatButton(buttons, p2, pos);
            }
        }
        if (isGroundCombat) {
            FreeSystemsTechHandler.addCovertStrikeButton(buttons, p1, p2, tile, combatHolder);
            if (!game.isFowMode() && p2 != p1) {
                FreeSystemsTechHandler.addCovertStrikeButton(buttons, p2, p1, tile, combatHolder);
            }
            CymiaeUnitHandler.addRevenantRepairButton(buttons, p1, tile, combatHolder);
            if (!game.isFowMode() && p2 != p1) {
                CymiaeUnitHandler.addRevenantRepairButton(buttons, p2, tile, combatHolder);
            }
            TnelisBreakthroughService.addCombatButton(buttons, p1, pos);
            if (!game.isFowMode() && p2 != p1) {
                TnelisBreakthroughService.addCombatButton(buttons, p2, pos);
            }
        }
        CymiaeBreakthroughService.addCombatButton(buttons, p1, pos);
        if (!game.isFowMode() && p2 != p1) {
            CymiaeBreakthroughService.addCombatButton(buttons, p2, pos);
        }

        String commanderUnitHolder = isSpaceCombat ? Constants.SPACE : null;
        if (commanderUnitHolder == null && currentCombat != null && pos.equals(currentCombat.tilePosition())) {
            commanderUnitHolder = currentCombat.unitHolderName();
        }
        if (commanderUnitHolder != null && tile.getUnitHolders().containsKey(commanderUnitHolder)) {
            ScrapyardLeaderHandler.addCommanderButton(buttons, game, p1, tile, commanderUnitHolder);
            if (!game.isFowMode()) {
                ScrapyardLeaderHandler.addCommanderButton(buttons, game, p2, tile, commanderUnitHolder);
            }
            XinCommanderHandler.addCommanderButton(buttons, game, p1, tile, commanderUnitHolder);
            if (!game.isFowMode()) {
                XinCommanderHandler.addCommanderButton(buttons, game, p2, tile, commanderUnitHolder);
            }
        }

        if (isSpaceCombat) {
            VeldyrTechHandler.addCombatButton(buttons, game, p1, p2, tile);
            if (!game.isFowMode() && p2 != p1) {
                VeldyrTechHandler.addCombatButton(buttons, game, p2, p1, tile);
            }
            TnelisTechHandler.addCombatButton(buttons, p1, tile);
            if (!game.isFowMode() && p2 != p1) {
                TnelisTechHandler.addCombatButton(buttons, p2, tile);
            }
            BeansMonumentHandler.addPlateauOfLengCombatButton(buttons, game, p1);
            if (!game.isFowMode() && p2 != p1) {
                BeansMonumentHandler.addPlateauOfLengCombatButton(buttons, game, p2);
            }
            BeansMonumentHandler.addEtherAnchorCombatButton(buttons, game, p1, tile);
            if (!game.isFowMode() && p2 != p1) {
                BeansMonumentHandler.addEtherAnchorCombatButton(buttons, game, p2, tile);
            }
            BeansRelicHandler.addAshenHourglassCombatButton(buttons, game, p1, p2, tile);
            if (!game.isFowMode()) {
                BeansRelicHandler.addAshenHourglassCombatButton(buttons, game, p2, p1, tile);
            }
            WhiteTfUnitHandler.addFlagshipButton(buttons, game, p1, p2, tile);
            WhiteTfUnitHandler.addFlagshipButton(buttons, game, p2, p1, tile);
            ChoirTechHandler.addOblivionsEchoCombatButton(buttons, game, p1, p2, tile);
            if (!game.isFowMode()) {
                ChoirTechHandler.addOblivionsEchoCombatButton(buttons, game, p2, p1, tile);
            }
        }

        if (isGroundCombat) {
            BeansMonumentHandler.addHearthHomeCombatButton(buttons, game, p1);
            if (!game.isFowMode() && p2 != p1) {
                BeansMonumentHandler.addHearthHomeCombatButton(buttons, game, p2);
            }
            ChoirUnitHandler.addElegyCombatButton(buttons, game, p1, tile);
            if (!game.isFowMode()) {
                ChoirUnitHandler.addElegyCombatButton(buttons, game, p2, tile);
            }
            CrystellumUnitHandler.addRefractumDeployButton(buttons, p1, tile);
            if (!game.isFowMode()) {
                CrystellumUnitHandler.addRefractumDeployButton(buttons, p2, tile);
            }
            if (combatHolder instanceof Planet planet) {
                BloomStrainHandler.addCarnivorousActiveButton(buttons, game, p1, planet, tile);
                if (!game.isFowMode() && p2 != p1) {
                    BloomStrainHandler.addCarnivorousActiveButton(buttons, game, p2, planet, tile);
                }
            }
            XinUnitHandler.addSentinelRepairButton(buttons, p1, tile, combatHolder);
            if (!game.isFowMode()) {
                XinUnitHandler.addSentinelRepairButton(buttons, p2, tile, combatHolder);
            }
            BlueReverieTechHelper.addAtmanWeaveSuppressorsButton(buttons, p1, tile);
            if (!game.isFowMode()) {
                BlueReverieTechHelper.addAtmanWeaveSuppressorsButton(buttons, p2, tile);
            }
        }
        if (isGroundCombat) {
            XyrixUnitHandler.addScholarsCombatButton(buttons, p1, tile);
            XyrixUnitHandler.addScholarsCombatButton(buttons, p2, tile);
            ThurvialiBreakthroughHandler.addNeurograftingReadyButtons(buttons, p1);
            if (!game.isFowMode()) {
                ThurvialiBreakthroughHandler.addNeurograftingReadyButtons(buttons, p2);
            }
        }
        BlueReverieArtifactRelicHandler.addHazardousArtifactCombatButton(buttons, p1, pos);
        if (!game.isFowMode() && p2 != p1) {
            BlueReverieArtifactRelicHandler.addHazardousArtifactCombatButton(buttons, p2, pos);
        }
        BlueReverieTechHelper.addStasisFieldGeneratorsButton(buttons, p1);
        if (!game.isFowMode()) {
            BlueReverieTechHelper.addStasisFieldGeneratorsButton(buttons, p2);
        }
        MorphaBreakthroughHandler.addMetamorphicCombatButton(buttons, game, p1);
        if (!game.isFowMode() && p2 != p1) {
            MorphaBreakthroughHandler.addMetamorphicCombatButton(buttons, game, p2);
        }
        NetrunnersTechHandler.addMimeticOverrideCombatButton(buttons, p1);
        if (!game.isFowMode() && p2 != p1) {
            NetrunnersTechHandler.addMimeticOverrideCombatButton(buttons, p2);
        }
        VaettirRootCardHandler.addHazardousRootCardButton(buttons, game, p1, tile);
        HallowedService.addRemoveHallowedTokenButton(buttons, game, tile);
        if (!game.isFowMode() && p2 != p1) {
            VaettirRootCardHandler.addHazardousRootCardButton(buttons, game, p2, tile);
        }
        if ("justPicture".equalsIgnoreCase(groundOrSpace)) {
            buttons.add(Buttons.blue(
                    "refreshViewOfSystem_" + pos + "_" + p1.getFaction() + "_" + p2.getFaction() + "_" + groundOrSpace,
                    Msg.of("combat.buttons.refreshPicture.button"),
                    lang));
            return buttons;
        }
        if (combatHolder != null) {
            NatauAbilityHandler.addAmaluunsWrathCombatButton(
                    buttons, p1, p2, tile, groundOrSpace, combatHolder.getName());
            if (!game.isFowMode() && p2 != p1) {
                NatauAbilityHandler.addAmaluunsWrathCombatButton(
                        buttons, p2, p1, tile, groundOrSpace, combatHolder.getName());
            }
        }
        TwilightsFallMonumentsButtonHandler.addYellowTfMonumentGeneralCombatButton(buttons, game, p1, tile);
        TwilightsFallMonumentsButtonHandler.addYellowTfMonumentGeneralCombatButton(buttons, game, p2, tile);
        buttons.add(Buttons.red(
                "getDamageButtons_" + pos + "_" + groundOrSpace + "combat", Msg.of("common.assignHits.button"), lang));
        if (p1.isDummy() || p1.isNpc()) {
            buttons.add(Buttons.red(
                    p1.dummyPlayerSpoof() + "getDamageButtons_" + pos + "_" + groundOrSpace + "combat",
                    Msg.of("combat.buttons.assignHitsForDummy.button"),
                    lang));
        }
        if (p2.isDummy() || p2.isNpc()) {
            buttons.add(Buttons.red(
                    p2.dummyPlayerSpoof() + "getDamageButtons_" + pos + "_" + groundOrSpace + "combat",
                    Msg.of("combat.buttons.assignHitsForDummy.button"),
                    lang));
        }
        buttons.add(Buttons.gray(
                "checkCombatACs", Msg.of("combat.buttons.checkActionCards.button"), lang, CardEmojis.getACEmoji(game)));
        buttons.add(Buttons.green("getRepairButtons_" + pos, Msg.of("combat.buttons.repairDamage.button"), lang));
        buttons.add(Buttons.blue(
                "refreshViewOfSystem_" + pos + "_" + p1.getFaction() + "_" + p2.getFaction() + "_" + groundOrSpace,
                Msg.of("combat.buttons.refreshPicture.button"),
                lang));

        if (p1.hasReadyBreakthrough("ponthousbt")) {
            buttons.add(PonthousBreakthroughHandler.getSelfDestructButton(p1, tile, groundOrSpace));
        }
        if (!game.isFowMode() && p2.hasReadyBreakthrough("ponthousbt")) {
            buttons.add(PonthousBreakthroughHandler.getSelfDestructButton(p2, tile, groundOrSpace));
        }
        AeternaPromissoryHandler.addFuneralServicesButton(game, p1, p2, tile, groundOrSpace, buttons);
        if (!game.isFowMode()) {
            AeternaPromissoryHandler.addFuneralServicesButton(game, p2, p1, tile, groundOrSpace, buttons);
        }
        OblivionTechHandler.addOblivionCannonButton(buttons, game, p1, p2, tile, isSpaceCombat);
        if (!game.isFowMode()) {
            OblivionTechHandler.addOblivionCannonButton(buttons, game, p2, p1, tile, isSpaceCombat);
        }
        RevenantLeadersHandler.addRevKryxosHeroButton(buttons, game, p1, p2, tile, isSpaceCombat);
        if (!game.isFowMode()) {
            RevenantLeadersHandler.addRevKryxosHeroButton(buttons, game, p2, p1, tile, isSpaceCombat);
        }
        ChoirLeadersHandler.addFuneralProcessionButton(buttons, game, p1, p2, tile, isSpaceCombat);
        if (!game.isFowMode()) {
            ChoirLeadersHandler.addFuneralProcessionButton(buttons, game, p2, p1, tile, isSpaceCombat);
        }
        checkAndAddIncomprehensibleFormButton(game, p1, p2, isSpaceCombat, tile, buttons);

        if (p1.hasTechReady("sc") || (!game.isFowMode() && p2.hasTechReady("sc"))) {
            if (p1.hasTechReady("sc")) {
                buttons.add(Buttons.green(
                        p1.factionButtonChecker() + "applytempcombatmod__" + "tech" + "__" + "sc",
                        Msg.of("combat.buttons.supercharge.button"),
                        lang,
                        FactionEmojis.Naaz));
            }
            if (!game.isFowMode() && p2.hasTechReady("sc")) {
                buttons.add(Buttons.green(
                        p2.factionButtonChecker() + "applytempcombatmod__" + "tech" + "__" + "sc",
                        Msg.of("combat.buttons.supercharge.button"),
                        lang,
                        FactionEmojis.Naaz));
            }
        }
        if (p1.hasTechReady("aobrynfolkrg") || (!game.isFowMode() && p2.hasTechReady("aobrynfolkrg"))) {
            if (p1.hasTechReady("aobrynfolkrg")) {
                buttons.add(Buttons.red(
                        p1.factionButtonChecker() + "exhaustTech_aobrynfolkrg",
                        "Use Roar of the Gjallarhorn",
                        FactionEmojis.brynfolk));
            }
            if (!game.isFowMode() && p2.hasTechReady("aobrynfolkrg")) {
                buttons.add(Buttons.red(
                        p2.factionButtonChecker() + "exhaustTech_aobrynfolkrg",
                        "Use Roar of the Gjallarhorn",
                        FactionEmojis.brynfolk));
            }
        }
        checkAndAddSubatomicButton(game, p1, isSpaceCombat, tile, buttons);
        checkAndAddSubatomicButton(game, p2, isSpaceCombat, tile, buttons);

        checkAndAddFractalPlatingButton(game, p1, isSpaceCombat, tile, buttons);
        checkAndAddFractalPlatingButton(game, p2, isSpaceCombat, tile, buttons);

        for (Player agentHolder : game.getRealPlayers()) {
            String factionChecker = "FFCC_" + agentHolder.getFaction() + "_";

            if ((!game.isFowMode() || agentHolder == p1) && agentHolder.hasUnexhaustedLeader("thronesagent")) {
                buttons.add(ThronesAgent.button(agentHolder));
            }
            if ((!game.isFowMode() || agentHolder == p1) && agentHolder.hasUnexhaustedLeader("titansagent")) {
                buttons.add(ExhaustOnlyAgents.TITANS.button(agentHolder));
            }
            if ((!game.isFowMode() || agentHolder == p1) && agentHolder.hasRelicReady("heartofixth")) {
                buttons.add(Buttons.blue(
                        factionChecker + "exhaustRelic_heartofixth",
                        Msg.of("explore.relic.heartOfIxth.exhaust.button"),
                        lang,
                        agentHolder.getFactionEmoji()));
            }
            if ((!game.isFowMode() || agentHolder == p1) && agentHolder.hasUnexhaustedLeader("gheminaagent")) {
                buttons.add(GheminaAgent.button(agentHolder, tile, groundOrSpace, p1, p2));
            }

            if ((!game.isFowMode() || agentHolder == p1) && agentHolder.hasUnexhaustedLeader("kjalengardagent")) {
                buttons.add(KjalengardAgent.button(agentHolder));
            }

            if ((!game.isFowMode() || agentHolder == p1)
                    && agentHolder.hasUnexhaustedLeader("solagent")
                    && isGroundCombat) {
                buttons.add(Buttons.gray(
                        factionChecker + "getAgentSelection_solagent",
                        useAgentLabel(
                                agentHolder,
                                lang.isEnglish()
                                        ? "Sol Agent"
                                        : Mapper.getLeader("solagent").localizedName(lang)),
                        lang,
                        FactionEmojis.Sol));
            }
            if ((!game.isFowMode() || agentHolder == p1) && agentHolder.hasUnexhaustedLeader("bastionagent")) {
                buttons.add(Buttons.gray(
                        factionChecker + "getAgentSelection_bastionagent",
                        useAgentLabel(
                                agentHolder,
                                lang.isEnglish()
                                        ? "Bastion Agent"
                                        : Mapper.getLeader("bastionagent").localizedName(lang)),
                        lang,
                        FactionEmojis.Bastion));
            }
            if ((!game.isFowMode() || agentHolder == p1) && agentHolder.hasUnexhaustedLeader("valdyrjuragent")) {
                buttons.add(Buttons.gray(
                        factionChecker + "getAgentSelection_valdyrjuragent",
                        "Use " + (agentHolder.hasUnexhaustedLeader("yssarilagent") ? "Clever Clever " : "")
                                + "Valdyrjur Agent",
                        FactionEmojis.valdyrjur));
            }

            if ((!game.isFowMode() || agentHolder == p1) && agentHolder.hasUnexhaustedLeader("valiantagent")) {
                buttons.add(Buttons.gray(
                        factionChecker + "getAgentSelection_valiantagent",
                        useAgentLabel(agentHolder, "Valiant Genome"),
                        lang,
                        FactionEmojis.Bastion));
            }
            if ((!game.isFowMode() || agentHolder == p1) && agentHolder.hasUnexhaustedLeader("tknovavaliantagent")) {
                buttons.add(Buttons.gray(
                        factionChecker + "getAgentSelection_tknovavaliantagent",
                        "Use " + (agentHolder.hasUnexhaustedLeader("yssarilagent") ? "Clever Clever " : "")
                                + "Valiant Genome",
                        FactionEmojis.Bastion));
            }
            if ((!game.isFowMode() || agentHolder == p1)
                    && agentHolder.hasUnexhaustedLeader(HumanGenome.ID)
                    && isGroundCombat) {
                buttons.add(Buttons.gray(
                        factionChecker + "getAgentSelection_" + HumanGenome.ID,
                        useAgentLabel(agentHolder, "Human Genome"),
                        lang,
                        FactionEmojis.Sol));
            }
            if ((!game.isFowMode() || agentHolder == p1)
                    && agentHolder.hasUnexhaustedLeader(AristocraticGenome.ID)
                    && "space".equalsIgnoreCase(groundOrSpace)) {
                buttons.add(Buttons.gray(
                        factionChecker + "getAgentSelection_" + AristocraticGenome.ID,
                        useAgentLabel(agentHolder, "Aristocratic Genome"),
                        lang,
                        FactionEmojis.Letnev));
            }
            if ((!game.isFowMode() || agentHolder == p1) && agentHolder.hasUnexhaustedLeader("obsidianagent")) {
                buttons.add(Buttons.gray(
                        factionChecker + "getAgentSelection_obsidianagent",
                        useAgentLabel(
                                agentHolder,
                                lang.isEnglish()
                                        ? "Obsidian Agent"
                                        : Mapper.getLeader("obsidianagent").localizedName(lang)),
                        lang,
                        FactionEmojis.Obsidian));
            }

            if ((!game.isFowMode() || agentHolder == p1)
                    && agentHolder.hasUnexhaustedLeader("kyroagent")
                    && isGroundCombat) {
                buttons.add(Buttons.gray(
                        factionChecker + "getAgentSelection_kyroagent",
                        "Use " + (agentHolder.hasUnexhaustedLeader("yssarilagent") ? "Clever Clever " : "")
                                + "Kyro Agent",
                        FactionEmojis.kyro));
            }

            if ((!game.isFowMode() || agentHolder == p1)
                    && agentHolder.hasUnexhaustedLeader("letnevagent")
                    && "space".equalsIgnoreCase(groundOrSpace)) {
                buttons.add(Buttons.gray(
                        factionChecker + "getAgentSelection_letnevagent",
                        useAgentLabel(
                                agentHolder,
                                lang.isEnglish()
                                        ? "Letnev Agent"
                                        : Mapper.getLeader("letnevagent").localizedName(lang)),
                        lang,
                        FactionEmojis.Letnev));
            }
            if ((!game.isFowMode() || agentHolder == p1)
                    && agentHolder.ownsPromissoryNote("war_funding")
                    && "space".equalsIgnoreCase(groundOrSpace)) {
                buttons.add(Buttons.gray(
                        "resolveWarfunding", Msg.of("combat.buttons.warFunding.button"), lang, FactionEmojis.Letnev));
            }
            if ((!game.isFowMode() || agentHolder == p1)
                    && agentHolder.hasUnexhaustedLeader("xanagent")
                    && "space".equalsIgnoreCase(groundOrSpace)) {
                buttons.add(Buttons.gray(
                        factionChecker + "getAgentSelection_xanagent",
                        "Use " + (agentHolder.hasUnexhaustedLeader("yssarilagent") ? "Clever Clever " : "")
                                + "Noro Weba",
                        FactionEmojis.xan));
            }

            if ((!game.isFowMode() || agentHolder == p1) && agentHolder.hasUnexhaustedLeader("nomadagentthundarian")) {
                buttons.add(ExhaustOnlyAgents.THUNDARIAN.button(agentHolder));
            }
            // TODO: Franken: with two flagships, should every flagship tile count here, not only getFirst()?
            List<Tile> flagshipTile =
                    CheckUnitContainmentService.getTilesContainingPlayersUnits(game, agentHolder, UnitType.Flagship);
            if ((!game.isFowMode() || agentHolder == p1)
                    && agentHolder.hasUnit("empyrean_flagship")
                    && !flagshipTile.isEmpty()
                    && Adjacency.of(game, agentHolder)
                            .isAdjacent(flagshipTile.getFirst().getPosition(), pos)) {
                buttons.add(Buttons.gray(
                        factionChecker + "empyreanFlagshipAbilityStep1_" + pos,
                        Msg.of("combat.buttons.empyreanFlagship.button"),
                        lang,
                        agentHolder.getFactionEmojiOrColor()));
            }

            if ((!game.isFowMode() || agentHolder == p1)
                    && (isSpaceCombat || !game.isTwilightsFallMode())
                    && agentHolder.hasUnexhaustedLeader("yinagent")) {
                buttons.add(YinAgent.offerButton(agentHolder, pos));
            }

            SplittingGenome.combatOffer(game, agentHolder, p1, pos).ifPresent(buttons::add);

            if ((!game.isFowMode() || agentHolder == p1)
                    && (isSpaceCombat || !game.isTwilightsFallMode())
                    && agentHolder.hasUnexhaustedLeader("ponthousagent")) {
                buttons.add(PonthousAgent.button(agentHolder, tile));
            }
            if ((!game.isFowMode() || agentHolder == p1)
                    && ButtonHelper.doesPlayerHaveFSHere("mirveda_flagship", agentHolder, tile)
                    && isSpaceCombat) {
                buttons.add(Buttons.gray(
                        factionChecker + "mirvedaFS_" + pos,
                        Msg.of("combat.extra.fighter.button"),
                        lang,
                        FactionEmojis.mirveda));
            }
            if ((!game.isFowMode() || agentHolder == p1)
                    && ButtonHelper.doesPlayerHaveFSHere("belkosea_flagship", agentHolder, tile)
                    && isSpaceCombat) {
                buttons.add(Buttons.gray(
                        factionChecker + "becomeDamaged_" + pos + "_flagship",
                        Msg.of("combat.extra.damage.button"),
                        lang,
                        FactionEmojis.belkosea));
            }
            if ((!game.isFowMode() || agentHolder == p1)
                    && ButtonHelper.doesPlayerHaveFSHere("kortali_flagship", agentHolder, tile)
                    && isSpaceCombat) {
                buttons.add(Buttons.gray(
                        factionChecker + "becomeDamaged_" + pos + "_flagship",
                        Msg.of("combat.extra.damageWin.button"),
                        lang,
                        FactionEmojis.kortali));
            }
        }

        // Exo 2s
        if ("space".equalsIgnoreCase(groundOrSpace) && !game.isFowMode()) {
            if ((tile.getSpaceUnitHolder().getUnitCount(Units.UnitType.Dreadnought, p1.getColor()) > 0
                            && (p1.hasTech("exo2") || p1.hasUnit("tf-exotrireme")))
                    || (tile.getSpaceUnitHolder().getUnitCount(Units.UnitType.Dreadnought, p2.getColor()) > 0
                            && (p2.hasTech("exo2") || p2.hasUnit("tf-exotrireme")))) {
                buttons.add(Buttons.blue(
                        "assCannonNDihmohn_exo_" + tile.getPosition(),
                        Msg.of("combat.buttons.exotrireme.button"),
                        lang,
                        FactionEmojis.Sardakk));
            }
        }
        if ("space".equalsIgnoreCase(groundOrSpace)) {
            if (p1.hasUnlockedBreakthrough("letnevbt")) {
                buttons.add(Buttons.blue(
                        p1.factionButtonChecker() + "assignGravleash_" + tile.getPosition(),
                        Msg.of("combat.buttons.gravleash.button"),
                        lang,
                        FactionEmojis.Letnev));
            }
            if (p2.hasUnlockedBreakthrough("letnevbt") && !game.isFowMode()) {
                buttons.add(Buttons.blue(
                        p2.factionButtonChecker() + "assignGravleash_" + tile.getPosition(),
                        Msg.of("combat.buttons.gravleash.button"),
                        lang,
                        FactionEmojis.Letnev));
            }
        }
        if (p1.hasUnlockedBreakthrough("sardakkbt")) {
            buttons.add(Buttons.gray(
                    p1.factionButtonChecker() + "sardakkbtRes",
                    Msg.of("combat.buttons.sardakkBreakthrough.button"),
                    lang,
                    FactionEmojis.Sardakk));
        }
        if (p1.hasUnit("pinktf_mech")
                && isGroundCombat
                && ButtonHelper.getTilesOfPlayersSpecificUnits(game, p1, UnitType.Mech)
                        .contains(tile)) {
            buttons.add(Buttons.gray(
                    p1.factionButtonChecker() + "drawSingularNewSpliceCard_units_pinktfmech",
                    Msg.of("combat.extra.upgrade.button"),
                    lang,
                    FactionEmojis.pinktf));
        }

        if (p1.hasUnit("orangetf_mech")
                && isGroundCombat
                && ButtonHelper.getTilesOfPlayersSpecificUnits(game, p1, UnitType.Mech)
                        .contains(tile)
                && p1.getStrategicCC() > 0) {
            buttons.add(Buttons.gray(
                    p1.factionButtonChecker() + "orangeTFMechRepair",
                    Msg.of("combat.extra.repair.button"),
                    lang,
                    FactionEmojis.orangetf));
        }

        if (p2.hasUnit("orangetf_mech")
                && isGroundCombat
                && ButtonHelper.getTilesOfPlayersSpecificUnits(game, p2, UnitType.Mech)
                        .contains(tile)
                && p2.getStrategicCC() > 0
                && !game.isFowMode()) {
            buttons.add(Buttons.gray(
                    p2.factionButtonChecker() + "orangeTFMechRepair",
                    Msg.of("combat.extra.repair.button"),
                    lang,
                    FactionEmojis.orangetf));
        }

        if (p2.hasUnlockedBreakthrough("sardakkbt") && !game.isFowMode()) {
            buttons.add(Buttons.gray(
                    p2.factionButtonChecker() + "sardakkbtRes",
                    Msg.of("combat.buttons.sardakkBreakthrough.button"),
                    lang,
                    FactionEmojis.Sardakk));
        }
        if (p2.hasUnit("pinktf_mech")
                && isGroundCombat
                && !game.isFowMode()
                && ButtonHelper.getTilesOfPlayersSpecificUnits(game, p2, UnitType.Mech)
                        .contains(tile)) {
            buttons.add(Buttons.gray(
                    p2.factionButtonChecker() + "drawSingularNewSpliceCard_units_pinktfmech",
                    Msg.of("combat.extra.upgrade.button"),
                    lang,
                    FactionEmojis.pinktf));
        }
        if (p1.hasAbility("data_recovery") && p1 != game.getActivePlayer()) {
            buttons.add(Buttons.gray(
                    p1.factionButtonChecker() + "dataRecovery_" + p2.getColor(),
                    Msg.of("combat.extra.control.button"),
                    lang,
                    FactionEmojis.qhet));
        }
        if (p2.hasAbility("data_recovery") && p2 != game.getActivePlayer()) {
            buttons.add(Buttons.gray(
                    p2.factionButtonChecker() + "dataRecovery_" + p1.getColor(),
                    Msg.of("combat.extra.control.button"),
                    lang,
                    FactionEmojis.qhet));
        }
        if ((p2.hasUnexhaustedLeader("kortaliagent"))
                && !game.isFowMode()
                && isGroundCombat
                && !p1.getFragments().isEmpty()) {
            buttons.add(KortaliAgent.button(p2, p1));
        }
        if (p1.hasUnexhaustedLeader("kortaliagent")
                && isGroundCombat
                && !p2.getFragments().isEmpty()) {
            buttons.add(KortaliAgent.button(p1, p2));
        }

        if ((p2.hasAbility("glory")) && !game.isFowMode()) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            if (!ButtonHelperAgents.getGloryTokensLeft(game).isEmpty()) {
                buttons.add(Buttons.gray(
                        factionChecker + "placeGlory_" + pos,
                        Msg.of("combat.extra.glory.button"),
                        lang,
                        FactionEmojis.kjalengard));
            } else {
                buttons.add(Buttons.gray(
                        factionChecker + "moveGloryStart_" + pos,
                        Msg.of("combat.extra.moveGlory.button"),
                        lang,
                        FactionEmojis.kjalengard));
            }
            if (p2.getStrategicCC() > 0) {
                buttons.add(Buttons.gray(
                        factionChecker + "gloryTech",
                        Msg.of("combat.extra.research.button"),
                        lang,
                        FactionEmojis.kjalengard));
            }
        }
        if (p1.hasAbility("glory")) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            if (!ButtonHelperAgents.getGloryTokensLeft(game).isEmpty()) {
                buttons.add(Buttons.gray(
                        factionChecker + "placeGlory_" + pos,
                        Msg.of("combat.extra.glory.button"),
                        lang,
                        FactionEmojis.kjalengard));
            } else {
                buttons.add(Buttons.gray(
                        factionChecker + "moveGloryStart_" + pos,
                        Msg.of("combat.extra.moveGlory.button"),
                        lang,
                        FactionEmojis.kjalengard));
            }
            if (p1.getStrategicCC() > 0) {
                buttons.add(Buttons.gray(
                        factionChecker + "gloryTech",
                        Msg.of("combat.extra.research.button"),
                        lang,
                        FactionEmojis.kjalengard));
            }
        }
        if ((p2 == game.getActivePlayer() && p2.hasAbility("pride")) && !game.isFowMode()) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "resolvePride_" + p1.getFaction(),
                    Msg.of("combat.extra.pride.button"),
                    lang,
                    FactionEmojis.toldar));
        }
        if ((p1 == game.getActivePlayer() && p1.hasAbility("pride"))) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "resolvePride_" + p2.getFaction(),
                    Msg.of("combat.extra.pride.button"),
                    lang,
                    FactionEmojis.toldar));
        }

        if ((p2.hasAbility("collateralized_loans"))
                && !game.isFowMode()
                && p2.getDebtTokenCount(p1.getColor(), Constants.VADEN_DEBT_POOL) > 0
                && "space".equalsIgnoreCase(groundOrSpace)) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "collateralizedLoans_" + pos + "_" + p1.getFaction(),
                    "Collateralized Loans",
                    FactionEmojis.vaden));
        }
        if ((p1.hasAbility("collateralized_loans"))
                && p1.getDebtTokenCount(p2.getColor(), Constants.VADEN_DEBT_POOL) > 0
                && "space".equalsIgnoreCase(groundOrSpace)) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "collateralizedLoans_" + pos + "_" + p2.getFaction(),
                    "Collateralized Loans",
                    FactionEmojis.vaden));
        }

        if ((game.playerHasLeaderUnlockedOrAlliance(p1, "belkoseacommander")
                        || (!game.isFowMode() && game.playerHasLeaderUnlockedOrAlliance(p2, "belkoseacommander")))
                && isSpaceCombat) {
            buttons.add(Buttons.gray(
                    "combatRoll_" + tile.getPosition() + "_space_afb",
                    Msg.of("combat.afb.roll.button"),
                    lang,
                    FactionEmojis.belkosea));
        }
        if (p2.hasAbility("necrophage") && !game.isFowMode()) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.gray(factionChecker + "offerNecrophage", "Necrophage", FactionEmojis.mykomentori));
        }
        if (p1.hasAbility("necrophage")) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.gray(factionChecker + "offerNecrophage", "Necrophage", FactionEmojis.mykomentori));
        }

        if (p2.getPromissoryNotesInPlayArea().contains("dspntold")
                && !game.isFowMode()
                && p2.getTotalVictoryPoints() < p1.getTotalVictoryPoints()) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "toldarPN",
                    Msg.of("combat.extra.commodities.button"),
                    lang,
                    FactionEmojis.toldar));
        }
        if (p1.getPromissoryNotesInPlayArea().contains("dspntold")
                && p1.getTotalVictoryPoints() < p2.getTotalVictoryPoints()) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "toldarPN",
                    Msg.of("combat.extra.commodities.button"),
                    lang,
                    FactionEmojis.toldar));
        }

        if (game.isMonumentsMode()) {
            Player monumentOwner = MonumentsService.getMonumentOwner(game, "toldar_monumentdishonor");
            if (MonumentsService.isMonumentOnBoard(game, monumentOwner, "toldar_monumentdishonor")
                    && tile == MonumentsService.getMonumentTile(game, monumentOwner, "toldar_monumentdishonor")) {
                buttons.add(
                        Buttons.gray("non_sc_draw_so", Msg.of("combat.extra.draw.button"), lang, FactionEmojis.toldar));
            }
        }

        if (p2.hasRelicReady("superweaponcaled") && ButtonHelperAbilities.canUseCaled(game, p2) && !game.isFowMode()) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "exhaustSuperweapon_caled_" + tile.getPosition(),
                    Msg.of("combat.extra.caled.button"),
                    lang,
                    FactionEmojis.belkosea));
        }
        if (p1.hasRelicReady("superweaponcaled") && ButtonHelperAbilities.canUseCaled(game, p1)) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "exhaustSuperweapon_caled_" + tile.getPosition(),
                    Msg.of("combat.extra.caled.button"),
                    lang,
                    FactionEmojis.belkosea));
        }
        Button p2ArmageddonProjectCaled = MonumentsBRButtonHandler.getArmageddonProjectCaledButton(game, p2, tile);
        if (!game.isFowMode() && p2ArmageddonProjectCaled != null) {
            buttons.add(p2ArmageddonProjectCaled);
        }
        Button p1ArmageddonProjectCaled = MonumentsBRButtonHandler.getArmageddonProjectCaledButton(game, p1, tile);
        if (p1ArmageddonProjectCaled != null) {
            buttons.add(p1ArmageddonProjectCaled);
        }

        boolean hasDevotionShips = space != null
                && (space.getUnitCount(Units.UnitType.Destroyer, p2) > 0
                        || space.getUnitCount(Units.UnitType.Cruiser, p2) > 0);
        if (p2.hasAbility("devotion") && !game.isFowMode() && isSpaceCombat && hasDevotionShips) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "startDevotion_" + tile.getPosition(),
                    Msg.of("combat.buttons.devotion.button"),
                    lang,
                    FactionEmojis.Yin));
        }
        hasDevotionShips = space != null
                && (space.getUnitCount(Units.UnitType.Destroyer, p1) > 0
                        || space.getUnitCount(Units.UnitType.Cruiser, p1) > 0);
        if (p1.hasAbility("devotion") && isSpaceCombat && hasDevotionShips) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "startDevotion_" + tile.getPosition(),
                    Msg.of("combat.buttons.devotion.button"),
                    lang,
                    FactionEmojis.Yin));
        }

        if (isSpaceCombat && game.playerHasLeaderUnlockedOrAlliance(p2, "mykomentoricommander") && !game.isFowMode()) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "resolveMykoCommander",
                    Msg.of("combat.extra.spend.button"),
                    lang,
                    FactionEmojis.mykomentori));
        }
        if (isSpaceCombat && game.playerHasLeaderUnlockedOrAlliance(p1, "mykomentoricommander")) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "resolveMykoCommander",
                    Msg.of("combat.extra.spend.button"),
                    lang,
                    FactionEmojis.mykomentori));
        }

        if (isSpaceCombat && p2.hasAbility("munitions") && !game.isFowMode()) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "munitionsReserves",
                    Msg.of("combat.buttons.munitionsReserves.button"),
                    lang,
                    FactionEmojis.Letnev));
        }
        if (isSpaceCombat && p1.hasAbility("munitions")) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "munitionsReserves",
                    Msg.of("combat.buttons.munitionsReserves.button"),
                    lang,
                    FactionEmojis.Letnev));
        }

        if (!game.isFowMode()) {
            ToldarTechHandler.addVirTrainingButton(buttons, p2);
        }
        ToldarTechHandler.addVirTrainingButton(buttons, p1);
        ToldarTechHandler.addFogExhaustVirTrainingButton(buttons, game, p1);
        if (p2.hasTech("dsvadey") && !game.isFowMode()) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "vadenYellowTechUse_" + p1.getColor(),
                    Msg.of("combat.extra.hit.button"),
                    lang,
                    FactionEmojis.vaden));
        }
        if (p1.hasTech("dsvadey")) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "vadenYellowTechUse_" + p2.getColor(),
                    Msg.of("combat.extra.hit.button"),
                    lang,
                    FactionEmojis.vaden));
        }
        if (p2.hasTechReady("dsvadey") && !game.isFowMode()) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "exhaustTech_dsvadey",
                    Msg.of("combat.extra.sustain.button"),
                    lang,
                    FactionEmojis.vaden));
        }
        if (p1.hasTechReady("dsvadey")) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "exhaustTech_dsvadey",
                    Msg.of("combat.extra.sustain.button"),
                    lang,
                    FactionEmojis.vaden));
        }

        if (isSpaceCombat && ButtonHelper.doesPlayerHaveFSHere("mykomentori_flagship", p2, tile) && !game.isFowMode()) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "gain_1_comms_stay",
                    Msg.of("combat.extra.commodity.button"),
                    lang,
                    FactionEmojis.mykomentori));
        }
        if (isSpaceCombat && ButtonHelper.doesPlayerHaveFSHere("mykomentori_flagship", p1, tile)) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "gain_1_comms_stay",
                    Msg.of("combat.extra.commodity.button"),
                    lang,
                    FactionEmojis.mykomentori));
        }

        if ((ButtonHelper.doesPlayerHaveFSHere("sigma_sol_flagship_1", p2, tile)
                        || ButtonHelper.doesPlayerHaveFSHere("sigma_sol_flagship_2", p2, tile))
                && !game.isFowMode()) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            String tp = tile.getPosition();
            buttons.add(Buttons.blue(
                    factionChecker + "placeOneNDone_skipbuild_ff_space" + tp,
                    Msg.of("combat.extra.sol.button"),
                    lang,
                    FactionEmojis.Sol));
            for (Planet planet : tile.getPlanetUnitHolders()) {
                String pp = planet.getName();
                Button inf2Button = Buttons.green(
                        factionChecker + "placeOneNDone_skipbuild_gf_" + pp,
                        Msg.of("combat.extra.infantry.button").with("planet", Helper.getPlanetRepresentation(pp, game)),
                        lang,
                        FactionEmojis.Sol);
                buttons.add(inf2Button);
            }
        }
        if ((ButtonHelper.doesPlayerHaveFSHere("sigma_sol_flagship_1", p1, tile)
                        || ButtonHelper.doesPlayerHaveFSHere("sigma_sol_flagship_2", p1, tile))
                && !game.isFowMode()) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            String tp = tile.getPosition();
            buttons.add(Buttons.blue(
                    factionChecker + "placeOneNDone_skipbuild_ff_space" + tp,
                    Msg.of("combat.extra.sol.button"),
                    lang,
                    FactionEmojis.Sol));
            for (Planet planet : tile.getPlanetUnitHolders()) {
                String pp = planet.getName();
                buttons.add(Buttons.green(
                        factionChecker + "placeOneNDone_skipbuild_gf_" + pp,
                        Msg.of("combat.extra.infantry.button").with("planet", Helper.getPlanetRepresentation(pp, game)),
                        lang,
                        FactionEmojis.Sol));
            }
        }

        if (isSpaceCombat) {
            buttons.add(Buttons.gray("announceARetreat", Msg.of("combat.buttons.announceRetreat.button"), lang));
            buttons.add(Buttons.red("retreat_" + pos, Msg.of("combat.buttons.retreat.button"), lang));
        }

        if (!game.isFowMode()) {
            buttons.add(Buttons.gray(
                    "announceReadyForDice_" + p1.getColor() + "_" + p2.getColor(),
                    Msg.of("combat.buttons.readyForDice.button"),
                    lang));
        }
        if (isSpaceCombat) {
            Consumer<Player> addForesightButton = (player) -> {
                if (player.hasAbility("foresight") && (player.getStrategicCC() > 0 || game.isTwilightsFallMode())) {
                    buttons.add(Buttons.red(
                            player.factionButtonChecker() + "retreat_" + pos + "_foresight",
                            Msg.of("combat.buttons.foresight.button"),
                            lang,
                            FactionEmojis.Naalu));
                }
            };
            if (!game.isFowMode()) {
                addForesightButton.accept(p2);
            }
            addForesightButton.accept(p1);

            Consumer<Player> addRalnelCommanderButton = (player) -> {
                if (game.playerHasLeaderUnlockedOrAlliance(player, "ralnelcommander")
                        && !ButtonHelperModifyUnits.getRetreatSystemButtons(
                                        player, game, game.getActiveSystem(), false, false)
                                .isEmpty()) {
                    buttons.add(Buttons.red(
                            player.factionButtonChecker() + "ralnelCommander_" + pos,
                            Msg.of("combat.buttons.ralnelCommander.button"),
                            lang,
                            FactionEmojis.Ralnel));
                }
            };
            if (!game.isFowMode()) {
                addRalnelCommanderButton.accept(p2);
            }
            addRalnelCommanderButton.accept(p1);

            Consumer<Player> addGheminaButton = (player) -> {
                if (player.hasReadyBreakthrough("gheminabt")) {
                    buttons.add(Buttons.red(
                            "retreat_" + pos + "_gheminabt",
                            Msg.of("combat.extra.retreat.button"),
                            lang,
                            FactionEmojis.ghemina));
                }
            };
            if (!game.isFowMode()) {
                addGheminaButton.accept(p2);
            }
            addGheminaButton.accept(p1);
        }
        if (p1.hasLeaderUnlocked("keleresherokuuasi")
                && isSpaceCombat
                && ButtonHelper.doesPlayerOwnAPlanetInThisSystem(tile, p1, game)) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "purgeKeleresAHero",
                    Msg.of("combat.buttons.keleresHero.button"),
                    lang,
                    FactionEmojis.Keleres));
        }
        if (p2.hasLeaderUnlocked("keleresherokuuasi")
                && !game.isFowMode()
                && isSpaceCombat
                && ButtonHelper.doesPlayerOwnAPlanetInThisSystem(tile, p2, game)) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "purgeKeleresAHero",
                    Msg.of("combat.buttons.keleresHero.button"),
                    lang,
                    FactionEmojis.Keleres));
        }

        if (p1.hasLeaderUnlocked("dihmohnhero") && isSpaceCombat) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "purgeDihmohnHero",
                    Msg.of("combat.extra.purgeDih.button"),
                    lang,
                    FactionEmojis.dihmohn));
        }
        if (p2.hasLeaderUnlocked("dihmohnhero") && !game.isFowMode() && isSpaceCombat) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "purgeDihmohnHero",
                    Msg.of("combat.extra.purgeDih.button"),
                    lang,
                    FactionEmojis.dihmohn));
        }

        if (p1.hasLeaderUnlocked("kortalihero")) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "purgeKortaliHero_" + p2.getFaction(),
                    Msg.of("combat.extra.purgeKortali.button"),
                    lang,
                    FactionEmojis.kortali));
        }
        if (p2.hasLeaderUnlocked("kortalihero") && !game.isFowMode()) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "purgeKortaliHero_" + p1.getFaction(),
                    Msg.of("combat.extra.purgeKortali.button"),
                    lang,
                    FactionEmojis.kortali));
        }

        if ((p1.hasLeaderUnlocked("redcreusshero") || p1.hasLeaderUnlocked("crimsonhero")) && isSpaceCombat) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "purgeRedCreussHero_" + tile.getPosition(),
                    Msg.of("combat.buttons.rebellionHero.button"),
                    lang,
                    FactionEmojis.Crimson));
        }
        if ((p2.hasLeaderUnlocked("redcreusshero") || p2.hasLeaderUnlocked("crimsonhero"))
                && !game.isFowMode()
                && isSpaceCombat) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "purgeRedCreussHero_" + tile.getPosition(),
                    Msg.of("combat.buttons.rebellionHero.button"),
                    lang,
                    FactionEmojis.Crimson));
        }
        if (p1.hasLeaderUnlocked("arvaxihero") && isSpaceCombat) {
            buttons.add(ArvaxiLeaderHandler.getPurgeHeroButton(p1, tile.getPosition()));
        }
        if (p2.hasLeaderUnlocked("arvaxihero") && !game.isFowMode() && isSpaceCombat) {
            buttons.add(ArvaxiLeaderHandler.getPurgeHeroButton(p2, tile.getPosition()));
        }
        if (p1.hasLeaderUnlocked("bastionhero")) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "purgeBastionHero_" + tile.getPosition(),
                    Msg.of("combat.buttons.bastionHero.button"),
                    lang,
                    FactionEmojis.Bastion));
        }
        if (p2.hasLeaderUnlocked("bastionhero") && !game.isFowMode()) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "purgeBastionHero_" + tile.getPosition(),
                    Msg.of("combat.buttons.bastionHero.button"),
                    lang,
                    FactionEmojis.Bastion));
        }

        // Aeterna
        if (game.playerHasLeaderUnlockedOrAlliance(p1, "aeternacommander")
                && !AeternaLeadersHandler.hasUsedAeternaCommanderThisAction(game, p1)) {
            buttons.add(Buttons.gray(
                    p1.factionButtonChecker() + "gainAeternaCCOnLoss",
                    Msg.of("combat.extra.loss.button"),
                    lang,
                    FactionEmojis.aeterna));
        }
        if (!game.isFowMode()
                && game.playerHasLeaderUnlockedOrAlliance(p2, "aeternacommander")
                && !AeternaLeadersHandler.hasUsedAeternaCommanderThisAction(game, p2)) {
            buttons.add(Buttons.gray(
                    p2.factionButtonChecker() + "gainAeternaCCOnLoss",
                    Msg.of("combat.extra.loss.button"),
                    lang,
                    FactionEmojis.aeterna));
        }

        // Veylor Flagship
        if ((p1.ownsUnit("veylor_flagship") && ButtonHelper.doesPlayerHaveFSHere("veylor_flagship", p1, tile))
                || (!game.isFowMode()
                        && p2.ownsUnit("veylor_flagship")
                        && ButtonHelper.doesPlayerHaveFSHere("veylor_flagship", p2, tile))) {
            buttons.add(Buttons.gray(
                    "assCannonNDihmohn_silentEdict_" + tile.getPosition(),
                    Msg.of("combat.extra.silent.button"),
                    lang,
                    FactionEmojis.veylor));
        }

        if (game.isLiberationC4Mode()) {
            if ("c41".equalsIgnoreCase(tile.getTileID())) {
                Player sol = game.getPlayerFromColorOrFaction("sol");
                Player xxcha = game.getPlayerFromColorOrFaction("xxcha");
                if (sol == p1 || sol == p2 || xxcha == p1 || xxcha == p2) {
                    if (xxcha.hasLeaderUnlocked("orlandohero")) {
                        buttons.add(Buttons.gray(
                                xxcha.factionButtonChecker() + "purgeOrlandoHero_" + tile.getPosition(),
                                Msg.of("combat.extra.purgeOrlando.button"),
                                lang,
                                FactionEmojis.Xxcha));
                    }
                }
            }
            if (!game.hasCustomPO(CustomObjective.CONTROL_ORDINIAN)) {
                Player nekro = game.getPlayerFromColorOrFaction("nekro");
                if (nekro == p1 || nekro == p2) {
                    Integer value = game.revealedIndex(CustomObjective.LIBERATE_ORDINIAN);
                    if (value != null) {
                        buttons.add(Buttons.gray(
                                Constants.PO_SCORING + value,
                                "Score " + CustomObjective.LIBERATE_ORDINIAN.legacyName() + " (Win Against Nekro)"));
                    }
                }
            }
        }

        if (ButtonHelper.getTilesOfUnitsWithBombard(p1, game).contains(tile)
                || ButtonHelper.getTilesOfUnitsWithBombard(p2, game).contains(tile)) {
            if (tile.getUnitHolders().size() > 2) {
                buttons.add(Buttons.gray(
                        "bombardConfirm_combatRoll_" + tile.getPosition() + "_space_" + CombatRollType.bombardment,
                        Msg.of("combat.buttons.bombardment.button"),
                        lang));
            } else {
                buttons.add(Buttons.gray(
                        "combatRoll_" + tile.getPosition() + "_space_" + CombatRollType.bombardment,
                        Msg.of("combat.buttons.bombardment.button"),
                        lang));
            }
        }
        if (game.playerHasLeaderUnlockedOrAlliance(p1, "cheirancommander")
                && isGroundCombat
                && p1 != game.getActivePlayer()) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "cheiranCommanderBlock_hm",
                    Msg.of("combat.extra.cheiran.button"),
                    lang,
                    FactionEmojis.cheiran));
        }
        if (!game.isFowMode()
                && game.playerHasLeaderUnlockedOrAlliance(p2, "cheirancommander")
                && isGroundCombat
                && p2 != game.getActivePlayer()) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "cheiranCommanderBlock_hm",
                    Msg.of("combat.extra.cheiran.button"),
                    lang,
                    FactionEmojis.cheiran));
        }

        if (p1.hasTechReady("absol_x89") && isGroundCombat && p1 != game.getActivePlayer()) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.green(
                    factionChecker + "exhaustTech_absol_x89", "X-89 Bacterial Weapon", TechEmojis.BioticTech));
        }
        if (!game.isFowMode() && p2.hasTechReady("absol_x89") && isGroundCombat && p2 != game.getActivePlayer()) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.green(
                    factionChecker + "exhaustTech_absol_x89", "X-89 Bacterial Weapon", TechEmojis.BioticTech));
        }
        if (game.playerHasLeaderUnlockedOrAlliance(p1, "kortalicommander")) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "kortaliCommanderBlock_hm",
                    Msg.of("combat.extra.block.button"),
                    lang,
                    FactionEmojis.kortali));
        }
        if (!game.isFowMode() && game.playerHasLeaderUnlockedOrAlliance(p2, "kortalicommander")) {
            String factionChecker = "FFCC_" + p2.getFaction() + "_";
            buttons.add(Buttons.gray(
                    factionChecker + "kortaliCommanderBlock_hm",
                    Msg.of("combat.extra.block.button"),
                    lang,
                    FactionEmojis.kortali));
        }
        if (game.isMonumentsMode()) {
            MonumentsDSButtonHandler.addKjalengardMonumentButton(buttons, game, tile, p1, p2);
            if (isSpaceCombat) {
                for (Player monumentOwner : game.getRealPlayers()) {
                    if (MonumentsService.isMonumentReady(game, monumentOwner, "vaylerian_monument")
                            && MonumentsService.isInOrAdjacentToMonumentSystem(
                                    game, monumentOwner, "vaylerian_monument", tile)) {
                        buttons.add(MonumentsDSButtonHandler.getAylorButton(monumentOwner, tile));
                    }
                }
            }
        }
        for (UnitHolder unitH : tile.getUnitHolders().values()) {
            String nameOfHolder = "Space";
            if (unitH instanceof Planet) {
                nameOfHolder = Helper.getPlanetRepresentation(unitH.getName(), game);
                for (Player p : List.of(p1, p2)) {
                    Player otherP = p1;
                    if (p == p1) {
                        otherP = p2;
                    }
                    if (game.isFowMode() && p == p2) {
                        continue;
                    }
                    // Sol Commander
                    if (p.getPlanetsAllianceMode().contains(unitH.getName())
                            && game.playerHasLeaderUnlockedOrAlliance(p, "solcommander")
                            && isGroundCombat) {
                        String id = p.factionButtonChecker() + "utilizeSolCommander_" + unitH.getName();
                        Msg label = Msg.of("combat.buttons.solCommander.button").with("planet", Arg.raw(nameOfHolder));
                        buttons.add(Buttons.gray(id, label, lang, FactionEmojis.Sol));
                    }
                    if (p.hasUnit("tk-genesiscorps")
                            && isGroundCombat
                            && unitH.getUnitCount(UnitType.Infantry, p) > 0) {
                        String id = p.factionButtonChecker() + "utilizeSolCommander_" + unitH.getName();
                        Msg label = Msg.of("combat.extra.genesis.button").with("planet", Arg.raw(nameOfHolder));
                        buttons.add(Buttons.gray(id, label, lang, FactionEmojis.Sol));
                    }
                    if (p != game.getActivePlayer()
                            && p.hasUnlockedBreakthrough("mykomentoribt")
                            && p.getNombox().getUnitCount(UnitType.Infantry, p) > 0
                            && isGroundCombat) {
                        String id = p.factionButtonChecker() + "utilizeMykoBT_" + unitH.getName();
                        Msg label = Msg.of("combat.extra.roll.button").with("planet", Arg.raw(nameOfHolder));
                        buttons.add(Buttons.gray(id, label, lang, FactionEmojis.mykomentori));
                    }
                    if (p.hasUnit("blacktf_mech")
                            && isGroundCombat
                            && unitH.getUnitCount(UnitType.Mech, p) > 0
                            && p.getNombox().getUnitCount(UnitType.Infantry, p) > 0) {
                        buttons.add(Buttons.gray(
                                p.factionButtonChecker() + "blackTFMechReroll_" + tile.getPosition() + "_"
                                        + unitH.getName(),
                                Msg.of("combat.extra.reroll.button").with("planet", Arg.raw(nameOfHolder)),
                                lang,
                                FactionEmojis.blacktf));
                    }
                    if (p.hasUnit("ralnel_mech")
                            && isGroundCombat
                            && !ButtonHelper.isLawInPlay(game, "articles_war")
                            && ButtonHelperFactionSpecific.getRalnelPullButtons(p, game, tile, unitH)
                                            .size()
                                    > 1
                            && unitH.getUnitCount(UnitType.Mech, p) > 0) {
                        buttons.add(Buttons.gray(
                                p.factionButtonChecker() + "ralnelPull_" + tile.getPosition() + "_" + unitH.getName(),
                                Msg.of("combat.buttons.ralnelMech.button").with("planet", Arg.raw(nameOfHolder)),
                                lang,
                                FactionEmojis.Ralnel));
                    }

                    // Phoenix Rising
                    if (isGroundCombat
                            && p.hasTech("beasheninf")
                            && (p.getNombox().getUnitCount(UnitType.Infantry, p) > 0)
                            && p.getPlanets().contains(unitH.getName())) {
                        buttons.add(AshenAbilityHandler.getCinderbornButton(p, unitH.getName()));
                    }

                    // atokera
                    if (p.hasUnit("atokera_mech")
                            && isGroundCombat
                            && !ButtonHelper.isLawInPlay(game, "articles_war")
                            && p.getReadiedPlanets().contains(unitH.getName())
                            && unitH.getUnitCount(UnitType.Mech, p) > 0) {
                        String id = p.factionButtonChecker() + "utilizeAtokeraMech_" + unitH.getName();
                        Msg label = Msg.of("combat.extra.atokera.button").with("planet", Arg.raw(nameOfHolder));
                        buttons.add(Buttons.gray(id, label, lang, FactionEmojis.atokera));
                    }
                    if (p != game.getActivePlayer()
                            && p.hasLeaderUnlocked("pharadnhero")
                            && isGroundCombat
                            && (unitH.getUnitCount(UnitType.Pds, p) > 0
                                    || unitH.getUnitCount(UnitType.Spacedock, p) > 0)) {
                        String id = p.factionButtonChecker() + "utilizePharadnHero_" + unitH.getName();
                        Msg label = Msg.of("combat.extra.pharadn.button").with("planet", Arg.raw(nameOfHolder));
                        buttons.add(Buttons.gray(id, label, lang, FactionEmojis.pharadn));
                    }
                    if (p != game.getActivePlayer()
                            && game.playerHasLeaderUnlockedOrAlliance(p, "pharadncommander")
                            && isGroundCombat
                            && unitH.getUnitCount(Units.UnitType.Infantry, otherP.getColor()) > 0) {
                        String id = p.factionButtonChecker() + "utilizePharadnCommander_" + unitH.getName();
                        Msg label = Msg.of("combat.extra.commander.button").with("planet", Arg.raw(nameOfHolder));
                        buttons.add(Buttons.gray(id, label, lang, FactionEmojis.pharadn));
                    }
                    // Yin Indoctrinate
                    if (p.hasAbility("indoctrination")
                            && isGroundCombat
                            && unitH.getUnitCount(Units.UnitType.Infantry, otherP.getColor()) > 0) {
                        String id = p.factionButtonChecker() + "initialIndoctrination_" + unitH.getName();
                        Msg label = Msg.of("combat.buttons.indoctrinate.button").with("planet", Arg.raw(nameOfHolder));
                        buttons.add(Buttons.gray(id, label, lang, FactionEmojis.Yin));
                    }

                    // Magen
                    if ((p.hasTech("md") || p.hasTech("md_c1"))
                            && isGroundCombat
                            && (unitH.getUnitCount(Units.UnitType.Spacedock, p.getColor()) > 0
                                    || unitH.getUnitCount(Units.UnitType.Pds, p.getColor()) > 0)) {
                        String id = p.factionButtonChecker() + "magenHit_" + unitH.getName();
                        Msg label =
                                Msg.of("combat.buttons.magenDefenseGrid.button").with("planet", Arg.raw(nameOfHolder));
                        buttons.add(Buttons.gray(id, label, lang, TechEmojis.WarfareTech));
                    }
                    if (p.hasTech("tf-stealthcorps") && game.getActivePlayer() == p && isGroundCombat) {
                        String id = p.factionButtonChecker() + "stealthcorpsHit_" + unitH.getName();
                        Msg label = Msg.of("combat.buttons.stealthCorps.button").with("planet", Arg.raw(nameOfHolder));
                        buttons.add(Buttons.gray(id, label, lang, FactionEmojis.tnelis));
                    }
                    if (p.hasUnit("tk-blacktrenchbulwark")
                            && unitH.getUnitCount(Units.UnitType.Pds, p.getColor()) > 0) {
                        String id = p.factionButtonChecker() + "magenHit_" + unitH.getName();
                        Msg label = Msg.of("combat.extra.trench.button").with("planet", Arg.raw(nameOfHolder));
                        buttons.add(Buttons.gray(id, label, lang, UnitEmojis.pds));
                    }
                    if (p.hasAbility("ruthless")
                            && isGroundCombat
                            && otherP.getExhaustedPlanets().contains(unitH.getName())) {
                        String id = p.factionButtonChecker() + "ruthlessHit_" + unitH.getName();
                        Msg label = Msg.of("combat.extra.ruthless.button").with("planet", Arg.raw(nameOfHolder));
                        buttons.add(Buttons.gray(id, label, lang, FactionEmojis.kortali));
                    }
                    // Letnev Mech
                    if (p.hasUnit("letnev_mech")
                            && !ButtonHelper.isLawInPlay(game, "articles_war")
                            && isGroundCombat
                            && unitH.getUnitCount(Units.UnitType.Infantry, p.getColor()) > 0
                            && ButtonHelper.getNumberOfUnitsOnTheBoard(game, p, "mech") < 4) {
                        String id = p.factionButtonChecker() + "letnevMechRes_" + unitH.getName() + "_mech";
                        Msg label =
                                Msg.of("combat.buttons.dunlainReaper.button").with("planet", Arg.raw(nameOfHolder));
                        buttons.add(Buttons.gray(id, label, lang, FactionEmojis.Letnev));
                    }
                    if (isGroundCombat) {
                        BastionTechService.addProximaCombatButton(game, p1, p2, tile, unitH, buttons);
                    }
                    if (isGroundCombat && !ButtonHelper.isLawInPlay(game, "articles_war")) {
                        AeternaUnitsHandler.getMausoleumButton(p, otherP, tile, unitH, buttons);
                    }
                }
                // Assimilate
                if (p1.hasAbility("assimilate")
                        && isGroundCombat
                        && (unitH.getUnitCount(Units.UnitType.Spacedock, p2.getColor()) > 0
                                || unitH.getUnitCount(Units.UnitType.Pds, p2.getColor()) > 0)) {
                    String id = p1.factionButtonChecker() + "assimilate_" + unitH.getName();
                    Msg label = Msg.of("combat.buttons.assimilate.button").with("planet", Arg.raw(nameOfHolder));
                    buttons.add(Buttons.gray(id, label, lang, FactionEmojis.L1Z1X));
                }
                // vaden mechs are asymmetricish
                if (p1.hasUnit("vaden_mech")
                        && unitH.getUnitCount(Units.UnitType.Mech, p1) > 0
                        && isGroundCombat
                        && p1.getDebtTokenCount(p2.getColor(), Constants.VADEN_DEBT_POOL) > 0) {
                    String id = p1.factionButtonChecker() + "resolveVadenMech_" + unitH.getName() + "_" + p2.getColor();
                    Msg label = Msg.of("combat.extra.vaden.button").with("planet", Arg.raw(nameOfHolder));
                    buttons.add(Buttons.gray(id, label, lang, FactionEmojis.vaden));
                }
                if (p2.hasUnit("vaden_mech")
                        && unitH.getUnitCount(Units.UnitType.Mech, p2) > 0
                        && isGroundCombat
                        && p2.getDebtTokenCount(p1.getColor(), Constants.VADEN_DEBT_POOL) > 0) {
                    String id = p2.factionButtonChecker() + "resolveVadenMech_" + unitH.getName() + "_" + p1.getColor();
                    Msg label = Msg.of("combat.extra.vaden.button").with("planet", Arg.raw(nameOfHolder));
                    buttons.add(Buttons.gray(id, label, lang, FactionEmojis.vaden));
                }
            }
            if ("space".equalsIgnoreCase(nameOfHolder) && isSpaceCombat) {
                buttons.add(Buttons.gray(
                        "combatRoll_" + pos + "_" + unitH.getName(),
                        Msg.of("combat.buttons.rollSpaceCombat.button"),
                        lang));
                if (p1.isDummy() || p1.isNpc()) {
                    buttons.add(Buttons.gray(
                                    p1.dummyPlayerSpoof() + "combatRoll_" + pos + "_" + unitH.getName(),
                                    Msg.of("combat.buttons.rollSpaceCombatForDummy.button"),
                                    lang)
                            .withEmoji(Emoji.fromFormatted(p1.getFactionEmoji())));
                }
                if (p2.isDummy() || p2.isNpc()) {
                    buttons.add(Buttons.gray(
                                    p2.dummyPlayerSpoof() + "combatRoll_" + pos + "_" + unitH.getName(),
                                    Msg.of("combat.buttons.rollSpaceCombatForDummy.button"),
                                    lang)
                            .withEmoji(Emoji.fromFormatted(p2.getFactionEmoji())));
                }
            } else {
                if (!isSpaceCombat && !"space".equalsIgnoreCase(nameOfHolder)) {
                    buttons.add(Buttons.gray(
                            "combatRoll_" + pos + "_" + unitH.getName(),
                            Msg.of("combat.buttons.rollGroundCombat.button").with("planet", Arg.raw(nameOfHolder)),
                            lang));
                    Player nonActive = p1;
                    if (p1 == game.getActivePlayer()) {
                        nonActive = p2;
                    }
                    if (p1.isDummy() || p1.isNpc()) {
                        buttons.add(Buttons.gray(
                                        p1.dummyPlayerSpoof() + "combatRoll_" + pos + "_" + unitH.getName(),
                                        Msg.of("combat.buttons.rollGroundCombatForDummy.button")
                                                .with("planet", Arg.raw(nameOfHolder)),
                                        lang)
                                .withEmoji(Emoji.fromFormatted(p1.getFactionEmoji())));
                    }
                    if (p2.isDummy() || p2.isNpc()) {
                        buttons.add(Buttons.gray(
                                        p2.dummyPlayerSpoof() + "combatRoll_" + pos + "_" + unitH.getName(),
                                        Msg.of("combat.buttons.rollGroundCombatForDummy.button")
                                                .with("planet", Arg.raw(nameOfHolder)),
                                        lang)
                                .withEmoji(Emoji.fromFormatted(p2.getFactionEmoji())));
                    }
                    if (CombatRollService.checkIfUnitsOfType(
                            nonActive, game, null, tile, unitH.getName(), CombatRollType.SpaceCannonDefence)) {
                        String rollId =
                                "combatRoll_" + tile.getPosition() + "_" + unitH.getName() + "_spacecannondefence";
                        buttons.add(
                                nonActive.isDummy() || nonActive.isNpc()
                                        ? spaceCannonDefenceForDummyButton(nonActive, rollId, nameOfHolder, lang)
                                        : Buttons.gray(
                                                rollId,
                                                Msg.of("combat.buttons.spaceCannonDefence.button")
                                                        .with("planet", Arg.raw(nameOfHolder)),
                                                lang));
                    }
                }
            }
        }
        return buttons;
    }

    private static void checkAndAddFractalPlatingButton(
            Game game, Player player, boolean isSpaceCombat, Tile tile, List<Button> buttons) {
        if (!isSpaceCombat
                || !player.hasTechReady("dsmortr")
                || !FoWHelper.playerHasShipsInAdjacentSystems(player, tile, game)) {
            return;
        }
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "exhaustTech_dsmortr",
                Msg.of("combat.extra.plating.button"),
                Lang.of(game),
                FactionEmojis.mortheus));
    }

    private static void checkAndAddSubatomicButton(
            Game game, Player player, boolean isSpaceCombat, Tile tile, List<Button> buttons) {
        if (!isSpaceCombat || (!player.hasTech("nekroc4y") && !player.hasTech("subatomic"))) {
            return;
        }
        Tile homeSystemTile = player.getHomeSystemTile();
        if (homeSystemTile == null || tile == homeSystemTile) {
            return;
        }
        if (player.hasUnit("ghoti_flagship")
                || CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Spacedock)
                        .contains(homeSystemTile)) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "useNekroNullRef",
                    Msg.of("combat.extra.splice.button"),
                    Lang.of(game),
                    FactionEmojis.Crimson));
        }
    }

    private static void checkAndAddIncomprehensibleFormButton(
            Game game, Player p1, Player p2, boolean isSpaceCombat, Tile tile, List<Button> buttons) {
        if (!isSpaceCombat
                || tile == null
                || (!p1.hasAbility("incomprehensible_form")
                        && (game.isFowMode() || !p2.hasAbility("incomprehensible_form")))
                || !DreamAbilitiesHandler.hasNexusTokenOrDreamFlagship(game, tile)) {
            return;
        }
        buttons.addAll(
                DreamAbilitiesHandler.getIncomprehensibleFormButtons(game, p1, game.isFowMode() ? null : p2, tile));
    }

    private static Button spaceCannonDefenceForDummyButton(
            Player dummy, String rollButtonId, String planet, SupportedLanguage lang) {
        return Buttons.gray(
                        dummy.dummyPlayerSpoof() + rollButtonId,
                        Msg.of("combat.buttons.spaceCannonDefenceForDummy.button")
                                .with("planet", Arg.raw(planet))
                                .with("neutral", Arg.yesNo(dummy.isNeutral())),
                        lang)
                .withEmoji(Emoji.fromFormatted(dummy.fogSafeEmoji()));
    }

    private static Msg useAgentLabel(Player holder, String agent) {
        return Msg.of("combat.buttons.useAgent.button")
                .with("cleverClever", Arg.yesNo(holder.hasUnexhaustedLeader("yssarilagent")))
                .with("agent", Arg.raw(agent));
    }

    private static Msg representation(String key, Player player) {
        return Msg.of(key).withPlayer(player, PlayerForm.REPRESENTATION);
    }

    private static String groundDefenseReminder(Player player, String tech, SupportedLanguage lang, Game game) {
        return representation("combat.automate.groundDefense", player)
                .with("tech", Arg.raw(tech))
                .build(lang);
    }

    private static Button copyTechnologyButton(Player player, Player otherPlayer, SupportedLanguage lang) {
        return Buttons.gray(
                player.factionButtonChecker() + "nekroStealTech_" + otherPlayer.getFaction(),
                Msg.of("combat.reminder.copyTechnology.button")
                        .with("color", Arg.raw(otherPlayer.getColorDisplayName())),
                lang,
                FactionEmojis.Nekro);
    }

    private static SupportedLanguage threadLang(Game game, List<Player> combatPlayers) {
        if (game.isFowMode() && !combatPlayers.isEmpty()) {
            return Lang.of(combatPlayers.getFirst());
        }
        return Lang.of(game);
    }

    private static String combatThreadName(
            Game game, Player player1, @Nullable Player player2, Tile tile, String specialCombatTitle) {
        return CombatThreadNames.of(game, player1, player2, tile, specialCombatTitle);
    }
}
