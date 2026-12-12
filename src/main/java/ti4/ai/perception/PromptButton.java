package ti4.ai.perception;

import javax.annotation.Nullable;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.DoneButtonKind;
import ti4.discord.interactions.buttons.ids.ActionCardButtonRefs;
import ti4.discord.interactions.buttons.ids.ConstructionPlacementIds;
import ti4.discord.interactions.buttons.ids.ExhaustTechIds;
import ti4.discord.interactions.buttons.ids.SabotageButtonIds;
import ti4.discord.interactions.routing.ComponentIdEnvelope;

public record PromptButton(
        int index,
        String customId,
        String handlerId,
        @Nullable String ownerFaction,
        String label,
        boolean disabled) {

    private static final String MOVE_ALONG = "moveAlongAfterAllHaveReactedToAC_";

    public PromptButton {
        DoneButtonKind kind = DoneButtonKind.fromHandlerId(handlerId);
        if (kind != null) label = kind.label();
        handlerId = ruleHandlerId(handlerId);
    }

    private static String ruleHandlerId(String id) {
        if (id.startsWith(ConstructionPlacementIds.PREFIX)) return ConstructionPlacementIds.toPlaceId(id);
        if (id.startsWith(ExhaustTechIds.PREFIX))
            return ExhaustTechIds.parse(id).tech();
        if (id.startsWith(MOVE_ALONG))
            return MOVE_ALONG + ActionCardButtonRefs.cardName(id.substring(MOVE_ALONG.length()));
        if (id.startsWith(SabotageButtonIds.PREFIX)) {
            SabotageButtonIds.Parsed parsed = SabotageButtonIds.parse(id);
            if (parsed.actionCardId() != null && parsed.targetFaction() != null) {
                return SabotageButtonIds.PREFIX + parsed.method() + "_" + parsed.cardName() + "_"
                        + parsed.targetFaction();
            }
        }
        return DoneButtonKind.toLegacyHandlerId(id);
    }

    public static PromptButton of(int index, Button button) {
        ComponentIdEnvelope envelope = ComponentIdEnvelope.decode(button.getCustomId());
        String handlerId = envelope.handlerId() == null ? "" : envelope.handlerId();
        String owner = envelope.ownerFaction() != null ? envelope.ownerFaction() : envelope.spoofedFaction();
        return new PromptButton(index, button.getCustomId(), handlerId, owner, button.getLabel(), button.isDisabled());
    }

    public boolean isOwnedBy(String faction) {
        return faction.equals(ownerFaction);
    }

    public boolean isUnowned() {
        return ownerFaction == null;
    }
}
