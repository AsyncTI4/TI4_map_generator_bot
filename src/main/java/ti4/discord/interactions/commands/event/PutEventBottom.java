package ti4.discord.interactions.commands.event;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class PutEventBottom extends GameStateSubcommand {

    public PutEventBottom() {
        super(Constants.PUT_BOTTOM, "Put event on the bottom of the deck", true, true);
        addOptions(new OptionData(OptionType.INTEGER, Constants.EVENT_ID, "Event ID, which is found between ()")
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Integer numericalID = event.getOption(Constants.EVENT_ID, null, OptionMapping::getAsInt);
        Game game = getGame();
        Player player = getPlayer();
        putBottom(numericalID, game, player);
    }

    private static void putBottom(int eventID, Game game, Player player) {
        boolean success = game.putEventBottom(eventID, player);
        if (success) {
            MessageHelper.sendMessageToChannel(
                    game.getActionsChannel(),
                    Texts.getBean().render(Msg.of("common.game.eventBottom"), Lang.of(game), game));
        } else {
            MessageHelper.sendMessageToChannel(
                    game.getActionsChannel(),
                    Texts.getBean().render(Msg.of("common.game.eventIdAbsent"), Lang.of(game), game));
        }
    }
}
