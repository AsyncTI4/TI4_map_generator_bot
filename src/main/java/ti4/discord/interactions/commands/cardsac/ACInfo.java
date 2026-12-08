package ti4.discord.interactions.commands.cardsac;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.Constants;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

class ACInfo extends GameStateSubcommand {

    public ACInfo() {
        super(Constants.INFO, "Send action cards to your #cards-info thread", false, true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        ActionCardHelper.sendActionCardInfo(getGame(), getPlayer(), event);
        MessageHelper.sendMessageToEventChannel(event, Msg.of("ac.command.infoSent"), getGame());
    }
}
