package ti4.discord.interactions.commands.custom;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class SCAddToGame extends GameStateSubcommand {

    public SCAddToGame() {
        super(Constants.ADD_SC_TO_GAME, "Add a Strategy Card # to the game", true, true);
        addOptions(
                new OptionData(OptionType.INTEGER, Constants.STRATEGY_CARD, "Strategy Card to add").setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Integer sc = event.getOption(Constants.STRATEGY_CARD).getAsInt();
        if (game.addSC(sc)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("status.sCAddToGame.addedStrategyCard")
                                            .with("sc", String.valueOf(sc)),
                                    Lang.of(game),
                                    game));
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("status.sCAddToGame.strategyCardAlreadyExists")
                                            .with("sc", String.valueOf(sc)),
                                    Lang.of(game),
                                    game));
        }
    }
}
