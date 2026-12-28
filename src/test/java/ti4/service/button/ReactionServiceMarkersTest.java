package ti4.service.button;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.GameMessage;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.service.fow.GMService;
import ti4.testUtils.BaseTi4Test;

class ReactionServiceMarkersTest extends BaseTi4Test {

    @Test
    void sabotageWindowCardComesFromTheStoredActionCardId() {
        GameMessage window = new GameMessage("1", GameMessageType.ACTION_CARD, 0L, "sabo1");

        assertThat(ReactionService.sabotageWindowCardName(window, "", SupportedLanguage.EN))
                .isEqualTo("Sabotage");
    }

    @Test
    void storedActionCardIdWinsOverTranslatedWindowText() {
        GameMessage window = new GameMessage("1", GameMessageType.ACTION_CARD, 0L, "sabo1");
        // A Russian window message has no English "card _X_" phrase for the legacy pattern to find.
        String russianContent = "Игрок разыграл карту действия «Sabotage».";

        assertThat(ReactionService.sabotageWindowCardName(window, russianContent, SupportedLanguage.EN))
                .isEqualTo("Sabotage");
    }

    @Test
    void legacyWindowWithoutStoredIdFallsBackToTheEnglishText() {
        GameMessage legacyWindow = new GameMessage("1", GameMessageType.ACTION_CARD, 0L);
        String content = "@game, Bob played the action card _Sabotage_.";

        assertThat(ReactionService.sabotageWindowCardName(legacyWindow, content, SupportedLanguage.EN))
                .isEqualTo("Sabotage");
        assertThat(ReactionService.sabotageWindowCardName(null, content, SupportedLanguage.EN))
                .isEqualTo("Sabotage");
    }

    @Test
    void windowWithoutAnyCardGivesNoCardName() {
        assertThat(ReactionService.sabotageWindowCardName(null, "No card here.", SupportedLanguage.EN))
                .isNull();
    }

    @Test
    void englishNoSabotageReplyKeepsTheOldWording() {
        // Before this change the reply was "to " + the text after "card " in the window message: "_Sabotage_."
        String rendered = Texts.getBean()
                .build(Msg.of("ac.sabotage.allNoSabotageTo").with("card", "Sabotage"), SupportedLanguage.EN);

        assertThat(rendered).isEqualTo("All players have indicated \"No Sabotage\" to _Sabotage_.");
    }

    @Test
    void statusDoneReactionMarksFogStatusDoneWhateverTheText() {
        Game game = fogGame();
        Player player = game.getPlayer("u1");

        try (MockedStatic<MessageHelper> ignoredMessages = mockStatic(MessageHelper.class);
                MockedStatic<GMService> ignoredGm = mockStatic(GMService.class)) {
            ReactionService.addStatusDoneReaction(null, game, player, "готов к фазе стратегии.");
        }

        assertThat(ReactionService.isFowStatusDone(game, player)).isTrue();
    }

    @Test
    void ordinaryReactionNoLongerMarksStatusDoneFromItsText() {
        Game game = fogGame();
        Player player = game.getPlayer("u1");

        try (MockedStatic<MessageHelper> ignoredMessages = mockStatic(MessageHelper.class);
                MockedStatic<GMService> ignoredGm = mockStatic(GMService.class)) {
            ReactionService.addReaction(null, game, player, false, false, "is ready for strategy phase.", null);
        }

        assertThat(ReactionService.isFowStatusDone(game, player)).isFalse();
    }

    private static Game fogGame() {
        Game game = new Game();
        game.setName("pbd1");
        game.setFowMode(true);
        Player player = game.addPlayer("u1", "one");
        player.setFaction(game, "sol");
        player.setColor("red");
        return game;
    }
}
