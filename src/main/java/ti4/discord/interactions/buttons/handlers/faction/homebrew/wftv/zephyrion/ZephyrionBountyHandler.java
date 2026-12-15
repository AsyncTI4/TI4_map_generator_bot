package ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.zephyrion;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.FoWHelper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class ZephyrionBountyHandler {

    public static void offerBountyButtons(Game game, Player player) {
        offerBountyButtons(game, player, true);
    }

    public static void offerBountyButtons(Game game, Player player, boolean showRemove) {
        List<String> currentBounties = getBountiesForPlayer(game);
        List<String> bountyLabels = getBountyLabels(game);

        String msg = player.getRepresentationUnfogged()
                + ", please choose which player's ships you wish to place a bounty on"
                + (showRemove ? ", or which bounty you want to remove" : "")
                + ". You may have up to 3 bounties at a time.";
        if (!currentBounties.isEmpty()) {
            msg += "\nYou currently have the following bounties: " + String.join(", ", bountyLabels) + ".";
        } else {
            msg += " You currently have no bounties.";
        }

        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayersExcludingThis(player)) {
            String id = player.factionButtonChecker() + "bountyPickPlayer_" + FoWHelper.factionOrColorForButtonId(p2);
            if (game.isFowMode()) {
                buttons.add(Buttons.green(id, p2.getColor(), p2.getFactionEmojiOrColor()));
            } else {
                buttons.add(Buttons.green(id, p2.getFactionModel().getShortName(), p2.getFactionEmoji()));
            }
        }
        if (showRemove) {
            for (int i = 0; i < currentBounties.size(); i++) {
                String bounty = currentBounties.get(i);
                String faction = bounty.split(" ")[0].toLowerCase();
                String ship = bounty.split(" ")[1].toLowerCase();
                buttons.add(Buttons.blue(
                        player.factionButtonChecker() + "removeBounty_" + bountyTargetForButtonId(game, faction) + "_"
                                + ship,
                        "Remove: " + bountyLabels.get(i)));
            }
        }
        buttons.add(Buttons.red(player.factionButtonChecker() + "deleteButtons", "Delete These Buttons"));
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
    }

    private static String bountyTargetForButtonId(Game game, String faction) {
        Player target = game.getPlayerFromColorOrFaction(faction);
        return target == null ? faction : FoWHelper.factionOrColorForButtonId(target);
    }

    public static List<String> getBountiesForPlayer(Game game) {
        return bounties(game, player -> StringUtils.capitalize(player.getFaction()));
    }

    public static List<String> getBountyLabels(Game game) {
        return bounties(
                game,
                player -> game.isFowMode()
                        ? player.getFactionNameOrColor()
                        : StringUtils.capitalize(player.getFaction()));
    }

    private static List<String> bounties(Game game, Function<Player, String> ownerName) {
        List<String> bounties = new ArrayList<>();
        for (Player player : game.getRealPlayers()) {
            for (UnitType unitType : UnitType.values()) {
                String humanReadableName = unitType.humanReadableName();
                String storedValue =
                        game.getStoredValue("bounties" + player.getFaction() + humanReadableName.toLowerCase());
                if (!storedValue.isEmpty()) {
                    bounties.add(ownerName.apply(player) + " " + humanReadableName);
                }
            }
        }
        return bounties;
    }

    public static boolean hasBountyOnAnyUnit(Game game, Player owner, Collection<UnitModel> units) {
        if (owner == null) {
            return false;
        }
        return units.stream().anyMatch(unit -> hasBounty(game, owner, unit.getUnitType()));
    }

    public static boolean hasBounty(Game game, Player owner, UnitType unitType) {
        if (owner == null || unitType == null || owner.getFaction() == null) {
            return false;
        }
        return !game.getStoredValue(bountyKey(owner, unitType)).isEmpty();
    }

    private static String bountyKey(Player owner, UnitType unitType) {
        return "bounties" + owner.getFaction() + unitType.humanReadableName().toLowerCase();
    }

    @ButtonHandler("bountyPickPlayer_")
    static void bountyPickPlayer(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("bountyPickPlayer_", "");
        Player p2 = game.getPlayerFromColorOrFaction(buttonID);
        if (p2 == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean().build(Msg.of("common.game.playerManual"), Lang.of(game)));
            return;
        }
        String msg = player.getRepresentationUnfogged()
                + ", please choose which type of ship you wish to place a bounty on for "
                + p2.getRepresentationNoPing() + ".";
        Set<UnitType> allowedUnits = Set.of(
                UnitType.Destroyer,
                UnitType.Cruiser,
                UnitType.Carrier,
                UnitType.Dreadnought,
                UnitType.Flagship,
                UnitType.Warsun);
        List<Button> buttons = new ArrayList<>();

        for (UnitType unitType : allowedUnits) {
            String humanReadableName = unitType.humanReadableName();
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "bountyPickShip_" + FoWHelper.factionOrColorForButtonId(p2) + "_"
                            + humanReadableName.toLowerCase(),
                    humanReadableName,
                    unitType.getUnitTypeEmoji()));
        }
        buttons.add(Buttons.red(player.factionButtonChecker() + "deleteButtons", "Delete These Buttons"));
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
    }

    @ButtonHandler("bountyPickShip_")
    static void bountyPickShip(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("bountyPickShip_", "");
        String colorPlayer = buttonID.split("_")[0];
        String unitTypeString = buttonID.split("_")[1];
        Player p2 = game.getPlayerFromColorOrFaction(colorPlayer);
        if (p2 == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean().build(Msg.of("common.game.playerManual"), Lang.of(game)));
            return;
        }

        if (getBountiesForPlayer(game).size() >= 3) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), Texts.getBean().build(Msg.of("common.game.bounties"), Lang.of(game)));
            return;
        }
        game.setStoredValue("bounties" + p2.getFaction() + unitTypeString, unitTypeString);
        String msg = player.getRepresentationUnfogged() + " placed a bounty on a "
                + StringUtils.capitalize(unitTypeString) + " belonging to " + p2.getRepresentationNoPing() + ".";
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        ButtonHelper.deleteTheOneButton(event);
    }

    @ButtonHandler("removeBounty_")
    static void removeBounty(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("removeBounty_", "");
        String faction = buttonID.split("_")[0];
        String unitTypeString = buttonID.split("_")[1].toLowerCase();
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        if (p2 == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean().build(Msg.of("common.game.playerManual"), Lang.of(game)));
            return;
        }
        game.removeStoredValue("bounties" + p2.getFaction() + unitTypeString);
        String msg = player.getRepresentationUnfogged() + " removed the bounty on a "
                + StringUtils.capitalize(unitTypeString) + " belonging to " + p2.getRepresentationNoPing() + ".";
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        ButtonHelper.deleteTheOneButton(event);
    }

    public static void claimBounty(Game game, Player bountyHolder, Player victim, UnitType unitType, boolean combat) {
        String ship = unitType.humanReadableName();
        String unitTypeString = ship.toLowerCase();
        String faction = victim.getFaction();

        game.removeStoredValue("bounties" + faction + unitTypeString);
        bountyHolder.gainTG(3, true);
        ButtonHelperAgents.resolveArtunoCheck(bountyHolder, 3);
        MessageHelper.sendMessageToChannel(
                bountyHolder.getCorrectChannel(),
                bountyHolder.getRepresentation() + " claimed a bounty and so gained 3 trade goods."
                        + " The bounty claimed was on a " + StringUtils.capitalize(ship)
                        + " belonging to " + victim.getRepresentationNoPing() + ".");
        if (combat && bountyHolder.hasLeaderUnlocked("zephyrionhero")) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.gray(
                    bountyHolder.factionButtonChecker() + "zephHeroRes_" + FoWHelper.factionOrColorForButtonId(victim)
                            + "_" + unitTypeString,
                    StringUtils.capitalize(ship),
                    FactionEmojis.zephyrion));
            buttons.add(Buttons.DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(
                    bountyHolder.getCardsInfoThread(),
                    bountyHolder.getRepresentation() + ", you may use Monturak Homotol, the Zephyrion hero.",
                    buttons);
        }
    }
}
