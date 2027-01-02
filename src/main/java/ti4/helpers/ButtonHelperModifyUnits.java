package ti4.helpers;

import static ti4.discord.utility.DiscordErrorUtility.isIgnorableError;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.utils.FileUpload;
import org.apache.commons.lang3.function.Consumers;
import software.amazon.awssdk.utils.StringUtils;
import ti4.contest.replay.service.CombatReplayService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.DoneButtonKind;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.PrecisionTargetingLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.kollecc.KolleccUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.vaylerian.VaylerianUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ashen.AshenUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir.ChoirUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau.NatauAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta.TaBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.TnelisUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.MycoharmoniesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.ShaleriSymmetryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ponthous.PonthousUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor.VeylorUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.kalora.KaloraAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.kalora.KaloraLeaderHandler;
import ti4.discord.interactions.buttons.handlers.relics.bluereverie.BlueReverieArtifactRelicHandler;
import ti4.discord.interactions.buttons.handlers.relics.theodisi.LostLegaciesRelicHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.BeansMonumentHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsBRButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsPoKButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsTEButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TwilightsFallMonumentsButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.WftvMonumentsHandler;
import ti4.discord.interactions.buttons.ids.ConstructionPlacementIds;
import ti4.discord.interactions.buttons.ids.DoneLandingIds;
import ti4.discord.interactions.buttons.ids.RetreatGroundUnitsIds;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.helpers.thirtyk.ThirtyKActionCardHooks;
import ti4.helpers.thirtyk.ThirtyKExploreHooks;
import ti4.helpers.thirtyk.ThirtyKSecretHooks;
import ti4.helpers.thundersedge.TeHelperGeneral;
import ti4.helpers.thundersedge.TeHelperUnits;
import ti4.helpers.twilight_kart.TkHelperStarflare;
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
import ti4.model.StrategyCardModel;
import ti4.model.TileHelper;
import ti4.model.UnitModel;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.agenda.MonumentsAgendaService;
import ti4.service.breakthrough.KhraskBreakthroughService;
import ti4.service.breakthrough.ParticleSynthesisService;
import ti4.service.combat.CombatRollService;
import ti4.service.combat.CombatRollType;
import ti4.service.combat.StartCombatService;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.UnitEmojis;
import ti4.service.fow.FOWCombatThreadMirroring;
import ti4.service.fow.LoreService;
import ti4.service.game.MonumentsService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.CrimsonHeroFighters;
import ti4.service.leader.agent.modules.homebrew.GhotiAgent;
import ti4.service.leader.agent.modules.homebrew.MortheusAgent;
import ti4.service.leader.agent.modules.homebrew.bluereverie.EdynBrAgent;
import ti4.service.leader.genome.ExperimentalGenome;
import ti4.service.map.PlayerAreaWarningService;
import ti4.service.objectives.fog.FogSecretHooks;
import ti4.service.planet.FlipTileService;
import ti4.service.planet.PlanetService;
import ti4.service.tactical.TacticalActionService;
import ti4.service.tactical.TacticalMessages;
import ti4.service.turn.StartTurnService;
import ti4.service.turn.TurnMessages;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.CaptureUnitService;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.service.unit.DestroyUnitService;
import ti4.service.unit.MoveUnitService;
import ti4.service.unit.ParsedUnit;
import ti4.service.unit.RemoveUnitService;
import ti4.service.unit.RemoveUnitService.RemovedUnit;
import ti4.service.unit.UnitMessages;
import ti4.spring.context.SpringContext;
import ti4.spring.service.gameevent.GameEventDraft;

public final class ButtonHelperModifyUnits {

    private static final String DEFAULT_STUFF_NOT_TO_SUSTAIN = "warsunflagship";

    private static String hitLine(String key, int amount, TI4Emoji unit, Player player, Game game) {
        return hitLine(key, amount, unit.toString(), player, game);
    }

    private static String hitLine(String key, int amount, String unit, Player player, Game game) {
        Msg msg = Msg.of(key).with("count", amount).with("unit", unit);
        return "> " + msg.build(player) + "\n";
    }

    private static String assignmentHeader(Player player, Game game, int hits) {
        Msg msg = Msg.of("combat.assign.header")
                .withPlayer(player, PlayerForm.FACTION_EMOJI)
                .with("count", hits);
        return msg.build(player) + "\n";
    }

    private static String noHitsHeader(Player player, Game game) {
        Msg msg = Msg.of("combat.assign.noHits").withPlayer(player, PlayerForm.FACTION_EMOJI);
        return msg.build(player) + "\n";
    }

    private static String opponentFinishedAssigning(Game game) {
        Player activePlayer = game.getActivePlayer();
        return Msg.of("combat.assign.opponentFinished").withPlayer(activePlayer).build(activePlayer);
    }

    private static Button deleteTheseButtons(Player player) {
        return Buttons.red(
                player.factionButtonChecker() + "deleteButtons",
                Msg.of("common.deleteTheseButtons.button"),
                Lang.of(player));
    }

    private static String crimsonHeroPlaceShip(Player player, Game game) {
        return Msg.of("combat.crimsonHero.placeShip").build(player);
    }

    private static Button crimsonHeroCaptureButton(Player player, String buttonID, String unit) {
        return Buttons.green(
                buttonID, Msg.of("combat.crimsonHero.capture.button").with("unit", unit), Lang.of(player));
    }

    private static int getNumberOfSustainableUnits(
            Player player, Game game, UnitHolder unitHolder, boolean space, boolean spacecannonoffence) {
        Tile tile = getTile(game, unitHolder);
        if (!player.hasTech("resjolr")
                && tile != null
                && (ButtonHelperAbilities.removesSustainDamage(game, player, tile)
                        || MonumentsBRButtonHandler.removesSustainDamage(game, player, tile))) {
            return 0;
        }
        Map<UnitKey, Integer> units = new HashMap<>(unitHolder.getUnits());
        int sustains = 0;
        Player mentak = Helper.getPlayerFromUnit(game, "mentak_mech");
        if (!player.hasTech("resjolr")
                && mentak != null
                && mentak != player
                && !space
                && unitHolder.getUnitCount(UnitType.Mech, mentak.getColor()) > 0
                && !ButtonHelper.isLawInPlay(game, "articles_war")) {
            return 0;
        }
        Player mentakFS = Helper.getPlayerFromUnit(game, "mentak_flagship");
        if (!player.hasTech("resjolr")
                && mentakFS != null
                && mentakFS != player
                && unitHolder.getUnitCount(UnitType.Flagship, mentakFS.getColor()) > 0) {
            return 0;
        }
        if (!player.hasTech("resjolr") && TeHelperUnits.affectedByQuietus(game, player, unitHolder)) {
            return 0;
        }
        if (!player.hasTech("resjolr")
                && game.getActiveSystem() != null
                && game.getTileByPosition(game.getActiveSystem()) != null
                && ButtonHelper.isTileSmothered(game, game.getTileByPosition(game.getActiveSystem()), player)) {
            return 0;
        }
        if (!player.hasTech("resjolr")
                && game.getActiveSystem() != null
                && game.getTileByPosition(game.getActiveSystem()) != null
                && game.getTileByPosition(game.getActiveSystem()).isScar(game)
                && !NatauAbilityHandler.commanderIgnoresAnomaly(
                        game, player, game.getTileByPosition(game.getActiveSystem()), "scar")
                && !player.hasUnlockedBreakthrough("nivynbt")
                && !player.hasTech("tf-singularitypoint")
                && !player.hasTech("dsxinystar")) {
            return 0;
        }
        mentakFS = Helper.getPlayerFromUnit(game, "sigma_mentak_flagship_2");
        if (!player.hasTech("resjolr")
                && space
                && mentakFS != null
                && mentakFS != player
                && hasFlagshipInOrAdjacentToSystem(game, tile, unitHolder, mentakFS)) {
            return 0;
        }
        int metali = 0;

        for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
            if (!player.unitBelongsToPlayer(unitEntry.getKey())) continue;
            UnitModel unitModel = player.getUnitFromUnitKey(unitEntry.getKey());
            if (unitModel == null) continue;
            if (!player.hasTech("resjolr")
                    && ThurvialiUnitHandler.isStructureUnitAbilitySuppressed(player, unitHolder, unitModel)) continue;

            if ("warsun".equalsIgnoreCase(unitModel.getBaseType())
                    && !player.hasTech("resjolr")
                    && ButtonHelper.isLawInPlay(game, "schematics")) {
                continue;
            }
            if ("mech".equalsIgnoreCase(unitModel.getBaseType()) && spacecannonoffence) {
                continue;
            }
            UnitKey unitKey = unitEntry.getKey();
            int damagedUnits = 0;
            if (unitHolder.getUnitDamage() != null && unitHolder.getUnitDamage().get(unitKey) != null) {
                damagedUnits = unitHolder.getUnitDamage().get(unitKey);
            }
            int totalUnits = unitEntry.getValue() - damagedUnits;
            if (unitModel.getSustainDamage()) {
                sustains += totalUnits;
            } else {
                if (totalUnits > 0
                        && unitModel.getUnitType() != UnitType.Fighter
                        && unitModel.getIsShip()
                        && player.hasRelic("metalivoidshielding")) {
                    metali = 1;
                }
            }
        }
        return sustains + metali;
    }

    private static boolean hasFlagshipInOrAdjacentToSystem(
            Game game, Tile tile, UnitHolder unitHolder, Player flagshipOwner) {
        String color = flagshipOwner.getColor();
        if (unitHolder.getUnitCount(UnitType.Flagship, color) > 0) {
            return true;
        }
        if (tile == null) {
            return false;
        }
        for (String adjPos : Adjacency.of(game, flagshipOwner).into(tile.getPosition())) {
            Tile adjTile = game.getTileByPosition(adjPos);
            if (adjTile == null) continue;
            UnitHolder adjSpace = adjTile.getSpaceUnitHolder();
            if (adjSpace != null && adjSpace.getUnitCount(UnitType.Flagship, color) > 0) {
                return true;
            }
        }
        return false;
    }

    private static Tile getTile(Game game, UnitHolder unitHolder) {
        if (unitHolder instanceof Planet planet) {
            return game.getTileFromPlanet(planet.getName());
        }
        return game.getTileMap().values().stream()
                .filter(tile -> tile.getSpaceUnitHolder() == unitHolder)
                .findFirst()
                .orElse(null);
    }

    public static void autoAssignAntiFighterBarrageHits(
            Player player, Game game, String pos, int hits, ButtonInteractionEvent event) {
        Tile tile = game.getTileByPosition(pos);
        UnitHolder unitHolder = tile.getUnitHolders().get("space");
        StringBuilder msg = new StringBuilder(assignmentHeader(player, game, hits));
        Map<UnitKey, Integer> units = new HashMap<>(unitHolder.getUnits());
        int numSustains = getNumberOfSustainableUnits(player, game, unitHolder, true, false);
        if (hits > 0 && unitHolder.getUnitCount(UnitType.Fighter, player.getColor()) > 0) {
            for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                if (!player.unitBelongsToPlayer(unitEntry.getKey())) continue;
                UnitModel unitModel = player.getUnitFromUnitKey(unitEntry.getKey());
                if (unitModel == null) continue;
                if (ThurvialiUnitHandler.isStructureUnitAbilitySuppressed(player, unitHolder, unitModel)) continue;
                UnitKey unitKey = unitEntry.getKey();
                String unitName = unitKey.unitName();
                int totalUnits = unitEntry.getValue();
                int min = Math.min(totalUnits, hits);
                if ("fighter".equalsIgnoreCase(unitName) && min > 0) {
                    msg.append(hitLine("combat.assign.destroyed", min, UnitEmojis.fighter, player, game));
                    hits -= min;
                    var unit = new ParsedUnit(unitKey, min, unitHolder.getName());
                    DestroyUnitService.destroyUnit(event, tile, game, unit, true);
                }
            }
        }

        Player argent = Helper.getPlayerFromAbility(game, "raid_formation");
        if (hits > 0
                && argent != null
                && FoWHelper.playerHasShipsInSystem(argent, tile)
                && argent != player
                && numSustains > 0) {
            for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                if (!player.unitBelongsToPlayer(unitEntry.getKey())) continue;
                UnitModel unitModel = player.getUnitFromUnitKey(unitEntry.getKey());
                if (unitModel == null) continue;
                if (!player.hasTech("resjolr")
                        && ThurvialiUnitHandler.isStructureUnitAbilitySuppressed(player, unitHolder, unitModel))
                    continue;
                if (!player.hasTech("resjolr")
                        && "warsun".equalsIgnoreCase(unitModel.getBaseType())
                        && ButtonHelper.isLawInPlay(game, "schematics")) {
                    continue;
                }
                UnitKey unitKey = unitEntry.getKey();
                // String unitName = unitKey.unitName();
                int damagedUnits = 0;
                if (unitHolder.getUnitDamage() != null
                        && unitHolder.getUnitDamage().get(unitKey) != null) {
                    damagedUnits = unitHolder.getUnitDamage().get(unitKey);
                }
                int totalUnits = unitEntry.getValue() - damagedUnits;
                int min = Math.min(totalUnits, hits);
                if (unitModel.getSustainDamage() && min > 0 && unitModel.getIsShip()) {
                    msg.append(hitLine("combat.assign.madeSustained", min, unitModel.getUnitEmoji(), player, game));
                    hits -= min;
                    tile.addUnitDamage("space", unitKey, min);
                    StonebornUnitHandler.syncMobileMountainDamage(game, player, unitKey);
                    CommanderUnlockCheckService.checkPlayer(player, "ponthous");
                }
            }
        }
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg.toString());
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void automateGroundCombat(
            Player p1, Player p2, String planet, Game game, ButtonInteractionEvent event) {
        boolean haveGroundForces = true;
        Tile tile = game.getTileFromPlanet(planet);
        UnitHolder unitHolder = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
        int count = 0;
        while (haveGroundForces) {
            int hitP1 = CombatRollService.secondHalfOfCombatRoll(
                    p1, game, event, tile, planet, CombatRollType.combatround, true);
            int hitP2 = CombatRollService.secondHalfOfCombatRoll(
                    p2, game, event, tile, planet, CombatRollType.combatround, true);

            if (p1.hasTech("vpw") && hitP2 > 0) {
                hitP1++;
            }
            if (p2.hasTech("vpw") && hitP1 > 0) {
                hitP2++;
            }
            int p1SardakkMechHits;
            int p2SardakkMechHits;
            if (p1.getPlanets().contains(planet)) { // always make sure the attacker assigns first
                p2SardakkMechHits = autoAssignGroundCombatHits(p2, game, planet, hitP1, event);
                p1SardakkMechHits = autoAssignGroundCombatHits(p1, game, planet, hitP2, event);
            } else {
                p1SardakkMechHits = autoAssignGroundCombatHits(p1, game, planet, hitP2, event);
                p2SardakkMechHits = autoAssignGroundCombatHits(p2, game, planet, hitP1, event);
            }
            if (p2SardakkMechHits > 0) {
                assignGroundHitsWithoutDuraniumRepair(p1, game, planet, p2SardakkMechHits, event);
            }
            if (p1SardakkMechHits > 0) {
                assignGroundHitsWithoutDuraniumRepair(p2, game, planet, p1SardakkMechHits, event);
            }

            if (!doesPlayerHaveGfOnPlanet(unitHolder, p2) || !doesPlayerHaveGfOnPlanet(unitHolder, p1)) {
                haveGroundForces = false;
            }
            count++;
            if (count > 100) {
                haveGroundForces = false;
            }
        }

        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("combat.assign.endOfGroundCombat").build(p1));
        // Mirror addPlanet: only fire GROUND_BATTLE if combat rounds were actually rolled
        if (!game.getStoredValue("combatRoundTracker" + p1.getFaction() + tile.getPosition() + planet)
                .isEmpty()) {
            LoreService.showPlanetLore(p1, game, planet, LoreService.TRIGGER.GROUND_BATTLE);
        }
        if (!game.getStoredValue("combatRoundTracker" + p2.getFaction() + tile.getPosition() + planet)
                .isEmpty()) {
            LoreService.showPlanetLore(p2, game, planet, LoreService.TRIGGER.GROUND_BATTLE);
        }
        String pos = tile.getPosition();
        FileUpload systemWithContext = SystemContextImage.upload(game, event, 0, tile.getPosition());
        MessageHelper.sendMessageWithFile(
                event.getMessageChannel(),
                systemWithContext,
                Msg.of("combat.assign.pictureOfSystem").build(p1),
                false);
        List<Button> buttons = StartCombatService.getGeneralCombatButtons(game, pos, p1, p2, "ground");
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), "", buttons);
    }

    private static String getDamagedUnits(Player player, UnitHolder unitHolder, Game game) {
        StringBuilder duraniumMsg = new StringBuilder();
        Map<UnitKey, Integer> units = new HashMap<>(unitHolder.getUnits());
        for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
            if (!player.unitBelongsToPlayer(unitEntry.getKey())) continue;
            UnitModel unitModel = player.getUnitFromUnitKey(unitEntry.getKey());
            if (unitModel == null) continue;
            UnitKey unitKey = unitEntry.getKey();
            String unitName = unitKey.unitName();
            int damagedUnits = 0;
            if (unitHolder.getUnitDamage() != null && unitHolder.getUnitDamage().get(unitKey) != null) {
                damagedUnits = unitHolder.getUnitDamage().get(unitKey);
            }
            if (damagedUnits > 0) {
                duraniumMsg.append(unitName);
            }
        }

        return duraniumMsg.toString();
    }

    private static boolean isCabalMechActive(Game game, UnitHolder unitHolder) {
        Player cabalMechOwner = Helper.getPlayerFromUnit(game, "cabal_mech");
        return cabalMechOwner != null
                && unitHolder.getUnitCount(UnitType.Mech, cabalMechOwner.getColor()) > 0
                && !ButtonHelper.isLawInPlay(game, "articles_war");
    }

    private static int calculateMinHits(Player player, UnitModel unitModel, int hits, int totalUnits) {
        return ButtonHelper.doesSustainCancelTwoHits(player, unitModel)
                ? Math.min(totalUnits, (hits + 1) / 2)
                : Math.min(totalUnits, hits);
    }

    public static boolean canRepairWithDuraniumArmor(Player player, Game game, String planetName) {
        Planet planet = ButtonHelper.getUnitHolderFromPlanetName(planetName, game);
        return planet != null
                && player.hasTech("da")
                && !getDamagedUnits(player, planet, game).isEmpty();
    }

    public static int autoAssignGroundCombatHits(
            Player player, Game game, String planet, int hits, ButtonInteractionEvent event) {
        return assignGroundHits(player, game, planet, hits, event, player.hasTech("da"));
    }

    private static void assignGroundHitsWithoutDuraniumRepair(
            Player player, Game game, String planet, int hits, ButtonInteractionEvent event) {
        assignGroundHits(player, game, planet, hits, event, false);
    }

    private static int assignGroundHits(
            Player player,
            Game game,
            String planet,
            int hits,
            ButtonInteractionEvent event,
            boolean canRepairWithDuranium) {
        Planet unitHolder = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
        if (unitHolder == null) {
            MessageHelper.replyToMessage(
                    event, Msg.of("combat.assign.unknownPlanet").build(player));
            return 0;
        }
        StringBuilder msg =
                new StringBuilder(hits == 0 ? noHitsHeader(player, game) : assignmentHeader(player, game, hits));
        Map<UnitKey, Integer> units = new HashMap<>(unitHolder.getUnits());
        int numSustains = getNumberOfSustainableUnits(player, game, unitHolder, false, false);
        Tile tile = game.getTileFromPlanet(planet);
        String duraniumMsg = getDamagedUnits(player, unitHolder, game);
        boolean usedDuraniumAlready = !canRepairWithDuranium;
        int sardakkMechHits = 0;
        if (hits < 1 && (usedDuraniumAlready || duraniumMsg.isEmpty())) return 0;
        LostLegaciesRelicHandler.beginNeutralReplacementBatch(game);

        if (numSustains > 0) {
            for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                if (!player.unitBelongsToPlayer(unitEntry.getKey())) continue;

                UnitModel unitModel = player.getUnitFromUnitKey(unitEntry.getKey());
                if (unitModel == null) continue;

                int damagedUnits = unitHolder.getUnitDamage().getOrDefault(unitEntry.getKey(), 0);
                int totalUnits = unitEntry.getValue() - damagedUnits;
                int min = calculateMinHits(player, unitModel, hits, totalUnits);

                if (unitModel.getSustainDamage() && min > 0) {
                    if (RandomHelper.isOneInX(40)) {
                        msg.append(hitLine("combat.assign.booBoo", min, unitModel.getUnitEmoji(), player, game));
                    } else {
                        msg.append(hitLine("combat.assign.sustained", min, unitModel.getUnitEmoji(), player, game));
                    }
                    hits -= min * (ButtonHelper.doesSustainCancelTwoHits(player, unitModel) ? 2 : 1);
                    tile.addUnitDamage(planet, unitEntry.getKey(), min);
                    ChoirUnitHandler.offerElegySustain(event, game, player, tile, unitHolder, unitModel, min);
                    CommanderUnlockCheckService.checkPlayer(player, "ponthous");

                    for (int x = 0; x < min; x++) {
                        ButtonHelperCommanders.resolveLetnevCommanderCheck(player, game, event);
                    }

                    if (player.hasUnit("sardakk_mech")
                            && unitModel.getUnitType() == UnitType.Mech
                            && !ButtonHelper.isLawInPlay(game, "articles_war")) {
                        msg.append("> ")
                                .append(Msg.of("combat.assign.valkyrieExoskeleton")
                                        .with("count", min)
                                        .build(player))
                                .append(" \n");
                        sardakkMechHits = min;
                    }
                }
            }
        }
        Map<String, String> unitTypes = new LinkedHashMap<>();
        unitTypes.put("infantry", UnitEmojis.infantry.toString());
        unitTypes.put("fighter", UnitEmojis.fighter.toString());
        unitTypes.put("pds", UnitEmojis.pds.toString());
        for (Map.Entry<String, String> entry : unitTypes.entrySet()) {
            String unitType = entry.getKey();
            if (shouldProcessUnit(player, unitType, unitHolder, hits)) {
                for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                    if (!player.unitBelongsToPlayer(unitEntry.getKey())) continue;

                    UnitKey unitKey = unitEntry.getKey();
                    UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                    if (unitModel == null) continue;

                    String unitName = unitKey.unitName();
                    int totalUnits = unitEntry.getValue();
                    int min = Math.min(totalUnits, hits);

                    if (unitName.equalsIgnoreCase(unitType) && min > 0) {
                        msg.append(hitLine("combat.assign.destroyed", min, entry.getValue(), player, game));
                        hits -= min;
                        var unit = new ParsedUnit(unitKey, min, planet);
                        DestroyUnitService.destroyUnit(event, tile, game, unit, true);
                    }
                }
            }
        }

        if (hits > 0) {
            for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                if (!player.unitBelongsToPlayer(unitEntry.getKey())) continue;

                UnitKey unitKey = unitEntry.getKey();
                UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                if (unitModel == null) continue;

                String unitName = unitKey.unitName();
                int totalUnits = unitEntry.getValue();
                int min = Math.min(totalUnits, hits);

                if ("mech".equalsIgnoreCase(unitName) && min > 0) {
                    msg.append("> ")
                            .append(Msg.of("combat.assign.destroyedMechs")
                                    .with("count", min)
                                    .build(player))
                            .append('\n');
                    hits -= min;
                    if (min + 1 > totalUnits) {
                        duraniumMsg = duraniumMsg.replace(unitName, "");
                    }
                    var unit = new ParsedUnit(unitKey, min, unitHolder.getName());
                    DestroyUnitService.destroyUnit(event, tile, game, unit, true);
                }
            }
        }
        if (!usedDuraniumAlready) {
            for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                if (!player.unitBelongsToPlayer(unitEntry.getKey())) continue;
                UnitModel unitModel = player.getUnitFromUnitKey(unitEntry.getKey());
                if (unitModel == null) continue;
                UnitKey unitKey = unitEntry.getKey();
                String unitName = unitKey.unitName();
                int damagedUnits = 0;
                if (unitHolder.getUnitDamage() != null
                        && unitHolder.getUnitDamage().get(unitKey) != null) {
                    damagedUnits = unitHolder.getUnitDamage().get(unitKey);
                }
                if (!usedDuraniumAlready && damagedUnits > 0 && duraniumMsg.contains(unitName)) {
                    msg.append(hitLine("combat.assign.repairedDuranium", 1, unitModel.getUnitEmoji(), player, game));
                    tile.removeUnitDamage(unitHolder.getName(), unitKey, 1);
                    StonebornUnitHandler.syncMobileMountainDamage(game, player, unitKey);
                    usedDuraniumAlready = true;
                }
            }
        }

        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg.toString());
        if (!doesPlayerHaveGfOnPlanet(unitHolder, player)
                && (unitHolder.getUnitCount(UnitType.Pds, player.getColor()) > 0
                        || unitHolder.getUnitCount(UnitType.Spacedock, player.getColor()) > 0
                        || unitHolder.getUnitCount(UnitType.Monument, player.getColor()) > 0)) {
            String msg2 =
                    Msg.of("combat.assign.removeStructures").withPlayer(player).build(player);
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "removeAllStructures_" + unitHolder.getName(),
                    Msg.of("combat.start.removeStructures.button"),
                    Lang.of(player)));
            for (Player planetInvader : game.getRealPlayersNNeutral()) {
                if (planetInvader != player && FoWHelper.playerHasUnitsOnPlanet(planetInvader, unitHolder)) {
                    MonumentsPoKButtonHandler.addSheConsumesWorldsButton(
                            buttons, game, planetInvader, tile, unitHolder);
                }
            }
            buttons.add(Buttons.gray("deleteButtons", Msg.of("combat.start.keepStructures.button"), Lang.of(player)));
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg2, buttons);
        }
        if (!doesPlayerHaveGfOnPlanet(unitHolder, player)) {
            Player opponent = game.getActivePlayer();
            if (opponent == null || opponent == player || !FoWHelper.playerHasUnitsOnPlanet(opponent, unitHolder)) {
                for (Player p : game.getRealPlayersNNeutral()) {
                    if (p != player && FoWHelper.playerHasUnitsOnPlanet(p, unitHolder)) {
                        opponent = p;
                        break;
                    }
                }
            }
            if (opponent != null && opponent != player && FoWHelper.playerHasUnitsOnPlanet(opponent, unitHolder)) {
                if (opponent.hasTech("dxa")) {
                    String msg3 = Msg.of("common.opportunityDacxiveAnimatorsClickConfirmCombat")
                            .withPlayer(opponent)
                            .with("planet", Helper.getPlanetRepresentation(planet, game))
                            .build(opponent);
                    MessageHelper.sendMessageToChannelWithButtons(
                            opponent.getCorrectChannel(), msg3, ButtonHelper.getDacxiveButtons(planet, opponent));
                }
                if (opponent.isActivePlayer()) {
                    Player otherOpponent = null;
                    for (Player p : game.getRealPlayersNNeutral()) {
                        if (p != player && p != opponent && FoWHelper.playerHasUnitsOnPlanet(p, unitHolder)) {
                            otherOpponent = p;
                            break;
                        }
                    }
                    if (otherOpponent != null) {
                        String msg4 = Msg.of("combat.assign.claimOrFightCoexisters")
                                .withPlayer(opponent)
                                .with("planet", Helper.getPlanetRepresentation(planet, game))
                                .build(opponent);
                        List<Button> buttons = new ArrayList<>();
                        buttons.add(Buttons.green(
                                opponent.factionButtonChecker() + "claimPlanet_" + unitHolder.getName(),
                                Msg.of("combat.assign.claimPlanet.button"),
                                Lang.of(opponent)));
                        buttons.add(Buttons.red(
                                opponent.factionButtonChecker() + "startCombatOn_" + unitHolder.getName(),
                                Msg.of("combat.assign.fightCoexisters.button"),
                                Lang.of(opponent)));
                        MessageHelper.sendMessageToChannelWithButtons(opponent.getCorrectChannel(), msg4, buttons);
                    }
                }
            }
        }
        ThirtyKSecretHooks.afterCombatHits(game, player, tile, unitHolder, "groundcombat");
        FogSecretHooks.afterCombatHits(game, player, tile, unitHolder, "groundcombat");
        LostLegaciesRelicHandler.finishNeutralReplacementBatch(event, game);
        event.getMessage();
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        return sardakkMechHits;
    }

    private static boolean shouldProcessUnit(Player player, String unitType, UnitHolder units, int hits) {
        return switch (unitType) {
            case "fighter" ->
                hits > 0
                        && (player.hasUnit("naalu_flagship")
                                || player.hasUnit("tf-morphwing")
                                || player.hasUnit("tk-hierarch")
                                || player.hasUnit("sigma_naalu_flagship_2")
                                || player.hasUnit("belkosea_fighter")
                                || player.hasUnit("belkosea_fighter2"))
                        && units.getUnitCount(UnitType.Fighter, player.getColor()) > 0;
            case "infantry" -> hits > 0;
            case "pds" ->
                hits > 0
                        && player.hasAnyUnit("titans_pds", "titans_pds2", "jotunn_pds", "jotunn_pds2")
                        && units.getUnitCount(UnitType.Pds, player.getColor()) > 0;
            default -> false;
        };
    }

    public static boolean doesPlayerHaveGfOnPlanet(UnitHolder unitHolder, Player player) {
        return !((unitHolder.getUnitCount(UnitType.Pds, player.getColor()) < 1
                        || !player.hasAnyUnit("titans_pds", "titans_pds2", "jotunn_pds", "jotunn_pds2"))
                && unitHolder.getUnitCount(UnitType.Mech, player.getColor()) < 1
                && unitHolder.getUnitCount(UnitType.Infantry, player.getColor()) < 1);
    }

    public static String autoAssignSpaceCombatHits(
            Player player,
            Game game,
            Tile tile,
            int hits,
            GenericInteractionCreateEvent event,
            boolean justSummarizing) {
        return autoAssignSpaceCombatHits(player, game, tile, hits, event, justSummarizing, false);
    }

    private static boolean opponentCanDirectHit(Game game, Player player, Tile tile, boolean spaceCannonOffence) {
        List<Player> opponents = spaceCannonOffence
                ? ButtonHelper.getPlayersWithPds2Cover(player, game, tile.getPosition())
                : game.getRealPlayersNDummies().stream()
                        .filter(p2 -> FoWHelper.playerHasActualShipsInSystem(p2, tile))
                        .toList();

        boolean foundOpponent = false;
        for (Player p2 : opponents) {
            if (p2 == player || player.getAllianceMembers().contains(p2.getFaction())) continue;

            if (ActionCardHelper.canPlayActionCards(p2)) return true;
            foundOpponent = true;
        }
        return !foundOpponent;
    }

    public static String stuffNotToSustainFor(Game game, Player player) {
        String stuffNotToSustain = game.getStoredValue("stuffNotToSustainFor" + player.getFaction());
        return stuffNotToSustain.isEmpty() ? DEFAULT_STUFF_NOT_TO_SUSTAIN : stuffNotToSustain;
    }

    static List<UnitKey> shipsOutsideHitOrder(Player player, Map<UnitKey, Integer> units, List<String> hitOrder) {
        return units.entrySet().stream()
                .filter(entry -> entry.getValue() > 0)
                .map(Map.Entry::getKey)
                .filter(player::unitBelongsToPlayer)
                .filter(unitKey -> hitOrder.stream().noneMatch(unitKey.unitName()::equalsIgnoreCase))
                .filter(unitKey -> {
                    UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                    return unitModel != null && unitModel.getIsShip();
                })
                .sorted(Comparator.comparingDouble((UnitKey unitKey) ->
                                player.getUnitFromUnitKey(unitKey).getCost())
                        .thenComparing(UnitKey::unitName))
                .toList();
    }

    private static void destroyForHits(
            GenericInteractionCreateEvent event,
            Game game,
            Tile tile,
            UnitHolder unitHolder,
            UnitKey unitKey,
            UnitModel unitModel,
            int amount,
            boolean justSummarizing,
            boolean spaceCannonOffence,
            Player player,
            StringBuilder msg) {
        if (justSummarizing) {
            msg.append(hitLine("combat.assign.wouldDestroy", amount, unitModel.getUnitEmoji(), player, game));
            return;
        }
        DestroyUnitService.destroyUnit(
                event, tile, game, new ParsedUnit(unitKey, amount, unitHolder.getName()), !spaceCannonOffence);
        msg.append(hitLine("combat.assign.destroyed", amount, unitModel.getUnitEmoji(), player, game));
    }

    private static void logHitsLeftWithShipsRemaining(Game game, Player player, UnitHolder unitHolder, int hits) {
        List<String> remainingShips = unitHolder.getUnitKeys().stream()
                .filter(player::unitBelongsToPlayer)
                .filter(unitKey -> unitHolder.getUnitCount(unitKey) > 0)
                .filter(unitKey -> {
                    UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                    return unitModel != null && unitModel.getIsShip();
                })
                .map(UnitKey::unitName)
                .toList();
        if (remainingShips.isEmpty()) return;
        BotLogger.error(
                new LogOrigin(game),
                "Auto-assign left " + hits + " space combat hit(s) unassigned for " + player.getFaction() + " in "
                        + game.getName() + " while these ships remain: " + String.join(", ", remainingShips));
    }

    private static void handleLetnevCommanderCheck(
            Player player, Game game, GenericInteractionCreateEvent event, int min) {
        for (int x = 0; x < min; x++) {
            ButtonHelperCommanders.resolveLetnevCommanderCheck(player, game, event);
        }
    }

    public static String autoAssignSpaceCombatHits(
            Player player,
            Game game,
            Tile tile,
            int hits,
            GenericInteractionCreateEvent event,
            boolean justSummarizing,
            boolean spaceCannonOffence) {
        UnitHolder unitHolder = tile.getUnitHolders().get("space");
        if (!justSummarizing) {
            LostLegaciesRelicHandler.beginNeutralReplacementBatch(game);
        }
        int ashenAshfallSustains = 0;
        boolean sustainedShip = false;
        boolean sustainedFlagbearer = false;
        StringBuilder msg = new StringBuilder(assignmentHeader(player, game, hits));
        if (justSummarizing) {
            msg = new StringBuilder(
                    Msg.of("combat.assign.summaryHeader").with("count", hits).build(player) + "\n");
        } else if (hits == 0) {
            msg = new StringBuilder(noHitsHeader(player, game));
        }
        Map<UnitKey, Integer> units = new HashMap<>(unitHolder.getUnits());
        int oldGloryFighterSustains = PonthousUnitHandler.getTemporaryFighterSustainRemaining(game, player, tile);
        int bulwarkSustains = units.keySet().stream()
                .mapToInt(unitKey -> VanguardUnitHandler.getBulwarkSustainCount(game, player, tile, unitKey))
                .sum();
        int numSustains = getNumberOfSustainableUnits(player, game, unitHolder, true, spaceCannonOffence)
                + oldGloryFighterSustains
                + bulwarkSustains;
        boolean noMechPowers = !player.hasTech("resjolr") && ButtonHelper.isLawInPlay(game, "articles_war");
        boolean opponentCanDirectHit = opponentCanDirectHit(game, player, tile, spaceCannonOffence);
        String stuffNotToSustain = stuffNotToSustainFor(game, player);

        Map<UnitKey, Integer> repairableUnitsByUnitKey = new TreeMap<>(new ShipRepairComparator());
        if (player.hasTech("da") && !spaceCannonOffence) {
            for (UnitKey unitKey : units.keySet()) {
                if (!player.unitBelongsToPlayer(unitKey)) continue;

                UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                if (unitModel == null) continue;

                int damagedUnits = unitHolder.getDamagedUnitCount(unitKey);
                if (damagedUnits > 0) {
                    repairableUnitsByUnitKey.put(unitKey, damagedUnits);
                }
            }
        }
        boolean metailUsed = !player.hasRelic("metalivoidshielding");

        if (numSustains > 0) {
            // just for dread 2s
            for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                UnitKey unitKey = unitEntry.getKey();
                if (!player.unitBelongsToPlayer(unitKey)) continue;

                UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                if (unitModel == null
                        || (!player.hasTech("resjolr")
                                && ThurvialiUnitHandler.isStructureUnitAbilitySuppressed(player, unitHolder, unitModel))
                        || !unitModel.getSustainDamage()
                        || (!unitModel.getIsShip() && !isNomadMechApplicable(player, noMechPowers, unitKey))) continue;
                if (!player.hasTech("resjolr")
                        && "warsun".equalsIgnoreCase(unitModel.getBaseType())
                        && ButtonHelper.isLawInPlay(game, "schematics")) continue;

                String unitName = unitKey.unitName();
                if (!"dreadnought".equalsIgnoreCase(unitName) || !player.hasUpgradedUnit("dn2")) continue;

                int damagedUnits = (unitHolder.getUnitDamage() != null)
                        ? unitHolder.getUnitDamage().getOrDefault(unitKey, 0)
                        : 0;
                int totalUnits = unitEntry.getValue() - damagedUnits;
                int min = calculateMinHits(player, unitModel, hits, totalUnits);

                if (min > 0) {
                    hits -= min * (ButtonHelper.doesSustainCancelTwoHits(player, unitModel) ? 2 : 1);
                    repairableUnitsByUnitKey.computeIfPresent(unitKey, (key, value) -> value += min);

                    if (!justSummarizing) {
                        msg.append(hitLine("combat.assign.sustained", min, unitModel.getUnitEmoji(), player, game));
                        tile.addUnitDamage("space", unitKey, min);
                        StonebornUnitHandler.syncMobileMountainDamage(game, player, unitKey);
                        CommanderUnlockCheckService.checkPlayer(player, "ponthous");
                        sustainedShip = true;
                        if ("vanguard_flagship".equals(unitModel.getId())) {
                            sustainedFlagbearer = true;
                        }
                        if ("ashen_dreadnought2".equals(unitModel.getId()) && !spaceCannonOffence) {
                            ashenAshfallSustains += min;
                        }
                        for (int x = 0; x < min; x++) {
                            ButtonHelperCommanders.resolveLetnevCommanderCheck(player, game, event);
                        }
                    } else {
                        msg.append(hitLine("combat.assign.wouldSustain", min, unitModel.getUnitEmoji(), player, game));
                    }
                }
            }
            // Second loop for non dread 2s
            for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                UnitKey unitKey = unitEntry.getKey();
                if (!player.unitBelongsToPlayer(unitKey)) continue;

                UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                boolean oldGloryFighter = unitKey.unitType() == UnitType.Fighter && oldGloryFighterSustains > 0;
                int bulwarkShipSustains = VanguardUnitHandler.getBulwarkSustainCount(game, player, tile, unitKey);
                boolean bulwarkShip = bulwarkShipSustains > 0;
                if (unitModel == null
                        || (!player.hasTech("resjolr")
                                && ThurvialiUnitHandler.isStructureUnitAbilitySuppressed(player, unitHolder, unitModel))
                        || (!unitModel.getSustainDamage()
                                && !oldGloryFighter
                                && !bulwarkShip
                                && (metailUsed || unitModel.getUnitType() == UnitType.Fighter))
                        || ((!unitModel.getIsShip()
                                        && !(ButtonHelper.doesPlayerHaveFSHere("nekro_flagship", player, tile)
                                                || ButtonHelper.doesPlayerHaveFSHere(
                                                        "sigma_nekro_flagship_2", player, tile)))
                                && !isNomadMechApplicable(player, (noMechPowers || spaceCannonOffence), unitKey)))
                    continue;
                if (!unitModel.getIsShip() && spaceCannonOffence) {
                    continue;
                }
                if (!player.hasTech("resjolr")
                        && "warsun".equalsIgnoreCase(unitModel.getBaseType())
                        && ButtonHelper.isLawInPlay(game, "schematics")) continue;
                String unitName = unitKey.unitName();

                if ("dreadnought".equalsIgnoreCase(unitName) && player.hasUpgradedUnit("dn2")) continue;

                // Get damaged units count
                int damagedUnits = (unitHolder.getUnitDamage() != null)
                        ? unitHolder.getUnitDamage().getOrDefault(unitKey, 0)
                        : 0;
                int totalUnits = unitEntry.getValue() - damagedUnits;
                if (oldGloryFighter) {
                    totalUnits = Math.min(totalUnits, oldGloryFighterSustains);
                } else if (bulwarkShip) {
                    totalUnits = Math.min(totalUnits, bulwarkShipSustains);
                } else if (!unitModel.getSustainDamage() && !metailUsed && totalUnits > 0) {
                    totalUnits = 1;
                    metailUsed = true;
                }
                int min = calculateMinHits(player, unitModel, hits, totalUnits);

                if (min > 0
                        && (!stuffNotToSustain.contains(unitModel.getBaseType().toLowerCase())
                                || !opponentCanDirectHit)) {
                    hits -= min * (ButtonHelper.doesSustainCancelTwoHits(player, unitModel) ? 2 : 1);
                    repairableUnitsByUnitKey.computeIfPresent(unitKey, (key, value) -> value += min);

                    if (!justSummarizing) {
                        msg.append(hitLine("combat.assign.sustained", min, unitModel.getUnitEmoji(), player, game));
                        tile.addUnitDamage("space", unitKey, min);
                        StonebornUnitHandler.syncMobileMountainDamage(game, player, unitKey);
                        CommanderUnlockCheckService.checkPlayer(player, "ponthous");
                        if (unitModel.getIsShip()) {
                            sustainedShip = true;
                        }
                        if ("vanguard_flagship".equals(unitModel.getId())) {
                            sustainedFlagbearer = true;
                        }
                        if (oldGloryFighter) {
                            PonthousUnitHandler.consumeTemporaryFighterSustain(game, player, tile, min);
                            oldGloryFighterSustains -= min;
                        }
                        if ("vanguard_flagship".equals(unitModel.getId())
                                && event instanceof ButtonInteractionEvent buttonEvent) {
                            VanguardUnitHandler.recordSpaceCombatHitAssignment(
                                    game,
                                    player,
                                    tile,
                                    min * (ButtonHelper.doesSustainCancelTwoHits(player, unitModel) ? 2 : 1));
                            VanguardUnitHandler.offerFlagbearerAfterSustain(buttonEvent, game, player, tile);
                            LostLegaciesRelicHandler.finishNeutralReplacementBatch(event, game);
                            ButtonHelper.deleteMessage(buttonEvent);
                            return msg.toString();
                        }
                        for (int x = 0; x < min; x++) {
                            ButtonHelperCommanders.resolveLetnevCommanderCheck(player, game, event);
                        }
                    } else {
                        msg.append(hitLine("combat.assign.wouldSustain", min, unitModel.getUnitEmoji(), player, game));
                    }
                }
            }
        }
        if (!justSummarizing && ashenAshfallSustains > 0) {
            AshenUnitHandler.offerAshfallEngineOnAutoSustain(event, game, player, tile, ashenAshfallSustains);
        }
        List<String> assignHitOrder = new ArrayList<>(List.of(
                "fighter",
                "destroyer",
                "cruiser",
                "remainingSustains",
                "nraShenanigans",
                "carrier",
                "dreadnought",
                "flagship",
                "cavalry",
                "thedeep",
                "celagrom",
                "aurelion",
                "lady",
                "tyrantslament",
                "warsun"));
        if (spaceCannonOffence) {
            assignHitOrder = new ArrayList<>(List.of(
                    "fighter",
                    "destroyer",
                    "cruiser",
                    "remainingSustains",
                    "carrier",
                    "dreadnought",
                    "flagship",
                    "cavalry",
                    "thedeep",
                    "celagrom",
                    "aurelion",
                    "lady",
                    "tyrantslament",
                    "warsun"));
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player) {
                    continue;
                }
                if (!game.getStoredValue(p2.getFaction() + "graviton").isEmpty()) {
                    assignHitOrder = new ArrayList<>(List.of(
                            "destroyer",
                            "cruiser",
                            "remainingSustains",
                            "dreadnought",
                            "carrier",
                            "flagship",
                            "cavalry",
                            "thedeep",
                            "celagrom",
                            "aurelion",
                            "lady",
                            "tyrantslament",
                            "warsun",
                            "fighter"));
                    if (!justSummarizing) {
                        game.setStoredValue(p2.getFaction() + "graviton", "");
                    }
                }
            }
        }
        List<String> precisionTargetTypes = PrecisionTargetingLLButtonHandler.getTargetUnitTypes(game, player, tile);
        if (!precisionTargetTypes.isEmpty()) {
            assignHitOrder.removeAll(precisionTargetTypes);
            assignHitOrder.addAll(0, precisionTargetTypes);
        }
        for (String thingToHit : assignHitOrder) {
            if (hits <= 0) continue;

            boolean isNraShenanigans = "nraShenanigans".equalsIgnoreCase(thingToHit);
            boolean isRemainingSustains = "remainingSustains".equalsIgnoreCase(thingToHit);
            if (isRemainingSustains && numSustains < 1) continue;
            for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                UnitKey unitKey = unitEntry.getKey();
                if (!player.unitBelongsToPlayer(unitKey)) continue;

                UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                if (unitModel == null) continue;

                String unitName = unitKey.unitName();
                int totalUnits = unitEntry.getValue();
                int damagedUnits = unitHolder.getUnitDamage() != null
                        ? unitHolder.getUnitDamage().getOrDefault(unitKey, 0)
                        : 0;
                int effectiveUnits = totalUnits;
                if (isRemainingSustains) {
                    effectiveUnits -= damagedUnits;
                }
                int min = (ButtonHelper.doesSustainCancelTwoHits(player, unitModel) && isRemainingSustains)
                        ? Math.min(effectiveUnits, (hits + 1) / 2)
                        : Math.min(effectiveUnits, hits);
                if (isNraShenanigans
                        && player.hasUnit("naaz_mech_space")
                        && "mech".equalsIgnoreCase(unitName)
                        && min > 0) {
                    hits -= min;
                    repairableUnitsByUnitKey.computeIfPresent(unitKey, (key, value) -> value -= min);
                    if (!justSummarizing) {
                        var unit = new ParsedUnit(unitKey, min, unitHolder.getName());
                        DestroyUnitService.destroyUnit(event, tile, game, unit, !spaceCannonOffence);
                        msg.append(hitLine("combat.assign.destroyed", min, unitModel.getUnitEmoji(), player, game));
                    } else {
                        msg.append(hitLine("combat.assign.wouldDestroy", min, unitModel.getUnitEmoji(), player, game));
                    }
                    continue; // Skip to the next unit
                } else if (isRemainingSustains
                        && unitModel.getIsShip()
                        && unitModel.getSustainDamage()
                        && min > 0
                        && opponentCanDirectHit) {
                    if (!player.hasTech("resjolr")
                            && (ThurvialiUnitHandler.isStructureUnitAbilitySuppressed(player, unitHolder, unitModel)
                                    || ("warsun".equalsIgnoreCase(unitModel.getBaseType())
                                            && ButtonHelper.isLawInPlay(game, "schematics")))) {
                        continue;
                    }
                    if (!stuffNotToSustain.contains(unitName.toLowerCase())
                            || ("dreadnought".equalsIgnoreCase(unitName) && player.hasUpgradedUnit("dn2"))) {
                        continue; // Skip to the next unit since these sustains are already handled
                    }
                    hits -= min;
                    if (ButtonHelper.doesSustainCancelTwoHits(player, unitModel)) {
                        hits -= min;
                    }

                    if (!justSummarizing) {
                        tile.addUnitDamage("space", unitKey, min);
                        StonebornUnitHandler.syncMobileMountainDamage(game, player, unitKey);
                        CommanderUnlockCheckService.checkPlayer(player, "ponthous");
                        sustainedShip = true;
                        if ("vanguard_flagship".equals(unitModel.getId())) {
                            sustainedFlagbearer = true;
                        }
                        handleLetnevCommanderCheck(player, game, event, min);
                        msg.append(hitLine("combat.assign.sustained", min, unitModel.getUnitEmoji(), player, game));
                    } else {
                        msg.append(hitLine("combat.assign.wouldSustain", min, unitModel.getUnitEmoji(), player, game));
                    }

                    continue; // Skip to the next unit
                }

                // Handle general case of destroying units
                if (unitName.equalsIgnoreCase(thingToHit) && min > 0) {
                    hits -= min;
                    repairableUnitsByUnitKey.computeIfPresent(unitKey, (key, value) -> value -= min);
                    destroyForHits(
                            event,
                            game,
                            tile,
                            unitHolder,
                            unitKey,
                            unitModel,
                            min,
                            justSummarizing,
                            spaceCannonOffence,
                            player,
                            msg);
                }
            }
        }
        for (UnitKey unitKey : shipsOutsideHitOrder(player, units, assignHitOrder)) {
            if (hits <= 0) break;
            int min = Math.min(units.get(unitKey), hits);
            hits -= min;
            repairableUnitsByUnitKey.computeIfPresent(unitKey, (key, value) -> value -= min);
            destroyForHits(
                    event,
                    game,
                    tile,
                    unitHolder,
                    unitKey,
                    player.getUnitFromUnitKey(unitKey),
                    min,
                    justSummarizing,
                    spaceCannonOffence,
                    player,
                    msg);
        }
        if (!justSummarizing && hits > 0) {
            logHitsLeftWithShipsRemaining(game, player, unitHolder, hits);
        }

        // Remove floating infantry and mechs if everything else is dead
        if (hits >= 0 && !FoWHelper.playerHasActualShipsInSystem(player, tile)) {
            for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                UnitKey unitKey = unitEntry.getKey();
                if (!player.unitBelongsToPlayer(unitKey) || unitEntry.getValue() <= 0) continue;

                UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                if (unitModel == null) continue;

                String unitName = unitKey.unitName();

                if (("mech".equalsIgnoreCase(unitName) || "infantry".equalsIgnoreCase(unitName))
                        && !((ButtonHelper.doesPlayerHaveFSHere("nekro_flagship", player, tile)
                                        || ButtonHelper.doesPlayerHaveFSHere("sigma_nekro_flagship_1", player, tile)
                                        || ButtonHelper.doesPlayerHaveFSHere("sigma_nekro_flagship_2", player, tile))
                                || unitHolder.getUnitCount(UnitType.Spacedock, player.getColor()) > 0)) {

                    int min = unitEntry.getValue();
                    if (!justSummarizing) {
                        var unit = new ParsedUnit(unitKey, min, unitHolder.getName());
                        RemoveUnitService.removeUnit(event, tile, game, unit);
                        if (unit.unitKey().unitType() == UnitType.Infantry)
                            ButtonHelper.resolveInfantryRemoval(player, min, tile);
                        msg.append(hitLine("combat.assign.removed", min, unitModel.getUnitEmoji(), player, game));
                    } else {
                        msg.append(hitLine("combat.assign.wouldRemove", min, unitModel.getUnitEmoji(), player, game));
                    }
                }
            }
            if (!justSummarizing
                    && !player.isActivePlayer()
                    && !game.isFowMode()
                    && event != null
                    && game.getActivePlayer() != null
                    && player.isRealPlayer()
                    && game.getStoredValue("mahactHeroTarget").isEmpty()) {
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), opponentFinishedAssigning(game));
            }
            if (!justSummarizing
                    && !player.isActivePlayer()
                    && FoWHelper.isFogQol01(game)
                    && game.getActivePlayer() != null
                    && player.isRealPlayer()
                    && game.getStoredValue("mahactHeroTarget").isEmpty()) {
                MessageHelper.sendPrivateMessageToPlayer(game.getActivePlayer(), game, opponentFinishedAssigning(game));
            }
        }

        // Repair units with Duranium Armor if repairable units still exist
        repairableUnitsByUnitKey.values().removeIf(value -> value == 0);
        if (!repairableUnitsByUnitKey.isEmpty()) {
            for (Map.Entry<UnitKey, Integer> unitEntry : repairableUnitsByUnitKey.entrySet()) {
                UnitKey unitKey = unitEntry.getKey();
                if (!player.unitBelongsToPlayer(unitKey) || unitEntry.getValue() <= 0) continue;

                UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                if (unitModel == null) continue;

                int damagedUnits = unitHolder.getUnitDamage() != null
                        ? unitHolder.getUnitDamage().getOrDefault(unitKey, 0)
                        : 0;
                if (damagedUnits > 0 && unitModel.getIsShip()) {
                    if (!justSummarizing) {
                        msg.append(
                                hitLine("combat.assign.repairedDuranium", 1, unitModel.getUnitEmoji(), player, game));
                        tile.removeUnitDamage("space", unitKey, 1);
                        ChoirUnitHandler.offerLastPassageInfantry(game, player, tile, unitKey);
                        StonebornUnitHandler.syncMobileMountainDamage(game, player, unitKey);
                    } else {
                        msg.append(hitLine(
                                "combat.assign.wouldRepairDuranium", 1, unitModel.getUnitEmoji(), player, game));
                    }
                    break;
                }
            }
        }
        if (!justSummarizing) {
            LostLegaciesRelicHandler.finishNeutralReplacementBatch(event, game);
        }
        if (!justSummarizing && event instanceof ButtonInteractionEvent bevent) {
            ThirtyKSecretHooks.afterCombatHits(game, player, tile, unitHolder, "spacecombat");
            FogSecretHooks.afterCombatHits(game, player, tile, unitHolder, "spacecombat");
            ThirtyKExploreHooks.afterSpaceCombatHits(event, game, player, tile, "spacecombat");
            ThirtyKActionCardHooks.afterCombatHitsAssigned(game, tile, "spacecombat");
            if (sustainedFlagbearer) {
                VanguardUnitHandler.offerFlagbearerAfterSustain(bevent, game, player, tile);
            }
            bevent.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        }
        return msg.toString();
    }

    public static List<Button> getRemoveThisTypeOfUnitButton(Player player, Game game, String unit) {
        return getRemoveThisTypeOfUnitButton(player, game, unit, false);
    }

    public static List<Button> getRemoveThisTypeOfUnitButton(
            Player player, Game game, String unit, boolean canBeLocked) {
        return getRemoveThisTypeOfUnitButton(player, game, unit, canBeLocked, false);
    }

    public static List<Button> getRemoveThisTypeOfUnitButton(
            Player player, Game game, String unit, boolean canBeLocked, boolean destroy) {
        List<Button> buttons = new ArrayList<>();
        UnitType type = Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColorID())
                .unitType();
        for (Tile tile : CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, type)) {
            for (UnitHolder uH : tile.getUnitHolders().values()) {
                if (uH.getUnitCount(type, player.getColor()) > 0) {
                    if (!CommandCounterHelper.hasCC(player, tile)
                            || canBeLocked
                            || type == UnitType.Fighter
                            || type == UnitType.Infantry
                            || game.getActiveSystem().equalsIgnoreCase(tile.getPosition())) {
                        String planetName =
                                uH instanceof Planet p ? p.getPlanetModel().localizedName(Lang.of(game)) : null;
                        String id = "removeThisTypeOfUnit_" + type.humanReadableName() + "_" + tile.getPosition() + "_"
                                + uH.getName() + "_" + player.getColor() + (destroy ? "_destroy" : "");
                        buttons.add(Buttons.red(
                                id,
                                TacticalActionMessages.removeUnitButton(
                                        type.humanReadableName(),
                                        tile.getRepresentationForButtons(Lang.of(game)),
                                        planetName),
                                Lang.of(player)));
                    }
                }
            }
        }
        buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));
        return buttons;
    }

    @ButtonHandler("removeThisTypeOfUnit_")
    public static void removeThisTypeOfUnit(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String[] parts = buttonID.split("_");
        String unit = parts[1].toLowerCase().replace(" ", "").replace("'", "");
        String tilePos = parts[2];
        Tile tile = game.getTileByPosition(tilePos);
        String unitH = parts[3];
        UnitHolder uH = tile.getUnitHolders().get(unitH);
        String color = player.getColor();
        if (parts.length > 4) {
            color = parts[4];
        }
        boolean forceDestroy = parts.length > 5 && "destroy".equals(parts[5]);
        if (!forceDestroy && color.equalsIgnoreCase(player.getColor())) {
            List<RemovedUnit> units = RemoveUnitService.removeUnits(
                    event, tile, game, color, "1 " + unit + " " + unitH.replace("space", ""));
            if (Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColorID())
                            .unitType()
                    == UnitType.Fighter) {
                for (Player p2 : game.getRealPlayersExcludingThis(player)) {
                    if (p2.ownsUnit("tf-vortexer")) {
                        for (String pos : Adjacency.of(game, p2).withSelf().into(tile.getPosition())) {
                            if (game.getTileByPosition(pos).getSpaceUnitHolder().getUnitCount(UnitType.Carrier, p2)
                                    > 0) {
                                // TODO: break? Carriers in two systems in range capture one fighter twice.
                                CaptureUnitService.executeCapture(event, game, p2, units.getFirst());
                            }
                        }
                    }
                }
            }
        } else {
            DestroyUnitService.destroyUnits(
                    event, tile, game, color, "1 " + unit + " " + unitH.replace("space", ""), false);
        }

        if (uH.getUnitCount(
                        Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColorID())
                                .unitType(),
                        color)
                < 1) {
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                TacticalActionMessages.removedUnit(
                                player, color, unit, unitH, tile.getRepresentationForButtons(game, player))
                        .build(player));
    }

    public static List<Button> getRemoveNCaptureThisTypeOfUnitButton(
            Player player, Game game, String unit, Player vuilraith) {
        List<Button> buttons = new ArrayList<>();
        UnitType type = Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColorID())
                .unitType();
        for (Tile tile : CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, type)) {
            for (UnitHolder uH : tile.getUnitHolders().values()) {
                if (uH.getUnitCount(type, player.getColor()) > 0) {
                    if (!CommandCounterHelper.hasCC(player, tile)
                            || type == UnitType.Fighter
                            || type == UnitType.Infantry
                            || game.getActiveSystem().equalsIgnoreCase(tile.getPosition())) {
                        String humanReadableName = type.humanReadableName();
                        buttons.add(Buttons.red(
                                "removeNCaptureThisTypeOfUnit_" + humanReadableName + "_" + tile.getPosition() + "_"
                                        + uH.getName() + "_" + vuilraith.getColor(),
                                TacticalActionMessages.captureUnitButton(
                                        humanReadableName, tile.getRepresentation(Lang.of(game)), uH.getName()),
                                Lang.of(player)));
                    }
                }
            }
        }
        buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));
        return buttons;
    }

    @ButtonHandler("removeNCaptureThisTypeOfUnit_")
    public static void removeNCaptureThisTypeOfUnit(
            String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String unit = buttonID.split("_")[1].toLowerCase().replace(" ", "").replace("'", "");
        String tilePos = buttonID.split("_")[2];
        Tile tile = game.getTileByPosition(tilePos);
        String unitH = buttonID.split("_")[3];
        UnitHolder uH = tile.getUnitHolders().get(unitH);
        Player vuilraith = game.getPlayerFromColorOrFaction(buttonID.split("_")[4]);

        RemoveUnitService.removeUnits(
                event, tile, game, player.getColor(), "1 " + unit + " " + unitH.replace("space", ""));
        AddUnitService.addUnits(event, player.getNomboxTile(), game, vuilraith.getColor(), "1 " + unit);
        if (uH.getUnitCount(
                        Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColorID())
                                .unitType(),
                        player.getColor())
                < 1) {
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                TacticalActionMessages.capturedUnit(
                                player, unit, unitH, tile.getRepresentationForButtons(game, player), vuilraith)
                        .build(player));
    }

    public static void infiltratePlanet(Player player, Game game, UnitHolder uH, ButtonInteractionEvent event) {
        int sdAmount = 0;
        int pdsAmount = 0;
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            sdAmount += uH.getUnitCount(UnitType.Spacedock, p2.getColor());
            if (uH.getUnitCount(UnitType.Spacedock, p2.getColor()) > 0) {
                RemoveUnitService.removeUnits(
                        event,
                        game.getTileFromPlanet(uH.getName()),
                        game,
                        p2.getColor(),
                        sdAmount + " sd " + uH.getName());
            }
            pdsAmount = uH.getUnitCount(UnitType.Pds, p2.getColor()) + pdsAmount;
            if (uH.getUnitCount(UnitType.Pds, p2.getColor()) > 0) {
                RemoveUnitService.removeUnits(
                        event,
                        game.getTileFromPlanet(uH.getName()),
                        game,
                        p2.getColor(),
                        pdsAmount + " pds " + uH.getName());
            }
        }
        if (pdsAmount > 0) {
            if (player.hasAnyUnit("mirveda_pds", "mirveda_pds2")) {
                AddUnitService.addUnits(
                        event, game.getTileFromPlanet(uH.getName()), game, player.getColor(), pdsAmount + " pds");
            } else {
                AddUnitService.addUnits(
                        event,
                        game.getTileFromPlanet(uH.getName()),
                        game,
                        player.getColor(),
                        pdsAmount + " pds " + uH.getName());
            }
        }
        if (sdAmount > 0) {
            if (player.hasUnit("saar_spacedock") || player.hasUnit("saar_spacedock2")) {
                AddUnitService.addUnits(
                        event, game.getTileFromPlanet(uH.getName()), game, player.getColor(), sdAmount + " sd");
            } else {
                AddUnitService.addUnits(
                        event,
                        game.getTileFromPlanet(uH.getName()),
                        game,
                        player.getColor(),
                        sdAmount + " sd " + uH.getName());
            }
        }
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                TacticalActionMessages.infiltrated(
                                player, pdsAmount, sdAmount, Helper.getPlanetRepresentation(uH.getName(), game))
                        .build(player));
        Tile tile = game.getTileFromPlanet(uH.getName());
        int productionVal = Helper.getProductionValue(player, game, tile, false);
        if (productionVal > 0 && player == game.getActivePlayer()) {
            String id = player.factionButtonChecker() + "tacticalActionBuild_" + tile.getPosition();
            Button button = Buttons.green(id, TacticalMessages.buildButton(productionVal), Lang.of(player));
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getChannel(),
                    TacticalActionMessages.infiltrateBuild(player, Helper.getPlanetRepresentation(uH.getName(), game))
                            .build(player),
                    List.of(button));
        }
        PlayerAreaWarningService.warnPlayer(game, player);
    }

    public static List<Button> getRalnelCommanderButtons(Player player, Game game, String pos1) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        for (String pos2 : Adjacency.of(game, player).forMovement().from(pos1)) {
            Tile targetTile = game.getTileByPosition(pos2);
            if (!canRetreatTo(game, player, targetTile, true, false)) {
                continue; // skip invalid systems
            }
            buttons.add(Buttons.gray(
                    factionChecker + "ralnelCStep3_" + pos2 + "_" + pos1,
                    targetTile.getRepresentationForButtons(game, player)));
        }
        return buttons;
    }

    public static List<Button> getRetreatSystemButtons(
            Player player, Game game, String pos1, boolean skilled, boolean feint) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        String skilledS = "";
        if (skilled) {
            skilledS = "_skilled";
        }
        if (feint) {
            skilledS += "feint";
        }
        Set<String> positions = getRetreatPositions(player, game, pos1);
        for (String pos2 : positions) {
            Tile tile = game.getTileByPosition(pos2);
            if (tile == null || VaylerianUnitHandler.isRetreatBlocked(game, player, pos1, pos2)) {
                continue;
            }
            boolean skipNonFrontierEmptySystem = !Mapper.getFrontierTileIds().contains(tile.getTileID())
                    && tile.getPlanetUnitHolders().isEmpty()
                    && tile.getUnitHolders().size() != 2;
            if (pos1.equalsIgnoreCase(pos2) || skipNonFrontierEmptySystem) {
                continue; // skip empty systems like hyperlanes
            }
            if (canRetreatTo(game, player, tile, skilled, feint)) {
                buttons.add(Buttons.gray(
                        factionChecker + "retreatUnitsFrom_" + pos1 + "_" + pos2 + skilledS,
                        TacticalActionMessages.retreatToButton(tile.getRepresentationForButtons(game, player)),
                        Lang.of(player)));
            }
        }
        Tile queensMemoryTile = WftvMonumentsHandler.getQueensMemoryRetreatTile(game, player, pos1, positions);
        if (queensMemoryTile != null
                && !VaylerianUnitHandler.isRetreatBlocked(game, player, pos1, queensMemoryTile.getPosition())
                && canRetreatTo(game, player, queensMemoryTile, skilled, feint)) {
            buttons.add(Buttons.gray(
                    factionChecker + "retreatUnitsFrom_" + pos1 + "_" + queensMemoryTile.getPosition() + skilledS,
                    Msg.of("common.retreatToExhaustsQueenSMemory.button")
                            .with("system", queensMemoryTile.getRepresentationForButtons(game, player))
                            .build(game)));
        }
        Tile home = player.getHomeSystemTile();
        if (player.hasAbility("harvest_blue")
                && !player.getExhaustedAbilities().contains("harvest_blue")
                && pos1.equals(game.getActiveSystem())
                && home != null
                && !pos1.equals(home.getPosition())
                && !VaylerianUnitHandler.isRetreatBlocked(game, player, pos1, home.getPosition())
                && canRetreatTo(game, player, home, skilled, feint)) {
            buttons.add(Buttons.green(
                    factionChecker + "migoRetreatHome_" + pos1 + "_" + home.getPosition() + skilledS,
                    "Retreat to Home System",
                    FactionEmojis.migo));
        }
        return buttons;
    }

    public static Set<String> getRetreatPositions(Player player, Game game, String pos1) {
        Set<String> positions = Adjacency.of(game, player).forMovement().from(pos1);
        if (pos1.equals(game.getActiveSystem())
                && game.playerHasLeaderUnlockedOrAlliance(player, "brynfolkcommander")) {
            Set<String> adjacentPositions = new HashSet<>(positions);
            for (String adjacentPosition : adjacentPositions) {
                positions.addAll(Adjacency.of(game, player).forMovement().from(adjacentPosition));
            }
            positions.remove(pos1);
        }
        Tile helheimTile = game.getTileFromPlanet("helheim");
        if (player.hasPlanet("helheim")
                && helheimTile != null
                && !game.getActiveSystem().isEmpty()
                && (pos1.equals(game.getActiveSystem()) || pos1.equals(helheimTile.getPosition()))) {
            positions.add(pos1.equals(game.getActiveSystem()) ? helheimTile.getPosition() : game.getActiveSystem());
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "nokarcommander") && player.getHomeSystemTile() != null) {
            positions.addAll(FoWHelper.getAdjacentTiles(game, player.getHomeSystemPosition(), player, false));
        }
        if (player.hasUnlockedBreakthrough("ghotibt") || player.hasUnlockedBreakthrough("deepbt")) {
            Set<String> visible = game.isFowMode() ? FoWHelper.getTilePositionsToShow(game, player) : null;
            positions.addAll(FoWHelper.getEmptyTiles(game).stream()
                    .map(Tile::getPosition)
                    .filter(position -> visible == null || visible.contains(position))
                    .collect(Collectors.toSet()));
        }
        return positions;
    }

    private static boolean canRetreatTo(Game game, Player player, Tile tile, boolean skilledRetreat, boolean feint) {
        if ((tile.isAsteroidField()
                        && !tile.isZelianAsteroidField()
                        && !player.hasTech("amd")
                        && !player.hasTech("wavelength")
                        && !player.getRelics().contains("circletofthevoid"))
                || (tile.isSupernova(game, player)
                        && !TheodisiMonumentsHandler.ignoresThroneAnomalies(game, player, tile)
                        && !player.hasTech("mr")
                        && !player.getRelics().contains("circletofthevoid"))
                || FoWHelper.otherPlayersHaveShipsInSystem(player, tile, game)) {
            return false;
        }
        if (skilledRetreat && !feint) {
            return true;
        }
        if (Tile.playerCanRetreatHere(player).test(tile)) {
            return true;
        }
        return !FoWHelper.otherPlayersHaveUnitsInSystem(player, tile, game)
                && (player.hasTech("det") || player.hasTech("absol_det") || player.hasTech("antimatter"));
    }

    public static List<Button> getRetreatingGroundTroopsButtons(Player player, Game game, String pos1, String pos2) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        SupportedLanguage lang = Lang.of(player);
        Map<String, String> planetRepresentations = Mapper.getPlanetRepresentations();
        Tile tile = game.getTileByPosition(pos1);
        for (Map.Entry<String, UnitHolder> entry : tile.getUnitHolders().entrySet()) {
            String name = entry.getKey();
            UnitHolder unitHolder = entry.getValue();
            if (unitHolder instanceof Planet) {
                int limit = unitHolder.getUnitCount(UnitType.Infantry, player.getColor());
                for (int x = 1; x < limit + 1; x++) {
                    if (x > 2) {
                        break;
                    }
                    String id = factionChecker
                            + RetreatGroundUnitsIds.format(pos1, pos2, x, "infantry", unitHolder.getName(), false);
                    Msg label = TacticalActionMessages.retreatGroundButton(
                            "infantry", x, Helper.getPlanetRepresentation(unitHolder.getName(), game));
                    buttons.add(Buttons.green(id, label, lang, UnitEmojis.infantry));
                }
                limit = unitHolder.getUnitCount(UnitType.Mech, player.getColor());
                for (int x = 1; x < limit + 1; x++) {
                    if (x > 2) {
                        break;
                    }
                    String id = factionChecker
                            + RetreatGroundUnitsIds.format(pos1, pos2, x, "mech", unitHolder.getName(), false);
                    Msg label = TacticalActionMessages.retreatGroundButton(
                            "mech", x, Helper.getPlanetRepresentation(unitHolder.getName(), game));
                    buttons.add(Buttons.green(id, label, lang, UnitEmojis.mech));
                }
                if (player.hasAbility("miniaturization")) {
                    limit = unitHolder.getUnitCount(UnitType.Pds, player.getColor());
                    for (int x = 1; x < limit + 1; x++) {
                        if (x > 2) {
                            break;
                        }
                        String id = factionChecker
                                + RetreatGroundUnitsIds.format(pos1, pos2, x, "pds", unitHolder.getName(), false);
                        Msg label = TacticalActionMessages.retreatGroundButton(
                                "pds", x, Helper.getPlanetRepresentation(unitHolder.getName(), game));
                        buttons.add(Buttons.green(id, label, lang, UnitEmojis.pds));
                    }
                    limit = unitHolder.getUnitCount(UnitType.Spacedock, player.getColor());
                    for (int x = 1; x < limit + 1; x++) {
                        if (x > 2) {
                            break;
                        }
                        String id = factionChecker
                                + RetreatGroundUnitsIds.format(pos1, pos2, x, "spacedock", unitHolder.getName(), false);
                        Msg label = TacticalActionMessages.retreatGroundButton(
                                "spacedock", x, Helper.getPlanetRepresentation(unitHolder.getName(), game));
                        buttons.add(Buttons.green(id, label, lang, UnitEmojis.spacedock));
                    }
                }
            }
        }
        String doneId = KolleccUnitHandler.hasRetreat(game, player, pos1, pos2)
                ? "kolleccFinishRetreat_" + pos1 + "_" + pos2
                : "deleteButtons";
        Button concludeMove = Buttons.gray(factionChecker + doneId, Msg.of("tactical.retreat.done.button"), lang);
        buttons.add(concludeMove);
        CommanderUnlockCheckService.checkPlayer(player, "naaz", "empyrean");
        return buttons;
    }

    @ButtonHandler("doneLanding")
    public static void finishLanding(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        if (DoneLandingIds.echoesPrompt(buttonID)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), event.getMessage().getContentRaw());
        }

        String message = Msg.of("tactical.landing.finished").build(player);
        ButtonHelperFactionSpecific.checkBlockadeStatusOfEverything(player, game, event);
        MonumentsPoKButtonHandler.checkIfPanopticonIsBlockaded(game, event);
        MonumentsTEButtonHandler.checkSeraphDataCenterBlockade(event, game);
        BeansMonumentHandler.checkSpaceMonumentBlockades(game, event);
        Tile tile = null;
        if (buttonID.contains("_")) {
            tile = game.getTileByPosition(buttonID.split("_")[1]);
        } else {
            tile = game.getTileByPosition(game.getActiveSystem());
        }
        TeHelperGeneral.addStationsToPlayArea(event, game, tile);
        for (UnitHolder unitHolder : tile.getPlanetUnitHolders()) {
            LoreService.showPlanetLore(player, game, unitHolder.getName(), LoreService.TRIGGER.MOVED);
            Player planetController = game.getPlayerThatControlsPlanet(unitHolder.getName());
            if (planetController != null
                    && planetController != player
                    && planetController.hasLeaderUnlocked("kalorahero")) {
                KaloraLeaderHandler.offerFlashpointButton(game, player, planetController, tile, unitHolder.getName());
            }
            List<Player> players = ButtonHelper.getPlayersWithUnitsOnAPlanet(game, tile, unitHolder.getName());
            Player player2 = player;
            for (Player p2 : players) {
                if (p2 != player && !player.getAllianceMembers().contains(p2.getFaction())) {
                    player2 = p2;
                    if (p2.getPlanetsAllianceMode().contains(unitHolder.getName())) {
                        break;
                    }
                }
            }
            boolean deployedDaedalonIntoCoexistence =
                    TnelisUnitHandler.consumeDeployCoexistence(game, player, tile, unitHolder);
            boolean mendedGroveCoexistence = KhraskBreakthroughService.consumeCoexistence(game, player, unitHolder);
            if (player != player2
                    && players.contains(player)
                    && !deployedDaedalonIntoCoexistence
                    && !mendedGroveCoexistence) {
                boolean edynAgentCanBeUsedByLandingPlayer =
                        EdynBrAgent.canUseToAllowCoexistence(game, player, player, unitHolder);
                boolean anotherEdynAgentCanBeUsed = game.getRealPlayers().stream()
                        .anyMatch(agentOwner ->
                                EdynBrAgent.canUseToAllowCoexistence(game, agentOwner, player, unitHolder));
                if (anotherEdynAgentCanBeUsed) {
                    EdynBrAgent.offerCoexistence(game, player, unitHolder);
                }
                if (!TwilightsFallMonumentsButtonHandler.preventsCoexistence(game, tile)
                        && (player2.hasUnlockedBreakthrough("titansbt")
                                || player.hasUnlockedBreakthrough("titansbt")
                                || (player.hasUnit("firmament_mech")
                                        && unitHolder.getUnitCount(UnitType.Mech, player) > 0)
                                || (player2.hasUnit("firmament_mech")
                                        && unitHolder.getUnitCount(UnitType.Mech, player2) > 0)
                                || player.hasAbility("researchteam")
                                || player.hasTech("dsxingstar")
                                || player.hasAbility("raider_coves")
                                || player.hasUnit("tf-ambassador")
                                || TaBreakthroughHandler.canUseSafeHavensCoexistence(game, player, unitHolder.getName())
                                || TaBreakthroughHandler.canUseSafeHavensCoexistence(
                                        game, player2, unitHolder.getName())
                                || MonumentsService.canUseNaaluMonumentCoexistence(game, player, unitHolder.getName())
                                || XinUnitHandler.canUseStarSentinelCoexistence(player, unitHolder)
                                || XinUnitHandler.canUseStarSentinelCoexistence(player2, unitHolder)
                                || MigoBreakthroughHandler.canUseYthicSymbiosis(game, player2, unitHolder.getName())
                                || player2.hasAbility("researchteam"))) {
                    String planetName = Helper.getPlanetRepresentation(unitHolder.getName(), game);
                    SupportedLanguage lang = Lang.of(player);
                    String msg = TacticalActionMessages.combatOrCoexistence(player, planetName)
                            .build(player);
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.red(
                            player.factionButtonChecker() + "startCombatOn_" + unitHolder.getName(),
                            Msg.of("common.engageCombat.button"),
                            lang));
                    if (player.hasUnlockedBreakthrough("titansbt")
                            || (player.hasUnit("firmament_mech") && unitHolder.getUnitCount(UnitType.Mech, player) > 0)
                            || player.hasAbility("researchteam")
                            || player.hasTech("dsxingstar")
                            || player.hasAbility("raider_coves")
                            || player.hasUnit("tf-ambassador")
                            || TaBreakthroughHandler.canUseSafeHavensCoexistence(game, player, unitHolder.getName())
                            || MonumentsService.canUseNaaluMonumentCoexistence(game, player, unitHolder.getName())
                            || XinUnitHandler.canUseStarSentinelCoexistence(player, unitHolder)) {
                        if (TaBreakthroughHandler.canUseSafeHavensCoexistence(game, player, unitHolder.getName())) {
                            buttons.add(
                                    TaBreakthroughHandler.getSafeHavensCoexistenceButton(player, unitHolder.getName()));
                        }
                        buttons.add(Buttons.green(
                                player.factionButtonChecker() + "enterCoexistence_" + unitHolder.getName(),
                                Msg.of("tactical.landing.enterCoexistence.button"),
                                lang));
                    } else {
                        buttons.add(Buttons.green(
                                player.factionButtonChecker() + "deleteButtons",
                                Msg.of("tactical.landing.coexistence.button"),
                                lang));
                    }
                    if (edynAgentCanBeUsedByLandingPlayer) {
                        buttons.add(EdynBrAgent.coexistenceButton(player, player, unitHolder.getName()));
                    }
                    MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg, buttons);
                    if (player2.getPlanets().contains(unitHolder.getName())
                            && (player2.hasAbility("researchteam")
                                    || (player2.hasUnit("firmament_mech")
                                            && unitHolder.getUnitCount(UnitType.Mech, player2) > 0)
                                    || XinUnitHandler.canUseStarSentinelCoexistence(player2, unitHolder)
                                    || TaBreakthroughHandler.canUseSafeHavensCoexistence(
                                            game, player2, unitHolder.getName())
                                    || MigoBreakthroughHandler.canUseYthicSymbiosis(
                                            game, player2, unitHolder.getName()))) {
                        buttons = new ArrayList<>();
                        if (TaBreakthroughHandler.canUseSafeHavensCoexistence(game, player2, unitHolder.getName())) {
                            buttons.add(TaBreakthroughHandler.getSafeHavensCoexistenceButton(
                                    player2, unitHolder.getName()));
                        }
                        if (MigoBreakthroughHandler.canUseYthicSymbiosis(game, player2, unitHolder.getName())) {
                            buttons.add(MigoBreakthroughHandler.getYthicSymbiosisButton(
                                    player2, player, unitHolder.getName()));
                        }
                        SupportedLanguage lang2 = Lang.of(player2);
                        buttons.add(Buttons.green(
                                player2.factionButtonChecker() + "enterCoexistence_" + unitHolder.getName(),
                                Msg.of("tactical.landing.enterCoexistence.button"),
                                lang2));
                        buttons.add(Buttons.red(
                                player2.factionButtonChecker() + "deleteButtons",
                                Msg.of("tactical.landing.combat.button"),
                                lang2));
                        msg = TacticalActionMessages.offerCoexistence(player2, planetName)
                                .build(player2);
                        MessageHelper.sendMessageToChannel(player2.getCorrectChannel(), msg, buttons);
                    }

                } else if (edynAgentCanBeUsedByLandingPlayer) {
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(EdynBrAgent.coexistenceButton(player, player, unitHolder.getName()));
                    buttons.add(Buttons.red(
                            player.factionButtonChecker() + "startCombatOn_" + unitHolder.getName(),
                            Msg.of("common.engageCombat.button"),
                            Lang.of(player)));
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCorrectChannel(),
                            Msg.of("common.youMayUseAllantToAllow")
                                    .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                                    .with("planet", Helper.getPlanetRepresentation(unitHolder.getName(), game))
                                    .build(game),
                            buttons);
                } else {
                    if (game.getStoredValue("coexistFlag").isEmpty()) {
                        StartCombatService.startGroundCombat(player, player2, game, event, unitHolder, tile);
                    }
                }
                int mechCount = unitHolder.getUnitCount(UnitType.Mech, player2.getColor());
                if (player2.ownsUnit("keleres_mech")
                        && mechCount > 0
                        && !ButtonHelper.isLawInPlay(game, "articles_war")) {
                    List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "inf");
                    Button DoneExhausting = Buttons.doneExhaustingPlanetsSpitItOut(Lang.of(game));
                    buttons.add(DoneExhausting);
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            TacticalActionMessages.keleresMech(player, mechCount)
                                    .build(player));
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCorrectChannel(),
                            Msg.of("tactical.landing.choosePlanetsToExhaust").build(player),
                            buttons);
                }
            }
            if (unitHolder.getUnitCount(UnitType.Fighter, player.getColor()) > 0) {
                List<Button> b2s = new ArrayList<>();
                SupportedLanguage lang = Lang.of(player);
                b2s.add(Buttons.green(
                        "returnFFToSpace_" + tile.getPosition(),
                        Msg.of("tactical.landing.returnFighters.button"),
                        lang));
                if (player.hasUnit("tf-morphwing")) {
                    b2s.add(Buttons.green(
                            "convertFFToInf_" + unitHolder.getName(),
                            TacticalActionMessages.convertFighterButton(
                                    Helper.getPlanetRepresentation(unitHolder.getName(), game)),
                            lang));
                }
                b2s.add(deleteTheseButtons(player));
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        TacticalActionMessages.unfogged("tactical.landing.returnFighters", player)
                                .build(player),
                        b2s);
            }
            Player neutral = game.getPlayerFromColorOrFaction("neutral");
            if (game.isMonumentToTheAgesMode()
                    && neutral != null
                    && unitHolder.getUnitCount(UnitType.Spacedock, neutral) > 0
                    && !player.getPlanets().contains(unitHolder.getName())) {
                List<Button> b2s = new ArrayList<>();
                b2s.add(Buttons.green("takeMonument_" + unitHolder.getName(), "Take Control Of Monument"));
                b2s.add(Buttons.blue("destroyMonument_" + unitHolder.getName(), "Destroy Monument"));
                b2s.add(Buttons.red(player.factionButtonChecker() + "deleteButtons", "Delete These Buttons"));
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getRepresentation(true, true)
                                + " you may use these buttons after you win any ground combat to either take control of the monument or destroy it.",
                        b2s);
            }
        }
        List<Button> systemButtons = TacticalActionService.getBuildButtons(event, game, player, tile);
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, systemButtons);
        CommanderUnlockCheckService.checkPlayer(player, "cheiran");
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static List<Button> getUnitsToDevote(
            Player player, Game game, GenericInteractionCreateEvent event, Tile tile, String devoteOrNo) {
        String factionChecker = player.factionButtonChecker();
        Set<UnitType> allowedUnits = Set.of(UnitType.Destroyer, UnitType.Cruiser);

        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, UnitHolder> entry : tile.getUnitHolders().entrySet()) {
            UnitHolder unitHolder = entry.getValue();
            Map<UnitKey, Integer> units = unitHolder.getUnits();
            if (unitHolder instanceof Planet) continue;

            Map<UnitKey, Integer> tileUnits = new HashMap<>(units);
            for (Map.Entry<UnitKey, Integer> unitEntry : tileUnits.entrySet()) {
                UnitKey unitKey = unitEntry.getKey();
                if (!player.unitBelongsToPlayer(unitKey)) continue;

                if (!allowedUnits.contains(unitKey.unitType())) {
                    continue;
                }
                UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                String prettyName = unitModel == null
                        ? unitKey.unitType().humanReadableName()
                        : unitModel.localizedName(Lang.of(game));
                String unitName = unitKey.unitName();
                Button validTile2 = Buttons.red(
                        factionChecker + "resolveDevote_" + tile.getPosition() + "_" + unitName + "_" + devoteOrNo,
                        Msg.of("combat.devotion.destroyUnit.button").with("unit", prettyName),
                        Lang.of(player),
                        unitKey.unitEmoji());
                buttons.add(validTile2);
            }
        }
        return buttons;
    }

    @ButtonHandler("convertFFToInf_")
    public static void convertFFToInf(Player player, Game game, ButtonInteractionEvent event, String buttonID) {

        UnitHolder uh = game.getUnitHolderFromPlanet(buttonID.split("_")[1]);
        String msg = TacticalActionMessages.convertedFighter(player, Helper.getPlanetRepresentation(uh.getName(), game))
                .build(player);
        RemoveUnitService.removeUnits(
                event, game.getTileFromPlanet(uh.getName()), game, player.getColor(), "1 fighter " + uh.getName());
        AddUnitService.addUnits(
                event, game.getTileFromPlanet(uh.getName()), game, player.getColor(), "1 infantry " + uh.getName());
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);

        if (uh.getUnitCount(UnitType.Fighter, player) < 1) {
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        }
    }

    @ButtonHandler("startDevotion_")
    public static void startDevotion(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        String msg = Msg.of("combat.devotion.chooseOwnUnit").withPlayer(player).build(player);
        List<Button> buttons = getUnitsToDevote(player, game, event, tile, "devote");
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
    }

    @ButtonHandler("resolveDevote_")
    public static void resolveDevote(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        List<Button> buttons = getOpposingUnitsToHit(player, game, tile, false);
        String msg = chooseOpposingUnitToHit(player, game);
        String unit = buttonID.split("_")[2];
        UnitKey unitKey = Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColor());
        var parsedUnit = new ParsedUnit(unitKey);
        DestroyUnitService.destroyUnit(event, tile, game, parsedUnit, true);
        String msg2 = Msg.of("combat.devotion.destroyedOwnUnit")
                .withPlayer(player)
                .with("unit", unitKey.unitEmoji())
                .with("tile", tile.getRepresentation(Lang.of(game)))
                .build(player);
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg2);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        String devoteOrNo = buttonID.split("_")[3];
        if ("devote".equalsIgnoreCase(devoteOrNo)) {
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
            CommanderUnlockCheckService.checkPlayer(player, "yin");
        }
    }

    private static String chooseOpposingUnitToHit(Player player, Game game) {
        return Msg.of("combat.hitOpponent.chooseOpposingUnit")
                .withPlayer(player)
                .build(player);
    }

    private static Msg hitOpponentLabel(boolean sustain, UnitState state, UnitType unit) {
        Msg msg = sustain ? Msg.of("combat.hitOpponent.sustain.button") : Msg.of("combat.hitOpponent.destroy.button");
        return msg.with("unit", UnitMessages.withState(state, unit));
    }

    private static Msg hitOpponentGroundLabel(boolean sustain, UnitState state, UnitKey unitKey) {
        Msg msg = sustain
                ? Msg.of("combat.hitOpponentGround.sustain.button")
                : Msg.of("combat.hitOpponentGround.destroy.button");
        return msg.with("color", Arg.color(unitKey.getColor()))
                .with("unit", UnitMessages.withState(state, unitKey.unitType()));
    }

    public static List<Button> getOpposingUnitsToHit(Player player, Game game, Tile tile, boolean exoHit) {
        return getOpposingUnitsToHit(player, game, tile, exoHit, false);
    }

    private static List<Button> getOpposingUnitsToHit(
            Player player, Game game, Tile tile, boolean exoHit, boolean excludeCarriers) {
        String exo = exoHit ? "exo" : "";
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
            if (unitHolder instanceof Planet && !game.isTwilightsFallMode()) continue;
            for (UnitKey unitKey : unitHolder.getUnitsByState().keySet()) {

                if (player.unitBelongsToPlayer(unitKey)) continue;
                Player p2 = game.getPlayerFromColorOrFaction(unitKey.getColor());
                if (p2 == null) {
                    continue;
                }
                UnitModel unitModel = p2.getUnitFromUnitKey(unitKey);
                if (!unitModel.getIsShip() && !game.isTwilightsFallMode()) {
                    continue;
                }
                if (excludeCarriers && unitKey.unitType() == UnitType.Carrier) {
                    continue;
                }

                String unitName = unitKey.unitName();
                boolean canSustain = ButtonHelper.unitCanSustainDamage(game, p2, tile, unitModel);
                for (UnitState state : UnitState.defaultRemoveOrder()) {
                    int amt = unitHolder.getUnitCountForState(unitKey, state);
                    if (amt == 0) continue;
                    boolean sustain = canSustain && !state.isDamaged() && !exoHit;

                    String idState = unitName;
                    idState += state.isDamaged() ? "damaged" : "";
                    idState += state.isGalvanized() ? "galvanized" : "";

                    String buttonID = player.factionButtonChecker() + "hitOpponent_" + tile.getPosition();
                    buttonID += "_" + idState + "_" + unitKey.getColor() + "_" + exo;

                    buttons.add(Buttons.red(
                            buttonID,
                            hitOpponentLabel(sustain, state, unitKey.unitType()),
                            Lang.of(player),
                            unitKey.unitEmoji()));
                }
            }
        }
        return buttons;
    }

    @ButtonHandler("magenHit_")
    public static void magenHit(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        String planet = buttonID.split("_")[1];
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("combat.magen.resolving")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .build(player));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("combat.magen.chooseOpposingUnit").withPlayer(player).build(player),
                getOpposingUnitsToHitOnGround(player, game, game.getTileFromPlanet(planet), planet, "magen"));
    }

    @ButtonHandler("ruthlessHit_")
    public static void ruthlessHit(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        String planet = buttonID.split("_")[1];
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(), player.getRepresentationNoPing() + " is resolving **Ruthless**.");
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation() + ", please choose the opposing unit to hit.",
                getOpposingUnitsToHitOnGround(player, game, game.getTileFromPlanet(planet), planet, "ruthless"));
    }

    @ButtonHandler("stealthcorpsHit_")
    public static void stealthcorpsHit(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        String planet = buttonID.split("_")[1];
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(), player.getRepresentationNoPing() + " is resolving **Stealth Corps**.");
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation() + ", please choose the opposing unit to destroy.",
                getOpposingUnitsToHitOnGround(player, game, game.getTileFromPlanet(planet), planet, "stealthcorps"));
    }

    static List<Button> getOpposingUnitsToHitOnGround(
            Player player, Game game, Tile tile, String planet, String source) {
        List<Button> buttons = new ArrayList<>();
        UnitHolder unitHolder = game.getUnitHolderFromPlanet(planet);
        for (UnitKey unitKey : unitHolder.getUnitKeys()) {
            if (player.unitBelongsToPlayer(unitKey)) continue;

            Player p2 = game.getPlayerFromColorOrFaction(unitKey.getColor());
            if (p2 == null) continue;

            UnitModel unitModel = p2.getUnitFromUnitKey(unitKey);
            String unitName = unitKey.unitName();
            boolean canSustain = ButtonHelper.unitCanSustainDamage(game, p2, tile, unitModel);
            for (UnitState state : UnitState.defaultRemoveOrder()) {
                int amt = unitHolder.getUnitCountForState(unitKey, state);
                if (amt == 0) continue;
                boolean sustain = canSustain && !state.isDamaged();

                String idState = unitName;
                idState += state.isDamaged() ? "damaged" : "";
                idState += state.isGalvanized() ? "galvanized" : "";

                String buttonID = player.factionButtonChecker() + "hitOpponentGround_" + planet + "_" + idState;
                buttonID += "_" + unitKey.getColor() + "_" + source;

                buttons.add(Buttons.red(
                        buttonID,
                        hitOpponentGroundLabel(sustain, state, unitKey),
                        Lang.of(player),
                        unitKey.unitEmoji()));
            }
        }
        return buttons;
    }

    @ButtonHandler("hitOpponentGround_")
    public static void hitOpponentGround(Game game, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.split("_")[1];
        String unit = buttonID.split("_")[2];
        boolean damaged = false;
        boolean galvanized = false;
        if (unit.contains("damaged")) {
            damaged = true;
            unit = unit.replace("damaged", "");
        }
        if (unit.contains("galvanized")) {
            galvanized = true;
            unit = unit.replace("galvanized", "");
        }
        String playerColor = buttonID.split("_")[3];
        String source = buttonID.split("_")[4];
        Player player = game.getPlayerFromColorOrFaction(playerColor);
        MessageChannel channel = event.getChannel();
        if (game.isFowMode()) {
            channel = player.getPrivateChannel();
        }
        String msg = groundHitAssigned(player, game, unit, source);
        if ("stealthcorps".equals(source)) {
            msg = player.getRepresentationUnfogged()
                    + ", one of your " + unit + " units has been destroyed via Stealth Corps"
                    + ". Please either play divinity, or accept the loss of the unit.";
        }
        List<Button> buttons = new ArrayList<>();
        game.setStoredValue(player.getFaction() + "latestAssignHits", "combat");
        UnitKey key = Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColorID());
        UnitModel unitModel = player.getUnitFromUnitKey(key);

        UnitState state = UnitState.of(damaged, galvanized);
        Tile tile = game.getTileFromPlanet(planet);
        UnitHolder uh = game.getUnitHolderFromPlanet(planet);

        Button destroy = ButtonHelper.buildAssignHitButton(player, tile, uh, state, key, 1, false);
        buttons.add(destroy.withCustomId(destroy.getCustomId() + "deleteThisMessage"));
        if (!damaged && ButtonHelper.unitCanSustainDamage(game, player, tile, unitModel)) {
            Button sustain = ButtonHelper.buildAssignHitButton(player, tile, uh, state, key, 1, true);
            buttons.add(sustain.withCustomId(sustain.getCustomId() + "deleteThisMessage"));
        }
        buttons.add(Buttons.cancelTheHit(Lang.of(player)));
        MessageHelper.sendMessageToChannelWithButtons(channel, msg, buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static String groundHitAssigned(Player player, Game game, String unit, String source) {
        if ("ruthless".equals(source)) {
            return player.getRepresentationUnfogged()
                    + ", one of your " + unit + " units has been assigned a hit by **Ruthless**"
                    + ". Please either cancel the hit somehow, or accept the loss of the unit.";
        }
        Msg msg = "magen".equals(source)
                ? Msg.of("combat.hitOpponentGround.assignedMagen")
                : Msg.of("combat.hitOpponentGround.assigned");
        return msg.withPlayer(player, PlayerForm.UNFOGGED).with("unit", unit).build(player);
    }

    @ButtonHandler("hitOpponent_")
    public static void resolveGettingHit(Game game, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(pos);
        String unit = buttonID.split("_")[2];
        boolean damaged = false;
        boolean galvanized = false;
        boolean exo = buttonID.contains("exo");
        if (unit.contains("damaged")) {
            damaged = true;
            unit = unit.replace("damaged", "");
        }
        if (unit.contains("galvanized")) {
            galvanized = true;
            unit = unit.replace("galvanized", "");
        }
        UnitHolder space = tile.getSpaceUnitHolder();
        UnitState state = UnitState.of(damaged, galvanized);
        String playerColor = buttonID.split("_")[3];
        Player player = game.getPlayerFromColorOrFaction(playerColor);
        MessageChannel channel = event.getChannel();
        if (game.isFowMode()) {
            channel = player.getPrivateChannel();
        }
        String msg = Msg.of("combat.hitOpponent.assigned").withPlayer(player).build(player);
        List<Button> buttons = new ArrayList<>();

        UnitKey key = Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColorID());

        UnitModel unitModel = player.getUnitFromUnitKey(key);

        if (exo) {
            msg = Msg.of("combat.hitOpponent.lostToAbility")
                    .withPlayer(player)
                    .with("unit", UnitMessages.withState(state, key.unitType()))
                    .build(player);
            var parsedUnit = new ParsedUnit(key, 1, Constants.SPACE);
            DestroyUnitService.destroyUnit(event, tile, game, parsedUnit, true, state);
            MessageHelper.sendMessageToChannelWithButtons(channel, msg, buttons);
            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }

        buttons.add(ButtonHelper.buildAssignHitButton(player, tile, space, state, key, 1, false));
        if (!damaged && ButtonHelper.unitCanSustainDamage(game, player, tile, unitModel)) {
            buttons.add(ButtonHelper.buildAssignHitButton(player, tile, space, state, key, 1, true));
        }

        buttons.add(Buttons.cancelTheHit(Lang.of(player)));
        MessageHelper.sendMessageToChannelWithButtons(channel, msg, buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("retreatGroundUnits_")
    public static void retreatGroundUnits(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String pos1 = buttonID.split("_")[1];
        String pos2 = buttonID.split("_")[2];
        int amount = Integer.parseInt(buttonID.split("_")[3]);
        String unitType = buttonID.split("_")[4];
        String planet = buttonID.split("_")[5];

        Tile src = game.getTileByPosition(pos1);
        Tile dest = game.getTileByPosition(pos2);
        UnitHolder sourceHolder = src.getUnitHolderFromPlanet(planet);
        Map<UnitKey, List<Integer>> beforeRetreat = GameEventDraft.snapshotRetreatUnits(player, sourceHolder);
        boolean damaged = RetreatGroundUnitsIds.retreatsDamagedUnits(
                buttonID, event.getButton().getLabel());
        MoveUnitService.moveUnits(
                event, src, game, player.getColor(), amount + " " + unitType + " " + planet, dest, "space", damaged);
        KolleccUnitHandler.recordRetreat(game, player, pos1, pos2, beforeRetreat, sourceHolder);
        GameEventDraft.stageRetreat(game, player, pos1, planet, pos2, Constants.SPACE, beforeRetreat, sourceHolder);

        List<Button> systemButtons = getRetreatingGroundTroopsButtons(player, game, pos1, pos2);
        String retreatMessage = TacticalActionMessages.retreatedGround(
                        player,
                        amount,
                        unitType,
                        Helper.getPlanetRepresentation(planet, game),
                        game.getTileByPosition(pos2).getRepresentationForButtons(game, player))
                .build(player);
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), retreatMessage);
        FOWCombatThreadMirroring.mirrorMessage(
                event, game, TacticalActionMessages.retreatedGroundMirror(player, amount, unitType, planet));
        event.getMessage()
                .editMessage(event.getMessage().getContentRaw())
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(systemButtons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void retreatSpaceUnits(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String both = buttonID.replace("retreatUnitsFrom_", "");
        String pos1 = both.split("_")[0];
        String pos2 = both.split("_")[1];
        Tile tile1 = game.getTileByPosition(pos1);
        Tile tile2 = game.getTileByPosition(pos2);
        tile2 = FlipTileService.flipTileIfNeeded(event, tile2, game);

        if (game.playerHasLeaderUnlockedOrAlliance(player, "kollecccommander")
                && !buttonID.contains("skilled")
                && !CommandCounterHelper.hasCC(event, player.getColor(), tile1)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.fogSafeEmoji()
                            + " did not place a command token in system they retreated to due to Kado S'mah-Qar, the Kollecc commander.");
        } else {
            if (!player.hasAbility("eusociality") || !KaloraAbilityHandler.eusocialityRetreat(player, event, tile1)) {
                if (buttonID.contains("hydromorphicEbbing")) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            player.fogSafeEmoji() + " did not place a command token due to _Ebbing Flow_.");
                } else if (game.isTwilightsFallMode() && buttonID.contains("skilled") && buttonID.contains("feint")) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            TacticalActionMessages.factionEmoji("tactical.retreat.feint", player)
                                    .build(player));
                } else {
                    if (game.isWildWildGalaxyMode() && buttonID.contains("skilled")) {
                        MessageHelper.sendMessageToChannel(
                                event.getMessageChannel(),
                                Msg.of("combat.retreat.wildWildGalaxyNoToken")
                                        .withPlayer(player, PlayerForm.FACTION_EMOJI)
                                        .build(player));
                    } else {
                        CommandCounterHelper.addCC(event, player, tile2, true);
                        Helper.isCCCountCorrect(player);
                    }
                }
            }
        }

        UnitHolder sourceSpace = tile1.getSpaceUnitHolder();
        Map<UnitKey, List<Integer>> unitsByState = sourceSpace.getUnitsByStateForPlayer(player);
        boolean kolleccFlagshipRetreating = ButtonHelper.doesPlayerHaveFSHere("kollecc_flagship", player, tile1);
        Map<UnitKey, List<Integer>> kolleccBefore =
                kolleccFlagshipRetreating ? GameEventDraft.snapshotRetreatUnits(player, sourceSpace) : Map.of();
        KolleccUnitHandler.clearRetreat(game, player);
        String unitList = sourceSpace.getPlayersUnitListOnHolder(player);

        MoveUnitService.moveUnits(event, tile1, game, player.getColor(), unitList, tile2, Constants.SPACE);

        if (kolleccFlagshipRetreating) {
            KolleccUnitHandler.startRetreat(game, player, pos1, pos2, kolleccBefore, sourceSpace);
        }

        GameEventDraft.stageRetreat(
                game, player, pos1, Constants.SPACE, pos2, Constants.SPACE, unitsByState, sourceSpace);

        if (tile2 != null && tile2.isFracture()) {
            CommanderUnlockCheckService.checkPlayer(player, "obsidian");
        }

        TkHelperStarflare.onRetreat(game, tile1, tile2, unitsByState);
    }

    /**
     * Known sources: {@link Helper#getPlanetPlaceUnitButtons}
     */
    @ButtonHandler("place_")
    public static void genericPlaceUnit(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        boolean mycoProduction = buttonID.endsWith("~myco");
        if (mycoProduction && !player.hasTech("resarby")) return;
        String placeId = mycoProduction ? buttonID.substring(0, buttonID.length() - "~myco".length()) : buttonID;
        placeUnit(
                placeId,
                event,
                game,
                player,
                !mycoProduction && legacyPromptMentionsConstruction(event),
                mycoProduction);
    }

    @ButtonHandler(ConstructionPlacementIds.PREFIX)
    public static void placeUnitForConstruction(
            String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        placeUnit(ConstructionPlacementIds.toPlaceId(buttonID), event, game, player, true, false);
    }

    private static boolean legacyPromptMentionsConstruction(ButtonInteractionEvent event) {
        return event.getMessage().getContentRaw().toLowerCase().contains("construction");
    }

    private static void placeUnit(
            String buttonID,
            ButtonInteractionEvent event,
            Game game,
            Player player,
            boolean forConstruction,
            boolean mycoProduction) {
        String unitNPlanet = buttonID.replace("place_", "");
        boolean placingParturitionMonument = unitNPlanet.startsWith("parturitionMonument_");
        String unitLong = placingParturitionMonument ? "monument" : unitNPlanet.substring(0, unitNPlanet.indexOf('_'));
        String planetName = placingParturitionMonument
                ? unitNPlanet.substring("parturitionMonument_".length())
                : unitNPlanet.replace(unitLong + "_", "");
        String unitID = AliasHandler.resolveUnit(unitLong.replace("2", ""));
        UnitKey unitKey = Mapper.getUnitKey(unitID, player.getColorID());
        if (!RevenantTechHandler.canProduceLazarusUnit(event, game, player, unitLong, planetName)) {
            return;
        }
        String spaceOrPlanet;

        Msg structurePlaced = null;
        String monumentPlaced = null;
        String playerRep = player.getRepresentationNoPing();
        Tile tile = game.getTile(AliasHandler.resolveTile(planetName));
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        boolean placingSarcosaMonument = false;
        boolean placingSarcosaMonumentInCoexistence = false;
        if ("monument".equalsIgnoreCase(unitLong)) {
            if (!game.isMonumentsMode()) {
                MessageHelper.sendEphemeralMessageToEventChannel(event, "Monuments+ is not enabled for this game.");
                return;
            }
            UnitModel monument = player.getUnitByBaseType("monument");
            List<String> planetTypes = planet == null ? new ArrayList<>() : new ArrayList<>(planet.getPlanetTypes());
            if (tile != null && tile.isSupernova()) {
                planetTypes.add("SUPERNOVA");
            }
            if (tile != null && tile.equals(player.getHomeSystemTile())) {
                planetTypes.add("HOME_PLANET");
            }
            if (planet != null && !planet.getTechSpecialities().isEmpty()) {
                planetTypes.add("TECH_SPECIALTY");
                planet.getTechSpecialities().forEach(spec -> planetTypes.add(spec.toUpperCase(Locale.ROOT)));
            }
            if (planet != null && planet.isLegendary()) {
                planetTypes.add("LEGENDARY");
            }
            if (tile != null && tile.isMecatol(game)) {
                planetTypes.add("MECATOL_REX");
            }
            if (planet != null
                    && planet.getPlanetModel() != null
                    && planet.getPlanetModel().getPlanetTypes().stream()
                            .anyMatch(type -> "lightning".equalsIgnoreCase(type.toString()))) {
                planetTypes.add("LIGHTNING");
            }
            if (monument != null && (planet == null || !monument.canBePlacedOnPlanetTypes(planetTypes))) {
                MessageHelper.sendEphemeralMessageToEventChannel(
                        event, "That planet is not eligible for your Monument.");
                return;
            }
            if (monument != null
                    && "oblivion_monument".equals(monument.getId())
                    && !TheodisiMonumentsHandler.canPlaceTempleOfTheVoid(game, player, tile)) {
                MessageHelper.sendEphemeralMessageToEventChannel(
                        event, Msg.of("tactical.monument.templeOfVoidPlacement"), game);
                return;
            }
            placingSarcosaMonument = monument != null && "sarcosa_monument".equals(monument.getId());
            if (placingSarcosaMonument
                    && !player.getPlanetsAllianceMode().contains(planetName)
                    && !MonumentsBRButtonHandler.canPlaceSarcosaMonument(game, player, tile, planet)) {
                MessageHelper.sendEphemeralMessageToEventChannel(
                        event,
                        "Sarcosa's Monument must be placed on a non-home, non-Fracture planet adjacent to your or neutral units.");
                return;
            }
            placingSarcosaMonumentInCoexistence =
                    placingSarcosaMonument && !player.getPlanetsAllianceMode().contains(planetName);
        }
        if ("mf".equalsIgnoreCase(unitID) && "tyris".equalsIgnoreCase(player.getFaction())) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    "## " + playerRep
                            + ", this is a __friendly__ reminder that you cannot produce _Reverb_ (Tyris mechs). Please undo this production.");
        }
        if ("sd".equalsIgnoreCase(unitID)) {
            if (!player.hasAbility("radiant_grafting_parturition")
                    && !mycoProduction
                    && (player.hasUnit("absol_saar_spacedock")
                            || player.hasUnit("saar_spacedock")
                            || player.hasTech("ffac2")
                            || player.hasUnit("tf-floatingfactory")
                            || player.hasTech("absol_ffac2"))) {
                AddUnitService.addUnits(event, tile, game, player.getColor(), unitID);
                structurePlaced = structureInPlanetSystem(
                        TacticalActionMessages.noPing("tactical.production.placed.inPlanetSystem", player),
                        UnitEmojis.spacedock.toString(),
                        planetName,
                        game);
            } else {
                AddUnitService.addUnits(event, tile, game, player.getColor(), unitID + " " + planetName);
                structurePlaced = unitsOnPlanet(
                        TacticalActionMessages.noPing("tactical.production.placed.onPlanet", player),
                        true,
                        "1",
                        UnitEmojis.spacedock.toString(),
                        planetName,
                        game);
            }
            CommanderUnlockCheckService.checkPlayer(player, "cabal");
            if (player.hasAbility("industrious") && !FoWHelper.otherPlayersHaveShipsInSystem(player, tile, game)) {
                Button replace = Buttons.green(
                        "FFCC_" + player.getFaction() + "_rohdhnaIndustrious_"
                                + tile.getPosition() + "_" + unitID + " "
                                + planetName,
                        "Replace Space Dock with War Sun");

                MessageHelper.sendMessageToChannelWithButton(
                        player.getCardsInfoThread(),
                        playerRep
                                + ", you may spend 6 resources to replace 1 space dock with 1 war sun via your **Industrious** ability.",
                        replace);
            }
        } else if ("pds".equalsIgnoreCase(unitLong)) {
            if (!player.hasAbility("radiant_grafting_parturition")
                    && !mycoProduction
                    && player.hasAnyUnit("mirveda_pds", "mirveda_pds2")) {
                AddUnitService.addUnits(event, tile, game, player.getColor(), unitID);
                structurePlaced = structureInPlanetSystem(
                        TacticalActionMessages.noPing("tactical.production.placed.inPlanetSystem", player),
                        UnitEmojis.pds.toString(),
                        planetName,
                        game);
            } else {
                AddUnitService.addUnits(event, tile, game, player.getColor(), unitLong + " " + planetName);
                structurePlaced = unitsOnPlanet(
                        TacticalActionMessages.noPing("tactical.production.placed.onPlanet", player),
                        true,
                        "1",
                        UnitEmojis.pds.toString(),
                        planetName,
                        game);
            }
        } else if ("monument".equalsIgnoreCase(unitLong)) {
            monumentPlaced = placeMonument(event, game, player, tile, planetName, placingSarcosaMonumentInCoexistence);
            UnitModel monument = player.getUnitByBaseType("monument");
            if (!player.ownsUnit("empyrean_monument") && buttonID.startsWith("place_monument_") && monument != null) {
                MessageHelper.sendMessageToChannelWithEmbed(
                        player.getCorrectChannel(), monumentPlaced, monument.getRepresentationEmbed());
            }
        } else {
            if ("gf".equalsIgnoreCase(unitID)
                    || "mf".equalsIgnoreCase(unitID)
                    || (unitLong.contains("gf") && unitLong.length() > 2)) {
                if ((unitLong.contains("gf") && unitLong.length() > 2)) {
                    if (!planetName.contains("space")) {
                        spaceOrPlanet = planetName;
                        String num = unitLong.substring(0, 1);
                        String producedInput = unitID.replace(num, "") + "_" + tile.getPosition() + "_" + spaceOrPlanet;
                        int nu = Integer.parseInt(num);
                        for (int x = 0; x < nu; x++) {
                            player.produceUnit(producedInput);
                        }
                        AddUnitService.addUnits(event, tile, game, player.getColor(), num + " gf " + planetName);
                    } else {
                        spaceOrPlanet = "space";
                        tile = game.getTileByPosition(planetName.replace("space", ""));
                        String num = unitLong.substring(0, 1);
                        String producedInput = unitID.replace(num, "") + "_" + tile.getPosition() + "_" + spaceOrPlanet;
                        int nu = Integer.parseInt(num);
                        for (int x = 0; x < nu; x++) {
                            player.produceUnit(producedInput);
                        }
                        AddUnitService.addUnits(event, tile, game, player.getColor(), num + " gf");
                    }
                } else {

                    if (!planetName.contains("space")) {
                        spaceOrPlanet = planetName;
                        String producedInput = unitID.replace("2", "") + "_" + tile.getPosition() + "_" + spaceOrPlanet;
                        player.produceUnit(producedInput);
                        AddUnitService.addUnits(event, tile, game, player.getColor(), unitID + " " + planetName);
                    } else {
                        spaceOrPlanet = "space";
                        tile = game.getTileByPosition(planetName.replace("space", ""));
                        String producedInput = unitID.replace("2", "") + "_" + tile.getPosition() + "_" + spaceOrPlanet;
                        player.produceUnit(producedInput);
                        AddUnitService.addUnits(event, tile, game, player.getColor(), unitID);
                    }
                }
            } else {
                spaceOrPlanet = "space";
                tile = game.getTileByPosition(planetName);
                String producedInput = unitID.replace("2", "") + "_" + tile.getPosition() + "_" + spaceOrPlanet;
                player.produceUnit(producedInput);
                if ("2ff".equalsIgnoreCase(unitLong)) {
                    AddUnitService.addUnits(event, game.getTileByPosition(planetName), game, player.getColor(), "2 ff");
                    player.produceUnit(producedInput);
                    Tile tile2 = game.getTileByPosition(planetName);
                    if (player.hasAbility("cloaked_fleets")) {
                        List<Button> shroadedFleets = new ArrayList<>();
                        shroadedFleets.add(
                                Buttons.green("cloakedFleets_" + tile2.getPosition() + "_ff", "Capture 1 fighter"));
                        shroadedFleets.add(Buttons.declineDeleteButtons(Lang.of(game)));
                        MessageHelper.sendMessageToChannelWithButtons(
                                event.getChannel(),
                                Msg.of("common.cloakedFleetsAbilityCaptureProduced")
                                        .build(game),
                                shroadedFleets);
                    }
                    if (player.hasAbility("cloaked_fleets")) {
                        List<Button> shroadedFleets = new ArrayList<>();
                        shroadedFleets.add(
                                Buttons.green("cloakedFleets_" + tile2.getPosition() + "_ff", "Capture 1 fighter"));
                        shroadedFleets.add(Buttons.declineDeleteButtons(Lang.of(game)));
                        MessageHelper.sendMessageToChannelWithButtons(
                                event.getChannel(),
                                Msg.of("common.cloakedFleetsAbilityCaptureProduced")
                                        .build(game),
                                shroadedFleets);
                    }
                    if (player.hasLeaderUnlocked("redcreusshero") || player.hasLeaderUnlocked("crimsonhero")) {
                        List<Button> shroadedFleets = new ArrayList<>();
                        shroadedFleets.add(Buttons.green(
                                "cloakedFleets_" + tile2.getPosition() + "_ff",
                                Msg.of("combat.crimsonHero.captureFighter.button"),
                                Lang.of(player)));
                        shroadedFleets.add(Buttons.declineDeleteButtons(Lang.of(game)));
                        MessageHelper.sendMessageToChannelWithButtons(
                                event.getChannel(), crimsonHeroPlaceShip(player, game), shroadedFleets);
                        MessageHelper.sendMessageToChannelWithButtons(
                                event.getChannel(), crimsonHeroPlaceShip(player, game), shroadedFleets);
                    }
                } else if ("2destroyer".equalsIgnoreCase(unitLong)) {
                    AddUnitService.addUnits(
                            event, game.getTileByPosition(planetName), game, player.getColor(), "2 destroyer");
                    player.produceUnit(producedInput);
                } else {
                    AddUnitService.addUnits(event, game.getTileByPosition(planetName), game, player.getColor(), unitID);
                    if (player.hasAbility("cloaked_fleets")) {
                        List<Button> cloakedFleets = new ArrayList<>();
                        cloakedFleets.add(Buttons.green(
                                "cloakedFleets_" + tile.getPosition() + "_" + unitID,
                                "Capture 1 " + StringUtils.capitalize(Mapper.getUnitBaseTypeFromAsyncID(unitID))));
                        cloakedFleets.add(Buttons.declineDeleteButtons(Lang.of(game)));
                        MessageHelper.sendMessageToChannelWithButtons(
                                event.getChannel(),
                                Msg.of("common.cloakedFleetsAbilityCaptureProduced")
                                        .build(game),
                                cloakedFleets);
                    }
                    if (player.hasLeaderUnlocked("redcreusshero") || player.hasLeaderUnlocked("crimsonhero")) {
                        List<Button> cloakedFleets = new ArrayList<>();
                        cloakedFleets.add(crimsonHeroCaptureButton(
                                player,
                                "cloakedFleets_" + tile.getPosition() + "_" + unitID,
                                StringUtils.capitalize(Mapper.getUnitBaseTypeFromAsyncID(unitID))));
                        cloakedFleets.add(Buttons.declineDeleteButtons(Lang.of(game)));
                        MessageHelper.sendMessageToChannelWithButtons(
                                event.getChannel(), crimsonHeroPlaceShip(player, game), cloakedFleets);
                    }
                }
            }
            if (player.hasUnlockedBreakthrough("solbt") && unitKey != null) {
                int solBtLimit = player.getUnitFromUnitKey(unitKey).getCapacityValue();
                if (solBtLimit > 0 && player.getUnitFromUnitKey(unitKey).getIsShip()) {
                    offerBellumGloriosum(player, game, tile, solBtLimit, player.getCorrectChannel());
                }
            }
        }
        if (("sd".equalsIgnoreCase(unitID) || "pds".equalsIgnoreCase(unitLong) || "monument".equalsIgnoreCase(unitLong))
                && forConstruction) {
            String placedNotice = structurePlaced != null
                    ? structurePlaced.build(player)
                    : playerRep + monumentPlaced.replace("Place", " place");
            if (game.isFowMode()
                    || (!"action".equalsIgnoreCase(game.getPhaseOfGame())
                            && !"statusScoring".equalsIgnoreCase(game.getPhaseOfGame()))) {
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), placedNotice);
            } else {
                ButtonHelper.sendMessageToRightStratThread(player, game, placedNotice, "construction");
            }
            boolean hasConstruction = false;
            for (Integer sc : player.getSCs()) {
                StrategyCardModel scModel =
                        game.getStrategyCardModelByInitiative(sc).orElse(null);
                if (scModel != null && "te4construction".equalsIgnoreCase(scModel.getBotSCAutomationID())) {
                    hasConstruction = true;
                }
                if (scModel != null
                        && ("pok4construction".equalsIgnoreCase(scModel.getBotSCAutomationID())
                                || (game.isMonumentsMode()
                                        && ("monuments4construction".equalsIgnoreCase(scModel.getBotSCAutomationID())
                                                || "monumentstf4".equalsIgnoreCase(scModel.getBotSCAutomationID()))))
                        && game.getScPlayed().containsKey(sc)) {
                    hasConstruction = true;
                    break;
                }
            }
            for (Player p2 : game.getRealPlayers()) {
                for (Integer sc : p2.getSCs()) {
                    StrategyCardModel scModel =
                            game.getStrategyCardModelByInitiative(sc).orElse(null);
                    if (scModel != null
                            && ("te4construction".equalsIgnoreCase(scModel.getBotSCAutomationID())
                                    || (game.isMonumentsMode()
                                            && ("monuments4construction"
                                                            .equalsIgnoreCase(scModel.getBotSCAutomationID())
                                                    || "monumentstf4"
                                                            .equalsIgnoreCase(scModel.getBotSCAutomationID()))))) {
                        hasConstruction = true;
                    }
                }
            }
            if ("te".equalsIgnoreCase(game.getStrategyCardSet().getAlias()) || game.isTwilightsFallMode()) {
                hasConstruction = true;
            }

            if (!hasConstruction
                    && (player.hasLeader("mahactagent") || player.hasExternalAccessToLeader("mahactagent"))) {
                SupportedLanguage lang = Lang.of(player);
                String message = TacticalActionMessages.noPing("tactical.production.construction.mahactAgent", player)
                        .build(player);
                Button placeCCInSystem = Buttons.green(
                        player.factionButtonChecker() + "reinforcements_cc_placement_" + planetName,
                        Msg.of("tactical.production.construction.reinforcementsToken.button"),
                        lang);
                Button placeConstructionCCInSystem = Buttons.gray(
                        player.factionButtonChecker() + "placeHolderOfConInSystem_" + planetName,
                        Msg.of("tactical.production.construction.activePlayerToken.button"),
                        lang);
                Button NoDontWantTo = Buttons.blue(
                        player.factionButtonChecker() + "deleteButtons",
                        Msg.of("tactical.production.construction.noToken.button"),
                        lang);
                List<Button> buttons = List.of(placeCCInSystem, placeConstructionCCInSystem, NoDontWantTo);
                MessageHelper.sendMessageToChannelWithButtons(
                        game.isFowMode() ? player.getCorrectChannel() : event.getChannel(), message, buttons);
            } else {

                if (!hasConstruction
                        && ("action".equalsIgnoreCase(game.getPhaseOfGame())
                                || game.getCurrentAgendaInfo().contains("Strategy"))
                        && !game.getStrategyCardSet().getAlias().toLowerCase().contains("anarchy")
                        && !IsPlayerElectedService.isPlayerElected(game, player, "absol_minsindus")) {
                    tile = TileHelper.getTile(event, planetName, game);
                    String msg = TacticalActionMessages.noPing("common.placed1CommandTokenReinforcementsSystem", player)
                            .with("planet", Helper.getPlanetRepresentation(planetName, game))
                            .build(player);
                    if (!game.playerHasLeaderUnlockedOrAlliance(player, "rohdhnacommander")) {
                        CommandCounterHelper.addCC(event, player, tile);
                        if (!game.isFowMode()) {
                            ButtonHelper.updateMap(game, event);
                        }
                    } else {
                        msg = playerRep
                                + " has B-Unit 205643a, the Roh'Dhna Commander, and is thus doing the primary ability of **Construction**, which does not place a command token.";
                    }
                    if (game.isFowMode()) {
                        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
                    } else {
                        ButtonHelper.sendMessageToRightStratThread(player, game, msg, "construction");
                    }
                }
            }
            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        } else {
            if ("sd".equalsIgnoreCase(unitID)
                    || "pds".equalsIgnoreCase(unitLong)
                    || "monument".equalsIgnoreCase(unitLong)) {
                String producedInput = unitID + "_" + tile.getPosition() + "_" + planetName;
                player.produceUnit(producedInput);
            }
            event.getMessage()
                    .editMessage(Helper.buildProducedUnitsMessage(player, game))
                    .queue(null, error -> {
                        if (isIgnorableError(error)) {
                            return;
                        }
                        BotLogger.error(
                                new LogOrigin(event, player),
                                MessageHelper.getRestActionFailureMessage(
                                        event.getMessageChannel(), "Failed to edit message", null, error),
                                error);
                    });
        }
        if (unitKey != null) {
            UnitModel producedUnit = player.getUnitFromUnitKey(unitKey);
            if (producedUnit != null) {
                BlueReverieArtifactRelicHandler.offerIndustrialArtifact(game, player, producedUnit);
            }
        }
        if (!forConstruction) {
            ShaleriSymmetryHandler.offer(game, player, tile, unitLong, unitLong.startsWith("2") ? 2 : 1);
        }
        if ("sd".equalsIgnoreCase(unitID)) {
            tile = game.getTileFromPlanet(planetName);
            if (tile != null) {
                AgendaHelper.ministerOfIndustryCheck(player, game, tile, event);
            }
        }
        CommanderUnlockCheckService.checkPlayer(
                player, "titans", "empyrean", "cabal", "naalu", "saar", "cheiran", "celdauri", "gledge", "rohdhna");
        if ("warsun".equalsIgnoreCase(unitLong)) {
            CommanderUnlockCheckService.checkPlayer(player, "muaat");
        }
        if (tile != null && tile.isFracture()) {
            CommanderUnlockCheckService.checkPlayer(player, "obsidian");
        }

        CommanderUnlockCheckService.checkPlayer(
                player,
                "mentak",
                "l1z1x",
                "tnelis",
                "cymiae",
                "kyro",
                "ghemina",
                "argent",
                "naaz",
                "arborec",
                "crystellum");
    }

    @ButtonHandler("cloakedFleets_")
    public static void resolveCloakedFleets(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String unitID = buttonID.split("_")[2];
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        UnitKey key = Mapper.getUnitKey(AliasHandler.resolveUnit(unitID), player.getColor());
        var unit = new ParsedUnit(key, 1, Constants.SPACE);
        RemoveUnitService.removeUnit(event, tile, game, unit);
        String name = unitID;
        if (Mapper.getUnit(AliasHandler.resolveUnit(unitID)) != null) {
            name = Mapper.getUnit(AliasHandler.resolveUnit(unitID)).getName();
        }
        if (player.hasAbility("cloaked_fleets")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.captured1NewlyProducedInUsing")
                            .withPlayer(player, PlayerForm.UNFOGGED_NO_PING)
                            .with("emoji", UnitEmojis.getUnitEmoji(name))
                            .with("system", tile.getRepresentationForButtons(game, player))
                            .build(game));
        } else {
            if (game.isTwilightsFallMode() && "fighter".equalsIgnoreCase(name)) {
                CrimsonHeroFighters.recordCapturedFighter(player);
            }
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("combat.crimsonHero.captured")
                            .withPlayer(player, PlayerForm.UNFOGGED_NO_PING)
                            .with("unit", String.valueOf(UnitEmojis.getUnitEmoji(name)))
                            .with("system", tile.getRepresentationForButtons(game, player))
                            .build(player));
        }
        AddUnitService.addUnits(event, player.getNomboxTile(), game, player.getColor(), unitID);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("kolleccMechCapture_")
    public static void resolveKolleccMechCapture(
            String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String unit = buttonID.split("_")[2];
        String planet = buttonID.split("_")[1];
        Tile tile = game.getTileFromPlanet(buttonID.split("_")[1]);
        RemoveUnitService.removeUnits(event, tile, game, player.getColor(), unit + " " + planet);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("common.captured1OnUsingANightshade")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("detail", Msg.of("common.unit.label.button").with("unit", unit))
                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                        .build(game));
        AddUnitService.addUnits(event, player.getNomboxTile(), game, player.getColor(), unit);
        UnitHolder uh = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
        if ("mech".equalsIgnoreCase(unit)) {
            if (uh.getUnitCount(UnitType.Mech, player.getColor()) < 1) {
                ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
            }
        } else {
            if (uh.getUnitCount(UnitType.Infantry, player.getColor()) < 1) {
                ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
            }
        }
    }

    private static Msg unitsOnPlanet(
            Msg base, boolean placed, String count, String unit, String planetName, Game game) {
        return base.with("placed", Arg.yesNo(placed))
                .with("count", count)
                .with("unit", unit)
                .with("planet", Helper.getPlanetRepresentation(planetName, game));
    }

    private static Msg unitsInSystem(Msg base, boolean placed, String count, String unit, String system) {
        return base.with("placed", Arg.yesNo(placed))
                .with("count", count)
                .with("unit", unit)
                .with("system", system);
    }

    private static Msg structureInPlanetSystem(Msg base, String unit, String planetName, Game game) {
        return base.with("count", "1")
                .with("unit", unit)
                .with("planet", Helper.getPlanetRepresentation(planetName, game));
    }

    private static void offerBellumGloriosum(
            Player player, Game game, Tile tile, int capacity, MessageChannel channel) {
        SupportedLanguage lang = Lang.of(player);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                "solBtBuild_" + tile.getPosition() + "_" + capacity,
                Msg.of("tactical.production.bellumGloriosum.button").with("limit", capacity),
                lang));
        buttons.add(Buttons.declineDeleteButtons(lang));
        MessageHelper.sendMessageToChannel(
                channel,
                TacticalActionMessages.representation("tactical.production.bellumGloriosum", player)
                        .build(player),
                buttons);
    }

    public static void offerRallyTheHorde(Player player, Game game) {
        SupportedLanguage lang = Lang.of(player);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green("startRallyTheHorde", Msg.of("tactical.production.rallyTheHorde.button"), lang));
        buttons.add(Buttons.declineDeleteButtons(lang));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                TacticalActionMessages.representation("tactical.production.rallyTheHorde", player)
                        .build(player),
                buttons);
    }

    private static String placeMonument(
            ButtonInteractionEvent event,
            Game game,
            Player player,
            Tile tile,
            String planetName,
            boolean placingSarcosaMonumentInCoexistence) {
        if (player.ownsUnit("empyrean_monument")) {
            AddUnitService.addUnits(event, tile, game, player.getColor(), "monument");
            return Msg.of("common.placed1MonumentInTheSpace")
                    .with("planet", Helper.getPlanetRepresentation(planetName, game))
                    .build(game);
        }
        String coexistFlag = game.getStoredValue("coexistFlag");
        if (placingSarcosaMonumentInCoexistence) {
            game.setStoredValue("coexistFlag", "yes");
        }
        try {
            AddUnitService.addUnits(event, tile, game, player.getColor(), "monument " + planetName);
        } finally {
            if (placingSarcosaMonumentInCoexistence) {
                if (coexistFlag.isEmpty()) {
                    game.removeStoredValue("coexistFlag");
                } else {
                    game.setStoredValue("coexistFlag", coexistFlag);
                }
            }
        }
        MonumentsAgendaService.resolveCathedralOfIxthPlacement(game, player, planetName);
        if (player.hasUnit("saar_monument")) {
            MonumentsButtonHandler.sendSaarMonumentSpaceDockButtons(game, player, event, true);
        }
        return Msg.of("common.placed1MonumentOn")
                .with("planet", Helper.getPlanetRepresentation(planetName, game))
                .build(game);
    }

    @ButtonHandler("placeOneNDone_")
    public static void placeUnitAndDeleteButton(
            String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        boolean mycoProduction = buttonID.endsWith("~myco");
        if (mycoProduction) {
            if (!player.hasTech("resarby")) return;
            buttonID = buttonID.substring(0, buttonID.length() - "~myco".length());
        }
        String unitNPlanet = buttonID.replace("placeOneNDone_", "");
        String skipbuild = unitNPlanet.substring(0, unitNPlanet.indexOf('_'));
        unitNPlanet = unitNPlanet.replace(skipbuild + "_", "");
        String unitLong = unitNPlanet.substring(0, unitNPlanet.indexOf('_'));
        String planetName = unitNPlanet.replace(unitLong + "_", "");
        String unitID = AliasHandler.resolveUnit(unitLong);
        UnitKey unitKey = Mapper.getUnitKey(unitID, player.getColorID());

        boolean willSkipBuild = skipbuild.contains("skipbuild");
        boolean xxchaTEhero = skipbuild.contains("xxcha");
        boolean orbitalDrop = skipbuild.contains("orbital");
        Msg unitsPlaced = null;
        String monumentPlaced = null;
        String playerRep = player.getRepresentation();
        SupportedLanguage lang = Lang.of(player);

        Tile tile = game.getTileByPosition(planetName);
        if (tile == null) {
            tile = game.getTile(AliasHandler.resolveTile(planetName));
        } else if (unitLong.contains("2gf") || unitLong.contains("mech")) {
            planetName += "space";
        }
        if ("monument".equalsIgnoreCase(unitLong)) {
            tile = game.getTileFromPlanet(planetName);
            if (player.hasUnit("oblivion_monument")
                    && !TheodisiMonumentsHandler.canPlaceTempleOfTheVoid(game, player, tile)) {
                MessageHelper.sendEphemeralMessageToEventChannel(
                        event, Msg.of("tactical.monument.templeOfVoidPlacement"), game);
                return;
            }
            boolean placingSarcosaMonumentInCoexistence = player.ownsUnit("sarcosa_monument")
                    && !player.getPlanetsAllianceMode().contains(planetName);
            monumentPlaced = placeMonument(event, game, player, tile, planetName, placingSarcosaMonumentInCoexistence);
        } else if ("sd".equalsIgnoreCase(unitID)) {
            if (!mycoProduction && (player.ownsUnit("saar_spacedock") || player.ownsUnit("saar_spacedock2"))) {
                AddUnitService.addUnits(event, tile, game, player.getColor(), unitID);
                unitsPlaced = structureInPlanetSystem(
                        TacticalActionMessages.representation("tactical.production.placed.inPlanetSystem", player),
                        UnitEmojis.spacedock.toString(),
                        planetName,
                        game);
            } else {
                AddUnitService.addUnits(event, tile, game, player.getColor(), unitID + " " + planetName);
                unitsPlaced = unitsOnPlanet(
                        TacticalActionMessages.representation("tactical.production.placed.onPlanet", player),
                        true,
                        "1",
                        UnitEmojis.spacedock.toString(),
                        planetName,
                        game);
            }
        } else if ("pd".equalsIgnoreCase(unitID)) {
            if (!mycoProduction && (player.ownsUnit("mirveda_pds") || player.ownsUnit("mirveda_pds2"))) {
                AddUnitService.addUnits(event, tile, game, player.getColor(), unitID);
                unitsPlaced = structureInPlanetSystem(
                        TacticalActionMessages.representation("tactical.production.placed.inPlanetSystem", player),
                        UnitEmojis.pds.toString(),
                        planetName,
                        game);
            } else {
                AddUnitService.addUnits(event, tile, game, player.getColor(), unitLong + " " + planetName);
                unitsPlaced = unitsOnPlanet(
                        TacticalActionMessages.representation("tactical.production.placed.onPlanet", player),
                        true,
                        "1",
                        UnitEmojis.pds.toString(),
                        planetName,
                        game);
            }
        } else if ("monument".equalsIgnoreCase(unitID)) {
            tile = game.getTileFromPlanet(planetName);
            if (tile == null) {
                MessageHelper.sendMessageToEventChannel(
                        event, Msg.of("common.planetNoLongerMap").build(game));
                ButtonHelper.deleteMessage(event);
                return;
            }
            AddUnitService.addUnits(event, tile, game, player.getColor(), unitID + " " + planetName);
            monumentPlaced = Msg.of("common.placed1On")
                    .with("emoji", unitKey.unitEmoji())
                    .with("planet", Helper.getPlanetRepresentation(planetName, game))
                    .build(game);
        } else {
            if ("gf".equalsIgnoreCase(unitID)
                    || "mf".equalsIgnoreCase(unitID)
                    || ((unitLong.contains("gf") && unitLong.length() > 2))) {
                if (unitLong.contains("gf") && unitLong.length() > 2) {
                    String amount = "" + unitLong.charAt(0);
                    if (!planetName.contains("space")) {
                        AddUnitService.addUnits(event, tile, game, player.getColor(), amount + " gf " + planetName);
                        unitsPlaced = unitsOnPlanet(
                                TacticalActionMessages.representation("tactical.production.placed.onPlanet", player),
                                willSkipBuild,
                                amount,
                                UnitEmojis.infantry.toString(),
                                planetName,
                                game);
                    } else {
                        tile = game.getTileByPosition(planetName.replace("space", ""));
                        AddUnitService.addUnits(event, tile, game, player.getColor(), amount + " gf ");
                        unitsPlaced = unitsInSystem(
                                TacticalActionMessages.representation("tactical.production.placed.inSpaceArea", player),
                                willSkipBuild,
                                amount,
                                UnitEmojis.infantry.toString(),
                                tile.getRepresentationForButtons(Lang.of(game)));
                    }
                } else {
                    if (!planetName.contains("space")) {
                        AddUnitService.addUnits(event, tile, game, player.getColor(), unitID + " " + planetName);
                        unitsPlaced = unitsOnPlanet(
                                TacticalActionMessages.representation("tactical.production.placed.onPlanet", player),
                                willSkipBuild,
                                "1",
                                unitKey.unitEmoji().toString(),
                                planetName,
                                game);
                    } else {
                        tile = game.getTileByPosition(planetName.replace("space", ""));
                        AddUnitService.addUnits(event, tile, game, player.getColor(), unitID);
                        unitsPlaced = unitsInSystem(
                                TacticalActionMessages.representation("tactical.production.placed.inSpaceArea", player),
                                willSkipBuild,
                                "1",
                                unitKey.unitEmoji().toString(),
                                tile.getRepresentationForButtons(Lang.of(game)));
                    }
                }
            } else {
                if ("1ff".equalsIgnoreCase(unitLong)) {
                    AddUnitService.addUnits(event, game.getTileByPosition(planetName), game, player.getColor(), "1 ff");
                    unitsPlaced = unitsInSystem(
                            TacticalActionMessages.representation("tactical.production.placed.inSystem", player),
                            willSkipBuild,
                            "1",
                            UnitEmojis.fighter.toString(),
                            tile.getRepresentationForButtons(game, player));
                } else if ("2ff".equalsIgnoreCase(unitLong)) {
                    AddUnitService.addUnits(event, game.getTileByPosition(planetName), game, player.getColor(), "2 ff");
                    unitsPlaced = unitsInSystem(
                            TacticalActionMessages.representation("tactical.production.placed.inSystem", player),
                            willSkipBuild,
                            "2",
                            UnitEmojis.fighter.toString(),
                            tile.getRepresentationForButtons(game, player));
                } else if ("2destroyer".equalsIgnoreCase(unitLong)) {
                    AddUnitService.addUnits(
                            event, game.getTileByPosition(planetName), game, player.getColor(), "2 destroyer");
                    unitsPlaced = unitsInSystem(
                            TacticalActionMessages.representation("tactical.production.placed.inSystem", player),
                            willSkipBuild,
                            "2",
                            UnitEmojis.destroyer.toString(),
                            tile.getRepresentationForButtons(game, player));
                } else {
                    AddUnitService.addUnits(event, game.getTileByPosition(planetName), game, player.getColor(), unitID);
                    unitsPlaced = unitsInSystem(
                            TacticalActionMessages.representation("tactical.production.placed.inSystem", player),
                            willSkipBuild,
                            "1",
                            unitKey.unitEmoji().toString(),
                            tile.getRepresentationForButtons(game, player));
                    Tile tile2 = game.getTileByPosition(planetName);
                    if (player.hasAbility("cloaked_fleets")) {
                        List<Button> shroadedFleets = new ArrayList<>();
                        shroadedFleets.add(Buttons.green(
                                "cloakedFleets_" + tile2.getPosition() + "_" + unitID,
                                "Capture 1 " + Mapper.getUnitBaseTypeFromAsyncID(unitID)));
                        shroadedFleets.add(Buttons.declineDeleteButtons(Lang.of(game)));
                        MessageHelper.sendMessageToChannelWithButtons(
                                event.getChannel(),
                                Msg.of("common.cloakedFleetsAbilityCaptureProduced")
                                        .build(game),
                                shroadedFleets);
                    }
                    if (player.hasLeaderUnlocked("redcreusshero") || player.hasLeaderUnlocked("crimsonhero")) {
                        List<Button> shroadedFleets = new ArrayList<>();
                        shroadedFleets.add(crimsonHeroCaptureButton(
                                player,
                                "cloakedFleets_" + tile2.getPosition() + "_" + unitID,
                                Mapper.getUnitBaseTypeFromAsyncID(unitID)));
                        shroadedFleets.add(Buttons.declineDeleteButtons(Lang.of(game)));
                        MessageHelper.sendMessageToChannelWithButtons(
                                event.getChannel(),
                                Msg.of("combat.crimsonHero.placeShip").build(player),
                                shroadedFleets);
                    }
                    if (tile2 != null
                            && !willSkipBuild
                            && player.hasAbility("rally_to_the_cause")
                            && player.getHomeSystemTile() == tile2
                            && !ButtonHelperAbilities.getTilesToRallyToTheCause(game, player)
                                    .isEmpty()) {
                        String msg = player.getRepresentation()
                                + " due to your **Rally to the Cause** ability, if you just produced a ship in your home system,"
                                + " you may produce up to 2 ships in a system that contains a planet with a trait,"
                                + " but does not contain a legendary planet or another player's units. Press button to resolve";
                        List<Button> buttons2 = new ArrayList<>();
                        buttons2.add(Buttons.green("startRallyToTheCause", "Rally To The Cause"));
                        buttons2.add(Buttons.declineDeleteButtons(Lang.of(game)));
                        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons2);
                    }
                    if (!willSkipBuild && player.hasTech("tf-rallythehorde")) {
                        offerRallyTheHorde(player, game);
                    }
                }
            }
        }
        if (!willSkipBuild && unitKey != null) {
            UnitModel producedUnit = player.getUnitFromUnitKey(unitKey);
            if (producedUnit != null) {
                BlueReverieArtifactRelicHandler.offerIndustrialArtifact(game, player, producedUnit);
            }
        }
        if (!willSkipBuild) {
            ShaleriSymmetryHandler.offer(game, player, tile, unitLong, unitLong.startsWith("2") ? 2 : 1);
        }
        String placedNotice = unitsPlaced != null ? unitsPlaced.build(player) : playerRep + " " + monumentPlaced;
        if (mycoProduction) {
            placedNotice += "\n"
                    + Msg.of("tactical.production.summary.cost").with("cost", 3).build(player);
        }
        MessageHelper.sendMessageToChannel(event.getChannel(), placedNotice);
        String message2 = TacticalActionMessages.unfogged("common.choosePlanetsExhaust", player)
                .build(player);
        List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "res");
        if (skipbuild.contains("freelancers")) {
            buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "freelancers");
        }
        if (player.hasTechReady("absol_st")) {
            buttons.add(Buttons.red("useTech_absol_st", Msg.of("common.sarweenTools.button"), Lang.of(game)));
        }
        if (player.hasRelic("boon_of_the_cerulean_god")) {
            buttons.add(Buttons.red("useRelic_boon", Msg.of("common.boonCeruleanGodRelic.button"), Lang.of(game)));
        }
        if (player.hasUnexhaustedLeader("ghotiagent")) {
            buttons.add(GhotiAgent.button(player));
        }
        if (player.hasUnexhaustedLeader("experimentalagent")) {
            buttons.add(ExperimentalGenome.button(player));
        }
        if (player.hasUnexhaustedLeader("mortheusagent")) {
            buttons.add(MortheusAgent.button(player));
        }
        Button DoneExhausting;
        if (!buttonID.contains("deleteButtons")) {
            DoneExhausting = DoneButtonKind.EXHAUSTING.red(buttonID, lang);
        } else {
            DoneExhausting = Buttons.doneExhaustingPlanets(lang);
        }
        buttons.add(DoneExhausting);
        if (!willSkipBuild) {
            if (player.hasTech("resarby")) buttons.add(MycoharmoniesHandler.paymentButton(player));
            if (!"pd".equalsIgnoreCase(unitID) && !"sd".equalsIgnoreCase(unitID)) {
                ParticleSynthesisService.applyProductionDiscount(game, player, tile);
            }
            String paymentType = skipbuild.contains("freelancers") ? "freelancers" : "res";
            String paymentPrompt = Helper.paymentPromptWithSpentThings(message2, player, game, paymentType);
            MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), paymentPrompt, buttons);
            if (player.hasUnlockedBreakthrough("solbt") && unitKey != null) {
                if (player.getUnitFromUnitKey(unitKey).getCapacityValue() > 0
                        && player.getUnitFromUnitKey(unitKey).getIsShip()) {
                    offerBellumGloriosum(
                            player,
                            game,
                            tile,
                            player.getUnitFromUnitKey(unitKey).getCapacityValue(),
                            event.getChannel());
                }
            }
        } else {
            if (skipbuild.contains("component")) {
                List<Button> systemButtons = StartTurnService.getStartOfTurnButtons(player, game, true, event);
                TurnMessages.sendEndTurnPrompt(
                        event.getMessageChannel(), player, TurnMessages.endTurnPromptAnotherAction(), systemButtons);
            }
            if (orbitalDrop) {
                List<Button> orbFollowUp = new ArrayList<>();
                if (player.hasUnit("sol_mech")
                        && (!tile.isScar(game)
                                || player.hasTech("resjolr")
                                || NatauAbilityHandler.commanderIgnoresAnomaly(game, player, tile, "scar"))
                        && (!ButtonHelper.isLawInPlay(game, "articles_war") || player.hasTech("resjolr"))
                        && ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "mech", true) < 4) {
                    orbFollowUp.add(Buttons.green(
                            "orbitalMechDrop_" + planetName,
                            Msg.of("tactical.production.orbitalDrop.mech.button"),
                            lang));
                    orbFollowUp.add(Buttons.red(
                            "finishComponentAction_spitItOut",
                            Msg.of("tactical.production.orbitalDrop.finish.button"),
                            lang));
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCorrectChannel(),
                            TacticalActionMessages.representation("tactical.production.orbitalDrop.mech", player)
                                    .build(player),
                            orbFollowUp);
                } else {
                    List<Button> systemButtons = StartTurnService.getStartOfTurnButtons(player, game, true, event);
                    TurnMessages.sendEndTurnPrompt(
                            event.getMessageChannel(),
                            player,
                            TurnMessages.endTurnPromptAnotherAction(),
                            systemButtons);
                }
            }
            if (xxchaTEhero && player.getExhaustedPlanets().contains(planetName)) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        TacticalActionMessages.representation("tactical.production.planetaryDefenseNexus", player)
                                .with("planet", Helper.getPlanetRepresentation(planetName, game))
                                .build(player));
                PlanetService.refreshPlanet(player, planetName);
            }
        }

        CommanderUnlockCheckService.checkPlayer(
                player, "saar", "mentak", "l1z1x", "argent", "naaz", "arborec", "titans");
        CommanderUnlockCheckService.checkPlayer(
                player, "tnelis", "cymiae", "kyro", "ghemina", "rohdhna", "cheiran", "celdauri", "iron");
        if ("warsun".equalsIgnoreCase(unitLong) && !willSkipBuild) {
            CommanderUnlockCheckService.checkPlayer(player, "muaat");
        } else if ("sd".equalsIgnoreCase(unitID)) {
            CommanderUnlockCheckService.checkPlayer(player, "cabal");
            tile = game.getTileFromPlanet(planetName);
            if (tile != null) {
                AgendaHelper.ministerOfIndustryCheck(player, game, tile, event);
            }
        }
        if (tile != null && tile.isFracture()) {
            CommanderUnlockCheckService.checkPlayer(player, "obsidian");
        }

        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("vadenYellowTechUse")
    public static void munitionsReserves(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (player.getTg() < 1) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentation()
                            + ", you have no trade goods, and thus cannot use _Krovoz Strike Teams_.");
            return;
        }
        String msg = player.fogSafeEmoji() + " spent 1 trade good " + player.gainTG(-1)
                + " to generate 1 additional hit using _Krovoz Strike Teams_. " + p2.getRepresentation()
                + ", please assign it with the \"Assign Hits\" button.";
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
    }

    @ButtonHandler("assignGravleash_")
    public static void assignGravleash(String buttonID, ButtonInteractionEvent event, Player player, Game game) {
        String pos = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(pos);
        List<Button> buttons = new ArrayList<>();
        UnitHolder uh = tile.getUnitHolders().get("space");
        for (UnitKey unit : uh.getUnitsByStateForPlayer(player).keySet()) {
            UnitModel um = player.getUnitFromUnitKey(unit);
            if (um == null || !um.getIsShip()) continue;
            buttons.add(Buttons.gray(
                    "chooseGravleash_" + um.getAsyncId(), um.localizedName(Lang.of(game)), unit.unitEmoji()));
        }
        String msg = Msg.of("combat.gravleash.chooseShip")
                .withPlayer(player)
                .with("system", tile.getRepresentationForButtons(game, player))
                .build(player);
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
    }

    @ButtonHandler("chooseGravleash_")
    public static void chooseGravleash(String buttonID, ButtonInteractionEvent event, Player player, Game game) {
        String unitID = buttonID.split("_")[1];
        game.setStoredValue("highestValueSingleUnit" + player.getFaction(), unitID);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("combat.gravleash.chosen")
                        .withPlayer(player)
                        .with("unit", player.getUnitFromAsyncID(unitID).getName())
                        .build(player));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("assCannonNDihmohn_")
    public static void resolveAssaultCannonNDihmohnCommander(
            String buttonID, ButtonInteractionEvent event, Player player, Game game) {
        String cause = buttonID.split("_")[1];
        String pos = buttonID.split("_")[2];
        Player opponent = null;
        String msg;
        Tile tile = game.getTileByPosition(pos);
        for (Player p2 : game.getRealPlayersNNeutral()) {
            if (p2 == player) {
                continue;
            }
            if (FoWHelper.playerHasShipsInSystem(p2, tile)
                    && !player.getAllianceMembers().contains(p2.getFaction())) {
                opponent = p2;
            }
        }
        if (opponent == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("combat.assaultCannon.noOpponent").build(player));
            return;
        }
        List<Button> buttons = ButtonHelper.getButtonsForRemovingAllUnitsInSystem(opponent, game, tile, "spacecombat");
        if (cause.contains("dihmohn")) {
            msg = opponent.getRepresentationUnfogged() + " " + player.fogSafeEmoji()
                    + " used Clona Bathru, the Dih-Mohn Commander, to generate a hit against you. Please assign it with buttons.";
        } else if (cause.contains("ds")) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("combat.dimensionalSplicer.used")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .build(player));
            buttons = getOpposingUnitsToHit(player, game, tile, false);
            msg = chooseOpposingUnitToHit(player, game);
        } else if (cause.contains("exo")) {
            DestroyUnitService.destroyUnits(event, tile, game, player.getColor(), "1 dread", true);
            buttons = getOpposingUnitsToHit(player, game, tile, true);
            msg = Msg.of("combat.hitOpponent.chooseOpposingUnitToDestroy")
                    .withPlayer(player)
                    .build(player);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("combat.exotrireme.dreadnoughtDestroyed")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .build(player));
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
        } else if (cause.contains("caled")) {
            buttons = getOpposingUnitsToHit(player, game, tile, true);
            msg = player.getRepresentation() + ", please choose which opposing unit to destroy.";
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation(false, false)
                            + " has chosen to destroy one of opposing ships using the _Caled_ Superweapon ability."
                            + " Note that the bot did not check if a straight line unimpeded by anomalies existed between the _Caled_ system and the active system.");
        } else if (cause.contains("belkosea")) {
            msg = opponent.getRepresentationUnfogged()
                    + ", your opponent used the Ascendancy to produce a hit against your non-fighter ships. Please assign it with buttons.";
            buttons = ButtonHelper.getButtonsForRemovingAllUnitsInSystem(opponent, game, tile, "combat");
        } else if (cause.contains("assEsc")) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), player.getRepresentation(false, false) + " used _Assault Escort_.");
            msg = opponent.getRepresentationUnfogged()
                    + ", your opponent used _Assault Escort_, forcing you to destroy a non-fighter ship. Please assign it with buttons.";
            buttons = ButtonHelper.getButtonsForRemovingAllUnitsInSystem(opponent, game, tile, "assaultcannoncombat");
        } else if (cause.contains("silentEdict")) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), player.getRepresentation(false, false) + " used _Silent Edict_.");
            buttons = getOpposingUnitsToHit(player, game, tile, false, true);
            msg = player.getRepresentation() + ", please choose which non-carrier opposing unit to hit.";
            VeylorUnitHandler.sendEdictDiscardButtons(game, player);
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("combat.assaultCannon.used")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .build(player));
            SpringContext.getBean(CombatReplayService.class)
                    .mirrorAssaultCannonAssigned(
                            game, player, event.getChannel().getName());
            msg = Msg.of("combat.assaultCannon.assignHit")
                    .with("opponent", Arg.player(opponent, PlayerForm.UNFOGGED))
                    .build(player);
            buttons = ButtonHelper.getButtonsForRemovingAllUnitsInSystem(opponent, game, tile, "assaultcannoncombat");
        }
        MessageHelper.sendMessageToChannelWithButtons(
                cause.contains("caled") ? player.getCorrectChannel() : event.getMessageChannel(), msg, buttons);
    }

    @ButtonHandler("domnaStepOne_")
    public static void offerDomnaStep2Buttons(ButtonInteractionEvent event, Game game, String buttonID) {
        String pos = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(pos);
        List<Button> buttons = new ArrayList<>();
        for (UnitKey unit : tile.getUnitHolders().get("space").getUnits().keySet()) {
            if (unit.unitType() == UnitType.Infantry || unit.unitType() == UnitType.Mech) {
                continue;
            }
            String unitName = unit.unitName();
            Button validTile = Buttons.green(
                    "domnaStepTwo_" + pos + "_" + unitName,
                    Msg.of("common.moveOneUnit.button")
                            .with("unit", UnitMessages.withState(UnitState.none, unit.unitType())),
                    Lang.of(game));
            buttons.add(validTile);
        }

        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.chooseUnitMove").build(game), buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("domnaStepTwo_")
    public static void offerDomnaStep3Buttons(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String pos1 = buttonID.split("_")[1];
        String unit = buttonID.split("_")[2];
        List<Button> buttons = new ArrayList<>();
        for (String pos2 : FoWHelper.getAdjacentTiles(game, pos1, player, false)) {
            if (pos1.equalsIgnoreCase(pos2)) {
                continue;
            }
            Tile tile2 = game.getTileByPosition(pos2);
            if (!FoWHelper.otherPlayersHaveShipsInSystem(player, tile2, game)) {
                buttons.add(Buttons.gray(
                        "domnaStepThree_" + pos1 + "_" + unit + "_" + pos2,
                        Msg.of("common.moveTo.button")
                                .with(
                                        "detail",
                                        Msg.of("common.unit.label.button").with("unit", unit))
                                .with("system", tile2.getRepresentationForButtons(game, player))
                                .build(game)));
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.chooseSystemWishMove").build(game), buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("domnaStepThree_")
    public static void resolveDomnaStep3Buttons(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String pos1 = buttonID.split("_")[1];
        Tile tile1 = game.getTileByPosition(pos1);
        String unit = buttonID.split("_")[2];
        String pos2 = buttonID.split("_")[3];
        Tile tile2 = game.getTileByPosition(pos2);
        MoveUnitService.moveUnits(event, tile1, game, player.getColor(), unit, tile2, "space");
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("common.moved1FromToWithAn")
                        .withFaction(player)
                        .with("detail", Msg.of("common.unit.label.button").with("unit", unit))
                        .with("system", tile1.getRepresentationForButtons(game, player))
                        .with("system2", tile2.getRepresentationForButtons(game, player))
                        .build(game));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("combatDrones")
    public static void offerCombatDroneButtons(ButtonInteractionEvent event, Game game, Player player) {
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        int numff;
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
            if (unitHolder instanceof Planet) {
                continue;
            }
            numff = unitHolder.getUnitCount(UnitType.Fighter, player.getColor());
            for (int x = 1; x < numff + 1; x++) {
                buttons.add(Buttons.green("combatDroneConvert_" + x, "" + x));
            }
        }
        buttons.add(Buttons.deleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged()
                        + ", please choose how many fighters you wish to convert to infantry.",
                buttons);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("offerMirvedaCommander")
    public static void offerMirvedaCommanderButtons(ButtonInteractionEvent event, Game game, Player player) {
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        int numinf;
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
            if (unitHolder instanceof Planet) {
                continue;
            }
            numinf = unitHolder.getUnitCount(UnitType.Infantry, player.getColor());
            for (int x = 1; x < numinf + 1; x++) {
                buttons.add(Buttons.green("resolveMirvedaCommander_" + x, "" + x));
            }
        }
        buttons.add(Buttons.deleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged()
                        + ", please choose how many infantry you wish to convert to fighters.",
                buttons);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("resolveMirvedaCommander_")
    public static void resolvingMirvedaCommander(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        int numff = Integer.parseInt(buttonID.split("_")[1]);
        if (numff > 0) {
            MoveUnitService.replaceUnit(
                    event, game, player, tile, tile.getSpaceUnitHolder(), UnitType.Infantry, UnitType.Fighter, numff);
        }
        List<Button> systemButtons = TacticalActionService.getLandingTroopsButtons(game, player, tile);
        String msg = player.getFactionEmojiOrColor() + " turned " + numff + " infantry into "
                + StringHelper.pluralize(numff, "fighter") + " using Assault Machina, the Mirveda commander.";
        event.getMessage()
                .editMessage(msg)
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(systemButtons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("combatDroneConvert_")
    public static void resolvingCombatDrones(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        int numff = Integer.parseInt(buttonID.split("_")[1]);
        if (numff > 0) {
            MoveUnitService.replaceUnit(
                    event, game, player, tile, tile.getSpaceUnitHolder(), UnitType.Fighter, UnitType.Infantry, numff);
        }
        List<Button> systemButtons = TacticalActionService.getLandingTroopsButtons(game, player, tile);
        String msg = player.getFactionEmojiOrColor() + " turned " + StringHelper.pluralize(numff, "fighter") + " into "
                + numff + " infantry using their **Combat Drones** ability.";
        event.getMessage()
                .editMessage(msg)
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(systemButtons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static boolean isNomadMechApplicable(Player player, boolean noMechPowers, UnitKey unitKey) {
        return "mech".equalsIgnoreCase(unitKey.unitName()) && player.hasUnit("nomad_mech") && !noMechPowers;
    }

    public static List<Button> getContractualObligationsButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Player p : game.getRealPlayers()) {
            if (game.isFowMode()) {
                buttons.add(Buttons.gray("resolveContractual_" + p.getFaction(), p.getColor()));
            } else {
                Button button = Buttons.gray(
                        "resolveContractual_" + p.getFaction(),
                        p.getFactionModel().getShortName());
                buttons.add(button.withEmoji(Emoji.fromFormatted(p.getFactionEmoji())));
            }
        }
        buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));
        return buttons;
    }

    @ButtonHandler("resolveContractual_")
    public static void resolveContractualObligations(
            String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String targetFaction = buttonID.replace("resolveContractual_", "");
        Player targetPlayer = game.getPlayerFromColorOrFaction(targetFaction);

        List<Button> buttons = new ArrayList<>();
        List<Tile> tiles = new ArrayList<>(CheckUnitContainmentService.getTilesContainingPlayersUnits(
                game, targetPlayer, Units.UnitType.Spacedock, Units.UnitType.PlenaryOrbital, Units.UnitType.Warsun));
        for (Tile tile : tiles) {
            Button tileButton = Buttons.green(
                    "produceOneUnitInTile_" + tile.getPosition() + "_sling",
                    tile.getRepresentationForButtons(game, targetPlayer));
            buttons.add(tileButton);
        }
        MessageHelper.sendMessageToChannelWithButtons(
                targetPlayer.getCorrectChannel(),
                targetPlayer.getRepresentationUnfogged()
                        + " " + (game.isFowMode() ? "Someone" : player.getRepresentationNoPing())
                        + " is using _Contractual Obligations_ to force you to produce 1 ship in a system that contains 1 or more of your space docks or war suns.\n"
                        + "Please choose the system you wish to produce 1 ship in.",
                buttons);

        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("common.usedContractualObligationsForceProduce")
                            .with("targetPlayer", targetPlayer.getRepresentationNoPing())
                            .build(game));
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }
}
