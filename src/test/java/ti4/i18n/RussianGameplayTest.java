package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.SecretObjectiveHelper;
import ti4.service.combat.StartCombatService;
import ti4.service.draft.DraftChoice;
import ti4.service.draft.DraftMessages;
import ti4.service.draft.draftables.SpeakerOrderDraftable;
import ti4.service.info.HandCheckService;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.service.milty.MiltyDraftManager;
import ti4.service.tactical.TacticalActionService;
import ti4.testUtils.BaseTi4Test;

class RussianGameplayTest extends BaseTi4Test {
    private Game game;
    private Player alice;
    private Player bob;
    private Tile tile;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("russian-ui");
        game.setLanguage("ru");
        alice = game.addPlayer("1", "Alice");
        bob = game.addPlayer("2", "Bob");
        alice.setFaction(game, "sol");
        alice.setColor("blue");
        bob.setFaction(game, "winnu");
        bob.setColor("red");
        tile = new Tile("19", "301");
        game.setTile(tile);
    }

    @Test
    void infoMenusKeepActionsAndIcons() {
        for (List<Button> menu : List.of(
                Buttons.REFRESH_INFO_BUTTONS, Buttons.REFRESH_INFO_BUTTONS_TE, Buttons.REFRESH_INFO_BUTTONS_TF)) {
            for (Button button : menu) {
                Button localized = Buttons.localizedInfoButton(button, SupportedLanguage.RU);
                assertThat(localized.getCustomId()).isEqualTo(button.getCustomId());
                assertThat(localized.getEmoji()).isEqualTo(button.getEmoji());
                assertThat(localized.getLabel()).containsPattern("[А-Яа-я]").hasSizeLessThanOrEqualTo(80);
                assertThat(Buttons.localizedInfoButton(button, SupportedLanguage.EN))
                        .isSameAs(button);
            }
        }
    }

    @Test
    void privateHandAndUnscoredReportUseTheSameObjective() {
        alice.setSecret("ans", 42);
        assertThat(ActionCardHelper.getActionCardInfo(game, alice)).contains("Карты действий");
        assertThat(SecretObjectiveInfoService.getSecretObjectiveCardInfo(game, alice))
                .contains("Невыполненные секретные цели", "Фаза статуса", "( 42)");
        assertThat(HandCheckService.reports(game, HandCheckService.SECRET).getFirst())
                .contains("Невыполненные секретные цели", "( 42)")
                .doesNotContain("Unscored");
        Button discard = SecretObjectiveHelper.getUnscoredSecretObjectiveDiscardButtons(alice)
                .getFirst();
        assertThat(discard.getCustomId()).isEqualTo("discardSecret_42");
        assertThat(discard.getLabel()).startsWith("Сбросить (42)").hasSizeLessThanOrEqualTo(80);
        game.setLanguage("en");
        assertThat(SecretObjectiveInfoService.getSecretObjectiveCardInfo(game, alice))
                .contains("Unscored Secret Objectives", "Status Phase");
    }

    @Test
    void draftSummaryAndChoicesFollowTheGameLanguage() {
        MiltyDraftManager manager = new MiltyDraftManager();
        manager.setPlayers(List.of("1", "2"));
        manager.setDraftOrder(List.of("1", "2", "2", "1"));
        String summary = manager.getOverallSummaryString(game);
        assertThat(summary).contains("Результаты драфта", "СЕЙЧАС ВЫБИРАЕТ", "следующий ход");
        assertThat(DraftMessages.prompt(game, alice)).contains(alice.getPing(), "ваша очередь");
        var choice = new DraftChoice(SpeakerOrderDraftable.TYPE, "pick2", null, "2nd Pick", "2nd Pick", null);
        assertThat(DraftMessages.choice(game, choice)).isEqualTo("Выбор №2");
        game.setLanguage("en");
        assertThat(DraftMessages.choice(game, choice)).isEqualTo("2nd Pick");
        assertThat(DraftMessages.Heading.SUMMARY.matches(summary)).isTrue();
        assertThat(DraftMessages.Heading.SUMMARY.matches(manager.getOverallSummaryString(game)))
                .isTrue();
        assertThat(DraftMessages.Heading.SUMMARY.matches("Alice")).isFalse();
    }

    @Test
    void combatButtonsKeepTheSameIds() {
        alice.addAbility("glory");
        alice.setStrategicCC(1);
        var russian = StartCombatService.getGeneralCombatButtons(game, "301", alice, bob, "space");
        assertThat(russian).extracting(Button::getLabel).contains("После победы изучить улучшение отряда");
        game.setLanguage("en");
        var english = StartCombatService.getGeneralCombatButtons(game, "301", alice, bob, "space");
        assertThat(russian)
                .extracting(Button::getCustomId)
                .isEqualTo(english.stream().map(Button::getCustomId).toList());
    }

    @Test
    void postMovementButtonsKeepTheSameIds() {
        game.setWeirdWormholesMode(true);
        var russian = TacticalActionService.getBuildButtons(null, game, alice, tile);
        assertThat(russian).extracting(Button::getLabel).contains("Отряды прошли через необычную червоточину");
        game.setLanguage("en");
        var english = TacticalActionService.getBuildButtons(null, game, alice, tile);
        assertThat(russian)
                .extracting(Button::getCustomId)
                .isEqualTo(english.stream().map(Button::getCustomId).toList());
    }
}
