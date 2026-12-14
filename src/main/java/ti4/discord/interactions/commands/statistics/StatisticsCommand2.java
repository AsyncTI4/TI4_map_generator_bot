package ti4.discord.interactions.commands.statistics;

import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.ParentCommand;
import ti4.discord.interactions.commands.Subcommand;
import ti4.game.persistence.DatabasePersistenceGate;
import ti4.helpers.Constants;
import ti4.message.MessageHelper;

public class StatisticsCommand2 implements ParentCommand {

    private final Map<String, Subcommand> subcommands = Stream.of(
                    new ActionCardStats(),
                    new TwilightsFallSpliceWinRates(),
                    new ExpeditionWinRates(),
                    new SliceTileWinRates(),
                    new MiltySliceFeatures(),
                    new PlanetWinRates(),
                    new SupportWinRates(),
                    new ScoringStats(),
                    new StellarConverterStatistics(),
                    new FactionRecordOfTech(),
                    new FactionRecordOfSCPick(),
                    new FactionTopColors(),
                    new FactionGames())
            .collect(Collectors.toMap(Subcommand::getName, subcommand -> subcommand));

    @Override
    public String getName() {
        return Constants.STATISTICS + 2;
    }

    public String getDescription() {
        return "Faction and component statistics: win rates, tech, strategy cards, colors";
    }

    @Override
    public Map<String, Subcommand> getSubcommands() {
        return subcommands;
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        if (DatabasePersistenceGate.isDisabled()) {
            MessageHelper.sendMessageToEventChannel(
                    event, "Statistics are temporarily unavailable while database maintenance is in progress.");
            return;
        }
        ParentCommand.super.execute(event);
    }
}
