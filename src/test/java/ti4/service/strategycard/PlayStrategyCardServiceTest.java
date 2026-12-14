package ti4.service.strategycard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class PlayStrategyCardServiceTest {

    private static final Pattern WHOLE_MENTIONS = Pattern.compile("(<@&?\\d{18}>(, )?)+");

    @Test
    void anOverlongPingIsSplitBetweenMentionsNeverInsideOne() {
        // 120 role mentions is far past Discord's 2000 characters, so the ping needs several messages
        String ping = String.join(", ", Collections.nCopies(120, "<@&123456789012345678>"));

        List<String> parts = PlayStrategyCardService.pingMessages(ping);

        assertTrue(parts.size() > 1);
        parts.forEach(part -> {
            assertTrue(part.length() <= 2000, "part too long: " + part.length());
            assertTrue(WHOLE_MENTIONS.matcher(part).matches(), "a mention was cut: " + part);
        });
        assertEquals(ping, String.join("", parts));
    }
}
