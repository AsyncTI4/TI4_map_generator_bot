package ti4.discord.interactions.commands.homebrew;

import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import ti4.discord.interactions.commands.ParentCommand;
import ti4.discord.interactions.commands.Subcommand;
import ti4.discord.interactions.commands.SubcommandGroup;
import ti4.discord.interactions.commands.homebrew.lost_legacies.LostLegaciesGroup;
import ti4.discord.interactions.commands.homebrew.monuments.MonumentsGroup;
import ti4.discord.interactions.commands.homebrew.omega_phase.OmegaPhaseGroup;
import ti4.discord.interactions.commands.homebrew.refracture.RefractureGroup;

public class HomebrewCommand implements ParentCommand {

    private final Map<String, SubcommandGroup> subcommandGroups = Stream.of(
                    new LostLegaciesGroup(), new MonumentsGroup(), new OmegaPhaseGroup(), new RefractureGroup())
            .collect(Collectors.toMap(SubcommandGroup::getName, subcommandGroup -> subcommandGroup));

    private final Map<String, Subcommand> subcommands = Stream.of(new SwitchToLegacyComponents())
            .collect(Collectors.toMap(Subcommand::getName, subcommand -> subcommand));

    @Override
    public String getName() {
        return "homebrew";
    }

    @Override
    public String getDescription() {
        return "Homebrew game mode commands";
    }

    @Override
    public Map<String, Subcommand> getSubcommands() {
        return subcommands;
    }

    @Override
    public Map<String, SubcommandGroup> getSubcommandGroups() {
        return subcommandGroups;
    }
}
