package ti4.discord.interactions.commands.agenda;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.Constants;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

class PutDiscardBackIntoDeckAgendas extends GameStateSubcommand {

    PutDiscardBackIntoDeckAgendas() {
        super(Constants.PUT_DISCARD_BACK_INTO_DECK, "Put agenda back into deck from discard", true, false);
        addOptions(new OptionData(OptionType.INTEGER, Constants.AGENDA_ID, "Agenda ID, which is found between ()")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.SHUFFLE_AGENDAS,
                        "Enter \"YES\" to shuffle, otherwise \"NO\" to put on top")
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        OptionMapping agendaIdOption = event.getOption(Constants.AGENDA_ID);
        if (agendaIdOption == null) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("agenda.command.noAgendaId"), getGame());
            return;
        }
        OptionMapping shuffleAgendasOption = event.getOption(Constants.SHUFFLE_AGENDAS);
        boolean success = false;
        if (shuffleAgendasOption != null) {
            if ("YES".equalsIgnoreCase(shuffleAgendasOption.getAsString())) {
                success = getGame().shuffleAgendaBackIntoDeck(agendaIdOption.getAsInt());
                MessageHelper.sendMessageToEventChannel(event, Msg.of("agenda.command.shuffledIntoDeck"), getGame());
            } else {
                success = getGame().putAgendaBackIntoDeckOnTop(agendaIdOption.getAsInt());
                MessageHelper.sendMessageToEventChannel(event, Msg.of("agenda.command.placedOnTop"), getGame());
            }
        }

        if (!success) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("agenda.command.noAgendaFound"), getGame());
        }
    }

    @Override
    public boolean isSuspicious(SlashCommandInteractionEvent event) {
        return true;
    }
}
