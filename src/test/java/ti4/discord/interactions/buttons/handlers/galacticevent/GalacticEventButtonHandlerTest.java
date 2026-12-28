package ti4.discord.interactions.buttons.handlers.galacticevent;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class GalacticEventButtonHandlerTest extends BaseTi4Test {

    @Test
    void everyModeNamesARealEvent() {
        assertThat(GalacticEventButtonHandler.EVENT_ID_BY_MODE.values())
                .allSatisfy(id -> assertThat(Mapper.getGalacticEvent(id)).as(id).isNotNull());
    }
}
