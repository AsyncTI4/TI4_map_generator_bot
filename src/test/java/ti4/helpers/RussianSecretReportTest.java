package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class RussianSecretReportTest extends BaseTi4Test {
    @Test
    void phaseGroupingUsesCardDataInBothLanguages() {
        Game game = new Game();
        game.newGameSetup();
        game.setName("secret-report");
        var secrets = java.util.List.of("Action", "Status", "Agenda").stream()
                .map(phase -> Mapper.getSecretObjectives().entrySet().stream()
                        .filter(entry -> phase.equals(entry.getValue().getPhase()))
                        .findFirst()
                        .orElseThrow()
                        .getKey())
                .toList();
        game.setLanguage("ru");
        String report = SecretObjectiveHelper.unscoredReport(game, secrets);
        assertThat(report)
                .contains("Фаза действий", "Фаза статуса", "Фаза политики")
                .doesNotContain("Unscored", "Action Phase");
        for (String id : secrets) {
            assertThat(report).contains(Mapper.getSecretObjective(id).localizedName(Lang.of(game)));
        }
        game.setLanguage("en");
        assertThat(SecretObjectiveHelper.unscoredReport(game, secrets))
                .contains(
                        "Unscored Action Phase Secrets:",
                        "Unscored Status Phase Secrets:",
                        "Unscored Agenda Phase Secrets:");
    }
}
