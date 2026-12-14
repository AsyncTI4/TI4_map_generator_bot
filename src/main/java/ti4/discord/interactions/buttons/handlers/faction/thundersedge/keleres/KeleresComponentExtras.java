package ti4.discord.interactions.buttons.handlers.faction.thundersedge.keleres;

import java.util.List;
import java.util.Map;
import ti4.draft.DraftCategory;
import ti4.draft.DraftItem;
import ti4.model.Source.ComponentSource;
import ti4.service.info.ExtraCardText;
import ti4.service.info.ExtraCards;
import ti4.service.info.FactionComponentExtras;

public final class KeleresComponentExtras implements FactionComponentExtras {

    private final String faction;

    public KeleresComponentExtras(String faction) {
        this.faction = faction;
    }

    @Override
    public String faction() {
        return faction;
    }

    @Override
    public List<ExtraCards> extras() {
        return List.of(ExtraCards.cards(
                DraftCategory.BREAKTHROUGH,
                "keleresbt",
                List.of(ExtraCardText.planet(faction, ComponentSource.thunders_edge, "custodiavigilia"))));
    }

    @Override
    public Map<String, DraftItem> replacements() {
        return Map.of(DraftCategory.TECH + ":iihq", DraftItem.generate(DraftCategory.TECH, "executiveorder"));
    }
}
