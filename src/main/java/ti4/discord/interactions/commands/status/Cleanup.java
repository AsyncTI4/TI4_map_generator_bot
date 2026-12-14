package ti4.discord.interactions.commands.status;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.StatusCleanupService;

class Cleanup extends GameStateSubcommand {

    public Cleanup() {
        super(Constants.CLEANUP, "Run Status Phase cleanup for the whole game", true, false);
        addOptions(new OptionData(OptionType.STRING, Constants.CONFIRM, "Confirm command with YES").setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        OptionMapping option = event.getOption(Constants.CONFIRM);
        if (option == null || !"YES".equals(option.getAsString())) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("status.command.confirmYes")
                            .with("caseOnly", Arg.raw("YES".equalsIgnoreCase(option.getAsString()) ? "yes" : "no")),
                    getGame());
            return;
        }
        Game game = getGame();
        StatusCleanupService.runStatusCleanup(game);
    }
}
