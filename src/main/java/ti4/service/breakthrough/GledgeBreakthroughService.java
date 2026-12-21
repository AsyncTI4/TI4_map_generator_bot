package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.ids.AutoAssignGroundHitsButtonIds;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.CombatMessageHelper;
import ti4.helpers.Constants;
import ti4.helpers.DiceHelper;
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Lang;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;

public final class GledgeBreakthroughService {
    private GledgeBreakthroughService() {}

    public static void offerPlanets(Game game, Player player) {
        Set<String> adjacent = new HashSet<>();
        Adjacency adjacency = Adjacency.of(game, player).forEffects();
        Set<String> visible = game.isFowMode()
                ? FoWHelper.getTilePositionsToShow(game, player)
                : game.getTileMap().keySet();
        for (Tile tile : game.getTileMap().values()) {
            if (visible.contains(tile.getPosition())
                    && tile.getUnitHolders().values().stream()
                            .anyMatch(holder -> holder.getTokenList().contains(Constants.GLEDGE_CORE_PNG))) {
                adjacent.addAll(adjacency.from(tile.getPosition()));
            }
        }
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (!adjacent.contains(tile.getPosition()) || !visible.contains(tile.getPosition())) continue;
            for (Planet planet : tile.getPlanetUnitHolders()) {
                buttons.add(Buttons.gray(
                        player.factionButtonChecker() + "gledgeBtBombard_" + planet.getName(),
                        Helper.getPlanetRepresentation(planet.getName(), game)));
            }
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), "There are no visible planets adjacent to a Core token.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose a planet to bombard with _Dhonraz Installations_:",
                buttons);
    }

    @ButtonHandler("gledgeBtBombard_")
    public static void bombard(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (!player.hasUnlockedBreakthrough("gledgebt")) return;
        String planetName = buttonID.substring("gledgeBtBombard_".length());
        Tile tile = game.getTileFromPlanet(planetName);
        if (tile == null || tile.getUnitHolderFromPlanet(planetName) == null) return;
        int structures = game.getTileMap().values().stream()
                .flatMap(system -> system.getUnitHolders().values().stream())
                .mapToInt(holder -> holder.countPlayersUnitsWithModelCondition(player, UnitModel::getIsStructure))
                .sum();
        List<Die> dice = DiceHelper.rollDice(5, structures);
        int hits = DiceHelper.countSuccesses(dice);
        UnitModel bombardment = new UnitModel();
        bombardment.setName("Dhonraz Installations");
        bombardment.setId("gledgebt_bombardment");
        bombardment.setAsyncId("gledgebt_bombardment");
        bombardment.setBaseType("pds");
        bombardment.setFaction(player.getFaction());
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " used _Dhonraz Installations_ to bombard "
                        + Helper.getPlanetRepresentation(planetName, game) + " (" + structures + " structures):\n"
                        + (dice.isEmpty()
                                ? "No dice were rolled.\n"
                                : CombatMessageHelper.displayUnitRoll(
                                        bombardment,
                                        5,
                                        0,
                                        1,
                                        structures,
                                        0,
                                        dice,
                                        hits,
                                        Lang.forCorrectChannel(player)))
                        + CombatMessageHelper.displayHitResults(hits));
        if (hits > 0) {
            for (Player target : game.getRealPlayersNNeutral()) {
                if (!FoWHelper.playerHasUnitsOnPlanet(target, tile.getUnitHolderFromPlanet(planetName))) continue;
                boolean dummy = !target.isRealPlayer();
                String checker = dummy ? target.dummyPlayerSpoof() : target.factionButtonChecker();
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        checker + AutoAssignGroundHitsButtonIds.format(planetName, hits),
                        "Auto-Assign " + hits + " Hit" + (hits == 1 ? "" : "s")));
                if (!dummy) {
                    buttons.add(Buttons.red(
                            checker + "getDamageButtons_" + tile.getPosition() + "_bombardment",
                            "Manually Assign Hits"));
                }
                MessageHelper.sendMessageToChannelWithButtons(
                        game.isFowMode() && !dummy ? target.getCorrectChannel() : player.getCorrectChannel(),
                        (game.isFowMode() ? "" : target.getRepresentation() + ", ")
                                + "assign " + hits + " bombardment hit" + (hits == 1 ? "" : "s") + " on "
                                + Helper.getPlanetRepresentation(planetName, game) + ".",
                        buttons);
            }
        }
        ButtonHelper.deleteMessage(event);
    }
}
