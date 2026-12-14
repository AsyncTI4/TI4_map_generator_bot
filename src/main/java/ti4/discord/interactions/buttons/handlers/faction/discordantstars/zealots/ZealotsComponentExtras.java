package ti4.discord.interactions.buttons.handlers.faction.discordantstars.zealots;

import java.util.List;
import ti4.draft.DraftCategory;
import ti4.service.info.ExtraCards;
import ti4.service.info.FactionComponentExtras;

public final class ZealotsComponentExtras implements FactionComponentExtras {

    @Override
    public String faction() {
        return "zealots";
    }

    @Override
    public List<ExtraCards> extras() {
        return List.of(ExtraCards.components(
                DraftCategory.MONUMENT, "rhodun_monument", DraftCategory.MONUMENT, "rhodun_monumentback"));
    }
}
