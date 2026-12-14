package ti4.discord.interactions.commands.player;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class ClearDebt extends GameStateSubcommand {

    ClearDebt() {
        super(Constants.CLEAR_DEBT, "Clear debt tokens (control token) for player/faction", true, true);
        addOptions(new OptionData(OptionType.INTEGER, Constants.DEBT_COUNT, "Number of tokens to clear")
                .setRequired(true));
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.TARGET_FACTION_OR_COLOR,
                        "Faction or Color having their debt cleared ")
                .setAutoComplete(true)
                .setRequired(true));
        addOptions(new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color clearing the debt")
                .setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.DEBT_POOL, "Which debt pool to send to")
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        int debtCountToClear = event.getOption(Constants.DEBT_COUNT).getAsInt();
        if (debtCountToClear <= 0) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(Msg.of("common.clearDebt.debtCountMustBePositive"), Lang.of(getGame()), getGame()));
            return;
        }

        Game game = getGame();
        Player clearingPlayer = getPlayer();
        Player clearedPlayer = CommandHelper.getOtherPlayerFromEvent(game, event);
        if (clearedPlayer == null) {
            MessageHelper.replyToMessage(event, "Unable to determine who the target player is.");
            return;
        }
        String pool = event.getOption(Constants.DEBT_POOL, Constants.DEBT_DEFAULT_POOL, OptionMapping::getAsString);

        if (debtCountToClear > clearingPlayer.getDebtTokenCount(clearedPlayer.getColor(), pool)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean().render(Msg.of("common.clearDebt.cannotClearMoreDebtTokens"), Lang.of(game), game));
            return;
        }

        clearingPlayer.clearDebt(clearedPlayer, debtCountToClear, pool);
        MessageHelper.sendMessageToChannel(
                clearingPlayer.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.action.clearDebt.clear")
                                        .with("player", clearingPlayer.getRepresentation())
                                        .with("count", debtCountToClear)
                                        .with("recipient", clearedPlayer.getRepresentation())
                                        .with("pool", pool),
                                Lang.of(game),
                                game));
    }

    @Override
    public boolean isSuspicious(SlashCommandInteractionEvent event) {
        return true;
    }
}
