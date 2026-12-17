package ti4.discord.interactions.commands.developer;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.Subcommand;
import ti4.executors.ExecutionLockType;
import ti4.game.persistence.ConsumeGameUtility;
import ti4.game.persistence.GameManager;
import ti4.helpers.StringHelper;
import ti4.message.MessageHelper;

class SwitchToLegacyComponents extends Subcommand {

    private static final String REWORK_OPTION = "rework";
    private static final String DRY_RUN_OPTION = "dry_run";

    SwitchToLegacyComponents() {
        super(
                "switch_to_legacy",
                "Switches running games from a rework's components to their legacy versions, keeping their state.");
        OptionData rework = new OptionData(
                OptionType.STRING, REWORK_OPTION, "The rework whose old components running games keep.", true);
        LegacyReworks.ALL.forEach(legacyRework -> rework.addChoice(legacyRework.name(), legacyRework.id()));
        addOptions(
                rework,
                new OptionData(
                        OptionType.BOOLEAN,
                        DRY_RUN_OPTION,
                        "Report what would change without saving anything (default true)."));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        LegacyRework rework = LegacyReworks.find(event.getOption(REWORK_OPTION, "", OptionMapping::getAsString))
                .orElse(null);
        if (rework == null) {
            MessageHelper.sendMessageToChannel(event.getChannel(), "Unknown rework.");
            return;
        }
        boolean dryRun = event.getOption(DRY_RUN_OPTION, true, OptionMapping::getAsBoolean);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                "Looking for running games with reworked " + rework.name() + " components"
                        + (dryRun ? " (dry run, nothing will be saved)." : "."));

        List<String> switchedGames = new ArrayList<>();
        ConsumeGameUtility.consumeGames(
                LegacyComponentSwapper.runningGamesCreatedBy(rework, GameManager.getManagedGames()),
                game -> {
                    if (dryRun) {
                        if (LegacyComponentSwapper.hasReworkedComponents(game, rework)) {
                            switchedGames.add(game.getName());
                        }
                    } else if (LegacyComponentSwapper.switchToLegacy(game, rework)) {
                        switchedGames.add(game.getName());
                        GameManager.save(
                                game, "Switched " + rework.name() + " components to their pre-rework versions.");
                    }
                },
                dryRun ? ExecutionLockType.READ : ExecutionLockType.WRITE);

        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                (dryRun ? "[DRY RUN] Would switch " : "Switched ") + rework.name() + " components in "
                        + StringHelper.pluralize(switchedGames.size(), "game") + ": "
                        + String.join(", ", switchedGames));
    }
}
