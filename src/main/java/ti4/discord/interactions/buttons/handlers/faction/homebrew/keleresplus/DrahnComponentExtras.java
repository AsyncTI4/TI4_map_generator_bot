package ti4.discord.interactions.buttons.handlers.faction.homebrew.keleresplus;

import java.util.List;
import ti4.draft.DraftCategory;
import ti4.service.info.ExtraCardText;
import ti4.service.info.ExtraCards;
import ti4.service.info.FactionComponentExtras;

public final class DrahnComponentExtras implements FactionComponentExtras {

    @Override
    public String faction() {
        return "drahn";
    }

    @Override
    public List<ExtraCards> extras() {
        return List.of(
                ExtraCards.heroesOffTheSheet(DraftCategory.ABILITY, "mercenaryties", faction()),
                ExtraCards.cards(
                        DraftCategory.ABILITY, "shadowoperatives", ExtraCardText.planets(faction(), "nevermore")));
    }
}
