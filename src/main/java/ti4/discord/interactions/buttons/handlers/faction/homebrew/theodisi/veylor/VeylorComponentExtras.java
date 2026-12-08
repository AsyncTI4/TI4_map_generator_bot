package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor;

import java.util.List;
import ti4.draft.DraftCategory;
import ti4.service.info.ExtraCardText;
import ti4.service.info.ExtraCards;
import ti4.service.info.FactionComponentExtras;

public final class VeylorComponentExtras implements FactionComponentExtras {

    @Override
    public String faction() {
        return "veylor";
    }

    @Override
    public List<ExtraCards> extras() {
        return List.of(
                ExtraCards.cards(DraftCategory.TECH, "thveylorg", ExtraCardText.planets(faction(), "innersanctum")));
    }
}
