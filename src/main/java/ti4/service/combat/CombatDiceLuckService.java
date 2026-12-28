package ti4.service.combat;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.apache.commons.lang3.StringUtils;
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

    public static final String BUTTON_PREFIX = "combatDiceLuck_";

    private static final String TALLY_PREFIX = "combatDiceLuck_";
    private static final String ACTIVATION_PREFIX = "combatDiceLuckActivation_";
    private static final String LAST_ROUND_PREFIX = "combatDiceLuckLastRound_";
    private static final String ENTRY_SEPARATOR = ";";
    private static final String FIELD_SEPARATOR = ",";
    private static final int DIE_FACES = 10;

    private record Engagement(String position, String activation) {

        static Engagement current(Game game, String position) {
            String lastActivation = game.getStoredValue(ACTIVATION_PREFIX + position);
            boolean isActiveSystem = position.equals(game.getCurrentActiveSystem());
            return new Engagement(
                    position, isActiveSystem || lastActivation.isEmpty() ? currentActivation(game) : lastActivation);
        }

        static Engagement decode(String encoded) {
            String[] fields = encoded.split("_", 2);
            return new Engagement(fields[0], fields[1]);
        }

        String encode() {
            return position + "_" + activation;
        }

        Engagement remember(Game game) {
            game.setStoredValue(ACTIVATION_PREFIX + position, activation);
            return this;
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

    public static String buttonId(Game game, String position) {
        return BUTTON_PREFIX + Engagement.current(game, position).encode();
    }

    public static void onCombatStart(Game game, Tile tile) {
        new Engagement(tile.getPosition(), currentActivation(game)).remember(game);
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
        Engagement engagement = Engagement.current(game, tile.getPosition()).remember(game);
        String holderName = rolledHolderName(game, player, unitHolder, rollType);
        addDice(game, player, engagement, holderName, rolledDice);
        if (rollType == CombatRollType.combatround) {
            game.setStoredValue(
                    LAST_ROUND_PREFIX + player.getFaction(), holderName + FIELD_SEPARATOR + engagement.encode());
        }
    }

    public static void recordSpaceDice(Game game, Player player, String position, List<Die> rolledDice) {
        if (StringUtils.isBlank(position)) return;
        addDice(game, player, Engagement.current(game, position).remember(game), Constants.SPACE, rolledDice);
    }

    public static void recordRerollOfLastCombatRound(Game game, Player player, List<Die> rolledDice) {
        String[] lastRound =
                game.getStoredValue(LAST_ROUND_PREFIX + player.getFaction()).split(FIELD_SEPARATOR);
        if (lastRound.length != 2) return;
        addDice(game, player, Engagement.decode(lastRound[1]), lastRound[0], rolledDice);
    }

    public static void recordRollForDestroyedUnit(
            Game game, Player player, UnitModel destroyedUnit, List<Die> rolledDice) {
        if (destroyedUnit.getIsShip()) {
            recordSpaceDice(game, player, game.getActiveSystem(), rolledDice);
        } else {
            recordRerollOfLastCombatRound(game, player, rolledDice);
        }
    }

    private static String currentActivation(Game game) {
        Player activePlayer = game.getActivePlayer();
        String turn = activePlayer == null ? "" : activePlayer.getInRoundTurnCount() + "-" + activePlayer.getColor();
        return game.getActivationCount() + "-" + game.getRound() + "-" + turn;
    }

    private static String rolledHolderName(Game game, Player player, UnitHolder unitHolder, CombatRollType rollType) {
        String bombardedPlanet = game.getStoredValue("bombardmentTarget" + player.getFaction());
        boolean firesAtStoredTarget =
                rollType == CombatRollType.bombardment && !(unitHolder instanceof Planet) && !bombardedPlanet.isEmpty();
        return firesAtStoredTarget ? bombardedPlanet : unitHolder.getName();
    }

    private static void addDice(
            Game game, Player player, Engagement engagement, String holderName, List<Die> rolledDice) {
        if (rolledDice.isEmpty()) return;
        Map<TallyKey, DiceTally> tallies = load(game, engagement);
        tallies.merge(new TallyKey(holderName, player.getFaction()), DiceTally.of(rolledDice), DiceTally::plus);
        game.setStoredValue(TALLY_PREFIX + engagement.encode(), serialize(tallies));
    }

    public static String summarize(Game game, Player viewer, String buttonId) {
        Engagement engagement = Engagement.decode(buttonId.substring(BUTTON_PREFIX.length()));
        Map<String, Map<Player, DiceTally>> talliesByHolder = new LinkedHashMap<>();
        load(game, engagement).forEach((key, tally) -> {
            Player player = game.getPlayerFromColorOrFaction(key.faction());
            if (player == null || !canSeeDiceOf(game, viewer, player)) return;
            talliesByHolder
                    .computeIfAbsent(key.holderName(), _ -> new LinkedHashMap<>())
                    .put(player, tally);
        });
        Stream<String> sections = talliesByHolder.isEmpty()
                ? Stream.of(Msg.of("combat.diceLuck.noDice").build(game))
                : talliesByHolder.entrySet().stream()
                        .map(entry -> combatSection(game, entry.getKey(), entry.getValue()));
        Stream<String> fogNote =
                game.isFowMode() ? Stream.of(Msg.of("combat.diceLuck.fogNote").build(game)) : Stream.empty();
        return Stream.concat(sections, fogNote).collect(Collectors.joining("\n"));
    }

    private static boolean canSeeDiceOf(Game game, Player viewer, Player roller) {
        return !game.isFowMode() || viewer == roller;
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

    private static Map<TallyKey, DiceTally> load(Game game, Engagement engagement) {
        Map<TallyKey, DiceTally> tallies = new LinkedHashMap<>();
        for (String entry :
                game.getStoredValue(TALLY_PREFIX + engagement.encode()).split(ENTRY_SEPARATOR)) {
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
