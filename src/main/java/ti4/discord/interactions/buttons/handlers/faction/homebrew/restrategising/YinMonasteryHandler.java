package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.emoji.UnitEmojis;

@UtilityClass
public class YinMonasteryHandler {
    public static final String SPENT_PREFIX = "yinMonastery_";
    private static final String BUTTON_PREFIX = "damageYinMonastery_";

    public static List<Button> paymentButtons(Game game, Player player, String paymentType) {
        List<Button> buttons = new ArrayList<>();
        if ((!paymentType.contains("inf") && !paymentType.contains("both"))
                || !player.hasAnyUnit("yin_spacedock", "yin_spacedock2")) return buttons;
        UnitKey key = Units.getUnitKey(UnitType.Spacedock, player.getColorID());
        for (Tile tile : game.getTileMap().values()) {
            for (Planet planet : tile.getPlanetUnitHolders()) {
                int available = planet.getUnitCount(key) - planet.getDamagedUnitCount(key);
                for (int i = 0; i < available; i++) {
                    buttons.add(Buttons.gray(
                            player.factionButtonChecker() + BUTTON_PREFIX + planet.getName() + "|" + paymentType + "|"
                                    + i,
                            "Damage Yin Monastery On " + Helper.getPlanetRepresentation(planet.getName(), game),
                            UnitEmojis.spacedock));
                }
            }
        }
        return buttons;
    }

    @ButtonHandler(BUTTON_PREFIX)
    public static void damage(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring(BUTTON_PREFIX.length()).split("\\|", 3);
        if (parts.length != 3 || !player.hasAnyUnit("yin_spacedock", "yin_spacedock2")) return;
        Tile tile = game.getTileFromPlanet(parts[0]);
        Planet planet = game.getUnitHolderFromPlanet(parts[0]);
        UnitKey key = Units.getUnitKey(UnitType.Spacedock, player.getColorID());
        if (tile == null || planet == null || planet.getUnitCount(key) <= planet.getDamagedUnitCount(key)) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "That Yin Monastery is no longer available.");
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        int amount = player.ownsUnit("yin_spacedock2") ? 2 : 1;
        tile.addUnitDamage(planet.getName(), key, 1);
        player.addSpentThing(SPENT_PREFIX + amount + "_" + planet.getName());
        event.getMessage()
                .editMessage(Helper.buildSpentThingsMessage(player, game, parts[1]))
                .queue(Consumers.nop(), BotLogger::catchRestError);
        ButtonHelper.deleteTheOneButton(event);
    }

    public static void resetPayment(Game game, Player player, String spentThing) {
        String[] parts = spentThing.substring(SPENT_PREFIX.length()).split("_", 2);
        if (parts.length != 2) return;
        Tile tile = game.getTileFromPlanet(parts[1]);
        Planet planet = game.getUnitHolderFromPlanet(parts[1]);
        UnitKey key = Units.getUnitKey(UnitType.Spacedock, player.getColorID());
        if (tile != null && planet != null && planet.getDamagedUnitCount(key) > 0) {
            tile.removeUnitDamage(planet.getName(), key, 1);
        }
    }
}
