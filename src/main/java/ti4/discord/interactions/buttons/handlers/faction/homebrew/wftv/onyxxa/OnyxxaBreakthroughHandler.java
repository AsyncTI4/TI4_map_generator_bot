package ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.helpers.RelicHelper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.unit.MoveUnitService;

@UtilityClass
public class OnyxxaBreakthroughHandler {

    public static final String STYX_AND_STONES = "onyxxabt";
    public static final String STYX_AND_STONES_LEGACY = "onyxxabt_legacy";
    private static final String FRACTURE_PLANETS_TAKEN = "onyxxaBtFracturePlanetsTaken";
    private static final String DRAWING_RELICS = "onyxxaBtDrawingRelics";

    public static boolean entersFractureWithoutRoll(String breakthroughId) {
        return STYX_AND_STONES.equals(breakthroughId) || STYX_AND_STONES_LEGACY.equals(breakthroughId);
    }

    public static boolean canMoveThroughIngressSystem(Player player, Tile tile) {
        return player.hasUnlockedBreakthrough(STYX_AND_STONES_LEGACY)
                && tile.getSpaceUnitHolder().getTokenList().contains(Constants.TOKEN_INGRESS);
    }

    public static void onDrawRelic(Game game, Player player) {
        if (!player.hasUnlockedBreakthrough(STYX_AND_STONES)) return;
        if (!game.getStoredValue(DRAWING_RELICS + player.getFaction()).isEmpty()) return;
        offerCommandToken(player);
    }

    public static void recordFracturePlanetTaken(
            Game game, Player player, Player previousOwner, Tile tile, String planet) {
        if (!player.hasUnlockedBreakthrough(STYX_AND_STONES)) return;
        if (previousOwner == null || previousOwner == player || tile == null || !tile.isFracture()) return;
        if (StringUtils.isBlank(game.getCurrentActiveSystem())) return;
        Set<String> planets = fracturePlanetsTaken(game, player);
        planets.add(planet);
        game.setStoredValue(FRACTURE_PLANETS_TAKEN + player.getFaction(), String.join("_", planets));
    }

    public static void drawRelicsForFracturePlanetsTaken(GenericInteractionCreateEvent event, Game game) {
        for (Player player : game.getRealPlayers()) {
            Set<String> planets = fracturePlanetsTaken(game, player);
            game.removeStoredValue(FRACTURE_PLANETS_TAKEN + player.getFaction());
            if (planets.isEmpty() || !player.hasUnlockedBreakthrough(STYX_AND_STONES)) continue;
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation(false, false) + " gains " + planets.size() + " relic"
                            + (planets.size() == 1 ? "" : "s") + " from _Styx and Stones_ for taking control of "
                            + planetList(game, planets) + " in The Fracture.");
            game.setStoredValue(DRAWING_RELICS + player.getFaction(), "true");
            try {
                planets.forEach(planet -> RelicHelper.drawRelicAndNotify(player, event, game));
            } finally {
                game.removeStoredValue(DRAWING_RELICS + player.getFaction());
            }
            offerCommandToken(player);
        }
    }

    private static Set<String> fracturePlanetsTaken(Game game, Player player) {
        String stored = game.getStoredValue(FRACTURE_PLANETS_TAKEN + player.getFaction());
        Set<String> planets = new LinkedHashSet<>();
        if (StringUtils.isBlank(stored)) return planets;
        planets.addAll(Arrays.asList(stored.split("_")));
        return planets;
    }

    private static String planetList(Game game, Set<String> planets) {
        return String.join(
                ", ",
                planets.stream()
                        .map(planet -> Helper.getPlanetRepresentation(planet, game))
                        .toList());
    }

    private static void offerCommandToken(Player player) {
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged() + ", gain 1 command token from _Styx and Stones_.",
                ButtonHelper.getGainCCButtons(player));
    }

    public static void offerGroundCombatMechButtons(Game game, Player player, UnitHolder unitHolder, Tile tile) {
        if (!player.hasUnlockedBreakthrough(STYX_AND_STONES_LEGACY)) return;
        String planetName = unitHolder.getName();
        int infantryCount = unitHolder.getUnitCount(UnitType.Infantry, player.getColorID());
        if (infantryCount < 1) return;

        boolean inFracture = tile.isFracture();
        boolean inNexus = "82b".equals(tile.getTileID()) || "82bh".equals(tile.getTileID());
        if (!inFracture && !inNexus) return;

        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "onyxxabtMechPlacement_" + tile.getPosition() + "_" + planetName,
                "Replace 1 Infantry with 1 Mech (" + infantryCount + " available)"));
        buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("homebrew.onyxxaBreakthrough.youMayReplaceAnyNumberOf")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("planet", Helper.getPlanetRepresentation(planetName, game))
                        .build(game),
                buttons);
    }

    @ButtonHandler("onyxxabtMechPlacement_")
    public static void handleMechPlacement(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.replace("onyxxabtMechPlacement_", "").split("_", 2);
        String pos = parts[0];
        String planetName = parts[1];
        Tile tile = game.getTileByPosition(pos);
        UnitHolder unitHolder = tile.getUnitHolders().get(planetName);

        MoveUnitService.replaceUnit(event, game, player, tile, unitHolder, UnitType.Infantry, UnitType.Mech);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.onyxxaBreakthrough.replaced1InfantryWith1Mech")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planetName, game))
                        .build(game));

        int remaining = unitHolder.getUnitCount(UnitType.Infantry, player.getColorID());
        if (remaining == 0) {
            ButtonHelper.deleteMessage(event);
        } else {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "onyxxabtMechPlacement_" + pos + "_" + planetName,
                    "Replace 1 Infantry with 1 Mech (" + remaining + " remaining)"));
            buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
            MessageHelper.editMessageButtons(event, buttons);
        }
    }
}
