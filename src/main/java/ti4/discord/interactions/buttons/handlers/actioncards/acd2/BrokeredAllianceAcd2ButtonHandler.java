package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.UnusedCommanderHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

@UtilityClass
class BrokeredAllianceAcd2ButtonHandler {

    /** Shared with Alliance Rider so a purged alliance stays out of both cards' draws. */
    static final String PURGED_ALLIES_KEY = "allianceRiderPurgedAllies";

    private static final String REVEALED_KEY_PREFIX = "brokeredAllianceRevealed_";
    private static final String REFUSED_KEY_PREFIX = "brokeredAllianceRefused_";

    @ButtonHandler("resolveBrokeredAlliance")
    public static void resolveBrokeredAlliance(Player player, Game game, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        List<Button> paymentButtons = ButtonHelper.getExhaustButtonsWithTG(game, player, "inf");
        paymentButtons.add(Buttons.doneExhaustingPlanetsSpitItOut(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.effect.spend")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                paymentButtons);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.effect.reveal")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                List.of(Buttons.green(
                        player.factionButtonChecker() + "brokeredAllianceReveal",
                        Msg.of("ac.effect.reveal.button"),
                        Lang.of(game))));
    }

    @ButtonHandler("brokeredAllianceReveal")
    public static void revealBrokeredAlliance(Player player, Game game, ButtonInteractionEvent event) {
        String commander = UnusedCommanderHelper.getUnusedCommander(game, purgedAllies(game));
        ButtonHelper.deleteMessage(event);
        if (commander.isBlank()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.noAlliance").with("card", Arg.model(ModelType.ACTION_CARD, "brokered_alliance")),
                    game);
            return;
        }
        game.setStoredValue(REVEALED_KEY_PREFIX + player.getFaction(), commander);
        game.setStoredValue(REFUSED_KEY_PREFIX + player.getFaction(), "");

        MessageHelper.sendMessageToChannelWithEmbed(
                game.getActionsChannel(),
                Msg.of("ac.effect.revealed")
                        .with("player", anonymousInFog(player))
                        .build(game),
                allianceEmbed(game, commander));
        List<Player> others =
                game.getRealPlayers().stream().filter(other -> other != player).toList();
        if (others.isEmpty()) {
            purgeAndGainTokens(player, game, commander);
            return;
        }
        if (game.isFowMode()) {
            others.forEach(other -> askPrivately(game, player, other, commander));
        } else {
            askPublicly(game, player, others);
        }
    }

    private static void askPublicly(Game game, Player acting, List<Player> others) {
        List<Button> buttons = others.stream()
                .flatMap(other -> decisionButtons(game, acting, other, other.getFlexibleDisplayName()).stream())
                .toList();
        MessageHelper.sendMessageToChannelWithButtons(
                game.getActionsChannel(), permissionRequest(acting).build(game), buttons);
    }

    private static void askPrivately(Game game, Player acting, Player other, String commander) {
        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                other.getCorrectChannel(),
                permissionRequest(acting).build(game),
                List.of(allianceEmbed(game, commander)),
                decisionButtons(game, acting, other, other.getFactionNameOrColor()));
    }

    private static List<Button> decisionButtons(Game game, Player acting, Player other, String name) {
        String suffix = "_" + acting.getFaction();
        return List.of(
                Buttons.green(
                        other.factionButtonChecker() + "brokeredAllianceAllow" + suffix,
                        Msg.of("ac.effect.allow.button").with("name", name),
                        Lang.of(game)),
                Buttons.red(
                        other.factionButtonChecker() + "brokeredAllianceRefuse" + suffix,
                        Msg.of("ac.effect.refuse.button").with("name", name),
                        Lang.of(game)));
    }

    private static Msg permissionRequest(Player acting) {
        return Msg.of("ac.effect.permission").withPlayer(acting, PlayerForm.ACTOR_OR_ANON);
    }

    private static Arg.Value anonymousInFog(Player player) {
        return Arg.playerOrFog(player, Arg.FOG_SOMEONE_CAPITAL);
    }

    private static MessageEmbed allianceEmbed(Game game, String commander) {
        return Mapper.getLeader(commander).getRepresentationEmbed(false, true, false, false, false, Lang.of(game));
    }

    @ButtonHandler("brokeredAllianceAllow_")
    public static void allowBrokeredAlliance(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player acting = game.getPlayerFromColorOrFaction(buttonID.substring("brokeredAllianceAllow_".length()));
        if (acting == null || acting == player) return;
        String commander = game.getStoredValue(REVEALED_KEY_PREFIX + acting.getFaction());
        if (commander.isBlank()) {
            deletePrivateRequest(game, event);
            return;
        }
        clearState(game, acting);
        ButtonHelper.deleteMessage(event);

        acting.addLeader(commander);
        game.addFakeCommander(commander);
        acting.getLeader(commander).ifPresent(leader -> leader.setLocked(false));
        Msg allowed = Msg.of("ac.effect.allowed")
                .with("player", anonymousInFog(player))
                .with("leader", Mapper.getLeader(commander).localizedName(Lang.of(game)));
        MessageHelper.sendMessageToChannel(
                game.getActionsChannel(),
                allowed.with("acting", Arg.player(acting, PlayerForm.ACTOR_OR_ANON))
                        .build(game));
        if (game.isFowMode()) {
            MessageHelper.sendMessageToCorrectChannel(
                    acting, allowed.with("acting", Arg.player(acting, PlayerForm.UNFOGGED)));
        }
    }

    @ButtonHandler("brokeredAllianceRefuse_")
    public static void refuseBrokeredAlliance(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player acting = game.getPlayerFromColorOrFaction(buttonID.substring("brokeredAllianceRefuse_".length()));
        if (acting == null || acting == player) return;
        String commander = game.getStoredValue(REVEALED_KEY_PREFIX + acting.getFaction());
        if (commander.isBlank()) {
            deletePrivateRequest(game, event);
            return;
        }

        Set<String> refused = new LinkedHashSet<>(split(game.getStoredValue(REFUSED_KEY_PREFIX + acting.getFaction())));
        refused.add(player.getFaction());
        game.setStoredValue(REFUSED_KEY_PREFIX + acting.getFaction(), String.join(",", refused));
        MessageHelper.sendMessageToChannel(
                game.getActionsChannel(),
                Msg.of("ac.effect.refused")
                        .with("player", anonymousInFog(player))
                        .build(game));
        deletePrivateRequest(game, event);

        boolean everyoneRefused = game.getRealPlayers().stream()
                .filter(other -> other != acting)
                .allMatch(other -> refused.contains(other.getFaction()));
        if (everyoneRefused) {
            if (!game.isFowMode()) ButtonHelper.deleteMessage(event);
            clearState(game, acting);
            purgeAndGainTokens(acting, game, commander);
        }
    }

    private static void deletePrivateRequest(Game game, ButtonInteractionEvent event) {
        if (game.isFowMode()) ButtonHelper.deleteMessage(event);
    }

    private static void purgeAndGainTokens(Player player, Game game, String commander) {
        Set<String> purged = purgedAllies(game);
        purged.add(commander);
        game.setStoredValue(PURGED_ALLIES_KEY, String.join(",", purged));
        MessageHelper.sendMessageToChannel(
                game.getActionsChannel(),
                Msg.of("ac.effect.purged")
                        .with("leader", Mapper.getLeader(commander).localizedName(Lang.of(game)))
                        .build(game));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.effect.tokens")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("tokens", player.getCCRepresentation())
                        .build(game),
                ButtonHelper.getGainCCButtons(player));
    }

    private static void clearState(Game game, Player acting) {
        game.setStoredValue(REVEALED_KEY_PREFIX + acting.getFaction(), "");
        game.setStoredValue(REFUSED_KEY_PREFIX + acting.getFaction(), "");
    }

    static Set<String> purgedAllies(Game game) {
        return new LinkedHashSet<>(split(game.getStoredValue(PURGED_ALLIES_KEY)));
    }

    private static List<String> split(String stored) {
        if (stored == null || stored.isBlank()) return new ArrayList<>();
        return new ArrayList<>(Arrays.asList(stored.split(",")));
    }
}
