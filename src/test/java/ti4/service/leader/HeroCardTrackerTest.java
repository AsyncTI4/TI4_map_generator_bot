package ti4.service.leader;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import ti4.game.Game;
import ti4.game.Player;
import ti4.service.leader.HeroCardTracker.Progress;
import ti4.testUtils.BaseTi4Test;

class HeroCardTrackerTest extends BaseTi4Test {
    @ParameterizedTest
    @EnumSource(HeroCardTracker.class)
    void onlyEligibleSendersCountOnceAndProgressSurvivesStorage(HeroCardTracker hero) {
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
                .endsWith("hero has finished resolving.")
                .doesNotContain("<@");
        hero.sent(game, owner, second);
        assertThat(game.getStoredValue(hero.key(owner))).isEmpty();
        hero.sent(game, owner, second);
        assertThat(game.getStoredValue(hero.key(owner))).isEmpty();
    }

    private static Player seat(Game game, String faction, String color) {
        var player = new Player(faction, faction, game);
        player.setFaction(faction);
        player.setColor(color);
        game.getPlayers().put(faction, player);
        return player;
    }
}
