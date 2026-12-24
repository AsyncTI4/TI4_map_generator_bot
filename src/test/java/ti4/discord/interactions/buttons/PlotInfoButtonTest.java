package ti4.discord.interactions.buttons;

import static org.assertj.core.api.Assertions.assertThat;

import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.service.emoji.FactionEmojis;
import ti4.testUtils.BaseTi4Test;

class PlotInfoButtonTest extends BaseTi4Test {

    @Test
    void firmamentGetsTheFirmamentIcon() {
        Player firmament = player("firmament", "plotsplots", "puppetsoftheblade");

        Button button = Buttons.refreshPlotInfo(firmament);

        assertThat(button.getCustomId()).isEqualTo("refreshPlotInfo");
        assertThat(button.getEmoji()).isEqualTo(FactionEmojis.Firmament.asEmoji());
    }

    @Test
    void obsidianGetsTheObsidianIcon() {
        Player obsidian = player("obsidian", "nocturne", "bladesorchestra", "marionettes");

        assertThat(Buttons.refreshPlotInfo(obsidian).getEmoji()).isEqualTo(FactionEmojis.Obsidian.asEmoji());
    }

    @Test
    void frankenSeatWithOnlyBladesOrchestraGetsTheObsidianIcon() {
        // A Franken seat can draft Obsidian's plot ability without being either faction.
        Player franken = player("sol", "bladesorchestra");

        assertThat(Buttons.refreshPlotInfo(franken).getEmoji()).isEqualTo(FactionEmojis.Obsidian.asEmoji());
    }

    private static Player player(String faction, String... abilities) {
        Game game = new Game();
        game.setName("plot-info-button-test");
        Player player = game.addPlayer(faction + "-id", faction);
        player.setFaction(faction);
        for (String ability : abilities) {
            player.addAbility(ability);
        }
        return player;
    }
}
