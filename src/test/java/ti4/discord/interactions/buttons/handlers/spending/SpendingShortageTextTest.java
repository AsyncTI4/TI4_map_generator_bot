package ti4.discord.interactions.buttons.handlers.spending;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class SpendingShortageTextTest extends BaseTi4Test {

    @Test
    void shortagesAreReportedInTheGameLanguageAndSpendNothing() {
        assertShortages(
                "en", "You don't have 1 commodity. No change made.", "You don't have 5 trade goods. No change made.");
        assertShortages(
                "ru",
                "Недостаточно продукции (нужно: 1). Изменений нет.",
                "Недостаточно товаров (нужно: 5). Изменений нет.");
    }

    private static void assertShortages(String language, String commodities, String tradeGoods) {
        Game game = new Game();
        game.setName("shortage" + language);
        game.setLanguage(language);
        Player player = game.addPlayer("1", "alice");
        player.setFaction(game, "sol");
        player.setColor("blue");
        player.setCommodities(0);
        player.setTg(4);
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);

        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            SpendingButtonHandler.reduceComm(event, player, "reduceComm_1", game);
            SpendingButtonHandler.reduceTG(event, player, "reduceTG_5", game);

            messages.verify(() -> MessageHelper.sendMessageToChannel(any(), eq(commodities)));
            messages.verify(() -> MessageHelper.sendMessageToChannel(any(), eq(tradeGoods)));
        }
        assertThat(player.getTg()).isEqualTo(4);
    }
}
