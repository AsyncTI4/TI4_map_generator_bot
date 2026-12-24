package ti4.discord.interactions.buttons.handlers.faction.discordantstars.mykomentori;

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
import ti4.helpers.DiceHelper;
import ti4.helpers.DiceHelper.Die;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.service.combat.CombatRollService;
import ti4.service.emoji.FactionEmojis;
import ti4.service.tech.PlayerTechService;

@UtilityClass
public class MykomentoriTechHandler {
    private static final String PREFIX = "mykoPsychoactive_";
    private static final String INDEX = "mykoPsychoactivePending_";

    public record RolledUnit(UnitModel unit, List<Die> dice) {}

    public static void collect(List<RolledUnit> units, UnitModel model, int count, int dicePerUnit, List<Die> dice) {
        if (count < 1) return;
        int nativeDice = Math.min(dice.size(), count * dicePerUnit);
        for (int i = 0; i < count; i++) {
            List<Die> unitDice = new ArrayList<>();
            for (int n = i * dicePerUnit; n < Math.min(nativeDice, (i + 1) * dicePerUnit); n++)
                unitDice.add(dice.get(n));
            for (int n = nativeDice + i; n < dice.size(); n += count) unitDice.add(dice.get(n));
            if (!unitDice.isEmpty()) units.add(new RolledUnit(model, unitDice));
        }
    }

    public static void replaceDie(List<RolledUnit> units, Die original, Die replacement) {
        for (RolledUnit unit : units) {
            int index = unit.dice().indexOf(original);
            if (index >= 0) {
                unit.dice().set(index, replacement);
                return;
            }
        }
    }

    public static void recordAdditionalHits(List<Die> tracked, List<Die> original, List<Die> rerolls) {
        int next = 0;
        for (Die die : original) {
            if (die.getResult() != 1) continue;
            Die reroll = rerolls.get(next++);
            int index = tracked.indexOf(die);
            if (index >= 0 && reroll.isSuccess()) tracked.set(index, reroll);
        }
    }

    public static void replaceFirstMiss(List<RolledUnit> units, UnitModel model, Die replacement) {
        for (RolledUnit unit : units) {
            if (!unit.unit().getId().equals(model.getId())) continue;
            for (Die die : unit.dice()) {
                if (!die.isSuccess()) {
                    replaceDie(units, die, replacement);
                    return;
                }
            }
        }
    }

    public static void prepare(
            GenericInteractionCreateEvent event,
            Game game,
            Player roller,
            Player owner,
            Tile tile,
            UnitHolder holder,
            List<RolledUnit> units) {
        if (owner == null || owner == roller || !owner.hasTechReady("dsmykog")) return;
        List<RolledUnit> missed = units.stream()
                .filter(unit -> unit.dice().stream().noneMatch(Die::isSuccess))
                .toList();
        if (missed.isEmpty()) return;
        String id = event.getId();
        StringBuilder data = new StringBuilder(roller.getColor())
                .append('|')
                .append(tile.getPosition())
                .append('|')
                .append(holder.getName());
        for (RolledUnit unit : missed) {
            data.append(';').append(unit.unit().getId());
            for (Die die : unit.dice()) data.append(',').append(die.getThreshold());
        }
        game.setStoredValue(PREFIX + id, data.toString());
        String indexKey = INDEX + owner.getColor();
        game.setStoredValue(indexKey, game.getStoredValue(indexKey) + "|" + id);
    }

    public static void offer(GenericInteractionCreateEvent event, Game game, Player owner) {
        if (owner == null || game.getStoredValue(PREFIX + event.getId()).isEmpty()) return;
        String id = event.getId();
        List<Button> buttons = List.of(
                Buttons.green(
                        owner.factionButtonChecker() + "mykoUse_" + id,
                        "Use Psychoactive Armaments",
                        FactionEmojis.mykomentori),
                Buttons.red(owner.factionButtonChecker() + "mykoDecline_" + id, "Decline"));
        MessageHelper.sendMessageToChannelWithButtons(
                game.isFowMode() ? owner.getCorrectChannel() : event.getMessageChannel(),
                owner.getRepresentationNoPing()
                        + ", your opponent has units that produced no hits. You may exhaust _Psychoactive Armaments_ to reroll those units' combat rolls and produce any hits against them.",
                buttons);
    }

    @ButtonHandler("mykoUse_")
    public static void use(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String id = buttonID.substring("mykoUse_".length());
        if (!player.hasTechReady("dsmykog") || game.getStoredValue(PREFIX + id).isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "_Psychoactive Armaments_ or that roll is no longer available.");
            return;
        }
        PlayerTechService.exhaustTechAndResolve(event, game, player, "dsmykog_" + id);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("mykoDecline_")
    public static void decline(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        remove(game, player, buttonID.substring("mykoDecline_".length()));
        ButtonHelper.deleteMessage(event);
    }

    public static void resolve(GenericInteractionCreateEvent event, Game game, Player player, String id) {
        String data = game.getStoredValue(PREFIX + id);
        if (data.isEmpty()) return;
        remove(game, player, id);
        String[] groups = data.split(";");
        String[] context = groups[0].split("\\|");
        Player target = game.getPlayerFromColorOrFaction(context[0]);
        Tile tile = game.getTileByPosition(context[1]);
        if (target == null || tile == null) return;
        UnitHolder holder = tile.getUnitHolders().get(context[2]);
        if (holder == null) return;
        StringBuilder message = new StringBuilder("_Psychoactive Armaments_ rerolls:\n");
        int hits = 0;
        for (int i = 1; i < groups.length; i++) {
            String[] values = groups[i].split(",");
            UnitModel unit = Mapper.getUnit(values[0]);
            if (unit == null) {
                unit = target.getUnitModels().stream()
                        .filter(model -> model.getName().equals(values[0]))
                        .findFirst()
                        .orElse(null);
            }
            message.append("> ");
            if (unit != null) message.append(unit.getUnitEmoji()).append(" ");
            message.append(unit == null ? values[0] : unit.getName()).append(": ");
            for (int j = 1; j < values.length; j++) {
                Die die = DiceHelper.rollDice(Integer.parseInt(values[j]), 1).getFirst();
                message.append(die.getGreenDieIfSuccessOrRedDieIfFailure());
                if (die.isSuccess()) hits++;
            }
            message.append('\n');
        }
        message.append("Produced ").append(hits).append(hits == 1 ? " hit." : " hits.");
        var channel = game.isFowMode() ? target.getCorrectChannel() : event.getMessageChannel();
        MessageHelper.sendMessageToChannel(channel, message.toString());
        if (game.isFowMode() && player != target) {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message.toString());
        }
        if (hits > 0) {
            if (holder instanceof Planet planet) {
                CombatRollService.sendGroundCombatHitAssignment(
                        game, player, target, tile, planet, hits, event, "Psychoactive Armaments", channel);
            } else {
                CombatRollService.sendSpaceAssignHitsButtons(event, game, target, tile, hits, channel);
            }
        }
    }

    private static void remove(Game game, Player owner, String id) {
        game.removeStoredValue(PREFIX + id);
        String indexKey = INDEX + owner.getColor();
        game.setStoredValue(indexKey, game.getStoredValue(indexKey).replace("|" + id, ""));
    }

    public static void clear(Game game) {
        for (Player player : game.getRealPlayersNDummies()) {
            String key = INDEX + player.getColor();
            for (String id : game.getStoredValue(key).split("\\|")) {
                if (!id.isEmpty()) game.removeStoredValue(PREFIX + id);
            }
            game.removeStoredValue(key);
        }
    }
}
