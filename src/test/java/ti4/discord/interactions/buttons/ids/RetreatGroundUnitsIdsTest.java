package ti4.discord.interactions.buttons.ids;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RetreatGroundUnitsIdsTest {

    @Test
    void formatsTheDamageFlagAfterThePlanet() {
        assertThat(RetreatGroundUnitsIds.format("201", "302", 2, "infantry", "mecatolrex", false))
                .isEqualTo("retreatGroundUnits_201_302_2_infantry_mecatolrex_u");
        assertThat(RetreatGroundUnitsIds.format("201", "302", 1, "mech", "lodor", true))
                .isEqualTo("retreatGroundUnits_201_302_1_mech_lodor_d");
    }

    @Test
    void theIdDecidesEvenWhenTheLabelSaysOtherwise() {
        String undamaged = RetreatGroundUnitsIds.format("201", "302", 1, "mech", "lodor", false);
        String damaged = RetreatGroundUnitsIds.format("201", "302", 1, "mech", "lodor", true);

        // A translated label must not change the outcome.
        assertThat(RetreatGroundUnitsIds.retreatsDamagedUnits(undamaged, "Retreat 1 Damaged Mech"))
                .isFalse();
        assertThat(RetreatGroundUnitsIds.retreatsDamagedUnits(damaged, "Отступить 1 мех"))
                .isTrue();
    }

    @Test
    void legacyIdsFallBackToTheLabel() {
        // Buttons already posted in live games have no flag segment.
        String legacy = "retreatGroundUnits_201_302_1_mech_lodor";

        assertThat(RetreatGroundUnitsIds.retreatsDamagedUnits(legacy, "Retreat 1 Mech on Lodor"))
                .isFalse();
        assertThat(RetreatGroundUnitsIds.retreatsDamagedUnits(legacy, "Retreat 1 damaged Mech"))
                .isTrue();
        assertThat(RetreatGroundUnitsIds.damagedFromId(legacy)).isEmpty();
    }
}
