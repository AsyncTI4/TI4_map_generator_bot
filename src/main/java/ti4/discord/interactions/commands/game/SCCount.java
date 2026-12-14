package ti4.discord.interactions.commands.game;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class SCCount extends GameStateSubcommand {

    public SCCount() {
        super(Constants.SC_COUNT, "Strategy cards count in game", false, false);
        addOptions(new OptionData(OptionType.INTEGER, Constants.STRATEGY_CARD, "Strategy card count")
                .setRequiredRange(1, 99)
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();

        OptionMapping scOption = event.getOption(Constants.STRATEGY_CARD);
        if (scOption == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.game.specifyStrategy"), Lang.of(game), game));
            return;
        }

        int sc = scOption.getAsInt();
        if (sc < 8) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("setup.sCCount.strategyCardCountByDefault"), Lang.of(game), game));
            return;
        }
        for (int i = 8; i < sc; i++) {
            game.setScTradeGood(i + 1, 0);
        }
    }
}
