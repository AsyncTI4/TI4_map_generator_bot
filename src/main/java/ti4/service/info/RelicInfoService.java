package ti4.service.info;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.agenda.VoiceOfArvidHandler;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.RelicModel;

@UtilityClass
public class RelicInfoService {

    public static void sendRelicInfo(Game game, Player player, GenericInteractionCreateEvent event) {
        String headerText = player.getRepresentationNoPing() + CommandHelper.getHeaderText(event);
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, headerText);
        sendRelicInfo(player);
    }

    public static void sendRelicInfo(Player player) {
        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                player.getCardsInfoThread(), null, getRelicEmbeds(player), getRelicButtons(player));
    }

    private static List<MessageEmbed> getRelicEmbeds(Player player) {
        SupportedLanguage language = Lang.of(player);
        List<MessageEmbed> messageEmbeds = new ArrayList<>();
        for (String relicID : player.getRelics()) {
            RelicModel relicModel = Mapper.getRelic(relicID);
            if (relicModel != null) {
                MessageEmbed representationEmbed = relicModel.getRepresentationEmbed(language);
                messageEmbeds.add(representationEmbed);
            }
        }
        return messageEmbeds;
    }

    private static List<Button> getRelicButtons(Player player) {
        List<Button> buttons = new ArrayList<>();
        if (player.hasRelic(VoiceOfArvidHandler.RELIC_ID)) {
            buttons.add(VoiceOfArvidHandler.playButton());
        }
        buttons.add(Buttons.REFRESH_RELIC_INFO);
        return buttons;
    }
}
