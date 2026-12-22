package ti4.image.map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.model.Mapper;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.testUtils.BaseTi4Test;

class LocalizedObjectiveTest extends BaseTi4Test {

    @Test
    void mapOnlyDisplaysTheObjectiveNameWhenTheGameShowsIt() {
        Game game = new Game();
        game.getRevealedPublicObjectives().put("corner", 4);
        var revealed = new Objective("corner", Objective.Type.Stage1, 1, true, List.of(), List.of());
        var hidden = new Objective("corner", Objective.Type.Stage1, 1, false, List.of(), List.of());
        try (var lang = mockStatic(Lang.class, CALLS_REAL_METHODS)) {
            lang.when(() -> Lang.of(game)).thenReturn(SupportedLanguage.RU);
            assertThat(revealed.getDisplayText(game)).isEqualTo("(4) Монополизируйте Рынок - 1 VP");
            assertThat(hidden.getDisplayText(game)).isEqualTo("(1) <Unrevealed> - 1 VP");
        }
    }

    @Test
    void objectiveViewsUseTheSheetNamesAndRulesAndKeepIds() {
        var publicObjective = Mapper.getPublicObjective("corner");
        var russian = publicObjective.getRepresentationEmbed(true, SupportedLanguage.RU);
        var english = publicObjective.getRepresentationEmbed(true);
        assertThat(russian.getTitle()).contains("Монополизируйте Рынок");
        assertThat(russian.getDescription()).isEqualTo(publicObjective.localizedText(SupportedLanguage.RU));
        assertThat(russian.getDescription()).isNotEqualTo(english.getDescription());
        assertThat(russian.getFooter().getText())
                .isEqualTo(english.getFooter().getText().replace("Source: ", "Источник: "));

        var secret = Mapper.getSecretObjective("ans");
        assertThat(secret.getRepresentationEmbed(SupportedLanguage.RU).getTitle())
                .contains("Разработайте Новые Стратегии");
        assertThat(SecretObjectiveInfoService.getSecretObjectiveRepresentation("ans", SupportedLanguage.RU))
                .contains("Разработайте Новые Стратегии", secret.localizedText(SupportedLanguage.RU))
                .doesNotContain(secret.getText());
    }
}
