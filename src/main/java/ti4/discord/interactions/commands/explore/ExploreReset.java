package ti4.discord.interactions.commands.explore;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

class ExploreReset extends GameStateSubcommand {

    public ExploreReset() {
        super(
                Constants.RESET,
                "Reset the exploration decks, emptying discards and adding all cards to their respective decks.",
                true,
                true);
        addOptions(new OptionData(OptionType.STRING, Constants.CONFIRM, "Type YES").setRequired(true));
        addOptions(new OptionData(OptionType.STRING, Constants.TRAIT, "Cultural, Industrial, Hazardous, or Frontier.")
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        if (!"YES".equals(event.getOption(Constants.CONFIRM).getAsString())) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("explore.command.resetNotConfirmed"), getGame());
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    event.getOption(Constants.CONFIRM).getAsString());
            return;
        }

        Game game = getGame();
        OptionMapping reqType = event.getOption(Constants.TRAIT);
        if (reqType != null) {
            game.resetExploresOfCertainType(reqType.getAsString());
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("explore.command.resetDeck").with("trait", Arg.raw(reqType.getAsString())), game);
        } else {
            game.resetExplore();
            MessageHelper.sendMessageToEventChannel(event, Msg.of("explore.command.resetAll"), game);
        }
    }
}
