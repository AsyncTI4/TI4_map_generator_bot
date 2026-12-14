package ti4.discord.interactions.commands.ds;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class AddOmenDie extends GameStateSubcommand {

    AddOmenDie() {
        super(Constants.ADD_OMEN_DIE, "Add a Omen Die", true, false);
        addOptions(new OptionData(OptionType.INTEGER, Constants.RESULT, "Number on the Omen Die")
                .setRequiredRange(1, 6)
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        int dieResult = event.getOption(Constants.RESULT, 1, OptionMapping::getAsInt);
        ButtonHelperAbilities.addOmenDie(getGame(), dieResult);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.addOmenDie.addedOmenDieValue")
                                        .with("dieResult", String.valueOf(dieResult)),
                                Lang.of(getGame()),
                                getGame()));
    }
}
