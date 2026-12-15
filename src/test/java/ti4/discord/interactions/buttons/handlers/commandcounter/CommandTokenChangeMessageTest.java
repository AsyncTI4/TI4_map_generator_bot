package ti4.discord.interactions.buttons.handlers.commandcounter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;

class CommandTokenChangeMessageTest {

    // Exactly what CommandCounterButtonHandler edits a gain/lose message into.
    private static final String EDITED_TEXT = "@sol command tokens have gone from 3/3/2 -> 4/3/3. Net gain of: 2.";

    @Test
    void recordRoundTripsTheOriginalTokensForTheSameMessage() {
        String record = CommandTokenChangeMessage.record("123", "3/3/2");

        assertThat(CommandTokenChangeMessage.fromRecord(record, "123"))
                .contains(new CommandTokenChangeMessage.Change("3/3/2", true));
    }

    @Test
    void recordForAnotherMessageIsIgnored() {
        String record = CommandTokenChangeMessage.record("123", "3/3/2");

        assertThat(CommandTokenChangeMessage.fromRecord(record, "12")).isEmpty();
        assertThat(CommandTokenChangeMessage.fromRecord(record, "456")).isEmpty();
        assertThat(CommandTokenChangeMessage.fromRecord("", "123")).isEmpty();
    }

    @Test
    void recordKeepsAnEmptyOriginalLikeTheTextDid() {
        // A missing originalCCsFor value edits the text to "have gone from  -> ..."; the legacy parse yields "".
        assertThat(CommandTokenChangeMessage.fromRecord(CommandTokenChangeMessage.record("9", ""), "9"))
                .contains(new CommandTokenChangeMessage.Change("", true));
        assertThat(CommandTokenChangeMessage.legacyFromMessageText(
                        "x command tokens have gone from  -> 1/1/1. Net gain of: 0."))
                .contains(new CommandTokenChangeMessage.Change("", true));
    }

    @Test
    void legacyTextStillParsesForMessagesEditedBeforeTheRecordExisted() {
        assertThat(CommandTokenChangeMessage.legacyFromMessageText(EDITED_TEXT))
                .contains(new CommandTokenChangeMessage.Change("3/3/2", true));
    }

    @Test
    void legacyTextWithoutNetGainKeepsTheNetGainFlagOff() {
        assertThat(CommandTokenChangeMessage.legacyFromMessageText("x command tokens have gone from 3/3/2 -> 3/3/2."))
                .contains(new CommandTokenChangeMessage.Change("3/3/2", false));
    }

    @Test
    void untouchedPromptIsNotAChange() {
        assertThat(CommandTokenChangeMessage.legacyFromMessageText(
                        "Please gain 1 command token. Your current command tokens are 3/3/2."))
                .isEmpty();
        assertThat(CommandTokenChangeMessage.legacyFromMessageText(null)).isEmpty();
    }

    @Test
    void legacyParseFailsTheSameWayAsBeforeWhenThePhraseHasNoTrailingSpace() {
        // The old handler threw here too; the fallback keeps that exact behaviour.
        assertThatThrownBy(() -> CommandTokenChangeMessage.legacyFromMessageText("command tokens have gone from"))
                .isInstanceOf(StringIndexOutOfBoundsException.class);
    }

    @Test
    void findPrefersTheRecordAndConsumesIt() {
        Game game = game();
        Player player = player(game);
        CommandTokenChangeMessage.remember(game, player, "123", "2/2/2");

        // The record wins even if the visible text says something else (e.g. a translated message).
        assertThat(CommandTokenChangeMessage.find(game, player, "123", "текст без английской фразы"))
                .contains(new CommandTokenChangeMessage.Change("2/2/2", true));
        assertThat(game.getStoredValue("ccChangeMessageForsol")).isEmpty();
    }

    @Test
    void findFallsBackToTheTextForAnUnrecordedMessage() {
        Game game = game();
        Player player = player(game);
        CommandTokenChangeMessage.remember(game, player, "999", "2/2/2");

        assertThat(CommandTokenChangeMessage.find(game, player, "123", EDITED_TEXT))
                .contains(new CommandTokenChangeMessage.Change("3/3/2", true));
        assertThat(game.getStoredValue("ccChangeMessageForsol")).isEqualTo("999_2/2/2");
    }

    @Test
    void translatedChangesKeepTheOriginalDistributionForConfirmation() {
        Game game = game();
        game.setLanguage("ru");
        Player player = org.mockito.Mockito.mock(Player.class);
        org.mockito.Mockito.when(player.getFaction()).thenReturn("sol");
        org.mockito.Mockito.when(player.getRepresentation()).thenReturn("@sol");
        org.mockito.Mockito.when(player.getCCRepresentation()).thenReturn("4/3/3");
        CommandTokenChangeMessage.remember(game, player, "123", "3/3/2");
        String text = CommandTokenChangeMessage.render(game, player, "3/3/2", 2);
        assertThat(text).contains("жетоны приказов: 3/3/2 → 4/3/3", "Изменение: 2.");
        assertThat(CommandTokenChangeMessage.find(game, player, "123", text))
                .contains(new CommandTokenChangeMessage.Change("3/3/2", true));
        game.setLanguage("en");
        assertThat(CommandTokenChangeMessage.render(game, player, "3/3/2", 2)).isEqualTo(EDITED_TEXT);
    }

    private static Game game() {
        Game game = new Game();
        game.setName("cctest");
        return game;
    }

    private static Player player(Game game) {
        Player player = new Player("sol-user", "sol", game);
        player.setFaction("sol");
        return player;
    }
}
