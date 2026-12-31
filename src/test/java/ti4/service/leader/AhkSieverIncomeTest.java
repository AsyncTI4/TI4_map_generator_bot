package ti4.service.leader;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelperStats;
import ti4.message.MessageHelper;
import ti4.service.combat.StartCombatService;
import ti4.service.emoji.ColorEmojis;
import ti4.testUtils.BaseTi4Test;

class AhkSieverIncomeTest extends BaseTi4Test {

    private final ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);
    private Game game;
    private Player crimson;
    private Tile tile;
    private MockedStatic<MessageHelper> messages;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("ahk-siever-test");
        crimson = game.addPlayer("200000000000000001", "Crimson");
        crimson.setFaction("crimson");
        crimson.setColor("red");
        crimson.setCommoditiesBase(3);
        crimson.addLeader("crimsoncommander");
        crimson.unsafeGetLeader("crimsoncommander").setLocked(false);
        tile = new Tile("26", "304");
        game.setTile(tile);
        messages = mockStatic(MessageHelper.class);
    }

    @AfterEach
    void tearDown() {
        messages.close();
    }

    @Test
    void gainsAndConversionsFromTheCombatButtonsAreTotalled() {
        crimson.setCommodities(0);

        pressGain(offeredButtonId("gainComms_"));
        pressGain(offeredButtonId("gainComms_"));
        pressConvert(offeredButtonId("convertComms_"));

        assertTotals(2, 1);
        assertThat(crimson.getTg()).isEqualTo(1);
        messages.verify(() -> MessageHelper.sendMessageToChannel(
                any(), contains("has gained 2 commodities and converted 1 commodity to trade goods with Ahk Siever")));
    }

    @Test
    void conversionsAreLeftOutUntilThereAreSome() {
        AhkSieverIncome.recordGained(crimson, 2);

        assertThat(AhkSieverIncome.totalNote(game, crimson))
                .contains("has gained 2 commodities with Ahk Siever.")
                .doesNotContain("converted");
    }

    @Test
    void totalShowsTheColorInsteadOfTheFactionInFog() {
        AhkSieverIncome.recordGained(crimson, 2);
        String factionEmoji = crimson.getFactionEmoji();
        assertThat(AhkSieverIncome.totalNote(game, crimson)).contains(factionEmoji);

        game.setFowMode(true);

        assertThat(AhkSieverIncome.totalNote(game, crimson))
                .contains(ColorEmojis.getColorEmoji("red").toString())
                .doesNotContain(factionEmoji);
    }

    @Test
    void pressesThatPayNothingAreNotCounted() {
        crimson.setCommodities(crimson.getCommoditiesTotal());
        pressGain(offeredButtonId("gainComms_"));
        crimson.setCommodities(0);
        pressConvert(offeredButtonId("convertComms_"));

        assertTotals(0, 0);
    }

    // The same handlers serve every other gain/convert button in the game, with or without a system position.
    @Test
    void otherCommodityButtonsAreNotCounted() {
        crimson.setCommodities(0);

        pressGain("gainComms_1");
        pressGain("gainComms_1_stay");
        pressConvert("convertComms_1_304");

        assertTotals(0, 0);
        assertThat(crimson.getTg()).isEqualTo(1);
    }

    private void assertTotals(int gained, int converted) {
        assertThat(crimson.getAhkSieverCommoditiesGained()).isEqualTo(gained);
        assertThat(crimson.getAhkSieverCommoditiesConverted()).isEqualTo(converted);
    }

    private void pressGain(String buttonId) {
        ButtonHelperStats.gainCommsButton(event, game, crimson, buttonId);
    }

    private void pressConvert(String buttonId) {
        ButtonHelperStats.convertCommButton(event, game, crimson, buttonId);
    }

    @SuppressWarnings("unchecked")
    private String offeredButtonId(String prefix) {
        messages.clearInvocations();
        StartCombatService.offerRedGhostCommanderButtons(crimson, game, tile);
        ArgumentCaptor<List<Button>> buttons = ArgumentCaptor.forClass(List.class);
        messages.verify(() -> MessageHelper.sendMessageToChannelWithButtons(any(), any(), buttons.capture()));
        // The router strips the faction checker before the handler sees the id.
        return buttons.getValue().stream()
                .map(button -> button.getCustomId().replace(crimson.factionButtonChecker(), ""))
                .filter(id -> id.startsWith(prefix))
                .findFirst()
                .orElseThrow();
    }
}
