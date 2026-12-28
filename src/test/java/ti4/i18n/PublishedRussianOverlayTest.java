package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Tile;
import ti4.helpers.Helper;
import ti4.model.Mapper;
import ti4.model.TileHelper;
import ti4.service.game.StartPhaseService;
import ti4.service.tactical.PostMovementButtonContext;
import ti4.service.tactical.postmovement.GhostCommanderButton;
import ti4.testUtils.BaseTi4Test;

class PublishedRussianOverlayTest extends BaseTi4Test {

    @Test
    void standardUnitCardsIncludeTheirRussianAbilities() {
        for (String id : java.util.List.of(
                "dreadnought2", "fighter2", "infantry2", "pds2", "spacedock", "spacedock2", "warsun")) {
            var unit = Mapper.getUnit(id);
            String english = unit.getAbility().orElseThrow();
            String translated =
                    Mapper.getLocalizedText().field(ModelType.UNIT, id, "ability", english, SupportedLanguage.RU);
            assertThat(translated).as(id).containsPattern("[А-Яа-я]").isNotEqualTo(english);
            assertThat(unit.getRepresentationEmbed(false, SupportedLanguage.RU).getFields())
                    .anySatisfy(field -> assertThat(field.getValue()).startsWith(translated));
        }
    }

    @Test
    void galacticEventEmbedsUseTheWorkbookRulesAndEnglishFallsBackUnchanged() {
        for (String id : java.util.List.of(
                "advent_war_sun",
                "age_commerce",
                "age_exploration",
                "age_fighters",
                "call_of_the_void",
                "civilized_society",
                "cosmic_phenomenae",
                "cowabunga",
                "cultural_exchange",
                "dangerous_wilds",
                "hidden_agenda",
                "mercenaries",
                "minor_factions",
                "mobilization",
                "monuments_ages",
                "stellar_atomics",
                "total_war",
                "weird_wormholes",
                "wild_wild_galaxy",
                "zealous_orthodoxy")) {
            var event = Mapper.getGalacticEvent(id);
            var ru = event.localizedText(SupportedLanguage.RU);
            assertThat(ru).as(id).containsPattern("[А-Яа-я]").isNotEqualTo(event.getText());
            assertThat(event.getRepresentationEmbed(true, SupportedLanguage.RU).getDescription())
                    .startsWith(ru);
            assertThat(event.localizedText(SupportedLanguage.EN)).isEqualTo(event.getText());
        }
        var extra = Mapper.getGalacticEvent("cosmic_convergence");
        assertThat(extra.localizedText(SupportedLanguage.RU)).isEqualTo(extra.getText());
    }

    @Test
    void hybridCrystalFighterKeepsTheUpgradedCombatValueAndHalfShipRule() {
        var tech = Mapper.getTech("hcf2");
        assertThat(tech.localizedText(SupportedLanguage.RU))
                .startsWith("Цена: 1 (x2)\nБой: 7\nПолёт: 2\n")
                .contains("без носителя", "1/2 корабля")
                .doesNotContain("Cost", "This unit");
        assertThat(tech.localizedText(SupportedLanguage.EN)).isEqualTo(tech.getText());
    }

    @Test
    void creussCommanderKeepsTheTargetSystemAndLocalizesTheButton() {
        var game = new Game();
        game.newGameSetup();
        var player = game.addPlayer("ghost-user", "Ghost");
        player.setFaction("ghost");
        player.setColor("red");
        var ctx = new PostMovementButtonContext(game, player, new Tile("19", "101"));
        var builder = new GhostCommanderButton();
        var english = builder.build(ctx).getFirst();
        assertThat(english.getLabel()).isEqualTo("Place Fighter with Creuss Commander");
        game.setLanguage("ru");
        var russian = builder.build(ctx).getFirst();
        assertThat(russian.getLabel()).contains("истребитель", "Креусса").hasSizeLessThanOrEqualTo(80);
        assertThat(russian.getCustomId()).isEqualTo(english.getCustomId()).endsWith("placeGhostCommanderFF_101");
    }

    @Test
    void russianPlacementActivationAndAgentTextUseTheGameLanguage() {
        var game = new Game();
        game.setLanguage("ru");
        assertThat(Msg.of("faction.yin.spinner.place").build(game)).contains("2 отряда пехоты", "ваши корабли");
        assertThat(Msg.of("fow.fowPlus.chooseSystemWishActivate").build(game))
                .isEqualTo("Выберите систему для активации.");
        assertThat(Msg.of("tactical.activate.areaRing").with("area", "Alpha").build(game))
                .contains("кольцо карты `Alpha`");
        assertThat(Msg.of("combat.rollNote.solAgent").build(game))
                .contains("Сол", "наземному войску", "1 дополнительный кубик");
    }

    @Test
    void supportForTheThronePreservesBothReturnConditionsAndTheOwner() {
        var note = Mapper.getPromissoryNote("red_sftt");
        assertThat(note.localizedText(SupportedLanguage.RU))
                .contains(
                        "получите 1 победное очко",
                        "активировали систему",
                        "отряд играющего <red>",
                        "или если играющий <red> выбыл из игры",
                        "потеряйте 1 победное очко",
                        "верните эту карту обещания играющему <red>")
                .doesNotContain("<color>", "When you");
        assertThat(note.localizedText(SupportedLanguage.EN)).isEqualTo(note.getText());
    }

    @Test
    void thundersEdgeCardsAndTheirReverseSidesUsePublishedNames() {
        assertThat(Mapper.getBreakthrough("obsidianbt")
                        .getRepresentationEmbed(false, SupportedLanguage.RU)
                        .getTitle())
                .contains("Жатва");
        var breakthrough = Mapper.getBreakthrough("mentakbt");
        var cards = breakthrough.getRepresentationEmbedsWithLinkedUnit(false, SupportedLanguage.RU);
        assertThat(cards).hasSize(2);
        assertThat(cards.getFirst().getTitle()).contains("Благоволение Круга Капитанов");
        assertThat(cards.getLast().getTitle()).contains("Корсар");
        assertThat(breakthrough.getRepresentationEmbed().getTitle()).contains("The Table's Grace");
        assertThat(Mapper.getBreakthrough("naazbt")
                        .getRepresentationEmbedsWithLinkedUnit(false, SupportedLanguage.RU)
                        .getLast()
                        .getTitle())
                .contains("Эйдолон-Максимум");
        assertThat(Mapper.getGalacticEvent("stellar_atomics")
                        .getRepresentationEmbed(false, SupportedLanguage.RU)
                        .getTitle())
                .contains("Атомная энергия звёзд");
    }

    @Test
    void plotCardsAndAttachmentsUsePublishedNames() {
        var plot = Mapper.getPlot("seethe");
        assertThat(plot.getRepresentation(SupportedLanguage.RU))
                .contains("Вскипеть")
                .contains(plot.localizedText(SupportedLanguage.RU))
                .doesNotContain(plot.getText());
        assertThat(plot.getRepresentation()).contains("Seethe").doesNotContain("Вскипеть");
        assertThat(plot.search("вскипеть", null)).isTrue();
        var attachment = Mapper.getAttachmentInfo("attachment_tombofemphidia.png");
        assertThat(attachment.getRepresentationEmbed(SupportedLanguage.RU).getTitle())
                .contains("Гробница Эмфидии");
        assertThat(attachment.getRepresentationEmbed().getTitle()).contains("Tomb of Emphidia");
    }

    @Test
    void bundledNamesLoadUnderTheirCanonicalIds() {
        var names = Mapper.getLocalizedText();
        assertThat(names.name(ModelType.FACTION, "ghost", SupportedLanguage.RU)).isEqualTo("Призраки Креусса");
        assertThat(names.name(ModelType.PLANET, "jord", SupportedLanguage.RU)).isEqualTo("Земра");
        assertThat(names.name(ModelType.PLANET, "luthieniv", SupportedLanguage.RU))
                .isEqualTo("Лютиен IV");
        assertThat(names.name(ModelType.UNIT, "fighter", SupportedLanguage.RU)).isEqualTo("Истребитель I");
        assertThat(names.name(ModelType.TECHNOLOGY, "aida", SupportedLanguage.RU))
                .isEqualTo("Алгоритм Развития ИИ");
        assertThat(names.name(ModelType.PLANET, "jord", SupportedLanguage.EN)).isEqualTo("Jord");
    }

    @Test
    void viewsUseCardNamesAndKeepTheirInitiativeAndRequirements() {
        var card = Mapper.getStrategyCard("pok7technology");
        assertThat(card.getEmojiWordRepresentation(SupportedLanguage.RU)).contains("Исследования");
        var strategy = card.getRepresentationEmbed(true, SupportedLanguage.RU);
        assertThat(strategy.getTitle()).contains("Исследования");
        assertThat(strategy.getFields().getFirst().getName()).isEqualTo("__Основная способность__");
        assertThat(card.getEmojiWordRepresentation(SupportedLanguage.EN)).isEqualTo(card.getEmojiWordRepresentation());

        var technology = Mapper.getTech("aida");
        var english = technology.getRepresentationEmbed(true, true);
        var russian = technology.getRepresentationEmbed(true, true, SupportedLanguage.RU);
        assertThat(russian.getTitle()).contains("Алгоритм Развития ИИ");
        assertThat(russian.getDescription()).startsWith("*Требования: ");
        assertThat(russian.getDescription().substring(russian.getDescription().indexOf('\n')))
                .isEqualTo("\n" + technology.localizedText(SupportedLanguage.RU))
                .isNotEqualTo(english.getDescription()
                        .substring(english.getDescription().indexOf('\n')));
        assertThat(russian.getFooter().getText())
                .isEqualTo(english.getFooter().getText().replace("Source: ", "Источник: "));
        assertThat(Mapper.getPlanet("jord")
                        .getRepresentationEmbed(false, SupportedLanguage.RU)
                        .getTitle())
                .contains("Земра");
    }

    @Test
    void localizedSystemEventAndTwilightsFallNamesUseTheCorrectModels() {
        var names = Mapper.getLocalizedText();
        assertThat(names.name(ModelType.SYSTEM, "94", SupportedLanguage.RU)).isEqualTo("ε-червоточина");
        assertThat(names.name(ModelType.SYSTEM, "95", SupportedLanguage.RU)).isEqualTo("Икатена");
        var tile = TileHelper.getTileById("01").getRepresentationEmbed(false, SupportedLanguage.RU);
        assertThat(tile.getTitle()).contains("Земра");
        assertThat(tile.getDescription()).contains("Планеты: [Земра]");
        assertThat(Mapper.getGalacticEvent("stellar_atomics")
                        .getRepresentationEmbed(true, SupportedLanguage.RU)
                        .getTitle())
                .contains("Атомная энергия звёзд");
        assertThat(Mapper.getStrategyCard("tf7").getEmojiWordRepresentation(SupportedLanguage.RU))
                .contains("Магус");
    }

    @Test
    void legendaryPlanetDisplaysLocalizeTitleAndRulesText() {
        var emelpar = Mapper.getPlanet("emelpar");
        var translated = emelpar.getLegendaryEmbed(SupportedLanguage.RU);
        assertThat(translated.getTitle()).contains("Акрополь");
        assertThat(translated.getDescription()).startsWith("Вы можете перевернуть эту карту");
        assertThat(emelpar.getLegendaryEmbed().getDescription()).startsWith("You may exhaust this card");
        assertThat(emelpar.getRepresentationEmbed(false, SupportedLanguage.RU).getFields())
                .anySatisfy(field -> assertThat(field.getName()).contains("Акрополь"));
        assertThat(Mapper.getPlanet("mrte").localizedLegendaryAbilityName(SupportedLanguage.RU))
                .isEqualTo("Галактический совет");
    }

    @Test
    void baseTechAndVerifiedComponentVariantsHaveNamesUnderTheirOwnIds() {
        var names = Mapper.getLocalizedText();
        assertThat(names.name(ModelType.TECHNOLOGY, "fl", SupportedLanguage.RU)).isEqualTo("Продвинутая Логистика");
        assertThat(names.name(ModelType.UNIT, "sol_carrier2", SupportedLanguage.RU))
                .isEqualTo(names.name(ModelType.TECHNOLOGY, "ac2", SupportedLanguage.RU));
        assertThat(names.name(ModelType.PLANET, "mollprimusk", SupportedLanguage.RU))
                .isEqualTo("Молл-Прайм (Келеры)");
        assertThat(names.name(ModelType.SYSTEM, "94new", SupportedLanguage.RU)).isEqualTo("Молл-Прайм (Келеры)");
        assertThat(names.name(ModelType.PLANET, "lockedmallice", SupportedLanguage.RU))
                .isEqualTo("Мэллис (неактивная)");
    }

    @Test
    void strategyCardPickAndQueueLabelsUseRussianNamesWithStableIds() {
        var game = new Game();
        game.newGameSetup();
        game.setName("strategy-card-selection-locale-test");
        var player = game.addPlayer("101010", "player");
        player.setFaction(game, "sol");
        assertThat(game.getSCName(1)).isEqualTo("Leadership");
        try (var language = mockStatic(Lang.class, CALLS_REAL_METHODS)) {
            language.when(() -> Lang.of(player)).thenReturn(SupportedLanguage.RU);
            language.when(() -> Lang.of(player)).thenReturn(SupportedLanguage.RU);
            assertThat(Helper.getRemainingSCButtons(game, player)).anySatisfy(button -> {
                assertThat(button.getCustomId()).isEqualTo("FFCC_sol_scPick_1");
                assertThat(button.getLabel()).isEqualTo("Лидерство");
            });
            assertThat(StartPhaseService.getQueueSCPickButtons(game, player)).anySatisfy(button -> {
                assertThat(button.getCustomId()).isEqualTo("queueScPick_1");
                assertThat(button.getLabel()).isEqualTo("Лидерство");
            });
        }
    }

    @Test
    void deckNamesMatchTheStableIdsAndGeneratedActionCards() {
        var names = Mapper.getLocalizedText();
        assertThat(names.name(ModelType.ACTION_CARD, "sabo1extra1", SupportedLanguage.RU))
                .isEqualTo("Саботаж");
        assertThat(Mapper.getActionCard("dh1")
                        .getRepresentationEmbed(false, false, null, SupportedLanguage.RU)
                        .getTitle())
                .contains("Прямое Попадание");
        assertThat(Mapper.getAgenda("mutiny")
                        .getRepresentationEmbed(SupportedLanguage.RU)
                        .getTitle())
                .contains("Бунт");
        assertThat(Mapper.getExplore("frln1")
                        .getRepresentationEmbed(SupportedLanguage.RU)
                        .getTitle())
                .contains("Вольные Стрелки");
        assertThat(Mapper.getRelic("emelpar")
                        .getRepresentationEmbed(SupportedLanguage.RU)
                        .getTitle())
                .contains("Скипетр Эмелпара");
    }
}
