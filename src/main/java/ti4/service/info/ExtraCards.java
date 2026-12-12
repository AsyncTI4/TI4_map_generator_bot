package ti4.service.info;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import ti4.draft.DraftCategory;
import ti4.draft.DraftItem;
import ti4.model.FactionModel;
import ti4.model.LeaderModel;
import ti4.model.Mapper;

public record ExtraCards(String afterCard, List<DraftItem> components, List<TextDisplay> cards) {

    public static ExtraCards components(
            DraftCategory afterCategory, String afterId, DraftCategory category, String... ids) {
        List<DraftItem> components =
                Arrays.stream(ids).map(id -> DraftItem.generate(category, id)).toList();
        return new ExtraCards(afterCategory + ":" + afterId, components, List.of());
    }

    public static ExtraCards heroesOffTheSheet(DraftCategory afterCategory, String afterId, String faction) {
        FactionModel factionModel = Mapper.getFaction(faction);
        String[] heroes = Mapper.getLeaders().values().stream()
                .filter(leader -> faction.equals(leader.getFaction()))
                .filter(leader -> "hero".equals(leader.getType()))
                .filter(leader -> !factionModel.getLeaders().contains(leader.getId()))
                .sorted(Comparator.comparing(LeaderModel::getName))
                .map(LeaderModel::getId)
                .toArray(String[]::new);
        return components(afterCategory, afterId, DraftCategory.HERO, heroes);
    }

    public static ExtraCards cards(DraftCategory afterCategory, String afterId, List<TextDisplay> cards) {
        return new ExtraCards(afterCategory + ":" + afterId, List.of(), cards);
    }
}
