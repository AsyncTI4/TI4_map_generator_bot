package ti4.discord.interactions.buttons.handlers.actioncards;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperActionCards;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TileModel;
import ti4.service.fow.BlindSelectionService;
import ti4.service.fow.GMService;
import ti4.service.fow.PlanetTargetService;
import ti4.service.fow.PlanetTargetService.PlanetTargetSpec;

@UtilityClass
public class ActionCardPingButtonHandler {

    private static final String PLANET = "planet";
    private static final String SYSTEM = "system";
    private static final String PLAYER = "player";

    private static final String ROUTE_PUBLIC = "public";
    private static final String ROUTE_NON_PUBLIC = "local";

    private static final String PING_KEY_PREFIX = "acPingCard";
    private static final String PINGED_PLANET_KEY_PREFIX = "acPingPlanet";
    private static final Pattern LEADING_DIGITS = Pattern.compile("^(\\d+)");

    private static final String PLANET_EMOJI = "🪐";
    private static final String SYSTEM_EMOJI = "🌌";
    private static final String PLAYER_EMOJI = "🎯";

    private static final int MAX_TITLE_LENGTH_IN_BUTTON_ID = 30;

    public static void sendPingPrompt(Player player, String actionCardMessageId, String actionCardTitle) {
        forgetPingedPlanet(player.getGame(), player);
        String base = player.factionButtonChecker() + Constants.AC_PING_PICK;
        String titleForButtonId = StringUtils.truncate(actionCardTitle, MAX_TITLE_LENGTH_IN_BUTTON_ID);
        String suffix = "_" + actionCardMessageId + "_" + titleForButtonId;
        SupportedLanguage lang = Lang.of(player);
        List<Button> buttons = new ArrayList<>(List.of(
                Buttons.gray(base + PLANET + suffix, Msg.of("ac.ping.planet.button"), lang, PLANET_EMOJI),
                Buttons.gray(base + SYSTEM + suffix, Msg.of("ac.ping.system.button"), lang, SYSTEM_EMOJI),
                Buttons.gray(base + PLAYER + suffix, Msg.of("ac.ping.player.button"), lang, PLAYER_EMOJI),
                Buttons.red("deleteButtons", Msg.of("ac.ping.noTarget.button"), lang)));
        Msg prompt = Msg.of("ac.ping.prompt")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .with("card", displayTitle(actionCardTitle, lang))
                .with("planetEmoji", PLANET_EMOJI)
                .with("systemEmoji", SYSTEM_EMOJI)
                .with("playerEmoji", PLAYER_EMOJI)
                .with("scope", planetScope(player.getGame(), titleForButtonId));
        sendPrivately(player, prompt.build(player), buttons);
    }

    private static String displayTitle(String cardTitle, SupportedLanguage lang) {
        String storedTitle = StringUtils.truncate(cardTitle, MAX_TITLE_LENGTH_IN_BUTTON_ID);
        return Mapper.getActionCards().values().stream()
                .filter(card -> StringUtils.truncate(card.getName(), MAX_TITLE_LENGTH_IN_BUTTON_ID)
                        .equals(storedTitle))
                .findFirst()
                .map(card -> card.localizedName(lang))
                .orElse(cardTitle);
    }

    private static String planetScope(Game game, String cardTitle) {
        return ButtonHelperActionCards.singlePlanetTargetSpec(game, cardTitle).isPresent() ? "card" : "any";
    }

    @ButtonHandler(Constants.AC_PING_PICK)
    public static void pickType(Game game, Player player, String buttonID) {
        String[] payload = buttonID.substring(Constants.AC_PING_PICK.length()).split("_", 3);
        if (payload.length < 3) {
            return;
        }
        String type = payload[0];
        String actionCardMessageId = payload[1];
        String token = flowToken(actionCardMessageId);
        switch (type) {
            case PLANET -> offerPlanetChoices(game, player, token, payload[2]);
            case SYSTEM -> offerSystemChoices(game, player, token);
            case PLAYER -> offerPlayerChoices(game, player, token);
            default -> {
                return;
            }
        }
        forgetAbandonedFlows(game, player);
        game.setStoredValue(pingKey(player, token), game.getRound() + "|" + payload[2]);
        markActionCardWithPingType(game, actionCardMessageId, type);
    }

    private static String flowToken(String actionCardMessageId) {
        return actionCardMessageId.length() <= 8
                ? actionCardMessageId
                : actionCardMessageId.substring(actionCardMessageId.length() - 8);
    }

    private static String pingKey(Player player, String token) {
        return PING_KEY_PREFIX + player.getFaction() + "_" + token;
    }

    private static void forgetAbandonedFlows(Game game, Player player) {
        String ownPrefix = PING_KEY_PREFIX + player.getFaction() + "_";
        List<String> stale = new ArrayList<>();
        for (var entry : game.getStoredValueMap().entrySet()) {
            if (entry.getKey().startsWith(ownPrefix) && isFromEarlierRound(game, entry.getValue())) {
                stale.add(entry.getKey());
            }
        }
        if (isFromEarlierRound(game, game.getStoredValue(pingedPlanetKey(player)))) {
            stale.add(pingedPlanetKey(player));
        }
        stale.forEach(game::removeStoredValue);
    }

    private static boolean isFromEarlierRound(Game game, String storedValue) {
        String round = StringUtils.substringBefore(storedValue, "|");
        return StringUtils.isNumeric(round) && Integer.parseInt(round) < game.getRound();
    }

    private static String pingedPlanetKey(Player player) {
        return PINGED_PLANET_KEY_PREFIX + player.getFaction();
    }

    private static void rememberPingedPlanet(Game game, Player player, String cardTitle, String planetId) {
        if (StringUtils.isBlank(cardTitle)) {
            return;
        }
        game.setStoredValue(pingedPlanetKey(player), game.getRound() + "|" + cardTitle + "|" + planetId);
    }

    public static Optional<String> consumePingedPlanet(Game game, Player player, String cardTitle) {
        if (!game.isFowMode()) {
            return Optional.empty();
        }
        String[] stored = game.getStoredValue(pingedPlanetKey(player)).split("\\|", 3);
        if (stored.length < 3
                || !String.valueOf(game.getRound()).equals(stored[0])
                || !stored[1].equals(StringUtils.truncate(cardTitle, MAX_TITLE_LENGTH_IN_BUTTON_ID))) {
            return Optional.empty();
        }
        forgetPingedPlanet(game, player);
        return Optional.of(stored[2]);
    }

    static void forgetPingedPlanet(Game game, Player player) {
        game.removeStoredValue(pingedPlanetKey(player));
    }

    private static String peekCardTitle(Game game, Player player, String token) {
        String stored = game.getStoredValue(pingKey(player, token));
        return stored.isEmpty() ? "" : StringUtils.substringAfter(stored, "|");
    }

    private static String tokenFrom(String payload) {
        Matcher leadingDigits = LEADING_DIGITS.matcher(payload);
        return leadingDigits.find() ? leadingDigits.group(1) : "";
    }

    private static void markActionCardWithPingType(Game game, String actionCardMessageId, String type) {
        MessageChannel channel = game.getMainGameChannel();
        if (channel == null || actionCardMessageId.isEmpty()) {
            return;
        }
        channel.addReactionById(actionCardMessageId, pingEmoji(type)).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static PlanetTargetSpec planetSpec(Game game, Player player, String token, String cardTitle) {
        String buttonPrefix = player.factionButtonChecker() + Constants.AC_PING_PLANET + "_" + token;
        return ButtonHelperActionCards.singlePlanetTargetSpec(game, cardTitle)
                .map(cardSpec -> cardSpec.withButtonPrefix(buttonPrefix))
                .orElseGet(() -> PlanetTargetSpec.of(buttonPrefix));
    }

    private static void offerPlanetChoices(Game game, Player player, String token, String cardTitle) {
        List<Button> buttons = PlanetTargetService.targetButtons(
                game, player, planetSpec(game, player, token, cardTitle), new ArrayList<>());
        sendPrivately(
                player,
                Msg.of("ac.ping.choosePlanet")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler(Constants.AC_PING_PLANET)
    public static void resolvePlanet(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String payload = buttonID.substring(Constants.AC_PING_PLANET.length() + 1);
        String token = tokenFrom(payload);
        PlanetTargetSpec spec = planetSpec(game, player, token, peekCardTitle(game, player, token));
        if (PlanetTargetService.handlePlanetPage(event, game, player, buttonID, spec)) {
            return;
        }
        String planetId = payload.substring(token.length() + 1);
        if (!planetExists(game, planetId) || !actorCouldKnowPlanet(game, player, planetId)) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        ButtonHelper.deleteMessage(event);
        offerRouteChoice(player, PLANET, planetId, token);
    }

    private static void offerSystemChoices(Game game, Player player, String token) {
        String buttonPrefix = player.factionButtonChecker() + Constants.AC_PING_SYSTEM + "_" + token;
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (!isSystem(tile)) continue;
            buttons.add(Buttons.gray(
                    buttonPrefix + "_" + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
        }
        BlindSelectionService.filterForBlindPositionSelection(game, player, buttons, buttonPrefix);
        sendPrivately(
                player,
                Msg.of("ac.ping.chooseSystem")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler(Constants.AC_PING_SYSTEM)
    public static void resolveSystem(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String payload = buttonID.substring(Constants.AC_PING_SYSTEM.length() + 1);
        String token = tokenFrom(payload);
        String position = payload.substring(token.length() + 1);
        ButtonHelper.deleteMessage(event);
        offerRouteChoice(player, SYSTEM, position, token);
    }

    private static void offerPlayerChoices(Game game, Player player, String token) {
        String buttonPrefix = player.factionButtonChecker() + Constants.AC_PING_PLAYER + "_" + token;
        List<Button> buttons = new ArrayList<>();
        for (Player candidate : game.getRealPlayers()) {
            if (candidate == player) continue;
            buttons.add(FoWHelper.fogSafeTargetButton(buttonPrefix + "_" + candidate.getFaction(), "gray", candidate));
        }
        if (buttons.isEmpty()) {
            sendPrivately(player, Msg.of("ac.ping.nobodyElse").withPlayer(player, PlayerForm.UNFOGGED));
            return;
        }
        sendPrivately(
                player,
                Msg.of("ac.ping.choosePlayer")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler(Constants.AC_PING_PLAYER)
    public static void resolvePlayer(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String payload = buttonID.substring(Constants.AC_PING_PLAYER.length() + 1);
        String token = tokenFrom(payload);
        String faction = payload.substring(token.length() + 1);
        Player target = game.getPlayerFromColorOrFaction(faction);
        if (target == null || target == player) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        ButtonHelper.deleteMessage(event);
        offerRouteChoice(player, PLAYER, faction, token);
    }

    private static void offerRouteChoice(Player player, String type, String targetKey, String token) {
        String base = player.factionButtonChecker() + Constants.AC_PING_ROUTE;
        String suffix = "_" + type + "_" + token + "_" + targetKey;
        SupportedLanguage lang = Lang.of(player);
        List<Button> buttons = new ArrayList<>(List.of(
                Buttons.blue(base + ROUTE_PUBLIC + suffix, Msg.of("ac.ping.public.button"), lang),
                Buttons.gray(base + ROUTE_NON_PUBLIC + suffix, Msg.of("ac.ping.nonPublic.button"), lang)));
        Msg question = Msg.of("ac.ping.routeQuestion")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .with("audience", PLAYER.equals(type) ? "player" : "viewers");
        sendPrivately(player, question.build(player), buttons);
    }

    @ButtonHandler(Constants.AC_PING_ROUTE)
    public static void resolveRoute(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring(Constants.AC_PING_ROUTE.length()).split("_", 4);
        if (parts.length < 4) {
            return;
        }
        boolean isPublic = ROUTE_PUBLIC.equals(parts[0]);
        String type = parts[1];
        String token = parts[2];
        String targetKey = parts[3];

        String cardTitle = peekCardTitle(game, player, token);
        boolean sent = switch (type) {
            case PLANET -> pingPlanetTarget(game, player, targetKey, isPublic, cardTitle);
            case SYSTEM -> pingSystemTarget(game, player, targetKey, isPublic, cardTitle);
            case PLAYER -> pingPlayerTarget(game, player, targetKey, isPublic, cardTitle);
            default -> false;
        };
        if (sent) {
            if (PLANET.equals(type)) {
                rememberPingedPlanet(game, player, cardTitle, targetKey);
            }
            ButtonHelper.deleteMessage(event);
        } else {
            PlanetTargetService.fizzle(event, player);
        }
    }

    public static boolean pingPlanetTarget(
            Game game, Player actor, String planetId, boolean isPublic, String cardTitle) {
        return routePlanet(game, actor, planetId, isPublic, targeting(actor, cardTitle));
    }

    public static boolean pingSystemTarget(
            Game game, Player actor, String position, boolean isPublic, String cardTitle) {
        return routeSystem(game, actor, position, isPublic, targeting(actor, cardTitle));
    }

    public static boolean pingPlayerTarget(
            Game game, Player actor, String faction, boolean isPublic, String cardTitle) {
        return routePlayer(game, actor, faction, isPublic, targeting(actor, cardTitle));
    }

    private static boolean routePlanet(Game game, Player actor, String planetId, boolean isPublic, Msg targeting) {
        Tile tile = game.getTileFromPlanet(planetId);
        if (tile == null || !planetExists(game, planetId) || !actorCouldKnowPlanet(game, actor, planetId)) {
            return false;
        }
        if (isPublic) {
            return postPublicly(game, planetPingFor(game, null, planetId, targeting));
        }
        for (Player recipient : playersSeeing(game, actor, tile)) {
            sendPrivately(recipient, noticeTo(recipient, planetPingFor(game, recipient, planetId, targeting)));
        }
        confirmRevealedPing(actor, PLANET_EMOJI + " " + planetLabelFor(game, actor, planetId));
        return true;
    }

    private static Msg planetPingFor(Game game, Player viewer, String planetId, Msg targeting) {
        return targeting.with("target", PLANET_EMOJI + " " + planetLabelFor(game, viewer, planetId));
    }

    private static Msg noticeTo(Player recipient, Msg announcement) {
        return Msg.of("ac.ping.notice")
                .withPlayer(recipient, PlayerForm.UNFOGGED)
                .with("announcement", announcement);
    }

    private static String planetLabelFor(Game game, Player viewer, String planetId) {
        return PlanetTargetService.fogSafeLabeller(game, viewer).apply(planetId);
    }

    private static boolean routeSystem(Game game, Player actor, String position, boolean isPublic, Msg targeting) {
        Tile tile = game.getTileByPosition(position);
        if (!isSystem(tile)) {
            if (!isPublic) {
                confirmRevealedPing(actor, SYSTEM_EMOJI + " " + position);
            }
            return true;
        }
        if (isPublic) {
            return postPublicly(game, systemPingFor(game, null, tile, targeting));
        }
        for (Player recipient : playersSeeing(game, actor, tile)) {
            sendPrivately(recipient, noticeTo(recipient, systemPingFor(game, recipient, tile, targeting)));
        }
        confirmRevealedPing(actor, SYSTEM_EMOJI + " " + tile.getRepresentationForButtons(game, actor));
        return true;
    }

    private static Msg systemPingFor(Game game, Player viewer, Tile tile, Msg targeting) {
        return targeting.with("target", SYSTEM_EMOJI + " " + tile.getRepresentationForButtons(game, viewer));
    }

    private static List<Player> playersSeeing(Game game, Player actor, Tile tile) {
        return game.getRealPlayers().stream()
                .filter(candidate -> candidate != actor)
                .filter(candidate ->
                        FoWHelper.getTilePositionsToShow(game, candidate).contains(tile.getPosition()))
                .toList();
    }

    private static void confirmRevealedPing(Player actor, String targetLabel) {
        sendPrivately(
                actor,
                Msg.of("ac.ping.placeNotified")
                        .withPlayer(actor, PlayerForm.UNFOGGED)
                        .with("target", targetLabel));
    }

    private static boolean routePlayer(Game game, Player actor, String faction, boolean isPublic, Msg targeting) {
        Player target = game.getPlayerFromColorOrFaction(faction);
        if (target == null || target == actor) {
            return false;
        }
        String targetLabel = target.fogSafeEmoji() + " " + target.getFactionNameOrColor();
        if (isPublic) {
            return postPublicly(game, targeting.with("target", PLAYER_EMOJI + " " + targetLabel));
        }
        return pingTargetPrivately(actor, target, targetLabel, targeting);
    }

    private static boolean postPublicly(Game game, Msg message) {
        MessageChannel mainChannel = game.getMainGameChannel();
        if (mainChannel == null) {
            return false;
        }
        MessageHelper.sendMessageToChannel(mainChannel, message.build(game));
        return true;
    }

    private static boolean pingTargetPrivately(Player actor, Player target, String targetLabel, Msg targeting) {
        Msg targetMessage =
                noticeTo(target, targeting.with("target", PLAYER_EMOJI).with("toReader", Arg.yesNo(true)));
        if (!sendPrivately(target, targetMessage)) {
            return false;
        }
        sendPrivately(
                actor,
                Msg.of("ac.ping.playerNotified")
                        .withPlayer(actor, PlayerForm.UNFOGGED)
                        .with("target", PLAYER_EMOJI + " " + targetLabel));
        return true;
    }

    private static boolean sendPrivately(Player player, Msg message) {
        TextChannel privateChannel = privateChannelOrReport(player);
        if (privateChannel == null) {
            return false;
        }
        MessageHelper.sendMessageToChannel(privateChannel, message.build(player));
        return true;
    }

    private static boolean sendPrivately(Player player, String message, List<Button> buttons) {
        TextChannel privateChannel = privateChannelOrReport(player);
        if (privateChannel == null) {
            return false;
        }
        MessageHelper.sendMessageToChannelWithButtons(privateChannel, message, buttons);
        return true;
    }

    private static TextChannel privateChannelOrReport(Player player) {
        TextChannel privateChannel = player.getPrivateChannel();
        if (privateChannel == null) {
            GMService.logActivity(
                    player.getGame(),
                    "⚠️ Action card target ping could not be delivered: "
                            + player.getRepresentationUnfogged()
                            + " has no private channel.",
                    true);
        }
        return privateChannel;
    }

    private static Msg targeting(Player actor, String cardTitle) {
        return Msg.of("ac.ping.targeting")
                .with("actor", Arg.playerOrFog(actor, Arg.FOG_SOMEONE_CAPITAL))
                .with("hasCard", Arg.yesNo(StringUtils.isNotBlank(cardTitle)))
                .with("card", displayTitle(cardTitle, Lang.of(actor)))
                .with("toReader", Arg.yesNo(false));
    }

    private static boolean planetExists(Game game, String planetId) {
        return ButtonHelper.getUnitHolderFromPlanetName(planetId, game) != null;
    }

    private static boolean actorCouldKnowPlanet(Game game, Player actor, String planetId) {
        return !game.isFowMode()
                || PlanetTargetService.knownPlanetIds(game, actor, null).contains(planetId);
    }

    private static boolean isSystem(Tile tile) {
        if (tile == null) return false;
        TileModel model = tile.getTileModel();
        return model != null && !model.isHyperlane();
    }

    private static Emoji pingEmoji(String type) {
        return switch (type) {
            case PLANET -> Emoji.fromUnicode(PLANET_EMOJI);
            case SYSTEM -> Emoji.fromUnicode(SYSTEM_EMOJI);
            default -> Emoji.fromUnicode(PLAYER_EMOJI);
        };
    }
}
