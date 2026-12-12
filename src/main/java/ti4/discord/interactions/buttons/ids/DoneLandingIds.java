package ti4.discord.interactions.buttons.ids;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Message;

public final class DoneLandingIds {

    public static final String PREFIX = "doneLanding_";
    private static final String MOVED_ALL_UNITS = "_movedAll";

    private DoneLandingIds() {}

    public static String of(String position, boolean movedAllUnitsPrompt) {
        return PREFIX + position + (movedAllUnitsPrompt ? MOVED_ALL_UNITS : "");
    }

    public static boolean matches(String handlerId, String position) {
        return of(position, false).equals(handlerId) || of(position, true).equals(handlerId);
    }

    public static boolean echoesPrompt(String buttonID) {
        return !buttonID.endsWith(MOVED_ALL_UNITS);
    }

    public static boolean onMovedAllUnitsPrompt(Message message) {
        return carriesMovedAllUnitsFlag(message.getComponentTree().findAll(Button.class).stream()
                .map(Button::getCustomId)
                .toList());
    }

    static boolean carriesMovedAllUnitsFlag(List<String> customIds) {
        return customIds.stream().anyMatch(id -> id != null && id.contains(PREFIX) && id.endsWith(MOVED_ALL_UNITS));
    }
}
