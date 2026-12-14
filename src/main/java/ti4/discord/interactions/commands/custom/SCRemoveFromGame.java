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

class SCRemoveFromGame extends GameStateSubcommand {

    public SCRemoveFromGame() {
        super(Constants.REMOVE_SC_FROM_GAME, "Remove a Strategy Card # from the game", true, false);
        addOptions(new OptionData(OptionType.INTEGER, Constants.STRATEGY_CARD, "Strategy Card to remove")
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Integer sc = event.getOption(Constants.STRATEGY_CARD).getAsInt();
        if (game.removeSC(sc)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("status.sCRemoveFromGame.removedStrategyCard")
                                            .with("sc", String.valueOf(sc)),
                                    Lang.of(game),
                                    game));
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("status.sCRemoveFromGame.strategyCardDidNotExist")
                                            .with("sc", String.valueOf(sc)),
                                    Lang.of(game),
                                    game));
        }
    }
}
