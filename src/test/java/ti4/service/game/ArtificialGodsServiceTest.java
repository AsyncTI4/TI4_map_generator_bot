package ti4.service.game;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ArtificialGodsServiceTest {

    @Test
    void unknownPlanetHasNoExpeditionCosts() {
        assertThat(ArtificialGodsService.getExpeditionCosts("unknown")).isEmpty();
    }
}
