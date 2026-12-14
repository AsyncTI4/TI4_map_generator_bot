package ti4.discord.interactions.commands.help;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.Subcommand;
import ti4.message.MessageHelper;

class WhatsTIGL extends Subcommand {

    public WhatsTIGL() {
        super("what_is_tigl", "Quick description of what TIGL is");
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String file = "WhatsTIGL.txt";
        String message = HelpFiles.read(file, HelpFiles.languageFor(event, file));
        if (message == null) {
            MessageHelper.sendMessageToEventChannel(
                    event, "See Pins: https://discord.com/channels/943410040369479690/1003741148017336360");
            return;
        }
        MessageHelper.sendMessageToEventChannel(event, message);
    }
}
