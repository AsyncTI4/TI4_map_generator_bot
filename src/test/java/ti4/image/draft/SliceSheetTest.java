package ti4.image.draft;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import ti4.game.Tile;
import ti4.i18n.SupportedLanguage;
import ti4.model.MapTemplateModel;
import ti4.model.Mapper;
import ti4.service.milty.MiltyDraftSlice;
import ti4.service.milty.MiltyDraftTile;
import ti4.testUtils.BaseTi4Test;

class SliceSheetTest extends BaseTi4Test {

    @Test
    void sliceTilesUseTheArtOfTheGameLanguage() {
        BufferedImage english = render(SupportedLanguage.EN);
        BufferedImage russian = render(SupportedLanguage.RU);

        assertThat(pixels(russian)).hasSameSizeAs(pixels(english)).isNotEqualTo(pixels(english));
    }

    private static BufferedImage render(SupportedLanguage language) {
        MapTemplateModel template = Mapper.getMapTemplate("6pStandard");
        MiltyDraftSlice slice = new MiltyDraftSlice();
        slice.setName("A");
        slice.setTiles(Stream.of("19", "20", "27", "39", "41")
                .map(SliceSheetTest::tile)
                .toList());
        return SliceSheet.render(template, List.of(SliceSheet.Card.hidden(slice, false)), language);
    }

    private static MiltyDraftTile tile(String id) {
        MiltyDraftTile draftTile = new MiltyDraftTile();
        draftTile.setTile(new Tile(id, "none"));
        return draftTile;
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }
}
