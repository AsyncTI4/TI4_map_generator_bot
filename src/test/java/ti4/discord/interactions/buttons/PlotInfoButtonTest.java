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
    void frankenSeatWithFirmamentAbilitiesGetsTheFirmamentIcon() {
        // The plot abilities are undraftable in Franken, but drafting a Firmament component
        // (home system, faction tech, commander, mech, breakthrough) brings them along.
        Player franken = player("franken1", "plotsplots", "puppetsoftheblade");

        assertThat(Buttons.refreshPlotInfo(franken).getEmoji()).isEqualTo(FactionEmojis.Firmament.asEmoji());
    }

    @Test
    void frankenSeatFlippedToObsidianGetsTheObsidianIcon() {
        // Flipping a Franken seat swaps Puppets of the Blade for The Blade's Orchestra but keeps
        // the Franken faction, so only the ability tells the two sides apart.
        Player franken = player("franken1", "marionettes", "bladesorchestra");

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
