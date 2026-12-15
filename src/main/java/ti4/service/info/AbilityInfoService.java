package ti4.service.info;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

@UtilityClass
public class AbilityInfoService {

    public static void sendAbilityInfo(Player player, GenericInteractionCreateEvent event) {
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, CardsInfoService.header(player, event));
        sendAbilityInfo(player);
    }

    public static void sendAbilityInfo(Player player) {
        MessageHelper.sendMessageEmbedsToCardsInfoThread(
                player,
                Texts.getBean().build(Msg.of("cardsinfo.hand.abilities"), Lang.of(player)),
                getAbilityMessageEmbeds(player));
    }

    private static List<MessageEmbed> getAbilityMessageEmbeds(Player player) {
        return ComponentCards.abilities(
                player.getAbilities().stream().sorted().toList(), ComponentCards.View.cardsInfo(player));
    }
}
