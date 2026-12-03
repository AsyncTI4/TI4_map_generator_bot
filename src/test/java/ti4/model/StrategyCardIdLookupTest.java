package ti4.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import ti4.testUtils.BaseTi4Test;

class StrategyCardIdLookupTest extends BaseTi4Test {

    // The Twilight's Fall fallbacks in ButtonHelperSCs used to look these cards up by English name.
    private static final Map<String, String[]> IDS_BY_FORMER_NAME = Map.of(
            "noctis", new String[] {"tf2"},
            "Tyrannus", new String[] {"tf3"},
            "civitas", new String[] {"tf4", "monumentstf4"},
            "amicus", new String[] {"tf5"},
            "calamitas", new String[] {"tf6"},
            "aeterna", new String[] {"tf8"});

    @Test
    void idLookupFindsTheSameCardAsTheFormerNameLookupInEverySet() {
        for (StrategyCardSetModel set : Mapper.getStrategyCardSets().values()) {
            IDS_BY_FORMER_NAME.forEach((name, ids) -> assertThat(set.getStrategyCardModelByAnyId(ids))
                    .as(set.getAlias() + " / " + name)
                    .isEqualTo(set.getStrategyCardModelByName(name)));
        }
    }

    @Test
    void twilightsFallSetResolvesEveryFallbackCard() {
        StrategyCardSetModel twilightsFall = Mapper.getStrategyCardSets().values().stream()
                .filter(set -> set.getScIDs().contains("tf5"))
                .findFirst()
                .orElseThrow();
        assertThat(twilightsFall.getStrategyCardModelByAnyId("tf5"))
                .map(StrategyCardModel::getName)
                .contains("Amicus");
        assertThat(twilightsFall.getStrategyCardModelByAnyId("nope")).isEmpty();
    }
}
