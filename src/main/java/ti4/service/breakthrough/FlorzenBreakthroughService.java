package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.turn.EndTurnService;

public final class FlorzenBreakthroughService {
    private static final String TARGET = "florzenBtTarget_";
    private static final String BID = "florzenBtBid_";
    private static final String OWNER = "florzenBtOwner_";

    private FlorzenBreakthroughService() {}

    public static void offerOnActivation(Game game, Player activePlayer, Tile tile) {
        for (Player owner : game.getRealPlayers()) {
            long controlled = tile.getPlanetUnitHolders().stream()
                    .filter(planet -> owner.getPlanets().contains(planet.getName()))
                    .count();
            if (!owner.hasReadyBreakthrough("florzenbt") || controlled < 2) continue;
            game.setStoredValue(TARGET + owner.getColor(), activePlayer.getColor());
            MessageHelper.sendMessageToChannelWithButtons(
                    owner.getCorrectChannel(),
                    owner.getRepresentation()
                            + ", a system containing two of your planets was activated. You may exhaust _Reverie Implants_.",
                    List.of(
                            Buttons.green(
                                    owner.factionButtonChecker() + "florzenBtUse",
                                    "Exhaust Reverie Implants",
                                    FactionEmojis.florzen),
                            Buttons.red(owner.factionButtonChecker() + "florzenBtDecline", "Decline")));
        }
    }

    @ButtonHandler("florzenBtDecline")
    public static void decline(ButtonInteractionEvent event, Game game, Player owner) {
        game.removeStoredValue(TARGET + owner.getColor());
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("florzenBtUse")
    public static void use(ButtonInteractionEvent event, Game game, Player owner) {
        Player active = game.getPlayerFromColorOrFaction(game.getStoredValue(TARGET + owner.getColor()));
        if (!owner.hasReadyBreakthrough("florzenbt") || active == null) {
            MessageHelper.sendMessageToChannel(owner.getCorrectChannel(), "_Reverie Implants_ is no longer available.");
            return;
        }
        BreakthroughCommandHelper.exhaustBreakthrough(owner, "florzenbt");
        ButtonHelper.deleteMessage(event);
        sendBidButtons(owner, owner.getTg());
    }

    private static List<Button> bidButtons(Player player, String role, int available) {
        List<Button> buttons = new ArrayList<>();
        for (int amount = 0; amount <= Math.min(2, available); amount++) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "florzenBtBid_" + role + "_" + amount,
                    "Spend " + amount + " Trade Goods"));
        }
        return buttons;
    }

    private static void sendBidButtons(Player player, int available) {
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                "Choose secretly how many trade goods to spend for _Reverie Implants_:",
                bidButtons(player, "owner", available));
    }

    @ButtonHandler("florzenBtBid_")
    public static void bid(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("florzenBtBid_".length()).split("_");
        if (parts.length != 2) return;
        int amount;
        try {
            amount = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return;
        }
        if (amount < 0 || amount > 2 || amount > player.getTg()) return;
        if ("owner".equals(parts[0])) {
            Player active = game.getPlayerFromColorOrFaction(game.getStoredValue(TARGET + player.getColor()));
            if (active == null
                    || !player.hasUnlockedBreakthrough("florzenbt")
                    || !game.getStoredValue(BID + player.getColor()).isEmpty()) return;
            game.setStoredValue(BID + player.getColor(), Integer.toString(amount));
            game.setStoredValue(OWNER + active.getColor(), player.getColor());
            ButtonHelper.deleteMessage(event);
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(), "Your choice for _Reverie Implants_ is locked.");
            MessageHelper.sendMessageToChannelWithButton(
                    active.getCorrectChannel(),
                    active.getRepresentation()
                            + ", choose your trade-good expenditure for _Reverie Implants_ secretly.",
                    Buttons.gray(active.factionButtonChecker() + "florzenBtOpenBid", "Choose Trade Goods"));
            return;
        }
        if (!"active".equals(parts[0])) return;
        Player owner = game.getPlayerFromColorOrFaction(game.getStoredValue(OWNER + player.getColor()));
        if (owner == null
                || !owner.hasUnlockedBreakthrough("florzenbt")
                || !player.getColor().equals(game.getStoredValue(TARGET + owner.getColor()))) return;
        String first = game.getStoredValue(BID + owner.getColor());
        if (first.isEmpty()) return;
        int ownerBid = Integer.parseInt(first);
        if (owner.getTg() < ownerBid) {
            game.removeStoredValue(BID + owner.getColor());
            game.removeStoredValue(OWNER + player.getColor());
            ButtonHelper.deleteMessage(event);
            MessageHelper.sendMessageToChannel(
                    owner.getCardsInfoThread(),
                    "Your selected trade goods are no longer available. Choose again for _Reverie Implants_.");
            sendBidButtons(owner, owner.getTg());
            return;
        }
        if (player.getTg() < amount + (owner == player ? ownerBid : 0)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "The selected trade goods are no longer available.");
            return;
        }
        game.removeStoredValue(TARGET + owner.getColor());
        game.removeStoredValue(BID + owner.getColor());
        game.removeStoredValue(OWNER + player.getColor());
        owner.setTg(owner.getTg() - ownerBid);
        player.setTg(player.getTg() - amount);
        ButtonHelper.deleteMessage(event);
        String outcome = "**Reverie Implants:** "
                + (game.isFowMode() ? "The breakthrough owner" : owner.getRepresentationNoPing())
                + " spent " + ownerBid + " trade goods; "
                + (game.isFowMode() ? "the active player" : player.getRepresentationNoPing())
                + " spent " + amount + ".";
        MessageHelper.sendMessageToChannel(owner.getCorrectChannel(), outcome);
        if (game.isFowMode() && owner != player)
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), outcome);
        if (ownerBid == amount) {
            List<Button> buttons = new ArrayList<>();
            for (String planetName : owner.getPlanets()) {
                Planet planet = game.getPlanetsInfo().get(planetName);
                if (planet != null
                        && planet.getOriginalPlanetType() != null
                        && !planet.getOriginalPlanetType().isBlank()) {
                    buttons.addAll(ButtonHelper.getPlanetExplorationButtons(game, planet, owner));
                }
            }
            MessageHelper.sendMessageToChannelWithButtons(
                    owner.getCorrectChannel(),
                    owner.getRepresentation() + ", the amounts match. Choose a planet you control to explore:",
                    buttons);
        } else {
            if (game.getActivePlayer() == player) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + ", the amounts differ. Your turn ends.");
                EndTurnService.endTurnAndUpdateMap(event, game, player);
            } else {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        "The amounts differ, but the active player has already changed; no turn was ended.");
            }
        }
    }

    @ButtonHandler("florzenBtOpenBid")
    public static void openBid(ButtonInteractionEvent event, Game game, Player player) {
        Player owner = game.getPlayerFromColorOrFaction(game.getStoredValue(OWNER + player.getColor()));
        if (owner == null) return;
        String first = game.getStoredValue(BID + owner.getColor());
        if (first.isEmpty()) return;
        int available = player.getTg() - (owner == player ? Integer.parseInt(first) : 0);
        MessageHelper.sendMessageToEventChannelWithEphemeralButtons(
                event,
                "Choose secretly how many trade goods to spend for _Reverie Implants_:",
                bidButtons(player, "active", available));
        ButtonHelper.deleteMessage(event);
    }

    public static void clearOnTurnEnd(Game game, Player active) {
        for (Player owner : game.getRealPlayers()) {
            if (active.getColor().equals(game.getStoredValue(TARGET + owner.getColor()))) {
                game.removeStoredValue(TARGET + owner.getColor());
                game.removeStoredValue(BID + owner.getColor());
            }
        }
        game.removeStoredValue(OWNER + active.getColor());
    }
}
