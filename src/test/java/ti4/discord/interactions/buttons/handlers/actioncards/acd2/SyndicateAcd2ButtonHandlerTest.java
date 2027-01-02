package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class SyndicateAcd2ButtonHandlerTest extends BaseTi4Test {

    private Game game;
    private Player yssaril;
    private Player sol;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("syndicate-test");
        yssaril = addPlayer("yssaril-id", "yssaril", "green");
        yssaril.addAbility("scheming");
        sol = addPlayer("sol-id", "sol", "navy");
        game.setActionCards(new ArrayList<>(List.of("amendment", "cache", "pivot", "ubiquity")));
    }

    @Test
    void yssarilDrawsAnExtraCardAndIsAskedToDiscard() {
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class);
                MockedStatic<ButtonHelper> buttons = mockStatic(ButtonHelper.class)) {
            reveal();
            assign("yssaril", "amendment");

            // "amendment" and "cache" were revealed, so the extra card is the next one in the deck.
            assertThat(yssaril.getActionCards()).containsOnlyKeys("amendment", "pivot");
            assertThat(game.getActionCards()).containsExactly("ubiquity");
            messages.verify(() -> MessageHelper.sendMessageToChannelWithButtons(
                    any(),
                    argThat((Msg msg) -> "ac.discard.scheming".equals(msg.key())),
                    any(SupportedLanguage.class),
                    anyList()));
        }
    }

    @Test
    void otherPlayersGetOnlyTheirAssignedCard() {
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class);
                MockedStatic<ButtonHelper> buttons = mockStatic(ButtonHelper.class)) {
            reveal();
            assign("sol", "cache");

            assertThat(sol.getActionCards()).containsOnlyKeys("cache");
            assertThat(game.getActionCards()).containsExactly("pivot", "ubiquity");
            messages.verify(
                    () -> MessageHelper.sendMessageToChannelWithButtons(
                            any(),
                            argThat((Msg msg) -> "ac.discard.scheming".equals(msg.key())),
                            any(SupportedLanguage.class),
                            anyList()),
                    never());
        }
    }

    private void reveal() {
        SyndicateAcd2ButtonHandler.resolveSyndicate(sol, game, mock(ButtonInteractionEvent.class));
    }

    private void assign(String faction, String cardId) {
        SyndicateAcd2ButtonHandler.resolveSyndicateAssign(
                sol, game, mock(ButtonInteractionEvent.class), "syndicateAssign_" + faction + "_" + cardId);
    }

    private Player addPlayer(String userId, String faction, String color) {
        Player player = game.addPlayer(userId, faction);
        player.setFaction(faction);
        player.setColor(color);
        return player;
    }
}
