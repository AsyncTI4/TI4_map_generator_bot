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

class PutEventTop extends GameStateSubcommand {

    public PutEventTop() {
        super(Constants.PUT_TOP, "Put event on top of the deck", true, true);
        addOptions(new OptionData(OptionType.INTEGER, Constants.EVENT_ID, "Event ID, which is found between ()")
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Integer numericalID = event.getOption(Constants.EVENT_ID, null, OptionMapping::getAsInt);
        Game game = getGame();
        Player player = getPlayer();
        putTop(numericalID, game, player);
    }

    private static void putTop(int eventID, Game game, Player player) {
        boolean success = game.putEventTop(eventID, player);
        if (success) {
            MessageHelper.sendMessageToChannel(
                    game.getActionsChannel(),
                    Texts.getBean().render(Msg.of("common.game.eventTop"), Lang.of(game), game));
        } else {
            MessageHelper.sendMessageToChannel(
                    game.getActionsChannel(),
                    Texts.getBean().render(Msg.of("common.game.eventIdUnknown"), Lang.of(game), game));
        }
    }
}
