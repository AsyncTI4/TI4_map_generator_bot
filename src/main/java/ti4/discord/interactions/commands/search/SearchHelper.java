package ti4.discord.interactions.commands.search;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.i18n.Lang;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;

@UtilityClass
class SearchHelper {

    public static void sendSearchMessageToEventChannel(SlashCommandInteractionEvent event, String message) {
        event.getChannel().sendMessage(message).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void sendSearchEmbedsToEventChannel(
            SlashCommandInteractionEvent event, List<MessageEmbed> messageEmbeds) {
        if (messageEmbeds.size() > 3) {
            String threadName = event.getCommandString();
            MessageHelper.sendMessageEmbedsToThread(event.getChannel(), threadName, messageEmbeds);
        } else if (!messageEmbeds.isEmpty()) {
            event.getChannel().sendMessageEmbeds(messageEmbeds).queue(Consumers.nop(), BotLogger::catchRestError);
        } else {
            sendSearchMessageToEventChannel(
                    event, Texts.getBean().format("data_vocab.find.noResults", null, Lang.of(event, null)));
        }
    }
}
