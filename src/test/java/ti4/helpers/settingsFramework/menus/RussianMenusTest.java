package ti4.helpers.settingsFramework.menus;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.helpers.ButtonHelper;
import ti4.helpers.settingsFramework.settings.IntegerRangeSetting;
import ti4.i18n.SupportedLanguage;
import ti4.service.option.TEOptionService;
import ti4.service.strategycard.PlayStrategyCardService;
import ti4.service.strategycard.StrategyCardSecondaryButtonService;
import ti4.testUtils.BaseTi4Test;
import tools.jackson.databind.json.JsonMapper;

class RussianMenusTest extends BaseTi4Test {
    private static Game game(String language) {
        Game game = new Game();
        game.setLanguage(language);
        game.newGameSetup();
        for (int i = 1; i <= 6; i++) game.addPlayer("user" + i, "Player " + i);
        game.setPlayerCountForMap(6);
        return game;
    }

    @Test
    void miltyMenusKeepInteractionIdsAndRenderTranslatedSettings() {
        MiltySettings ru = new MiltySettings(game("ru"), null);
        MiltySettings en = new MiltySettings(game("en"), null);
        assertThat(ru.menuSummaryString(null)).contains("Настройки драфта").doesNotContain("Edit draft settings");
        assertThat(ru.getGameSettings().menuSummaryString(null)).contains("Победные очки");
        compareMenus(en, ru);
    }

    @Test
    void baseGameMenusAreLocalized() {
        compareMenus(new BaseGameMiniMiltySettings(game("en"), null), new BaseGameMiniMiltySettings(game("ru"), null));
    }

    @Test
    void nucleusSettingsCanBeReloadedInAnotherLanguage() {
        DraftSystemSettings ru = new DraftSystemSettings(game("ru"), null);
        ru.setupNucleusPreset();
        assertThat(ru.menuSummaryString(null)).contains("Драфт Nucleus");
        assertThat(ru.getSliceSettings().menuSummaryString(null)).contains("Червоточины в ядре");
        String saved = ru.json();
        assertThat(saved).contains("Nucleus").doesNotContain("Драфт Nucleus", "menuLanguage", "displayLanguage");
        DraftSystemSettings en =
                new DraftSystemSettings(game("en"), JsonMapper.builder().build().readTree(saved));
        assertThat(en.menuSummaryString(null)).contains("Nucleus Draft");
        assertThat(en.getSliceSettings().isNucleusMode()).isTrue();
        compareMenus(en, ru);
        en.getSliceSettings().getNucleusSettings().handleSpecialButtonAction(null, "toggleAdvanced");
        ru.getSliceSettings().getNucleusSettings().handleSpecialButtonAction(null, "toggleAdvanced");
        assertThat(ru.getSliceSettings().menuSummaryString(null)).contains("Минимум ресурсов в секторе");
        compareMenus(en, ru);
    }

    private static void compareMenus(SettingsMenu en, SettingsMenu ru) {
        for (int page = 0; ; page++) {
            List<Button> buttons = en.getPaginatedButtons(page);
            checkButtons(buttons, ru.getPaginatedButtons(page));
            String nextId = "jmfN_" + en.navId() + "_" + (page + 1);
            if (buttons.stream().noneMatch(button -> nextId.equals(button.getCustomId()))) break;
        }
        assertThat(ru.categories()).hasSameSizeAs(en.categories());
        for (int i = 0; i < en.categories().size(); i++) {
            compareMenus(en.categories().get(i), ru.categories().get(i));
        }
    }

    private static void checkButtons(List<Button> en, List<Button> ru) {
        assertThat(ru).hasSizeLessThanOrEqualTo(25);
        assertThat(ru)
                .extracting(Button::getCustomId)
                .containsExactlyElementsOf(en.stream().map(Button::getCustomId).toList());
        for (Button button : ru) {
            assertThat(button.getLabel()).hasSizeBetween(1, 80);
            assertThat(button.getCustomId()).hasSizeBetween(1, 100);
            assertThat(button.getLabel()).matches(".*\\p{IsCyrillic}.*");
        }
    }

    @Test
    void draftRangeLimitNamesTheSettingAndLeavesItsValueAlone() {
        IntegerRangeSetting range = new IntegerRangeSetting("test", "Планеты", 1, 0, 2, 4, 2, 4, 1);
        range.setDisplayLanguage(SupportedLanguage.RU);
        assertThat(range.modify(null, "incHightest")).contains("Планеты", "не может превышать 4");
        assertThat(range.getValHigh()).isEqualTo(4);
    }

    @Test
    void galacticEventsKeepIdsInBothToggleStates() {
        Game en = game("en");
        Game ru = game("ru");
        checkButtons(TEOptionService.getGalacticEventButtons(en), TEOptionService.getGalacticEventButtons(ru));
        en.setMinorFactionsMode(true);
        ru.setMinorFactionsMode(true);
        checkButtons(TEOptionService.getGalacticEventButtons(en), TEOptionService.getGalacticEventButtons(ru));
        assertThat(TEOptionService.getGalacticEventButtons(ru).getFirst().getLabel())
                .startsWith("Отключить");
    }

    @Test
    void strategyAndCommandTokenButtonsUseTheGameLanguage() {
        Game en = game("en");
        Game ru = game("ru");
        var player = ru.getPlayer("user1");
        var other = en.getPlayer("user1");
        checkButtons(ButtonHelper.getGainCCButtons(other), ButtonHelper.getGainCCButtons(player));
        for (int sc = 1; sc <= 8; sc++) {
            checkButtons(
                    StrategyCardSecondaryButtonService.getSecondaryAbilityButtons(en, sc),
                    StrategyCardSecondaryButtonService.getSecondaryAbilityButtons(ru, sc));
            checkButtons(
                    PlayStrategyCardService.getStrategyCardButtons(sc, en, other),
                    PlayStrategyCardService.getStrategyCardButtons(sc, ru, player));
        }
    }
}
