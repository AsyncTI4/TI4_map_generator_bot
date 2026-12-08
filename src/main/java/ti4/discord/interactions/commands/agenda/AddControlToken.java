package ti4.discord.interactions.commands.agenda;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.Constants;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

class AddControlToken extends GameStateSubcommand {

    AddControlToken() {
        super(Constants.ADD_CONTROL_TOKEN, "Add or remove a faction control token to a law", true, true);
        addOptions(new OptionData(OptionType.INTEGER, Constants.AGENDA_ID, "Agenda ID, which is found between ()")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction that owns the token, default you")
                        .setAutoComplete(true));
        addOptions(new OptionData(OptionType.BOOLEAN, Constants.UNDO, "True to remove instead of add tokens"));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        var game = getGame();
        int lawId = event.getOption(Constants.AGENDA_ID).getAsInt();
        if (!game.getLaws().containsValue(lawId)) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("agenda.command.lawNotFound").with("id", String.valueOf(lawId)), game);
            return;
        }
        String msg = game.getStoredValue("controlTokensOnAgenda" + lawId);
        boolean undo = false;
        var option2 = event.getOption(Constants.UNDO);
        if (option2 != null) {
            undo = option2.getAsBoolean();
        }

        var player = getPlayer();
        if (!undo) {
            if (msg.isEmpty()) {
                msg = player.getColor();
            } else {
                msg += "_" + player.getColor();
            }
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("agenda.command.controlTokenAdded").with("id", String.valueOf(lawId)), game);
        } else {
            if (!msg.isEmpty()) {
                msg = msg.replaceFirst(player.getColor() + "_", "");
            }
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("agenda.command.controlTokenRemoved").with("id", String.valueOf(lawId)), game);
        }

        game.setStoredValue("controlTokensOnAgenda" + lawId, msg);
    }

    @Override
    public boolean isSuspicious(SlashCommandInteractionEvent event) {
        return true;
    }
}
