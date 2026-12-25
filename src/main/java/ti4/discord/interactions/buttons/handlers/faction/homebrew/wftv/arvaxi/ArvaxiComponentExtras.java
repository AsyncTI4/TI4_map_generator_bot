package ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.arvaxi;

import java.util.List;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.entities.MessageEmbed;
import ti4.draft.DraftCategory;
import ti4.game.Game;
import ti4.game.Player;
import ti4.service.info.ExtraCards;
import ti4.service.info.FactionComponentExtras;

public final class ArvaxiComponentExtras implements FactionComponentExtras {

    private static final String BREAKTHROUGH_ANCHOR = DraftCategory.BREAKTHROUGH + ":arvaxibt";

    @Override
    public String faction() {
        return "arvaxi";
    }

    @Override
    public List<ExtraCards> extras() {
        return List.of(ExtraCards.cards(
                DraftCategory.BREAKTHROUGH, "arvaxibt", List.of(ArvaxiBreakthroughHandler.mobilizationEngineCard())));
    }

    @Override
    public List<MessageEmbed> gameStateAfter(String anchor, Game game, @Nullable Player viewer) {
        if (!BREAKTHROUGH_ANCHOR.equals(anchor)) return List.of();
        return List.of(ArvaxiBreakthroughHandler.mobilizationEngineStatusEmbed(game, viewer));
    }
}
