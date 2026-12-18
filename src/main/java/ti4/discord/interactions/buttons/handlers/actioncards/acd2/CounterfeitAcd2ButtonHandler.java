package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.RelicHelper;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.RelicModel;

@UtilityClass
public class CounterfeitAcd2ButtonHandler {
    private static final String PENDING_DRAW = "counterfeitDraw_";
    private static final String RESUME = "resolveDrawnRelic_";
    private static final String TARGET = "counterfeitTarget_";
    private static final String PURGE = "counterfeitPurge_";
    private static final String KEEP = "counterfeitKeep_";

    public static boolean offerDrawWindow(
            GenericInteractionCreateEvent event, Game game, Player drawer, String relicId) {
        if (!game.isAcd2() || !Mapper.isValidRelic(relicId) || !counterfeitAvailable(game)) return false;

        PendingDraw draw = new PendingDraw(UUID.randomUUID().toString(), drawer, relicId, false);
        storeDraw(game, draw);
        if (game.isFowMode()) {
            FoWHelper.pingAllPlayersWithFullStats(game, event, drawer, Msg.of("explore.relic.counterfeit.fogWindow"));
        } else {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    withRelic(Msg.of("explore.relic.counterfeit.window"), relicId)
                            .with("ping", Arg.raw(game.getPing()))
                            .with("player", Arg.raw(drawer.getRepresentationNoPing())),
                    game);
        }
        Button resolve = Buttons.green(
                drawer.factionButtonChecker() + RESUME + draw.id(),
                Msg.of("explore.relic.counterfeit.resolve.button"),
                Lang.forCorrectChannel(drawer));
        MessageHelper.sendMessageToCorrectChannelWithButtons(
                drawer, withRelic(Msg.of("explore.relic.counterfeit.resume"), relicId), List.of(resolve));
        return true;
    }

    private static boolean counterfeitAvailable(Game game) {
        return game.getActionCards().stream().anyMatch(CounterfeitAcd2ButtonHandler::isCounterfeit)
                || game.getRealPlayers().stream()
                        .flatMap(player -> player.getPlayableActionCards().stream())
                        .anyMatch(CounterfeitAcd2ButtonHandler::isCounterfeit);
    }

    private static boolean isCounterfeit(String cardId) {
        return "counterfeit".equals(cardId.replace("extra1", "").replace("extra2", ""));
    }

    @ButtonHandler(RESUME)
    public static void resumeDraw(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        PendingDraw draw = getDraw(game, buttonID.substring(RESUME.length()));
        if (draw == null || draw.drawer() != player) return;
        if (draw.challenged()) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Msg.of("explore.relic.counterfeit.finishFirst"), game);
            return;
        }
        game.removeStoredValue(PENDING_DRAW + draw.id());
        ButtonHelper.deleteMessage(event);
        RelicHelper.finishDrawnRelicEffects(event, game, player, draw.relicId());
    }

    @ButtonHandler("resolveCounterfeit")
    public static void resolveCounterfeit(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>(game.getStoredValueMap().keySet().stream()
                .filter(key -> key.startsWith(PENDING_DRAW))
                .map(key -> getDraw(game, key.substring(PENDING_DRAW.length())))
                .filter(Objects::nonNull)
                .filter(draw -> canTargetDraw(game, player, draw))
                .map(draw -> targetButton(player, draw))
                .toList());
        ButtonHelper.deleteMessage(event);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToCorrectChannel(player, Msg.of("explore.relic.counterfeit.noDraw"));
            return;
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToCorrectChannelWithButtons(
                player, Msg.of("explore.relic.counterfeit.chooseDraw"), buttons);
    }

    private static Button targetButton(Player player, PendingDraw draw) {
        Player drawer = draw.drawer();
        boolean fog = player.getGame().isFowMode();
        String drawerName = fog
                ? drawer.getColorIfCanSeeStats(player)
                : drawer.getFactionModel().getShortName();
        String label = StringUtils.abbreviate(drawerName + " / " + relicName(draw.relicId()), 80);
        return Buttons.gray(
                player.factionButtonChecker() + TARGET + draw.id(), label, fog ? null : drawer.getFactionEmoji());
    }

    @ButtonHandler(TARGET)
    public static void resolveCounterfeitTarget(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        PendingDraw draw = getDraw(game, buttonID.substring(TARGET.length()));
        if (draw == null || !canTargetDraw(game, player, draw)) return;

        Player drawer = draw.drawer();
        storeDraw(game, new PendingDraw(draw.id(), drawer, draw.relicId(), true));
        ButtonHelper.deleteMessage(event);

        var lang = Lang.forCorrectChannel(drawer);
        List<Button> buttons = List.of(
                Buttons.green(
                        drawer.factionButtonChecker() + PURGE + draw.id(),
                        withRelic(Msg.of("explore.relic.counterfeit.purge.button"), draw.relicId()),
                        lang),
                Buttons.red(
                        drawer.factionButtonChecker() + KEEP + draw.id(),
                        Msg.of("explore.relic.counterfeit.keep.button"),
                        lang));
        MessageHelper.sendMessageToCorrectChannelWithButtons(
                drawer, withRelic(Msg.of("explore.relic.counterfeit.choice"), draw.relicId()), buttons);
    }

    @ButtonHandler(PURGE)
    public static void counterfeitPurge(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        PendingDraw draw = getDraw(game, buttonID.substring(PURGE.length()));
        if (draw == null || draw.drawer() != player || !draw.challenged()) return;

        game.removeStoredValue(PENDING_DRAW + draw.id());
        ButtonHelper.deleteMessage(event);
        player.removeRelic(draw.relicId());
        player.removeExhaustedRelic(draw.relicId());
        MessageHelper.sendMessageToCorrectChannelWithButtons(
                player,
                withRelic(Msg.of("explore.relic.counterfeit.purged"), draw.relicId())
                        .with("player", Arg.player(player)),
                List.of(Buttons.green(
                        player.factionButtonChecker() + "drawRelic",
                        Msg.of("explore.relic.counterfeit.replacement.button"),
                        Lang.forCorrectChannel(player))));
    }

    @ButtonHandler(KEEP)
    public static void counterfeitKeep(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        PendingDraw draw = getDraw(game, buttonID.substring(KEEP.length()));
        if (draw == null || draw.drawer() != player || !draw.challenged()) return;

        int before = player.getFleetCC();
        if (before <= 0) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Msg.of("explore.relic.counterfeit.noFleetToken"), game);
            return;
        }
        game.removeStoredValue(PENDING_DRAW + draw.id());
        ButtonHelper.deleteMessage(event);
        player.setFleetCC(before - 1);
        MessageHelper.sendMessageToCorrectChannel(
                player,
                Msg.of("explore.relic.counterfeit.kept")
                        .with("player", Arg.player(player))
                        .with("before", before)
                        .with("after", player.getFleetCC()));
        RelicHelper.finishDrawnRelicEffects(event, game, player, draw.relicId());
    }

    private static boolean canTargetDraw(Game game, Player viewer, PendingDraw draw) {
        return !draw.challenged() && (!game.isFowMode() || FoWHelper.canSeeStatsOfPlayer(game, draw.drawer(), viewer));
    }

    private static void storeDraw(Game game, PendingDraw draw) {
        game.setStoredValue(
                PENDING_DRAW + draw.id(), draw.drawer().getUserID() + "|" + draw.relicId() + "|" + draw.challenged());
    }

    private static PendingDraw getDraw(Game game, String id) {
        String[] parts = game.getStoredValue(PENDING_DRAW + id).split("\\|", 3);
        if (parts.length != 3) return null;
        Player drawer = game.getPlayer(parts[0]);
        return drawer == null || !drawer.hasRelic(parts[1])
                ? null
                : new PendingDraw(id, drawer, parts[1], Boolean.parseBoolean(parts[2]));
    }

    private static Msg withRelic(Msg message, String relicId) {
        return message.with("relic", Arg.raw(relicName(relicId)));
    }

    private static String relicName(String relicId) {
        RelicModel relic = Mapper.getRelic(relicId);
        return relic == null ? relicId : relic.getName();
    }

    private record PendingDraw(String id, Player drawer, String relicId, boolean challenged) {}
}
