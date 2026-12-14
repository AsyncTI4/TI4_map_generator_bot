package ti4.service.info;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.service.franken.FrankenAlternateTextService;
import ti4.service.franken.FrankenUnitService;
import ti4.service.unit.UnitModelValueInjectionService;

@UtilityClass
public class UnitInfoService {

    public static void sendUnitInfo(
            Game game, Player player, GenericInteractionCreateEvent event, boolean showAllUnits) {
        String headerText = player.getRepresentationNoPing() + " Somebody" + CommandHelper.getHeaderText(event);
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, headerText);
        sendUnitInfo(player, showAllUnits);
    }

    public static void sendUnitInfo(Player player, boolean showAllUnits) {
        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                player.getCardsInfoThread(),
                "__**Unit Info:**__",
                getUnitMessageEmbeds(player, showAllUnits, Lang.of(player)),
                getUnitInfoButtons());
    }

    private static List<Button> getUnitInfoButtons() {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.REFRESH_UNIT_INFO);
        buttons.add(Buttons.REFRESH_ALL_UNIT_INFO);
        return buttons;
    }

    public static List<MessageEmbed> getUnitMessageEmbeds(Player player, boolean includeAllUnits) {
        return getUnitMessageEmbeds(player, includeAllUnits, SupportedLanguage.EN);
    }

    public static List<MessageEmbed> getUnitMessageEmbeds(
            Player player, boolean includeAllUnits, SupportedLanguage language) {
        List<MessageEmbed> messageEmbeds = new ArrayList<>();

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
        for (UnitModel unitModel : unitModels.stream()
                .map(unit -> UnitModelValueInjectionService.injectPlayerUnitValues(player, unit))
                .toList()) {
            MessageEmbed unitRepresentationEmbed =
                    FrankenAlternateTextService.getUnitEmbed(player.getGame(), unitModel, false, language);
            messageEmbeds.add(unitRepresentationEmbed);
        }
        return messageEmbeds;
    }
}
