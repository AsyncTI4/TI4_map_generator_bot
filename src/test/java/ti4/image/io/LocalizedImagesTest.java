package ti4.image.io;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ti4.helpers.Storage;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Images redrawn with Russian words live in a "ru" subfolder and replace the English file of the same name. */
class LocalizedImagesTest extends BaseTi4Test {

    @Test
    void russianUsesTheRedrawnImageAndOtherwiseFallsBack() {
        String name = "token_speaker.png";
        assertThat(ImageResources.token(name, SupportedLanguage.RU)).contains("ru");
        assertThat(ImageResources.token(name, SupportedLanguage.EN)).isEqualTo(ImageResources.token(name));
        assertThat(ImageResources.token(name, SupportedLanguage.PSEUDO)).isEqualTo(ImageResources.token(name));

        String wordless = "token_gravityrift.png";
        assertThat(ImageResources.token(wordless, SupportedLanguage.RU))
                .isNotNull()
                .isEqualTo(ImageResources.token(wordless));
    }

    // Token placement and the numbers drawn on top are measured from the English image.
    @ParameterizedTest
    @ValueSource(strings = {"tokens", "general", "player_area"})
    void everyRedrawnImageKeepsTheSizeOfTheOriginal(String folder) throws Exception {
        File english = new File(Storage.getResourcePath(), folder);
        File[] redrawn = new File(english, "ru").listFiles((_, name) -> name.endsWith(".png"));
        assertThat(redrawn).isNotEmpty();
        for (File image : redrawn) {
            assertThat(size(image)).as(image.getName()).isEqualTo(size(new File(english, image.getName())));
        }
    }

    private static List<Integer> size(File file) throws Exception {
        BufferedImage image = ImageIO.read(file);
        return List.of(image.getWidth(), image.getHeight());
    }
}
