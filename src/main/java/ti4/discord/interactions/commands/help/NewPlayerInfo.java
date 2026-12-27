package ti4.discord.interactions.commands.help;

import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.Subcommand;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.service.game.CreateGameService;
import ti4.service.game.GameThreadNames;

class NewPlayerInfo extends Subcommand {

    public NewPlayerInfo() {
        super("new_player_info", "Information for players new to AsyncTI4");
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        sendNewPlayerInfoText(event);
    }

    private static void sendNewPlayerInfoText(GenericInteractionCreateEvent event) {
        SupportedLanguage language = HelpFiles.languageFor(event, "NewPlayerIntro.txt");
        MessageHelper.sendMessageToThread(
                event.getMessageChannel(),
                GameThreadNames.in(language).newPlayers(),
                CreateGameService.getNewPlayerInfoText(language));
    }
}
