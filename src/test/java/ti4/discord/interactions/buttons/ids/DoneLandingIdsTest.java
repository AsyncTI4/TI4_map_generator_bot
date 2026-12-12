package ti4.discord.interactions.buttons.ids;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.discord.interactions.routing.ComponentIdEnvelope;
import ti4.testUtils.BaseTi4Test;

class DoneLandingIdsTest extends BaseTi4Test {

    @Test
    void idsKeepThePositionWhereTheHandlerReadsIt() {
        assertThat(DoneLandingIds.of("305", false)).isEqualTo("doneLanding_305");
        assertThat(DoneLandingIds.of("305", true).split("_")[1]).isEqualTo("305");
        assertThat(DoneLandingIds.of("tl", true).split("_")[1]).isEqualTo("tl");
    }

    @Test
    void theFlagIsReadFromTheRawIdsOnTheMessage() {
        String owner = ComponentIdEnvelope.ownedBy("sol");
        assertThat(DoneLandingIds.carriesMovedAllUnitsFlag(
                        List.of(owner + "landUnits_305_1infantry_jord_red", owner + DoneLandingIds.of("305", true))))
                .isTrue();
        assertThat(DoneLandingIds.carriesMovedAllUnitsFlag(
                        List.of(owner + "landUnits_305_1infantry_jord_red", owner + DoneLandingIds.of("305", false))))
                .isFalse();
        assertThat(DoneLandingIds.carriesMovedAllUnitsFlag(List.of(owner + "deleteButtons")))
                .isFalse();
        // Link buttons have no custom id.
        assertThat(DoneLandingIds.carriesMovedAllUnitsFlag(Arrays.asList(null, owner + DoneLandingIds.of("1", true))))
                .isTrue();
    }

    @Test
    void handlerIdKeepsTheFlagAfterTheOwnerPrefixIsStripped() {
        String raw = ComponentIdEnvelope.ownedBy("sol") + DoneLandingIds.of("305", true);
        String handlerId = ComponentIdEnvelope.decode(raw).handlerId();

        assertThat(handlerId).startsWith("doneLanding");
        assertThat(DoneLandingIds.echoesPrompt(handlerId)).isFalse();
    }

    @Test
    void idsStayWithinDiscordsCustomIdLimit() {
        String raw = ComponentIdEnvelope.ownedBy("miltymodsardakkxx") + DoneLandingIds.of("special_position_9", true);
        assertThat(raw.length()).isLessThanOrEqualTo(100);
    }
}
