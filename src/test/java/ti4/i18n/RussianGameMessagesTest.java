package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.junit.jupiter.api.Test;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.message.MessageHelper;
import ti4.model.ExploreModel;
import ti4.model.Mapper;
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
}
