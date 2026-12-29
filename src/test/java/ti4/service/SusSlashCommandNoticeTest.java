package ti4.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.SupportedLanguage;

class SusSlashCommandNoticeTest {

    @Test
    void privateCommandNoticeKeepsItsEnglishText() {
        for (String[] input : new String[][] {{"Bob", "player cc"}, {"Ann O'Neil", "game undo"}, {"", ""}}) {
            String userName = input[0];
            String fullCommandName = input[1];
            // Oracle: the expression SusSlashCommandService built inline before the notice was cached by id.
            String old = userName + " privately used the command: " + "`" + fullCommandName + "`";

            assertThat(SusSlashCommandService.privateCommandNotice(userName, fullCommandName, SupportedLanguage.EN))
                    .isEqualTo(old);
        }
    }
}
