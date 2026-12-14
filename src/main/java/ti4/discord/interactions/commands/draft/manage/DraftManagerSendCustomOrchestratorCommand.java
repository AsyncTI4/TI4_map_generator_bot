package ti4.discord.interactions.commands.draft.manage;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.draft.DraftButtonService;
import ti4.service.draft.DraftManager;
import ti4.service.draft.DraftManager.CommandSource;
import ti4.service.draft.DraftOrchestrator;

class DraftManagerSendCustomOrchestratorCommand extends GameStateSubcommand {
    public DraftManagerSendCustomOrchestratorCommand() {
        super(
                Constants.DRAFT_MANAGE_CUSTOM_ORCHESTRATOR_COMMAND,
                "Send a custom command to the Orchestrator in the draft",
                true,
                false);
        addOption(OptionType.USER, Constants.PLAYER, "Player sending the command", true);
        addOption(OptionType.STRING, Constants.DRAFT_COMMAND_OPTION, "Key of the command", true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        DraftManager draftManager = game.getDraftManager();
        String playerUserId = event.getOption(Constants.PLAYER).getAsUser().getId();
        String commandKey = event.getOption(Constants.DRAFT_COMMAND_OPTION).getAsString();
        DraftOrchestrator orchestrator = draftManager.getOrchestrator();
        if (orchestrator == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.game.orchestrator"), Lang.of(game), game));
            return;
        }
        try {
            String outcome = draftManager.routeCommand(
                    event,
                    game.getPlayer(playerUserId),
                    orchestrator.getButtonPrefix() + "_" + commandKey,
                    CommandSource.SLASH_COMMAND);
            if (DraftButtonService.isError(outcome)) {
                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("setup.draftManagerSendCustomDraftableCommand.couldNotDeliverCommand")
                                                .with("outcome", String.valueOf(outcome)),
                                        Lang.of(game),
                                        game));
                return;
            }
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of(
                                                    "setup.draftManagerSendCustomOrchestratorCommand.sentCustomCommandPlayerFrom")
                                            .with(
                                                    "game",
                                                    String.valueOf(game.getPlayer(playerUserId)
                                                            .getPing()))
                                            .with("commandKey", String.valueOf(commandKey))
                                            .with(
                                                    "orchestrator",
                                                    String.valueOf(orchestrator
                                                            .getClass()
                                                            .getSimpleName())),
                                    Lang.of(game),
                                    game));
            // TODO: Handle magic strings from routeCommand, such as "delete button"
        } catch (IllegalArgumentException e) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.draftManagerSendCustomDraftableCommand.couldNotDeliverCommandByError")
                                            .with("error", String.valueOf(e.getMessage())),
                                    Lang.of(game),
                                    game));
        }
    }
}
