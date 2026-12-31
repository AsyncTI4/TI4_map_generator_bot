package ti4.message;

import java.util.Collection;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import ti4.i18n.leak.EnglishLeakCounter;

@UtilityClass
public class EmbedMessages {

    public static MessageCreateAction create(MessageChannel channel, MessageEmbed embed) {
        return create(channel, List.of(embed));
    }

    public static MessageCreateAction create(MessageChannel channel, Collection<MessageEmbed> embeds) {
        EnglishLeakCounter.checkEmbeds(channel, embeds);
        return channel.sendMessageEmbeds(embeds);
    }
}
