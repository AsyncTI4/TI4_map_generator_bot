package ti4.discord.interactions.commands.cardsac;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.Constants;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

class DrawSpecificAC extends GameStateSubcommand {

    DrawSpecificAC() {
        super(Constants.DRAW_SPECIFIC_AC, "Draw Specific Action Card", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.AC_ID, "ID of the card you wish to draw")
                .setRequired(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color").setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        var game = getGame();
        var player = getPlayer();
        String acId = event.getOption(Constants.AC_ID).getAsString();
        int currentAcCount = player.getAcCount();

        game.drawSpecificActionCard(acId, player.getUserID());

        if (currentAcCount == player.getAcCount()) {
            MessageHelper.sendMessageToChannel(event.getChannel(), Msg.of("ac.draw.specificNotDrawn"), game);
            return;
        }

        ActionCardHelper.sendActionCardInfo(game, getPlayer());
    }

    @Override
    public boolean isSuspicious(SlashCommandInteractionEvent event) {
        return true;
    }
}
