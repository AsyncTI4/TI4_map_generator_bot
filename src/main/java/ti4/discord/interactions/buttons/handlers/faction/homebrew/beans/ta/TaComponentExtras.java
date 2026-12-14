package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta;

import java.util.List;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import org.apache.commons.lang3.StringUtils;
import ti4.draft.DraftCategory;
import ti4.model.AttachmentModel;
import ti4.model.Mapper;
import ti4.service.info.ExtraCardText;
import ti4.service.info.ExtraCards;
import ti4.service.info.FactionComponentExtras;

public final class TaComponentExtras implements FactionComponentExtras {

    private static final String DESIGN_SUFFIX = " (Design)";

    @Override
    public String faction() {
        return "ta";
    }

    @Override
    public List<ExtraCards> extras() {
        return List.of(
                ExtraCards.cards(
                        DraftCategory.ABILITY,
                        "planetary_reconfiguration",
                        TaAbilityHandler.ATTACHABLE_DESIGNS.stream()
                                .map(Mapper::getAttachmentInfo)
                                .map(design -> designCard(
                                        design,
                                        ExtraCardText.typed(
                                                "Design", StringUtils.removeEnd(design.getName(), DESIGN_SUFFIX))))
                                .toList()),
                ExtraCards.cards(
                        DraftCategory.HERO,
                        "tahero",
                        List.of(designCard(Mapper.getAttachmentInfo("designgrand"), "Grand Design"))));
    }

    private TextDisplay designCard(AttachmentModel design, String title) {
        return ExtraCardText.card(faction(), design.getSource(), title, design.getAbilityText(), null);
    }
}
