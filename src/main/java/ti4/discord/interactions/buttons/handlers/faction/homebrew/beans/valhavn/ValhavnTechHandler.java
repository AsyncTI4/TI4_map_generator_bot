package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.valhavn;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Units.UnitType;
import ti4.model.UnitModel;
import ti4.service.combat.CombatRollService;
import ti4.service.emoji.FactionEmojis;
import ti4.service.tech.PlayerTechService;

@UtilityClass
public class ValhavnTechHandler {
    public static void addHuginsHammerButton(
            List<Button> buttons, Game game, Player player, Player opponent, Tile tile, String planetName) {
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        if (!player.hasTechReady("bevalhavnr") || planet == null || planet.getUnitCount(UnitType.Pds, player) < 1)
            return;
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "valhavnHuginsHammer_" + tile.getPosition() + "|" + planetName + "|"
                        + FoWHelper.factionOrColorForButtonId(opponent),
                "Use Hugin's Hammer",
                FactionEmojis.valhavn));
    }

    @ButtonHandler("valhavnHuginsHammer_")
    public static void useHuginsHammer(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (!player.hasTechReady("bevalhavnr")) return;
        PlayerTechService.exhaustTechAndResolve(event, game, player, "bevalhavnr");
    }

    public static void resolveHuginsHammer(ButtonInteractionEvent event, Game game, Player player) {
        String componentId = event.getComponentId();
        int start = componentId.indexOf("valhavnHuginsHammer_");
        if (start < 0) return;
        String buttonID = componentId.substring(start);
        String[] parts = buttonID.substring("valhavnHuginsHammer_".length()).split("\\|", 3);
        Tile tile = parts.length == 3 ? game.getTileByPosition(parts[0]) : null;
        Planet planet = parts.length == 3 ? game.getUnitHolderFromPlanet(parts[1]) : null;
        Player opponent = parts.length == 3 ? game.getPlayerFromColorOrFaction(parts[2]) : null;
        UnitModel pds = player.getUnitByBaseType("pds");
        int count = planet == null ? 0 : planet.getUnitCount(UnitType.Pds, player);
        if (tile == null || planet == null || opponent == null || pds == null || count < 1) return;
        ButtonHelper.deleteTheOneButton(event);
        CombatRollService.rollSelectedGroundSpaceCannon(player, opponent, game, event, tile, planet, pds, count);
    }
}
