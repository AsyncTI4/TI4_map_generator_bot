package ti4.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.junit.jupiter.api.Test;
import ti4.logging.BotLogger;
import ti4.testUtils.BaseTi4Test;

class MapperTest extends BaseTi4Test {

    @Test
    void testMapperInit() {
        assertDoesNotThrow(
                Mapper::loadData,
                "Mapper failed to load data. This will prevent the bot from loading altogether and must be fixed.");
    }

    @Test
    void missingRequiredActionCardThrowsWithoutLogging() {
        try (var logger = mockStatic(BotLogger.class)) {
            var exception = assertThrows(ActionCardNotFoundException.class, () -> Mapper.getActionCard("(117)"));

            assertEquals("The bot could not find a required action card.", exception.getMessage());
            assertTrue(ExceptionUtils.getStackTrace(exception).contains("Action card not found: (117)"));
            logger.verifyNoInteractions();
        }
    }

    @Test
    void missingOptionalActionCardReturnsNullWithoutLogging() {
        try (var logger = mockStatic(BotLogger.class)) {
            assertNull(Mapper.findActionCard("(117)"));

            logger.verifyNoInteractions();
        }
    }
}
