package ti4.discord.interactions.buttons.handlers.faction.discordantstars.cheiran;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.MycoharmoniesHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitKey;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;
import ti4.service.tech.PlayerTechService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
public class CheiranTechHandler {
    private static final String USE = "cheiranBroodUse_";
    private static final String SHIP = "cheiranBroodShip_";
    private static final String REMOVE = "cheiranBroodRemove_";

    public static void offerBroodPod(Game game, Player activatingPlayer, Tile tile) {
        for (Player owner : game.getRealPlayers()) {
            if (owner == activatingPlayer
                    || !owner.hasTechReady("dscheir")
                    || !tile.containsPlayersUnitsWithModelCondition(owner, UnitModel::getIsStructure)) continue;
            MessageHelper.sendMessageToChannelWithButtons(
                    owner.getCorrectChannel(),
                    owner.getRepresentation() + ", a system containing your structures was activated. "
                            + "You may exhaust _Brood Pod_ to produce 1 ship in " + tile.getRepresentation() + ".",
                    List.of(
                            Buttons.green(
                                    owner.factionButtonChecker() + USE + tile.getPosition(),
                                    "Exhaust Brood Pod",
                                    FactionEmojis.cheiran),
                            Buttons.DECLINE_DELETE_BUTTONS));
        }
    }

    @ButtonHandler(USE)
    public static void useBroodPod(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.substring(USE.length());
        if (!player.hasTechReady("dscheir") || game.getTileByPosition(pos) == null) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), "_Brood Pod_ is no longer available.");
            return;
        }
        PlayerTechService.exhaustTechAndResolve(event, game, player, "dscheir_" + pos);
        ButtonHelper.deleteMessage(event);
    }

    public static void chooseShip(Game game, Player player, String pos) {
        List<Button> buttons = new ArrayList<>();
        Set<String> types = new HashSet<>();
        for (UnitModel unit : player.getUnitModels()) {
            if (unit.getIsShip() && types.add(unit.getAsyncId())) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + SHIP + pos + "|" + unit.getAsyncId(),
                        "Produce " + unit.getName(),
                        unit.getUnitEmoji()));
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose 1 ship to produce with _Brood Pod_.",
                buttons);
    }

    @ButtonHandler(SHIP)
    public static void produceShip(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(SHIP.length()).split("\\|", 2);
        Tile tile = parts.length == 2 ? game.getTileByPosition(parts[0]) : null;
        UnitModel ship = tile == null
                ? null
                : player.getUnitsByAsyncID(parts[1]).stream()
                        .filter(UnitModel::getIsShip)
                        .findFirst()
                        .orElse(null);
        if (ship == null) return;
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 " + parts[1]);
        player.resetSpentThings();
        player.resetProducedUnits();
        player.setProducedUnit(parts[1] + "_" + tile.getPosition() + "_space", 1);
        List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "res");
        if (player.hasTech("resarby")) buttons.add(MycoharmoniesHandler.paymentButton(player));
        for (UnitHolder holder : tile.getUnitHolders().values()) {
            for (UnitKey key : holder.getUnitKeys()) {
                UnitModel unit = player.unitBelongsToPlayer(key) ? player.getUnitFromUnitKey(key) : null;
                if (unit == null || !unit.getIsStructure() || holder.getUnitCount(key) < 1) continue;
                buttons.add(Buttons.red(
                        player.factionButtonChecker() + REMOVE + tile.getPosition() + "|" + holder.getName() + "|"
                                + key.asyncID(),
                        "Remove 1 " + unit.getName() + " (" + holder.getName() + ")",
                        unit.getUnitEmoji()));
            }
        }
        buttons.add(Buttons.DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " produced 1 " + ship.getName() + " in " + tile.getRepresentation()
                        + " with _Brood Pod_. " + Helper.buildProducedUnitsMessage(player, game));
        MessageHelper.sendSpendSummaryToChannelWithButtons(
                player.getCorrectChannel(), Helper.buildSpentThingsMessage(player, game, "res"), buttons);
    }

    @ButtonHandler(REMOVE)
    public static void removeStructure(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(REMOVE.length()).split("\\|", 3);
        Tile tile = parts.length == 3 ? game.getTileByPosition(parts[0]) : null;
        UnitHolder holder = tile == null ? null : tile.getUnitHolders().get(parts[1]);
        if (holder == null) return;
        for (UnitKey key : holder.getUnitKeys()) {
            UnitModel unit = player.unitBelongsToPlayer(key) ? player.getUnitFromUnitKey(key) : null;
            if (!key.asyncID().equals(parts[2])
                    || unit == null
                    || !unit.getIsStructure()
                    || holder.getUnitCount(key) < 1) continue;
            RemoveUnitService.removeUnit(event, tile, game, player, holder, key.unitType(), 1);
            player.increaseSpentThingCount("broodpod", 1);
            event.getMessage()
                    .editMessage(Helper.buildSpentThingsMessage(player, game, "res"))
                    .queue(ignored -> ButtonHelper.deleteTheOneButton(event), BotLogger::catchRestError);
            return;
        }
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), "That structure is no longer available.");
    }
}
