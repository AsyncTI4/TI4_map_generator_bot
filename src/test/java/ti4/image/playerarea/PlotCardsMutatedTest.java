package ti4.image.playerarea;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class PlotCardsMutatedTest extends BaseTi4Test {

    @Test
    void aliasPredicateMatchesTheOldNameCheckForEveryPlot() {
        assertThat(Mapper.getPlots()).isNotEmpty();
        Mapper.getPlots()
                .forEach((alias, plot) -> assertThat(PlotCards.isMutatedPlot(alias))
                        .as(alias)
                        .isEqualTo(plot.getName().contains("Mutated ")));
    }

    @Test
    void someMutatedPlotsExist() {
        assertThat(Mapper.getPlots().keySet()).anyMatch(PlotCards::isMutatedPlot);
    }
}
