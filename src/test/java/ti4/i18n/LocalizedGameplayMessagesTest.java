package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.i18n.SupportedLanguage.EN;
import static ti4.i18n.SupportedLanguage.RU;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class LocalizedGameplayMessagesTest extends BaseTi4Test {
    @Test
    void wingTransferUsesTheRegisteredBreakthroughNameThroughoutTheFlow() {
        String name = Mapper.getBreakthrough("argentbt").localizedName(RU);
        assertThat(name).isEqualTo("Перебазирование Звена");
        for (String key : List.of(
                "tactical.activation.wingTransfer", "tactical.end.wingTransfer", "tactical.wingTransfer.placed")) {
            Msg prompt = Msg.of(key).with("player", "@Ann").with("system", "102");
            assertThat(prompt.build(RU)).contains("@Ann", name).doesNotContain("Wing Transfer");
            assertThat(prompt.build(EN)).contains("_Wing Transfer_");
        }
        Msg placed =
                Msg.of("tactical.wingTransfer.placed").with("player", "@Ann").with("system", "102");
        assertThat(placed.build(RU))
                .isEqualTo(
                        "@Ann использует прорыв _«Перебазирование Звена»_, чтобы поместить свой жетон приказа в систему 102.");
        assertThat(placed.build(EN))
                .isEqualTo("@Ann is using _Wing Transfer_ to place their command token in the 102 system.");
    }

    @Test
    void objectivePointLabelsFollowTheRestOfTheCard() {
        var po = Mapper.getPublicObjective("amass_wealth");
        var so = Mapper.getSecretObjective("ans");
        assertThat(po.getRepresentation(true, RU)).endsWith("(1 ПО)");
        assertThat(so.getRepresentation(true, RU)).endsWith("(1 ПО)");
        assertThat(po.getRepresentation(false, RU)).doesNotContain("(1 ПО)");
        assertThat(so.getRepresentation(true, EN)).isEqualTo(so.getRepresentation(true));
    }

    @Test
    void cabalReportsPreserveTheDifferenceBetweenCaptureAndRemoval() {
        Msg excess = Msg.of("common.cabal.excess")
                .with("player", "@Ann")
                .with("count", 3)
                .with("limit", "fleet")
                .with("unit", "fighter");
        assertThat(excess.with("capture", "yes").build(EN))
                .isEqualTo("@Ann now has 3 fighters in excess of their fleet pool; removing and capturing.");
        assertThat(excess.with("capture", "yes").build(RU)).contains("Убираем и захватываем 3 истребителя.");
        assertThat(excess.with("capture", "no").build(RU))
                .contains("Убираем 3 истребителя.")
                .doesNotContain("захват");
        Msg mixed = Msg.of("common.cabal.mixed")
                .with("player", "@Ann")
                .with("count", 2)
                .with(
                        "units",
                        Msg.of("common.cabal.mixedUnits")
                                .with("types", "ground")
                                .with("mechs", 1)
                                .with("fighters", 0))
                .with("zero", "no")
                .with("capture", "yes");
        assertThat(mixed.build(RU))
                .contains("2 отряда (мех и пехота)", "с помощью кнопок")
                .doesNotContain("захва");
        assertThat(mixed.with("zero", "yes").build(RU)).contains("Эти отряды убраны и захвачены.");
    }

    @Test
    void everyAxisOrderAndColorFitsTheReturnButton() {
        var orders = Mapper.getRelics().entrySet().stream()
                .filter(entry -> entry.getKey().startsWith("axisorder"))
                .map(java.util.Map.Entry::getValue)
                .toList();
        assertThat(orders).isNotEmpty();
        assertThat(Mapper.getColors()).isNotEmpty();
        for (var language : List.of(EN, RU)) {
            for (var order : orders) {
                for (var color : Mapper.getColors()) {
                    assertThat(Msg.of("common.axis.return.button")
                                    .with("order", order.localizedName(language))
                                    .with("color", color.getName())
                                    .build(language))
                            .hasSizeLessThanOrEqualTo(80);
                }
            }
        }
    }

    @Test
    void homebrewPromptsTranslateTheSentenceWhilePreservingUnsourcedNames() {
        Msg gained = Msg.of("explore.quantum.gained")
                .with("owner", "@Ann")
                .with("player", "@Bob")
                .with("relic", "Foo")
                .with("removed", "Bar")
                .with("purged", "yes");
        assertThat(gained.build(RU))
                .isEqualTo(
                        "@Ann получил реликвию _«Foo»_ и передал игроку @Bob одну реликвию. Реликвия _«Bar»_ удалена из игры.");
        assertThat(gained.with("purged", "no").build(RU)).doesNotContain("Bar");
        assertThat(Msg.of("common.glory.moved")
                        .with("player", "@Ann")
                        .with("origin", "102")
                        .with("system", "103")
                        .build(RU))
                .isEqualTo("@Ann переместил жетон **Glory** из системы 102 в систему 103.");
    }

    @Test
    void localizedLocationsKeepTheirSurroundingTextAndNestedArgumentsInTheSameLanguage() {
        Msg place = Msg.of("common.game.demilitarizedZone")
                .with("planet", "Лодор")
                .with("resources", 3)
                .with("influence", 1);
        Msg roll = Msg.of("ac.plunderAcd2.roll")
                .with("player", "@Ann")
                .with("detail", Msg.of("common.plunder.continueRoll"))
                .with("diceCount", 2)
                .with("planet", place);
        assertThat(roll.build(RU))
                .isEqualTo("@Ann продолжает бросать до 2 кубиков для _Plunder_ на Лодор (3/1) [ДМЗ].");
        assertThat(roll.build(EN)).isEqualTo("@Ann keeps rolling up to 2 dice for _Plunder_ on Лодор (3/1) [DMZ].");
        assertThat(roll.with("diceCount", 1).build(EN)).contains("up to 1 die");
    }

    @Test
    void homebrewVoteSummaryUsesRussianPluralForms() {
        Msg votes = Msg.of("agenda.spentVotes.letnevMonument");
        assertThat(votes.with("count", 1).build(RU)).endsWith("1 голос.");
        assertThat(votes.with("count", 2).build(RU)).endsWith("2 голоса.");
        assertThat(votes.with("count", 11).build(RU)).endsWith("11 голосов.");
        assertThat(votes.with("count", 2).build(EN)).isEqualTo("Used **Palatine Obelisk** for 2 votes.");
    }
}
