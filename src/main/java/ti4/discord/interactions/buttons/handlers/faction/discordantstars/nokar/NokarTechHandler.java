package ti4.discord.interactions.buttons.handlers.faction.discordantstars.nokar;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.Helper;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;
import ti4.service.tech.PlayerTechService;

@UtilityClass
public class NokarTechHandler {
    private static final String SELECT = "nokarLocalProducer_";
    private static final String CONTEXT = "nokarLocalContracts";

    public static Button cardsInfoButton(Player player) {
        return Buttons.gray(
                player.factionButtonChecker() + "nokarLocalStart", "Use Local Contracts", FactionEmojis.nokar);
    }

    @ButtonHandler("nokarLocalStart")
    public static void offer(Game game, Player player, ButtonInteractionEvent event) {
        if (!player.hasTechReady("dsnokay")) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "_Local Contracts_ is not ready.");
            return;
        }
        List<Button> buttons = producerButtons(game, player);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(), "You have no units with PRODUCTION on the board.");
            return;
        }
        NewStuffHelper.sendPaginated(
                player.getCorrectChannel(),
                selectionMessage(player),
                buttons,
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                player.factionButtonChecker() + SELECT);
    }

    private static String selectionMessage(Player player) {
        return player.getRepresentationNoPing()
                + ", choose 1 of your units to use its PRODUCTION with _Local Contracts_.";
    }

    private static List<Button> producerButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            for (UnitHolder holder : tile.getUnitHolders().values()) {
                for (UnitKey key : holder.getUnitKeysForPlayer(player)) {
                    UnitModel unit = player.getPriorityUnitByAsyncID(key.asyncID(), holder);
                    if (!hasProduction(game, player, tile, holder, key, unit)) continue;
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + SELECT + tile.getPosition() + "|" + holder.getName() + "|"
                                    + key.asyncID(),
                            unit.getName() + " in " + tile.getRepresentationForButtons(game, player)
                                    + (holder instanceof Planet ? " — " + holder.getName() : ""),
                            unit.getUnitEmoji()));
                }
            }
        }
        return buttons;
    }

    private static boolean hasProduction(
            Game game, Player player, Tile tile, UnitHolder holder, UnitKey key, UnitModel unit) {
        if (unit == null || (unit.getUnitType() == UnitType.Mech && ButtonHelper.isLawInPlay(game, "articles_war")))
            return false;
        return Helper.getProductionValueOfUnit(player, game, tile, holder, key) > 0
                || unit.getProductionValue() > 0
                || ("iron_mech".equals(unit.getId()) && holder instanceof Planet)
                || (unit.getUnitType() == UnitType.Mech
                        && "space".equals(holder.getName())
                        && game.playerHasLeaderUnlockedOrAlliance(player, "ironcommander"))
                || (unit.getUnitType() == UnitType.Flagship
                        && (player.ownsUnit("ghoti_flagship") || player.ownsUnit("myrr_flagship")));
    }

    @ButtonHandler(SELECT)
    public static void select(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String prefix = player.factionButtonChecker() + SELECT;
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                selectionMessage(player),
                () -> producerButtons(game, player),
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                prefix)) return;
        String selection = buttonID.substring(SELECT.length());
        if (!player.hasTechReady("dsnokay") || findUnit(game, player, selection) == null) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "That unit or _Local Contracts_ is no longer available.");
            return;
        }
        PlayerTechService.exhaustTechAndResolve(event, game, player, "dsnokay_" + selection);
        ButtonHelper.deleteMessage(event);
    }

    private static UnitModel findUnit(Game game, Player player, String selection) {
        String[] parts = selection.split("\\|", 3);
        if (parts.length != 3) return null;
        Tile tile = game.getTileByPosition(parts[0]);
        UnitHolder holder = tile == null ? null : tile.getUnitHolders().get(parts[1]);
        if (holder == null) return null;
        UnitKey key = holder.getUnitKeysForPlayer(player).stream()
                .filter(k -> k.asyncID().equals(parts[2]) && holder.getUnitCount(k) > 0)
                .findFirst()
                .orElse(null);
        UnitModel unit = key == null ? null : player.getPriorityUnitByAsyncID(key.asyncID(), holder);
        return hasProduction(game, player, tile, holder, key, unit) ? unit : null;
    }

    public static void resolve(GenericInteractionCreateEvent event, Game game, Player player, String selection) {
        UnitModel unit = findUnit(game, player, selection);
        if (unit == null) return;
        String[] parts = selection.split("\\|", 3);
        Tile tile = game.getTileByPosition(parts[0]);
        UnitHolder holder = tile.getUnitHolders().get(parts[1]);
        UnitKey key = Mapper.getUnitKey(parts[2], player.getColorID());
        int production = Helper.getProductionValueOfUnit(player, game, tile, holder, key);
        List<Button> buttons = Helper.getPlaceUnitButtons(event, player, game, tile, CONTEXT, "place");
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", use only 1 " + unit.getName() + "'s PRODUCTION ability in "
                        + tile.getRepresentationForButtons(game, player) + " with _Local Contracts_. Its PRODUCTION is "
                        + production + ".",
                buttons);
    }

    public static void finish(
            GenericInteractionCreateEvent event, Game game, Player player, Tile tile, String context) {
        if (!CONTEXT.equalsIgnoreCase(context)) return;
        if (tile == null) return;
        if (CommandCounterHelper.hasCC(player, tile)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + " already has a command token in "
                            + tile.getRepresentationForButtons(game, player) + ".");
            return;
        }
        CommandCounterHelper.addCC(event, player, tile);
        if (CommandCounterHelper.hasCC(player, tile)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + " placed a command token in "
                            + tile.getRepresentationForButtons(game, player) + " using _Local Contracts_.");
        }
    }
}
