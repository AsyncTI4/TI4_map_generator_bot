package ti4.discord.interactions.commands.player;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.message.MessageHelper;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.testUtils.BaseTi4Test;

class DebtCommandLanguageTest extends BaseTi4Test {

    @Test
    void sendingDebtFollowsTheLanguageOfTheGame() {
        assertThat(messageOf(new SendDebt(), "ru", Constants.DEBT_DEFAULT_POOL))
                .contains("отправляет 2 жетона долга игроку")
                .endsWith("в резерв «Долговой счёт».");
        assertThat(messageOf(new SendDebt(), "en", Constants.DEBT_DEFAULT_POOL))
                .contains(" sent 2 debt tokens to ")
                .endsWith(", for their \"Debt Account\" pool.");
    }

    @Test
    void clearingDebtNamesTheDefaultPoolInTheLanguageOfTheGame() {
        assertThat(messageOf(new ClearDebt(), "ru", Constants.DEBT_DEFAULT_POOL))
                .contains("убирает из резерва «Долговой счёт» 2 жетона долга");
        assertThat(messageOf(new ClearDebt(), "en", Constants.DEBT_DEFAULT_POOL))
                .endsWith("from their \"Debt Account\" pool.");
    }

    @Test
    void poolsNamedByPlayersKeepTheirName() {
        assertThat(messageOf(new SendDebt(), "ru", "Shark Loans")).endsWith("в резерв «Shark Loans».");
    }

    private static String messageOf(GameStateSubcommand command, String language, String pool) {
        Game game = new Game();
        game.setName("test");
        game.setLanguage(language);
        Player player = addPlayer(game, "1", "alice", "sol", "blue");
        Player other = addPlayer(game, "2", "bob", "hacan", "yellow");
        player.addDebtTokens(other.getColor(), 5, pool);
        GameStateSubcommand spied = spy(command);
        doReturn(game).when(spied).getGame();
        doReturn(player).when(spied).getPlayer();
        OptionMapping count = mock(OptionMapping.class);
        when(count.getAsInt()).thenReturn(2);
        SlashCommandInteractionEvent event = mock(SlashCommandInteractionEvent.class);
        when(event.getOption(Constants.DEBT_COUNT)).thenReturn(count);
        when(event.getOption(eq(Constants.DEBT_POOL), anyString(), any())).thenReturn(pool);

        try (var messages = mockStatic(MessageHelper.class);
                var helper = mockStatic(CommandHelper.class);
                var commanders = mockStatic(CommanderUnlockCheckService.class)) {
            helper.when(() -> CommandHelper.getOtherPlayerFromEvent(game, event))
                    .thenReturn(other);
            spied.execute(event);
            var sent = ArgumentCaptor.forClass(String.class);
            messages.verify(() -> MessageHelper.sendMessageToChannel(any(), sent.capture()));
            return sent.getValue();
        }
    }

    private static Player addPlayer(Game game, String id, String name, String faction, String color) {
        Player player = game.addPlayer(id, name);
        player.setFaction(game, faction);
        player.setColor(color);
        return player;
    }
}
