package ti4.i18n.leak;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.helpers.ButtonHelper;
import ti4.i18n.SearchText;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.explore.ExploreService;
import ti4.testUtils.BaseTi4Test;
import ti4.website.AsyncTi4WebsiteHelper;

class RussianMessageLeakTest extends BaseTi4Test {
    @Test
    void mapButtonsKeepTheirActionsAndSegmentWithoutTriggeringTheDetector() {
        Game game = new Game();
        game.setName("test");
        try (var website = mockStatic(AsyncTi4WebsiteHelper.class)) {
            website.when(AsyncTi4WebsiteHelper::uploadsEnabled).thenReturn(true);
            var english = Buttons.mapImageButtons(game, "north");
            game.setLanguage("ru");
            var russian = Buttons.mapImageButtons(game, "north");
            assertThat(russian)
                    .extracting(Button::getCustomId)
                    .containsExactlyElementsOf(
                            english.stream().map(Button::getCustomId).toList())
                    .contains("showGameAgain_north", "offerDeckButtons", "gameInfoButtons", "cardsInfo");
            assertThat(russian.getFirst().getUrl()).isEqualTo("https://asyncti4.com/game/test/newui");
            assertThat(russian).extracting(Button::getLabel).noneMatch(EnglishText::isEnglishLabel);
            assertThat(english).extracting(Button::getLabel).contains("Show Decks", "Refresh Map");
            game.setFowMode(true);
            var fog = Buttons.mapImageButtons(game);
            assertThat(fog).extracting(Button::getLabel).allMatch(SearchText::hasCyrillic);
            assertThat(fog)
                    .extracting(Button::getCustomId)
                    .containsExactly("cardsInfo", "offerDeckButtons", "showGameAgain");
        }
    }

    @Test
    void theMercenaryDeckButtonAndItsReplyAreRussian() {
        Game game = new Game();
        game.setName("test");
        game.setMercenariesForHireMode(true);
        game.addPlayer("1", "Alice").setFaction(game, "sol");
        game.getPlayer("1").setColor("blue");
        String commander = "letnevcommander";
        game.setStoredValue("mercCommander", commander);
        String russianName = Mapper.getLeader(commander).localizedName(SupportedLanguage.RU);
        game.setLanguage("ru");

        assertThat(Buttons.mapImageButtons(game))
                .filteredOn(button -> "showTopOfMercDeck".equals(button.getCustomId()))
                .extracting(Button::getLabel)
                .containsExactly("Верхняя карта колоды наёмников");
        assertThat(replyToMercenaryDeckButton(game)).isEqualTo("Верхняя карта колоды наёмников: " + russianName);
        game.setLanguage("en");
        assertThat(replyToMercenaryDeckButton(game)).isEqualTo("The top of the deck is Letnev Commander");
    }

    private static String replyToMercenaryDeckButton(Game game) {
        MessageChannelUnion channel = mock(MessageChannelUnion.class);
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);
        when(event.getMessageChannel()).thenReturn(channel);
        try (var messages = mockStatic(MessageHelper.class)) {
            ButtonHelper.showTopOfMercDeck(event, game);
            var sent = ArgumentCaptor.forClass(String.class);
            messages.verify(() -> MessageHelper.sendMessageToChannel(eq((MessageChannel) channel), sent.capture()));
            return sent.getValue();
        }
    }

    @Test
    void deckAndDiscardShowLocalizedNamesAndRulesWithOriginalCardIds() {
        Game game = new Game();
        game.setLanguage("ru");
        game.setExploreDeck(List.of("cm1", "cm2"));
        game.setExploreDiscard(List.of("exp1"));
        MessageChannel channel = mock(MessageChannel.class);
        try (var messages = mockStatic(MessageHelper.class)) {
            ExploreService.secondHalfOfExpInfo(List.of("hazardous"), channel, null, game, false, true);
            var sent = ArgumentCaptor.forClass(String.class);
            messages.verify(() -> MessageHelper.sendMessageToChannel(eq(channel), sent.capture()));
            assertThat(sent.getValue()).contains("`cm1`, `cm2`", "`exp1`").doesNotContain("(Hazardous)");
            for (String id : List.of("cm1", "exp1")) {
                var card = Mapper.getExplore(id);
                assertThat(sent.getValue())
                        .contains(card.localizedName(SupportedLanguage.RU), card.localizedText(SupportedLanguage.RU))
                        .doesNotContain(card.getName(), card.getText());
            }
            assertThat(EnglishText.hasEnglishPhrase(sent.getValue())).isFalse();
        }
    }

    @Test
    void frankenComponentsUseTranslatedNamesAndDescriptions() {
        var ability = Mapper.getAbility("orbital_drop");
        var unit = Mapper.getUnit("dreadnought2");
        assertThat(ability.getRepresentation(SupportedLanguage.RU))
                .contains(ability.localizedName(SupportedLanguage.RU))
                .doesNotContain(ability.getName(), ability.getWindowEffect().orElseThrow());
        assertThat(unit.getUnitRepresentation(SupportedLanguage.RU))
                .contains(unit.localizedName(SupportedLanguage.RU))
                .doesNotContain(unit.getName(), unit.getAbility().orElseThrow());
    }
}
