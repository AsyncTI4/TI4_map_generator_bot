package ti4.discord.interactions.commands.help;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.Subcommand;
import ti4.helpers.Constants;

class HelpAction extends Subcommand {

    public HelpAction() {
        super(Constants.HELP_DOCUMENTATION, "Show Help Documentation");
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        HelpCommand.showHelpText(event, "Documentation.txt");
    }
}
