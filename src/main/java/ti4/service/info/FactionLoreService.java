package ti4.service.info;

import java.util.List;
import lombok.experimental.UtilityClass;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;
import ti4.model.Mapper;

@UtilityClass
public class FactionLoreService {

    public static final String LORE_BUTTON = "factionLore_";

    public static void sendFactionSheet(Game game, Player player, FactionModel faction) {
        SupportedLanguage language = Lang.of(game);
        String sheet = faction.getFactionSheetMessage(language);
        if (faction.loreEmbeds(language).isEmpty()) {
            MessageHelper.sendMessageToPlayerCardsInfoThread(player, sheet);
            return;
        }
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                player.getCardsInfoThread(),
                sheet == null ? heading(faction, language) : sheet,
                List.of(Buttons.gray(
                        LORE_BUTTON + faction.getAlias(), Msg.of("cardsinfo.faction.lore.button"), language)));
    }

    public static void sendLore(Player player, String factionId) {
        FactionModel faction = Mapper.getFaction(factionId);
        if (faction == null) return;
        MessageHelper.sendMessageEmbedsToCardsInfoThread(player, "", faction.loreEmbeds(Lang.of(player)));
    }

    private static String heading(FactionModel faction, SupportedLanguage language) {
        return "## " + faction.getFactionEmoji() + " "
                + Mapper.getLocalizedText()
                        .field(ModelType.FACTION, faction.getAlias(), "name", faction.getFactionName(), language);
    }
}
