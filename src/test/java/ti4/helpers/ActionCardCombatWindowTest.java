package ti4.helpers;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ActionCardCombatWindowTest {
    @Test
    void includesCommitmentWindowsWithoutIncludingUnrelatedWindows() {
        assertTrue(
                ActionCardHelper.isCombatWindow("After another player commits units to land on a planet you control"));
        assertFalse(ActionCardHelper.isCombatWindow("At the start of the strategy phase"));
    }
}
