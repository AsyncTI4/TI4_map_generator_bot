package ti4.discord.interactions.commands.custom;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class DiscardSpecificAgenda extends GameStateSubcommand {

    DiscardSpecificAgenda() {
        super(Constants.DISCARD_SPECIFIC_AGENDA, "Discard Specific Agenda", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.AGENDA_ID, "Agenda ID")
                .setRequired(true)
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        boolean removed =
                game.discardSpecificAgenda(event.getOption(Constants.AGENDA_ID).getAsString());
        if (removed) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.game.agendaDiscard"), Lang.of(game), game));
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.game.agendaMissing"), Lang.of(game), game));
        }
    }

    @Override
    public boolean isSuspicious(SlashCommandInteractionEvent event) {
        return true;
    }
}
