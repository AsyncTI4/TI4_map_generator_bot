package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TwilightsFallMonumentsButtonHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.Helper;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.unit.AddUnitService;

public final class KhraskBreakthroughService {
    private static final String COEXISTENCE = "khraskMendedGroveCoexistence_";

    private KhraskBreakthroughService() {}

    public static void addMendedGroveButton(List<Button> buttons, Game game, Player player, String planet, int hits) {
        UnitHolder holder = game.getUnitHolderFromPlanet(planet);
        if (!player.hasUnlockedBreakthrough("khraskbt") || holder == null || !hasOtherUnits(holder, player)) return;
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "khraskMendedGrove_" + planet + "|" + hits,
                "Use Mended Grove",
                FactionEmojis.khrask));
    }

    private static boolean hasOtherUnits(UnitHolder holder, Player player) {
        return holder.getUnits().entrySet().stream()
                .anyMatch(entry -> entry.getValue() > 0 && !player.unitBelongsToPlayer(entry.getKey()));
    }

    @ButtonHandler("khraskMendedGrove_")
    public static void useMendedGrove(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("khraskMendedGrove_".length()).split("\\|", 2);
        if (parts.length != 2 || !player.hasUnlockedBreakthrough("khraskbt")) return;
        Tile tile = game.getTileFromPlanet(parts[0]);
        UnitHolder holder = game.getUnitHolderFromPlanet(parts[0]);
        if (tile == null || holder == null || !hasOtherUnits(holder, player)) return;
        int hits;
        try {
            hits = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return;
        }
        if (hits <= 0) return;
        if (TwilightsFallMonumentsButtonHandler.preventsCoexistence(game, tile)) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), "Units cannot coexist in this system.");
            return;
        }
        String previous = game.getStoredValue("coexistFlag");
        game.setStoredValue("coexistFlag", "yes");
        try {
            AddUnitService.addUnits(event, tile, game, player.getColor(), hits + " inf " + parts[0]);
        } finally {
            if (previous.isEmpty()) game.removeStoredValue("coexistFlag");
            else game.setStoredValue("coexistFlag", previous);
        }
        String key = COEXISTENCE + player.getColor();
        List<String> planets = coexistencePlanets(game, key);
        if (!planets.contains(parts[0])) planets.add(parts[0]);
        game.setStoredValue(key, String.join(",", planets));
        ButtonHelperAbilities.resolveCoexistence(event, game, player, parts[0]);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentation() + " canceled all " + hits + " bombardment hits and placed " + hits
                        + " infantry into coexistence on " + Helper.getPlanetRepresentation(parts[0], game)
                        + " using _Mended Grove_. Do not assign the canceled hits. Units in the space area cannot be committed to this planet during this action.");
    }

    public static boolean consumeCoexistence(Game game, Player player, UnitHolder planet) {
        String key = COEXISTENCE + player.getColor();
        List<String> planets = coexistencePlanets(game, key);
        if (!planets.remove(planet.getName())) return false;
        game.setStoredValue(key, String.join(",", planets));
        return true;
    }

    public static void clearCoexistence(Game game, Player player) {
        game.removeStoredValue(COEXISTENCE + player.getColor());
    }

    private static List<String> coexistencePlanets(Game game, String key) {
        String value = game.getStoredValue(key);
        return value.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(value.split(",")));
    }
}
