package ti4.discord.interactions.buttons.handlers.planet;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.planet.PlanetExhaustAbility;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.message.MessageHelper;
import ti4.service.strategycard.StrategyCardSecondaryButtonService;
import ti4.service.turn.EndTurnService;

@UtilityClass
public class ArtificialGodsLegendaryHandler {
    public static void offerTerminus(Game game, Player actor, String cardID, String cardName) {
        for (Player owner : game.getRealPlayers()) {
            if (!owner.hasPlanet("terminus")
                    || owner.getExhaustedPlanetsAbilities().contains("terminus")) continue;
            String buttonID = owner.factionButtonChecker() + "artificialGodsTerminus_"
                    + FoWHelper.factionOrColorForButtonId(actor) + "|" + cardID;
            MessageHelper.sendMessageToChannelWithButtons(
                    owner.getCorrectChannel(),
                    owner.getRepresentation() + ", " + FoWHelper.actorOrAnon(game, actor, "a player")
                            + " played _" + cardName
                            + "_ as a component action. Before it is resolved, you may use _The Last Handshake_ to return it to their hand and end their turn.",
                    List.of(Buttons.red(buttonID, "Use The Last Handshake"), Buttons.DECLINE_DELETE_BUTTONS));
        }
    }

    @ButtonHandler("artificialGodsTerminus_")
    public static void useTerminus(Game game, Player owner, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("artificialGodsTerminus_".length()).split("\\|", 2);
        if (parts.length != 2
                || !owner.hasPlanet("terminus")
                || owner.getExhaustedPlanetsAbilities().contains("terminus")) return;
        Player actor = game.getPlayerFromColorOrFaction(parts[0]);
        Integer card = game.getDiscardActionCards().get(parts[1]);
        if (actor == null || actor != game.getActivePlayer() || card == null) {
            MessageHelper.sendMessageToChannel(
                    owner.getCorrectChannel(), "That action card is no longer available to return.");
            ButtonHelper.deleteMessage(event);
            return;
        }
        boolean returned = game.pickActionCard(actor.getUserID(), card);
        if (!returned) returned = game.pickActionCardFromPurged(actor.getUserID(), card);
        if (!returned) {
            MessageHelper.sendMessageToChannel(owner.getCorrectChannel(), "That action card could not be returned.");
            return;
        }
        PlanetExhaustAbility.doAction(event, owner, "terminus", game, true);
        ActionCardHelper.sendActionCardInfo(game, actor);
        MessageHelper.sendMessageToChannel(
                actor.getCorrectChannel(),
                actor.getRepresentationNoPing()
                        + ", your action card was returned to your hand by _The Last Handshake_. Your turn ends without resolving it; please do not use its resolution buttons.");
        ButtonHelper.deleteMessage(event);
        EndTurnService.endTurnAndUpdateMap(event, game, actor);
    }

    public static void offerMinerva(Game game, Player player, int playedSC) {
        if (!player.hasPlanet("minerva")
                || player.getExhaustedPlanetsAbilities().contains("minerva")) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + ", you may exhaust _Null Directive_ to perform another strategy card's secondary ability.",
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "artificialGodsMinerva_" + playedSC,
                                "Use Null Directive"),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    @ButtonHandler("artificialGodsMinerva_")
    public static void useMinerva(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        if (!player.hasPlanet("minerva")
                || player.getExhaustedPlanetsAbilities().contains("minerva")) return;
        int playedSC;
        try {
            playedSC = Integer.parseInt(buttonID.substring("artificialGodsMinerva_".length()));
        } catch (NumberFormatException e) {
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (int sc : game.getSCList()) {
            boolean unchosen = game.getPlayers().values().stream()
                    .filter(Objects::nonNull)
                    .map(Player::getSCs)
                    .filter(Objects::nonNull)
                    .noneMatch(cards -> cards.contains(sc));
            if (sc > 0 && sc != playedSC && (!game.getPlayedSCs().contains(sc) || unchosen)) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "artificialGodsMinervaSecondary_" + sc,
                        "Use " + Helper.getSCName(sc, game) + " Secondary"));
            }
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), "There are no eligible strategy card secondaries.");
            return;
        }
        PlanetExhaustAbility.doAction(event, player, "minerva", game, true);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + ", choose a strategy card. Remember to pay the secondary's normal cost.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("artificialGodsMinervaSecondary_")
    public static void resolveMinerva(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        int sc;
        try {
            sc = Integer.parseInt(buttonID.substring("artificialGodsMinervaSecondary_".length()));
        } catch (NumberFormatException e) {
            return;
        }
        List<Button> buttons = new ArrayList<>(StrategyCardSecondaryButtonService.getSecondaryAbilityButtons(game, sc));
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), "This secondary is not automated. Please resolve it manually.");
        } else {
            buttons.add(Buttons.gray(player.factionButtonChecker() + "spendAStratCC", "Spend 1 Strategy Token"));
            buttons.add(Buttons.DONE_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + ", please resolve the secondary and pay its normal cost.",
                    buttons);
        }
        ButtonHelper.deleteMessage(event);
    }
}
