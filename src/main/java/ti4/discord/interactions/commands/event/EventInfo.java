package ti4.discord.interactions.commands.event;

import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.EventModel;
import ti4.model.Mapper;

class EventInfo extends GameStateSubcommand {

    public EventInfo() {
        super(Constants.INFO, "Send Event Cards to your #cards-info thread", true, true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        sendEventInfo(getPlayer(), event);
        MessageHelper.sendMessageToEventChannel(
                event, Texts.getBean().render(Msg.of("common.eventInfo.eventInfoSent"), Lang.of(getGame()), getGame()));
    }

    public static void sendEventInfo(Player player, SlashCommandInteractionEvent event) {
        String headerText = player.getRepresentationUnfogged() + " used `" + event.getCommandString() + "`";
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, headerText);
        sendEventInfo(player);
    }

    private static void sendEventInfo(Player player) {
        MessageHelper.sendMessageEmbedsToCardsInfoThread(player, "__Events in Hand:__", getEventMessageEmbeds(player));
    }

    private static List<MessageEmbed> getEventMessageEmbeds(Player player) {
        List<MessageEmbed> messageEmbeds = new ArrayList<>();
        for (Entry<String, Integer> entry : player.getEvents().entrySet()) {
            EventModel model = Mapper.getEvent(entry.getKey());
            MessageEmbed representationEmbed = model.getRepresentationEmbed(false, entry.getValue(), Lang.of(player));
            messageEmbeds.add(representationEmbed);
        }
        return messageEmbeds;
    }
}
