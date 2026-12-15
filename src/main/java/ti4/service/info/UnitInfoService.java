package ti4.service.info;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.service.franken.FrankenUnitService;

@UtilityClass
public class UnitInfoService {

    public static void sendUnitInfo(
            Game game, Player player, GenericInteractionCreateEvent event, boolean showAllUnits) {
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, CardsInfoService.header(player, event));
        sendUnitInfo(player, showAllUnits);
    }

    public static void sendUnitInfo(Player player, boolean showAllUnits) {
        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                player.getCardsInfoThread(),
                Texts.getBean().build(Msg.of("cardsinfo.hand.units"), Lang.of(player)),
                getUnitMessageEmbeds(player, showAllUnits, Lang.of(player)),
                getUnitInfoButtons(player));
    }

    private static List<Button> getUnitInfoButtons(Player player) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.localizedInfoButton(Buttons.REFRESH_UNIT_INFO, Lang.of(player)));
        buttons.add(Buttons.localizedInfoButton(Buttons.REFRESH_ALL_UNIT_INFO, Lang.of(player)));
        return buttons;
    }

    public static List<MessageEmbed> getUnitMessageEmbeds(Player player, boolean includeAllUnits) {
        return getUnitMessageEmbeds(player, includeAllUnits, SupportedLanguage.EN);
    }

    public static List<MessageEmbed> getUnitMessageEmbeds(
            Player player, boolean includeAllUnits, SupportedLanguage language) {
        return ComponentCards.units(
                unitModels(player, includeAllUnits),
                new ComponentCards.View(player.getGame(), player, language, false));
    }

    public static List<UnitModel> unitModels(Player player, boolean includeAllUnits) {
        List<String> unitList = new ArrayList<>();
        if (includeAllUnits) {
            unitList.addAll(player.getUnitsOwned());
        } else {
            unitList.addAll(player.getSpecialUnitsOwned());
        }
        List<UnitModel> unitModels =
                unitList.stream().sorted().map(Mapper::getUnit).toList();
        if (FrankenUnitService.isDuplicateUnitCombiningEnabled(player)) {
            unitModels = unitModels.stream()
                    .map(UnitModel::getAsyncId)
                    .distinct()
                    .map(asyncId -> player.getPriorityUnitByAsyncID(asyncId, null))
                    .toList();
        }
        return unitModels;
    }
}
