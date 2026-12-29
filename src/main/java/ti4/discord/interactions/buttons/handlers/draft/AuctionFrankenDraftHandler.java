package ti4.discord.interactions.buttons.handlers.draft;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.ModalHandler;
import ti4.draft.DraftCategory;
import ti4.game.Game;
import ti4.game.Player;
import ti4.service.franken.AuctionFrankenDraftService;

@UtilityClass
public class AuctionFrankenDraftHandler {

    @ButtonHandler(AuctionFrankenDraftService.ACTION_PREFIX)
    public void resolve(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.split(";");
        if (parts.length < 2) return;
        if (AuctionFrankenDraftService.REFRESH_BUTTON.equals(buttonID)) {
            AuctionFrankenDraftService.refreshDraft(game, event);
            return;
        }
        if ("showDrafted".equals(parts[1])) {
            AuctionFrankenDraftService.showDraftedComponents(game, player, event);
            return;
        }
        if ("showCategory".equals(parts[1]) && parts.length == 3) {
            try {
                AuctionFrankenDraftService.showDraftedCategory(game, player, DraftCategory.valueOf(parts[2]));
            } catch (IllegalArgumentException ignored) {
            }
            return;
        }
        if (parts.length < 3) return;
        int nomination;
        try {
            nomination = Integer.parseInt(parts[2]);
        } catch (NumberFormatException e) {
            return;
        }
        if ("nominate".equals(parts[1])) {
            if (parts.length != 4) return;
            DraftCategory category;
            try {
                category = DraftCategory.valueOf(parts[3]);
            } catch (IllegalArgumentException ignored) {
                return;
            }
            AuctionFrankenDraftService.nominate(game, player, event, nomination, category);
        } else if ("review".equals(parts[1])) {
            if (parts.length >= 4) {
                AuctionFrankenDraftService.review(
                        game, player, event, nomination, parts[3], parts.length == 5 ? parts[4] : "");
            }
        } else if ("bid".equals(parts[1])) {
            AuctionFrankenDraftService.showBidModal(game, player, event, nomination);
        } else if ("zeroBid".equals(parts[1])) {
            AuctionFrankenDraftService.submitZeroBid(game, player, event, nomination);
        } else if ("finalBid".equals(parts[1])) {
            AuctionFrankenDraftService.confirmFinalBid(game, player, event, nomination);
        } else if ("resetFinalBid".equals(parts[1])) {
            AuctionFrankenDraftService.resetFinalBid(game, player, event, nomination);
        } else if ("auto".equals(parts[1])) {
            AuctionFrankenDraftService.toggleAutoPick(game, player, event, nomination);
        } else if ("rank".equals(parts[1])) {
            if (parts.length == 4) AuctionFrankenDraftService.rank(game, player, event, nomination, parts[3]);
        } else if ("resetRankings".equals(parts[1])) {
            AuctionFrankenDraftService.resetRankings(game, player, event, nomination);
        } else if ("pick".equals(parts[1])) {
            if (parts.length == 4) AuctionFrankenDraftService.pick(game, player, event, nomination, parts[3]);
        }
    }

    @ModalHandler(AuctionFrankenDraftService.BID_MODAL)
    public void submitBid(Game game, Player player, ModalInteractionEvent event, String modalID) {
        String[] parts = modalID.split(";");
        if (parts.length != 2) return;
        try {
            AuctionFrankenDraftService.submitBid(game, player, event, Integer.parseInt(parts[1]));
        } catch (NumberFormatException ignored) {
        }
    }
}
