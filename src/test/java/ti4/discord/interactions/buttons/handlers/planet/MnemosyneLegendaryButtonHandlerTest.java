package ti4.discord.interactions.buttons.handlers.planet;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.model.TechnologyModel;
import ti4.testUtils.BaseTi4Test;

class MnemosyneLegendaryButtonHandlerTest extends BaseTi4Test {

    @Test
    void gainOptionsHaveTheSamePrerequisiteCountAndSkipOwnedAndPurgedTechs() {
        Game game = new Game();
        game.setName("mnemosyne");
        Player player = game.addPlayer("user", "User");
        player.addTech("amd");
        player.purgeTech("gd");

        List<TechnologyModel> options = MnemosyneLegendaryButtonHandler.gainOptions(game, player, 1);

        assertThat(options).isNotEmpty();
        assertThat(options)
                .allSatisfy(
                        tech -> assertThat(tech.getRequirements().orElse("")).hasSize(1));
        assertThat(options).extracting(TechnologyModel::getAlias).doesNotContain("amd", "gd");
    }

    @Test
    void zeroPrerequisiteOptionsIncludeNoTechWithPrerequisites() {
        Game game = new Game();
        game.setName("mnemosyne0");
        Player player = game.addPlayer("user", "User");

        List<TechnologyModel> options = MnemosyneLegendaryButtonHandler.gainOptions(game, player, 0);

        assertThat(options).isNotEmpty();
        assertThat(options)
                .allSatisfy(
                        tech -> assertThat(tech.getRequirements().orElse("")).isEmpty());
    }
}
