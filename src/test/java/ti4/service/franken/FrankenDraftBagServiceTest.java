package ti4.service.franken;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import ti4.game.Game;

class FrankenDraftBagServiceTest {
    @Test
    void skipsBuildingStatusWithoutActiveBagDraft() {
        Game game = new Game();
        assertNull(game.getActiveBagDraft());

        assertDoesNotThrow(() -> FrankenDraftBagService.updateFinishedBuildingMessage(game));
    }
}
