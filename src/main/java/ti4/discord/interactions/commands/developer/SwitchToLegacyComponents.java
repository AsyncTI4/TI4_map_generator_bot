package ti4.discord.interactions.commands.developer;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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

    private static final String FACTION_OPTION = "faction";
    private static final String CREATED_BEFORE_OPTION = "created_before";
    private static final String DRY_RUN_OPTION = "dry_run";

    SwitchToLegacyComponents() {
        super("switch_to_legacy", "Switches a faction's reworked components to their _legacy copies in running games.");
        addOptions(
                new OptionData(OptionType.STRING, FACTION_OPTION, "Faction whose components were reworked.", true),
                new OptionData(
                        OptionType.STRING,
                        CREATED_BEFORE_OPTION,
                        "Only games created before this date (YYYY-MM-DD), usually the rework's deploy day.",
                        true),
                new OptionData(
                        OptionType.BOOLEAN,
                        DRY_RUN_OPTION,
                        "Report what would change without saving anything (default true)."));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String faction = event.getOption(FACTION_OPTION, "", OptionMapping::getAsString)
                .trim()
                .toLowerCase(Locale.ROOT);
        LocalDate createdBefore;
        try {
            createdBefore = LocalDate.parse(event.getOption(CREATED_BEFORE_OPTION, "", OptionMapping::getAsString));
        } catch (DateTimeParseException e) {
            MessageHelper.sendMessageToChannel(event.getChannel(), "Give the date as YYYY-MM-DD.");
            return;
        }
        boolean dryRun = event.getOption(DRY_RUN_OPTION, true, OptionMapping::getAsBoolean);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                "Looking for running games created before " + createdBefore + " with reworked " + faction
                        + " components" + (dryRun ? " (dry run, nothing will be saved)." : "."));

        List<String> switchedGames = new ArrayList<>();
        ConsumeGameUtility.consumeGames(
                LegacyComponentSwapper.runningGamesCreatedBefore(createdBefore, GameManager.getManagedGames()),
                game -> {
                    if (dryRun) {
                        if (LegacyComponentSwapper.hasReworkedComponents(game, faction)) {
                            switchedGames.add(game.getName());
                        }
                    } else if (LegacyComponentSwapper.switchToLegacy(game, faction)) {
                        switchedGames.add(game.getName());
                        GameManager.save(game, "Switched " + faction + " components to their legacy copies.");
                    }
                },
                dryRun ? ExecutionLockType.READ : ExecutionLockType.WRITE);

        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                (dryRun ? "[DRY RUN] Would switch " : "Switched ") + faction + " components in "
                        + StringHelper.pluralize(switchedGames.size(), "game") + ": "
                        + String.join(", ", switchedGames));
    }
}
