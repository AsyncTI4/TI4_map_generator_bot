package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import ti4.draft.DraftCategory;
import ti4.model.AbilityModel;
import ti4.model.Mapper;
import ti4.model.TechSpecialtyModel.TechSpecialty;
import ti4.service.info.ExtraCardText;
import ti4.service.info.ExtraCards;
import ti4.service.info.FactionComponentExtras;

public final class MigoComponentExtras implements FactionComponentExtras {

    @Override
    public String faction() {
        return "migo";
    }

    @Override
    public List<ExtraCards> extras() {
        return List.of(ExtraCards.cards(DraftCategory.ABILITY, "harvest", harvestCards()));
    }

    private List<TextDisplay> harvestCards() {
        return MigoAbilityHandler.HARVEST_CARDS.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.naturalOrder()))
                .map(entry -> harvestCard(entry.getKey(), Mapper.getAbility(entry.getValue())))
                .toList();
    }

    private TextDisplay harvestCard(TechSpecialty color, AbilityModel card) {
        String text = card.getPermanentEffect().orElse("");
        if (card.getWindow().isPresent()) {
            text += (text.isEmpty() ? "" : "\n") + "*" + card.getWindow().get() + ":* "
                    + card.getWindowEffect().orElse("");
        }
        return ExtraCardText.card(
                faction(),
                card.getSource(),
                color.getEmoji() + " " + ExtraCardText.typed("Harvest", card.getName()),
                text,
                card.getNotes());
    }
}
