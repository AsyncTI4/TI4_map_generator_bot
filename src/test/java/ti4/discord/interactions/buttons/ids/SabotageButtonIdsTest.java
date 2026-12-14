package ti4.discord.interactions.buttons.ids;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.testUtils.BaseTi4Test;

class SabotageButtonIdsTest extends BaseTi4Test {

    @Test
    void carriesTheCardIdNotItsTitle() {
        String id = SabotageButtonIds.format("ac", "mining_initiative", "sol");

        assertThat(id).isEqualTo("sabotage_ac~mining_initiative~sol");
        SabotageButtonIds.Parsed parsed = SabotageButtonIds.parse(id);
        assertThat(parsed.method()).isEqualTo("ac");
        assertThat(parsed.actionCardId()).isEqualTo("mining_initiative");
        assertThat(parsed.targetFaction()).isEqualTo("sol");
        assertThat(parsed.cardName()).isEqualTo("Mining Initiative");
    }

    // The old form split on "_", so a faction id with an underscore lost its tail. The new form keeps it whole.
    @Test
    void keepsUnderscoresInTheCardIdAndTheFaction() {
        SabotageButtonIds.Parsed parsed =
                SabotageButtonIds.parse(SabotageButtonIds.format("netrunners", "imp_rider", "pi_arborec"));

        assertThat(parsed.method()).isEqualTo("netrunners");
        assertThat(parsed.actionCardId()).isEqualTo("imp_rider");
        assertThat(parsed.targetFaction()).isEqualTo("pi_arborec");
    }

    @Test
    void legacyIdsStillCarryTheTitle() {
        SabotageButtonIds.Parsed parsed = SabotageButtonIds.parse("sabotage_empy_Mining Initiative_sol");

        assertThat(parsed.method()).isEqualTo("empy");
        assertThat(parsed.actionCardId()).isNull();
        assertThat(parsed.cardName()).isEqualTo("Mining Initiative");
        assertThat(parsed.targetFaction()).isEqualTo("sol");
    }

    @Test
    void legacyIdWithoutATargetHasNoTarget() {
        SabotageButtonIds.Parsed parsed = SabotageButtonIds.parse("sabotage_ac_Veto");

        assertThat(parsed.cardName()).isEqualTo("Veto");
        assertThat(parsed.targetFaction()).isNull();
    }

    @Test
    void staysWellUnderTheCustomIdLimit() {
        assertThat(SabotageButtonIds.format("netrunners", "x".repeat(32), "y".repeat(25)))
                .hasSizeLessThanOrEqualTo(100);
    }
}
