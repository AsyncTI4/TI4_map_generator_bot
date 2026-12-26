package ti4.service.combat;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Constants;
import ti4.helpers.DiceHelper;
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.Helper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.model.UnitModel;

@UtilityClass
public class CombatDiceLuckService {

    public static final String BUTTON_ID = "combatDiceLuck";

    private static final String STORED_VALUE_PREFIX = "combatDiceLuck";
    private static final String LAST_ROLLED_COMBAT_PREFIX = "combatDiceLuckLastRolled";
    private static final String SPACE_COMBAT_PREFIX = "combatDiceLuckSpaceCombat";
    private static final String ENTRY_SEPARATOR = ";";
    private static final String FIELD_SEPARATOR = ",";
    private static final int DIE_FACES = 10;

    private record Combat(String threadId, String position, String holderName) {

        static Combat parse(String storedValue) {
            String[] fields = storedValue.split(FIELD_SEPARATOR);
            return fields.length == 3 ? new Combat(fields[0], fields[1], fields[2]) : null;
        }

        String serialize() {
            return String.join(FIELD_SEPARATOR, threadId, position, holderName);
        }

        boolean isInSpace() {
            return Constants.SPACE.equals(holderName);
        }
    }

    private record TallyKey(String holderName, String faction) {}

    private record DiceTally(int dice, int hits, int expectedHitsTimes10) {

        static DiceTally of(List<Die> rolledDice) {
            int expectedHitsTimes10 = rolledDice.stream()
                    .mapToInt(CombatDiceLuckService::hittingFaces)
                    .sum();
            return new DiceTally(rolledDice.size(), DiceHelper.countSuccesses(rolledDice), expectedHitsTimes10);
        }

        DiceTally plus(DiceTally other) {
            return new DiceTally(dice + other.dice, hits + other.hits, expectedHitsTimes10 + other.expectedHitsTimes10);
        }

        int luckTimes10() {
            return hits * 10 - expectedHitsTimes10;
        }
    }

    public static void startSpaceCombat(Game game, Player player, Tile tile, MessageChannel thread) {
        Combat combat = new Combat(thread.getId(), tile.getPosition(), Constants.SPACE);
        game.setStoredValue(SPACE_COMBAT_PREFIX + player.getFaction(), combat.serialize());
    }

    public static void recordRoll(
            Game game,
            Player player,
            @Nullable GenericInteractionCreateEvent event,
            Tile tile,
            UnitHolder unitHolder,
            CombatRollType rollType,
            List<Die> rolledDice) {
        if (event == null || rolledDice.isEmpty()) return;
        Combat combat = combatInThread(event, tile, rolledHolderName(game, player, unitHolder, rollType));
        if (rollType == CombatRollType.combatround) rememberLastRolledCombat(game, player, combat);
        if (combat != null) addDice(game, player, combat, rolledDice);
    }

    public static void recordRerollOfLastCombatRound(Game game, Player player, List<Die> rolledDice) {
        Combat combat = Combat.parse(game.getStoredValue(LAST_ROLLED_COMBAT_PREFIX + player.getFaction()));
        if (combat != null) addDice(game, player, combat, rolledDice);
    }

    public static void recordRollForDestroyedUnit(
            Game game, Player player, UnitModel destroyedUnit, List<Die> rolledDice) {
        boolean destroyedInSpace = destroyedUnit.getIsShip();
        Stream.of(SPACE_COMBAT_PREFIX, LAST_ROLLED_COMBAT_PREFIX)
                .map(prefix -> Combat.parse(game.getStoredValue(prefix + player.getFaction())))
                .filter(Objects::nonNull)
                .filter(combat -> combat.position().equals(game.getActiveSystem()))
                .filter(combat -> combat.isInSpace() == destroyedInSpace)
                .findFirst()
                .ifPresent(combat -> addDice(game, player, combat, rolledDice));
    }

    @Nullable
    private static Combat combatInThread(GenericInteractionCreateEvent event, Tile tile, String holderName) {
        MessageChannel channel = event.getMessageChannel();
        if (channel == null || channel.getType() == null || !channel.getType().isThread()) return null;
        return new Combat(channel.getId(), tile.getPosition(), holderName);
    }

    private static String rolledHolderName(Game game, Player player, UnitHolder unitHolder, CombatRollType rollType) {
        String bombardedPlanet = game.getStoredValue("bombardmentTarget" + player.getFaction());
        boolean firesAtStoredTarget =
                rollType == CombatRollType.bombardment && !(unitHolder instanceof Planet) && !bombardedPlanet.isEmpty();
        return firesAtStoredTarget ? bombardedPlanet : unitHolder.getName();
    }

    private static void rememberLastRolledCombat(Game game, Player player, @Nullable Combat combat) {
        String key = LAST_ROLLED_COMBAT_PREFIX + player.getFaction();
        if (combat == null) {
            game.removeStoredValue(key);
        } else {
            game.setStoredValue(key, combat.serialize());
        }
    }

    private static void addDice(Game game, Player player, Combat combat, List<Die> rolledDice) {
        if (rolledDice.isEmpty()) return;
        Map<TallyKey, DiceTally> tallies = load(game, combat.threadId());
        tallies.merge(
                new TallyKey(combat.holderName(), player.getFaction()), DiceTally.of(rolledDice), DiceTally::plus);
        game.setStoredValue(STORED_VALUE_PREFIX + combat.threadId(), serialize(tallies));
    }

    public static String summarize(Game game, MessageChannel channel) {
        Map<String, Map<Player, DiceTally>> talliesByHolder = new LinkedHashMap<>();
        load(game, channel.getId()).forEach((key, tally) -> {
            Player player = game.getPlayerFromColorOrFaction(key.faction());
            if (player == null) return;
            talliesByHolder
                    .computeIfAbsent(key.holderName(), _ -> new LinkedHashMap<>())
                    .put(player, tally);
        });
        if (talliesByHolder.isEmpty()) return Msg.of("combat.diceLuck.noDice").build(game);
        return talliesByHolder.entrySet().stream()
                .map(entry -> combatSection(game, entry.getKey(), entry.getValue()))
                .collect(Collectors.joining("\n"));
    }

    private static String combatSection(Game game, String holderName, Map<Player, DiceTally> tallies) {
        boolean inSpace = Constants.SPACE.equals(holderName);
        String planet = inSpace ? "" : Helper.getPlanetRepresentationNoResInf(holderName, game);
        String title = Msg.of("combat.diceLuck.title")
                .with("inSpace", Arg.yesNo(inSpace))
                .with("planet", Arg.raw(planet))
                .build(game);
        String lines = tallies.entrySet().stream()
                .sorted(Comparator.comparingInt(entry -> -entry.getValue().luckTimes10()))
                .map(entry -> playerLine(game, entry.getKey(), entry.getValue()))
                .collect(Collectors.joining("\n"));
        return title + "\n" + lines;
    }

    private static String playerLine(Game game, Player player, DiceTally tally) {
        return Msg.of("combat.diceLuck.playerLine")
                .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                .with("hits", Arg.count(tally.hits()))
                .with("dice", Arg.count(tally.dice()))
                .with("expected", Arg.raw(oneDecimal("%.1f", tally.expectedHitsTimes10())))
                .with("luck", Arg.raw(oneDecimal("%+.1f", tally.luckTimes10())))
                .build(game);
    }

    private static String oneDecimal(String format, int timesTen) {
        return String.format(Locale.ROOT, format, timesTen / 10.0);
    }

    private static int hittingFaces(Die die) {
        return Math.clamp(DIE_FACES + 1 - die.getThreshold(), 0, DIE_FACES);
    }

    private static Map<TallyKey, DiceTally> load(Game game, String threadId) {
        Map<TallyKey, DiceTally> tallies = new LinkedHashMap<>();
        for (String entry : game.getStoredValue(STORED_VALUE_PREFIX + threadId).split(ENTRY_SEPARATOR)) {
            String[] fields = entry.split(FIELD_SEPARATOR);
            if (fields.length != 5) continue;
            DiceTally tally = new DiceTally(
                    Integer.parseInt(fields[2]), Integer.parseInt(fields[3]), Integer.parseInt(fields[4]));
            tallies.merge(new TallyKey(fields[0], fields[1]), tally, DiceTally::plus);
        }
        return tallies;
    }

    private static String serialize(Map<TallyKey, DiceTally> tallies) {
        return tallies.entrySet().stream()
                .map(entry -> String.join(
                        FIELD_SEPARATOR,
                        entry.getKey().holderName(),
                        entry.getKey().faction(),
                        String.valueOf(entry.getValue().dice()),
                        String.valueOf(entry.getValue().hits()),
                        String.valueOf(entry.getValue().expectedHitsTimes10())))
                .collect(Collectors.joining(ENTRY_SEPARATOR));
    }
}
