package ti4.service.message;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MessageDeletionNoticeTest {

    @Test
    void commandStringDeletedNoticeKeepsItsEnglishText() {
        // Oracle: the literal MessageDeletionService sent inline before the notice was cached by id.
        String old = "**A command string message was deleted."
                + " If someone confesses to doing this intentionally, nothing further needs to be done."
                + " The admins have been alerted.**\n__**:warning: Do not delete this message. :warning:**__";

        assertThat(MessageDeletionService.COMMAND_STRING_DELETED_NOTICE).isEqualTo(old);
    }
}
