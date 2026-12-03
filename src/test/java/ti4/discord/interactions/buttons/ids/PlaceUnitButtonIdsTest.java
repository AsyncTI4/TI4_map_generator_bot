package ti4.discord.interactions.buttons.ids;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PlaceUnitButtonIdsTest {

    @Test
    void recognisesTheResetBuildButton() {
        assertThat(PlaceUnitButtonIds.isResetBuild("FFCC_sol_resetProducedThings"))
                .isTrue();
        assertThat(PlaceUnitButtonIds.isResetBuild("FFCC_sol_place_flagship_201"))
                .isFalse();
        assertThat(PlaceUnitButtonIds.isResetBuild(null)).isFalse();
    }

    @Test
    void recognisesFlagshipProduction() {
        assertThat(PlaceUnitButtonIds.isFlagship("FFCC_sol_place_flagship_201", "place"))
                .isTrue();
        assertThat(PlaceUnitButtonIds.isFlagship("FFCC_sol_place_lady_201", "place"))
                .isFalse();
    }

    @Test
    void recognisesTwoUnitProduction() {
        assertThat(PlaceUnitButtonIds.isTwoUnitProduction("FFCC_sol_place_2ff_201", "place"))
                .isTrue();
        assertThat(PlaceUnitButtonIds.isTwoUnitProduction("FFCC_sol_place_2gf_jord", "place"))
                .isTrue();
        assertThat(PlaceUnitButtonIds.isTwoUnitProduction("FFCC_sol_place_2gf_space201", "place"))
                .isTrue();
        assertThat(PlaceUnitButtonIds.isTwoUnitProduction("FFCC_sol_place_fighter_201", "place"))
                .isFalse();
        assertThat(PlaceUnitButtonIds.isTwoUnitProduction("FFCC_sol_place_infantry_jord", "place"))
                .isFalse();
    }
}
