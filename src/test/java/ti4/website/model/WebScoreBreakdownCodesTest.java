package ti4.website.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;
import ti4.website.model.WebScoreBreakdown.EntryType;
import ti4.website.model.WebScoreBreakdown.ScoreBreakdownEntry;
import ti4.website.model.WebScoreBreakdown.ScoringOpportunity;

/** The website builds translated descriptions from these codes, so they must say what the English text says. */
class WebScoreBreakdownCodesTest extends BaseTi4Test {

    @Test
    void supportForTheThroneNamesItsColor() {
        Game game = new Game();
        game.setName("pbd1");
        Player player = game.addPlayer("u1", "one");
        player.setColor("blue");
        player.setFaction("sol");
        Player giver = game.addPlayer("u2", "two");
        giver.setColor("red");
        giver.setFaction("hacan");
        player.addPromissoryNoteToPlayArea("red_sftt");

        ScoreBreakdownEntry support = entryOfType(player, game, EntryType.SFTT);

        assertThat(support.getSupportColor()).isEqualTo("red");
        assertThat(support.getDescription()).isEqualTo("Support for the Throne (red)");
    }

    @Test
    void entriesWithoutAConditionCarryNoScoringOpportunities() {
        Game game = new Game();
        game.setName("pbd1");
        Player player = game.addPlayer("u1", "one");
        game.scorePublicObjective("u1", game.addCustomPO("Political Censure", 1));

        ScoreBreakdownEntry agenda = entryOfType(player, game, EntryType.AGENDA);

        assertThat(agenda.getScoringOpportunities()).isNull();
        assertThat(agenda.getSupportColor()).isNull();
    }

    @Test
    void imperialHolderCanScoreInTheStatusPhaseOrWithImperial() {
        Game game = new Game();
        game.setName("pbd1");
        Player player = game.addPlayer("u1", "one");
        player.setFaction("sol");
        player.setColor("blue");
        player.addSC(8);
        game.getRevealedPublicObjectives().put("expand_borders", 1);

        ScoreBreakdownEntry objective = entryOfType(player, game, EntryType.PO_1);

        assertThat(objective.getScoringOpportunities())
                .containsExactly(ScoringOpportunity.STATUS_PHASE, ScoringOpportunity.IMPERIAL);
        assertThat(objective.getDescription()).endsWith("(status phase or imperial)");
    }

    private static ScoreBreakdownEntry entryOfType(Player player, Game game, EntryType type) {
        return WebScoreBreakdown.fromPlayer(player, game, WebObjectives.fromGame(game)).getEntries().stream()
                .filter(entry -> entry.getType() == type)
                .findFirst()
                .orElseThrow();
    }
}
