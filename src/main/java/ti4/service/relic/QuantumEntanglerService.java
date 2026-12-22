package ti4.service.relic;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ComponentActionHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.RelicHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

@UtilityClass
public class QuantumEntanglerService {
    private static final String CHOOSE_TARGET = "quantumEntanglerTarget_";
    private static final String CHOOSE_FOR_TARGET = "quantumEntanglerGiveTarget_";
    private static final String CHOOSE_FOR_OWNER = "quantumEntanglerGiveOwner_";
    private static final String DRAWN_RELICS = "quantumEntanglerDrawn_";
    private static final String TARGET = "quantumEntanglerTarget_";
    private static final Pattern EXTRA_RELIC_SUFFIX_PATTERN = Pattern.compile("extra\\d+$");

    public static boolean offerQuantumEntanglerTargets(ButtonInteractionEvent event, Game game, Player player) {
        if (game.getAllRelics().size() < 3) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("explore.quantum.deck")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .build(game));
            return false;
        }

        List<Button> buttons = game.getRealPlayers().stream()
                .filter(target -> target != player)
                .map(target -> Buttons.green(
                        player.factionButtonChecker() + CHOOSE_TARGET + FoWHelper.factionOrColorForButtonId(target),
                        Msg.of("explore.quantum.target.button")
                                .with(
                                        "target",
                                        game.isFowMode()
                                                ? target.getFactionNameOrColor()
                                                : target.getFactionEmoji() + " " + target.getFactionNameOrColor())
                                .build(game)))
                .toList();
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("explore.quantum.none")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .build(game));
            return false;
        }

        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("explore.quantum.select")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .build(game),
                buttons);
        return true;
    }

    @ButtonHandler(CHOOSE_TARGET)
    public static void chooseQuantumEntanglerTarget(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Player target = game.getPlayerFromColorOrFaction(buttonID.substring(CHOOSE_TARGET.length()));
        if (target == null || target == player || game.getAllRelics().size() < 3) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<String> relics = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            relics.add(game.drawRelic());
        }
        game.setStoredValue(DRAWN_RELICS + player.getFaction(), String.join(",", relics));
        game.setStoredValue(TARGET + player.getFaction(), target.getFaction());

        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                event.getMessageChannel(),
                Msg.of("explore.quantum.drew")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("target", Arg.player(target, PlayerForm.REPRESENTATION_NO_PING))
                        .build(game),
                getRelicEmbeds(relics, Lang.of(game)),
                getRelicButtons(player, relics, CHOOSE_FOR_TARGET + FoWHelper.factionOrColorForButtonId(target) + "|"));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(CHOOSE_FOR_TARGET)
    public static void chooseRelicForQuantumEntanglerTarget(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] payload = buttonID.substring(CHOOSE_FOR_TARGET.length()).split("\\|", 2);
        Player target = payload.length == 2 ? game.getPlayerFromColorOrFaction(payload[0]) : null;
        int relicIndex = payload.length == 2 ? getRelicIndex(payload[1]) : -1;
        List<String> drawn = getDrawnRelics(game, player);
        if (target == null
                || player == target
                || !target.getFaction().equals(game.getStoredValue(TARGET + player.getFaction()))
                || relicIndex < 0
                || relicIndex >= drawn.size()) {
            clearPendingState(game, player, true);
            ButtonHelper.deleteMessage(event);
            return;
        }

        String relic = normalizeRelicID(drawn.get(relicIndex));
        target.addRelic(relic);
        RelicHelper.resolveRelicEffects(event, game, target, relic);
        drawn.remove(relicIndex);
        game.setStoredValue(DRAWN_RELICS + player.getFaction(), String.join(",", drawn));
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("explore.quantum.gave")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("relic", Mapper.getRelic(relic).localizedName(Lang.of(game)))
                        .with("target", Arg.player(target, PlayerForm.REPRESENTATION_NO_PING))
                        .build(game));
        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                target.getCorrectChannel(),
                Msg.of("explore.quantum.return")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("relic", Mapper.getRelic(relic).localizedName(Lang.of(target)))
                        .with(
                                "target",
                                game.isFowMode()
                                        ? target.getRepresentationUnfogged()
                                        : target.getRepresentationNoPing())
                        .with("fog", game.isFowMode() ? "yes" : "no")
                        .build(Lang.of(target)),
                getRelicEmbeds(drawn, Lang.of(target)),
                getRelicButtons(target, drawn, CHOOSE_FOR_OWNER + FoWHelper.factionOrColorForButtonId(player) + "|"));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(CHOOSE_FOR_OWNER)
    public static void chooseRelicForQuantumEntanglerOwner(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] payload = buttonID.substring(CHOOSE_FOR_OWNER.length()).split("\\|", 2);
        Player owner = payload.length == 2 ? game.getPlayerFromColorOrFaction(payload[0]) : null;
        int relicIndex = payload.length == 2 ? getRelicIndex(payload[1]) : -1;
        List<String> drawn = owner == null ? List.of() : getDrawnRelics(game, owner);
        if (owner == null
                || !player.getFaction().equals(game.getStoredValue(TARGET + owner.getFaction()))
                || relicIndex < 0
                || relicIndex >= drawn.size()) {
            if (owner != null) {
                clearPendingState(game, owner, true);
            }
            ButtonHelper.deleteMessage(event);
            return;
        }

        String relic = normalizeRelicID(drawn.get(relicIndex));
        owner.addRelic(relic);
        RelicHelper.resolveRelicEffects(event, game, owner, relic);
        drawn.remove(relicIndex);
        String purgedRelic = drawn.isEmpty() ? null : normalizeRelicID(drawn.getFirst());

        String message = Msg.of("explore.quantum.gained")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("owner", Arg.player(owner, PlayerForm.REPRESENTATION_NO_PING))
                .with("relic", Mapper.getRelic(relic).localizedName(Lang.of(game)))
                .with("purged", purgedRelic != null ? "yes" : "no")
                .with(
                        "removed",
                        purgedRelic == null ? "" : Mapper.getRelic(purgedRelic).localizedName(Lang.of(game)))
                .build(game);
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
        FoWHelper.notifyAffectedInFog(game, owner, message);
        clearPendingState(game, owner, false);
        ButtonHelper.deleteMessage(event);
        ComponentActionHelper.serveNextComponentActionButtons(event, game, owner);
    }

    private static List<Button> getRelicButtons(Player player, List<String> relics, String buttonPrefix) {
        List<Button> buttons = new ArrayList<>();
        for (int i = 0; i < relics.size(); i++) {
            var relic = Mapper.getRelic(normalizeRelicID(relics.get(i)));
            if (relic != null) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + buttonPrefix + i,
                        Msg.of("common.choose.button")
                                .with("card", relic.localizedName(Lang.of(player)))
                                .build(player)));
            }
        }
        return buttons;
    }

    private static List<MessageEmbed> getRelicEmbeds(List<String> relics, SupportedLanguage lang) {
        return relics.stream()
                .map(QuantumEntanglerService::normalizeRelicID)
                .map(Mapper::getRelic)
                .filter(java.util.Objects::nonNull)
                .map(relic -> relic.getRepresentationEmbed(false, true, lang))
                .toList();
    }

    private static String normalizeRelicID(String relicID) {
        return EXTRA_RELIC_SUFFIX_PATTERN.matcher(relicID).replaceFirst("");
    }

    private static int getRelicIndex(String indexText) {
        try {
            return Integer.parseInt(indexText);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static List<String> getDrawnRelics(Game game, Player player) {
        String drawn = game.getStoredValue(DRAWN_RELICS + player.getFaction());
        return drawn.isEmpty() ? new ArrayList<>() : new ArrayList<>(List.of(drawn.split(",")));
    }

    public static void clearPendingQuantumEntanglers(Game game) {
        for (Player player : game.getRealPlayers()) {
            if (!game.getStoredValue(DRAWN_RELICS + player.getFaction()).isEmpty()) {
                clearPendingState(game, player, true);
            }
        }
    }

    private static void clearPendingState(Game game, Player player, boolean returnUndistributedRelics) {
        if (returnUndistributedRelics) {
            game.getAllRelics().addAll(getDrawnRelics(game, player));
            game.shuffleRelics();
        }
        game.setStoredValue(DRAWN_RELICS + player.getFaction(), "");
        game.setStoredValue(TARGET + player.getFaction(), "");
    }
}
