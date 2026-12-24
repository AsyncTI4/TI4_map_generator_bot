package ti4.service.transaction;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import ti4.discord.interactions.buttons.handlers.faction.base.yssaril.YssarilButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.service.transaction.CardSendTracker.Progress;
import ti4.testUtils.BaseTi4Test;

class CardSendTrackerTest extends BaseTi4Test {
    private static final CardSendTracker FINISHING_HERO = new CardSendTracker(
            "heroCardsSample_",
            Msg.of("faction.heroCards.status"),
            Msg.of("faction.heroCards.finished").with("faction", "Sample"));
    private static final CardSendTracker NO_COMPLETION =
            new CardSendTracker("concordPendingSenders_", Msg.of("homebrew.concord.status"), Msg.EMPTY);

    private static Stream<CardSendTracker> heroTrackers() {
        return Stream.of(FINISHING_HERO, YssarilButtonHandler.HERO_TRACKER);
    }

    @Test
    void simultaneousEffectsKeepIndependentProgressForTheSameRecipient() {
        Game game = new Game();
        Player owner = seat(game, "sol", "blue");
        Player sender = seat(game, "arborec", "green");
        String pending = new Progress("", List.of("arborec"), List.of()).encode();
        game.setStoredValue("heroCardsSample_sol", pending);
        game.setStoredValue("heroCardsYssaril_sol", pending);
        game.setStoredValue("concordPendingSenders_sol", pending);
        assertThat(FINISHING_HERO.sent(game, owner, sender)).isTrue();
        assertThat(game.getStoredValue(YssarilButtonHandler.HERO_TRACKER.key(owner)))
                .isEqualTo(pending);
        assertThat(game.getStoredValue(NO_COMPLETION.key(owner))).isEqualTo(pending);
    }

    @ParameterizedTest
    @MethodSource("heroTrackers")
    void onlyEligibleSendersCountOnceAndProgressSurvivesStorage(CardSendTracker hero) {
        Game game = new Game();
        Player owner = seat(game, "naalu", "blue");
        Player first = seat(game, "sol", "red");
        Player second = seat(game, "arborec", "green");
        Progress progress = new Progress("", List.of("sol", "arborec"), List.of());
        assertThat(hero.status(game, progress)).startsWith("**Sent a card: —**\n**Have not sent a card: ");
        game.setStoredValue(hero.key(owner), progress.encode());
        hero.sent(game, owner, owner);
        hero.sent(game, owner, first);
        hero.sent(game, owner, first);
        Progress updated = Progress.parse(game.getStoredValue(hero.key(owner)));
        assertThat(updated.pending()).containsExactly("arborec");
        assertThat(updated.sent()).containsExactly("sol");
        assertThat(hero.status(game, updated))
                .contains(
                        "**Sent a card: " + first.getFactionEmoji() + "sol**",
                        "**Have not sent a card: " + second.getFactionEmoji() + "arborec**");
        game.setFowMode(true);
        assertThat(hero.status(game, updated))
                .doesNotContain("arborec", "sol")
                .contains(first.getFactionEmojiOrColor());
        game.setFowMode(false);
        assertThat(updated.record("arborec")).isTrue();
        assertThat(hero.status(game, updated))
                .endsWith(hero.completion().build(game))
                .doesNotContain("<@");
        hero.sent(game, owner, second);
        assertThat(game.getStoredValue(hero.key(owner))).isEmpty();
        hero.sent(game, owner, second);
        assertThat(game.getStoredValue(hero.key(owner))).isEmpty();
    }

    @Test
    void yssarilHeroStaysOpenAfterTheLastOffer() {
        Game game = new Game();
        seat(game, "sol", "red");
        Progress allOffered = new Progress("", List.of(), List.of("sol"));
        assertThat(YssarilButtonHandler.HERO_TRACKER.status(game, allOffered))
                .endsWith("All offers are in. The Yssaril player can take or reject each offered card.")
                .doesNotContain("finished");
    }

    @Test
    void concordFinishesCollectionOnlyOnceAndKeepsTheReturnStepOpen() {
        Game game = new Game();
        Player owner = seat(game, "naalu", "blue");
        Player first = seat(game, "sol", "red");
        Player second = seat(game, "arborec", "green");
        var tracker = NO_COMPLETION;
        String key = tracker.key(owner);
        game.setStoredValue(key, new Progress("", List.of("sol", "arborec"), List.of()).encode());
        assertThat(tracker.sent(game, owner, owner)).isFalse();
        assertThat(tracker.sent(game, owner, first)).isFalse();
        assertThat(tracker.sent(game, owner, first)).isFalse();
        Progress progress = Progress.parse(game.getStoredValue(key));
        assertThat(tracker.status(game, progress))
                .contains("_Concord_", "Sent a promissory note: " + first.getFactionEmoji() + "sol")
                .contains("Have not sent a promissory note: " + second.getFactionEmoji() + "arborec");
        game.setFowMode(true);
        assertThat(tracker.status(game, progress)).doesNotContain("arborec", "sol", "<@");
        assertThat(tracker.sent(game, owner, second)).isTrue();
        assertThat(game.getStoredValue(key)).isEmpty();
        assertThat(tracker.sent(game, owner, second)).isFalse();
        progress.record("arborec");
        assertThat(tracker.status(game, progress)).endsWith("Have not sent a promissory note: —**");
    }

    @Test
    void concordResumesExistingGamesWithoutATrackerMessage() {
        Game game = new Game();
        Player owner = seat(game, "naalu", "blue");
        game.setStoredValue("concordPendingSenders_naalu", "sol,arborec");
        assertThat(NO_COMPLETION.sent(game, owner, seat(game, "sol", "red"))).isFalse();
        assertThat(NO_COMPLETION.sent(game, owner, seat(game, "arborec", "green")))
                .isTrue();
        assertThat(game.getStoredValue("concordPendingSenders_naalu")).isEmpty();
    }

    private static Player seat(Game game, String faction, String color) {
        var player = new Player(faction, faction, game);
        player.setFaction(faction);
        player.setColor(color);
        game.getPlayers().put(faction, player);
        return player;
    }
}
