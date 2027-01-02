package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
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
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.CardEmojis;
import ti4.service.info.SecretObjectiveInfoService;

@UtilityClass
class OracleAcd2ButtonHandler {

    private static final Arg.Value CARD = Arg.model(ModelType.ACTION_CARD, "oracle");
    private static final String NO_CARD = "none";
    private static final int ADDITIONAL_CARDS = 2;

    private enum Deck {
        ACTIONCARD(true),
        SECRETOBJECTIVE(true),
        CULTURAL(false),
        INDUSTRIAL(false),
        HAZARDOUS(false),
        FRONTIER(false),
        RELIC(false);

        private final boolean heldInHand;

        Deck(boolean heldInHand) {
            this.heldInHand = heldInHand;
        }
    }

    @ButtonHandler("resolveOracle")
    public static void resolveOracle(Player player, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Deck deck : Deck.values()) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "oracleDeck_" + deck.name(),
                    Msg.of("ac.oracleAcd2.drawFrom.button").with("deck", deck.name()),
                    player));
        }
        buttons.add(Buttons.cancelDeleteButtons(Lang.of(player)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.oracleAcd2.chooseDeck")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player.getGame()),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("oracleDeck_")
    public static void chooseDeck(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Deck deck = parseDeck(buttonID.replace("oracleDeck_", ""));
        ButtonHelper.deleteMessage(event);
        if (deck == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), Msg.of("ac.effect.failed").with("card", CARD), game);
            return;
        }
        if (deck.heldInHand) {
            askForDrawnCard(player, deck);
        } else {
            offerTopCards(player, game, deck);
        }
    }

    @ButtonHandler("oracleTop_")
    public static void keepTopCard(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.replace("oracleTop_", "").split("_", 2);
        Deck deck = parts.length < 2 ? null : parseDeck(parts[0]);
        ButtonHelper.deleteMessage(event);
        if (deck == null || !topCards(game, deck).contains(parts[1])) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), Msg.of("ac.effect.failed").with("card", CARD), game);
            return;
        }

        List<String> purged = new ArrayList<>(topCards(game, deck));
        purged.remove(parts[1]);
        purged.forEach(cardId -> purgeFromDeck(game, deck, cardId));
        placeOnTop(game, deck, parts[1]);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.oracleAcd2.resolvedOnTop")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("deck", deck.name())
                        .with("count", purged.size())
                        .build(game));
    }

    private static void askForDrawnCard(Player player, Deck deck) {
        List<Button> buttons = handButtons(player, deck, player.factionButtonChecker() + "oracleDrawn_" + deck.name());
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + "oracleDrawn_" + deck.name() + "_" + NO_CARD,
                Msg.of("ac.oracleAcd2.noCardDrawn.button"),
                player));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("ac.oracleAcd2.chooseDrawnCard")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("deck", deck.name())
                        .build(player.getGame()),
                buttons);
    }

    private static void offerTopCards(Player player, Game game, Deck deck) {
        List<String> cards = topCards(game, deck);
        if (cards.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.oracleAcd2.deckEmpty")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("deck", deck.name())
                            .build(game));
            return;
        }
        List<Button> buttons = new ArrayList<>();
        List<MessageEmbed> embeds = new ArrayList<>();
        for (String cardId : cards) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "oracleTop_" + deck.name() + "_" + cardId,
                    Msg.of("common.keep.button").with("name", topCardName(deck, cardId)),
                    game));
            embeds.add(topCardEmbed(deck, cardId));
        }
        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                player.getCardsInfoThread(),
                Msg.of("ac.oracleAcd2.topCards")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("count", cards.size())
                        .with("deck", deck.name())
                        .build(game),
                embeds,
                buttons);
    }

    @ButtonHandler("oracleDrawn_")
    public static void chooseDrawnCard(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.replace("oracleDrawn_", "").split("_", 2);
        Deck deck = parts.length < 2 ? null : parseDeck(parts[0]);
        ButtonHelper.deleteMessage(event);
        if (deck == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), Msg.of("ac.effect.failed").with("card", CARD), game);
            return;
        }

        List<Integer> candidates = new ArrayList<>(drawAdditionalCards(game, player, deck));
        if (!NO_CARD.equals(parts[1])) {
            candidates.add(Integer.parseInt(parts[1]));
        }
        candidates.removeIf(index -> !hand(player, deck).containsValue(index));
        if (candidates.size() < 2) {
            finish(game, player, deck, 0);
            return;
        }

        String candidateIds = candidates.stream().map(String::valueOf).collect(Collectors.joining("-"));
        List<Button> buttons = new ArrayList<>();
        for (Integer index : candidates) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "oracleKeep_" + deck.name() + "_" + index + "_" + candidateIds,
                    Msg.of("common.keep.button").with("name", cardName(player, deck, index)),
                    game));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("ac.oracleAcd2.chooseKept")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("count", ADDITIONAL_CARDS)
                        .with("deck", deck.name())
                        .build(game),
                buttons);
    }

    @ButtonHandler("oracleKeep_")
    public static void keepCard(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.replace("oracleKeep_", "").split("_", 3);
        Deck deck = parts.length < 3 ? null : parseDeck(parts[0]);
        ButtonHelper.deleteMessage(event);
        if (deck == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), Msg.of("ac.effect.failed").with("card", CARD), game);
            return;
        }

        Integer kept = Integer.valueOf(parts[1]);
        List<Integer> toPurge = Arrays.stream(parts[2].split("-"))
                .map(Integer::valueOf)
                .filter(index -> !index.equals(kept))
                .filter(index -> hand(player, deck).containsValue(index))
                .toList();
        toPurge.forEach(index -> purge(game, player, deck, index));
        finish(game, player, deck, toPurge.size());
    }

    private static void finish(Game game, Player player, Deck deck, int purged) {
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.oracleAcd2.resolved")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("deck", deck.name())
                        .with("count", purged)
                        .build(game));
        switch (deck) {
            case ACTIONCARD -> ActionCardHelper.sendActionCardInfo(game, player);
            case SECRETOBJECTIVE -> SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);
            default -> {}
        }
    }

    private static List<Integer> drawAdditionalCards(Game game, Player player, Deck deck) {
        Set<Integer> before = new HashSet<>(hand(player, deck).values());
        switch (deck) {
            case ACTIONCARD -> game.drawActionCard(player.getUserID(), ADDITIONAL_CARDS);
            case SECRETOBJECTIVE -> {
                for (int i = 0;
                        i < ADDITIONAL_CARDS && !game.getSecretObjectives().isEmpty();
                        i++) {
                    game.drawSpecificSecretObjective(game.getSecretObjectives().getFirst(), player.getUserID());
                }
            }
            default -> {}
        }
        return hand(player, deck).values().stream()
                .filter(index -> !before.contains(index))
                .toList();
    }

    private static void purge(Game game, Player player, Deck deck, Integer index) {
        switch (deck) {
            case ACTIONCARD -> game.purgedActionCard(player.getUserID(), index);
            case SECRETOBJECTIVE -> player.removeSecret(index);
            default -> {}
        }
    }

    private static Map<String, Integer> hand(Player player, Deck deck) {
        return switch (deck) {
            case ACTIONCARD -> player.getActionCards();
            case SECRETOBJECTIVE -> player.getSecretsUnscored();
            default -> Map.of();
        };
    }

    private static List<Button> handButtons(Player player, Deck deck, String idPrefix) {
        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, Integer> card : hand(player, deck).entrySet()) {
            buttons.add(Buttons.green(
                    idPrefix + "_" + card.getValue(), cardName(player, deck, card.getValue()), cardEmoji(deck)));
        }
        return buttons;
    }

    private static String cardName(Player player, Deck deck, Integer index) {
        SupportedLanguage language = Lang.of(player);
        return hand(player, deck).entrySet().stream()
                .filter(card -> card.getValue().equals(index))
                .map(card -> switch (deck) {
                    case ACTIONCARD -> Mapper.getActionCard(card.getKey()).localizedName(language);
                    case SECRETOBJECTIVE ->
                        Mapper.getSecretObjective(card.getKey()).localizedName(language);
                    default -> Msg.of("ac.oracleAcd2.unknownCard").build(language);
                })
                .findFirst()
                .orElseGet(() -> Msg.of("ac.oracleAcd2.unknownCard").build(language));
    }

    private static String cardEmoji(Deck deck) {
        return switch (deck) {
            case ACTIONCARD -> CardEmojis.ActionCard.toString();
            case SECRETOBJECTIVE -> CardEmojis.SecretObjective.toString();
            default -> "";
        };
    }

    private static List<String> topCards(Game game, Deck deck) {
        int count = ADDITIONAL_CARDS + 1;
        if (deck == Deck.RELIC) {
            return game.getAllRelics().stream().limit(count).toList();
        }
        return game.peekExploreTop(deck.name().toLowerCase(), count);
    }

    private static void placeOnTop(Game game, Deck deck, String cardId) {
        if (deck == Deck.RELIC) {
            game.getAllRelics().remove(cardId);
            game.getAllRelics().addFirst(cardId);
        } else {
            game.placeExploreOnTop(cardId);
        }
    }

    private static void purgeFromDeck(Game game, Deck deck, String cardId) {
        if (deck == Deck.RELIC) {
            game.getAllRelics().remove(cardId);
        } else {
            game.purgeExplore(cardId);
        }
    }

    private static Arg.Value topCardName(Deck deck, String cardId) {
        return Arg.model(deck == Deck.RELIC ? ModelType.RELIC : ModelType.EXPLORE, cardId);
    }

    private static MessageEmbed topCardEmbed(Deck deck, String cardId) {
        return deck == Deck.RELIC
                ? Mapper.getRelic(cardId).getRepresentationEmbed(false, true)
                : Mapper.getExplore(cardId).getRepresentationEmbed(false, true);
    }

    private static Deck parseDeck(String name) {
        try {
            return Deck.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
