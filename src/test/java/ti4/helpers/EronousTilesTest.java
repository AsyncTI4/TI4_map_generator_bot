package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.model.Source.ComponentSource;
import ti4.service.milty.MiltyDraftHelper;
import ti4.testUtils.BaseTi4Test;

class EronousTilesTest extends BaseTi4Test {

    private static final List<ComponentSource> POK_SOURCES =
            List.of(ComponentSource.base, ComponentSource.pok, ComponentSource.eronous);

    // Even with eronous passed as a source, a preset slice must not sneak Eronous tiles in while they are not offered.
    @Test
    void presetSlicesWithEronousTilesAreRefusedAndNameTheTiles() {
        assertThat(EronousTiles.OFFERED).isFalse();
        assertThatThrownBy(() -> MiltyDraftHelper.parseSlices("26,er01,27;28,er116b,29", POK_SOURCES))
                .hasMessageContaining("`er01`")
                .hasMessageContaining("`er116b`");
    }

    @Test
    void presetSlicesWithoutEronousTilesStillParse() throws Exception {
        assertThat(MiltyDraftHelper.parseSlices("26,27,28;29,30,31", POK_SOURCES))
                .hasSize(2);
    }
}
