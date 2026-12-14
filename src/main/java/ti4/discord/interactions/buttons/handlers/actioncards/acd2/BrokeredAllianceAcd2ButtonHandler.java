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
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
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
        paymentButtons.add(Buttons.doneExhaustingPlanetsSpitItOut(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.spend").with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game),
                paymentButtons);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.reveal").with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game),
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
                    Msg.of("ac.effect.noAlliance").with("card", "_Brokered Alliance_"),
                    game);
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
                    Msg.of("ac.effect.allow.button").with("name", other.getFlexibleDisplayName()),
                    Lang.of(game)));
            buttons.add(Buttons.red(
                    other.factionButtonChecker() + "brokeredAllianceRefuse" + suffix,
                    Msg.of("ac.effect.refuse.button").with("name", other.getFlexibleDisplayName()),
                    Lang.of(game)));
        }
        MessageHelper.sendMessageToChannelWithEmbed(
                game.getActionsChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.revealed").with("player", player.getRepresentationNoPing()),
                                Lang.of(game),
                                game),
                Mapper.getLeader(commander).getRepresentationEmbed(false, true, false, false, false, Lang.of(game)));
        if (buttons.isEmpty()) {
            purgeAndGainTokens(player, game, commander);
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                game.getActionsChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.permission").with("player", player.getRepresentationNoPing()),
                                Lang.of(game),
                                game),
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
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.allowed")
                                        .with("player", player.getRepresentationNoPing())
                                        .with("acting", acting.getRepresentationNoPing())
                                        .with(
                                                "leader",
                                                Mapper.getLeader(commander).getName()),
                                Lang.of(game),
                                game));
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
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.refused").with("player", player.getRepresentationNoPing()),
                                Lang.of(game),
                                game));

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
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.purged")
                                        .with(
                                                "leader",
                                                Mapper.getLeader(commander).getName()),
                                Lang.of(game),
                                game));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.tokens")
                                        .with("player", player.getRepresentationUnfogged())
                                        .with("tokens", player.getCCRepresentation()),
                                Lang.of(game),
                                game),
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
