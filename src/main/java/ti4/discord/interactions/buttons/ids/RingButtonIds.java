package ti4.discord.interactions.buttons.ids;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class RingButtonIds {

    public static final String PREFIX = "ring_";
    private static final Pattern NUMBERED_RING = Pattern.compile("(?:^|_)ring_(\\d+)$");

    private RingButtonIds() {}

    public static String numberedRingId(int ring) {
        return PREFIX + ring;
    }

    public static Optional<String> ringNumber(String customId) {
        if (customId == null) return Optional.empty();
        Matcher matcher = NUMBERED_RING.matcher(customId);
        return matcher.find() ? Optional.of(matcher.group(1)) : Optional.empty();
    }
}
