package ti4.discord.interactions.commands.planet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class PlanetCommandLanguageTest extends BaseTi4Test {

    @Test
    void exhaustingAPlanetFollowsTheLanguageOfTheGame() {
        assertThat(messagesOf(new PlanetExhaust(), "ru").getFirst()).endsWith("переворачивает карту планеты:");
        assertThat(messagesOf(new PlanetExhaust(), "en").getFirst()).endsWith("exhausted planet:");
    }

    @Test
    void readyingALegendaryAbilityNamesItInTheLanguageOfTheGame() {
        List<String> russian = messagesOf(new PlanetRefreshAbility(), "ru");
        assertThat(russian.getFirst()).endsWith("подготавливает карту легендарной способности:");
        assertThat(russian.getLast()).contains("_Имперское Хранилище Оружия_");
        assertThat(messagesOf(new PlanetRefreshAbility(), "en").getLast()).contains("_Imperial Arms Vault_");
    }

    private static List<String> messagesOf(PlanetAddRemove command, String language) {
        Game game = new Game();
        game.setName("test");
        game.setLanguage(language);
        Player player = game.addPlayer("1", "alice");
        player.setFaction(game, "sol");
        player.setColor("blue");
        player.addPlanet("hopesend");
        PlanetAddRemove spied = spy(command);
        doReturn(game).when(spied).getGame();
        doReturn(player).when(spied).getPlayer();
        OptionMapping planet = mock(OptionMapping.class);
        when(planet.getAsString()).thenReturn("hopesend");
        SlashCommandInteractionEvent event = mock(SlashCommandInteractionEvent.class);
        when(event.getOption(Constants.PLANET)).thenReturn(planet);

        try (var messages = mockStatic(MessageHelper.class)) {
            spied.execute(event);
            var sent = ArgumentCaptor.forClass(String.class);
            messages.verify(() -> MessageHelper.sendMessageToEventChannel(eq(event), sent.capture()), times(2));
            return sent.getAllValues();
        }
    }
}
