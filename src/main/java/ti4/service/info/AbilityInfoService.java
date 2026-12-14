package ti4.service.info;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.AbilityModel;
import ti4.model.Mapper;
import ti4.service.franken.FrankenAlternateTextService;

@UtilityClass
public class AbilityInfoService {

    public static void sendAbilityInfo(Player player, GenericInteractionCreateEvent event) {
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, CardsInfoService.header(player, event));
        sendAbilityInfo(player);
    }

    public static void sendAbilityInfo(Player player) {
        MessageHelper.sendMessageEmbedsToCardsInfoThread(
                player,
                Texts.getBean().render(Msg.of("cardsinfo.hand.abilities"), Lang.of(player), player.getGame()),
                getAbilityMessageEmbeds(player));
    }

    private static List<MessageEmbed> getAbilityMessageEmbeds(Player player) {
        SupportedLanguage language = Lang.of(player);
        List<MessageEmbed> messageEmbeds = new ArrayList<>();
        for (AbilityModel model : player.getAbilities().stream()
                .map(Mapper::getAbility)
                .sorted(Comparator.comparing(AbilityModel::getAlias))
                .toList()) {
            MessageEmbed representationEmbed =
                    FrankenAlternateTextService.getAbilityEmbed(player.getGame(), model, language);
            messageEmbeds.add(representationEmbed);
        }
        return messageEmbeds;
    }
}
