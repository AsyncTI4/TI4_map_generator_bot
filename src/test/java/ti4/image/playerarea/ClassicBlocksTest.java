package ti4.image.playerarea;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class ClassicBlocksTest {

    @Test
    void everyClassicBlockIsRecognisedByItsMethod() {
        List<String> methods = ClassicBlocks.classicMethods();
        // the classic lists stay as they are; the new look reads them and recognises each block by its method
        assertThat(methods).isNotEmpty().doesNotContain("Other");
        assertThat(methods).contains("LeaderCards.draw", "HallowedTokens.draw", "StasisCards.drawGenSynthesis");
    }

    @Test
    void namesTheNewLookReliesOnStillExistInTheClassicLists() {
        // fails only when a classic block method listed in ClassicBlocks is renamed or removed
        List<String> methods = ClassicBlocks.classicMethods();
        assertThat(methods).containsAll(ClassicBlocks.REDRAWN_BY_V2);
        assertThat(methods).containsAll(ClassicBlocks.CAPTIONS.keySet());
    }

    @Test
    void blocksTheNewLookDoesNotRedrawBecomeCaptionedTiles() {
        List<String> captions = ClassicBlocks.rightTiles().stream()
                .map(ClassicBlocks.RightTile::caption)
                .toList();
        // a block added to the classic list shows up as a tile with a caption made from its name
        assertThat(captions).contains("Hallowed tokens", "Monument", "Tyrant & group");
        assertThat(captions).doesNotContain("Reinforcements", "Speaker and tyrant", "Gen synthesis", "Corsairs cove");
        assertThat(ClassicBlocks.stripTiles())
                .extracting(ClassicBlocks.StripTile::caption)
                .contains("Blueprints", "Omen dice", "Veiled cards")
                .doesNotContain("Leader cards", "Tech cards");
        assertThat(ClassicBlocks.captionFromMethod("ValefarZTokens.draw")).isEqualTo("Valefar z tokens");
    }
}
