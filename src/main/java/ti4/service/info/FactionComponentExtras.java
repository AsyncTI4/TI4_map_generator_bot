package ti4.service.info;

import java.util.List;
import java.util.Map;
import net.dv8tion.jda.api.entities.MessageEmbed;
import ti4.draft.DraftItem;
import ti4.game.Game;

public interface FactionComponentExtras {

    String faction();

    List<ExtraCards> extras();

    default Map<String, DraftItem> replacements() {
        return Map.of();
    }

    default List<MessageEmbed> gameStateAfter(String anchor, Game game) {
        return List.of();
    }
}
