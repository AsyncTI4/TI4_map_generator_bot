package ti4.discord.interactions.buttons.handlers.faction.homebrew.gamma;

import java.util.List;
import ti4.draft.DraftCategory;
import ti4.service.info.ExtraCardText;
import ti4.service.info.ExtraCards;
import ti4.service.info.FactionComponentExtras;

public final class CladeComponentExtras implements FactionComponentExtras {

    @Override
    public String faction() {
        return "clade";
    }

    @Override
    public List<ExtraCards> extras() {
        return List.of(ExtraCards.cards(
                DraftCategory.BREAKTHROUGH, "cladebt", ExtraCardText.planets(faction(), "gammairridius")));
    }
}
