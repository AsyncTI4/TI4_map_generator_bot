package ti4.discord.interactions.buttons.ids;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ExhaustTechIdsTest {

    @Test
    void formatsMarkedIds() {
        assertThat(ExhaustTechIds.countingResources("aida")).isEqualTo("exhaustTech_aida~r");
        assertThat(ExhaustTechIds.plain("absol_aida_inf")).isEqualTo("exhaustTech_absol_aida_inf~x");
    }

    @Test
    void parsingStripsTheMarkerSoTheTechIdStaysClean() {
        ExhaustTechIds.Parsed resources = ExhaustTechIds.parse("aida~r");
        ExhaustTechIds.Parsed plain = ExhaustTechIds.parse("absol_aida_inf~x");

        assertThat(resources.tech()).isEqualTo("aida");
        assertThat(resources.mode()).isEqualTo(ExhaustTechIds.SpendMode.COUNTS_RESOURCES);
        assertThat(plain.tech()).isEqualTo("absol_aida_inf");
        assertThat(plain.mode()).isEqualTo(ExhaustTechIds.SpendMode.PLAIN);
    }

    @Test
    void theMarkerWinsOverTheLabel() {
        assertThat(ExhaustTechIds.parse("aida~r").countsResources("Исчерпать")).isTrue();
        assertThat(ExhaustTechIds.parse("aida~x").countsResources("Exhaust (3r)"))
                .isFalse();
    }

    @Test
    void unmarkedIdsFallBackToTheLabel() {
        // Old "exhaustTech_aida" buttons told the two uses apart only by "(Nr)" in the label.
        ExhaustTechIds.Parsed legacy = ExhaustTechIds.parse("aida");

        assertThat(legacy.tech()).isEqualTo("aida");
        assertThat(legacy.mode()).isEqualTo(ExhaustTechIds.SpendMode.UNMARKED);
        assertThat(legacy.countsResources("Exhaust AI Development Algorithm (2r)"))
                .isTrue();
        assertThat(legacy.countsResources("Exhaust AI Development Algorithm")).isFalse();
        assertThat(legacy.countsResources(null)).isFalse();
    }

    @Test
    void techIdsWithUnderscoresAreUntouched() {
        assertThat(ExhaustTechIds.parse("dskortg_201").tech()).isEqualTo("dskortg_201");
    }
}
