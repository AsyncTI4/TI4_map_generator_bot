package ti4.service.relic;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

// Each expected value is the English the code built before the text moved to a bundle key.
class MutagenServiceTextTest extends BaseTi4Test {

    @Test
    void drawnFactionMatches() {
        assertThat(drew("homebrew.mutagen.drew", "mutagens", 1, false))
                .isEqualTo("<P> drew Sol with your _Mutagen_ cards. Choose 1 component to gain.");
        assertThat(drew("homebrew.mutagen.drew", "volatile", 2, false))
                .isEqualTo("<P> drew Sol with _Volatile Mutagenics_. Choose 2 components to gain.");
        assertThat(drew("homebrew.mutagen.drew", "volatile", 1, true))
                .isEqualTo("<P> drew Sol with _Volatile Mutagenics_. Choose 1 component to gain."
                        + " Only 1 eligible component is available.");
        assertThat(drew("homebrew.mutagen.drewWithoutComponents", "mutagens", 0, false))
                .isEqualTo("<P> drew Sol with your _Mutagen_ cards. No eligible components are available.");
    }

    @Test
    void chooseMoreMatches() {
        assertThat(chooseMore(1)).isEqualTo("<P>, choose 1 more component to gain from _Volatile Mutagenics_.");
        assertThat(chooseMore(2)).isEqualTo("<P>, choose 2 more components to gain from _Volatile Mutagenics_.");
    }

    private static String drew(String key, String source, int count, boolean limited) {
        return Msg.of(key)
                .with("player", Arg.raw("<P>"))
                .with("faction", "Sol")
                .with("source", source)
                .with("count", count)
                .with("limited", Arg.yesNo(limited))
                .build(SupportedLanguage.EN);
    }

    private static String chooseMore(int count) {
        return Msg.of("homebrew.mutagen.chooseMore")
                .with("player", Arg.raw("<P>"))
                .with("count", count)
                .build(SupportedLanguage.EN);
    }
}
