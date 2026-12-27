package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.i18n.Arg;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.spring.service.persistence.EarnedTitle;
import ti4.spring.service.title.PlayerTitleService;
import ti4.testUtils.BaseTi4Test;

class RussianPlayerTitleTest extends BaseTi4Test {
    @Test
    void titlesRetainTheirStoredIdentifiersAcrossLanguages() {
        Game game = new Game();
        game.setName("title-test");
        game.setLanguage("ru");
        assertThat(PlayerTitleHelper.titleLabel(game, "A Good Ally")).isEqualTo("Надёжный союзник");
        assertThat(PlayerTitleHelper.titleLabel(game, "Retired title")).isEqualTo("Retired title");
        game.setLanguage("en");
        assertThat(PlayerTitleHelper.titleLabel(game, "A Good Ally")).isEqualTo("A Good Ally");
    }

    @Test
    void earnedTitlesAreListedInTheRequestedLanguage() {
        PlayerTitleService titles = mock(PlayerTitleService.class);
        when(titles.getEndedGameTitles("1"))
                .thenReturn(List.of(
                        new EarnedTitle("A Good Ally", "pbd1"),
                        new EarnedTitle("A Good Ally", "pbd2"),
                        // Spice Bringer can no longer be given, but players still hold it.
                        new EarnedTitle("Spice Bringer", "pbd1")));
        try (MockedStatic<PlayerTitleService> service = mockStatic(PlayerTitleService.class)) {
            service.when(PlayerTitleService::getBean).thenReturn(titles);

            assertThat(TitlesHelper.getPlayerTitles("1", "Nerazim", false, SupportedLanguage.RU))
                    .contains("""
                            **__Титулы игрока Nerazim__**
                            ` 1.`**Надёжный союзник** x2
                            ` 2.`**Добытчик пряностей** x1
                            """);
            assertThat(TitlesHelper.getPlayerTitles("1", "Nerazim", false, SupportedLanguage.EN))
                    .contains("""
                            **__Nerazim's Titles__**
                            ` 1.`**A Good Ally** x2
                            ` 2.`**Spice Bringer** x1
                            """);
            assertThat(TitlesHelper.getPlayerTitles("2", "Tito", false, SupportedLanguage.RU))
                    .isEmpty();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"setup.playerSetup.setDestroyerMax12Due", "setup.frankenAbility.setDestroyerMax12Due"})
    void setupMessagesNameTheAbilityInTheGameLanguage(String key) {
        Msg message = Msg.of(key)
                .with("ability", Arg.model(ModelType.ABILITY, "private_fleet"))
                .with("player", "Nerazim");
        assertThat(message.build(SupportedLanguage.RU)).contains("**Частный Флот**");
        assertThat(message.build(SupportedLanguage.EN)).contains("**Private Fleet**");
    }

    @Test
    void rollCostsUseTheRussianResourceForms() {
        Msg cost = Msg.of("faction.deorbitBarrage.payOtherRolledDice");
        assertThat(Texts.getBean().build(cost.with("count", 1), SupportedLanguage.RU))
                .contains("1 ресурс ");
        assertThat(Texts.getBean().build(cost.with("count", 3), SupportedLanguage.RU))
                .contains("3 ресурса ");
        assertThat(Texts.getBean().build(cost.with("count", 11), SupportedLanguage.RU))
                .contains("11 ресурсов ");
    }
}
