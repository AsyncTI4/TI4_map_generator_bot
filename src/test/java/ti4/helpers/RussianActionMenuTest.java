package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.testUtils.BaseTi4Test;

class RussianActionMenuTest extends BaseTi4Test {
    @Test
    void actionMenuKeepsOrderAndIds() {
        Game game = new Game();
        game.newGameSetup();
        game.setName("action-test");
        var player = game.addPlayer("1", "Alice");
        player.setFaction(game, "sol");
        player.setColor("blue");
        player.addFragment("crf1");
        player.addFragment("crf2");
        player.addFragment("crf3");
        var event = mock(GenericInteractionCreateEvent.class);
        game.setLanguage("ru");
        var ru = ComponentActionHelper.getAllPossibleCompButtons(game, player, event);
        game.setLanguage("en");
        var en = ComponentActionHelper.getAllPossibleCompButtons(game, player, event);
        assertThat(ru)
                .extracting(Button::getCustomId)
                .containsExactlyElementsOf(en.stream().map(Button::getCustomId).toList());
        assertThat(ru).extracting(Button::getLabel).contains("Получить реликвию", "Другое действие компонента");
        assertThat(en).extracting(Button::getLabel).contains("Get Relic", "Generic Component Action");
    }
}
