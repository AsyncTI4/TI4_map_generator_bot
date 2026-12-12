package ti4.service.objectives;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.RandomHelper;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.SecretObjectiveModel;
import ti4.service.emoji.CardEmojis;
import ti4.service.info.SecretObjectiveInfoService;

@UtilityClass
public class SecretsOnlyService {

    public static final int VICTORY_POINTS = 10;
    public static final int HAND_LIMIT = 4;
    public static final int STARTING_OFFER_SIZE = 4;
    public static final int STARTING_KEEP_COUNT = 2;
    public static final int STATUS_PHASE_OFFER_SIZE = 2;
    public static final int STATUS_PHASE_KEEP_COUNT = 1;
    public static final String STARTING_OFFER_TAG = "setup";
    public static final String KEEP_BUTTON_PREFIX = "secretsOnlyKeep_";
    static final String ACTION_CARD_DECK = "action_cards_secrets_only";
    static final String EXPLORE_DECK = "explores_secrets_only";
    static final String SECRET_OBJECTIVE_DECK = "secret_objectives_secrets_only";
    static final String STEAL_THEIR_THUNDER = "stealthunderso";
    static final String UNCHARTED_PATH = "unchartedpathso";
    private static final String REPEAT_SCORES_KEY = "secretsOnlyRepeatScores";
    private static final int UNCHARTED_PATH_ROUND = 3;
    private static final String OFFER_KEY_PREFIX = "secretsOnlyOffer";
    private static final String PICKS_KEY_PREFIX = "secretsOnlyPicks";

    public static void setActive(GenericInteractionCreateEvent event, Game game, boolean active) {
        apply(game, active);
        SupportedLanguage lang = Lang.of(game);
        if (!active) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    sentences(
                            game,
                            lang,
                            Msg.of("status.secretsOnly.disabled"),
                            Msg.of("status.secretsOnly.disabled.decks"),
                            Msg.of("status.secretsOnly.disabled.unchanged")));
            return;
        }
        MessageHelper.sendMessageToEventChannel(event, rulesSummary(game, lang));
    }

    private static String rulesSummary(Game game, SupportedLanguage lang) {
        return String.join(
                        "\n",
                        text(game, lang, Msg.of("status.secretsOnly.rules.header")),
                        bullet(
                                game,
                                lang,
                                Msg.of("status.secretsOnly.rules.noPublics"),
                                Msg.of("status.secretsOnly.rules.playTo").with("vp", Arg.count(VICTORY_POINTS))),
                        bullet(
                                game,
                                lang,
                                Msg.of("status.secretsOnly.rules.holdLimit").with("limit", Arg.count(HAND_LIMIT)),
                                Msg.of("status.secretsOnly.rules.scoredDontCount")),
                        bullet(
                                game,
                                lang,
                                Msg.of("status.secretsOnly.rules.startingKeep")
                                        .with("keep", Arg.count(STARTING_KEEP_COUNT))
                                        .with("offered", Arg.count(STARTING_OFFER_SIZE)),
                                Msg.of("status.secretsOnly.rules.statusKeep")
                                        .with("keep", Arg.count(STATUS_PHASE_KEEP_COUNT))
                                        .with("offered", Arg.count(STATUS_PHASE_OFFER_SIZE))),
                        bullet(game, lang, Msg.of("status.secretsOnly.rules.shuffledBack")),
                        bullet(game, lang, Msg.of("status.secretsOnly.rules.noTwice")),
                        bullet(game, lang, Msg.of("status.secretsOnly.rules.cardsAdded")))
                + "\n";
    }

    private static String bullet(Game game, SupportedLanguage lang, Msg... sentences) {
        return "> - " + sentences(game, lang, sentences);
    }

    private static String sentences(Game game, SupportedLanguage lang, Msg... sentences) {
        List<String> rendered = new ArrayList<>();
        for (Msg sentence : sentences) {
            rendered.add(text(game, lang, sentence));
        }
        return String.join(" ", rendered);
    }

    private static String text(Game game, SupportedLanguage lang, Msg msg) {
        return Texts.getBean().render(msg, lang, game);
    }

    public static void apply(Game game, boolean active) {
        game.setSecretsOnlyMode(active);
        if (!active) {
            removeModeCards(game);
            return;
        }
        game.setHomebrew(true);
        game.setVp(VICTORY_POINTS);
        game.setMaxSOCountPerPlayer(HAND_LIMIT);
        addModeCards(game);
    }

    public static void addModeCards(Game game) {
        for (String acID : Mapper.getDeck(ACTION_CARD_DECK).getNewDeck()) {
            if (!isActionCardInGame(game, acID)) {
                game.getActionCards().add(acID);
            }
        }
        game.shuffleActionCards();
        for (String exploreID : Mapper.getDeck(EXPLORE_DECK).getNewDeck()) {
            if (!game.getAllExplores().contains(exploreID)
                    && !game.getAllExploreDiscard().contains(exploreID)) {
                game.getAllExplores().add(exploreID);
            }
        }
        game.shuffleExplores();
        SecretObjectiveDeckService.shuffleIntoDeck(
                game, Mapper.getDeck(SECRET_OBJECTIVE_DECK).getNewDeck());
    }

    static void removeModeCards(Game game) {
        SecretObjectiveDeckService.removeFromDeck(
                game, Mapper.getDeck(SECRET_OBJECTIVE_DECK).getNewDeck());
        List<String> modeActionCards = Mapper.getDeck(ACTION_CARD_DECK).getNewDeck();
        game.getActionCards().removeAll(modeActionCards);
        List<String> modeExplores = Mapper.getDeck(EXPLORE_DECK).getNewDeck();
        game.getAllExplores().removeAll(modeExplores);
        game.getAllExploreDiscard().removeAll(modeExplores);
    }

    private static boolean isActionCardInGame(Game game, String acID) {
        return game.getActionCards().contains(acID)
                || game.getDiscardActionCards().containsKey(acID)
                || game.getPlayers().values().stream()
                        .anyMatch(player -> player.getActionCards().containsKey(acID));
    }

    public static void offerStartingSecretObjectives(Game game) {
        offerToAll(game, STARTING_OFFER_SIZE, STARTING_KEEP_COUNT, STARTING_OFFER_TAG);
    }

    public static void offerStatusPhaseSecretObjectives(Game game) {
        offerToAll(game, STATUS_PHASE_OFFER_SIZE, STATUS_PHASE_KEEP_COUNT, "round" + game.getRound());
    }

    private static void offerToAll(Game game, int count, int picks, String tag) {
        for (Player player : game.getRealPlayers()) {
            offer(game, player, count, picks, tag);
        }
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(),
                sentences(
                        game,
                        Lang.of(game),
                        Msg.of("status.secretsOnly.offeredAll")
                                .with("count", Arg.count(count))
                                .with("emoji", Arg.raw(String.valueOf(CardEmojis.SecretObjective)))
                                .with("picks", Arg.count(picks)),
                        Msg.of("status.secretsOnly.checkThreads")));
    }

    private static void offer(Game game, Player player, int count, int picks, String tag) {
        int offerSize = count + (player.hasAbility("plausible_deniability") ? 1 : 0);
        List<String> offered = drawOffer(game, player, offerSize, picks, tag);
        if (offered.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    text(
                            game,
                            Lang.of(player),
                            Msg.of("status.secretsOnly.noneLeft")
                                    .with("player", Arg.raw(player.getRepresentationUnfogged()))));
            return;
        }
        sendOffer(game, player, tag, offered, picksLeft(player, tag));
    }

    static List<String> drawOffer(Game game, Player player, int count, int picks, String tag) {
        List<String> pending = pendingOffer(player, tag);
        if (!pending.isEmpty()) {
            return pending;
        }
        List<String> offered = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String soID = game.nextSecretObjectiveScorableBy(player);
            if (soID == null) {
                break;
            }
            game.removeSOFromGame(soID);
            offered.add(soID);
        }
        if (!offered.isEmpty()) {
            player.addToStoredList(offerKey(tag), offered.toArray(String[]::new));
            player.setStoredValue(picksKey(tag), String.valueOf(Math.min(picks, offered.size())));
        }
        return offered;
    }

    private static void sendOffer(Game game, Player player, String tag, List<String> offered, int picks) {
        SupportedLanguage lang = Lang.of(player);
        StringBuilder message = new StringBuilder(sentences(
                        game,
                        lang,
                        Msg.of("status.secretsOnly.offer.keep")
                                .with("player", Arg.raw(player.getRepresentationUnfogged()))
                                .with("picks", Arg.count(picks)),
                        Msg.of("status.secretsOnly.offer.shuffled")))
                .append('\n');
        List<Button> buttons = new ArrayList<>();
        for (String soID : offered) {
            message.append(SecretObjectiveInfoService.getSecretObjectiveRepresentation(soID));
            SecretObjectiveModel model = Mapper.getSecretObjective(soID);
            String name = model == null ? soID : model.getName();
            buttons.add(Buttons.green(
                    KEEP_BUTTON_PREFIX + tag + "_" + soID,
                    Msg.of("status.secretsOnly.keep.button").with("name", Arg.raw(name)),
                    lang,
                    CardEmojis.SecretObjective));
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), message.toString(), buttons);
    }

    public static boolean keep(Game game, Player player, String tag, String soID) {
        List<String> offered = pendingOffer(player, tag);
        if (!offered.remove(soID)) {
            return false;
        }
        player.setSecret(soID);
        int picksLeft = picksLeft(player, tag) - 1;
        player.removeStoredValue(offerKey(tag));
        if (picksLeft > 0 && !offered.isEmpty()) {
            player.addToStoredList(offerKey(tag), offered.toArray(String[]::new));
            player.setStoredValue(picksKey(tag), String.valueOf(picksLeft));
            return true;
        }
        player.removeStoredValue(picksKey(tag));
        offered.forEach(game::addSOToGame);
        Collections.shuffle(game.getSecretObjectives(), RandomHelper.current());
        return true;
    }

    public static int picksLeft(Player player, String tag) {
        if (pendingOffer(player, tag).isEmpty()) {
            return 0;
        }
        String picks = player.getStoredValue(picksKey(tag));
        return picks.isEmpty() ? 1 : Integer.parseInt(picks);
    }

    public static boolean hasPendingOffer(Player player) {
        return player.getStoredValueMap().keySet().stream().anyMatch(key -> key.startsWith(OFFER_KEY_PREFIX));
    }

    public static boolean anyPlayerHasPendingOffer(Game game) {
        return game.getRealPlayers().stream().anyMatch(SecretsOnlyService::hasPendingOffer);
    }

    static List<String> pendingOffer(Player player, String tag) {
        return player.getStoredList(offerKey(tag));
    }

    public static boolean isInPendingOffer(Player player, String soID) {
        return player.getStoredValueMap().keySet().stream()
                .filter(key -> key.startsWith(OFFER_KEY_PREFIX))
                .anyMatch(key -> player.getStoredList(key).contains(soID));
    }

    public static void recordScore(Game game, Player player, String soID) {
        boolean scoredByAnother = game.getRealPlayers().stream()
                .anyMatch(other -> other != player && other.getSecretsScored().containsKey(soID));
        if (scoredByAnother && !player.getStoredList(REPEAT_SCORES_KEY).contains(soID)) {
            player.addToStoredList(REPEAT_SCORES_KEY, soID);
        }
    }

    private static int repeatScores(Player player) {
        return (int) player.getStoredList(REPEAT_SCORES_KEY).stream()
                .filter(player.getSecretsScored()::containsKey)
                .count();
    }

    public static int threshold(String soID) {
        return switch (soID) {
            case STEAL_THEIR_THUNDER -> 1;
            case UNCHARTED_PATH -> 3;
            default -> 0;
        };
    }

    public static int progress(String soID, Game game, Player player) {
        return switch (soID) {
            case STEAL_THEIR_THUNDER -> Math.min(1, repeatScores(player));
            case UNCHARTED_PATH -> {
                int unique = uniqueScores(game, player);
                yield game.getRound() >= UNCHARTED_PATH_ROUND ? unique : Math.min(unique, threshold(soID) - 1);
            }
            default -> 0;
        };
    }

    private static int uniqueScores(Game game, Player player) {
        return (int) player.getSecretsScored().keySet().stream()
                .filter(soID -> game.getRealPlayers().stream()
                        .noneMatch(other ->
                                other != player && other.getSecretsScored().containsKey(soID)))
                .count();
    }

    public static boolean hasAlreadyScored(Player player, int soNumber) {
        SecretObjectiveModel model = player.getSecret(soNumber);
        return model != null && player.getSecretsScored().containsKey(model.getAlias());
    }

    public static String drawScorableSecretWithoutLimitCheck(Game game, Player player) {
        String soID = game.nextSecretObjectiveScorableBy(player);
        if (soID == null) {
            return null;
        }
        game.removeSOFromGame(soID);
        player.setSecret(soID);
        return soID;
    }

    private static String offerKey(String tag) {
        return OFFER_KEY_PREFIX + tag;
    }

    private static String picksKey(String tag) {
        return PICKS_KEY_PREFIX + tag;
    }
}
