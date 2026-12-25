package ti4.service.fow.setup;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.testUtils.BaseTi4Test;

class RussianFowSetupTest extends BaseTi4Test {
    @Test
    void localizesSeatingWithoutChangingButtonIds() {
        Game game = new Game();
        game.setName("fow-order-test");
        game.setLanguage("ru");
        var state = new FowSetupWizardState();
        assertThat(FowSetupWizardService.stepOverview(game)).contains("Порядок игроков", "Загрузка карты");
        assertThat(FowSetupPanelPlayers.diceModal(game, state).getTitle()).isEqualTo("Настроить кубики");
        assertThat(FowSetupPanelBasics.mapJsonModal(game).getTitle()).isEqualTo("Импорт карты из JSON");
        var buttons = new ArrayList<Button>();
        var text = new StringBuilder();
        FowSetupTableOrderService.render(game, state, text, buttons);
        assertThat(text.toString())
                .contains("Текущий порядок игроков", "Спикер")
                .doesNotContain("Manual");
        assertThat(buttons.get(1).getCustomId()).isEqualTo("fowSetupDiceConfig~MDL");
        assertThat(buttons.get(1).getLabel()).isEqualTo("Настроить кубики");
        assertThat(FowSetupTableOrderService.configureDice(game, 0, 6)).contains("кубик");
    }

    @Test
    void usesGameLanguageForDraftAndPositionErrors() {
        Game game = new Game();
        game.setName("fow-draft-test");
        game.setTile(new ti4.game.Tile("0g", "301"));
        var player = game.addPlayer("123", "Alice");
        game.setLanguage("ru");
        assertThat(FowSetupPanelFactions.dealModal(game).getTitle()).isEqualTo("Раздать фракции");
        assertThat(FowSetupFactionService.pendPosition(game, player, "bad-tile"))
                .contains("Недопустимая позиция", "bad-tile");
        assertThat(FowSetupFactionService.noMapMessage(game)).contains("Загрузка карты");
        game.setLanguage("en");
        assertThat(FowSetupPanelFactions.dealModal(game).getTitle()).isEqualTo("Deal Factions");
        assertThat(FowSetupFactionService.pendPosition(game, player, "bad-tile"))
                .isEqualTo("Tile position `bad-tile` is not valid. Nothing was changed.");
    }
}
