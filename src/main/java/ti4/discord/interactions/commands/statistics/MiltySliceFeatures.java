package ti4.discord.interactions.commands.statistics;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.Subcommand;
import ti4.helpers.Constants;
import ti4.service.statistics.milty.MiltySliceFeatureStatisticsService;

class MiltySliceFeatures extends Subcommand {

    MiltySliceFeatures() {
        super(
                Constants.MILTY_SLICE_FEATURES,
                "Win rate and final VP by anomalies, wormholes and legendaries in drafted Milty slices");
        addOptions(new OptionData(
                OptionType.INTEGER,
                GameStatisticsFilterer.PLAYER_COUNT_FILTER,
                "Only games with this many players, e.g. 6 (default: 3-8)"));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        MiltySliceFeatureStatisticsService.queueReply(event);
    }
}
