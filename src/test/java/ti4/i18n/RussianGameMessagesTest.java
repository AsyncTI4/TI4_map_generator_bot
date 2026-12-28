package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.junit.jupiter.api.Test;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Tile;
import ti4.helpers.Helper;
import ti4.message.MessageHelper;
import ti4.model.ExploreModel;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.model.TileHelper;
import ti4.service.explore.ExploreService;
import ti4.testUtils.BaseTi4Test;

class RussianGameMessagesTest extends BaseTi4Test {

    private static final String LATIN_WORD = "[A-Za-z]{3,}";

    @Test
    void ruleCardsAreFullyRussianAndEnglishIsUnchanged() {
        for (var rule : Mapper.getRules().values()) {
            MessageEmbed english = rule.getRepresentationEmbed();
            MessageEmbed russian = rule.getRepresentationEmbed(SupportedLanguage.RU);
            assertThat(russian).as(rule.getId()).isNotNull();
            assertThat(english.getTitle()).isEqualTo("**__" + rule.getTitle() + ":__**");
            assertThat(russian.getFields()).hasSameSizeAs(english.getFields());

            List<String> texts = new ArrayList<>(List.of(russian.getTitle()));
            if (russian.getDescription() != null) texts.add(russian.getDescription());
            russian.getFields().forEach(field -> texts.addAll(List.of(field.getName(), field.getValue())));
            for (String text : texts) {
                String words = text.replaceAll("<[^>]*>", "").replaceAll("`[^`]*`", "");
                assertThat(words).as(rule.getId()).containsPattern("[А-Яа-я]").doesNotContainPattern(LATIN_WORD);
            }
        }
    }

    @Test
    void exploreFlavorTextIsNeverEnglishOnATranslatedCard() {
        for (ExploreModel card : Mapper.getExplores().values()) {
            if (card.localizedText(SupportedLanguage.RU).equals(card.localizedText(SupportedLanguage.EN))) continue;
            assertThat(card.getRepresentationEmbed(false, true, SupportedLanguage.RU)
                            .getFields())
                    .as(card.getId())
                    .allSatisfy(field -> assertThat(field.getValue()).containsPattern("[А-Яа-я]{3}"));
        }
        assertThat(flavor("exp2", SupportedLanguage.RU)).startsWith("*«То, что скрывается в этих каньонах");
        assertThat(flavor("exp2", SupportedLanguage.EN)).startsWith("*\"We've lost two companies");
    }

    private static String flavor(String id, SupportedLanguage language) {
        return Mapper.getExplore(id)
                .getRepresentationEmbed(false, true, language)
                .getFields()
                .getFirst()
                .getValue();
    }

    @Test
    void mapButtonsFollowTheGameLanguage() {
        Game game = new Game();
        game.setName("test");
        assertThat(Buttons.mapImageButtons(game).stream().map(Button::getLabel))
                .contains("Player Info", "Cards Info", "Show Decks", "Refresh Map");
        assertThat(Buttons.mapImageButtons(null).stream().map(Button::getLabel))
                .containsExactly("Cards Info", "Show Decks", "Refresh Map");
        try (var lang = mockStatic(Lang.class, CALLS_REAL_METHODS)) {
            lang.when(() -> Lang.of(any(Game.class))).thenReturn(SupportedLanguage.RU);
            assertThat(Buttons.mapImageButtons(game, "map").stream().map(Button::getLabel))
                    .allSatisfy(label -> assertThat(label).doesNotContainPattern(LATIN_WORD));
            assertThat(game.getExpeditions().printExpeditionInfo(game, null))
                    .startsWith("Экспедиции на «Грозовой Рубеж»:");
        }
        assertThat(game.getExpeditions().printExpeditionInfo(game, null))
                .startsWith("Thunder's Edge Expedition Status:");
    }

    @Test
    void seedySpaceportMentionsTheLeaderOnlyWhenOneWasReadied() {
        Msg withLeader = Msg.of("explore.seedySpaceport.infantry")
                .with("player", "P")
                .with("hasLeader", "yes")
                .with("leader", "X");
        assertThat(withLeader.build(SupportedLanguage.EN))
                .isEqualTo("P is removing an infantry to resolve _Seedy Space Port_. Readied X.");
        Msg withCard = Msg.of("explore.seedySpaceport.infantry")
                .with("player", "P")
                .with("hasLeader", "no")
                .with("leader", "");
        assertThat(withCard.build(SupportedLanguage.EN))
                .isEqualTo("P is removing an infantry to resolve _Seedy Space Port_.");
        assertThat(withCard.build(SupportedLanguage.RU)).doesNotContainPattern(LATIN_WORD);
    }

    @Test
    void exploreDeckListNamesCardsInTheGameLanguage() {
        String english = deckList(SupportedLanguage.EN);
        assertThat(english)
                .contains("__Frontier exploration deck__", "_Lost Crew_ (`lc1`, `lc2`)", "_Dead World_ (`dw`)");
        String russian = deckList(SupportedLanguage.RU);
        assertThat(russian).contains("(пограничье)", "_Потерянный Экипаж_ (`lc1`, `lc2`)", "_Погибший Мир_ (`dw`)");
        assertThat(russian.replaceAll("`[^`]*`", "").replaceAll("<[^>]*>", "")).doesNotContainPattern(LATIN_WORD);
    }

    private static String deckList(SupportedLanguage language) {
        Game game = spy(new Game());
        doReturn(new ArrayList<>(List.of("dw", "lc1", "lc2"))).when(game).getExploreDeck("frontier");
        doReturn(new ArrayList<String>()).when(game).getExploreDiscard("frontier");
        List<String> sent = new ArrayList<>();
        try (var lang = mockStatic(Lang.class, CALLS_REAL_METHODS);
                var messages = mockStatic(MessageHelper.class)) {
            lang.when(() -> Lang.of(any(Game.class))).thenReturn(language);
            messages.when(() -> MessageHelper.sendMessageToChannel(any(), anyString()))
                    .thenAnswer(call -> sent.add(call.getArgument(1)));
            ExploreService.secondHalfOfExpInfo(List.of("frontier"), mock(MessageChannel.class), "1", game, true, false);
        }
        return String.join("", sent);
    }

    @Test
    void relicActionCardAndLeaderFlavorTextIsNeverEnglishOnATranslatedCard() {
        assertRussianOrMissing(Mapper.getRelic("shard").getRepresentationEmbed(false, true, SupportedLanguage.RU));
        for (var card : Mapper.getActionCards().values()) {
            if (isTranslated(ModelType.ACTION_CARD, card.getAlias())) {
                assertRussianOrMissing(card.getRepresentationEmbed(false, true, null, SupportedLanguage.RU));
            }
        }
        for (var leader : Mapper.getLeaders().values()) {
            if (isTranslated(ModelType.LEADER, leader.getId())) {
                assertRussianOrMissing(
                        leader.getRepresentationEmbed(false, false, false, true, false, SupportedLanguage.RU));
            }
        }
        for (var relic : Mapper.getRelics().values()) {
            if (isTranslated(ModelType.RELIC, relic.getAlias())) {
                assertRussianOrMissing(relic.getRepresentationEmbed(false, true, SupportedLanguage.RU));
            }
        }
    }

    @Test
    void flavorTextKeepsEnglishForEnglishGamesAndHidesItWhenOnlyTheRulesAreTranslated() {
        LocalizedText text = Mapper.getLocalizedText();
        assertThat(text.flavorText(ModelType.LEADER, "arborecagent", "lore", SupportedLanguage.EN))
                .isEqualTo("lore");
        assertThat(text.flavorText(ModelType.LEADER, "arborecagent", "lore", SupportedLanguage.RU))
                .startsWith("«Я арборек.");
        assertThat(text.flavorText(ModelType.LEADER, "yinagent", "lore", SupportedLanguage.RU))
                .isNull();
        assertThat(text.flavorText(ModelType.LEADER, "untranslated", "lore", SupportedLanguage.RU))
                .isEqualTo("lore");
    }

    private static boolean isTranslated(ModelType type, String id) {
        return Mapper.getLocalizedText().field(type, id, "text", null, SupportedLanguage.RU) != null;
    }

    private static void assertRussianOrMissing(MessageEmbed embed) {
        assertThat(embed.getFields())
                .as(embed.getTitle())
                .allSatisfy(field -> assertThat(field.getValue()).containsPattern("[А-Яа-я]{3}"));
    }

    @Test
    void expansionNamesAreRussianInEveryMessage() throws IOException {
        Path folder = Path.of("src/main/resources/i18n");
        try (Stream<Path> files = Files.walk(folder)) {
            for (Path file :
                    files.filter(f -> f.toString().endsWith("_ru.properties")).toList()) {
                assertThat(Files.readAllLines(file).stream().filter(line -> !line.startsWith("#")))
                        .as(file.toString())
                        .noneMatch(line -> line.matches(".*(Thunder\\W{1,2}s Edge|Twilight\\W{1,2}s Fall).*"));
            }
        }
    }

    @Test
    void strategyCardNamesFollowTheGameLanguage() {
        Game game = new Game();
        game.setScSetID("te");
        assertThat(Helper.getSCName(3, game)).isEqualTo("Politics");
        try (var lang = mockStatic(Lang.class, CALLS_REAL_METHODS)) {
            lang.when(() -> Lang.of(any(Game.class))).thenReturn(SupportedLanguage.RU);
            assertThat(Msg.of("turn.startButtons.playStrategyCard.button")
                            .with("strategyCard", Helper.getSCName(3, game))
                            .build(SupportedLanguage.RU))
                    .isEqualTo("Разыграть «Политика»");
            assertThat(game.getSCName(3)).isEqualTo("Politics");
        }
    }

    @Test
    void planetTextsFollowTheLanguage() {
        var styx = Mapper.getPlanet("styx");
        assertThat(styx.localizedLegendaryAbilityText(SupportedLanguage.RU)).startsWith("Когда вы получаете");
        assertThat(styx.localizedLegendaryAbilityText(SupportedLanguage.EN)).startsWith("When you gain");

        var ocean = Mapper.getPlanet("ocean3");
        assertThat(ocean.localizedName(SupportedLanguage.RU)).isEqualTo("Глубоководная впадина");
        assertThat(ocean.getRepresentationEmbed(false, SupportedLanguage.RU)
                        .getFields()
                        .getLast()
                        .getValue())
                .startsWith("*Абиссальная впадина");
        assertThat(ocean.getRepresentationEmbed(false, SupportedLanguage.EN)
                        .getFields()
                        .getLast()
                        .getValue())
                .startsWith("The Abyssal zone");
    }

    @Test
    void fracturePositionsCanBeReadAndTypedInRussian() {
        Tile tile = new Tile("fracture4", "frac4");
        assertThat(tile.getRepresentationForButtons(SupportedLanguage.RU)).startsWith("разлом4 (");
        assertThat(tile.getRepresentationForButtons(SupportedLanguage.EN)).startsWith("frac4 (");
        assertThat(FracturePositions.localized("frac12 → 305", SupportedLanguage.RU))
                .isEqualTo("разлом12 → 305");
        assertThat(FracturePositions.localized("<:frac4:123> /frac4.png fracture4", SupportedLanguage.RU))
                .isEqualTo("<:frac4:123> /frac4.png fracture4");
        assertThat(Helper.getListFromCSV("Разлом4, фрак12, frac5, 305"))
                .containsExactly("frac4", "frac12", "frac5", "305");

        Game game = new Game();
        game.setTile(tile);
        for (String typed : List.of("разлом4", "Разлом4", "frac4")) {
            assertThat(TileHelper.getTile(null, typed, game)).as(typed).isSameAs(tile);
            assertThat(game.getTileFromPositionOrAlias(typed)).as(typed).isSameAs(tile);
        }
    }

    @Test
    void importedLoreIsRussian() {
        var text = Mapper.getLocalizedText();
        int lore = 0;
        for (var faction : Mapper.getFactionsValues()) {
            for (String field : List.of("lore", "quotes")) {
                String russian = text.field(ModelType.FACTION, faction.getAlias(), field, null, SupportedLanguage.RU);
                if (russian == null) continue;
                assertThat(russian).as(faction.getAlias() + " " + field).containsPattern("[А-Яа-я]{3}");
                assertThat(russian).as(faction.getAlias() + " " + field).doesNotContain(" the ");
                if ("lore".equals(field)) lore++;
            }
        }
        assertThat(lore).isEqualTo(25);
        assertThat(text.field(ModelType.GALACTIC_EVENT, "age_exploration", "flavorText", null, SupportedLanguage.RU))
                .startsWith("«Почти достал");
    }

    @Test
    void expeditionButtonIsTranslated() {
        Msg label = Msg.of("common.expeditions.remaining.button").with("count", 4);
        assertThat(label.build(SupportedLanguage.RU)).isEqualTo("Отправиться в экспедицию (осталось: 4)");
        assertThat(label.build(SupportedLanguage.EN)).isEqualTo("Do an Expedition (4 Remaining)");
    }

    @Test
    void officialCardNotesAreRussian() {
        Set<ComponentSource> official = Set.of(
                ComponentSource.base,
                ComponentSource.pok,
                ComponentSource.thunders_edge,
                ComponentSource.codex1,
                ComponentSource.codex2,
                ComponentSource.codex3,
                ComponentSource.codex4);
        assertThat(Mapper.getSecretObjectives().values())
                .filteredOn(card -> card.getNotes() != null && official.contains(card.getSource()))
                .isNotEmpty()
                .allSatisfy(card ->
                        assertThat(card.localizedNotes(SupportedLanguage.RU)).matches("(?s).*[А-Яа-я].*"));
        assertThat(Mapper.getActionCards().values())
                .filteredOn(card -> card.getNotes() != null && official.contains(card.getSource()))
                .isNotEmpty()
                .allSatisfy(card ->
                        assertThat(card.localizedNotes(SupportedLanguage.RU)).matches("(?s).*[А-Яа-я].*"));
    }

    // Card ids and source codes are English words that a Russian reader cannot use.
    @Test
    void cardFootersShowARussianSourceWithoutTheCardId() {
        var card = Mapper.getActionCard("crashlanding");
        var unit = Mapper.getUnit("dreadnought2");

        assertThat(card.getRepresentationEmbed(true, false, null, SupportedLanguage.RU)
                        .getFooter()
                        .getText())
                .isEqualTo("Источник: «Грозовой Рубеж»");
        assertThat(card.getRepresentationEmbed(true, false, null, SupportedLanguage.EN)
                        .getFooter()
                        .getText())
                .isEqualTo("ID: crashlanding    Source: thunders_edge");
        assertThat(Mapper.getStrategyCard("pok7technology")
                        .getRepresentationEmbed(true, SupportedLanguage.RU)
                        .getFooter()
                        .getText())
                .isEqualTo("Источник: Базовая игра");
        assertThat(Msg.of("common.embed.unit.footer")
                        .with("id", unit.getAlias())
                        .with("aliases", "dn")
                        .with("source", "base")
                        .build(SupportedLanguage.RU))
                .isEqualTo("Источник: Базовая игра");
    }
}
