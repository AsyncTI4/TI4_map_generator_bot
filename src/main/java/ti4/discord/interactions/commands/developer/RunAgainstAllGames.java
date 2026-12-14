package ti4.discord.interactions.commands.developer;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.Subcommand;
import ti4.executors.ExecutionLockType;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.game.persistence.ConsumeGameUtility;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.helpers.StringHelper;
import ti4.message.MessageHelper;

class RunAgainstAllGames extends Subcommand {

    private static final String DRY_RUN_OPTION = "dry_run";
    private static final LocalDate ONYXXA_REWORK_DATE = LocalDate.of(2026, 12, 5);

    RunAgainstAllGames() {
        super(
                "run_against_all_games",
                "Switches running games' Onyxxa components to their pre-rework versions, keeping their state.");
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                DRY_RUN_OPTION,
                "Report what would change without saving anything (default true)."));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        boolean dryRun = event.getOption(DRY_RUN_OPTION, true, OptionMapping::getAsBoolean);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                "Looking for running games with reworked Onyxxa components"
                        + (dryRun ? " (dry run, nothing will be saved)." : "."));

        List<String> switchedGames = new ArrayList<>();
        ConsumeGameUtility.consumeGames(
                gamesCreatedBeforeTheOnyxxaRework(GameManager.getManagedGames()),
                game -> {
                    if (dryRun) {
                        if (hasReworkedOnyxxaComponents(game)) switchedGames.add(game.getName());
                    } else if (switchToLegacyOnyxxa(game)) {
                        switchedGames.add(game.getName());
                        GameManager.save(game, "Switched Onyxxa components to their pre-rework versions.");
                    }
                },
                dryRun ? ExecutionLockType.READ : ExecutionLockType.WRITE);

        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                (dryRun ? "[DRY RUN] Would switch " : "Switched ") + "Onyxxa components in "
                        + StringHelper.pluralize(switchedGames.size(), "game") + ": "
                        + String.join(", ", switchedGames));
    }

    static List<String> gamesCreatedBeforeTheOnyxxaRework(List<ManagedGame> managedGames) {
        return managedGames.stream()
                .filter(managedGame -> !managedGame.isHasEnded())
                .filter(managedGame -> !Instant.ofEpochMilli(managedGame.getCreationDateTime())
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                        .isAfter(ONYXXA_REWORK_DATE))
                .map(ManagedGame::getName)
                .toList();
    }

    static boolean hasReworkedOnyxxaComponents(Game game) {
        return game.getPlayers().values().stream()
                .anyMatch(player -> player.hasBreakthrough("onyxxabt")
                        || player.hasLeader("onyxxacommander")
                        || player.hasLeader("onyxxahero")
                        || player.getUnitsOwned().contains("onyxxa_flagship")
                        || techLists(player).stream().anyMatch(techs -> techs.contains("baconcy")));
    }

    static boolean switchToLegacyOnyxxa(Game game) {
        boolean changed = false;
        for (Player player : game.getPlayers().values()) {
            changed |= player.changeBreakthrough("onyxxabt", "onyxxabt_legacy");
            changed |= replaceLeader(player, "onyxxacommander", "onyxxacommander_legacy");
            changed |= replaceLeader(player, "onyxxahero", "onyxxahero_legacy");
            for (List<String> techs : techLists(player)) {
                changed |= replaceInList(techs, "baconcy", "baconcy_legacy");
            }
            if (player.removeOwnedUnitByID("onyxxa_flagship")) {
                player.addOwnedUnitByID("onyxxa_flagship_legacy");
                changed = true;
            }
        }
        return changed;
    }

    private static List<List<String>> techLists(Player player) {
        return List.of(
                player.getTechs(), player.getExhaustedTechs(), player.getFactionTechs(), player.getPurgedTechs());
    }

    private static boolean replaceInList(List<String> list, String oldId, String newId) {
        int index = list.indexOf(oldId);
        if (index < 0) return false;
        list.set(index, newId);
        return true;
    }

    private static boolean replaceLeader(Player player, String oldId, String newId) {
        List<Leader> leaders = player.getLeaders();
        for (int i = 0; i < leaders.size(); i++) {
            Leader old = leaders.get(i);
            if (!oldId.equals(old.getId())) continue;
            leaders.set(
                    i,
                    new Leader(
                            newId, old.getType(), old.getTgCount(), old.isExhausted(), old.isLocked(), old.isActive()));
            return true;
        }
        return false;
    }
}
