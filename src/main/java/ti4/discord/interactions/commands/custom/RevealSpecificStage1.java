package ti4.discord.interactions.commands.custom;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PublicObjectiveModel;

class RevealSpecificStage1 extends GameStateSubcommand {

    RevealSpecificStage1() {
        super(Constants.REVEAL_SPECIFIC_STAGE1, "Reveal a specific stage 1 public objective", true, false);
        addOptions(new OptionData(OptionType.STRING, Constants.PO_ID, "Public objective ID")
                .setRequired(true)
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        String objectiveId = event.getOption(Constants.PO_ID).getAsString();
        PublicObjectiveModel po = Mapper.getPublicObjective(objectiveId);
        if (po == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("status.revealSpecificStage1.publicObjectiveIdDoesNot")
                                            .with("objectiveId", String.valueOf(objectiveId)),
                                    Lang.of(game),
                                    game));
            return;
        }

        boolean revealed = game.revealSpecificStage1(objectiveId);
        if (!revealed) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.game.publicMissing"), Lang.of(game), game));
            return;
        }

        MessageHelper.sendMessageToChannel(
                event.getChannel(), "### " + game.getPing() + " **Stage 1 Public Objective Revealed**");
        event.getChannel()
                .sendMessageEmbeds(po.getRepresentationEmbed())
                .queue(m -> m.pin().queue(Consumers.nop(), BotLogger::catchRestError));
    }
}
