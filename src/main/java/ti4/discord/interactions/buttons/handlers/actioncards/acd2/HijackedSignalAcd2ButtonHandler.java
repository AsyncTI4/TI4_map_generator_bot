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
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.FoWHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

@UtilityClass
class HijackedSignalAcd2ButtonHandler {

    private static final String CARD = "_Hijacked Signal_";

    private record Token(Player owner, Tile tile) {}

    @ButtonHandler("resolveHijackedSignal")
    public static void resolveHijackedSignal(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Token token : swappableTokens(game)) {
            if (hasSwapPartner(game, token)) {
                buttons.add(tokenButton(player, "hijackedSignalFirst_", token, game));
            }
        }
        ButtonHelper.deleteMessage(event);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("ac.effect.noPair")
                                            .with("player", player.getRepresentationUnfogged())
                                            .with("card", CARD),
                                    Lang.of(game),
                                    game));
            return;
        }
        buttons.add(Buttons.cancelDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.firstToken")
                                        .with("player", player.getRepresentationUnfogged())
                                        .with("card", CARD),
                                Lang.of(game),
                                game),
                buttons);
    }

    @ButtonHandler("hijackedSignalFirst_")
    public static void chooseFirst(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Token first = parseToken(game, buttonID.replace("hijackedSignalFirst_", ""));
        ButtonHelper.deleteMessage(event);
        if (first == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), Msg.of("ac.effect.failed").with("card", CARD), game);
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (Token second : swappableTokens(game)) {
            if (canSwap(first, second)) {
                buttons.add(tokenButton(player, "hijackedSignalSecond_" + encode(first) + "_", second, game));
            }
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("ac.effect.noSwap")
                                            .with("player", player.getRepresentationUnfogged())
                                            .with("card", CARD),
                                    Lang.of(game),
                                    game));
            return;
        }
        buttons.add(Buttons.cancelDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.secondToken")
                                        .with("player", player.getRepresentationUnfogged())
                                        .with("system", first.tile().getRepresentationForButtons(game, player))
                                        .with("card", CARD),
                                Lang.of(game),
                                game),
                buttons);
    }

    @ButtonHandler("hijackedSignalSecond_")
    public static void chooseSecond(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.replace("hijackedSignalSecond_", "").split("_", 3);
        ButtonHelper.deleteMessage(event);
        Token first = parts.length < 3 ? null : parseToken(game, parts[0] + "_" + parts[1]);
        Token second = parts.length < 3 ? null : parseToken(game, parts[2]);
        if (first == null || second == null || !canSwap(first, second)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), Msg.of("ac.effect.failed").with("card", CARD), game);
            return;
        }
        swap(game, first, second);
        announceSwap(player, game, first, second);
    }

    private static void swap(Game game, Token first, Token second) {
        moveToken(game, first.owner(), first.tile(), second.tile());
        moveToken(game, second.owner(), second.tile(), first.tile());
    }

    private static void moveToken(Game game, Player owner, Tile from, Tile to) {
        String ccID = Mapper.getCCID(owner.getColor());
        from.removeCC(ccID);
        to.addCC(ccID);
        if (game.isFowMode()) {
            FoWHelper.pingSystem(
                    game,
                    from.getPosition(),
                    Texts.getBean().render(Msg.of("ac.effect.removedToken"), Lang.of(game), game));
            FoWHelper.pingSystem(
                    game,
                    to.getPosition(),
                    Texts.getBean().render(Msg.of("ac.effect.placedToken"), Lang.of(game), game));
        }
    }

    private static void announceSwap(Player player, Game game, Token first, Token second) {
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.swapped")
                                        .with("player", player.getRepresentationNoPing())
                                        .with("first", first.owner().getRepresentationNoPing())
                                        .with("origin", first.tile().getRepresentationForButtons(game, player))
                                        .with("second", second.owner().getRepresentationNoPing())
                                        .with("destination", second.tile().getRepresentationForButtons(game, player))
                                        .with("card", CARD),
                                Lang.of(game),
                                game));
        if (!game.isFowMode()) {
            return;
        }
        notifyAffected(game, player, first, second);
        notifyAffected(game, player, second, first);
    }

    private static void notifyAffected(Game game, Player actor, Token affected, Token other) {
        if (affected.owner() == actor) {
            return;
        }
        MessageHelper.sendMessageToChannel(
                affected.owner().getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.affected")
                                        .with("player", affected.owner().getRepresentationUnfogged())
                                        .with(
                                                "origin",
                                                affected.tile().getRepresentationForButtons(game, affected.owner()))
                                        .with(
                                                "destination",
                                                other.tile().getRepresentationForButtons(game, affected.owner()))
                                        .with("card", CARD),
                                Lang.of(game),
                                game));
    }

    private static List<Token> swappableTokens(Game game) {
        List<Token> tokens = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (tile == null || tile.isHomeSystem(game)) {
                continue;
            }
            for (Player owner : game.getRealPlayers()) {
                if (CommandCounterHelper.hasCC(owner, tile)) {
                    tokens.add(new Token(owner, tile));
                }
            }
        }
        return tokens;
    }

    private static boolean hasSwapPartner(Game game, Token token) {
        return swappableTokens(game).stream().anyMatch(other -> canSwap(token, other));
    }

    private static boolean canSwap(Token first, Token second) {
        return first.owner() != second.owner()
                && first.tile() != second.tile()
                && !CommandCounterHelper.hasCC(first.owner(), second.tile())
                && !CommandCounterHelper.hasCC(second.owner(), first.tile());
    }

    private static Button tokenButton(Player viewer, String idPrefix, Token token, Game game) {
        return Buttons.gray(
                viewer.factionButtonChecker() + idPrefix + encode(token),
                token.tile().getRepresentationForButtons(game, viewer),
                token.owner().fogSafeEmoji());
    }

    private static String encode(Token token) {
        return token.owner().getColor() + "_" + token.tile().getPosition();
    }

    private static Token parseToken(Game game, String encoded) {
        String[] parts = encoded.split("_", 2);
        if (parts.length < 2) {
            return null;
        }
        Player owner = game.getPlayerFromColorOrFaction(parts[0]);
        Tile tile = game.getTileByPosition(parts[1]);
        if (owner == null || tile == null || !CommandCounterHelper.hasCC(owner, tile)) {
            return null;
        }
        return new Token(owner, tile);
    }
}
