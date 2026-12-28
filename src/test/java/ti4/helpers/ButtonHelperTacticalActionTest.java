package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.settings.users.UserSettings;
import ti4.settings.users.UserSettingsManager;
import ti4.testUtils.BaseTi4Test;
import ti4.testUtils.TestTable;

/** The system menu a tactical action opens with, for a player who prefers menus by distance. */
class ButtonHelperTacticalActionTest extends BaseTi4Test {

    private TestTable test;
    private Tile home;

    @BeforeEach
    void setUp() {
        test = new TestTable();
        home = test.nekroHome();
        test.units(home, "space", test.nekro, UnitType.Carrier, 1);
    }

    @Test
    void offersSystemsByDistanceFromUnlockedUnits() {
        assertThat(openingMenu()).anyMatch(id -> id.startsWith("getTilesThisFarAway_"));
    }

    // Distances are measured from the systems whose units can still move. With a token in every one of them there is
    // nothing to measure from, and the distance menu had no systems at all. Warfare still allows an action there.
    @Test
    void offersRingsWhenEverySystemWithUnitsIsLocked() {
        home.addCC(Mapper.getCCID(test.nekro.getColor()));
        test.game.setWarfareAction(true);

        assertThat(openingMenu())
                .noneMatch(id -> id.startsWith("getTilesThisFarAway_"))
                .anyMatch(id -> id.endsWith("ring_3"));
        assertThat(ButtonHelper.getTileInARing(test.nekro, test.game, "ring_3"))
                .anyMatch(button -> button.getCustomId().endsWith("ringTile_" + TestTable.HOME));
    }

    private List<String> openingMenu() {
        UserSettings settings = mock(UserSettings.class);
        when(settings.isPrefersDistanceBasedTacticalActions()).thenReturn(true);
        List<String> ids = new ArrayList<>();
        try (MockedStatic<UserSettingsManager> users = mockStatic(UserSettingsManager.class);
                MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            users.when(() -> UserSettingsManager.get(anyString())).thenReturn(settings);
            messages.when(() -> MessageHelper.sendMessageToChannelWithButtons(any(), anyString(), anyList()))
                    .thenAnswer(call -> {
                        List<Button> buttons = call.getArgument(2);
                        buttons.forEach(button -> ids.add(button.getCustomId()));
                        return null;
                    });
            ButtonHelperTacticalAction.beginTacticalAction(test.game, test.nekro);
        }
        return ids;
    }
}
