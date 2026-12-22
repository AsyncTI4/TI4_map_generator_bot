package ti4.discord.interactions.commands.homebrew;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.Subcommand;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.executors.ExecutionLockType;
import ti4.game.persistence.ConsumeGameUtility;
import ti4.game.persistence.GameManager;
import ti4.helpers.ButtonHelper;
import ti4.helpers.StringHelper;
import ti4.message.MessageHelper;

class SwitchToLegacyComponents extends Subcommand {

    private static final String FACTION_OPTION = "faction";
    private static final String CREATED_BEFORE_OPTION = "created_before";
    private static final String CONFIRM_PREFIX = "switchToLegacyConfirm_";
    private static final String CANCEL_PREFIX = "switchToLegacyCancel_";

    SwitchToLegacyComponents() {
        super("switch_to_legacy", "Switches a faction's reworked components to their _legacy copies in running games.");
        addOptions(
                new OptionData(OptionType.STRING, FACTION_OPTION, "Faction whose components were reworked.", true)
                        .setAutoComplete(true),
                new OptionData(
                        OptionType.STRING,
                        CREATED_BEFORE_OPTION,
                        "Only games created before this date (YYYY-MM-DD), usually the rework's deploy day.",
                        true));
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
        List<String> affectedGames = gamesWithReworkedComponents(faction, createdBefore);
        if (affectedGames.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    "No running games created before " + createdBefore + " have reworked " + faction + " components.");
            return;
        }
        String gameList =
                StringHelper.pluralize(affectedGames.size(), "game") + ": " + String.join(", ", affectedGames);
        String payload = event.getUser().getId() + "_" + createdBefore + "_" + faction;
        List<Button> buttons = List.of(
                Buttons.red(CONFIRM_PREFIX + payload, "Confirm"), Buttons.gray(CANCEL_PREFIX + payload, "Cancel"));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                "This will switch " + faction + " components to their legacy copies in " + gameList
                        + "\nPress Confirm to switch and save them.",
                buttons);
    }

    @ButtonHandler(value = CONFIRM_PREFIX, save = false)
    public static void confirm(ButtonInteractionEvent event, String buttonID) {
        String[] payload = buttonID.substring(CONFIRM_PREFIX.length()).split("_", 3);
        if (!pressedByRequester(event, payload[0])) return;
        ButtonHelper.deleteMessage(event);
        List<String> switchedGames = switchGames(payload[2], LocalDate.parse(payload[1]));
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                "Switched " + payload[2] + " components in "
                        + StringHelper.pluralize(switchedGames.size(), "game") + ": "
                        + String.join(", ", switchedGames));
    }

    @ButtonHandler(value = CANCEL_PREFIX, save = false)
    public static void cancel(ButtonInteractionEvent event, String buttonID) {
        String[] payload = buttonID.substring(CANCEL_PREFIX.length()).split("_", 3);
        if (!pressedByRequester(event, payload[0])) return;
        ButtonHelper.deleteMessage(event);
    }

    private static boolean pressedByRequester(ButtonInteractionEvent event, String requesterId) {
        if (event.getUser().getId().equals(requesterId)) return true;
        MessageHelper.sendEphemeralMessageToEventChannel(event, "Only the person who ran the command can press this.");
        return false;
    }

    private static List<String> gamesWithReworkedComponents(String faction, LocalDate createdBefore) {
        List<String> games = new ArrayList<>();
        ConsumeGameUtility.consumeGames(
                LegacyComponentSwapper.runningGamesCreatedBefore(createdBefore, GameManager.getManagedGames()),
                game -> {
                    if (LegacyComponentSwapper.hasReworkedComponents(game, faction)) games.add(game.getName());
                },
                ExecutionLockType.READ);
        return games;
    }

    private static List<String> switchGames(String faction, LocalDate createdBefore) {
        List<String> games = new ArrayList<>();
        ConsumeGameUtility.consumeGames(
                LegacyComponentSwapper.runningGamesCreatedBefore(createdBefore, GameManager.getManagedGames()),
                game -> {
                    if (LegacyComponentSwapper.switchToLegacy(game, faction)) {
                        games.add(game.getName());
                        GameManager.save(game, "Switched " + faction + " components to their legacy copies.");
                    }
                },
                ExecutionLockType.WRITE);
        return games;
    }
}
