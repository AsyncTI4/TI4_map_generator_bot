package ti4.discord.interactions.commands.ds;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class DishonorCount extends GameStateSubcommand {

    public DishonorCount() {
        super(Constants.DISHONOR_COUNT, "Set Dishonor amount", true, true);
        addOptions(new OptionData(OptionType.INTEGER, "count", "Count")
                .setRequiredRange(0, 99)
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        int count = Math.max(event.getOption("count").getAsInt(), 0);
        Player player = getPlayer();
        player.setDishonorCounter(count);

        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.dishonorCount.setDishonorCount").with("count", String.valueOf(count)),
                                Lang.of(getGame()),
                                getGame()));
        ButtonHelperFactionSpecific.correctHonorAbilities(player, getGame());
    }
}
