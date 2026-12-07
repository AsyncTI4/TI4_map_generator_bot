package ti4.discord.interactions.buttons.handlers.faction.discordantstars.toldar;

import java.util.List;
import ti4.draft.DraftCategory;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.service.game.MonumentsService;
import ti4.service.info.ExtraCards;
import ti4.service.info.FactionComponentExtras;

public final class ToldarComponentExtras implements FactionComponentExtras {

    @Override
    public String faction() {
        return "toldar";
    }

    private static final String HONOR = "toldar_monumenthonor";
    private static final String DISHONOR = "toldar_monumentdishonor";

    @Override
    public List<ExtraCards> extras() {
        return List.of(
                otherMonumentSide(),
                ExtraCards.components(
                        DraftCategory.ABILITY,
                        "the_code",
                        DraftCategory.ABILITY,
                        "bestow",
                        "reflect",
                        "ascend",
                        "thwart",
                        "deceive",
                        "scourge"));
    }

    private static ExtraCards otherMonumentSide() {
        UnitModel shown = MonumentsService.getFactionMonument(Mapper.getFaction("toldar"));
        boolean honorShown = shown == null || HONOR.equals(shown.getId());
        String after = honorShown ? HONOR : DISHONOR;
        String other = honorShown ? DISHONOR : HONOR;
        return ExtraCards.components(DraftCategory.MONUMENT, after, DraftCategory.MONUMENT, other);
    }
}
