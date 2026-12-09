package ti4.service.strategycard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.StrategyCardModel;
import ti4.testUtils.BaseTi4Test;

class StrategyCardImagePostingTest extends BaseTi4Test {
    private final MessageChannel channel = mock(MessageChannel.class);

    @ParameterizedTest
    @CsvSource({
        "base2, base_game_2.png",
        "pok2diplomacy, pok_2.png",
        "base4, base_game_4.png",
        "pok4construction, pok_4.png",
        "te4construction, te_4.png",
        "te6warfare, te_6.png",
        "tf1, tf1.png",
        "tf8, tf8.png"
    })
    void russianUploadsTheArtForTheExactCardVariant(String cardId, String filename) {
        StrategyCardModel card = Mapper.getStrategyCard(cardId);

        try (var messages = mockStatic(MessageHelper.class)) {
            assertThat(PlayStrategyCardService.sendStrategyCardImage(channel, card, SupportedLanguage.RU))
                    .isTrue();

            messages.verify(() -> MessageHelper.sendFileToChannel(
                    eq(channel),
                    argThat(file -> filename.equals(file.getName())
                            && "ru".equals(file.getParentFile().getName())
                            && file.isFile())));
            messages.verifyNoMoreInteractions();
        }
    }

    @ParameterizedTest
    @EnumSource(
            value = SupportedLanguage.class,
            names = {"EN", "PSEUDO"})
    void otherLanguagesUseTheDefaultUrl(SupportedLanguage language) {
        StrategyCardModel card = Mapper.getStrategyCard("pok1leadership");

        try (var messages = mockStatic(MessageHelper.class)) {
            assertThat(PlayStrategyCardService.sendStrategyCardImage(channel, card, language))
                    .isTrue();

            messages.verify(() -> MessageHelper.sendMessageToChannel(channel, card.getImageFileUrl()));
            messages.verifyNoMoreInteractions();
        }
    }

    @Test
    void russianFallsBackToTheDefaultArtForAnUntranslatedCard() {
        StrategyCardModel card = Mapper.getStrategyCard("anarchy1");

        try (var messages = mockStatic(MessageHelper.class)) {
            assertThat(PlayStrategyCardService.sendStrategyCardImage(channel, card, SupportedLanguage.RU))
                    .isTrue();

            messages.verify(() -> MessageHelper.sendMessageToChannel(channel, card.getImageFileUrl()));
            messages.verifyNoMoreInteractions();
        }
    }

    @Test
    void missingArtLeavesTheExistingEmbedFallbackAvailable() {
        StrategyCardModel card = new StrategyCardModel();

        try (var messages = mockStatic(MessageHelper.class)) {
            assertThat(PlayStrategyCardService.sendStrategyCardImage(channel, card, SupportedLanguage.RU))
                    .isFalse();

            messages.verifyNoInteractions();
        }
    }
}
