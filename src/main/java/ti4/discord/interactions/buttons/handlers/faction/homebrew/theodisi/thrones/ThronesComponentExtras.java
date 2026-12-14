package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones;

import java.util.List;
import ti4.draft.DraftCategory;
import ti4.service.info.ExtraCardText;
import ti4.service.info.ExtraCards;
import ti4.service.info.FactionComponentExtras;

public final class ThronesComponentExtras implements FactionComponentExtras {

    @Override
    public String faction() {
        return "thrones";
    }

    @Override
    public List<ExtraCards> extras() {
        return List.of(
                ExtraCards.cards(
                        DraftCategory.ABILITY,
                        "thrones_of_ruin",
                        ExtraCardText.planets(faction(), ThronesLeadersHandler.THRONE_PLANETS.toArray(String[]::new))),
                ExtraCards.cards(
                        DraftCategory.BREAKTHROUGH, "thronesbt", ExtraCardText.planets(faction(), "aurelionstation")));
    }
}
