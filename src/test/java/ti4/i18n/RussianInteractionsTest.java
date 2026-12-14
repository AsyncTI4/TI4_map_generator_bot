package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.TransactionHelper;
import ti4.service.fow.FogPreset;
import ti4.service.fow.FogPresetService;
import ti4.service.option.FOWOptionService;
import ti4.service.option.FOWOptionService.FOWOptionCategory;
import ti4.service.option.PlayersChoiceEventService;
import ti4.testUtils.BaseTi4Test;

class RussianInteractionsTest extends BaseTi4Test {
    private Game game;
    private Player alice;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("russian-interactions");
        game.setLanguage("ru");
        alice = game.addPlayer("1", "Alice");
        alice.setFaction(game, "sol");
        alice.setColor("blue");
        Player bob = game.addPlayer("2", "Bob");
        bob.setFaction(game, "winnu");
        bob.setColor("red");
    }

    @Test
    void eventConfirmationKeepsTheStoredId() {
        game.setPlayersChoiceMode(true);
        assertThat(PlayersChoiceEventService.recordPick(game, alice, "missing"))
                .isEqualTo("Этого события нет в списке.");
        assertThat(PlayersChoiceEventService.picks(game)).isEmpty();
        assertThat(PlayersChoiceEventService.recordPick(game, alice, "total_war"))
                .startsWith("Вы выбрали событие");
        assertThat(PlayersChoiceEventService.picks(game)).containsEntry("1", "total_war");
        assertThat(PlayersChoiceEventService.isDrawn(game)).isFalse();
        game.setLanguage("en");
        assertThat(PlayersChoiceEventService.recordPick(game, alice, "missing"))
                .isEqualTo("That event isn't on the list.");
    }

    @Test
    void factionActionsKeepTheirIds() {
        var russian = ButtonHelperFactionSpecific.getc4RedTechButtons(alice);
        assertThat(russian)
                .extracting(Button::getLabel)
                .containsExactly(
                        "Разместить ПСО", "Сбросить и взять по 1 карте действия", "Отремонтировать боевые единицы");
        game.setLanguage("en");
        var english = ButtonHelperFactionSpecific.getc4RedTechButtons(alice);
        assertThat(english).extracting(Button::getLabel).contains("Place a PDS");
        assertThat(russian)
                .extracting(Button::getCustomId)
                .containsExactlyElementsOf(
                        english.stream().map(Button::getCustomId).toList());
    }

    @Test
    void fogControlsKeepTheSameActions() {
        for (var tab : FOWOptionCategory.values()) {
            assertThat(FOWOptionService.optionsPanel(game, tab)).isNotEmpty();
        }
        var russian = FOWOptionService.tabButtons(game, FOWOptionCategory.COMMS, "test_");
        assertThat(russian)
                .extracting(Button::getLabel)
                .allSatisfy(
                        label -> assertThat(label).containsPattern("[а-яА-Я]").hasSizeLessThanOrEqualTo(80));
        assertThat(FogPresetService.preview(game, FogPreset.STANDARD)).containsPattern("[а-яА-Я]");
        game.setLanguage("en");
        var english = FOWOptionService.tabButtons(game, FOWOptionCategory.COMMS, "test_");
        assertThat(russian)
                .extracting(Button::getCustomId)
                .containsExactlyElementsOf(
                        english.stream().map(Button::getCustomId).toList());
    }

    @Test
    void emptyTradeOffersLocalizeStoredEnglishJokes() {
        assertThat(TransactionHelper.emptyOfferText("Stored joke", Lang.of(game)))
                .isEqualTo("Ничего");
        game.setLanguage("en");
        assertThat(TransactionHelper.emptyOfferText("Stored joke", Lang.of(game)))
                .isEqualTo("Stored joke");
    }
}
