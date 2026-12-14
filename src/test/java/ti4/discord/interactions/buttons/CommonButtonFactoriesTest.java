package ti4.discord.interactions.buttons;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.function.Function;
import java.util.stream.Stream;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import ti4.i18n.SupportedLanguage;

/** Each localized factory must build, in English, exactly the deprecated constant it replaces. */
@SuppressWarnings("deprecation")
class CommonButtonFactoriesTest {

    static Stream<Arguments> pairs() {
        return Stream.of(
                pair("doneDeleteButtons", Buttons.DONE_DELETE_BUTTONS, Buttons::doneDeleteButtons),
                pair("cancel", Buttons.CANCEL, Buttons::cancel),
                pair("declineDeleteButtons", Buttons.DECLINE_DELETE_BUTTONS, Buttons::declineDeleteButtons),
                pair("doneRedDeleteButtons", Buttons.DONE_RED_DELETE_BUTTONS, Buttons::doneRedDeleteButtons),
                pair("deleteButtons", Buttons.DELETE_BUTTONS, Buttons::deleteButtons),
                pair("cancelDeleteButtons", Buttons.CANCEL_DELETE_BUTTONS, Buttons::cancelDeleteButtons),
                pair(
                        "declineDeleteButtonsGray",
                        Buttons.DECLINE_DELETE_BUTTONS_GRAY,
                        Buttons::declineDeleteButtonsGray));
    }

    private static Arguments pair(String name, Button constant, Function<SupportedLanguage, Button> factory) {
        return Arguments.of(name, constant, factory);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("pairs")
    void englishFactoryEqualsConstant(String name, Button constant, Function<SupportedLanguage, Button> factory) {
        Button built = factory.apply(SupportedLanguage.EN);

        assertThat(built.getCustomId()).isEqualTo(constant.getCustomId());
        assertThat(built.getLabel()).isEqualTo(constant.getLabel());
        assertThat(built.getStyle()).isEqualTo(constant.getStyle());
        assertThat(built.getEmoji()).isEqualTo(constant.getEmoji());
        assertThat(built.isDisabled()).isEqualTo(constant.isDisabled());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("pairs")
    void pseudoFactoryChangesOnlyTheLabel(String name, Button constant, Function<SupportedLanguage, Button> factory) {
        Button pseudo = factory.apply(SupportedLanguage.PSEUDO);

        assertThat(pseudo.getLabel()).isNotEqualTo(constant.getLabel());
        assertThat(pseudo.getCustomId()).isEqualTo(constant.getCustomId());
        assertThat(pseudo.getStyle()).isEqualTo(constant.getStyle());
    }
}
