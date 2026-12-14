package ti4.discord.interactions.commands.ds;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class ATS extends GameStateSubcommand {

    public ATS() {
        super(Constants.LANEFIR_ATS_COUNT, "Set commodity count on the ATS Armaments technology", true, true);
        addOptions(new OptionData(OptionType.INTEGER, "count", "Count")
                .setRequiredRange(0, 99)
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        int count = Math.max(event.getOption("count").getAsInt(), 0);
        if (count > 0) {
            getPlayer().setAtsCount(count);
        }
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.aTS.setCommoditiesCountAtsArmaments")
                                        .with("count", String.valueOf(count)),
                                Lang.of(getGame()),
                                getGame()));
    }
}
