package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.message.MessageHelper;

@UtilityClass
public class MigoBreakthroughHandler {
    private static final String USE_YTHIC_SYMBIOSIS = "migoUseYthicSymbiosis_";

    public static boolean canUseYthicSymbiosis(Game game, Player player, String planetName) {
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        return planet != null
                && player.hasReadyBreakthrough("migobt")
                && player.hasPlanet(planetName)
                && !planet.getTechSpecialities().isEmpty();
    }

    public static Button getYthicSymbiosisButton(Player player, Player committingPlayer, String planetName) {
        return Buttons.green(
                player.factionButtonChecker() + USE_YTHIC_SYMBIOSIS + planetName + "|"
                        + FoWHelper.factionOrColorForButtonId(committingPlayer),
                "Use Ythic Symbiosis");
    }

    @ButtonHandler(USE_YTHIC_SYMBIOSIS)
    public static void useYthicSymbiosis(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring(USE_YTHIC_SYMBIOSIS.length()).split("\\|", 2);
        String planetName = parts[0];
        if (!canUseYthicSymbiosis(game, player, planetName)) return;
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        Player committingPlayer =
                parts.length == 2 ? game.getPlayerFromColorOrFaction(parts[1]) : game.getActivePlayer();
        if (committingPlayer == null
                || committingPlayer == player
                || !ButtonHelper.getPlayersWithUnitsOnAPlanet(game, planet).contains(committingPlayer)
                || !ButtonHelperAbilities.resolveCoexistence(event, game, committingPlayer, planetName)) return;
        BreakthroughCommandHelper.exhaustBreakthrough(player, "migobt");
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + " used _Ythic Symbiosis_ to place the committed units into coexistence on "
                        + Helper.getPlanetRepresentation(planetName, game) + ".");
        ButtonHelper.deleteMessage(event);
    }
}
