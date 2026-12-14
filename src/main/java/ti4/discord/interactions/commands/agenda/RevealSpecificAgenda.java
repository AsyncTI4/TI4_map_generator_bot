package ti4.discord.interactions.commands.agenda;

import java.util.Map;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.AgendaHelper;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

class RevealSpecificAgenda extends GameStateSubcommand {

    RevealSpecificAgenda() {
        super(Constants.REVEAL_SPECIFIC, "Reveal a specific Agenda by ID", true, false);
        addOptions(new OptionData(
                        OptionType.STRING, Constants.AGENDA_ID, "Agenda Card ID (text ID found in /search agendas)")
                .setRequired(true)
                .setAutoComplete(true));
        addOption(OptionType.BOOLEAN, Constants.FORCE, "Force reveal the agenda (even if it's not in the deck)");
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String agendaID = event.getOption(Constants.AGENDA_ID, "", OptionMapping::getAsString);
        if (!Mapper.isValidAgenda(agendaID)) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("agenda.command.noSuchAgendaId"), getGame());
            return;
        }

        Game game = getGame();
        boolean force = event.getOption(Constants.FORCE, Boolean.FALSE, OptionMapping::getAsBoolean);
        if (!game.revealAgenda(agendaID, force)) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("agenda.command.notInDeck"), game);
            return;
        }

        revealAgenda(event, game, event.getChannel(), agendaID);
    }

    /**
     * @deprecated This needs to be refactored to use {@link AgendaHelper#revealAgenda}'s version
     */
    @Deprecated
    public static void revealAgenda(
            GenericInteractionCreateEvent event, Game game, MessageChannel channel, String agendaID) {
        Map<String, Integer> discardAgendas = game.getDiscardAgendas();
        Integer uniqueID = discardAgendas.get(agendaID);
        if (uniqueID == null) {
            MessageHelper.sendMessageToChannel(
                    channel, Msg.of("agenda.command.notInDiscard").with("id", Arg.raw(agendaID)), game);
            return;
        }
        game.putAgendaBackIntoDeckOnTop(uniqueID);
        AgendaHelper.revealAgenda(event, false, game, channel);
    }

    @Override
    public boolean isSuspicious(SlashCommandInteractionEvent event) {
        return true;
    }
}
