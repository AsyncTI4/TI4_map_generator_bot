package ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie;

import java.util.List;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import ti4.draft.DraftCategory;
import ti4.model.Source.ComponentSource;
import ti4.service.info.ExtraCardText;
import ti4.service.info.ExtraCards;
import ti4.service.info.FactionComponentExtras;

public final class XinComponentExtras implements FactionComponentExtras {

    @Override
    public String faction() {
        return "xin";
    }

    @Override
    public List<ExtraCards> extras() {
        return List.of(
                ExtraCards.components(DraftCategory.TECH, "dsxing", DraftCategory.TECH, "dsxingsteel", "dsxingstar"),
                ExtraCards.components(DraftCategory.TECH, "dsxiny", DraftCategory.TECH, "dsxinysteel", "dsxinystar"),
                ExtraCards.components(
                        DraftCategory.MECH, "xin_mech", DraftCategory.UNIT, "xin_mechsteel", "xin_mechstar"),
                ExtraCards.cards(DraftCategory.ABILITY, "intrigue", intrigueCards()));
    }

    private static List<TextDisplay> intrigueCards() {
        return XinIntrigues.ALL.stream()
                .map(intrigue -> ExtraCardText.card(
                        "xin",
                        ComponentSource.blue_reverie,
                        ExtraCardText.typed("Intrigue", intrigue.name()),
                        "Cost: " + intrigue.cost() + "\n" + intrigue.effect(),
                        null))
                .toList();
    }
}
