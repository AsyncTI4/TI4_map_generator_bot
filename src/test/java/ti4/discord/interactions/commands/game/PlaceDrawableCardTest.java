package ti4.discord.interactions.commands.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper.ACStatus;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.option.FOWOptionService.FOWOption;
import ti4.testUtils.BaseTi4Test;

class PlaceDrawableCardTest extends BaseTi4Test {
    private final Game game = new Game();
    private final Player holder = game.addPlayer("holder", "Holder");
    private final PlaceDrawableCard command = spy(new PlaceDrawableCard());
    private final SlashCommandInteractionEvent event = mock(SlashCommandInteractionEvent.class);

    @BeforeEach
    void setUp() {
        game.setActionCards(new ArrayList<>(List.of("sh1")));
        doReturn(game).when(command).getGame();
        doReturn(holder).when(command).getPlayer();
        when(event.getOption(eq("deck_type"), isNull(), any())).thenReturn("action_card");
    }

    @ParameterizedTest
    @ValueSource(strings = {"117", "(117)", " ( 117 ) "})
    void placesTheNumberedCopyFromTheHandOnTop(String cardId) {
        holder.getActionCards().put("mb1extra1", 117);

        place(cardId, "top");

        assertThat(holder.getActionCards()).isEmpty();
        assertThat(game.getActionCards()).containsExactly("mb1extra1", "sh1");
    }

    @Test
    void placesANumberedDiscardOnTheBottomAndClearsDiscardStatus() {
        game.getDiscardActionCards().put("mb1", 117);
        game.getDiscardACStatus().put("mb1", ACStatus.garbozia);
        game.getPlayedActionCards().add("mb1");

        place("117", "bottom");

        assertThat(game.getActionCards()).containsExactly("sh1", "mb1");
        assertThat(game.getDiscardActionCards()).isEmpty();
        assertThat(game.getDiscardACStatus()).isEmpty();
        assertThat(game.getPlayedActionCards()).isEmpty();
    }

    @Test
    void rejectsANumberSharedByTheHandAndDiscard() {
        holder.getActionCards().put("mb1", 117);
        game.getDiscardActionCards().put("sabo1", 117);

        place("117", "top");

        assertThat(game.getActionCards()).containsExactly("sh1");
        assertThat(holder.getActionCards()).containsEntry("mb1", 117);
        assertThat(game.getDiscardActionCards()).containsEntry("sabo1", 117);
    }

    @Test
    void anUnplayedDiscardIsHiddenFromOtherPlayersInFog() {
        game.setFowMode(true);
        game.setFowOption(FOWOption.HIDE_AC_DISCARD, true);
        game.getDiscardActionCards().put("mb1", 117);
        User user = mock(User.class);
        when(user.getId()).thenReturn(holder.getUserID());
        when(event.getUser()).thenReturn(user);

        place("117", "top");

        assertThat(game.getActionCards()).containsExactly("sh1");
        assertThat(game.getDiscardActionCards()).containsEntry("mb1", 117);
    }

    @Test
    void stillPlacesCardsByAlias() {
        game.getActionCards().add("mb1");

        place("sh1", "bottom");

        assertThat(game.getActionCards()).containsExactly("mb1", "sh1");
    }

    @ParameterizedTest
    @ValueSource(strings = {"117", "(117)", "(117", "()", "unknown_alias", "", "2147483648"})
    void invalidInputLeavesTheDeckAloneAndDoesNotLogAnError(String input) {
        try (var logger = mockStatic(BotLogger.class)) {
            place(input, "top");

            assertThat(game.getActionCards()).containsExactly("sh1");
            logger.verifyNoInteractions();
        }
    }

    private void place(String cardId, String position) {
        when(event.getOption(eq("card_id"), isNull(), any())).thenReturn(cardId);
        when(event.getOption(eq("position"), isNull(), any())).thenReturn(position);
        try (var messages = mockStatic(MessageHelper.class)) {
            command.execute(event);
        }
    }
}
