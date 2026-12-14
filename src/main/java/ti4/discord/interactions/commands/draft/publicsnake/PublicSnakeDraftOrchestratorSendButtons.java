package ti4.discord.interactions.commands.draft.publicsnake;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.draft.orchestrators.PublicSnakeDraftOrchestrator;

class PublicSnakeDraftOrchestratorSendButtons extends GameStateSubcommand {
    protected PublicSnakeDraftOrchestratorSendButtons() {
        super(Constants.DRAFT_PUBLIC_SNAKE_SEND_BUTTONS, "Send draft buttons for the current draft", true, false);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        PublicSnakeDraftOrchestrator orchestrator = PublicSnakeDraftGroup.getOrchestrator(getGame());
        if (orchestrator == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.game.snakeRequired"), Lang.of(getGame()), getGame()));
            return;
        }

        orchestrator.sendDraftButtons(getGame().getDraftManager());
    }
}
