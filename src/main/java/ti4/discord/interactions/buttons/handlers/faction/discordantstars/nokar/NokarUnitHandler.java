package ti4.discord.interactions.buttons.handlers.faction.discordantstars.nokar;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.DiceHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.combat.CombatRollService;
import ti4.service.combat.StartCombatService;
import ti4.service.franken.FrankenUnitService;
import ti4.service.unit.RemoveUnitService.RemovedUnit;

@UtilityClass
public class NokarUnitHandler {
    private record SaberBatch(Player owner, Tile tile, int threshold) {}

    public static void resolveSabers(GenericInteractionCreateEvent event, Game game, List<RemovedUnit> units) {
        Map<SaberBatch, Integer> batches = new LinkedHashMap<>();
        for (RemovedUnit removed : units) {
            if (removed.unitKey().unitType() != UnitType.Destroyer || removed.getTotalRemoved() < 1) continue;
            Player owner = game.getPlayerFromColorOrFaction(removed.unitKey().colorID());
            if (owner == null) continue;
            UnitModel unit = owner.getPriorityUnitByAsyncID(removed.unitKey().asyncID(), removed.uh());
            if (unit == null) continue;
            boolean combined = FrankenUnitService.isDuplicateUnitCombiningEnabled(owner);
            int threshold;
            if ("nokar_destroyer2".equals(unit.getId()) || (combined && owner.ownsUnit("nokar_destroyer2"))) {
                threshold = 7;
            } else if ("nokar_destroyer".equals(unit.getId()) || (combined && owner.ownsUnit("nokar_destroyer"))) {
                threshold = 9;
            } else {
                continue;
            }
            batches.merge(new SaberBatch(owner, removed.tile(), threshold), removed.getTotalRemoved(), Integer::sum);
        }
        for (Map.Entry<SaberBatch, Integer> entry : batches.entrySet()) {
            SaberBatch batch = entry.getKey();
            List<DiceHelper.Die> dice = DiceHelper.rollDice(batch.threshold(), entry.getValue());
            int hits = DiceHelper.countSuccesses(dice);
            String rolls = dice.stream()
                    .map(DiceHelper.Die::getGreenDieIfSuccessOrRedDieIfFailure)
                    .collect(java.util.stream.Collectors.joining(" "));
            MessageChannel channel =
                    game.isFowMode() || event == null ? batch.owner().getCorrectChannel() : event.getMessageChannel();
            MessageHelper.sendMessageToChannel(
                    channel,
                    Msg.of("homebrew.sabre.rolled")
                            .withPlayer(batch.owner(), PlayerForm.REPRESENTATION_NO_PING)
                            .with("count", entry.getValue())
                            .with("version", batch.threshold() == 7 ? "II" : "I")
                            .with("threshold", batch.threshold())
                            .with("rolls", rolls)
                            .with("hits", hits)
                            .build(game));
            if (hits > 0) offerHitAssignment(event, game, batch.owner(), batch.tile(), hits, channel);
        }
    }

    private static void offerHitAssignment(
            GenericInteractionCreateEvent event, Game game, Player owner, Tile tile, int hits, MessageChannel channel) {
        List<Player> opponents = combatOpponents(game, owner, tile);
        if (opponents.size() == 1 && event != null) {
            CombatRollService.sendSpaceAssignHitsButtons(event, game, opponents.getFirst(), tile, hits);
            return;
        }
        if (opponents.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    channel, Msg.of("homebrew.sabre.noOpponent").build(game));
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (Player opponent : opponents) {
            buttons.add(FoWHelper.fogSafeTargetButton(
                    owner.factionButtonChecker() + "nokarSabreAssign_" + tile.getPosition() + "|" + hits + "|"
                            + opponent.getColor(),
                    "red",
                    opponent,
                    owner));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                channel,
                Msg.of("homebrew.sabre.chooseOpponent")
                        .withPlayer(owner, PlayerForm.REPRESENTATION_NO_PING)
                        .build(game),
                buttons);
    }

    private static List<Player> combatOpponents(Game game, Player owner, Tile tile) {
        StartCombatService.CurrentCombat combat = StartCombatService.getCurrentCombat(game);
        if (combat != null
                && combat.factions().contains(owner.getFaction())
                && (combat.tilePosition() == null || tile.getPosition().equals(combat.tilePosition()))) {
            List<Player> opponents = combat.factions().stream()
                    .map(game::getPlayerFromColorOrFaction)
                    .filter(player -> player != null && player != owner)
                    .distinct()
                    .toList();
            if (!opponents.isEmpty()) return opponents;
        }
        return game.getRealPlayersNNeutral().stream()
                .filter(player -> player != owner && !owner.getAllianceMembers().contains(player.getFaction()))
                .filter(player -> FoWHelper.playerHasActualShipsInSystem(player, tile))
                .toList();
    }

    @ButtonHandler("nokarSabreAssign_")
    public static void assign(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("nokarSabreAssign_".length()).split("\\|", 3);
        Tile tile = game.getTileByPosition(parts[0]);
        Player opponent = game.getPlayerFromColorOrFaction(parts[2]);
        if (tile == null || opponent == null || opponent == player) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Msg.of("homebrew.sabre.opponentUnavailable").build(game));
            return;
        }
        CombatRollService.sendSpaceAssignHitsButtons(event, game, opponent, tile, Integer.parseInt(parts[1]));
        ButtonHelper.deleteMessage(event);
    }
}
