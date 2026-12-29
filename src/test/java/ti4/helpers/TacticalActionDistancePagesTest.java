package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Player;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;
import ti4.testUtils.TestTable;

// Systems in a line, 101 - 201 - 301 - 401, with the player's ship in 101. An enemy ship on the way cuts off what is
// behind it; the systems behind can still be activated, and are listed on the "far away" page (distance 100).
class TacticalActionDistancePagesTest extends BaseTi4Test {

    private static final String FAR_AWAY = "getTilesThisFarAway_100";

    private TestTable test;
    private Player player;
    private Player enemy;

    @BeforeEach
    void setUp() {
        test = new TestTable();
        player = test.addSeat("7100000555555557", "mentak", "red");
        enemy = test.addSeat("7100000555555558", "sol", "blue");
        test.place("26", "101");
        test.place("46", "201");
        test.place("47", "301");
        test.place("48", "401");
        cruiser(player, "101");
    }

    @Test
    void theLastReachablePageLinksToTheFarAwaySystems() {
        cruiser(enemy, "301");

        assertThat(page(1)).doesNotContain(FAR_AWAY);
        assertThat(page(2)).contains("ringTile_301", FAR_AWAY);
        assertThat(page(100)).contains("ringTile_401");
    }

    @Test
    void anEnemyNextDoorLeavesTheFarAwayPageOneStepAway() {
        cruiser(enemy, "201");

        assertThat(page(1)).contains("ringTile_201", FAR_AWAY);
    }

    @Test
    void thereIsNoFarAwayPageWhenEverySystemCanBeReached() {
        assertThat(page(2)).contains("getTilesThisFarAway_3").doesNotContain(FAR_AWAY);
        assertThat(page(3)).contains("ringTile_401").doesNotContain(FAR_AWAY);
    }

    private void cruiser(Player owner, String position) {
        test.units(test.game.getTileByPosition(position), "space", owner, UnitType.Cruiser, 1);
    }

    private List<String> page(int distance) {
        List<String> ids = new ArrayList<>();
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class);
                MockedStatic<ButtonHelper> buttons = mockStatic(ButtonHelper.class, CALLS_REAL_METHODS)) {
            buttons.when(() -> ButtonHelper.deleteMessage(any())).thenAnswer(ignored -> null);
            messages.when(() -> MessageHelper.sendMessageToChannelWithButtons(any(), anyString(), anyList()))
                    .thenAnswer(sent -> {
                        List<Button> sentButtons = sent.getArgument(2);
                        sentButtons.forEach(button -> ids.add(button.getCustomId()));
                        return null;
                    });
            ButtonHelperTacticalAction.getTilesThisFarAway(
                    player, test.game, mock(ButtonInteractionEvent.class), "getTilesThisFarAway_" + distance);
        }
        return ids;
    }
}
