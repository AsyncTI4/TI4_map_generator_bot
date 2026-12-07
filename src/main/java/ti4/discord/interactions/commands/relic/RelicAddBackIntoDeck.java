package ti4.discord.interactions.commands.relic;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

class RelicAddBackIntoDeck extends GameStateSubcommand {

    RelicAddBackIntoDeck() {
        super(Constants.ADD_BACK_INTO_DECK, "Add relic back into deck if already purged", true, false);
        addOptions(new OptionData(OptionType.STRING, Constants.RELIC, "Relic to add back into deck")
                .setAutoComplete(true)
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        String relicId = event.getOption(Constants.RELIC).getAsString();
        List<String> allRelics = game.getAllRelics();
        if (!allRelics.contains(relicId)) {
            game.shuffleRelicBack(relicId);
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("explore.relic.command.addedBack").with("relic", Arg.raw(relicId)), game);
        } else {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("explore.relic.command.invalidOrInDeck"), game);
        }
    }

    @Override
    public boolean isSuspicious(SlashCommandInteractionEvent event) {
        return true;
    }
}
