package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard;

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
import ti4.helpers.ButtonHelperModifyUnits;
import ti4.helpers.FoWHelper;
import ti4.message.MessageHelper;
import ti4.service.combat.StartCombatService;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.map.AddTileService;
import ti4.service.planet.AddPlanetService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.DestroyUnitService;

@UtilityClass
public class VanguardBreakthroughHandler {
    private static final String BREAKTHROUGH = "vanguardbt";
    private static final String PLANET = "provinggrounds";

    public static void onGain(Game game, Player player) {
        if (game.getTileFromPlanet(PLANET) != null) return;
        String position = List.of("tl", "tr", "bl", "br").stream()
                .filter(pos -> game.getTileByPosition(pos) == null)
                .findFirst()
                .orElse(null);
        if (position == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + ", place the Training Nexus (th49) in an available position.");
            return;
        }
        AddTileService.addTile(game, new Tile("th49", position));
        game.clearPlanetsCache();
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(), player.getRepresentationNoPing() + " put the Training Nexus into play.");
        offerTrainingPrograms(player);
    }

    public static void offerShieldbearersTrial(Game game, Player player, int strategyCard) {
        Player active = game.getPlayerFromSC(strategyCard);
        if (!player.hasPlanet(PLANET) || active == null || active == player || game.getTileFromPlanet(PLANET) == null)
            return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", you may use _Shieldbearer's Trial_ once per action to place the active player's infantry on Proving Grounds and resolve combat there.",
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "vanguardTrial_" + active.getColor(),
                                "Use Shieldbearer's Trial",
                                FactionEmojis.vanguard),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    public static Button trialCardsInfoButton(Player player) {
        return Buttons.green(
                player.factionButtonChecker() + "vanguardTrial_active",
                "Use Shieldbearer's Trial",
                FactionEmojis.vanguard);
    }

    @ButtonHandler("vanguardTrial_")
    public static void useShieldbearersTrial(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String target = buttonID.substring("vanguardTrial_".length());
        Player active = "active".equals(target) ? game.getActivePlayer() : game.getPlayerFromColorOrFaction(target);
        Tile tile = game.getTileFromPlanet(PLANET);
        if (active == null || active == player || tile == null || !player.hasPlanet(PLANET)) {
            if (!"active".equals(target)) ButtonHelper.deleteMessage(event);
            return;
        }
        if ("active".equals(target)) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation() + ", you may use _Shieldbearer's Trial_ during this action.",
                    List.of(
                            Buttons.green(
                                    player.factionButtonChecker() + "vanguardTrial_" + active.getColor(),
                                    "Use Shieldbearer's Trial",
                                    FactionEmojis.vanguard),
                            Buttons.DECLINE_DELETE_BUTTONS));
            return;
        }
        Planet planet = (Planet) tile.getUnitHolders().get(PLANET);
        AddUnitService.addUnits(event, tile, game, active.getColor(), "1 infantry " + PLANET);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " used _Shieldbearer's Trial_ to place "
                        + FoWHelper.actorOrAnon(game, active, "the active player's") + " infantry on Proving Grounds.");
        StartCombatService.startGroundCombat(active, player, game, event, planet, tile);
        if (!"active".equals(target)) ButtonHelper.deleteMessage(event);
    }

    public static void offerTrainingPrograms(Player player) {
        if (!player.hasBreakthrough(BREAKTHROUGH) || player.getGame().getTileFromPlanet(PLANET) == null) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", after the Training Nexus enters play or a ground combat on Proving Grounds, you may use _Training Programs_.",
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "vanguardTrainingPrograms",
                                "Use Training Programs",
                                FactionEmojis.vanguard),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    public static void offerCombatRewards(Game game, Player first, Player second, String planet) {
        if (!PLANET.equals(planet)) return;
        for (Player owner : game.getRealPlayers()) {
            if (owner.hasUnlockedBreakthrough(BREAKTHROUGH)) offerTrainingPrograms(owner);
        }
        for (Player combatant : List.of(first, second)) {
            boolean ownsBreakthrough = combatant.hasUnlockedBreakthrough(BREAKTHROUGH);
            if (!ownsBreakthrough
                    && game.getRealPlayers().stream().noneMatch(p -> p.hasUnlockedBreakthrough(BREAKTHROUGH))) continue;
            String label = ownsBreakthrough ? "Ready Proving Grounds (On Win)" : "Gain 2 Trade Goods (On Win)";
            MessageHelper.sendMessageToChannelWithButtons(
                    combatant.getCorrectChannel(),
                    combatant.getRepresentation()
                            + ", use this button if you win the ground combat on Proving Grounds.",
                    List.of(
                            Buttons.green(
                                    combatant.factionButtonChecker() + "vanguardTrialWin",
                                    label,
                                    FactionEmojis.vanguard),
                            Buttons.DECLINE_DELETE_BUTTONS));
        }
    }

    @ButtonHandler("vanguardTrialWin")
    public static void resolveWin(ButtonInteractionEvent event, Game game, Player player) {
        if (game.getRealPlayers().stream().noneMatch(p -> p.hasUnlockedBreakthrough(BREAKTHROUGH))) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (player.hasUnlockedBreakthrough(BREAKTHROUGH)) {
            player.refreshPlanet(PLANET);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + " readied Proving Grounds due to _Training Programs_.");
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + " gained 2 trade goods due to _Training Programs_ "
                            + player.gainTG(2, true) + ".");
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("vanguardTrainingPrograms")
    public static void resolveTrainingPrograms(ButtonInteractionEvent event, Game game, Player player) {
        Tile tile = game.getTileFromPlanet(PLANET);
        if (!player.hasBreakthrough(BREAKTHROUGH) || tile == null) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        Planet planet = (Planet) tile.getUnitHolders().get(PLANET);
        DestroyUnitService.destroyAllUnits(event, tile, game, planet, false);
        if (!player.hasPlanet(PLANET)) AddPlanetService.addPlanet(player, PLANET, game, event, false);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + " destroyed all units on Proving Grounds and gained control if needed. You may produce 1 ground force there, reducing its cost by 1.",
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "vanguardTrainingProduce_infantry",
                                "Produce 1 Infantry",
                                UnitEmojis.infantry),
                        Buttons.green(
                                player.factionButtonChecker() + "vanguardTrainingProduce_mech",
                                "Produce 1 Mech",
                                UnitEmojis.mech),
                        Buttons.DECLINE_DELETE_BUTTONS));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("vanguardTrainingProduce_")
    public static void produceGroundForce(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String unit = buttonID.substring("vanguardTrainingProduce_".length());
        if ((!"infantry".equals(unit) && !"mech".equals(unit))
                || !player.hasBreakthrough(BREAKTHROUGH)
                || !player.hasPlanet(PLANET)
                || game.getTileFromPlanet(PLANET) == null) return;
        ButtonHelperModifyUnits.placeUnitAndDeleteButton(
                "placeOneNDone_vanguardTraining_" + unit + "_" + PLANET, event, game, player);
    }
}
