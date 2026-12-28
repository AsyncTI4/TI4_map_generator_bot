package ti4.image.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ti4.i18n.SupportedLanguage;
import ti4.image.io.Fonts;
import ti4.testUtils.BaseTi4Test;

/**
 * The map's label offsets used to be fixed numbers. They are now measured, but never below the old number, so English
 * keeps its exact positions. EN is pinned to the old number without measuring; PSEUDO measures, so measuring today's
 * English labels through PSEUDO checks that each padding keeps English at the old number with the real TI font.
 */
class LayoutConstantsTest extends BaseTi4Test {

    private static final List<SupportedLanguage> ENGLISH_LABEL_LANGUAGES =
            List.of(SupportedLanguage.EN, SupportedLanguage.PSEUDO);

    // The drawn ACTIVE label is localized; the English word is passed in so PSEUDO still measures the English text.
    private static final String ENGLISH_ACTIVE = "ACTIVE";

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void turnOrderLabelsKeepTheirOldOffsets(boolean antialiased) {
        Graphics2D g2 = graphics(antialiased);
        for (SupportedLanguage language : ENGLISH_LABEL_LANGUAGES) {
            assertEquals(112, TurnOrderTracker.nextUpOffset(language, g2, ENGLISH_ACTIVE), language.tag());
            assertEquals(190, TurnOrderTracker.labelsWidth(language, g2, ENGLISH_ACTIVE, "NEXT UP"), language.tag());
        }
        g2.dispose();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void afkLabelKeepsItsOldOffsetAfterActive(boolean antialiased) {
        Graphics2D g2 = graphics(antialiased);
        g2.setFont(Fonts.ti(32));
        for (SupportedLanguage language : ENGLISH_LABEL_LANGUAGES) {
            assertEquals(124, AnchorStats.afkOffset(language, g2, ENGLISH_ACTIVE), language.tag());
        }
        assertEquals(Fonts.ti(32), g2.getFont(), "measuring must not change the font");
        g2.dispose();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void priorityTrackLabelKeepsItsOldWidth(boolean antialiased) {
        Graphics2D g2 = graphics(antialiased);
        for (SupportedLanguage language : ENGLISH_LABEL_LANGUAGES) {
            assertEquals(360, PriorityTrackSection.labelWidth(language, g2, "SPEAKER:"), language.tag());
            assertEquals(360, PriorityTrackSection.labelWidth(language, g2, "PRIORITY:"), language.tag());
        }
        g2.dispose();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void aLongerLabelPushesTheTrackRight(boolean antialiased) {
        Graphics2D g2 = graphics(antialiased);
        String longLabel = "PRIORITY PRIORITY:";
        assertTrue(PriorityTrackSection.labelWidth(SupportedLanguage.RU, g2, longLabel) > 360);
        assertEquals(360, PriorityTrackSection.labelWidth(SupportedLanguage.EN, g2, longLabel));
        g2.dispose();
    }

    private static Graphics2D graphics(boolean antialiased) {
        Graphics2D g2 = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB).createGraphics();
        if (antialiased) {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        }
        return g2;
    }
}
