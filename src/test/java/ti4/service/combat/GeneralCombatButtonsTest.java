package ti4.service.combat;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Byte-identity oracles for the general combat buttons (StartCombatService.getGeneralCombatButtons) moved to
 * combat.buttons.* keys. Each expected value is the English label the code built before the move.
 */
class GeneralCombatButtonsTest extends BaseTi4Test {

    private static final String PLANET = "Jord";

    private Game game;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("combat-buttons");
    }

    private String en(Msg msg) {
        return Texts.getBean().build(msg, SupportedLanguage.EN);
    }

    private String button(String key) {
        return en(Msg.of(key));
    }

    private String onPlanet(String key, String planet) {
        return en(Msg.of(key).with("planet", Arg.raw(planet)));
    }

    @Test
    void fixedLabelsMatch() {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("combat.buttons.refreshPicture.button", "Refresh Picture");
        expected.put("common.assignHits.button", "Assign Hits");
        expected.put("combat.buttons.assignHitsForDummy.button", "Assign Hits For Dummy");
        expected.put("combat.buttons.checkActionCards.button", "Check Combat Action Cards");
        expected.put("combat.buttons.repairDamage.button", "Repair Damage");
        expected.put("combat.buttons.supercharge.button", "Use Supercharge");
        expected.put("combat.buttons.warFunding.button", "Play War Funding");
        expected.put("combat.buttons.empyreanFlagship.button", "Use Empyrean Flagship Ability");
        expected.put("combat.buttons.exotrireme.button", "Use Exotrireme II Ability");
        expected.put("combat.buttons.gravleash.button", "Assign Gravleash Maneuvers");
        expected.put("combat.buttons.sardakkBreakthrough.button", "Resolve Sardakk Breakthrough (Upon Win)");
        expected.put("combat.buttons.devotion.button", "Devotion");
        expected.put("combat.buttons.munitionsReserves.button", "Use Munitions Reserves");
        expected.put("combat.buttons.announceRetreat.button", "Announce A Retreat");
        expected.put("combat.buttons.retreat.button", "Retreat");
        expected.put("combat.buttons.readyForDice.button", "Declare Ready To Throw Dice");
        expected.put("combat.buttons.foresight.button", "Foresight");
        expected.put("combat.buttons.ralnelCommander.button", "Retreat With Ralnel Commander");
        expected.put("combat.buttons.keleresHero.button", "Purge Keleres (Argent) Hero");
        expected.put("combat.buttons.rebellionHero.button", "Purge Rebellion Hero");
        expected.put("combat.buttons.bastionHero.button", "Purge Bastion Hero");
        expected.put("combat.buttons.bombardment.button", "Roll Bombardment");
        expected.put("combat.buttons.rollSpaceCombat.button", "Roll Space Combat");
        expected.put("combat.buttons.rollSpaceCombatForDummy.button", "Roll Space Combat For Dummy");
        expected.forEach((key, label) -> assertThat(button(key)).as(key).isEqualTo(label));
    }

    @Test
    void agentLabelsMatch() {
        for (String agent : new String[] {
            "Sol Agent",
            "Bastion Agent",
            "Valiant Genome",
            "Human Genome",
            "Aristocratic Genome",
            "Obsidian Agent",
            "Letnev Agent"
        }) {
            for (boolean yssaril : new boolean[] {true, false}) {
                String old = "Use " + (yssaril ? "Clever Clever " : "") + agent;
                Msg msg = Msg.of("combat.buttons.useAgent.button")
                        .with("cleverClever", yssaril ? "yes" : "no")
                        .with("agent", Arg.raw(agent));
                assertThat(en(msg)).isEqualTo(old);
            }
        }
    }

    @Test
    void planetLabelsMatch() {
        for (String holder : new String[] {PLANET, "Space"}) {
            assertThat(onPlanet("combat.buttons.solCommander.button", holder))
                    .isEqualTo("Use Sol Commander on " + holder);
            assertThat(onPlanet("combat.buttons.ralnelMech.button", holder))
                    .isEqualTo("Use Ralnel Mech Ability on " + holder);
            assertThat(onPlanet("combat.buttons.indoctrinate.button", holder)).isEqualTo("Indoctrinate on " + holder);
            assertThat(onPlanet("combat.buttons.magenDefenseGrid.button", holder))
                    .isEqualTo("Use Magen Defense Grid on " + holder);
            assertThat(onPlanet("combat.buttons.stealthCorps.button", holder))
                    .isEqualTo("Use Stealth Corps on " + holder);
            assertThat(onPlanet("combat.buttons.dunlainReaper.button", holder))
                    .isEqualTo("Deploy Dunlain Reaper on " + holder);
            assertThat(onPlanet("combat.buttons.assimilate.button", holder))
                    .isEqualTo("Assimilate Structures on " + holder);
            assertThat(onPlanet("combat.buttons.rollGroundCombat.button", holder))
                    .isEqualTo("Roll Ground Combat For " + holder);
            assertThat(onPlanet("combat.buttons.rollGroundCombatForDummy.button", holder))
                    .isEqualTo("Roll Ground Combat For " + holder + " For Dummy");
            assertThat(onPlanet("combat.buttons.spaceCannonDefence.button", holder))
                    .isEqualTo("Roll SPACE CANNON Defence for " + holder);
            for (boolean neutral : new boolean[] {true, false}) {
                String suffix = neutral ? " For Neutral" : " For Dummy";
                assertThat(en(Msg.of("combat.buttons.spaceCannonDefenceForDummy.button")
                                .with("planet", Arg.raw(holder))
                                .with("neutral", neutral ? "yes" : "no")))
                        .isEqualTo("Roll SPACE CANNON Defence for " + holder + suffix);
            }
        }
    }
}
