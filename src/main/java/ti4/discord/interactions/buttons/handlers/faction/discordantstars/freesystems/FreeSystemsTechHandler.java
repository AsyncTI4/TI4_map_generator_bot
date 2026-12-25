package ti4.discord.interactions.buttons.handlers.faction.discordantstars.freesystems;

import java.util.ArrayList;
import java.util.Comparator;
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
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.DiceHelper;
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitKey;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.combat.CombatRollService;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class FreeSystemsTechHandler {
    private static final String USE = "freeSystemsCovertStrike_";
    private static final String PLANET = "freeSystemsCovertPlanet_";

    public static void addCovertStrikeButton(
            List<Button> buttons, Player player, Player opponent, Tile tile, UnitHolder combatHolder) {
        if (!player.hasTech("dsfreey")) return;
        String planet = combatHolder instanceof Planet ? combatHolder.getName() : "any";
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + USE + tile.getPosition() + "|" + planet + "|" + opponent.getColor(),
                "Use Covert Strike Teams",
                FactionEmojis.freesystems));
    }

    @ButtonHandler(USE)
    public static void useCovertStrike(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(USE.length()).split("\\|", 3);
        Tile tile = parts.length == 3 ? game.getTileByPosition(parts[0]) : null;
        if (tile == null || !player.hasTech("dsfreey")) return;
        if (!"any".equals(parts[1])) {
            UnitHolder holder = tile.getUnitHolders().get(parts[1]);
            if (holder instanceof Planet planet) rollCovertStrike(game, player, event, planet, parts[2]);
            return;
        }
        List<Planet> planets = tile.getPlanetUnitHolders().stream()
                .filter(planet -> !eligibleUnits(player, planet).isEmpty())
                .toList();
        if (planets.size() == 1) {
            rollCovertStrike(game, player, event, planets.getFirst(), parts[2]);
            return;
        }
        if (planets.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentationNoPing() + ", you have no eligible ground forces in this system.");
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (Planet planet : planets) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + PLANET + tile.getPosition() + "|" + planet.getName() + "|"
                            + parts[2],
                    "Combat on " + planet.getName()));
        }
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                game.isFowMode() ? player.getCorrectChannel() : event.getMessageChannel(),
                player.getRepresentationNoPing() + ", choose the ground combat planet for _Covert Strike Teams_.",
                buttons);
    }

    @ButtonHandler(PLANET)
    public static void selectCovertStrikePlanet(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(PLANET.length()).split("\\|", 3);
        Tile tile = parts.length == 3 ? game.getTileByPosition(parts[0]) : null;
        UnitHolder holder = tile == null ? null : tile.getUnitHolders().get(parts[1]);
        if (!player.hasTech("dsfreey") || !(holder instanceof Planet planet)) return;
        rollCovertStrike(game, player, event, planet, parts[2]);
        ButtonHelper.deleteMessage(event);
    }

    private static List<UnitModel> eligibleUnits(Player player, Planet planet) {
        List<UnitModel> units = new ArrayList<>();
        for (UnitKey key : planet.getUnitKeysForPlayer(player)) {
            UnitModel unit = player.getPriorityUnitByAsyncID(key.asyncID(), planet);
            if (unit == null || !unit.getIsGroundForce() || unit.getCombatHitsOn() <= 0) continue;
            for (int i = 0; i < Math.min(2, planet.getUnitCount(key)); i++) units.add(unit);
        }
        units.sort(Comparator.comparingInt(UnitModel::getCombatHitsOn));
        return units.stream().limit(2).toList();
    }

    private static void rollCovertStrike(
            Game game, Player player, ButtonInteractionEvent event, Planet planet, String opponentColor) {
        List<UnitModel> units = eligibleUnits(player, planet);
        if (units.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentationNoPing() + ", you have no eligible ground forces on that planet.");
            return;
        }
        StringBuilder message = new StringBuilder(player.getRepresentationNoPing())
                .append(" used _Covert Strike Teams_ on ")
                .append(Helper.getPlanetRepresentation(planet.getName(), game))
                .append(":\n");
        int hits = 0;
        for (UnitModel unit : units) {
            Die die = DiceHelper.rollDice(unit.getCombatHitsOn(), 1).getFirst();
            if (die.isSuccess()) hits++;
            message.append("> ")
                    .append(unit.getUnitEmoji())
                    .append(" ")
                    .append(unit.getName())
                    .append(" (hits on ")
                    .append(unit.getCombatHitsOn())
                    .append("+): ")
                    .append(die.getGreenDieIfSuccessOrRedDieIfFailure())
                    .append("\n");
        }
        message.append("**").append(hits).append(hits == 1 ? " hit" : " hits").append(".**");
        if (hits > 0) message.append(" The opponent must assign these hits to their units on this planet.");
        MessageHelper.sendMessageToChannel(
                game.isFowMode() ? player.getCorrectChannel() : event.getMessageChannel(), message.toString());
        Player opponent = game.getPlayerFromColorOrFaction(opponentColor);
        if (hits > 0 && opponent != null && opponent != player) {
            Tile tile = game.getTileFromPlanet(planet.getName());
            if (tile != null) {
                CombatRollService.sendGroundCombatHitAssignment(
                        game,
                        player,
                        opponent,
                        tile,
                        planet,
                        hits,
                        event,
                        "Covert Strike Teams",
                        game.isFowMode() ? opponent.getCorrectChannel() : event.getMessageChannel());
            }
        }
    }
}
