package ti4.ai.jolnar;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.eval.CombatModifiers;
import ti4.ai.strategy.PrerequisiteSkips;
import ti4.ai.strategy.StrategyCardRules;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.model.Mapper;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.testUtils.BaseTi4Test;

// Jol-Nar's three faction abilities, as the AI's shared valuations see them.
class JolNarAbilitiesTest extends BaseTi4Test {

    private static final String GREEN_PLANET = "newalbion";

    private JolNarTestBoard board;

    @BeforeEach
    void setUp() {
        board = new JolNarTestBoard();
        board.test.place("27", AiTestGame.neighbourOf(AiTestGame.HOME));
        board.jolnar.addPlanet(GREEN_PLANET);
    }

    // Analytical: "When you research a technology that is not a unit upgrade technology, you may ignore 1
    // prerequisite." Hyper Metabolism needs two green technologies and Jol-Nar owns one (Neural Motivator), so the
    // missing prerequisite is waived and New Albion's green specialty is not exhausted for it.
    @Test
    void analyticalWaivesTheOneMissingPrerequisite() {
        PrerequisiteSkips.Plan plan = PrerequisiteSkips.of(board.test.game, board.jolnar, Mapper.getTech("hm"));

        assertThat(plan.planets()).isEmpty();
        assertThat(plan.valueLost()).isZero();
    }

    @Test
    void withoutAnalyticalTheSpecialtyPlanetPaysThePrerequisite() {
        board.jolnar.removeAbility(Analytical.ABILITY);

        PrerequisiteSkips.Plan plan = PrerequisiteSkips.of(board.test.game, board.jolnar, Mapper.getTech("hm"));

        assertThat(plan.planets()).containsExactly(GREEN_PLANET);
    }

    @Test
    void analyticalNeverWaivesAUnitUpgradePrerequisite() {
        assertThat(Analytical.waivesOne(board.jolnar, Mapper.getTech("cr2"))).isFalse();
        assertThat(Analytical.waivesOne(board.jolnar, Mapper.getTech("hm"))).isTrue();
    }

    @Test
    void analyticalWaivesOnlyOneOfSeveralMissingPrerequisites() {
        Map<TechnologyType, Integer> missing =
                Analytical.afterWaiver(board.jolnar, Mapper.getTech("hm"), Map.of(TechnologyType.BIOTIC, 2));

        assertThat(missing).containsExactlyEntriesOf(Map.of(TechnologyType.BIOTIC, 1));
    }

    // Brilliant: "When you spend a command token to resolve the secondary ability of the Technology strategy card, you
    // may resolve the primary ability instead." The primary researches one technology for free, so following costs
    // only the token.
    @Test
    void brilliantMakesFollowingTechnologyFree() {
        assertThat(StrategyCardRules.followTechCost(board.jolnar)).isZero();
        assertThat(StrategyCardRules.followTechCost(board.test.sol)).isEqualTo(4);
    }

    // Fragile: "Apply -1 to the result of each of your unit's combat rolls." The combat odds read the bot's own combat
    // modifiers, which already carry Fragile.
    @Test
    void fragileLowersEveryCombatRoll() {
        Tile tile = board.test.place("26", "000");
        Map<UnitType, Integer> modifiers = CombatModifiers.hitModifiers(
                board.test.game,
                tile,
                tile.getSpaceUnitHolder(),
                new CombatModifiers.Side(board.jolnar, Map.of(UnitType.Cruiser, 2)),
                new CombatModifiers.Side(board.test.sol, Map.of(UnitType.Cruiser, 2)));

        assertThat(modifiers).containsEntry(UnitType.Cruiser, -1);
    }
}
