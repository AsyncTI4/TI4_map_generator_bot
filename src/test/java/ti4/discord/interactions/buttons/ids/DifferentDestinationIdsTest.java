package ti4.discord.interactions.buttons.ids;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DifferentDestinationIdsTest {

    @Test
    void newIdsStillRouteToTheSameHandler() {
        assertThat(DifferentDestinationIds.FROM_RING_PICKER).startsWith(DifferentDestinationIds.PREFIX);
        assertThat(DifferentDestinationIds.FROM_ACTIVATED_SYSTEM).startsWith(DifferentDestinationIds.PREFIX);
        assertThat(DifferentDestinationIds.PREFIX).isEqualTo("ChooseDifferentDestination");
    }

    @Test
    void theIdDecidesWhetherASystemWasActivated() {
        assertThat(DifferentDestinationIds.pressedBeforeActivation(
                        DifferentDestinationIds.FROM_RING_PICKER, "Другое кольцо"))
                .isTrue();
        assertThat(DifferentDestinationIds.pressedBeforeActivation(
                        "FFCC_sol_" + DifferentDestinationIds.FROM_ACTIVATED_SYSTEM, "Get a different ring"))
                .isFalse();
    }

    @Test
    void legacyBareIdFallsBackToTheLabel() {
        assertThat(DifferentDestinationIds.pressedBeforeActivation(
                        "ChooseDifferentDestination", "Get a Different Ring"))
                .isTrue();
        assertThat(DifferentDestinationIds.pressedBeforeActivation(
                        "ChooseDifferentDestination", "Activate a different system"))
                .isFalse();
        assertThat(DifferentDestinationIds.beforeActivationFromId("ChooseDifferentDestination"))
                .isEmpty();
    }
}
