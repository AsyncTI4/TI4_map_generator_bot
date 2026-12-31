package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.NewStuffHelper;
import ti4.i18n.Lang;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.info.KnownCardsService;
import ti4.service.info.KnownCardsService.KnownCardType;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.service.turn.StartTurnService;
import ti4.service.turn.TurnMessages;

@UtilityClass
public class GuildSecretsHandler {
    private static final String TARGET = "guildSecretsTarget_";
    private static final String SELECT = "guildSecretsSelect_";
    private static final String FINISH = "guildSecretsFinish_";
    private static final String REPLY = "guildSecretsReply_";
    private static final String SELECTED = "guildSecretsSelected_";
    private static final String RESPONDED = "guildSecretsResponded_";

    public static void start(Game game, Player player, GenericInteractionCreateEvent event) {
        List<Button> buttons = game.getRealPlayersExcludingThis(player).stream()
                .map(target -> FoWHelper.fogSafeTargetButton(
                        player.factionButtonChecker() + TARGET + target.getColor(), "green", target, player))
                .toList();
        if (buttons.isEmpty() || player.getSecrets().isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    "_Guild Secrets_ requires another player and at least one unscored secret objective in your hand.");
            finishTurn(game, player, event);
            return;
        }
        NewStuffHelper.sendPaginated(
                player.getCardsInfoThread(),
                "Choose a player to show secret objectives to with _Guild Secrets_.",
                buttons,
                List.of(),
                player.factionButtonChecker() + TARGET);
    }

    @ButtonHandler(TARGET)
    public static void chooseTarget(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                "Choose a player to show secret objectives to with _Guild Secrets_.",
                () -> game.getRealPlayersExcludingThis(player).stream()
                        .map(target -> FoWHelper.fogSafeTargetButton(
                                player.factionButtonChecker() + TARGET + target.getColor(), "green", target, player))
                        .toList(),
                List.of(),
                player.factionButtonChecker() + TARGET)) return;
        Player target = game.getPlayerFromColorOrFaction(buttonID.substring(TARGET.length()));
        if (target == null || target == player || !player.hasTech("resyssy")) return;
        game.removeStoredValue(selectionKey(player, target));
        ButtonHelper.deleteMessage(event);
        sendSelection(game, player, target);
    }

    private static String selectionKey(Player player, Player target) {
        return SELECTED + player.getColor() + "_" + target.getColor();
    }

    private static List<String> selected(Game game, Player player, Player target) {
        String stored = game.getStoredValue(selectionKey(player, target));
        return stored.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(stored.split(",")));
    }

    private static List<Button> selectionButtons(Game game, Player player, Player target) {
        List<String> selected = selected(game, player, target);
        return player.getSecrets().entrySet().stream()
                .filter(entry -> !selected.contains(String.valueOf(entry.getValue())))
                .filter(entry -> Mapper.getSecretObjective(entry.getKey()) != null)
                .map(entry -> Buttons.green(
                        player.factionButtonChecker() + SELECT + target.getColor() + "|" + entry.getValue(),
                        Mapper.getSecretObjective(entry.getKey()).getName()))
                .toList();
    }

    private static List<Button> finishButtons(Game game, Player player, Player target) {
        if (selected(game, player, target).isEmpty()) return List.of();
        return List.of(
                Buttons.blue(player.factionButtonChecker() + FINISH + target.getColor(), "Show Selected Objectives"));
    }

    private static void sendSelection(Game game, Player player, Player target) {
        NewStuffHelper.sendPaginated(
                player.getCardsInfoThread(),
                "Choose one or more of your unscored secret objectives to show with _Guild Secrets_. Selected: "
                        + selected(game, player, target).size() + ".",
                selectionButtons(game, player, target),
                finishButtons(game, player, target),
                player.factionButtonChecker() + SELECT + target.getColor() + "|");
    }

    @ButtonHandler(SELECT)
    public static void select(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring(SELECT.length()).split("\\|", 2);
        if (parts.length != 2) return;
        Player target = game.getPlayerFromColorOrFaction(parts[0]);
        if (target == null || target == player || !player.hasTech("resyssy")) return;
        String message =
                "Choose one or more of your unscored secret objectives to show with _Guild Secrets_. Selected: "
                        + selected(game, player, target).size() + ".";
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                message,
                () -> selectionButtons(game, player, target),
                finishButtons(game, player, target),
                player.factionButtonChecker() + SELECT + target.getColor() + "|")) return;
        List<String> chosen = selected(game, player, target);
        if (chosen.contains(parts[1])
                || player.getSecrets().values().stream()
                        .noneMatch(id -> id.toString().equals(parts[1]))) return;
        chosen.add(parts[1]);
        game.setStoredValue(selectionKey(player, target), String.join(",", chosen));
        ButtonHelper.deleteMessage(event);
        sendSelection(game, player, target);
    }

    @ButtonHandler(FINISH)
    public static void finish(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Player target = game.getPlayerFromColorOrFaction(buttonID.substring(FINISH.length()));
        if (target == null || target == player || !player.hasTech("resyssy")) return;
        List<String> chosen = selected(game, player, target);
        List<String> objectives = player.getSecrets().entrySet().stream()
                .filter(entry -> chosen.contains(String.valueOf(entry.getValue())))
                .map(Map.Entry::getKey)
                .toList();
        if (objectives.isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "Choose at least one objective still in your hand.");
            return;
        }
        game.removeStoredValue(selectionKey(player, target));
        for (String objective : objectives) showObjective(game, player, target, objective);
        ButtonHelper.deleteMessage(event);
        if (!target.getSecrets().isEmpty()) {
            game.removeStoredValue(responseKey(target, player));
            sendResponse(
                    game,
                    target,
                    player,
                    Math.min(objectives.size(), target.getSecrets().size()));
            MessageHelper.sendMessageToChannel(
                    target.getCorrectChannel(),
                    target.getRepresentation() + ", check your Cards Info to respond to _Guild Secrets_.");
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(), "The selected player has no unscored secret objectives to show.");
        }
        finishTurn(game, player, event);
    }

    @ButtonHandler(REPLY)
    public static void reply(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring(REPLY.length()).split("\\|", 3);
        if (parts.length != 3) return;
        Player target = game.getPlayerFromColorOrFaction(parts[0]);
        if (target == null || target == player) return;
        int required;
        try {
            required = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return;
        }
        String message = responseMessage(game, player, target, required);
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                message,
                () -> responseButtons(game, player, target, required),
                List.of(),
                player.factionButtonChecker() + REPLY + target.getColor() + "|" + required + "|")) return;
        List<String> responded = responded(game, player, target);
        if (responded.contains(parts[2]) || responded.size() >= required) return;
        String objective = player.getSecrets().entrySet().stream()
                .filter(entry -> entry.getValue().toString().equals(parts[2]))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
        if (objective == null) return;
        showObjective(game, player, target, objective);
        responded.add(parts[2]);
        ButtonHelper.deleteMessage(event);
        if (responded.size() >= required
                || responded.size() >= player.getSecrets().size()) {
            game.removeStoredValue(responseKey(player, target));
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(), "You have finished showing objectives for _Guild Secrets_.");
        } else {
            game.setStoredValue(responseKey(player, target), String.join(",", responded));
            sendResponse(game, player, target, required);
        }
    }

    private static String responseKey(Player player, Player target) {
        return RESPONDED + player.getColor() + "_" + target.getColor();
    }

    private static List<String> responded(Game game, Player player, Player target) {
        String stored = game.getStoredValue(responseKey(player, target));
        return stored.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(stored.split(",")));
    }

    private static List<Button> responseButtons(Game game, Player player, Player target, int required) {
        List<String> alreadyShown = responded(game, player, target);
        return player.getSecrets().entrySet().stream()
                .filter(entry -> !alreadyShown.contains(String.valueOf(entry.getValue())))
                .filter(entry -> Mapper.getSecretObjective(entry.getKey()) != null)
                .map(entry -> Buttons.green(
                        player.factionButtonChecker() + REPLY + target.getColor() + "|" + required + "|"
                                + entry.getValue(),
                        Mapper.getSecretObjective(entry.getKey()).getName()))
                .toList();
    }

    private static String responseMessage(Game game, Player player, Player target, int required) {
        return "_Guild Secrets_: show " + required + " unscored secret objective(s). Shown: "
                + responded(game, player, target).size() + ".";
    }

    private static void sendResponse(Game game, Player player, Player target, int required) {
        NewStuffHelper.sendPaginated(
                player.getCardsInfoThread(),
                responseMessage(game, player, target, required),
                responseButtons(game, player, target, required),
                List.of(),
                player.factionButtonChecker() + REPLY + target.getColor() + "|" + required + "|");
    }

    private static void showObjective(Game game, Player owner, Player viewer, String objective) {
        KnownCardsService.recordCardShown(
                viewer, owner, KnownCardType.SECRET_OBJECTIVE, KnownCardsService.secretObjectiveName(objective));
        MessageHelper.sendMessageToChannel(
                viewer.getCardsInfoThread(),
                "A player showed you a secret objective using _Guild Secrets_:\n"
                        + SecretObjectiveInfoService.getSecretObjectiveRepresentation(objective, Lang.of(viewer)));
    }

    private static void finishTurn(Game game, Player player, GenericInteractionCreateEvent event) {
        TurnMessages.sendEndTurnPrompt(
                player.getCorrectChannel(),
                player,
                TurnMessages.endTurnPromptAnotherAction(),
                StartTurnService.getStartOfTurnButtons(player, game, true, event));
    }
}
