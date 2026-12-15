package ti4.service.game;

import static org.assertj.core.api.Assertions.assertThat;

import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.Test;

class UndoCardsWarningServiceTest {

    @Test
    void confirmButtonsCarrySaveIndexAndToken() {
        String token = UndoCardsWarningService.registerRequester("requester");

        Button latest = UndoCardsWarningService.confirmLatest(12, token);
        Button save = UndoCardsWarningService.confirmToSave(7, token);

        assertThat(latest.getCustomId()).isEqualTo("undoCardsConfirmLatest_12_" + token);
        assertThat(save.getCustomId()).isEqualTo("undoCardsConfirmSave_7_" + token);
        assertThat(latest.getLabel()).isEqualTo("Undo anyway");
        assertThat(latest.getCustomId().length()).isLessThan(100);
        assertThat(save.getCustomId().length()).isLessThan(100);
    }

    @Test
    void onlyTheRequesterCanConfirm() {
        String token = UndoCardsWarningService.registerRequester("requester");

        assertThat(UndoCardsWarningService.isRequester(token, "requester")).isTrue();
        assertThat(UndoCardsWarningService.isRequester(token, "someone-else")).isFalse();
        assertThat(UndoCardsWarningService.isRequester("unknown-token", "requester"))
                .isFalse();
    }

    @Test
    void warningNamesTheRequester() {
        assertThat(UndoCardsWarningService.warning("Alice")).startsWith("Undo requested by Alice.");
        assertThat(UndoCardsWarningService.warning("someone")).startsWith("Undo requested by someone.");
    }
}
