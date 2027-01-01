package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kryxos;

import java.util.Comparator;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.NewStuffHelper;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.MutationModel;

@UtilityClass
public class KryxosMutationHandler {
    private static final String CHOOSE = "kryxosMutationChoose_";
    private static final String PAGE = "kryxosMutationPage_";

    public static boolean isRepeatableTechnology(String technology) {
        return "thkryxosfs".equals(technology) || "thkryxosmf".equals(technology);
    }

    public static boolean hasAvailableMutation(Player player, String technology) {
        return Mapper.getMutations().values().stream()
                .anyMatch(mutation ->
                        technology.equals(mutation.getTechnology()) && !player.hasMutation(mutation.getId()));
    }

    public static void offerMutation(Player player, String technology) {
        if (!isRepeatableTechnology(technology)) return;
        List<Button> buttons = mutationButtons(player, technology);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + ", there are no available mutations for this technology.");
            return;
        }
        NewStuffHelper.sendPaginated(
                player.getCorrectChannel(),
                prompt(player),
                buttons,
                List.of(),
                player.factionButtonChecker() + PAGE + technology + "_");
    }

    private static String prompt(Player player) {
        return player.getRepresentation() + ", choose a mutation to gain.";
    }

    private static List<Button> mutationButtons(Player player, String technology) {
        return Mapper.getMutations().values().stream()
                .filter(mutation -> technology.equals(mutation.getTechnology()))
                .filter(mutation -> !player.hasMutation(mutation.getId()))
                .sorted(Comparator.comparing(MutationModel::getName))
                .map(mutation ->
                        Buttons.green(player.factionButtonChecker() + CHOOSE + mutation.getId(), mutation.getName()))
                .toList();
    }

    @ButtonHandler(PAGE)
    public static void changePage(ButtonInteractionEvent event, Player player, String buttonID) {
        String technology = buttonID.substring(PAGE.length(), buttonID.indexOf("_page"));
        if (!isRepeatableTechnology(technology) || !player.hasTech(technology)) return;
        NewStuffHelper.turnPage(
                event,
                buttonID,
                prompt(player),
                () -> mutationButtons(player, technology),
                List.of(),
                player.factionButtonChecker() + PAGE + technology + "_");
    }

    @ButtonHandler(CHOOSE)
    public static void chooseMutation(ButtonInteractionEvent event, Player player, String buttonID) {
        MutationModel mutation = Mapper.getMutation(buttonID.substring(CHOOSE.length()));
        if (mutation == null
                || !isRepeatableTechnology(mutation.getTechnology())
                || !player.hasTech(mutation.getTechnology())
                || player.hasMutation(mutation.getId())) {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), "That mutation is no longer available.");
            return;
        }
        player.addMutation(mutation.getId());
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(), player.getRepresentation() + " gained **" + mutation.getName() + "**.");
        ButtonHelper.deleteMessage(event);
    }
}
