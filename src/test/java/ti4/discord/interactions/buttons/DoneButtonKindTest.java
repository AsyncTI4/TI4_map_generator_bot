package ti4.discord.interactions.buttons;

import static org.assertj.core.api.Assertions.assertThat;

import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class DoneButtonKindTest {

    @ParameterizedTest
    @EnumSource(DoneButtonKind.class)
    void everyKindRoundTripsThroughItsCustomId(DoneButtonKind kind) {
        assertThat(DoneButtonKind.fromHandlerId(kind.customId())).isEqualTo(kind);
        assertThat(DoneButtonKind.fromHandlerId(kind.customId("tacticalAction_305")))
                .isEqualTo(kind);
    }

    @ParameterizedTest
    @EnumSource(DoneButtonKind.class)
    void newIdsKeepTheDeleteButtonsPrefixSoRoutingAndContainsChecksStillMatch(DoneButtonKind kind) {
        assertThat(kind.customId("leadership")).startsWith("deleteButtons");
        assertThat(kind.customId()).startsWith("deleteButtons").isNotEqualTo("deleteButtons");
    }

    @Test
    void tokensAreUnique() {
        assertThat(DoneButtonKind.values()).extracting(DoneButtonKind::customId).doesNotHaveDuplicates();
    }

    @Test
    void newIdsTurnBackIntoTheLegacyShapeSoTheContextParsesTheSame() {
        // The handler strips "deleteButtons_" from the legacy shape; the context must come out unchanged.
        assertThat(DoneButtonKind.toLegacyHandlerId(DoneButtonKind.PRODUCING.customId("warfare_305")))
                .isEqualTo("deleteButtons_warfare_305");
        assertThat(DoneButtonKind.toLegacyHandlerId(DoneButtonKind.PRODUCING.customId("florzenMonument_101")))
                .isEqualTo("deleteButtons_florzenMonument_101");
        assertThat(DoneButtonKind.toLegacyHandlerId(DoneButtonKind.EXHAUSTING.customId()))
                .isEqualTo("deleteButtons");
        // An empty context used to produce "deleteButtons_" and must keep doing so.
        assertThat(DoneButtonKind.toLegacyHandlerId(DoneButtonKind.EXHAUSTING.customId("")))
                .isEqualTo("deleteButtons_");
    }

    @Test
    void legacyIdsPassThroughUnchanged() {
        assertThat(DoneButtonKind.toLegacyHandlerId("deleteButtons")).isEqualTo("deleteButtons");
        assertThat(DoneButtonKind.toLegacyHandlerId("deleteButtons_leadership")).isEqualTo("deleteButtons_leadership");
        assertThat(DoneButtonKind.fromHandlerId("deleteButtons_leadership")).isNull();
        assertThat(DoneButtonKind.fromHandlerId("deleteButtons")).isNull();
    }

    @Test
    void idDecidesBeforeLabel() {
        assertThat(DoneButtonKind.resolve(DoneButtonKind.LOSING_FLEET.customId(), "Done Exhausting Planets"))
                .isEqualTo(DoneButtonKind.LOSING_FLEET);
        assertThat(DoneButtonKind.resolve(DoneButtonKind.GAINING_CC.customId("leadership"), "Готово"))
                .isEqualTo(DoneButtonKind.GAINING_CC);
    }

    @ParameterizedTest
    @EnumSource(DoneButtonKind.class)
    void legacyButtonsResolveFromTheirEnglishLabel(DoneButtonKind kind) {
        // Buttons already posted in live games carry the plain "deleteButtons..." id and only the label tells them
        // apart.
        assertThat(DoneButtonKind.resolve("deleteButtons_spitItOut", kind.label()))
                .isEqualTo(kind);
        assertThat(DoneButtonKind.resolve("deleteButtons", kind.label().toUpperCase()))
                .isEqualTo(kind);
    }

    @Test
    void unrelatedDeleteButtonsResolveToNoKind() {
        assertThat(DoneButtonKind.resolve("deleteButtons", "Decline")).isNull();
        assertThat(DoneButtonKind.resolve("deleteButtons_spitItOut", null)).isNull();
    }

    @Test
    void englishLabelsStayExactlyAsBefore() {
        assertThat(DoneButtonKind.PRODUCING.label()).isEqualTo("Done Producing Units");
        assertThat(DoneButtonKind.EXHAUSTING.label()).isEqualTo("Done Exhausting Planets");
        assertThat(DoneButtonKind.GAINING_CC.label()).isEqualTo("Done Gaining Command Tokens");
        assertThat(DoneButtonKind.REDISTRIBUTING_CC.label()).isEqualTo("Done Redistributing Command Tokens");
        assertThat(DoneButtonKind.LOSING_CC.label()).isEqualTo("Done Losing Command Tokens");
        assertThat(DoneButtonKind.LOSING_FLEET.label()).isEqualTo("Done Losing Fleet Tokens");
    }

    @Test
    void isKindOfSeesThroughTheOwnerPrefixAndDoesNotConfuseKinds() {
        Button owned = DoneButtonKind.PRODUCING.red("FFCC_sol_", "warfare_305");
        assertThat(DoneButtonKind.PRODUCING.isKindOf(owned.getCustomId())).isTrue();
        assertThat(DoneButtonKind.EXHAUSTING.isKindOf(owned.getCustomId())).isFalse();
        assertThat(DoneButtonKind.PRODUCING.isKindOf(
                        DoneButtonKind.PRODUCING.bareRed("FFCC_sol_").getCustomId()))
                .isTrue();
        assertThat(DoneButtonKind.PRODUCING.isKindOf("deleteButtons_warfare_305"))
                .isFalse();
    }

    @Test
    void sharedConstantsKeepTheirLabelsAndCarryTheKind() {
        assertThat(Buttons.DONE_EXHAUSTING_PLANETS_DELETE_BUTTONS.getLabel()).isEqualTo("Done Exhausting Planets");
        assertThat(DoneButtonKind.fromHandlerId(Buttons.DONE_EXHAUSTING_PLANETS_DELETE_BUTTONS.getCustomId()))
                .isEqualTo(DoneButtonKind.EXHAUSTING);
        assertThat(DoneButtonKind.toLegacyHandlerId(Buttons.DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT.getCustomId()))
                .isEqualTo("deleteButtons_spitItOut");
    }
}
