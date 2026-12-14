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
import ti4.service.draft.Draftable;
import ti4.service.draft.DraftableType;

class DraftManagerSendCustomDraftableCommand extends GameStateSubcommand {
    public DraftManagerSendCustomDraftableCommand() {
        super(
                Constants.DRAFT_MANAGE_CUSTOM_COMMAND,
                "Send a custom command to a Draftable Type in the draft",
                true,
                false);
        addOption(OptionType.USER, Constants.PLAYER, "Player sending the command", true);
        addOption(
                OptionType.STRING,
                Constants.DRAFTABLE_TYPE_OPTION,
                "Type of draftable to receive the command",
                true,
                true);
        addOption(OptionType.STRING, Constants.DRAFT_COMMAND_OPTION, "Key of the command", true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        DraftManager draftManager = game.getDraftManager();
        String playerUserId = event.getOption(Constants.PLAYER).getAsUser().getId();
        DraftableType draftableType = DraftableType.of(
                event.getOption(Constants.DRAFTABLE_TYPE_OPTION).getAsString());
        String commandKey = event.getOption(Constants.DRAFT_COMMAND_OPTION).getAsString();
        Draftable draftable = draftManager.getDraftable(draftableType);
        if (draftable == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.draftManagerMakePick.noDraftableType")
                                            .with("draftableType", String.valueOf(draftableType)),
                                    Lang.of(game),
                                    game));
            return;
        }
        try {
            String outcome = draftManager.routeCommand(
                    event,
                    game.getPlayer(playerUserId),
                    draftable.makeCommandKey(commandKey),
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
                                    Msg.of("setup.draftManagerSendCustomDraftableCommand.sentCustomCommandPlayerFrom")
                                            .with(
                                                    "game",
                                                    String.valueOf(game.getPlayer(playerUserId)
                                                            .getPing()))
                                            .with("commandKey", String.valueOf(commandKey))
                                            .with("draftable", String.valueOf(draftable.getDisplayName())),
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
