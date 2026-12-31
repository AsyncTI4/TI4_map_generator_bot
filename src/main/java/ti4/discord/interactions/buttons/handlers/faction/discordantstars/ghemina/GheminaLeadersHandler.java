package ti4.discord.interactions.buttons.handlers.faction.discordantstars.ghemina;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperAgents;
import ti4.message.MessageHelper;

@UtilityClass
public class GheminaLeadersHandler {
    public static void offerCommander(Game game, Player player, Tile tile, String type, String unitHolderName) {
        if (!game.playerHasLeaderUnlockedOrAlliance(player, "gheminacommander")) return;
        UnitHolder holder = tile.getUnitHolders().get(unitHolderName);
        boolean eligible = ("space".equalsIgnoreCase(type)
                        && tile.getPlanetUnitHolders().isEmpty())
                || ("ground".equalsIgnoreCase(type) && holder instanceof Planet planet && planet.hasStructures(game));
        if (!eligible) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentation() + ", if you win this combat, you may gain 1 trade good from "
                        + "_Jarl Vel & Jarl Jotrun_.",
                List.of(
                        Buttons.green(player.factionButtonChecker() + "gheminaCommanderGainTG", "Gain 1 Trade Good"),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    @ButtonHandler("gheminaCommanderGainTG")
    public static void gainCommanderTradeGood(ButtonInteractionEvent event, Game game, Player player) {
        String message = player.getRepresentation() + " gained 1 trade good " + player.gainTG(1)
                + " from _Jarl Vel & Jarl Jotrun_.";
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, 1);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        ButtonHelper.deleteMessage(event);
    }
}
