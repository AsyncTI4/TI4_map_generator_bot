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

class SwapStage1 extends GameStateSubcommand {

    SwapStage1() {
        super(Constants.SWAP_STAGE1, "Swap the positions of two stage 1 public objectives", true, true);
        addOptions(new OptionData(OptionType.INTEGER, Constants.LOCATION1, "Location 1").setRequired(true));
        addOptions(new OptionData(OptionType.INTEGER, Constants.LOCATION2, "Location 2").setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        int loc1 = event.getOption(Constants.LOCATION1).getAsInt();
        int loc2 = event.getOption(Constants.LOCATION2).getAsInt();
        game.swapStage1(loc1, loc2);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("status.swapStage1.objectivesAtPositionAndPosition")
                                        .with("loc1", String.valueOf(loc1))
                                        .with("loc2", String.valueOf(loc2)),
                                Lang.of(game),
                                game));
    }

    @Override
    public boolean isSuspicious(SlashCommandInteractionEvent event) {
        return true;
    }
}
