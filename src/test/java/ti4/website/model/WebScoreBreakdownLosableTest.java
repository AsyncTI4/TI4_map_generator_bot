package ti4.website.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.testUtils.BaseTi4Test;

class WebScoreBreakdownLosableTest extends BaseTi4Test {

    @Test
    void politicalCensurePointIsLosable() {
        Game game = new Game();
        game.setName("pbd1");
        var player = game.addPlayer("u1", "one");
        game.scorePublicObjective("u1", game.addCustomPO("Political Censure", 1));
        game.scorePublicObjective("u1", game.addCustomPO("Mutiny 2", 1));
        game.scorePublicObjective("u1", game.addCustomPO("Seed of an Empire", 1));

        var entries = WebScoreBreakdown.fromPlayer(player, game, null).getEntries().stream()
                .filter(entry -> entry.getType() == WebScoreBreakdown.EntryType.AGENDA)
                .toList();

        assertThat(entries)
                .filteredOn(WebScoreBreakdown.ScoreBreakdownEntry::isLosable)
                .extracting(WebScoreBreakdown.ScoreBreakdownEntry::getDescription)
                .containsExactlyInAnyOrder("Political Censure");
    }

    @Test
    void mutinyAndSeedOfAnEmpirePointsAreNotLosable() {
        Game game = new Game();
        game.setName("pbd1");
        var player = game.addPlayer("u1", "one");
        game.scorePublicObjective("u1", game.addCustomPO("Political Censure", 1));
        game.scorePublicObjective("u1", game.addCustomPO("Mutiny 2", 1));
        game.scorePublicObjective("u1", game.addCustomPO("Seed of an Empire", 1));

        var entries = WebScoreBreakdown.fromPlayer(player, game, null).getEntries().stream()
                .filter(entry -> entry.getType() == WebScoreBreakdown.EntryType.AGENDA)
                .toList();

        assertThat(entries)
                .filteredOn(WebScoreBreakdown.ScoreBreakdownEntry::isLosable, false)
                .extracting(WebScoreBreakdown.ScoreBreakdownEntry::getDescription)
                .containsExactlyInAnyOrder("Mutiny 2", "Seed of an Empire");
    }
}
