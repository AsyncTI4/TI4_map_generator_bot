package ti4.discord.interactions.commands.leaders;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class ResetLeader extends GameStateSubcommand {

    public ResetLeader() {
        super(Constants.RESET, "Reset all leaders", true, true);
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color for which you set stats")
                        .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();
        player.initLeaders();
        MessageHelper.sendMessageToEventChannel(
                event,
                Texts.getBean()
                        .render(
                                Msg.of("common.resetLeader.leadersWereReset")
                                        .with("player", String.valueOf(player.getLeaderIDs())),
                                Lang.of(getGame()),
                                getGame()));
    }
}
