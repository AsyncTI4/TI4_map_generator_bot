package ti4.service.objectives;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.model.Mapper;
import ti4.model.PublicObjectiveModel;
import ti4.testUtils.BaseTi4Test;

class PinnedObjectiveMessagesTest extends BaseTi4Test {

    @Test
    void storedMessageIdDecides() {
        assertThat(PinnedObjectiveMessages.isPinFor("42", List.of("anything"), "42", "__**Erect a Monument**__"))
                .isTrue();
        // A translated title would not match, and the id alone is enough.
        assertThat(PinnedObjectiveMessages.isPinFor(
                        "42", List.of("__**Воздвигнуть монумент**__"), "42", "__**Erect a Monument**__"))
                .isTrue();
    }

    @Test
    void storedMessageIdExcludesOtherPinsEvenWithAMatchingTitle() {
        assertThat(PinnedObjectiveMessages.isPinFor(
                        "41", List.of("__**Erect a Monument**__"), "42", "__**Erect a Monument**__"))
                .isFalse();
    }

    @Test
    void withoutAStoredIdTheLegacyTitleMatchStillWorks() {
        // Objectives revealed before ids were stored only have their embed title to go on.
        assertThat(PinnedObjectiveMessages.isPinFor(
                        "41", List.of("Other", "<:pok:1> __**Erect a Monument**__"), null, "__**Erect a Monument**__"))
                .isTrue();
        assertThat(PinnedObjectiveMessages.isPinFor("41", List.of("__**Other**__"), null, "__**Erect a Monument**__"))
                .isFalse();
    }

    @Test
    void legacyTitleFragmentUsesTheEnglishObjectiveName() {
        PublicObjectiveModel objective =
                Mapper.getPublicObjectives().values().iterator().next();
        assertThat(PinnedObjectiveMessages.legacyEmbedTitleFragment(objective.getAlias()))
                .isEqualTo("__**" + objective.getName() + "**__");
        assertThat(PinnedObjectiveMessages.legacyEmbedTitleFragment("Custom Thing"))
                .isEqualTo("__**Custom Thing**__");
    }
}
