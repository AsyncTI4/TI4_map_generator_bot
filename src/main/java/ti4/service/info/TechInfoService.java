package ti4.service.info;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;

@UtilityClass
public class TechInfoService {

    public static void sendTechInfo(Player player, GenericInteractionCreateEvent event) {
        String headerText = player.getRepresentationNoPing() + " Somebody" + CommandHelper.getHeaderText(event);
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, headerText);
        sendTechInfo(player);
    }

    public static void sendTechInfo(Player player) {
        SupportedLanguage language = Lang.of(player);
        MessageHelper.sendMessageEmbedsToCardsInfoThread(
                player, "__Technologies Researched:__", getTechMessageEmbeds(player, language));
        MessageHelper.sendMessageEmbedsToCardsInfoThread(
                player, "__Faction Technologies (Not Yet Researched)__", getFactionTechMessageEmbeds(player, language));
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), null, getTechButtons());
    }

    private static List<Button> getTechButtons() {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.REFRESH_TECH_INFO);
        return buttons;
    }

    private static List<MessageEmbed> getTechMessageEmbeds(Player player, SupportedLanguage language) {
        return ComponentCards.techs(sortedByRequirements(player.getTechs()), cardsInfoView(player, language));
    }

    private static List<MessageEmbed> getFactionTechMessageEmbeds(Player player, SupportedLanguage language) {
        return ComponentCards.techs(
                sortedByRequirements(player.getNotResearchedFactionTechs()), cardsInfoView(player, language));
    }

    private static ComponentCards.View cardsInfoView(Player player, SupportedLanguage language) {
        return new ComponentCards.View(player.getGame(), player, language, false);
    }

    private static List<String> sortedByRequirements(List<String> techIds) {
        return techIds.stream()
                .map(Mapper::getTech)
                .sorted(TechnologyModel.sortByTechRequirements)
                .map(TechnologyModel::getAlias)
                .toList();
    }
}
