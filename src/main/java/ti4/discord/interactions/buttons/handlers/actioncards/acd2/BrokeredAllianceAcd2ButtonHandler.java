package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.UnusedCommanderHelper;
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
        List<Button> paymentButtons = new ArrayList<>(Helper.getPlanetExhaustButtons(player, game, "inf"));
        paymentButtons.add(Buttons.DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", spend 3 influence for _Brokered Alliance_.",
                paymentButtons);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", once you have paid, reveal the alliance ability.",
                List.of(Buttons.green(
                        player.factionButtonChecker() + "brokeredAllianceReveal", "Reveal Alliance Ability")));
    }

    @ButtonHandler("brokeredAllianceReveal")
    public static void revealBrokeredAlliance(Player player, Game game, ButtonInteractionEvent event) {
        String commander = UnusedCommanderHelper.getUnusedCommander(game, purgedAllies(game));
        ButtonHelper.deleteMessage(event);
        if (commander.isBlank()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    "There are no unused alliance abilities to reveal for _Brokered Alliance_.");
            return;
        }
        game.setStoredValue(REVEALED_KEY_PREFIX + player.getFaction(), commander);
        game.setStoredValue(REFUSED_KEY_PREFIX + player.getFaction(), "");

        List<Button> buttons = new ArrayList<>();
        for (Player other : game.getRealPlayers()) {
            if (other == player) continue;
            String suffix = "_" + player.getFaction();
            buttons.add(Buttons.green(
                    other.factionButtonChecker() + "brokeredAllianceAllow" + suffix,
                    "Allow (" + other.getFlexibleDisplayName() + ")"));
            buttons.add(Buttons.red(
                    other.factionButtonChecker() + "brokeredAllianceRefuse" + suffix,
                    "Refuse (" + other.getFlexibleDisplayName() + ")"));
        }
        MessageHelper.sendMessageToChannelWithEmbed(
                game.getActionsChannel(),
                player.getRepresentationNoPing() + " revealed this alliance ability with _Brokered Alliance_.",
                Mapper.getLeader(commander).getRepresentationEmbed());
        if (buttons.isEmpty()) {
            purgeAndGainTokens(player, game, commander);
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                game.getActionsChannel(),
                "Any other player may allow " + player.getRepresentationNoPing()
                        + " to gain this alliance ability. If no player does, it is purged and "
                        + player.getRepresentationNoPing() + " gains 2 command tokens.",
                buttons);
    }

    @ButtonHandler("brokeredAllianceAllow_")
    public static void allowBrokeredAlliance(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player acting = game.getPlayerFromColorOrFaction(buttonID.substring("brokeredAllianceAllow_".length()));
        if (acting == null || acting == player) return;
        String commander = game.getStoredValue(REVEALED_KEY_PREFIX + acting.getFaction());
        if (commander.isBlank()) return;
        clearState(game, acting);
        ButtonHelper.deleteMessage(event);

        acting.addLeader(commander);
        game.addFakeCommander(commander);
        acting.getLeader(commander).ifPresent(leader -> leader.setLocked(false));
        MessageHelper.sendMessageToChannel(
                game.getActionsChannel(),
                player.getRepresentationNoPing() + " allowed it: " + acting.getRepresentationNoPing()
                        + " gained the alliance ability of "
                        + Mapper.getLeader(commander).getName()
                        + " through _Brokered Alliance_.");
    }

    @ButtonHandler("brokeredAllianceRefuse_")
    public static void refuseBrokeredAlliance(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player acting = game.getPlayerFromColorOrFaction(buttonID.substring("brokeredAllianceRefuse_".length()));
        if (acting == null || acting == player) return;
        String commander = game.getStoredValue(REVEALED_KEY_PREFIX + acting.getFaction());
        if (commander.isBlank()) return;

        Set<String> refused = new LinkedHashSet<>(split(game.getStoredValue(REFUSED_KEY_PREFIX + acting.getFaction())));
        refused.add(player.getFaction());
        game.setStoredValue(REFUSED_KEY_PREFIX + acting.getFaction(), String.join(",", refused));
        MessageHelper.sendMessageToChannel(
                game.getActionsChannel(),
                player.getRepresentationNoPing() + " refused the alliance ability from _Brokered Alliance_.");

        boolean everyoneRefused = game.getRealPlayers().stream()
                .filter(other -> other != acting)
                .allMatch(other -> refused.contains(other.getFaction()));
        if (everyoneRefused) {
            ButtonHelper.deleteMessage(event);
            clearState(game, acting);
            purgeAndGainTokens(acting, game, commander);
        }
    }

    private static void purgeAndGainTokens(Player player, Game game, String commander) {
        Set<String> purged = purgedAllies(game);
        purged.add(commander);
        game.setStoredValue(PURGED_ALLIES_KEY, String.join(",", purged));
        MessageHelper.sendMessageToChannel(
                game.getActionsChannel(),
                "No player allowed it, so " + Mapper.getLeader(commander).getName() + " is purged.");
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", gain 2 command tokens from _Brokered Alliance_. Your current"
                        + " command tokens are " + player.getCCRepresentation() + ".",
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
