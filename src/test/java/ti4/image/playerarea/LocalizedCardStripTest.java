package ti4.image.playerarea;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ti4.game.Game;
import ti4.i18n.DataTranslations;
import ti4.i18n.Lang;
import ti4.i18n.LocalizedText;
import ti4.i18n.SupportedLanguage;
import ti4.image.draw.WebsiteOverlays;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class LocalizedCardStripTest extends BaseTi4Test {
    @Test
    void planetAndTechnologyStripsUseTranslatedShortNames(@TempDir Path overlays) throws IOException {
        Path planets = Files.createDirectories(overlays.resolve("ru/planets"));
        Path techs = Files.createDirectories(overlays.resolve("ru/technologies"));
        Files.writeString(planets.resolve("test.json"), """
                {"mr": {"shortName": "Сверхдальнеепространство"}}
                """);
        Files.writeString(techs.resolve("test.json"), """
                {"aida": {"shortName": "Испытание усиленного интеллекта"}}
                """);
        var translations = new LocalizedText(DataTranslations.load(overlays));
        Game russian = new Game();
        Game english = new Game();
        BufferedImage defaults = drawNames(english);

        try (var mapper = mockStatic(Mapper.class, CALLS_REAL_METHODS);
                var lang = mockStatic(Lang.class, CALLS_REAL_METHODS)) {
            mapper.when(Mapper::getLocalizedText).thenReturn(translations);
            lang.when(() -> Lang.of(russian)).thenReturn(SupportedLanguage.RU);

            BufferedImage localized = drawNames(russian);
            assertThat(pixels(localized, 5, 26)).isNotEqualTo(pixels(defaults, 5, 26));
            assertThat(pixels(localized, 55, 46)).isNotEqualTo(pixels(defaults, 55, 46));
            assertThat(pixels(localized, 0, 110)).isEqualTo(pixels(drawNames(russian), 0, 110));
            assertThat(pixels(drawNames(english), 0, 110)).isEqualTo(pixels(defaults, 0, 110));

            mapper.when(Mapper::getLocalizedText).thenReturn(new LocalizedText(DataTranslations.empty()));
            assertThat(pixels(drawNames(russian), 0, 110)).isEqualTo(pixels(defaults, 0, 110));
        }
    }

    private static BufferedImage drawNames(Game game) {
        var image = new BufferedImage(110, 166, BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            var context = PlayerAreaContext.publicView(graphics, game, new WebsiteOverlays());
            PlanetCard.drawName(context, Mapper.getPlanet("mr"), 5, 12);
            TechCards.drawName(context, Mapper.getTech("aida"), 55, 12);
            return image;
        } finally {
            graphics.dispose();
        }
    }

    private static int[] pixels(BufferedImage image, int x, int width) {
        return image.getRGB(x, 0, width, image.getHeight(), null, 0, width);
    }
}
