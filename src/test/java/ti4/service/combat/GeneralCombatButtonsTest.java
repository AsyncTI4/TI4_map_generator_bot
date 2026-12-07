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
        return Texts.getBean().render(msg, SupportedLanguage.EN, game);
    }

    private String button(String key) {
        return en(Msg.of("combat.buttons." + key + ".button"));
    }

    private String onPlanet(String key, String planet) {
        return en(Msg.of("combat.buttons." + key + ".button").with("planet", Arg.raw(planet)));
    }

    @Test
    void fixedLabelsMatch() {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("refreshPicture", "Refresh Picture");
        expected.put("assignHits", "Assign Hits");
        expected.put("assignHitsForDummy", "Assign Hits For Dummy");
        expected.put("checkActionCards", "Check Combat Action Cards");
        expected.put("repairDamage", "Repair Damage");
        expected.put("supercharge", "Use Supercharge");
        expected.put("warFunding", "Play War Funding");
        expected.put("empyreanFlagship", "Use Empyrean Flagship Ability");
        expected.put("exotrireme", "Use Exotrireme II Ability");
        expected.put("gravleash", "Assign Gravleash Maneuvers");
        expected.put("sardakkBreakthrough", "Resolve Sardakk Breakthrough (Upon Win)");
        expected.put("devotion", "Devotion");
        expected.put("munitionsReserves", "Use Munitions Reserves");
        expected.put("announceRetreat", "Announce A Retreat");
        expected.put("retreat", "Retreat");
        expected.put("readyForDice", "Declare Ready To Throw Dice");
        expected.put("foresight", "Foresight");
        expected.put("ralnelCommander", "Retreat With Ralnel Commander");
        expected.put("keleresHero", "Purge Keleres (Argent) Hero");
        expected.put("rebellionHero", "Purge Rebellion Hero");
        expected.put("bastionHero", "Purge Bastion Hero");
        expected.put("bombardment", "Roll BOMBARDMENT");
        expected.put("rollSpaceCombat", "Roll Space Combat");
        expected.put("rollSpaceCombatForDummy", "Roll Space Combat For Dummy");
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
            assertThat(onPlanet("solCommander", holder)).isEqualTo("Use Sol Commander on " + holder);
            assertThat(onPlanet("ralnelMech", holder)).isEqualTo("Use Ralnel Mech Ability on " + holder);
            assertThat(onPlanet("indoctrinate", holder)).isEqualTo("Indoctrinate on " + holder);
            assertThat(onPlanet("magenDefenseGrid", holder)).isEqualTo("Use Magen Defense Grid on " + holder);
            assertThat(onPlanet("stealthCorps", holder)).isEqualTo("Use Stealth Corps on " + holder);
            assertThat(onPlanet("dunlainReaper", holder)).isEqualTo("Deploy Dunlain Reaper on " + holder);
            assertThat(onPlanet("assimilate", holder)).isEqualTo("Assimilate Structures on " + holder);
            assertThat(onPlanet("rollGroundCombat", holder)).isEqualTo("Roll Ground Combat For " + holder);
            assertThat(onPlanet("rollGroundCombatForDummy", holder))
                    .isEqualTo("Roll Ground Combat For " + holder + " For Dummy");
            assertThat(onPlanet("spaceCannonDefence", holder)).isEqualTo("Roll SPACE CANNON Defence for " + holder);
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
