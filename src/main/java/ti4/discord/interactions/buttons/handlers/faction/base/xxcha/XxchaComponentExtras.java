package ti4.discord.interactions.buttons.handlers.faction.base.xxcha;

import java.util.List;
import java.util.Map;
import ti4.draft.DraftCategory;
import ti4.draft.DraftItem;
import ti4.service.info.ExtraCards;
import ti4.service.info.FactionComponentExtras;

public final class XxchaComponentExtras implements FactionComponentExtras {

    @Override
    public String faction() {
        return "xxcha";
    }

    @Override
    public List<ExtraCards> extras() {
        return List.of();
    }

    @Override
    public Map<String, DraftItem> replacements() {
        return Map.of(DraftCategory.HERO + ":xxchahero", DraftItem.generate(DraftCategory.HERO, "xxchahero-te"));
    }
}
