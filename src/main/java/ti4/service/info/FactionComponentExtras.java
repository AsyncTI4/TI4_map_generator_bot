package ti4.service.info;

import java.util.List;
import java.util.Map;
import ti4.draft.DraftItem;

public interface FactionComponentExtras {

    String faction();

    List<ExtraCards> extras();

    default Map<String, DraftItem> replacements() {
        return Map.of();
    }
}
