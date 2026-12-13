package ti4.service.info;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.service.franken.FrankenAlternateTextService;

@UtilityClass
public class TechInfoService {

    public static void sendTechInfo(Player player, GenericInteractionCreateEvent event) {
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, CardsInfoService.header(player, event));
        sendTechInfo(player);
    }

    public static void sendTechInfo(Player player) {
        SupportedLanguage language = Lang.of(player);
        MessageHelper.sendMessageEmbedsToCardsInfoThread(
                player,
                Texts.getBean().render(Msg.of("cardsinfo.tech.known"), language, player.getGame()),
                getTechMessageEmbeds(player, language));
        MessageHelper.sendMessageEmbedsToCardsInfoThread(
                player,
                Texts.getBean().render(Msg.of("cardsinfo.tech.faction"), language, player.getGame()),
                getFactionTechMessageEmbeds(player, language));
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), null, getTechButtons(player));
    }

    private static List<Button> getTechButtons(Player player) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.localizedInfoButton(Buttons.REFRESH_TECH_INFO, Lang.of(player)));
        return buttons;
    }

    private static List<MessageEmbed> getTechMessageEmbeds(Player player, SupportedLanguage language) {
        List<MessageEmbed> messageEmbeds = new ArrayList<>();
        for (TechnologyModel techModel : player.getTechs().stream()
                .map(Mapper::getTech)
                .sorted(TechnologyModel.sortByTechRequirements)
                .toList()) {
            MessageEmbed representationEmbed =
                    FrankenAlternateTextService.getTechnologyEmbed(player.getGame(), techModel, false, false, language);
            messageEmbeds.add(representationEmbed);
        }
        return messageEmbeds;
    }

    private static List<MessageEmbed> getFactionTechMessageEmbeds(Player player, SupportedLanguage language) {
        List<MessageEmbed> messageEmbeds = new ArrayList<>();
        List<String> notResearchedFactionTechs = player.getNotResearchedFactionTechs();
        for (TechnologyModel techModel : notResearchedFactionTechs.stream()
                .map(Mapper::getTech)
                .sorted(TechnologyModel.sortByTechRequirements)
                .toList()) {
            MessageEmbed representationEmbed =
                    FrankenAlternateTextService.getTechnologyEmbed(player.getGame(), techModel, false, true, language);
            messageEmbeds.add(representationEmbed);
        }
        return messageEmbeds;
    }
}
