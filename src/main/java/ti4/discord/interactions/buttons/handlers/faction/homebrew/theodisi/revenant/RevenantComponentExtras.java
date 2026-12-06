package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import ti4.draft.DraftCategory;
import ti4.draft.DraftItem;
import ti4.service.info.ExtraCards;
import ti4.service.info.FactionComponentExtras;

public final class RevenantComponentExtras implements FactionComponentExtras {

    private static final String ANCHOR = DraftCategory.BREAKTHROUGH + ":revenantbt";

    @Override
    public String faction() {
        return "revenant";
    }

    @Override
    public List<ExtraCards> extras() {
        List<ExtraCards> extras = new ArrayList<>();
        pantheons().forEach((name, leaders) -> {
            extras.add(new ExtraCards(ANCHOR, List.of(), List.of(TextDisplay.of("### " + name))));
            extras.add(new ExtraCards(
                    ANCHOR, leaders.stream().map(this::leaderCard).toList(), List.of()));
        });
        return extras;
    }

    private DraftItem leaderCard(String leaderId) {
        DraftCategory category = leaderId.endsWith("agent")
                ? DraftCategory.AGENT
                : leaderId.endsWith("commander") ? DraftCategory.COMMANDER : DraftCategory.HERO;
        return DraftItem.generate(category, leaderId);
    }

    private static Map<String, List<String>> pantheons() {
        Map<String, List<String>> pantheons = new LinkedHashMap<>();
        pantheons.put("Pantheon of Exploration", RevenantAbilityHandler.SET_ONE);
        pantheons.put("Pantheon of War", RevenantAbilityHandler.SET_TWO);
        pantheons.put("Pantheon of Production", RevenantAbilityHandler.SET_THREE);
        pantheons.put("Pantheon of Wisdom", RevenantAbilityHandler.SET_FOUR);
        pantheons.put("Pantheon of the People", RevenantAbilityHandler.SET_FIVE);
        return pantheons;
    }
}
