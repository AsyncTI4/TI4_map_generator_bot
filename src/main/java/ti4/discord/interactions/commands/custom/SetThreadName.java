package ti4.discord.interactions.commands.custom;

import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.managers.channel.concrete.ThreadChannelManager;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.commands.Subcommand;
import ti4.discord.utility.DiscordThreadUtility;
import ti4.game.persistence.GameManager;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.game.GameNameService;

class SetThreadName extends Subcommand {

    public SetThreadName() {
        super(Constants.SET_THREAD_NAME, "Set the name of the thread");
        addOptions(new OptionData(OptionType.STRING, Constants.THREAD_NAME, "New Thread Name")
                .setRequired(true)
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String gameName = GameNameService.getGameName(event);
        String name = event.getOption(Constants.THREAD_NAME).getAsString();
        if (event.getMessageChannel() instanceof ThreadChannel channel) {
            ThreadChannelManager manager = channel.getManager();
            if (GameManager.isValid(gameName)) {
                manager.setName(DiscordThreadUtility.fitThreadName(gameName + "-" + name))
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            } else {
                manager.setName(DiscordThreadUtility.fitThreadName(name))
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("status.setThreadName.runCommandThreadChanging"),
                                    Lang.of(event, null),
                                    null));
        }
    }
}
