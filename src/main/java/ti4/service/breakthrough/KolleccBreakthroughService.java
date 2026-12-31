package ti4.service.breakthrough;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.explore.ExploreService;

public final class KolleccBreakthroughService {
    private static final String DEFERRED_PREFIX = "kolleccMuseumDeferred_";
    private static final String PENDING_PREFIX = "kolleccMuseumPending_";

    private KolleccBreakthroughService() {}

    public static boolean offerExploreChoice(
            GenericInteractionCreateEvent event,
            Game game,
            Player player,
            String planet,
            String trait,
            boolean nraCheck,
            int count,
            boolean ownershipOverride) {
        if (planet == null
                || !List.of("cultural", "industrial", "hazardous").contains(trait.toLowerCase())
                || !player.hasReadyBreakthrough("kolleccbt")
                || game.getExploreDiscard(trait).isEmpty()) return false;
        if (event instanceof ButtonInteractionEvent buttonEvent) {
            String id = buttonEvent.getComponentId();
            if (id.contains("movedNExplored_")
                    || id.contains("resolveExplorationRiderStep2_")
                    || id.contains("distant_suns_")
                    || id.contains("deep_mining_")) return false;
        }
        String payload = planet + "|" + trait + "|" + nraCheck + "|" + count + "|" + ownershipOverride;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose how to explore " + Helper.getPlanetRepresentation(planet, game)
                        + ":",
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "kolleccMuseumContinue_normal|" + payload,
                                "Explore Normally"),
                        Buttons.gray(
                                player.factionButtonChecker() + "kolleccMuseumContinue_museum|" + payload,
                                "Use The Collector's Museum")));
        return true;
    }

    @ButtonHandler("kolleccMuseumContinue_")
    public static void continueExplore(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("kolleccMuseumContinue_".length()).split("\\|", 6);
        if (parts.length != 6) return;
        Tile tile = game.getTileFromPlanet(parts[1]);
        if (tile == null) return;
        int count;
        try {
            count = Integer.parseInt(parts[4]);
        } catch (NumberFormatException e) {
            return;
        }
        String trait = parts[2] + ("museum".equals(parts[0]) ? "kolleccbt" : "");
        ButtonHelper.deleteMessage(event);
        ExploreService.explorePlanet(
                event,
                tile,
                parts[1],
                trait,
                player,
                Boolean.parseBoolean(parts[3]),
                game,
                count,
                Boolean.parseBoolean(parts[5]),
                true);
    }

    public static void offerDiscard(Game game, Player player, String planet, String trait) {
        if (!player.hasReadyBreakthrough("kolleccbt")) {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), "The Collector's Museum is not ready.");
            return;
        }
        List<Button> buttons = game.getExploreDiscard(trait).stream()
                .distinct()
                .map(card -> Buttons.gray(
                        player.factionButtonChecker() + "kolleccMuseum_" + planet + "|" + card,
                        Mapper.getExplore(card).getName()))
                .toList();
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), "There are no exploration cards in that discard pile.");
            return;
        }
        BreakthroughCommandHelper.exhaustBreakthrough(player, "kolleccbt");
        game.setStoredValue(PENDING_PREFIX + player.getColor(), planet + "|" + trait);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose an exploration card from the " + trait
                        + " discard pile to resolve on " + Helper.getPlanetRepresentation(planet, game) + ":",
                buttons);
    }

    @ButtonHandler("kolleccMuseum_")
    public static void resolve(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("kolleccMuseum_".length()).split("\\|", 2);
        if (parts.length != 2 || !player.hasUnlockedBreakthrough("kolleccbt")) return;
        String planet = parts[0];
        String card = parts[1];
        var model = Mapper.getExplore(card);
        Tile tile = game.getTileFromPlanet(planet);
        if (model == null
                || tile == null
                || !(planet + "|" + model.getType())
                        .equalsIgnoreCase(game.getStoredValue(PENDING_PREFIX + player.getColor()))
                || !game.getExploreDiscard(model.getType()).contains(card)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), "That exploration card is no longer in the discard pile.");
            return;
        }
        game.removeStoredValue(PENDING_PREFIX + player.getColor());
        boolean deferred = card.startsWith("buriedsupercomputer");
        if (deferred) game.setStoredValue(DEFERRED_PREFIX + card, "true");
        long discardedCopies = game.getExploreDiscard(model.getType()).stream()
                .filter(card::equals)
                .count();
        ExploreService.resolveExplore(
                event,
                card,
                tile,
                planet,
                player.getRepresentationNoPing()
                        + " resolved an exploration from the discard pile with _The Collector's Museum_.",
                player,
                game);
        ExploreService.finishPlanetExploration(event, game, player, tile, planet, 1);
        long remainingCopies = game.getExploreDiscard(model.getType()).stream()
                .filter(card::equals)
                .count();
        if (!deferred && remainingCopies >= discardedCopies) {
            game.addExplore(card);
            game.removeStoredValue(DEFERRED_PREFIX + card);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), "The exploration card was shuffled into its deck.");
        } else if (!deferred) {
            game.removeStoredValue(DEFERRED_PREFIX + card);
        }
        ButtonHelper.deleteMessage(event);
    }

    public static void discardDeferred(Game game, String card) {
        if (game.getStoredValue(DEFERRED_PREFIX + card).isEmpty()) {
            game.discardExplore(card);
        } else {
            game.removeStoredValue(DEFERRED_PREFIX + card);
            game.addExplore(card);
        }
    }

    public static void clearDeferred(Game game, String card) {
        game.removeStoredValue(DEFERRED_PREFIX + card);
    }
}
