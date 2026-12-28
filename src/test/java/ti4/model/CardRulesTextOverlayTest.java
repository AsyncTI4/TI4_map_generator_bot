package ti4.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.i18n.ModelType;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/**
 * Russian rules text comes from the user's Russian cheat sheet (Hobby World wording), imported into the overlays'
 * "window" and "text" fields and matched to cards by their Russian overlay name. English output must not change.
 */
class CardRulesTextOverlayTest extends BaseTi4Test {

    private static Game game(String language) {
        Game game = new Game();
        game.setName("rules-text-" + language);
        game.setLanguage(language);
        return game;
    }

    @Test
    void englishGameKeepsTheDataText() {
        ActionCardModel sabotage = Mapper.getActionCard("sabo1");
        assertThat(sabotage.getRepresentationJustText(game("en")))
                .isEqualTo(sabotage.getWindow() + ": " + sabotage.getText());
        assertThat(sabotage.getRepresentationJustText(null))
                .isEqualTo(sabotage.getWindow() + ": " + sabotage.getText());
    }

    @Test
    void russianGameShowsTheSheetText() {
        ActionCardModel sabotage = Mapper.getActionCard("sabo1");
        assertThat(sabotage.getRepresentationJustText(game("ru")))
                .isEqualTo("Когда другой игрок разыгрывает любую карту действия, кроме «Саботажа»: "
                        + "Отмените эту карту действия.");
        assertThat(sabotage.getRepresentation(game("ru"))).contains("_Саботаж_");
        assertThat(sabotage.getRepresentationEmbed(false, false, game("ru")).getDescription())
                .contains("Отмените эту карту действия.");
    }

    @Test
    void everyOfficialActionCardWithARussianNameHasRussianText() {
        // The two Twilight's Fall "Transpose" cards are not in the Russian sheet yet.
        List<String> notInSheet = List.of("tf-transpose1", "tf-transpose2");
        List<String> missing = Mapper.getActionCards().keySet().stream()
                .filter(id -> !notInSheet.contains(id))
                .filter(id -> Mapper.getActionCard(id).getSource().isOfficial())
                .filter(id ->
                        Mapper.getLocalizedText().field(ModelType.ACTION_CARD, id, "name", null, SupportedLanguage.RU)
                                != null)
                .filter(id ->
                        Mapper.getLocalizedText().field(ModelType.ACTION_CARD, id, "text", null, SupportedLanguage.RU)
                                        == null
                                || Mapper.getLocalizedText()
                                                .field(ModelType.ACTION_CARD, id, "window", null, SupportedLanguage.RU)
                                        == null)
                .sorted()
                .toList();
        assertThat(missing).isEmpty();
    }

    @Test
    void objectivesShowSheetTextInRussianOnly() {
        PublicObjectiveModel lead = Mapper.getPublicObjective("lead");
        assertThat(lead.getRepresentationEmbed(SupportedLanguage.EN).getDescription())
                .isEqualTo(lead.getText());
        assertThat(lead.getRepresentationEmbed(SupportedLanguage.RU).getDescription())
                .startsWith("Потратьте суммарно 3 жетона из своего тактического и/или стратегического резерва.");
        SecretObjectiveModel strategies = Mapper.getSecretObjective("ans");
        assertThat(strategies.localizedText(SupportedLanguage.EN)).isEqualTo(strategies.getText());
        assertThat(strategies.localizedText(SupportedLanguage.RU)).startsWith("Владейте 2 фракционными технологиями.");
    }

    @Test
    void agendaOutcomesKeepTheirBoldLabels() {
        AgendaModel revolution = Mapper.getAgenda("revolution");
        String english = revolution.getRepresentation(null, SupportedLanguage.EN);
        assertThat(english)
                .contains("> " + revolution.getText1().replace("For:", "**For:**") + "\n")
                .contains("> " + revolution.getText2().replace("Against:", "**Against:**") + "\n");
        assertThat(revolution.getRepresentationEmbed(SupportedLanguage.RU).getDescription())
                .contains("__**За:**__ После того как игрок исследовал технологию")
                .contains("__**Против:**__ В начале следующей фазы стратегии");
        assertThat(Mapper.getAgenda("secret").getRepresentation(null, SupportedLanguage.RU))
                .contains("> Выбранный игрок берёт 1 карту секретной цели.\n");
    }

    @Test
    void promissoryNotesShowSheetTextAndKeepTheOwnerColour() {
        PromissoryNoteModel funding = Mapper.getPromissoryNote("war_funding");
        assertThat(funding.localizedText(SupportedLanguage.EN)).isEqualTo(funding.getText());
        // The bot uses the Codex Omega text, so the sheet's Omega row is the source.
        assertThat(funding.localizedText(SupportedLanguage.RU))
                .startsWith("Во время шага «Боевые проверки» космического боя");
        assertThat(funding.getRepresentationEmbed(SupportedLanguage.RU).getDescription())
                .startsWith("Во время шага «Боевые проверки» космического боя");

        PromissoryNoteModel ceasefire =
                Mapper.getPromissoryNote("<color>_cf").duplicateAndSetColor(Mapper.getColor("red"));
        assertThat(ceasefire.localizedText(SupportedLanguage.EN)).isEqualTo(ceasefire.getText());
        assertThat(ceasefire.localizedText(SupportedLanguage.RU))
                .startsWith("После того как играющий <red> активировал систему")
                .doesNotContain("<color>");
    }

    @Test
    void supportForTheThroneRetainsBothConditionsDespiteTheGarbledSheetRow() {
        PromissoryNoteModel support = Mapper.getPromissoryNote("blue_sftt");
        assertThat(support.localizedText(SupportedLanguage.EN)).isEqualTo(support.getText());
        assertThat(support.localizedText(SupportedLanguage.RU))
                .contains("активировали систему", "или если играющий <blue> выбыл из игры", "потеряйте 1 победное очко")
                .doesNotContain("<color>");
    }

    @Test
    void exploresAndRelicsShowSheetTextInRussianOnly() {
        ExploreModel lostCrew = Mapper.getExplore("lc1");
        assertThat(lostCrew.getRepresentationEmbed(SupportedLanguage.EN).getDescription())
                .startsWith(lostCrew.getText());
        assertThat(lostCrew.getRepresentationEmbed(SupportedLanguage.RU).getDescription())
                .startsWith("Возьмите 2 карты действий.");
        assertThat(lostCrew.textRepresentation()).isEqualTo(lostCrew.textRepresentation(SupportedLanguage.EN));
        assertThat(lostCrew.textRepresentation(SupportedLanguage.RU))
                .contains("_Потерянный Экипаж_\n> Возьмите 2 карты действий.");

        RelicModel codex = Mapper.getRelic("codex");
        assertThat(codex.localizedText(SupportedLanguage.EN)).isEqualTo(codex.getText());
        assertThat(codex.getRepresentationEmbed(SupportedLanguage.RU).getDescription())
                .startsWith("ДЕЙСТВИЕ: изгоните эту карту, чтобы выбрать в стопке сброса 3 карты действий");
        // Enigmatic Device is a frontier explore kept as a relic; it reuses the explore row's text.
        assertThat(Mapper.getRelic("enigmaticdevice").localizedText(SupportedLanguage.RU))
                .startsWith("Положите эту карту перед собой лицевой стороной вверх.");
    }

    @Test
    void technologiesShowSheetTextInRussianOnly() {
        TechnologyModel gravityDrive = Mapper.getTech("gd");
        assertThat(gravityDrive.getRepresentation(true, SupportedLanguage.EN))
                .isEqualTo(gravityDrive.getRepresentation(true));
        assertThat(gravityDrive.getRepresentation(true, SupportedLanguage.RU))
                .contains("> После того как вы активировали систему, добавьте +1 к значению полёта");
        // Codex variants keep their own rows: X-89 base, Omega and Omega-Omega.
        assertThat(Mapper.getTech("x89_base").localizedText(SupportedLanguage.RU))
                .startsWith("ДЕЙСТВИЕ:");
        assertThat(Mapper.getTech("x89c4").localizedText(SupportedLanguage.RU)).startsWith("Удваивайте все попадания");
        assertThat(Mapper.getTech("cr2").localizedText(SupportedLanguage.RU))
                .isEqualTo("Цена: 2\nБой: 6\nПолёт: 3\nМесто: 1");
    }

    @Test
    void strategyCardsKeepOneBulletPerSheetLine() {
        StrategyCardModel leadership = Mapper.getStrategyCard("pok1leadership");
        var english =
                leadership.getRepresentationEmbed(false, SupportedLanguage.EN).getFields();
        assertThat(english.get(0).getValue())
                .isEqualTo("- Gain 3 command tokens.\n- Spend any amount of influence to gain 1 "
                        + "command token for every 3 influence spent.");
        var russian =
                leadership.getRepresentationEmbed(false, SupportedLanguage.RU).getFields();
        assertThat(russian.get(0).getValue())
                .isEqualTo("- Получите 3 жетона приказов.\n- Потратьте любое количество очков "
                        + "влияния, чтобы получить 1 жетон приказа за каждые 3 потраченных очка влияния.");
        assertThat(russian.get(1).getValue()).startsWith("- Потратьте любое количество очков влияния");
    }

    @Test
    void factionAbilitiesAndBreakthroughsShowSheetTextInRussianOnly() {
        // AbilityModelTest edits the shared Mitosis model in place, so this uses Fragile.
        AbilityModel fragile = Mapper.getAbility("fragile");
        assertThat(fragile.getRepresentationEmbed(false, SupportedLanguage.EN).getDescription())
                .isEqualTo(fragile.getRepresentationEmbed(false).getDescription());
        assertThat(fragile.getRepresentationEmbed(false, SupportedLanguage.RU).getDescription())
                .isEqualTo("Добавляйте -1 к результатам боевых проверок каждого вашего отряда.");
        BreakthroughModel psychospores = Mapper.getBreakthrough("arborecbt");
        assertThat(psychospores.localizedText(SupportedLanguage.EN)).isEqualTo(psychospores.getText());
        assertThat(psychospores
                        .getRepresentationEmbed(false, SupportedLanguage.RU)
                        .getDescription())
                .endsWith("\nДействие: переверните эту карту, чтобы убрать в своё снабжение жетон приказа из системы, "
                        + "в которой есть хотя бы 1 ваш отряд пехоты. Затем разместите 1 отряд пехоты в этой системе.");
    }

    @Test
    void unitAbilitiesShowSheetTextInRussianOnly() {
        UnitModel dualsFlagship = Mapper.getUnit("arborec_flagship");
        assertThat(dualsFlagship
                        .getRepresentationEmbed(false, SupportedLanguage.EN)
                        .getFields())
                .anyMatch(field -> dualsFlagship.getAbility().orElseThrow().equals(field.getValue()));
        assertThat(dualsFlagship
                        .getRepresentationEmbed(false, SupportedLanguage.RU)
                        .getFields())
                .anyMatch(field -> ("После того как вы активировали систему, вы можете произвести 5 или меньше "
                                + "отрядов в этой системе.")
                        .equals(field.getValue()));
        // The codex mech keeps its own row rather than the Prophecy of Kings one.
        assertThat(Mapper.getUnit("naalu_mech_omega")
                        .getRepresentationEmbed(false, SupportedLanguage.RU)
                        .getFields())
                .anyMatch(field -> field.getValue().startsWith("Другие игроки не могут использовать способность"));
    }

    @Test
    void leadersShowSheetTitleUnlockAndAbilityInRussianOnly() {
        LeaderModel letani = Mapper.getLeader("arborechero");
        var english = letani.getRepresentationEmbed(false, false, true, false, false, SupportedLanguage.EN);
        assertThat(english.getTitle()).contains("Strength Through Unity");
        assertThat(english.getFields().getFirst().getName()).isEqualTo("Ultrasonic Emitter: Overgrowth\n**ACTION:**");
        assertThat(english.getFields().getFirst().getValue()).isEqualTo(letani.getAbilityText());

        var russian = letani.getRepresentationEmbed(false, false, true, false, false, SupportedLanguage.RU);
        assertThat(russian.getTitle()).contains("Летани Миасмиала").contains("Сила в Единстве");
        assertThat(russian.getDescription()).contains("У вас должно быть 3 выполненные цели.");
        assertThat(russian.getFields().getFirst().getName()).isEqualTo("Излучатель Ультразвука: Разрастание");
        assertThat(russian.getFields().getFirst().getValue())
                .isEqualTo("Действие: Произведите любое количество отрядов в любом количестве систем, в которых есть "
                        + "хотя бы 1 ваше наземное войско.\nЗатем изгоните эту карту.");
        assertThat(Mapper.getLeader("hacanhero")
                        .getRepresentationEmbed(false, false, true, false, false, SupportedLanguage.RU)
                        .getTitle())
                .contains("Харруг Гефхара")
                .contains("Зарождающиеся сумерки");
        // Twilight's Fall text has no sheet row and stays English.
        assertThat(letani.getRepresentationEmbed(false, false, false, false, true, SupportedLanguage.RU)
                        .getFields()
                        .getFirst()
                        .getValue())
                .isEqualTo(letani.getRepresentationEmbed(false, false, false, false, true, SupportedLanguage.EN)
                        .getFields()
                        .getFirst()
                        .getValue());
    }

    @Test
    void firmamentPlotsShowSheetTextInRussianOnly() {
        GenericCardModel siphon = Mapper.getPlot("siphon");
        assertThat(siphon.getRepresentationEmbed(SupportedLanguage.EN).getDescription())
                .isEqualTo(siphon.getRepresentationEmbed().getDescription());
        assertThat(siphon.getRepresentationEmbed(SupportedLanguage.RU).getDescription())
                .isEqualTo("Когда игрок-марионетка получает продукцию, получите столько же товаров.");
        assertThat(siphon.getRepresentation(SupportedLanguage.RU))
                .contains("> Когда игрок-марионетка получает продукцию");
    }
}
