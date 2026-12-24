package ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.zephyrion;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.service.leader.PlayHeroService;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.service.unit.DestroyUnitService;

@UtilityClass
public class ZephyrionLeaderHandler {

    public static List<Button> agentTargetButtons(Game game, Player player) {
        List<String> bounties = ZephyrionBountyHandler.getBountiesForPlayer(game);
        List<Button> buttons = new ArrayList<>();
        for (Player otherPlayer : game.getRealPlayersExcludingThis(player)) {
            for (String bounty : bounties) {
                String faction = bounty.split(" ")[0];
                String ship = bounty.split(" ")[1];
                if ("flagship".equalsIgnoreCase(ship) || "warsun".equalsIgnoreCase(ship)) {
                    continue;
                }
                if (otherPlayer.getFaction().equalsIgnoreCase(faction)) {
                    buttons.add(Buttons.gray(
                            "zephAgentRes_" + (game.isFowMode() ? otherPlayer.getColor() : faction) + "_" + ship,
                            StringUtils.capitalize(ship),
                            otherPlayer.getFactionEmojiOrColor()));
                }
            }
        }
        return buttons;
    }

    private static final String FROM_REINFORCEMENTS = "reinforcements";

    public static List<Button> bountyOfferButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (ZephyrionBountyHandler.Bounty bounty : ZephyrionBountyHandler.bounties(game)) {
            Player target = bounty.owner();
            if (target == player) continue;
            String ship = bounty.unitType().humanReadableName();
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "zephAgentOffer_" + FoWHelper.factionOrColorForButtonId(target)
                            + "_" + ship.toLowerCase(),
                    ship,
                    target.getFactionEmojiOrColor()));
        }
        return buttons;
    }

    @ButtonHandler("zephAgentOffer_")
    public static void offerBountyChoice(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String[] parts = buttonID.replace("zephAgentOffer_", "").split("_");
        Player target = game.getPlayerFromColorOrFaction(parts[0]);
        UnitType unitType = ZephyrionBountyHandler.unitTypeFromName(parts[1]);
        ButtonHelper.deleteMessage(event);
        if (target == null || unitType == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.couldNotFindPlayerResolve").build(game));
            return;
        }
        String ship = unitType.humanReadableName();
        String hunterId = FoWHelper.factionOrColorForButtonId(player);
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : CheckUnitContainmentService.getTilesContainingPlayersUnits(game, target, unitType)) {
            if (tile.getSpaceUnitHolder().getUnitCount(unitType, target.getColor()) > 0) {
                buttons.add(Buttons.red(
                        target.factionButtonChecker() + "zephAgentKill_" + hunterId + "_" + ship.toLowerCase() + "_"
                                + tile.getPosition(),
                        Msg.of("homebrew.zephyrionLeader.destroyIn.button")
                                .with("ship", ship)
                                .with("system", tile.getRepresentationForButtons(game, target))
                                .build(game)));
            }
        }
        if (buttons.isEmpty()) {
            announce(
                    game,
                    player,
                    target,
                    nameFor(game, target, player) + " has no " + ship + " on the game board to destroy.");
            offerStackButtons(game, player, target, unitType);
            return;
        }
        buttons.add(Buttons.gray(
                target.factionButtonChecker() + "zephAgentDecline_" + hunterId + "_" + ship.toLowerCase(),
                "Keep Your Ships"));
        MessageHelper.sendMessageToChannelWithButtons(
                targetChannel(game, target),
                target.getRepresentation() + ", " + nameFor(game, player, target)
                        + " used Rhino the Adventurer, the Zephyrion agent, on your " + ship
                        + " unit space. You may destroy 1 " + ship + " and gain " + (shipCost(target, unitType) + 2)
                        + " trade goods. If you do not, they move or place another bounty token onto that unit space.",
                buttons);
    }

    @ButtonHandler("zephAgentKill_")
    public static void destroyBountiedShip(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String[] parts = buttonID.replace("zephAgentKill_", "").split("_");
        Player hunter = game.getPlayerFromColorOrFaction(parts[0]);
        UnitType unitType = ZephyrionBountyHandler.unitTypeFromName(parts[1]);
        Tile tile = game.getTileByPosition(parts[2]);
        ButtonHelper.deleteMessage(event);
        if (hunter == null || unitType == null || tile == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("homebrew.zephyrionLeader.couldNotResolveShipDestruction")
                            .build(game));
            return;
        }
        UnitKey unitKey = Units.getUnitKey(unitType, player.getColor());
        DestroyUnitService.destroyUnit(event, tile, game, unitKey, 1, tile.getSpaceUnitHolder(), false);
        int tradeGoods = shipCost(player, unitType) + 2;
        player.gainTG(tradeGoods, true);
        ButtonHelperAgents.resolveArtunoCheck(player, tradeGoods);
        announce(
                game,
                hunter,
                player,
                Msg.of("homebrew.zephyrionLeader.destroyed1InAndGainedTrade")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with(
                                "unit",
                                Msg.of("common.unitType.name")
                                        .with("unit", unitType.plainName())
                                        .with("name", unitType.humanReadableName()))
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .with("tradeGoods", tradeGoods)
                        .build(game));
    }

    @ButtonHandler("zephAgentDecline_")
    public static void keepBountiedShips(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String[] parts = buttonID.replace("zephAgentDecline_", "").split("_");
        Player hunter = game.getPlayerFromColorOrFaction(parts[0]);
        UnitType unitType = ZephyrionBountyHandler.unitTypeFromName(parts[1]);
        ButtonHelper.deleteMessage(event);
        if (hunter == null || unitType == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("common.couldNotFindPlayerResolve").build(game));
            return;
        }
        announce(
                game,
                hunter,
                player,
                nameFor(game, player, hunter) + " chose not to destroy a " + unitType.humanReadableName() + ".");
        offerStackButtons(game, hunter, player, unitType);
    }

    private static void offerStackButtons(Game game, Player hunter, Player target, UnitType unitType) {
        String prefix = hunter.factionButtonChecker() + "zephAgentStack_" + FoWHelper.factionOrColorForButtonId(target)
                + "_" + unitType.humanReadableName().toLowerCase() + "_";
        List<Button> buttons = new ArrayList<>();
        if (ZephyrionBountyHandler.totalBountyTokens(game) < 3) {
            buttons.add(Buttons.green(prefix + FROM_REINFORCEMENTS, "Place From Reinforcements"));
        }
        for (ZephyrionBountyHandler.Bounty bounty : ZephyrionBountyHandler.bounties(game)) {
            if (bounty.owner() == target && bounty.unitType() == unitType) continue;
            buttons.add(Buttons.blue(
                    prefix + FoWHelper.factionOrColorForButtonId(bounty.owner()) + "_"
                            + bounty.unitType().humanReadableName().toLowerCase(),
                    "Move From " + bounty.unitType().humanReadableName(),
                    bounty.owner().getFactionEmojiOrColor()));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    hunter.getCorrectChannel(),
                    hunter.getRepresentation() + ", you have no bounty tokens to move or place.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                hunter.getCorrectChannel(),
                hunter.getRepresentation() + ", move or place another bounty token onto "
                        + nameFor(game, target, hunter) + "'s " + unitType.humanReadableName() + " unit space.",
                buttons);
    }

    @ButtonHandler("zephAgentStack_")
    public static void stackBounty(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String[] parts = buttonID.replace("zephAgentStack_", "").split("_");
        Player target = game.getPlayerFromColorOrFaction(parts[0]);
        UnitType unitType = ZephyrionBountyHandler.unitTypeFromName(parts[1]);
        boolean fromReinforcements = FROM_REINFORCEMENTS.equals(parts[2]);
        Player source = fromReinforcements ? null : game.getPlayerFromColorOrFaction(parts[2]);
        UnitType sourceType = fromReinforcements ? null : ZephyrionBountyHandler.unitTypeFromName(parts[3]);
        ButtonHelper.deleteMessage(event);
        if (target == null || unitType == null || (!fromReinforcements && (source == null || sourceType == null))) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.couldNotFindPlayerResolve").build(game));
            return;
        }
        if (fromReinforcements && ZephyrionBountyHandler.totalBountyTokens(game) >= 3) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("homebrew.already3BountiesPlaced").build(game));
            return;
        }
        if (!fromReinforcements) {
            ZephyrionBountyHandler.setBountyTokens(
                    game, source, sourceType, ZephyrionBountyHandler.bountyTokens(game, source, sourceType) - 1);
        }
        int tokens = ZephyrionBountyHandler.bountyTokens(game, target, unitType) + 1;
        ZephyrionBountyHandler.setBountyTokens(game, target, unitType, tokens);
        announce(
                game,
                player,
                target,
                player.getRepresentationNoPing() + (fromReinforcements ? " placed" : " moved")
                        + " another bounty token onto " + nameFor(game, target, player) + "'s "
                        + unitType.humanReadableName() + " unit space, which now has " + tokens + " bounty tokens.");
    }

    private static String nameFor(Game game, Player subject, Player viewer) {
        return FoWHelper.identityOrColorIfCanSeeStats(game, subject, viewer, subject.getRepresentationNoPing());
    }

    private static int shipCost(Player owner, UnitType unitType) {
        UnitModel unit = owner.getUnitByBaseType(unitType.humanReadableName().toLowerCase());
        return unit == null ? 0 : (int) unit.getCost();
    }

    @ButtonHandler("zephAgentRes_")
    public static void zephAgentRes(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("zephAgentRes_", "");
        String faction = buttonID.split("_")[0];
        String unitTypeString = buttonID.split("_")[1].toLowerCase();
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        if (p2 == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.couldNotFindPlayerResolve").build(game));
            return;
        }
        UnitType type = Mapper.getUnitKey(AliasHandler.resolveUnit(unitTypeString), p2.getColorID())
                .unitType();
        List<Tile> validTiles = new ArrayList<>();
        for (Tile tile : CheckUnitContainmentService.getTilesContainingPlayersUnits(game, p2, type)) {
            UnitHolder space = tile.getSpaceUnitHolder();
            if (space.getUnitCount(type, p2.getColor()) > 0 && CommandCounterHelper.hasCC(p2, tile)) {
                validTiles.add(tile);
            }
        }
        if (validTiles.isEmpty()) {
            announce(
                    game,
                    player,
                    p2,
                    p2.getRepresentationNoPing() + " has no " + StringUtils.capitalize(unitTypeString)
                            + " in a system that contains 1 of their command tokens, so nothing is destroyed.");
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (validTiles.size() == 1) {
            zephShipDestroy(
                    "zephShipDestroy_" + faction + "_" + unitTypeString + "_"
                            + validTiles.getFirst().getPosition(),
                    event,
                    game,
                    player);
        } else {
            List<Button> destroyButtons = new ArrayList<>();
            for (Tile tile : validTiles) {
                destroyButtons.add(Buttons.red(
                        p2.factionButtonChecker() + "zephShipDestroy_" + faction + "_" + unitTypeString + "_"
                                + tile.getPosition(),
                        Msg.of("homebrew.zephyrionLeader.in.button")
                                .with("stringUtils", StringUtils.capitalize(unitTypeString))
                                .with("system", tile.getRepresentationForButtons(game, p2))
                                .build(game)));
            }
            MessageHelper.sendMessageToChannelWithButtons(
                    targetChannel(game, p2),
                    p2.getRepresentation() + ", choose which ship to destroy.",
                    destroyButtons);
            ButtonHelper.deleteMessage(event);
        }
    }

    @ButtonHandler("zephShipDestroy_")
    public static void zephShipDestroy(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("zephShipDestroy_", "");
        String[] parts = buttonID.split("_");
        String faction = parts[0];
        String unitTypeString = parts[1];
        String pos = parts[2];

        Player p2 = game.getPlayerFromColorOrFaction(faction);
        Tile tile = game.getTileByPosition(pos);
        if (p2 == null || tile == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("homebrew.zephyrionLeader.couldNotResolveShipDestruction")
                            .build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        UnitKey unitKey = Mapper.getUnitKey(AliasHandler.resolveUnit(unitTypeString), p2.getColorID());
        DestroyUnitService.destroyUnit(event, tile, game, unitKey, 1, tile.getSpaceUnitHolder(), false);
        String destroyed =
                p2.getRepresentationNoPing() + " destroyed 1 " + StringUtils.capitalize(unitTypeString) + " in ";
        if (game.isFowMode()) {
            FoWHelper.notifyPlayerAndAffectedInFog(
                    game,
                    player,
                    destroyed + tile.getRepresentationForButtons(game, player) + ".",
                    p2,
                    destroyed + tile.getRepresentationForButtons(game, p2) + ".");
        } else {
            announce(game, player, p2, destroyed + tile.getRepresentationForButtons(game, p2) + ".");
        }
        payDestroyedShipCost(p2, unitTypeString);

        offerCapacityRemovalButtons(event, game, p2, tile);
        ButtonHelper.deleteMessage(event);
    }

    private static MessageChannel targetChannel(Game game, Player target) {
        return game.isFowMode() ? target.getCorrectChannel() : game.getMainGameChannel();
    }

    private static void announce(Game game, Player actor, Player target, String message) {
        if (!game.isFowMode()) {
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message);
            return;
        }
        FoWHelper.notifyPlayerAndAffectedInFog(game, actor, target, message);
    }

    private static void payDestroyedShipCost(Player p2, String unitTypeString) {
        UnitModel unit = p2.getUnitByBaseType(unitTypeString);
        if (unit == null) {
            return;
        }
        int cost = (int) unit.getCost();
        p2.gainTG(cost, true);
        ButtonHelperAgents.resolveArtunoCheck(p2, cost);
        MessageHelper.sendMessageToChannel(
                p2.getCorrectChannel(),
                p2.getRepresentationNoPing() + " received " + cost + " trade good(s) equal to the ship's cost.");
    }

    static void offerCapacityRemovalButtons(ButtonInteractionEvent event, Game game, Player p2, Tile tile) {
        UnitHolder space = tile.getSpaceUnitHolder();
        List<Button> buttons = new ArrayList<>();

        int fighters = space.getUnitCount(UnitType.Fighter, p2.getColor());
        if (fighters > 0 && !p2.hasFF2Tech()) {
            buttons.add(Buttons.red(
                    p2.factionButtonChecker() + "zephCapRemove_fighter_" + tile.getPosition(),
                    "Remove Fighter (" + fighters + " available)"));
        }

        int infantry = space.getUnitCount(UnitType.Infantry, p2.getColor());
        if (infantry > 0) {
            buttons.add(Buttons.red(
                    p2.factionButtonChecker() + "zephCapRemove_infantry_" + tile.getPosition(),
                    "Remove Infantry (" + infantry + " available)"));
        }

        int mechs = space.getUnitCount(UnitType.Mech, p2.getColor());
        if (mechs > 0) {
            buttons.add(Buttons.red(
                    p2.factionButtonChecker() + "zephCapRemove_mech_" + tile.getPosition(),
                    "Remove Mech (" + mechs + " available)"));
        }

        if (buttons.isEmpty()) {
            return;
        }
        buttons.add(Buttons.DONE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                targetChannel(game, p2),
                p2.getRepresentation() + ", remove units that exceed capacity and gain 1 trade good each.",
                buttons);
    }

    @ButtonHandler("zephCapRemove_")
    public static void zephCapRemove(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("zephCapRemove_", "");
        String unitTypeString = buttonID.split("_")[0];
        String pos = buttonID.split("_")[1];

        Tile tile = game.getTileByPosition(pos);
        if (tile == null) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        UnitKey unitKey = Mapper.getUnitKey(AliasHandler.resolveUnit(unitTypeString), player.getColorID());
        DestroyUnitService.destroyUnit(event, tile, game, unitKey, 1, tile.getSpaceUnitHolder(), false);
        player.gainTG(1, true);
        ButtonHelperAgents.resolveArtunoCheck(player, 1);
        MessageHelper.sendMessageToChannel(
                targetChannel(game, player),
                player.getRepresentationNoPing() + " removed 1 " + StringUtils.capitalize(unitTypeString)
                        + " and gained 1 trade good.");

        UnitHolder space = tile.getSpaceUnitHolder();
        List<Button> buttons = new ArrayList<>();

        int fighters = space.getUnitCount(UnitType.Fighter, player.getColor());
        if (fighters > 0 && !player.hasFF2Tech()) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "zephCapRemove_fighter_" + pos,
                    "Remove Fighter (" + fighters + " available)"));
        }

        int infantry = space.getUnitCount(UnitType.Infantry, player.getColor());
        if (infantry > 0) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "zephCapRemove_infantry_" + pos,
                    "Remove Infantry (" + infantry + " available)"));
        }

        int mechs = space.getUnitCount(UnitType.Mech, player.getColor());
        if (mechs > 0) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "zephCapRemove_mech_" + pos,
                    "Remove Mech (" + mechs + " available)"));
        }

        if (buttons.isEmpty()) {
            ButtonHelper.deleteMessage(event);
        } else {
            buttons.add(Buttons.DONE_DELETE_BUTTONS);
            MessageHelper.editMessageButtons(event, buttons);
        }
    }

    @ButtonHandler("zephHeroRes_")
    public static void resolveZephyrionHero(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("zephHeroRes_", "");
        String unitTypeString = buttonID.split("_")[1].toLowerCase();

        Leader hero = player.getLeader("zephyrionhero").orElse(null);
        if (hero == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + " could not find Monturak Homotol, the Zephyrion hero. Please resolve manually.");
            ButtonHelper.deleteMessage(event);
            return;
        }
        PlayHeroService.removeLeader(game, player, hero);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + " resolved Monturak Homotol, the Zephyrion hero. Monturak Homotol has been purged.");

        if ("flagship".equalsIgnoreCase(unitTypeString) || "warsun".equalsIgnoreCase(unitTypeString)) {
            Integer poIndex = game.addCustomPO("Zephyrion Hero", 1);
            game.scorePublicObjective(player.getUserID(), poIndex);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + " destroyed a " + StringUtils.capitalize(unitTypeString)
                            + " with a bounty token and gained 1 victory point.");
        } else {
            List<Button> buttons = Helper.getTileWithShipsPlaceUnitButtons(player, game, unitTypeString, "place");
            buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation() + ", use the buttons to place " + StringUtils.capitalize(unitTypeString)
                            + "s in systems that contain your ships.",
                    buttons);
        }

        ButtonHelper.deleteMessage(event);
    }
}
