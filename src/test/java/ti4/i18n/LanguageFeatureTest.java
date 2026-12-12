package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.dv8tion.jda.api.entities.Guild;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.persistence.ManagedGame;
import ti4.testUtils.BaseTi4Test;

class LanguageFeatureTest extends BaseTi4Test {

    private LanguageAllowlist allowlist;

    @BeforeEach
    void captureSettings() {
        allowlist = LanguageAllowlist.capture();
        allowlist.clear();
    }

    @AfterEach
    void restoreSettings() {
        allowlist.restore();
    }

    private static Game game(String name, String guildId) {
        Game game = new Game();
        game.setName(name);
        game.setGuildID(guildId);
        return game;
    }

    @Test
    void missingSettingMeansOff() {
        assertThat(LanguageFeature.isEnabled(game("pbd100", "123"))).isFalse();
        assertThat(LanguageFeature.isEnabledForGuild("123")).isFalse();
        assertThat(LanguageFeature.isEnabled((Game) null)).isFalse();
        assertThat(LanguageFeature.isEnabled((ManagedGame) null)).isFalse();
    }

    @Test
    void gameNameMatchesCaseInsensitively() {
        allowlist.set("PBD100, pbd200");

        assertThat(LanguageFeature.isEnabled(game("pbd100", "1"))).isTrue();
        assertThat(LanguageFeature.isEnabled(game("pbd200", "1"))).isTrue();
        assertThat(LanguageFeature.isEnabled(game("pbd300", "1"))).isFalse();
    }

    @Test
    void guildIdEnablesEveryGameInThatGuild() {
        allowlist.set("pbd1 \n 555666777");

        assertThat(LanguageFeature.isEnabled(game("pbd999", "555666777"))).isTrue();
        assertThat(LanguageFeature.isEnabledForGuild("555666777")).isTrue();
        assertThat(LanguageFeature.isEnabledForGuild("111")).isFalse();
        assertThat(LanguageFeature.isEnabledForGuild(null)).isFalse();
    }

    @Test
    void starMeansEverywhere() {
        allowlist.set("*");

        assertThat(LanguageFeature.isEnabled(game("anything", null))).isTrue();
        assertThat(LanguageFeature.isEnabledForGuild("42")).isTrue();
    }

    @Test
    void blankValueIsOff() {
        allowlist.set("  ,  ");

        assertThat(LanguageFeature.isEnabled(game("pbd100", "123"))).isFalse();
    }

    @Test
    void numericValueDoesNotThrow() {
        // SetGlobalSetting with setting_type number stores a Long; a guild id typed that way must still work.
        allowlist.set(555666777L);

        assertThatCode(() -> LanguageFeature.isEnabledForGuild("555666777")).doesNotThrowAnyException();
        assertThat(LanguageFeature.isEnabledForGuild("555666777")).isTrue();
    }

    @Test
    void changingTheValueIsPickedUpImmediately() {
        allowlist.set("pbd100");
        assertThat(LanguageFeature.isEnabled(game("pbd100", "1"))).isTrue();

        allowlist.set("pbd200");
        assertThat(LanguageFeature.isEnabled(game("pbd100", "1"))).isFalse();
    }

    @Test
    void managedGameUsesNameAndGuild() {
        ManagedGame byName = mock(ManagedGame.class);
        when(byName.getName()).thenReturn("pbd100");
        ManagedGame byGuild = mock(ManagedGame.class);
        when(byGuild.getName()).thenReturn("other");
        Guild guild = mock(Guild.class);
        when(guild.getId()).thenReturn("777");
        when(byGuild.getGuild()).thenReturn(guild);

        allowlist.set("pbd100,777");

        assertThat(LanguageFeature.isEnabled(byName)).isTrue();
        assertThat(LanguageFeature.isEnabled(byGuild)).isTrue();
    }

    @Test
    void pseudoFollowsDebugSetting() {
        allowlist.setDebug(false);
        assertThat(LanguageFeature.pseudoAllowed()).isFalse();

        allowlist.setDebug(true);
        assertThat(LanguageFeature.pseudoAllowed()).isTrue();
    }
}
