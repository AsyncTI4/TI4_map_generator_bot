package ti4.service.fow;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Objects;
import net.dv8tion.jda.api.components.ActionComponent;
import net.dv8tion.jda.api.components.MessageTopLevelComponent;
import net.dv8tion.jda.api.components.tree.MessageComponentTree;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.image.map.CompactOverviewGenerator;
import ti4.message.componentsV2.ComponentPanel;
import ti4.service.fow.GmViewSettings.Setting;
import ti4.settings.users.OverviewPlayerArea;
import ti4.settings.users.PlayerAreaLayout;
import ti4.settings.users.PlayerAreaStyle;
import ti4.testUtils.BaseTi4Test;

class GmViewSettingsTest extends BaseTi4Test {

    @Test
    void anUntouchedGameKeepsTheOldActivityLogLook() {
        Game game = new Game();
        game.newGameSetup();

        // the activity log used boxes, codes and the default reach, with no player info, before this setting existed
        assertThat(GmViewSettings.of(game)).isEqualTo(GmViewSettings.DEFAULT);
        assertThat(GmViewSettings.of(game).overviewOptions())
                .isEqualTo(new CompactOverviewGenerator.Options(
                        CompactOverviewGenerator.Style.BOXES, CompactOverviewGenerator.Options.DEFAULT_REACH, true));
    }

    @Test
    void settingsAreStoredPerGameAndBadValuesFallBack() {
        Game game = new Game();
        game.newGameSetup();
        GmViewSettings.set(game, Setting.LAYOUT, "hexes");
        GmViewSettings.set(game, Setting.LABELS, "names");
        GmViewSettings.set(game, Setting.ISLANDS, "0");
        GmViewSettings.set(game, Setting.PLAYER_INFO, "GLANCE_AND_AREA");
        GmViewSettings.set(game, Setting.AREA_STYLE, "EMOJI");
        GmViewSettings.set(game, Setting.AREA_LAYOUT, "FULL_WIDTH");

        assertThat(GmViewSettings.of(game))
                .isEqualTo(new GmViewSettings(
                        CompactOverviewGenerator.Style.HEXES,
                        false,
                        0,
                        OverviewPlayerArea.GLANCE_AND_AREA,
                        PlayerAreaStyle.EMOJI,
                        PlayerAreaLayout.FULL_WIDTH));
        assertThat(GmViewSettings.of(new Game())).isEqualTo(GmViewSettings.DEFAULT);

        // nobody can click a stats panel in a thread post, so that choice is refused
        GmViewSettings.set(game, Setting.PLAYER_INFO, "STATS_PANEL");
        GmViewSettings.set(game, Setting.ISLANDS, "9");
        assertThat(GmViewSettings.of(game).playerInfo()).isEqualTo(OverviewPlayerArea.NONE);
        assertThat(GmViewSettings.of(game).reach()).isEqualTo(CompactOverviewGenerator.Options.DEFAULT_REACH);
    }

    @Test
    void thePanelFitsDiscordAndNeverRepeatsAnId() {
        Game game = new Game();
        game.newGameSetup();
        game.setFowMode(true);
        List<MessageTopLevelComponent> components = GmViewService.components(game, "Posted.");

        assertThat(ComponentPanel.fits(components)).isTrue();
        List<String> ids = MessageComponentTree.of(components).findAll(ActionComponent.class).stream()
                .map(ActionComponent::getCustomId)
                .filter(Objects::nonNull)
                .toList();
        assertThat(ids).doesNotHaveDuplicates().allMatch(id -> id.length() < 100);
        assertThat(GmViewService.choiceId(Setting.AREA_LAYOUT, "SIDE_BY_SIDE")).hasSizeLessThan(100);
    }
}
