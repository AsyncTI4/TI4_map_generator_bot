package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

@UtilityClass
class ProjectRiderAcd2ButtonHandler {

    private static final String PROJECT_RIDER_SELECTED_CARDS_PREFIX = "projectRiderSelectedCards_";
    private static final String PROJECT_RIDER_PICK_PREFIX = "projectRiderPickFromDiscard_";
    private static final int PROJECT_RIDER_MAX_SELECTIONS = 2;

    @ButtonHandler("resolveProjectRider")
    public static void resolveProjectRider(Player player, Game game, ButtonInteractionEvent event) {
        game.setStoredValue(getProjectRiderSelectionKey(player), "");
        ButtonHelper.deleteMessage(event);

        if (getProjectRiderSelectableCards(game, player).isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.projectRiderAcd2.discardEmpty")
                            .withPlayer(player)
                            .build(game));
            return;
        }

        sendProjectRiderSelectionButtons(player, game, new ArrayList<>());
    }

    @ButtonHandler("projectRiderCardPick_")
    public static void resolveProjectRiderCardPick(Player player, Game game, ButtonInteractionEvent event) {
        ActionCardHelper.pickACardFromDiscardStep1(
                game,
                player,
                PROJECT_RIDER_PICK_PREFIX,
                Msg.of("ac.projectRiderAcd2.chooseCard")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                player.getCorrectChannel());
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("projectRiderPickFromDiscard_")
    public static void resolveProjectRiderPickFromDiscard(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String acId = buttonID.replace(PROJECT_RIDER_PICK_PREFIX, "");
        List<String> selectedCards = new ArrayList<>(getProjectRiderSelections(game, player));
        ButtonHelper.deleteMessage(event);
        if (selectedCards.contains(acId)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.projectRiderAcd2.alreadySelected")
                            .withPlayer(player)
                            .with("card", Arg.model(ModelType.ACTION_CARD, acId))
                            .build(game));
            sendProjectRiderSelectionButtons(player, game, selectedCards);
            return;
        }
        if (!isProjectRiderCardSelectable(game, player, acId)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.projectRiderAcd2.notInDiscard")
                            .withPlayer(player)
                            .build(game));
            sendProjectRiderSelectionButtons(player, game, selectedCards);
            return;
        }
        if (selectedCards.size() >= PROJECT_RIDER_MAX_SELECTIONS) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.projectRiderAcd2.maximumSelected")
                            .withPlayer(player)
                            .build(game));
            sendProjectRiderSelectionButtons(player, game, selectedCards);
            return;
        }

        selectedCards.add(acId);
        setProjectRiderSelections(game, player, selectedCards);
        sendProjectRiderSelectionButtons(player, game, selectedCards);
    }

    @ButtonHandler("projectRiderDone")
    public static void resolveProjectRiderDone(Player player, Game game, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        sendProjectRiderSelectionSummary(game, player, getProjectRiderSelections(game, player));
    }

    @ButtonHandler("resolveProjectRiderReward")
    public static void resolveProjectRiderReward(Player player, Game game, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        List<String> selectedCards = new ArrayList<>(getProjectRiderSelections(game, player));
        game.setStoredValue(getProjectRiderSelectionKey(player), "");
        if (selectedCards.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.projectRiderAcd2.nothingSelected")
                            .withPlayer(player)
                            .build(game));
            return;
        }

        List<String> retrievedCards = new ArrayList<>();
        List<String> unavailableCards = new ArrayList<>();
        for (String acId : selectedCards) {
            Integer acIndex = game.getDiscardActionCards().get(acId);
            if (acIndex == null
                    || !isProjectRiderCardSelectable(game, player, acId)
                    || !game.pickActionCard(player.getUserID(), acIndex)) {
                unavailableCards.add(Mapper.getActionCard(acId).localizedName(Lang.of(game)));
                continue;
            }
            retrievedCards.add(Mapper.getActionCard(acId).localizedName(Lang.of(game)));
        }

        if (!retrievedCards.isEmpty()) {
            ActionCardHelper.sendActionCardInfo(game, player);
            ButtonHelper.checkACLimit(game, player);
        }

        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.projectRiderAcd2.resolved")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("anyRetrieved", Arg.yesNo(!retrievedCards.isEmpty()))
                        .with("retrieved", formatProjectRiderCardNames(retrievedCards))
                        .with("anyUnavailable", Arg.yesNo(!unavailableCards.isEmpty()))
                        .with("unavailable", formatProjectRiderCardNames(unavailableCards))
                        .build(game));
    }

    private static void sendProjectRiderSelectionButtons(Player player, Game game, List<String> selectedCards) {
        boolean canPickMore = selectedCards.size() < PROJECT_RIDER_MAX_SELECTIONS
                && !getProjectRiderSelectableCards(game, player).isEmpty();

        List<Button> buttons = new ArrayList<>();
        if (canPickMore) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "projectRiderCardPick_1",
                    Msg.of("ac.projectRiderAcd2.pickCard.button"),
                    game));
        }
        buttons.add(
                Buttons.blue(player.factionButtonChecker() + "projectRiderDone", Msg.of("common.done.button"), game));

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.projectRiderAcd2.chooseCards")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("canPickMore", Arg.yesNo(canPickMore))
                        .with("count", PROJECT_RIDER_MAX_SELECTIONS)
                        .with("anySelected", Arg.yesNo(!selectedCards.isEmpty()))
                        .with("selected", formatProjectRiderCardIds(game, selectedCards))
                        .build(game),
                buttons);
    }

    private static void sendProjectRiderSelectionSummary(Game game, Player player, List<String> selectedCards) {

        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.projectRiderAcd2.selected")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("anySelected", Arg.yesNo(!selectedCards.isEmpty()))
                        .with("selected", formatProjectRiderCardIds(game, selectedCards))
                        .build(game));
    }

    private static List<String> getProjectRiderSelections(Game game, Player player) {
        String storedValue = game.getStoredValue(getProjectRiderSelectionKey(player));
        if (storedValue.isBlank()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(List.of(storedValue.split(",")));
    }

    private static void setProjectRiderSelections(Game game, Player player, List<String> selectedCards) {
        game.setStoredValue(getProjectRiderSelectionKey(player), String.join(",", selectedCards));
    }

    private static String getProjectRiderSelectionKey(Player player) {
        return PROJECT_RIDER_SELECTED_CARDS_PREFIX + player.getUserID();
    }

    private static List<String> getProjectRiderSelectableCards(Game game, Player player) {
        return game.getDiscardActionCards().keySet().stream()
                .filter(acId -> isProjectRiderCardSelectable(game, player, acId))
                .toList();
    }

    private static boolean isProjectRiderCardSelectable(Game game, Player player, String acId) {
        return game.getDiscardActionCards().containsKey(acId)
                && game.getDiscardACStatus().get(acId) == null
                && ActionCardHelper.isDiscardVisible(game, player, acId);
    }

    private static String formatProjectRiderCardIds(Game game, List<String> actionCards) {
        return formatProjectRiderCardNames(actionCards.stream()
                .map(acId -> Mapper.getActionCard(acId).localizedName(Lang.of(game)))
                .toList());
    }

    private static String formatProjectRiderCardNames(List<String> actionCards) {
        return actionCards.stream().map(name -> "_" + name + "_").collect(java.util.stream.Collectors.joining(", "));
    }
}
