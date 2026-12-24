package ti4.service.game;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the StartPhaseService texts moved to bundle keys, written as the old English expressions. */
class StartPhaseServiceTextTest extends BaseTi4Test {

    @Test
    void priorityTrackHeaderMatches() {
        assertThat(Msg.of("status.transition.priorityTrack.header").build(SupportedLanguage.EN) + "\n")
                .isEqualTo("**Priority Track (Speaker first)**\n");
    }

    @Test
    void scepterPlayButtonMatches() {
        PromissoryNoteModel scepter = Mapper.getPromissoryNote("scepter");
        assertThat(Msg.of("transaction.pn.play.button")
                        .with("pn", scepter.localizedName(SupportedLanguage.EN))
                        .build(SupportedLanguage.EN))
                .isEqualTo("Play " + scepter.getName());
    }
}
