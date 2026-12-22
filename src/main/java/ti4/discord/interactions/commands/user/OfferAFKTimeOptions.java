package ti4.discord.interactions.commands.user;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.PlayerPreferenceHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

class OfferAFKTimeOptions extends GameStateSubcommand {

    public OfferAFKTimeOptions() {
        super(
                Constants.OFFER_AFKTIME_OPTIONS,
                "Offer hours in UTC which you'll be afk usually in (sleeping)",
                true,
                true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();
        PlayerPreferenceHelper.offerAFKTimeOptions(player);
        MessageHelper.sendMessageToChannel(
                event.getChannel(), offeredNotice(player).build(getGame()));
    }

    static Msg offeredNotice(Player player) {
        return Msg.of("command.offerAFKTimeOptions.offeredAfkOptions").withPlayer(player, PlayerForm.FACTION_EMOJI);
    }
}
