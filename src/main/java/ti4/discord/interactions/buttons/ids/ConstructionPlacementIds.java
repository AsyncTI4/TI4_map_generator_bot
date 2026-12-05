package ti4.discord.interactions.buttons.ids;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.components.buttons.Button;
import org.apache.commons.lang3.StringUtils;

public final class ConstructionPlacementIds {

    public static final String PREFIX = "place_construction_";
    private static final String PLACE = "place_";

    private ConstructionPlacementIds() {}

    public static List<Button> forConstructionPrompt(List<Button> placeButtons) {
        return placeButtons.stream()
                .map(button -> button.withCustomId(forConstructionPrompt(button.getCustomId())))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    static String forConstructionPrompt(String placeId) {
        return StringUtils.replaceOnce(placeId, PLACE, PREFIX);
    }

    public static String toPlaceId(String buttonID) {
        return PLACE + StringUtils.removeStart(buttonID, PREFIX);
    }
}
