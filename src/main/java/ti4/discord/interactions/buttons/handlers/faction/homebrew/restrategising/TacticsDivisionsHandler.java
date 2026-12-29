package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.math.NumberUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.NewStuffHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.CardEmojis;
import ti4.service.turn.StartTurnService;
import ti4.service.turn.TurnMessages;

@UtilityClass
public class TacticsDivisionsHandler {
    private static final String DISCARD = "tacticsDivisionsDiscard_";
    private static final String DRAW = "tacticsDivisionsDraw";
    private static final String KEEP = "tacticsDivisionsKeep_";
    private static final String PENDING = "tacticsDivisionsCards_";

    public static void start(Game game, Player player) {
        NewStuffHelper.sendPaginated(
                player.getCardsInfoThread(),
                discardMessage(player),
                discardButtons(player),
                List.of(),
                player.factionButtonChecker() + DISCARD);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentation()
                        + ", after discarding 1 action card for _Tactics Divisions_, draw 3 action cards and choose 1 to keep.",
                List.of(Buttons.green(
                        player.factionButtonChecker() + DRAW, "Draw 3 Action Cards", CardEmojis.getACEmoji(player))));
    }

    private static String discardMessage(Player player) {
        return player.getRepresentation() + ", choose 1 action card to discard for _Tactics Divisions_.";
    }

    private static List<Button> discardButtons(Player player) {
        return ActionCardHelper.getDiscardActionCardButtons(player, false).stream()
                .map(button -> button.withCustomId(player.factionButtonChecker()
                        + DISCARD
                        + button.getCustomId().substring("ac_discard_from_hand_".length())))
                .toList();
    }

    @ButtonHandler(DISCARD)
    public static void discard(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                discardMessage(player),
                () -> discardButtons(player),
                List.of(),
                player.factionButtonChecker() + DISCARD)) return;
        int number = NumberUtils.toInt(buttonID.substring(DISCARD.length()), -1);
        if (!discardCard(game, player, number)) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "That action card is no longer in your hand.");
            return;
        }
        ActionCardHelper.sendActionCardInfo(game, player);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(DRAW)
    public static void draw(Game game, Player player, ButtonInteractionEvent event) {
        if (!player.hasTech("reskelr")) return;
        if (!game.getStoredValue(PENDING + player.getFaction()).isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "Choose a card from the previous _Tactics Divisions_ draw first.");
            return;
        }
        Map<String, Integer> before = new HashMap<>(player.getActionCards());
        game.drawActionCard(player.getUserID(), 3);
        List<Map.Entry<String, Integer>> drawn = player.getActionCards().entrySet().stream()
                .filter(entry -> !Objects.equals(before.get(entry.getKey()), entry.getValue()))
                .toList();
        ButtonHelper.deleteMessage(event);
        if (drawn.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(), "No action cards were drawn for _Tactics Divisions_.");
            finish(event, game, player);
            return;
        }
        game.setStoredValue(
                PENDING + player.getFaction(),
                drawn.stream().map(entry -> String.valueOf(entry.getValue())).collect(Collectors.joining("|")));
        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : drawn) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + KEEP + entry.getValue(),
                    Mapper.getActionCard(entry.getKey()).getName(),
                    CardEmojis.getACEmoji(player)));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentation()
                        + ", choose 1 of the action cards drawn with _Tactics Divisions_ to keep; the others will be discarded.",
                buttons);
    }

    @ButtonHandler(KEEP)
    public static void keep(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String pendingKey = PENDING + player.getFaction();
        String pending = game.getStoredValue(pendingKey);
        String chosen = buttonID.substring(KEEP.length());
        List<String> cards = pending.isEmpty() ? List.of() : List.of(pending.split("\\|"));
        if (!cards.contains(chosen) || !player.getActionCards().containsValue(Integer.valueOf(chosen))) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "That action card is no longer available.");
            return;
        }
        for (String card : cards) {
            if (!card.equals(chosen)) discardCard(game, player, Integer.parseInt(card));
        }
        game.removeStoredValue(pendingKey);
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(), "You kept the selected action card from _Tactics Divisions_.");
        ActionCardHelper.finishActionCardDraw(game, player, cards.size(), false, true);
        ButtonHelper.deleteMessage(event);
        finish(event, game, player);
    }

    private static boolean discardCard(Game game, Player player, int number) {
        String id = player.getActionCards().entrySet().stream()
                .filter(entry -> entry.getValue() == number)
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
        if (id == null || !game.discardActionCard(player.getUserID(), number)) return false;
        MessageHelper.sendMessageToCorrectChannel(
                player,
                Msg.of("ac.discard.discarded")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("card", Arg.raw(Mapper.getActionCard(id).localizedName(Lang.of(player))))
                        .with("representation", Arg.raw(Mapper.getActionCard(id).getRepresentation(game))));
        return true;
    }

    private static void finish(ButtonInteractionEvent event, Game game, Player player) {
        TurnMessages.sendEndTurnPrompt(
                player.getCorrectChannel(),
                player,
                TurnMessages.endTurnPromptAnotherAction(),
                StartTurnService.getStartOfTurnButtons(player, game, true, event));
    }
}
