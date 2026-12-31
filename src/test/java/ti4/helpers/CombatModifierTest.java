package ti4.helpers;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.collections4.SetUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.model.FactionModel;
import ti4.model.MapPositionMapper;
import ti4.model.Mapper;
import ti4.model.NamedCombatModifierModel;
import ti4.model.TileModel;
import ti4.model.UnitModel;
import ti4.service.combat.CombatRollService;
import ti4.service.combat.CombatRollType;
import ti4.service.player.PlayerColorService;
import ti4.testUtils.BaseTi4Test;

class CombatModifierTest extends BaseTi4Test {

    private static Game testGame;
    private static Player neutral;
    private static Player winnu;
    private static Player bastion;
    private static Player letnev;

    @BeforeAll
    static void setupTestGame() {
        if (testGame != null) return;
        testGame = new Game();
        testGame.newGameSetup();
        testGame.setName("Test Combat Modifiers");
        testGame.setCcNPlasticLimit(false);

        neutral = testGame.setupNeutralPlayer("gray");
        neutral.addPromissoryNoteToPlayArea("red_sftt"); // used for testing winnu

        winnu = setupPlayer("winnu");
        bastion = setupPlayer("bastion");
        letnev = setupPlayer("letnev");
    }

    @Test
    void classifiedWeaponsRoutesByEdition() {
        Assertions.assertEquals(
                "classified_weapons_ds",
                Mapper.getActionCard("classified_weapons").getAutomationID());
        for (int copy = 1; copy <= 4; copy++) {
            String alias = "classified_weapons" + copy;
            Assertions.assertEquals(
                    "classified_weapons", Mapper.getActionCard(alias).getAutomationID());
            Assertions.assertNull(CombatTempModHelper.getPossibleTempModifier(Constants.AC, alias, 0));
        }
    }

    @Test
    void classifiedWeaponsDsAppliesOnceToAnyUnitAbility() {
        Tile tile = new Tile("112", getNextPosition());
        var model = tile.getTileModel();
        var holder = tile.getSpaceUnitHolder();
        for (var roll : List.of(
                CombatRollType.AFB,
                CombatRollType.bombardment,
                CombatRollType.SpaceCannonOffence,
                CombatRollType.SpaceCannonDefence)) {
            var mod = CombatTempModHelper.getPossibleTempModifier(
                    Constants.AC, "classified_weapons", bastion.getNumberOfTurns());
            Assertions.assertNotNull(mod);
            bastion.addNewTempCombatMod(mod);
            CombatTempModHelper.initializeNewTempMods(bastion, model, holder);
            Assertions.assertTrue(CombatTempModHelper.buildCurrentRoundTempNamedModifiers(
                            bastion, model, holder, false, CombatRollType.combatround)
                    .isEmpty());
            Assertions.assertTrue(
                    CombatTempModHelper.buildCurrentRoundTempNamedModifiers(bastion, model, holder, true, roll)
                            .isEmpty());
            var mods = CombatTempModHelper.buildCurrentRoundTempNamedModifiers(bastion, model, holder, false, roll);
            Assertions.assertEquals(1, mods.size());
            Assertions.assertEquals(4, mods.getFirst().getModifier().getValue());
            Assertions.assertTrue(
                    CombatTempModHelper.buildCurrentRoundTempNamedModifiers(bastion, model, holder, false, roll)
                            .isEmpty());
        }
    }

    @Test
    void testWinnuCombatMods() {
        Tile mecatol = new Tile("112", getNextPosition());
        testGame.setTile(mecatol);
        mecatol.addUnit("space", Units.getUnitKey(UnitType.Flagship, winnu.getColorID()), 1);
        mecatol.addUnit("space", Units.getUnitKey(UnitType.Carrier, neutral.getColorID()), 1);

        Set<String> combatModifiers = getCombatMods(winnu, neutral, mecatol, "space", CombatRollType.combatround);
        Set<String> expectedModifiers = Set.of(
                "plus_2_mr_legendary_home_conditional",
                "roll_1_for_every_enemy_non_fighter",
                "plus1_per_opponent_sftt");

        assertListsEqual("WinnuMods", combatModifiers, expectedModifiers);
    }

    @Test
    void testBastionCombatMods() {
        Tile t = new Tile("92", getNextPosition());
        testGame.setTile(t);
        t.addUnit("space", Units.getUnitKey(UnitType.Flagship, bastion.getColorID()), 1);
        t.addUnit("space", Units.getUnitKey(UnitType.Carrier, neutral.getColorID()), 1);
        t.addGalvanize("space", Units.getUnitKey(UnitType.Flagship, bastion.getColorID()), 1);
        testGame.setActivePlayerID(neutral.getUserID());

        Set<String> combatModifiers = getCombatMods(bastion, neutral, t, "space", CombatRollType.combatround);
        Set<String> expectedModifiers =
                Set.of("plus1_roll_in_nebula", "plus1_for_each_system_with_planets", "roll_1_for_galvanize_combat");

        assertListsEqual("BastionMods", combatModifiers, expectedModifiers);
    }

    @Test
    @Disabled("Doesn't work")
    void testLetnevCombatMods() {
        Tile arcprime = new Tile("10", getNextPosition());
        testGame.setTile(arcprime);
        arcprime.addUnit("space", Units.getUnitKey(UnitType.Flagship, letnev.getColorID()), 1);
        arcprime.addUnit("space", Units.getUnitKey(UnitType.Destroyer, letnev.getColorID()), 1);

        arcprime.addUnit("space", Units.getUnitKey(UnitType.Destroyer, neutral.getColorID()), 1);

        Set<String> combatModifiers = getCombatMods(letnev, neutral, arcprime, "space", CombatRollType.combatround);
        Set<String> expectedModifiers = Set.of("plusX_letnev_breakthrough");

        assertListsEqual("LetnevMods", combatModifiers, expectedModifiers);
    }

    // Classified Weapons stores "<faction>;<unit asyncId>" when its unit is chosen. The modifier used to be
    // related to "action_cards", a type getModifiers never collects, so the chosen unit silently lost its dice.
    @Test
    void classifiedWeaponsGivesTheChosenUnitTwoExtraDice() {
        Tile tile = new Tile("37", getNextPosition());
        testGame.setTile(tile);
        tile.addUnit("space", Units.getUnitKey(UnitType.Destroyer, bastion.getColorID()), 1);
        tile.addUnit("space", Units.getUnitKey(UnitType.Cruiser, bastion.getColorID()), 1);
        tile.addUnit("space", Units.getUnitKey(UnitType.Carrier, neutral.getColorID()), 1);
        testGame.setStoredValue("classifiedWeapons", bastion.getFaction() + ";dd");

        try {
            var units = CombatRollService.getUnitsInCombat(
                    tile, tile.getUnitHolders().get("space"), bastion, null, CombatRollType.combatround, testGame);
            List<NamedCombatModifierModel> extraRolls = getExtraRolls(bastion, neutral, tile, units);
            Assertions.assertTrue(
                    extraRolls.stream()
                            .anyMatch(mod -> "classified_weapons_mod"
                                    .equals(mod.getModifier().getAlias())),
                    "Classified Weapons modifier was not collected");

            List<NamedCombatModifierModel> classifiedOnly = extraRolls.stream()
                    .filter(mod ->
                            "classified_weapons_mod".equals(mod.getModifier().getAlias()))
                    .toList();
            List<UnitModel> unitList = new ArrayList<>(units.keySet());
            for (UnitModel unit : unitList) {
                int extraDice = CombatModHelper.getCombinedModifierForUnit(
                        unit,
                        units.get(unit),
                        classifiedOnly,
                        bastion,
                        neutral,
                        testGame,
                        unitList,
                        CombatRollType.combatround,
                        tile,
                        tile.getUnitHolders().get("space"));
                int expected = "dd".equals(unit.getAsyncId()) ? 2 : 0;
                Assertions.assertEquals(expected, extraDice, "Extra dice for " + unit.getAsyncId());
            }
        } finally {
            testGame.removeStoredValue("classifiedWeapons");
        }
    }

    // Only the player who played the card gets the dice, even if the opponent has the same unit type.
    @Test
    void classifiedWeaponsIgnoresAnotherPlayersChoice() {
        Tile tile = new Tile("38", getNextPosition());
        testGame.setTile(tile);
        tile.addUnit("space", Units.getUnitKey(UnitType.Destroyer, bastion.getColorID()), 1);
        tile.addUnit("space", Units.getUnitKey(UnitType.Destroyer, neutral.getColorID()), 1);
        testGame.setStoredValue("classifiedWeapons", neutral.getFaction() + ";dd");

        try {
            var units = CombatRollService.getUnitsInCombat(
                    tile, tile.getUnitHolders().get("space"), bastion, null, CombatRollType.combatround, testGame);
            Assertions.assertTrue(getExtraRolls(bastion, neutral, tile, units).stream()
                    .noneMatch(mod ->
                            "classified_weapons_mod".equals(mod.getModifier().getAlias())));
        } finally {
            testGame.removeStoredValue("classifiedWeapons");
        }
    }

    private static List<NamedCombatModifierModel> getExtraRolls(
            Player player, Player opponent, Tile tile, Map<UnitModel, Integer> units) {
        var opponentUnits = CombatRollService.getUnitsInCombat(
                tile, tile.getUnitHolders().get("space"), opponent, null, CombatRollType.combatround, testGame);
        return CombatModHelper.getModifiers(
                player,
                opponent,
                units,
                opponentUnits,
                tile.getTileModel(),
                testGame,
                CombatRollType.combatround,
                Constants.COMBAT_EXTRA_ROLLS);
    }

    private static Set<String> getCombatMods(Player p1, Player p2, Tile tile, String uh, CombatRollType type) {
        TileModel model = tile.getTileModel();
        var unitsMap =
                CombatRollService.getUnitsInCombat(tile, tile.getUnitHolders().get(uh), p1, null, type, testGame);
        var oppUnits =
                CombatRollService.getUnitsInCombat(tile, tile.getUnitHolders().get(uh), p2, null, type, testGame);

        Set<String> modifiers = new HashSet<>();
        CombatModHelper.getModifiers(p1, p2, unitsMap, oppUnits, model, testGame, type, Constants.COMBAT_MODIFIERS)
                .forEach(mod -> modifiers.add(mod2str(mod)));
        CombatModHelper.getModifiers(p1, p2, unitsMap, oppUnits, model, testGame, type, Constants.COMBAT_EXTRA_ROLLS)
                .forEach(mod -> modifiers.add(mod2str(mod)));
        CombatModHelper.getModifiers(p1, p2, unitsMap, oppUnits, model, testGame, type, "bonus_hits")
                .forEach(mod -> modifiers.add(mod2str(mod)));
        return modifiers;
    }

    private static String mod2str(NamedCombatModifierModel mod) {
        return mod.getModifier().getAlias();
    }

    private static void assertListsEqual(String name, Set<String> actual, Set<String> expected) {
        if (!SetUtils.disjunction(actual, expected).isEmpty()) {
            System.out.println(actual);
            System.out.println(expected);
        }
        for (String a : actual)
            Assertions.assertTrue(expected.contains(a), "Unexpected combat modifier for method [" + name + "]: " + a);
        for (String e : expected)
            Assertions.assertTrue(actual.contains(e), "Missing combat modifier for method [" + name + "]: " + e);
    }

    private static Player setupPlayer(String faction) {
        FactionModel model = Mapper.getFaction(faction);
        var player = testGame.addPlayer(model.getAlias(), model.getFactionName());
        player.setFaction(testGame, faction);
        player.setFactionEmoji("<" + faction + ">");
        player.setColor(PlayerColorService.getPreferredColor(player));
        player.setUnitsOwned(new HashSet<>(model.getUnits()));
        player.addBreakthrough(model.getBreakthrough());
        player.setBreakthroughUnlocked(model.getBreakthrough(), true);
        player.setCommoditiesBase(model.getCommodities());
        player.setPlanets(model.getHomePlanets());
        player.setFactionTechs(model.getFactionTech());

        // unlock leaders
        for (Leader ll : player.getLeaders()) {
            ll.setLocked(false);
        }

        // techs: add all faction techs
        if (model.getStartingTech() != null) {
            player.setTechs(model.getStartingTech());
        }
        for (String tech : player.getFactionTechs()) {
            player.addTech(tech);
        }
        return player;
    }

    private static String getNextPosition() {
        for (String pos : MapPositionMapper.getTilePositions()) if (testGame.getTileByPosition(pos) == null) return pos;
        return null;
    }
}
