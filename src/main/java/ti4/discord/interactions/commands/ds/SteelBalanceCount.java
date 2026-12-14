package ti4.discord.interactions.commands.ds;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.BlueReverieHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class SteelBalanceCount extends GameStateSubcommand {

    public SteelBalanceCount() {
        super("steelbalance_count", "Set steel balance amount", true, true);
        addOptions(new OptionData(OptionType.INTEGER, "count", "Count")
                .setRequiredRange(0, 99)
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        int count = Math.max(event.getOption("count").getAsInt(), 0);
        Player player = getPlayer();
        player.setSteelbalanceCounter(count);
        BlueReverieHelper.checkXinHarmony(getGame());
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.steelBalanceCount.setSteelBalanceCount")
                                        .with("count", String.valueOf(count)),
                                Lang.of(getGame()),
                                getGame()));
    }
}
