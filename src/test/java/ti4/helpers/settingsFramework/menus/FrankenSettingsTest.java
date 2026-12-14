package ti4.helpers.settingsFramework.menus;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.testUtils.BaseTi4Test;

class FrankenSettingsTest extends BaseTi4Test {

    @Test
    void preservesBannedFactionsWhenTheirSourcesAreDisabled() {
        Game game = new Game();
        game.setDiscordantStarsMode(true);
        game.setBlueReverieMode(true);
        FrankenSettings settings = new FrankenSettings(game, null);
        settings.updateTransientSettings();
        settings.getBannedFactions().setKeys(List.of("augers", "atokera"));

        settings.getHomebrewSettings().getDiscoStars().setVal(false);
        settings.getHomebrewSettings().getBlueReverie().setVal(false);
        settings.updateTransientSettings();

        assertThat(settings.getBannedFactions().getKeys()).containsExactlyInAnyOrder("augers", "atokera");
        assertThat(settings.getBannedFactions().getAllValues()).containsKeys("augers", "atokera");
    }
}
