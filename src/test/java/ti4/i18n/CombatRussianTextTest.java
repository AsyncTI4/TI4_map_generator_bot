package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CombatRussianTextTest {

    private static String ru(Msg msg) {
        return Texts.getBean().build(msg, SupportedLanguage.RU);
    }

    // Russian counts take one/few/many forms; 11 is "many" even though it ends in 1.
    @ParameterizedTest
    @CsvSource({"1, 1 попадание", "2, 2 попадания", "5, 5 попаданий", "11, 11 попаданий", "21, 21 попадание"})
    void hitCountsUseRussianPluralForms(long hits, String expected) {
        assertThat(ru(Msg.of("combat.roll.unit.hits").with("hits", Arg.count(hits))))
                .isEqualTo(expected);
    }

    @Test
    void combatButtonsUseThePublishedRussianAbilityNames() {
        assertThat(ru(Msg.of("combat.startOfCombat.ambush.button"))).isEqualTo("Засада");
        assertThat(ru(Msg.of("combat.buttons.devotion.button"))).isEqualTo("Фанатизм");
        assertThat(ru(Msg.of("combat.buttons.foresight.button"))).isEqualTo("Предвидение");
    }

    @Test
    void sufferedHitsAddressThePlayer() {
        assertThat(ru(Msg.of("combat.hits.suffered")
                        .with("player", Arg.raw("@Ann"))
                        .with("count", Arg.count(3))))
                .isEqualTo("@Ann, вы получили 3 попадания.");
    }

    // A branch without a number uses =1, so 21 hits still reads as plural.
    @Test
    void autoAssignButtonIsSingularOnlyForOneHit() {
        assertThat(ru(Msg.of("combat.hits.autoAssign.button").with("count", Arg.count(1))))
                .isEqualTo("Присвоить попадание автоматически");
        assertThat(ru(Msg.of("combat.hits.autoAssign.button").with("count", Arg.count(21))))
                .isEqualTo("Присвоить попадания автоматически");
    }

    @Test
    void unitPickLabelCombinesDummyPlanetAndAlly() {
        assertThat(ru(Msg.of("combat.unitPick.sustain.button")
                        .with("dummy", Arg.raw("yes"))
                        .with("count", Arg.raw("1"))
                        .with("state", Arg.raw(""))
                        .with("unit", Arg.raw("Dreadnought"))
                        .with("where", Arg.raw("planet"))
                        .with("planet", Arg.raw("Mecatol Rex"))
                        .with("whose", Arg.raw("ally"))
                        .with("color", Arg.raw("red"))))
                .isEqualTo("(за дублёра) Поглотить урон: 1 Dreadnought на «Mecatol Rex» (red)");
        assertThat(ru(Msg.of("combat.unitPick.remove.button")
                        .with("dummy", Arg.raw("no"))
                        .with("count", Arg.raw("2"))
                        .with("state", Arg.raw(""))
                        .with("unit", Arg.raw("Infantry"))
                        .with("where", Arg.raw("space"))
                        .with("planet", Arg.raw(""))
                        .with("whose", Arg.raw("own"))
                        .with("color", Arg.raw(""))))
                .isEqualTo("Убрать 2 Infantry");
    }

    @Test
    void rollLabelsUseHobbyWorldAbilityNames() {
        assertThat(ru(Msg.of("combat.buttons.bombardment.button"))).isEqualTo("Бросок БОМБАРДИРОВКИ");
        assertThat(ru(Msg.of("combat.afb.roll.button"))).isEqualTo("Бросок ЗАГРАДИТЕЛЬНОГО ОГНЯ");
        assertThat(ru(Msg.of("combat.roll.totalHits").with("hits", Arg.raw("4"))))
                .isEqualTo("**Всего попаданий: 4**");
    }
}
