package ti4.service.game;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ti4.i18n.SupportedLanguage;

class ActionsChannelNamesTest {

    @Test
    void namesTheChannelInTheGamesLanguage() {
        assertThat(ActionsChannelNames.forGame("pbd123", SupportedLanguage.EN)).isEqualTo("pbd123-actions");
        assertThat(ActionsChannelNames.forGame("pbd123", SupportedLanguage.RU)).isEqualTo("pbd123-действия");
        assertThat(ActionsChannelNames.forGame("pbd123", SupportedLanguage.PSEUDO))
                .isEqualTo("pbd123-actions");
    }

    // A Russian game created before the change keeps "-actions" until someone renames it, so both names must work.
    @ParameterizedTest
    @ValueSource(strings = {"pbd123-actions", "pbd123-действия"})
    void recognisesTheChannelUnderEitherName(String channelName) {
        assertThat(ActionsChannelNames.isActionsChannel(channelName)).isTrue();
        assertThat(ActionsChannelNames.isActionsChannelOf("pbd123", channelName))
                .isTrue();
        assertThat(ActionsChannelNames.isActionsChannelOf("pbd12", channelName)).isFalse();
        assertThat(ActionsChannelNames.inAnyLanguage("pbd123")).contains(channelName);
        assertThat(ActionsChannelNames.botMapThreadName(channelName)).isEqualTo("pbd123-bot-map-updates");
    }

    @Test
    void tableTalkIsNotAnActionsChannel() {
        assertThat(ActionsChannelNames.isActionsChannel("pbd123-погоня-за-троном"))
                .isFalse();
        assertThat(ActionsChannelNames.isActionsChannel("pbd123-silly-name")).isFalse();
    }
}
