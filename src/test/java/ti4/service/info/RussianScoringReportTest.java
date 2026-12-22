package ti4.service.info;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.testUtils.BaseTi4Test;

class RussianScoringReportTest extends BaseTi4Test {
    @Test
    void progressUsesTheTranslatedObjectiveNameAndRules() {
        Game game = new Game();
        game.newGameSetup();
        game.setLanguage("ru");
        assertThat(ListPlayerInfoService.representScoring(game, "amass_wealth", 0))
                .contains("Накопите Богатство", "Потратьте 3 влияния, 3 ресурса и 3 товара.")
                .doesNotContain("Spend 3 influence");
        game.setLanguage("en");
        assertThat(ListPlayerInfoService.representScoring(game, "amass_wealth", 0))
                .contains("Amass Wealth", "Spend 3 influence, 3 resources, and 3 trade goods.");
    }

    @Test
    void pointTotalsAndHeadingsUseGameLanguage() {
        Game game = new Game();
        game.newGameSetup();
        game.setName("score-info");
        game.getRevealedPublicObjectives().put("corner", 1);
        game.setLanguage("ru");
        assertThat(ListPlayerInfoService.scoringReport(game, true, "both"))
                .contains("### Общие цели", "(1 ПО)", "### Выполненные секретные цели", "## Всего победных очков")
                .doesNotContain("Total Victory Points");
        game.setLanguage("en");
        assertThat(ListPlayerInfoService.scoringReport(game, true, "both"))
                .contains(
                        "### Public Objectives",
                        "(1 VP)",
                        "### Scored Secret Objective Count",
                        "## Total Victory Points");
    }
}
