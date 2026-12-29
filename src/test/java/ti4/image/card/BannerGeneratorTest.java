package ti4.image.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mockStatic;

import java.awt.Graphics2D;
import java.util.Set;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.utils.FileUpload;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import ti4.game.Game;
import ti4.image.draw.OutlinedText;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class BannerGeneratorTest extends BaseTi4Test {
    @ParameterizedTest
    @CsvSource({
        "ru, arborec, 3, АРБОРЕК",
        "ru, jolnar, 12, ЖОЛ-НАРСКИЕ УНИВЕРСИТЕТЫ",
        "ru, keleresa, 4, КЕЛЕРЫ",
        "ru, franken1, 5, СВОЯ ФРАКЦИЯ",
        "en, arborec, 3, THE ARBOREC",
        "en, keleresm, 8, THE COUNCIL KELERES"
    })
    void factionBannerUsesGameLanguage(String language, String faction, int initiative, String expected)
            throws Exception {
        Game game = new Game();
        game.setLanguage(language);
        game.setRound(2);
        var player = game.addPlayer("1", "Alice");
        player.setFaction(game, faction);
        player.setColor("green");
        player.setSCs(Set.of(initiative));
        player.setInRoundTurnCount(3);
        if ("franken1".equals(faction)) player.setDisplayName("Своя фракция");

        try (var drawing = mockStatic(OutlinedText.class, CALLS_REAL_METHODS);
                var messages = mockStatic(MessageHelper.class)) {
            BannerGenerator.drawFactionBanner(player);

            var label = ArgumentCaptor.forClass(String.class);
            drawing.verify(
                    () -> OutlinedText.draw(
                            any(Graphics2D.class),
                            label.capture(),
                            anyInt(),
                            anyInt(),
                            any(),
                            any(),
                            any(),
                            any(),
                            any()),
                    atLeastOnce());
            assertThat(String.join(" ", label.getAllValues())).isEqualTo(expected + " #" + initiative);
            var file = ArgumentCaptor.forClass(FileUpload.class);
            messages.verify(
                    () -> MessageHelper.sendFileUploadToChannel(nullable(MessageChannel.class), file.capture()));
            try (var upload = file.getValue()) {
                if ("ru".equals(language)) {
                    assertThat(upload.getDescription())
                            .containsIgnoringCase(expected)
                            .contains("Ход 3 в раунде 2");
                } else {
                    assertThat(upload.getDescription()).endsWith("'s 3rd turn");
                }
            }
        }
    }
}
