package ti4.discord.interactions.commands.status;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.strategycard.StrategyCardCompletionService;

class MarkFollowed extends GameStateSubcommand {

    public MarkFollowed() {
        super(Constants.MARK_FOLLOWED, "Mark player as having followed a strategy card", true, true);
        addOptions(new OptionData(
                        OptionType.INTEGER, Constants.SC, "Initiative number for the strategy card being followed")
                .setRequired(true));
        addOptions(new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color following")
                .setAutoComplete(true)
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();
        int sc = event.getOption(Constants.SC).getAsInt();
        player.addFollowedSC(sc);
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("status.command.markedFollowed")
                        .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                        .with("card", Arg.raw(Helper.getSCName(sc, getGame()))),
                getGame());
        StrategyCardCompletionService.completeIfEveryoneFollowed(getGame(), sc);
    }
}
