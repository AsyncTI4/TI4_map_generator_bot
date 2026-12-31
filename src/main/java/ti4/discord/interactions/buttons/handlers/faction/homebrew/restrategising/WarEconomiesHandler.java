package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Player;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class WarEconomiesHandler {
    public static final String PRODUCTION_MARKER = "warEconomiesProduction";

    public static Button button(Player player) {
        return Buttons.blue(
                player.factionButtonChecker() + "exhaustTech_reshacy",
                "Exhaust War Economies (+4 PRODUCTION)",
                FactionEmojis.Hacan);
    }

    public static void resolve(Player player) {
        if (!player.getSpentThingsThisWindow().contains(PRODUCTION_MARKER)) {
            player.addSpentThing(PRODUCTION_MARKER);
        }
    }
}
