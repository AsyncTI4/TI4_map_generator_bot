package ti4.discord.interactions.buttons.handlers.relics.ignisaurora;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.BeansRelicHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.objectives.DrawSecretService;

@UtilityClass
public class VisionOfElepharHandler {

    public static final String RELIC_ID = "baldrick_visionofelephar";
    private static final String RELIC_NAME = "_The Vision of Elephar_";
    private static final String LOOK = "elepharLook_";
    private static final String PURGE = "elepharPurge_";
    private static final String ACTION_CARD_DECK = "actioncards";
    private static final String SECRET_OBJECTIVE = "secret";
    private static final List<String> EXPLORE_TYPES = List.of("cultural", "industrial", "hazardous", "frontier");

    public static void offerAtStartOfTurn(Game game, Player player) {
        if (!player.hasRelic(RELIC_ID)) return;
        String prefix = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.blue(prefix + LOOK + ACTION_CARD_DECK, "Look: Action Card Deck", CardEmojis.ActionCard));
        for (String type : EXPLORE_TYPES) {
            if (hasExploreCards(game, type)) {
                buttons.add(Buttons.gray(
                        prefix + LOOK + type,
                        "Look: " + StringUtils.capitalize(type) + " Deck",
                        ExploreEmojis.getTraitEmoji(type)));
            }
        }
        buttons.add(Buttons.green(
                prefix + PURGE + SECRET_OBJECTIVE, "Purge: Draw 1 Secret Objective", CardEmojis.SecretObjective));
        buttons.add(
                Buttons.green(prefix + PURGE + ACTION_CARD_DECK, "Purge: Draw 2 Action Cards", CardEmojis.ActionCard));
        buttons.add(Buttons.red(prefix + "deleteButtons", "Done"));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged() + ", at the start of your turn you may use " + RELIC_NAME
                        + " to look at the top and bottom card of the action card deck or of 1 exploration deck."
                        + " You may also purge it to draw 1 secret objective or 2 action cards.",
                buttons);
    }

    private static boolean hasExploreCards(Game game, String type) {
        return !game.getExploreDeck(type).isEmpty();
    }

    @ButtonHandler(LOOK)
    public static void look(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (!player.hasRelic(RELIC_ID)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        String deck = buttonID.substring(LOOK.length());
        if (ACTION_CARD_DECK.equals(deck)) {
            lookAtActionCardDeck(game, player);
        } else if (EXPLORE_TYPES.contains(deck)) {
            lookAtExploreDeck(game, player, deck);
        }
        ButtonHelper.deleteButtonsWithPartialID(event, LOOK);
    }

    private static void lookAtActionCardDeck(Game game, Player player) {
        List<String> deck = game.getActionCards();
        if (deck.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Texts.getBean().render(Msg.of("common.game.actionEmpty"), Lang.of(game), game));
            return;
        }
        List<MessageEmbed> embeds = topAndBottom(deck).stream()
                .map(id -> Mapper.getActionCard(id).getRepresentationEmbed())
                .toList();
        sendPeek(player, "action card deck", deck.size(), embeds);
    }

    private static void lookAtExploreDeck(Game game, Player player, String type) {
        List<String> deck = game.getExploreDeck(type);
        String deckName = ExploreEmojis.getTraitEmoji(type) + type + " exploration deck";
        if (deck.isEmpty()) {
            MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), "The " + deckName + " is empty.");
            return;
        }
        List<MessageEmbed> embeds = topAndBottom(deck).stream()
                .map(id -> Mapper.getExplore(id).getRepresentationEmbed())
                .toList();
        sendPeek(player, deckName, deck.size(), embeds);
    }

    private static List<String> topAndBottom(List<String> deck) {
        if (deck.size() == 1) return List.of(deck.getFirst());
        return List.of(deck.getFirst(), deck.getLast());
    }

    private static void sendPeek(Player player, String deckName, int deckSize, List<MessageEmbed> embeds) {
        String message = deckSize == 1
                ? "With " + RELIC_NAME + ", you looked at the " + deckName + ". It holds only 1 card:"
                : "With " + RELIC_NAME + ", you looked at the " + deckName + ". The first card is the top, the"
                        + " second is the bottom:";
        MessageHelper.sendMessageToChannelWithEmbeds(player.getCardsInfoThread(), message, embeds);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " used " + RELIC_NAME + " to look at the top and bottom card of the "
                        + deckName + ".");
    }

    @ButtonHandler(PURGE)
    public static void purge(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        ButtonHelper.deleteMessage(event);
        if (!player.hasRelic(RELIC_ID)) return;
        player.removeRelic(RELIC_ID);
        player.removeExhaustedRelic(RELIC_ID);
        BeansRelicHandler.onRelicPurged(game, player, RELIC_ID);
        String choice = buttonID.substring(PURGE.length());
        boolean drawSecret = SECRET_OBJECTIVE.equals(choice);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " purged " + RELIC_NAME + " to draw "
                        + (drawSecret ? "1 secret objective." : "2 action cards."));
        if (drawSecret) {
            DrawSecretService.drawSO(event, game, player);
        } else {
            ActionCardHelper.drawActionCards(player, 2);
        }
    }
}
