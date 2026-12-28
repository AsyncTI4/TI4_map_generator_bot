package ti4.image.playerarea;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/**
 * Player area label widths used to be fixed numbers. EN stays pinned to them; PSEUDO measures, so measuring today's
 * English labels through PSEUDO checks the paddings against the real TI font.
 */
class LayoutConstantsTest extends BaseTi4Test {

    private static final List<SupportedLanguage> ENGLISH_LABEL_LANGUAGES =
            List.of(SupportedLanguage.EN, SupportedLanguage.PSEUDO);

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void needsToFollowLabelKeepsItsOldWidth(boolean antialiased) {
        Graphics2D g2 = graphics(antialiased);
        for (SupportedLanguage language : ENGLISH_LABEL_LANGUAGES) {
            assertEquals(
                    165, FollowAndNeighboursLine.followLabelWidth(language, g2, "Needs to Follow: "), language.tag());
        }
        g2.dispose();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void neighboursLabelKeepsItsOldWidth(boolean antialiased) {
        Graphics2D g2 = graphics(antialiased);
        for (SupportedLanguage language : ENGLISH_LABEL_LANGUAGES) {
            assertEquals(115, FollowAndNeighboursLine.neighbourLabelWidth(language, g2, "Neighbors: "), language.tag());
        }
        g2.dispose();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void noNeighboursLabelIsWiderThanTheOldWidthSoEnglishStaysPinned(boolean antialiased) {
        Graphics2D g2 = graphics(antialiased);
        // "No Neighbors" measures about 131 px at ti(20), already past the old 115. Today nothing is drawn right after
        // it except an optional guild-ship "(" 27 px further on, so English keeps 115 by pinning, not by measuring.
        assertEquals(115, FollowAndNeighboursLine.neighbourLabelWidth(SupportedLanguage.EN, g2, "No Neighbors"));
        assertTrue(FollowAndNeighboursLine.neighbourLabelWidth(SupportedLanguage.PSEUDO, g2, "No Neighbors") > 115);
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
