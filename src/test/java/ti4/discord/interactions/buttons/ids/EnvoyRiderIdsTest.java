package ti4.discord.interactions.buttons.ids;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class EnvoyRiderIdsTest extends BaseTi4Test {

    @Test
    void resolvesTheEnvoyLeaderToTheSameRiderNameAsBefore() {
        String expected = Mapper.getFaction("xxcha").getShortName() + " Envoy";

        assertThat(EnvoyRiderIds.format("xxchaenvoy")).isEqualTo("envoy~xxchaenvoy");
        assertThat(EnvoyRiderIds.riderName(EnvoyRiderIds.format("xxchaenvoy"))).isEqualTo(expected);
    }

    // Old play_after_ / queueAfter_leader_ ids and queued stored values already hold the rider name.
    @Test
    void passesLegacyRiderNamesThrough() {
        assertThat(EnvoyRiderIds.riderName("Xxcha Envoy")).isEqualTo("Xxcha Envoy");
        assertThat(EnvoyRiderIds.riderName("Keleres Xxcha Hero")).isEqualTo("Keleres Xxcha Hero");
        assertThat(EnvoyRiderIds.riderName("Non-AC Rider")).isEqualTo("Non-AC Rider");
    }

    @Test
    void leavesAnUnknownLeaderAlone() {
        assertThat(EnvoyRiderIds.riderName("envoy~nosuchleader")).isEqualTo("envoy~nosuchleader");
    }
}
