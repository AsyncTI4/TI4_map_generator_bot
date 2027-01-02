package ti4.helpers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir.ChoirAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirRootCardHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumPrimordialTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.xytheris.XytherisLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.arvaxi.ArvaxiBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.arvaxi.ArvaxiLeaderHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.zephyrion.ZephyrionBountyHandler;
import ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament.PlotCardsService;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.json.JsonMapperManager;
import ti4.model.AbilityModel;
import ti4.model.AgendaModel;
import ti4.model.BreakthroughModel;
import ti4.model.CombatModifierModel;
import ti4.model.Mapper;
import ti4.model.NamedCombatModifierModel;
import ti4.model.RelicModel;
import ti4.model.TechnologyModel;
import ti4.model.TileModel;
import ti4.model.UnitModel;
import ti4.service.breakthrough.ValefarZService;
import ti4.service.combat.CombatRollType;
import ti4.service.combat.StartCombatService;
import ti4.service.emoji.CardEmojis;
import ti4.service.franken.FrankenUnitService;
import ti4.service.game.MonumentsService;
import ti4.service.leader.genome.homebrew.tknova.AristocraticGenome;
import ti4.service.leader.genome.homebrew.tknova.HumanGenome;
import ti4.service.tactical.movement.RealityFieldImpactorService;
import tools.jackson.core.type.TypeReference;

@UtilityClass
public class CombatModHelper {

    private static final Set<String> CODE_CARD_ABILITIES =
            Set.of("bestow", "reflect", "ascend", "thwart", "deceive", "scourge");

    public static int getMaxDice(CombatModifierModel modifier, Player player, Player opponent) {
        if (modifier.getMaxDice() == null) {
            return 0;
        }
        if (!"shared_tech_max_prerequisites".equals(modifier.getMaxDiceScalingType()) || opponent == null) {
            return modifier.getMaxDice();
        }
        return player.getTechs().stream()
                .filter(opponent::hasTech)
                .map(Mapper::getTech)
                .filter(Objects::nonNull)
                .mapToInt(technology -> technology.getRequirements().orElse("").length())
                .max()
                .orElse(0);
    }

    private static Boolean IsModInScopeForUnits(
            List<UnitModel> units, CombatModifierModel modifier, CombatRollType rollType, Game game, Player player) {
        for (UnitModel unit : units) {
            if (modifier.isInScopeForUnit(unit, units, rollType, game, player)) {
                return true;
            }
        }
        return false;
    }

    public static List<NamedCombatModifierModel> getModifiers(
            Player player,
            Player opponent,
            Map<UnitModel, Integer> unitsByQuantity,
            Map<UnitModel, Integer> opponentUnitsByQuantity,
            TileModel tile,
            Game game,
            CombatRollType rollType,
            String modifierType) {
        return getModifiers(
                player, opponent, unitsByQuantity, opponentUnitsByQuantity, tile, game, rollType, null, modifierType);
    }

    public static List<NamedCombatModifierModel> getModifiers(
            Player player,
            Player opponent,
            Map<UnitModel, Integer> unitsByQuantity,
            Map<UnitModel, Integer> opponentUnitsByQuantity,
            TileModel tile,
            Game game,
            CombatRollType rollType,
            UnitHolder unitHolder,
            String modifierType) {
        List<NamedCombatModifierModel> modifiers = new ArrayList<>();
        Map<String, CombatModifierModel> combatModifiers = new HashMap<>(Mapper.getCombatModifiers());
        combatModifiers = new HashMap<>(combatModifiers.entrySet().stream()
                .filter(entry -> entry.getValue().getForCombatAbility() == rollType)
                .filter(entry -> entry.getValue().getType().equals(modifierType))
                .filter(entry -> !entry.getValue().getApplyToOpponent())
                .filter(entry -> IsModInScopeForUnits(
                        new ArrayList<>(unitsByQuantity.keySet()), entry.getValue(), rollType, game, player))
                .collect(Collectors.toMap(Entry::getKey, Entry::getValue)));

        for (String ability : player.getAbilities()) {
            Optional<CombatModifierModel> relevantMod = combatModifiers.values().stream()
                    .filter(modifier -> modifier.isRelevantTo(Constants.ABILITY, ability))
                    .findFirst();

            if (relevantMod.isPresent()
                    && checkModPassesCondition(
                            relevantMod.get(),
                            tile,
                            player,
                            opponent,
                            unitsByQuantity,
                            opponentUnitsByQuantity,
                            game)) {
                AbilityModel abilityModel = Mapper.getAbility(ability);
                modifiers.add(
                        new NamedCombatModifierModel(relevantMod.get(), abilityModel.getRepresentation(Lang.of(game))));
            }
        }

        for (String tech : player.getTechs()) {
            Optional<CombatModifierModel> relevantMod = combatModifiers.values().stream()
                    .filter(modifier -> modifier.isRelevantTo(Constants.TECH, tech))
                    .findFirst();

            if (relevantMod.isPresent()
                    && checkModPassesCondition(
                            relevantMod.get(),
                            tile,
                            player,
                            opponent,
                            unitsByQuantity,
                            opponentUnitsByQuantity,
                            game)) {
                TechnologyModel technologyModel = Mapper.getTech(tech);
                modifiers.add(new NamedCombatModifierModel(
                        relevantMod.get(), technologyModel.getRepresentation(true, Lang.of(game))));
            }
        }

        if (opponent != null
                && opponent != player
                && ((player != game.getActivePlayer() && opponent == game.getActivePlayer())
                        || player == game.getActivePlayer())) {
            for (String tech : opponent.getTechs()) {
                Optional<CombatModifierModel> relevantMod = combatModifiers.values().stream()
                        .filter(modifier -> modifier.isRelevantTo("opponent_tech", tech))
                        .findFirst();

                if (relevantMod.isPresent()
                        && checkModPassesCondition(
                                relevantMod.get(),
                                tile,
                                player,
                                opponent,
                                unitsByQuantity,
                                opponentUnitsByQuantity,
                                game)) {
                    TechnologyModel technologyModel = Mapper.getTech(tech);
                    modifiers.add(new NamedCombatModifierModel(
                            relevantMod.get(), technologyModel.getRepresentation(true, Lang.of(game))));
                }
            }
        }

        for (String relic : player.getRelics()) {
            Optional<CombatModifierModel> relevantMod = combatModifiers.values().stream()
                    .filter(modifier -> modifier.isRelevantTo(Constants.RELIC, relic))
                    .findFirst();

            if (relevantMod.isPresent()
                    && checkModPassesCondition(
                            relevantMod.get(),
                            tile,
                            player,
                            opponent,
                            unitsByQuantity,
                            opponentUnitsByQuantity,
                            game)) {
                RelicModel relicModel = Mapper.getRelic(relic);
                String relicName = "specialized_augmentations".equals(relic)
                        ? relicModel.getSimpleRepresentation(false, Lang.of(game))
                        : relicModel.getSimpleRepresentation(true, Lang.of(game));
                modifiers.add(new NamedCombatModifierModel(relevantMod.get(), relicName));
            }
        }

        List<AgendaModel> lawAgendasTargetingPlayer = game.getLawsInfo().entrySet().stream()
                .filter(entry -> entry.getValue().equals(player.getFaction())
                        || entry.getValue().equals(player.getColor()))
                .map(entry -> Mapper.getAgenda(entry.getKey()))
                .toList();
        for (AgendaModel agenda : lawAgendasTargetingPlayer) {
            Optional<CombatModifierModel> relevantMod = combatModifiers.values().stream()
                    .filter(modifier -> modifier.isRelevantTo(Constants.AGENDA, agenda.getAlias()))
                    .findFirst();

            if (relevantMod.isPresent()
                    && checkModPassesCondition(
                            relevantMod.get(),
                            tile,
                            player,
                            opponent,
                            unitsByQuantity,
                            opponentUnitsByQuantity,
                            game)) {
                modifiers.add(new NamedCombatModifierModel(
                        relevantMod.get(), CardEmojis.Agenda + " " + agenda.localizedName(Lang.of(game))));
            }
        }

        List<UnitModel> unitsInCombat = new ArrayList<>(unitsByQuantity.keySet());
        for (UnitModel unit : unitsInCombat) {
            Optional<CombatModifierModel> relevantMod = combatModifiers.values().stream()
                    .filter(modifier -> modifier.isRelevantTo(Constants.UNIT, unit.getAlias()))
                    .filter(modifier -> modifier.getRelated().stream()
                            .filter(related -> "mutation".equals(related.getType()))
                            .allMatch(related -> player.hasMutation(related.getAlias())
                                    && (!"cmutation_beta".equals(related.getAlias())
                                            || player.hasAbility("iterative_morphogenesis"))))
                    .findFirst();

            if (relevantMod.isPresent()
                    && checkModPassesCondition(
                            relevantMod.get(),
                            tile,
                            player,
                            opponent,
                            unitsByQuantity,
                            opponentUnitsByQuantity,
                            unitHolder,
                            game)) {
                String unitHeader = unit.getUnitEmoji() + " **__" + unit.localizedName(Lang.of(game)) + "__**";
                String unitModName = relevantMod.get().getRelated().stream()
                        .filter(r -> Constants.UNIT.equals(r.getType())
                                && unit.getAlias().equals(r.getAlias())
                                && r.getMessage() != null)
                        .map(r -> unitHeader + ": " + r.getMessage())
                        .findFirst()
                        .orElse(unitHeader + " " + unit.getAbility().orElse(""));
                modifiers.add(new NamedCombatModifierModel(relevantMod.get(), unitModName));
            }
            if (unit.getUnitType() == UnitType.Mech
                    && !"kryxos_mech2".equals(unit.getAlias())
                    && FrankenUnitService.isDuplicateUnitCombiningEnabled(player)
                    && player.hasUnit("kryxos_mech2")
                    && player.hasAbility("iterative_morphogenesis")
                    && player.hasMutation("cmutation_beta")) {
                combatModifiers.values().stream()
                        .filter(modifier -> modifier.isRelevantTo("mutation", "cmutation_beta"))
                        .filter(modifier -> checkModPassesCondition(
                                modifier,
                                tile,
                                player,
                                opponent,
                                unitsByQuantity,
                                opponentUnitsByQuantity,
                                unitHolder,
                                game))
                        .findFirst()
                        .ifPresent(modifier -> modifiers.add(new NamedCombatModifierModel(
                                modifier, unit.getUnitEmoji() + " **__" + unit.localizedName(Lang.of(game)) + "__**")));
            }
            if (unit.getUnitType() == UnitType.Flagship && player.hasUnlockedBreakthrough("nekrobt")) {
                for (String fs : ValefarZService.getFlagshipAbilitys(game, player)) {
                    UnitModel fsUnit = Mapper.getUnit(fs);
                    if (fsUnit == null || fsUnit == unit) continue;
                    Optional<CombatModifierModel> relevantMod2 = combatModifiers.values().stream()
                            .filter(modifier -> modifier.isRelevantTo(Constants.UNIT, fsUnit.getAlias()))
                            .findFirst();
                    if (relevantMod2.isPresent()
                            && checkModPassesCondition(
                                    relevantMod2.get(),
                                    tile,
                                    player,
                                    opponent,
                                    unitsByQuantity,
                                    opponentUnitsByQuantity,
                                    game)) {
                        modifiers.add(new NamedCombatModifierModel(
                                relevantMod2.get(),
                                fsUnit.getUnitEmoji() + " " + fsUnit.getName() + " "
                                        + fsUnit.getAbility().orElse("")));
                    }
                }
            }
        }

        for (Leader leader : game.playerUnlockedLeadersOrAlliance(player)) {
            if (leader.isExhausted() || leader.isLocked()) {
                continue;
            }
            Optional<CombatModifierModel> relevantMod = combatModifiers.values().stream()
                    .filter(modifier -> modifier.isRelevantTo(Constants.LEADER, leader.getId()))
                    .findFirst();

            if (relevantMod.isPresent()
                    && checkModPassesCondition(
                            relevantMod.get(),
                            tile,
                            player,
                            opponent,
                            unitsByQuantity,
                            opponentUnitsByQuantity,
                            game)) {
                modifiers.add(new NamedCombatModifierModel(
                        relevantMod.get(), Helper.getLeaderFullRepresentation(leader, Lang.of(game))));
            }
        }
        for (BreakthroughModel model : player.getBreakthroughModels()) {
            List<CombatModifierModel> relevantMods = combatModifiers.values().stream()
                    .filter(modifier -> modifier.isRelevantTo("breakthrough", model.getAlias()))
                    .toList();
            for (CombatModifierModel mod : relevantMods) {
                if (checkModPassesCondition(
                        mod, tile, player, opponent, unitsByQuantity, opponentUnitsByQuantity, game)) {
                    modifiers.add(new NamedCombatModifierModel(mod, model.getRepresentation(true, Lang.of(game))));
                }
            }
        }

        List<CombatModifierModel> customAlwaysRelveantMods = combatModifiers.values().stream()
                .filter(modifier -> modifier.isRelevantTo(Constants.CUSTOM, Constants.CUSTOM))
                .toList();
        for (CombatModifierModel relevantMod : customAlwaysRelveantMods) {
            if (checkModPassesCondition(
                    relevantMod,
                    tile,
                    player,
                    opponent,
                    unitsByQuantity,
                    opponentUnitsByQuantity,
                    "beans_fortifications".equals(relevantMod.getCondition()) ? unitHolder : null,
                    game)) {
                String displayName = switch (relevantMod.getAlias()) {
                    case "letnev_agent" -> Msg.of("combat.rollNote.letnevAgent").build(game);
                    case "sol_agent" -> Msg.of("combat.rollNote.solAgent").build(game);
                    case null, default -> relevantMod.getRelated().getFirst().getMessage();
                };
                if (relevantMod.getDisplayUnitAlias() != null) {
                    UnitModel unitModel = Mapper.getUnit(relevantMod.getDisplayUnitAlias());
                    if (unitModel != null) {
                        displayName = unitModel.getUnitEmoji() + " **__" + unitModel.localizedName(Lang.of(game))
                                + "__**: " + displayName;
                    }
                }
                modifiers.add(new NamedCombatModifierModel(relevantMod, displayName));
            }
        }
        Set<NamedCombatModifierModel> set = new HashSet<>(modifiers);

        return new ArrayList<>(set);
    }

    public static Integer getCombinedModifierForUnit(
            UnitModel unit,
            Integer numOfUnit,
            List<NamedCombatModifierModel> modifiers,
            Player player,
            Player opponent,
            Game game,
            List<UnitModel> playerUnits,
            CombatRollType rollType,
            Tile tile,
            UnitHolder unitHolder) {
        int modsValue = 0;
        for (NamedCombatModifierModel namedModifier : modifiers) {
            CombatModifierModel modifier = namedModifier.getModifier();
            if ("beans_fortifications".equals(modifier.getCondition())
                    && (tile == null
                            || unitHolder == null
                            || tile.getUnitHolders().values().stream().noneMatch(holder -> holder == unitHolder)
                            || (unitHolder.getUnitsByStateForPlayer(player).keySet().stream()
                                            .noneMatch(key -> key.asyncID().equals(unit.getAsyncId()))
                                    && (rollType != CombatRollType.bombardment
                                            || tile
                                                    .getSpaceUnitHolder()
                                                    .getUnitsByStateForPlayer(player)
                                                    .keySet()
                                                    .stream()
                                                    .noneMatch(
                                                            key -> key.asyncID().equals(unit.getAsyncId()))))))
                continue;
            if (modifier.isInScopeForUnit(unit, playerUnits, rollType, game, player)) {
                Integer modValue =
                        getVariableModValue(modifier, player, opponent, game, unit, tile, rollType, unitHolder);
                Integer perUnitCount = 1;
                if (modifier.getApplyEachForQuantity()) {
                    perUnitCount = numOfUnit;
                }
                modsValue += (modValue * perUnitCount);
            }
        }
        return modsValue;
    }

    private static Boolean checkModPassesCondition(
            CombatModifierModel modifier,
            TileModel onTile,
            Player player,
            Player opponent,
            Map<UnitModel, Integer> unitsByQuantity,
            Map<UnitModel, Integer> opponentUnitsByQuantity,
            Game game) {
        return checkModPassesCondition(
                modifier, onTile, player, opponent, unitsByQuantity, opponentUnitsByQuantity, null, game);
    }

    private static boolean genomeBoostsSeveralUnits(
            Game game, Player player, String genomeId, Map<UnitModel, Integer> unitsByQuantity) {
        return game.getStoredValue(genomeId).contains(player.getFaction()) && unitCount(unitsByQuantity) >= 2;
    }

    private static boolean genomeBoostsOneUnit(
            Game game, Player player, String genomeId, Map<UnitModel, Integer> unitsByQuantity) {
        return game.getStoredValue(genomeId).contains(player.getFaction()) && unitCount(unitsByQuantity) == 1;
    }

    private static int unitCount(Map<UnitModel, Integer> unitsByQuantity) {
        return unitsByQuantity == null
                ? 0
                : unitsByQuantity.values().stream().mapToInt(Integer::intValue).sum();
    }

    private static Boolean checkModPassesCondition(
            CombatModifierModel modifier,
            TileModel onTile,
            Player player,
            Player opponent,
            Map<UnitModel, Integer> unitsByQuantity,
            Map<UnitModel, Integer> opponentUnitsByQuantity,
            UnitHolder unitHolder,
            Game game) {
        boolean meetsCondition = false;

        Tile tile = null;
        String onTileId = onTile == null ? null : onTile.getId();
        if (onTileId != null) {
            tile = game.getTile(onTileId);
        }
        Tile combatTile = tile;
        String condition = "";
        if (modifier != null && modifier.getCondition() != null) {
            condition = modifier.getCondition();
        }
        switch (condition) {
            case "own_warsun_in_system" ->
                meetsCondition =
                        combatTile != null && combatTile.getSpaceUnitHolder().getUnitCount(UnitType.Warsun, player) > 0;
            case "beans_fortifications" -> {
                Tile source = unitHolder == null
                        ? combatTile
                        : game.getTileMap().values().stream()
                                .filter(candidate -> candidate.getUnitHolders().values().stream()
                                        .anyMatch(holder -> holder == unitHolder))
                                .findFirst()
                                .orElse(null);
                meetsCondition = source != null
                        && source.getPlanetUnitHolders().stream()
                                .anyMatch(planet -> player.getPlanets().contains(planet.getName())
                                        && planet.getTokenList().contains("attachment_beansfortifications.png"));
            }
            case Constants.MOD_OPPONENT_TEKKLAR_PLAYER_OWNER -> {
                if (opponent != null
                        && (player.getPromissoryNotesOwned().stream().anyMatch("tekklar"::equals)
                                || player.getPromissoryNotesOwned().stream()
                                        .anyMatch("sigma_tekklar_legion"::equals))) {
                    meetsCondition = opponent.getTempCombatModifiers().stream()
                                    .anyMatch(mod -> "tekklar".equals(mod.getRelatedID())
                                            && Constants.PROMISSORY_NOTES.equals(mod.getRelatedType()))
                            || opponent.getNewTempCombatModifiers().stream()
                                    .anyMatch(mod -> "tekklar".equals(mod.getRelatedID())
                                            && Constants.PROMISSORY_NOTES.equals(mod.getRelatedType()));
                }
            }
            case Constants.MOD_OPPONENT_FRAG -> {
                if (opponent != null) {
                    meetsCondition = !opponent.getFragments().isEmpty();
                }
            }
            case Constants.MOD_OPPONENT_STOLEN_TECH -> {
                if (ButtonHelper.isLawInPlay(game, "articles_war")) {
                    return false;
                }
                if (opponent != null) {
                    String opponentFaction = opponent.getFaction();
                    if (opponentFaction.contains("keleres")) {
                        meetsCondition = player.getTechs().stream()
                                .map(Mapper::getTech)
                                .anyMatch(tech ->
                                        "keleres".equals(tech.getFaction().orElse("")));
                    } else {
                        meetsCondition = player.getTechs().stream()
                                .map(Mapper::getTech)
                                .anyMatch(tech -> tech.getFaction().orElse("").equals(opponentFaction));
                    }
                }
            }
            case Constants.MOD_PLANET_MR_LEGEND_HOME -> {
                if (onTile == null) break;
                Tile homeSystemTile = player.getHomeSystemTile();
                if (homeSystemTile != null && onTileId.equals(homeSystemTile.getTileID())) {
                    meetsCondition = true;
                }
                if (onTile.getPlanets() != null
                        && onTile.getPlanets().stream()
                                .anyMatch(planetId -> StringUtils.isNotBlank(
                                        Mapper.getPlanet(planetId).getLegendaryAbilityName()))) {
                    meetsCondition = true;
                }
                if (onTile.getPlanets() != null && onTile.getPlanets().contains(Constants.MR)) {
                    meetsCondition = true;
                }
                if (game.getTile(onTileId) != null) {
                    if (ButtonHelper.isTileLegendary(game.getTile(onTileId))) {
                        meetsCondition = true;
                    }
                }
            }
            case Constants.MOD_HAS_FRAGILE ->
                meetsCondition = player.hasAbility("fragile") && !ButtonHelper.isLawInPlay(game, "articles_war");
            case Constants.MOD_OPPONENT_NO_CC_FLEET ->
                meetsCondition = !player.getMahactCC().contains(opponent.getColor());
            case "next_to_structure" ->
                meetsCondition = (!ButtonHelperAgents.getAdjacentTilesWithStructuresInThem(player, game, tile)
                                .isEmpty()
                        || ButtonHelperAgents.doesTileHaveAStructureInIt(player, tile));
            case "fracture_combat" -> meetsCondition = tile != null && tile.isFracture();
            case "fracture_ingress_combat" ->
                meetsCondition = tile != null
                        && (tile.isFracture()
                                || tile.getSpaceUnitHolder().getTokenList().contains(Constants.TOKEN_INGRESS));
            case "anomaly_combat" -> meetsCondition = tile != null && tile.isAnomaly(game, player);
            case "fracture_anomaly_combat" ->
                meetsCondition = tile != null && (tile.isFracture() || tile.isAnomaly(game, player));
            case Constants.MOD_UNITS_TWO_MATCHING_NOT_FF -> {
                if (unitsByQuantity.size() == 1) {
                    Entry<UnitModel, Integer> unitByQuantity = new ArrayList<>(unitsByQuantity.entrySet()).getFirst();
                    meetsCondition = unitByQuantity.getValue() == 2
                            && !"fighter"
                                    .equalsIgnoreCase(unitByQuantity.getKey().getBaseType());
                } else if (unitsByQuantity.size() == 2) {
                    Entry<UnitModel, Integer> unitByQuantity = new ArrayList<>(unitsByQuantity.entrySet()).get(0);
                    Entry<UnitModel, Integer> unitByQuantity2 = new ArrayList<>(unitsByQuantity.entrySet()).get(1);
                    String baseType1 = unitByQuantity.getKey().getBaseType();
                    String baseType2 = unitByQuantity2.getKey().getBaseType();
                    if ("fighter".equalsIgnoreCase(baseType1) || "fighter".equalsIgnoreCase(baseType2)) {
                        if (!"fighter".equalsIgnoreCase(baseType1)) {
                            meetsCondition = unitByQuantity.getValue() == 2;
                        } else {
                            meetsCondition = unitByQuantity2.getValue() == 2;
                        }
                    } else if (("flagship".equalsIgnoreCase(baseType1) || "lady".equalsIgnoreCase(baseType1))
                            && ("flagship".equalsIgnoreCase(baseType2) || "lady".equalsIgnoreCase(baseType2))) {
                        meetsCondition = true;
                    }
                } else if (unitsByQuantity.size() == 3) {
                    List<Entry<UnitModel, Integer>> entries = new ArrayList<>(unitsByQuantity.entrySet());
                    meetsCondition = entries.stream().limit(3).allMatch(entry -> {
                        String baseType = entry.getKey().getBaseType();
                        return "fighter".equalsIgnoreCase(baseType)
                                || "flagship".equalsIgnoreCase(baseType)
                                || "lady".equalsIgnoreCase(baseType);
                    });
                }
            }
            case Constants.MOD_NEBULA_DEFENDER -> {
                Player activePlayer = game.getActivePlayer();
                if (onTile != null
                        && (onTile.isNebula() || tile.isNebula(game))
                        && !RealityFieldImpactorService.nullifies(game, tile)
                        && activePlayer != null
                        && !activePlayer.getUserID().equals(player.getUserID())
                        && !activePlayer.getAllianceMembers().contains(player.getFaction())
                        && !ArcanumPrimordialTechHandler.planeShiftIgnoresAnomalies(game, activePlayer)
                        && !game.getStoredValue("mahactHeroTarget").equalsIgnoreCase(player.getFaction())) {
                    meetsCondition = true;
                }
            }
            case Constants.MOD_VERYDITH_FLAGSHIP -> {
                List<Player> eligiblePlayers = game.getRealPlayersExcludingThis(player);
                for (Player otherPlayer : eligiblePlayers) {
                    String ccID = Mapper.getCCID(otherPlayer.getColor());
                    if (tile.hasCC(ccID) && ButtonHelper.doesPlayerHaveFSHere("verydith_flagship", player, tile)) {
                        meetsCondition = true;
                    }
                }
            }
            case "nebula_cosmic_defender" -> {
                Player activePlayer = game.getActivePlayer();
                if (game.isCosmicPhenomenaeMode()
                        && onTile != null
                        && (onTile.isNebula() || tile.isNebula(game))
                        && !RealityFieldImpactorService.nullifies(game, tile)
                        && activePlayer != null
                        && !activePlayer.getUserID().equals(player.getUserID())
                        && !activePlayer.getAllianceMembers().contains(player.getFaction())
                        && !ArcanumPrimordialTechHandler.planeShiftIgnoresAnomalies(game, activePlayer)
                        && !game.getStoredValue("mahactHeroTarget").equalsIgnoreCase(player.getFaction())) {
                    meetsCondition = true;
                }
            }
            case "arcane_defender" -> {
                if (tile != null) {
                    for (UnitHolder uH : tile.getPlanetUnitHolders()) {
                        if (uH.getTokenList().contains("attachment_arcane_citadel.png")) {
                            if (player.getPlanets().contains(uH.getName()) && game.getActivePlayer() != player) {
                                boolean allThere = true;
                                for (Entry<UnitModel, Integer> entry : unitsByQuantity.entrySet()) {
                                    if (uH.getUnitCount(entry.getKey().getUnitType(), player) != entry.getValue()) {
                                        allThere = false;
                                    }
                                }
                                if (allThere) {
                                    meetsCondition = true;
                                }
                            }
                        }
                    }
                }
            }
            case "ground_combat_defender" -> {
                StartCombatService.CurrentCombat combat = StartCombatService.getCurrentCombat(game);
                meetsCondition = combat != null
                        && combat.unitHolderName() != null
                        && !Constants.SPACE.equals(combat.unitHolderName())
                        && tile != null
                        && combat.tilePosition().equals(tile.getPosition())
                        && combat.factions().contains(player.getFaction())
                        && game.getActivePlayer() != null
                        && player != game.getActivePlayer();
            }
            case "bloom_mech_defender" -> {
                StartCombatService.CurrentCombat combat = StartCombatService.getCurrentCombat(game);
                meetsCondition = combat != null
                        && combat.unitHolderName() != null
                        && !Constants.SPACE.equals(combat.unitHolderName())
                        && tile != null
                        && combat.tilePosition().equals(tile.getPosition())
                        && combat.factions().contains(player.getFaction())
                        && player != game.getActivePlayer()
                        && BloomAbilityHandler.wasCoexistingAtStartOfAction(game, player, combat.unitHolderName());
            }
            case "bloom_flagship_in_combat" ->
                meetsCondition = unitsByQuantity != null
                        && unitsByQuantity.keySet().stream().anyMatch(unit -> "bloom_flagship".equals(unit.getAlias()));
            case "valdyrjur_flagship_in_system" ->
                meetsCondition = combatTile != null
                        && game.getRealPlayers().stream()
                                .anyMatch(playerWithFlagship -> ButtonHelper.doesPlayerHaveFSHere(
                                        "valdyrjur_flagship", playerWithFlagship, combatTile));
            case "sepulchre_more_damaged_than_undamaged", "choir_more_damaged_than_undamaged_in_system" ->
                meetsCondition = ChoirAbilityHandler.hasMoreDamagedShipsThanUndamagedShipsInSystem(game, tile);
            case "sepulchre_more_undamaged_than_damaged", "choir_more_undamaged_than_damaged_in_system" ->
                meetsCondition = ChoirAbilityHandler.hasMoreUndamagedShipsThanDamagedShipsInSystem(game, tile);
            case "vaylerianhero" -> {
                if (player == game.getActivePlayer()
                        && !game.getStoredValue("vaylerianHeroActive").isEmpty()) {
                    meetsCondition = true;
                }
            }
            case "arvaxihero" -> meetsCondition = ArvaxiLeaderHandler.isHeroActiveForCombat(game, player, tile);
            case "zephyrion_flagship_bounty" ->
                meetsCondition = opponentUnitsByQuantity != null
                        && ZephyrionBountyHandler.hasBountyOnAnyUnit(game, opponent, opponentUnitsByQuantity.keySet());
            case "tnelisopponentfs" -> {
                if (ButtonHelper.doesPlayerHaveFSHere("tnelis_flagship", opponent, tile)
                        && FoWHelper.otherPlayersHaveShipsInSystem(player, tile, game)
                        && FoWHelper.playerHasShipsInSystem(player, tile)) {
                    meetsCondition = true;
                }
            }
            case "solagent" -> {
                if (game.getStoredValue("solagent").contains(player.getFaction())) {
                    meetsCondition = true;
                }
            }
            case "tknovahumanagent" ->
                meetsCondition = genomeBoostsSeveralUnits(game, player, HumanGenome.ID, unitsByQuantity);
            case "tknovahumanagentSingle" ->
                meetsCondition = genomeBoostsOneUnit(game, player, HumanGenome.ID, unitsByQuantity);
            case "tknovaaristocraticagent" ->
                meetsCondition = genomeBoostsSeveralUnits(game, player, AristocraticGenome.ID, unitsByQuantity);
            case "tknovaaristocraticagentSingle" ->
                meetsCondition = genomeBoostsOneUnit(game, player, AristocraticGenome.ID, unitsByQuantity);
            case "letnevagent" -> {
                if (game.getStoredValue("letnevagent").contains(player.getFaction())) {
                    meetsCondition = true;
                }
            }
            case "classifiedWeapons" -> {
                if (game.getStoredValue("classifiedWeapons").startsWith(player.getFaction() + ";")) {
                    meetsCondition = true;
                }
            }
            case "thalnosPlusOne" -> {
                if ("true".equalsIgnoreCase(game.getStoredValue("thalnosPlusOne"))) {
                    meetsCondition = true;
                }
            }
            case "galvanized" -> {
                if (tile != null) {
                    for (UnitHolder uh : tile.getUnitHolders().values()) {
                        // UnitHolder uh = getCorrectUnitHolder(unitsByQuantity, tile, opponent);
                        for (UnitKey uk :
                                uh.getUnitsByStateForPlayer(player.getColorID()).keySet()) {
                            if (uh.getGalvanizedUnitCount(uk) > 0) {
                                meetsCondition = true;
                            }
                        }
                    }
                }
                if (unitHolder != null) {
                    for (UnitKey uk : unitHolder
                            .getUnitsByStateForPlayer(player.getColorID())
                            .keySet()) {
                        if (unitHolder.getGalvanizedUnitCount(uk) > 0) {
                            meetsCondition = true;
                        }
                    }
                }
                for (UnitModel unitModel : unitsByQuantity.keySet()) {
                    if ("xxcha_flagship".equalsIgnoreCase(unitModel.getId())) {
                        Tile tile2 = ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Flagship)
                                .getFirst();
                        if (tile2 != null) {
                            for (UnitHolder uh : tile2.getUnitHolders().values()) {
                                for (UnitKey uk : uh.getUnitsByStateForPlayer(player.getColorID())
                                        .keySet()) {
                                    if (uh.getGalvanizedUnitCount(uk) > 0) {
                                        meetsCondition = true;
                                    }
                                }
                            }
                        }
                    }
                }
                if (game.isErwansGambitMode() && !"letnev".equalsIgnoreCase(player.getFaction())) {
                    meetsCondition = false;
                }
            }
            case "opponent_has_sftt" -> {
                if (player.hasUnlockedBreakthrough("winnubt") && getOpponentSfttCount(opponent) > 0) {
                    meetsCondition = true;
                }
            }
            case "opponent_has_been_asailed" -> {
                if (PlotCardsService.isAssailed(player, opponent)) {
                    meetsCondition = true;
                }
            }
            case "nivyn_commander_damaged" -> {
                if (game.playerHasLeaderUnlockedOrAlliance(player, "nivyncommander")) {
                    meetsCondition = true;
                }
            }
            case "toldar_commander_particular" -> {
                if (game.playerHasLeaderUnlockedOrAlliance(player, "toldarcommander")) {
                    int ownUnits = 0;
                    int opponentUnits = 0;
                    for (Integer i : unitsByQuantity.values()) {
                        ownUnits += i;
                    }
                    for (Integer i : opponentUnitsByQuantity.values()) {
                        opponentUnits += i;
                    }
                    meetsCondition = ownUnits <= opponentUnits;
                }
            }
            case "toldar_mech_owner" -> meetsCondition = player.ownsUnit("toldar_mech");
            case "lizho_commander_particular" -> {
                if (game.playerHasLeaderUnlockedOrAlliance(player, "lizhocommander")) {
                    int nonFighter = 0;
                    int infantry = 0;
                    int ships = 0;
                    for (Entry<UnitModel, Integer> entry : unitsByQuantity.entrySet()) {
                        UnitModel unitM = entry.getKey();
                        if (unitM.getIsShip()) {
                            if (!"fighter".equalsIgnoreCase(unitM.getBaseType())) {
                                nonFighter += entry.getValue();
                            }
                            ships += entry.getValue();
                        } else {
                            if ("infantry".equalsIgnoreCase(unitM.getBaseType())) {
                                infantry += entry.getValue();
                            }
                        }
                    }
                    if (ships > 0 && nonFighter < 2) {
                        meetsCondition = true;
                    } else if (ships < 1 && infantry < 2) {
                        meetsCondition = true;
                    }
                }
            }
            case "naazFS" -> {
                if (ButtonHelper.doesPlayerHaveFSHere(
                                "naaz_flagship", player, game.getTileByPosition(game.getActiveSystem()))
                        || ButtonHelper.doesPlayerHaveFSHere(
                                "sigma_naazrokha_flagship_2", player, game.getTileByPosition(game.getActiveSystem()))) {
                    meetsCondition = true;
                }
            }
            case "technotemplar" -> {
                if (tile != null && player.hasUnit("vyserix_mech")) {
                    List<Tile> tilesToCheck = new ArrayList<>();
                    tilesToCheck.add(tile);
                    if (unitsByQuantity.keySet().stream().anyMatch(UnitModel::getDeepSpaceCannon)) {
                        for (String adjPos : Adjacency.of(game, player).into(tile.getPosition())) {
                            Tile adjTile = game.getTileByPosition(adjPos);
                            if (adjTile != null) {
                                tilesToCheck.add(adjTile);
                            }
                        }
                    }
                    checkTiles:
                    for (Tile t : tilesToCheck) {
                        for (UnitHolder uh : t.getPlanetUnitHolders()) {
                            if (uh.getUnitCount(UnitType.Mech, player.getColor()) > 0) {
                                meetsCondition = true;
                                break checkTiles;
                            }
                        }
                    }
                }
            }
            case "opponent_strat_cards_exhausted" ->
                meetsCondition = opponent != null && game.getPlayedSCs().containsAll(opponent.getSCs());
            case "space_dock_on_holder" -> {
                if (unitHolder != null) {
                    for (Player p : game.getRealPlayers()) {
                        if (unitHolder.getUnitCount(UnitType.Spacedock, p.getColor()) > 0) {
                            meetsCondition = true;
                            break;
                        }
                    }
                }
            }
            case "arvaxi_engine" -> {
                String stored = game.getStoredValue("arvaxiMobilizationEngine");
                if (!stored.isEmpty()) {
                    int firstSep = stored.indexOf('_');
                    meetsCondition = firstSep > 0 && player.getFaction().equals(stored.substring(0, firstSep));
                }
            }
            case "bluetfMech" -> {
                if (player.hasUnit("bluetf_mech")) {
                    for (UnitModel unitModel : unitsByQuantity.keySet()) {
                        if (unitModel.getCapacityValue() > 0) {
                            meetsCondition = true;
                            break;
                        }
                    }
                }
            }
            case "wildMB" -> {
                if (game.isWildWildGalaxyMode()
                        && !game.getStoredValue("wildMB" + player.getFaction()).isEmpty()) {
                    game.removeStoredValue("wildMB" + player.getFaction());
                    meetsCondition = true;
                }
            }
            case "sigma_argent_flagship_1" ->
                meetsCondition = ButtonHelper.doesPlayerHaveFSHere(
                        "sigma_argent_flagship_1", player, game.getTileByPosition(game.getActiveSystem()));
            case "sigma_argent_flagship_2" -> {
                meetsCondition = ButtonHelper.doesPlayerHaveFSHere("sigma_argent_flagship_2", player, tile);
                for (String adjPos : Adjacency.of(game, player).into(tile.getPosition())) {
                    meetsCondition |= ButtonHelper.doesPlayerHaveFSHere(
                            "sigma_argent_flagship_2", player, game.getTileByPosition(adjPos));
                }
            }
            case "active_player" -> meetsCondition = game.getActivePlayer() == player;
            case "opponent_not_neutral" -> meetsCondition = opponent != null && !opponent.isNeutral();
            case "rhodun_monument_combat" -> {
                boolean opponentHasUnitUpgrade = opponent != null
                        && opponent.getTechs().stream()
                                .map(Mapper::getTech)
                                .filter(Objects::nonNull)
                                .anyMatch(TechnologyModel::isUnitUpgrade);

                meetsCondition = opponentHasUnitUpgrade
                        && MonumentsService.isMonumentOnBoard(game, player, "rhodun_monument")
                        && MonumentsService.isInOrAdjacentToMonumentSystem(game, player, "rhodun_monument", tile);
            }
            case "rhodun_monumentback_combat" -> {
                boolean opponentHasUnitsInFracture = opponent != null
                        && game.getTileMap().values().stream()
                                .anyMatch(fractureTile ->
                                        fractureTile.isFracture() && fractureTile.containsPlayersUnits(opponent));

                meetsCondition = opponentHasUnitsInFracture
                        && MonumentsService.isMonumentOnBoard(game, player, "rhodun_monumentback")
                        && MonumentsService.isInOrAdjacentToMonumentSystem(game, player, "rhodun_monumentback", tile);
            }
            default -> meetsCondition = true;
        }
        return meetsCondition;
    }

    private static UnitHolder getCorrectUnitHolder(Map<UnitModel, Integer> units, Tile t, Player p) {
        record UhScore(UnitHolder uh, int score) {}
        return t.getUnitHolders().values().stream()
                .map(uh -> {
                    int score = 0;
                    for (Entry<UnitModel, Integer> e : units.entrySet()) {
                        UnitKey uk = Units.getUnitKey(e.getKey().getUnitType(), p.getColorID());
                        if (uh.getUnitCount(uk) == e.getValue()) score++;
                    }
                    return new UhScore(uh, score);
                })
                .max(Comparator.comparingInt(UhScore::score))
                .map(UhScore::uh)
                .orElse(t.getSpaceUnitHolder());
    }

    private static Integer getVariableModValue(
            CombatModifierModel mod,
            Player player,
            Player opponent,
            Game game,
            UnitModel origUnit,
            Tile activeSystem,
            CombatRollType rollType,
            UnitHolder unitHolder) {
        double value = mod.getValue().doubleValue();
        double multiplier = 1.0;
        long scalingCount = 0;
        if (mod.getValueScalingMultiplier() != null) {
            multiplier = mod.getValueScalingMultiplier();
        }
        if (StringUtils.isNotBlank(mod.getValueScalingType())) {
            switch (mod.getValueScalingType()) {
                case Constants.FRAGMENT -> {
                    if (player.isHasFoundCulFrag()) {
                        scalingCount += 1;
                    }
                    if (player.isHasFoundHazFrag()) {
                        scalingCount += 1;
                    }
                    if (player.isHasFoundIndFrag()) {
                        scalingCount += 1;
                    }
                    if (player.isHasFoundUnkFrag()) {
                        scalingCount += 1;
                    }
                }
                case "code" ->
                    scalingCount = player.getAbilities().stream()
                            .filter(CODE_CARD_ABILITIES::contains)
                            .count();
                case "bloom_dormant_strains" ->
                    scalingCount = player.getAbilities().stream()
                            .filter(ability -> ability.endsWith("_dormant"))
                            .filter(ability -> ability.startsWith("neurotropic")
                                    || ability.startsWith("rhizomatic")
                                    || ability.startsWith("carnivorous"))
                            .count();
                case "bloom_active_strains" ->
                    scalingCount = player.getAbilities().stream()
                            .filter(ability -> ability.endsWith("_active"))
                            .filter(ability -> ability.startsWith("neurotropic")
                                    || ability.startsWith("rhizomatic")
                                    || ability.startsWith("carnivorous"))
                            .count();
                case Constants.LAW -> scalingCount = game.getLaws().size();
                case Constants.MOD_OPPONENT_PO_EXCLUSIVE_SCORED -> {
                    if (opponent != null) {
                        var customPublicVPList = game.getCustomPublicVP();
                        List<List<String>> scoredPOUserLists = new ArrayList<>();
                        for (Entry<String, List<String>> entry :
                                game.getScoredPublicObjectives().entrySet()) {
                            // Ensure its actually a revealed PO not imperial or a relic
                            if (!customPublicVPList.containsKey(entry.getKey())) {
                                scoredPOUserLists.add(entry.getValue());
                            }
                        }
                        scalingCount = scoredPOUserLists.stream()
                                .filter(scoredPlayerList -> scoredPlayerList.contains(opponent.getUserID())
                                        && !scoredPlayerList.contains(player.getUserID()))
                                .count();
                    }
                }
                case Constants.UNIT_TECH ->
                    scalingCount = player.getTechs().stream()
                            .map(Mapper::getTech)
                            .filter(TechnologyModel::isUnitUpgrade)
                            .count();
                case Constants.MOD_DESTROYERS ->
                    scalingCount = ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "destroyer", false);
                case Constants.MOD_OPPONENT_NON_FIGHTER_SHIP ->
                    scalingCount += ButtonHelper.checkNumberNonFighterShips(opponent, activeSystem, true);
                case Constants.MOD_OPPONENT_SHIP ->
                    scalingCount += ButtonHelper.checkNumberShips(opponent, activeSystem);
                case "combat_round" -> {
                    int round;
                    String combatName = "combatRoundTracker" + player.getFaction() + activeSystem.getPosition()
                            + unitHolder.getName();
                    if (game.getStoredValue(combatName).isEmpty()) {
                        round = 0;
                    } else {
                        round = Integer.parseInt(game.getStoredValue(combatName));
                    }
                    scalingCount += round;
                }
                case "scored_secrets" -> scalingCount = player.getSoScored();
                case "adjacent_mech" -> {
                    for (String pos :
                            FoWHelper.getAdjacentTiles(game, activeSystem.getPosition(), player, false, true)) {
                        Tile tile = game.getTileByPosition(pos);
                        for (UnitHolder uH : tile.getUnitHolders().values()) {
                            for (Player p2 : game.getRealPlayers()) {
                                scalingCount += uH.getUnitCount(UnitType.Mech, p2);
                            }
                        }
                    }
                }
                case "adjacent_asteroid" -> {
                    for (String pos :
                            FoWHelper.getAdjacentTiles(game, activeSystem.getPosition(), player, false, true)) {
                        Tile tile = game.getTileByPosition(pos);
                        if (tile.isAsteroidField()) {
                            scalingCount += 1;
                        }
                    }
                }
                case "adjacent_anomaly" -> {
                    for (String pos : Adjacency.of(game, player).withSelf().from(activeSystem.getPosition())) {
                        Tile tile = game.getTileByPosition(pos);
                        if (tile.isAnomaly(game, player)) {
                            scalingCount += 1;
                        }
                    }
                }
                case "mechs_in_space_area" -> {
                    if (!"space".equalsIgnoreCase(unitHolder.getName()) || !player.hasUnit("bluetf_mech")) {
                        scalingCount = 0;
                    } else {
                        scalingCount = activeSystem.getSpaceUnitHolder().getUnitCount(UnitType.Mech, player);
                    }
                }
                case "carried_gf_in_space_area" -> { // Doesn't actually track carried units, assumes flagship cap
                    // is filled first
                    UnitModel uM = Mapper.getUnit("xytheris_flagship");
                    int numberOfCarryableUnitsInSystem = (activeSystem
                            .getSpaceUnitHolder()
                            .countPlayersUnitsWithModelCondition(player, UnitModel::getIsGroundForce));
                    if (!"space".equalsIgnoreCase(unitHolder.getName())
                            || !player.ownsUnit("xytheris_flagship")
                            || game.getActivePlayer() != player) {
                        scalingCount = 0;
                    } else if (numberOfCarryableUnitsInSystem >= uM.getCapacityValue()) {
                        scalingCount = uM.getCapacityValue()
                                + (XytherisLeadersHandler.getMyrixAgentBonus(
                                        game,
                                        player,
                                        activeSystem,
                                        unitHolder,
                                        Units.getUnitKey(uM.getUnitType(), player.getColor())));
                    } else {
                        scalingCount = numberOfCarryableUnitsInSystem;
                    }
                }
                case "carriers_in_system" ->
                    scalingCount = activeSystem.getSpaceUnitHolder().getUnitCount(UnitType.Carrier, player);
                case "arvaxi_engine" -> {
                    if (ArvaxiBreakthroughHandler.isAttachedToUnit(game, player, origUnit)) {
                        scalingCount = ArvaxiBreakthroughHandler.isBoon(game) ? 1 : -1;
                    }
                }
                case "mechs_on_planet" -> {
                    if (!(unitHolder instanceof Planet)) {
                        scalingCount = 0;
                    } else {
                        scalingCount = unitHolder.getUnitCount(UnitType.Mech, player.getColor());
                    }
                }
                case "space_docks_in_tile" -> {
                    for (UnitHolder holder : activeSystem.getPlanetUnitHolders())
                        for (Player p : game.getRealPlayers())
                            scalingCount += holder.getUnitCount(UnitType.Spacedock, p.getColor());
                }
                case "mechs_on_planet_minus_one" -> {
                    if (unitHolder instanceof Planet) {
                        scalingCount = Math.max(0, unitHolder.getUnitCount(UnitType.Mech, player.getColor()) - 1);
                    }
                }
                case "damaged_units_max_2" -> {
                    UnitKey key = Units.getUnitKey(origUnit.getUnitType(), player.getColor());
                    UnitHolder space = activeSystem.getUnitHolders().get("space");
                    if (origUnit.getIsGroundForce()
                            && !activeSystem.getPlanetUnitHolders().isEmpty()) {
                        for (UnitHolder planet : activeSystem.getPlanetUnitHolders()) {
                            if (planet.getUnitCount(key) > 0) {
                                space = planet;
                            }
                        }
                    }
                    int count = space.getDamagedUnitCount(key);
                    scalingCount += count;
                }
                case "damaged_units" -> {
                    UnitKey key = Units.getUnitKey(origUnit.getUnitType(), player.getColor());
                    UnitHolder space = activeSystem.getUnitHolders().get("space");
                    if (origUnit.getIsGroundForce()
                            && !activeSystem.getPlanetUnitHolders().isEmpty()) {
                        for (UnitHolder planet : activeSystem.getPlanetUnitHolders()) {
                            if (planet.getUnitCount(key) > 0) {
                                space = planet;
                            }
                        }
                    }
                    int count = space.getDamagedUnitCount(key);
                    scalingCount += count;
                }
                case "hallowed_units" -> {
                    scalingCount = unitHolder == null ? 0 : unitHolder.getTotalHallowedCount();
                }
                case "opponent_sftt" -> scalingCount = getOpponentSfttCount(opponent);
                case "nonhome_system_with_planet" -> scalingCount = getSystemsWithControlledPlanets(game, player);
                case "number_of_planets_in_system" ->
                    scalingCount = activeSystem.getPlanetUnitHolders().size();
                case "root_tokens_in_system" ->
                    scalingCount = activeSystem.getPlanetUnitHolders().stream()
                            .flatMap(planet -> planet.getTokenList().stream())
                            .filter(token -> token.startsWith("attachment_root_"))
                            .count();
                case "hazardous_root_tokens_controlled" ->
                    scalingCount = VaettirRootCardHandler.getControlledRootTokenCount(game, player, "hazardous");
                case "blot_other_players_tokens" ->
                    scalingCount = player.getDebtTokenCount(opponent.getColor(), "Blot");
                case "galvanized_unit_count" ->
                    scalingCount =
                            getGalvanizedScalingCount(game, unitHolder, origUnit, player, activeSystem, rollType);
                case "unique_ships" -> scalingCount = getUniqueNonFighterShipCount(activeSystem, player);
                case "opponent_warfare_tech" ->
                    scalingCount = opponent == null
                            ? 0
                            : opponent.getTechs().stream()
                                    .map(Mapper::getTech)
                                    .filter(tech -> tech != null && tech.isType("warfare"))
                                    .count();
                case Constants.MOD_OPPONENT_UNIT_TECH -> {
                    if (opponent != null) {
                        scalingCount = opponent.getTechs().stream()
                                .map(Mapper::getTech)
                                .filter(TechnologyModel::isUnitUpgrade)
                                .count();
                        if ("neutral".equalsIgnoreCase(opponent.getFaction())) {
                            scalingCount = 0;
                        }
                    }
                }
                case Constants.MOD_OPPONENT_FACTION_TECH -> {
                    if (opponent != null) {
                        scalingCount = opponent.getTechs().stream()
                                .map(Mapper::getTech)
                                .filter(tech ->
                                        StringUtils.isNotBlank(tech.getFaction().orElse("")))
                                .count();
                    }
                }
                default -> {}
            }
            value *= multiplier * scalingCount;
        }
        value = Math.floor(value); // to make sure eg +1 per 2 destroyer doesn't return 2.5 etc
        return (int) value;
    }

    private static int getUniqueNonFighterShipCount(Tile activeSystem, Player player) {
        UnitHolder space = activeSystem.getSpaceUnitHolder();
        int numberUniq = 0;
        for (UnitKey key : space.getUnitsByState().keySet()) {
            if (!player.unitBelongsToPlayer(key)) continue;

            UnitModel model = player.getUnitFromUnitKey(key);
            if (model != null && model.getIsShip() && space.getUnitCount(key) > 0) {
                numberUniq++;
            }
        }
        return numberUniq;
    }

    private static int getOpponentSfttCount(Player player) {
        return (int) player.getPromissoryNotesInPlayArea().stream()
                .map(Mapper::getPromissoryNote)
                .filter(pn -> "Support for the Throne".equals(pn.getName()))
                .count();
    }

    private static int getSystemsWithControlledPlanets(Game game, Player player) {

        int count = 0;

        for (Tile tile : game.getTileMap().values()) {
            if (tile.isHomeSystem(game)) {
                continue;
            }
            boolean found = false;
            for (UnitHolder uH : tile.getPlanetUnitHolders()) {
                if (!found && player.getPlanetsAllianceMode().contains(uH.getName())) {
                    count++;
                    found = true;
                }
            }
        }
        return count;
    }

    private static int getGalvanizedScalingCount(
            Game game,
            UnitHolder unitHolder,
            UnitModel origUnit,
            Player player,
            Tile activeSystem,
            CombatRollType rollType) {
        if (rollType != CombatRollType.SpaceCannonOffence || !origUnit.getDeepSpaceCannon()) {
            return getGalvanizedUnitCount(game, unitHolder, origUnit, player, rollType == CombatRollType.bombardment);
        }
        Set<UnitHolder> holders = Collections.newSetFromMap(new IdentityHashMap<>());
        holders.add(unitHolder);
        for (String adjacentPosition : Adjacency.of(game, player).withSelf().into(activeSystem.getPosition())) {
            holders.addAll(
                    game.getTileByPosition(adjacentPosition).getUnitHolders().values());
        }
        return holders.stream()
                .mapToInt(holder -> getGalvanizedUnitCount(game, holder, origUnit, player))
                .sum();
    }

    private static int getGalvanizedUnitCount(Game game, UnitHolder uH, UnitModel origUnit, Player player) {
        return getGalvanizedUnitCount(game, uH, origUnit, player, false);
    }

    private static int getGalvanizedUnitCount(
            Game game, UnitHolder uH, UnitModel origUnit, Player player, boolean isBombardment) {
        UnitKey uk = Units.getUnitKey(origUnit.getUnitType(), player.getColorID());

        if (isBombardment) {
            String bombardmentTarget = game.getStoredValue("bombardmentTarget" + player.getFaction());
            List<BombardmentAssignment> bombardmentAssignments = JsonMapperManager.basic()
                    .readValue(
                            game.getStoredValue("assignedBombardment" + player.getFaction()), new TypeReference<>() {});
            return bombardmentAssignments.stream()
                    .filter(a -> a.planet().equals(bombardmentTarget)
                            && a.galvanized()
                            && a.sourceId().equals(uk.asyncID()))
                    .mapToInt(a -> 1)
                    .sum();
        }

        return uH.getGalvanizedUnitCount(uk);
    }
}
