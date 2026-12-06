package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.DiceHelper.Die;
import ti4.model.CombatModifierModel;
import ti4.model.Mapper;
import ti4.model.NamedCombatModifierModel;
import ti4.model.UnitModel;
import ti4.service.combat.CombatRollType;
import ti4.service.emoji.MiscEmojis;
import ti4.testUtils.BaseTi4Test;

/**
 * Byte-identity oracle for the combat roll texts moved to combat.roll.* keys. {@link Legacy} is the string-building
 * code CombatMessageHelper had before the move, copied verbatim; every case compares it with the English rendering.
 */
class CombatRollTextOracleTest extends BaseTi4Test {

    @Test
    void unitRollLinesMatch() {
        UnitModel cruiser = Mapper.getUnit("cruiser");
        UnitModel upgraded = Mapper.getUnit("cruiser2");
        List<List<Die>> rolls = List.of(
                List.of(DiceHelper.spoof(7, 3)),
                List.of(DiceHelper.spoof(7, 8)),
                List.of(DiceHelper.spoof(7, 6), DiceHelper.spoof(7, 9)),
                List.of(DiceHelper.spoof(7, 9), DiceHelper.spoof(7, 9), DiceHelper.spoof(7, 2)));
        for (UnitModel unit : List.of(cruiser, upgraded)) {
            for (List<Die> dice : rolls) {
                int hits = DiceHelper.countSuccesses(dice);
                for (int[] c : new int[][] {
                    {7, 0, 1, 1, 0},
                    {7, 1, 2, 1, 0},
                    {7, -2, 3, 1, 1},
                    {2, 1, 1, 2, 2},
                    {1, 0, 1, 3, 0},
                    {7, 6, 2, 1, 0}
                }) {
                    for (String holder : new String[] {"", "Jord"}) {
                        String expected = Legacy.displayUnitRoll(
                                unit, c[0], c[1], c[2], c[3], c[4], dice, hits, holder, List.of());
                        String actual = CombatMessageHelper.displayUnitRoll(
                                unit, c[0], c[1], c[2], c[3], c[4], dice, hits, holder);
                        assertThat(actual).isEqualTo(expected);
                    }
                }
            }
        }
    }

    @Test
    void perDieModifierGroupsMatch() {
        UnitModel cruiser = Mapper.getUnit("cruiser");
        List<Die> dice =
                List.of(DiceHelper.spoof(7, 9), DiceHelper.spoof(7, 2), DiceHelper.spoof(7, 6), DiceHelper.spoof(7, 6));
        for (List<Integer> perDie : List.of(List.of(2, 0, 0, 0), List.of(1, 1, -1, -1), List.of(6, 0, 0, 0))) {
            String expected = Legacy.displayUnitRoll(cruiser, 7, 0, 4, 1, 0, dice, 2, "", perDie);
            String actual = CombatMessageHelper.displayUnitRoll(
                    cruiser, 7, 0, 4, 1, 0, dice, 2, "", perDie, ti4.i18n.SupportedLanguage.EN);
            assertThat(actual).isEqualTo(expected);
        }
    }

    @Test
    void modifierLinesMatch() {
        Map<UnitModel, Integer> units = Map.of(Mapper.getUnit("cruiser"), 2);
        List<NamedCombatModifierModel> cases = new ArrayList<>();
        for (String name : new String[] {"", "_Morale Boost_"}) {
            for (Integer maxDice : new Integer[] {null, 1, 3}) {
                for (String scope : new String[] {"", "ca", "unknownscope"}) {
                    for (int value : new int[] {1, -2}) {
                        for (String type : new String[] {Constants.COMBAT_MODIFIERS, Constants.COMBAT_EXTRA_ROLLS}) {
                            for (String scaling : new String[] {null, "damaged_units"}) {
                                CombatModifierModel mod = new CombatModifierModel();
                                mod.setAlias("oracle");
                                mod.setType(type);
                                mod.setValue(value);
                                mod.setScope(scope);
                                mod.setMaxDice(maxDice);
                                mod.setValueScalingType(scaling);
                                mod.setForCombatAbility(CombatRollType.combatround);
                                cases.add(new NamedCombatModifierModel(mod, name));
                            }
                        }
                    }
                }
            }
        }
        for (NamedCombatModifierModel mod : cases) {
            assertThat(CombatMessageHelper.displayModifiers("With modifiers: \n", units, List.of(mod)))
                    .isEqualTo(Legacy.displayModifiers("With modifiers: \n", units, List.of(mod)));
        }
        assertThat(CombatMessageHelper.displayModifiers("x", units, List.of())).isEmpty();
        assertThat(CombatMessageHelper.modifiersHeader(ti4.i18n.SupportedLanguage.EN))
                .isEqualTo("With modifiers: \n");
    }

    @Test
    void totalLinesMatch() {
        for (int hits : new int[] {0, 1, 2, 5}) {
            assertThat(CombatMessageHelper.displayHitResults(hits)).isEqualTo(Legacy.displayHitResults(hits, false));
            for (boolean x89 : new boolean[] {true, false}) {
                assertThat(CombatMessageHelper.displayHitResults(hits, x89))
                        .isEqualTo(Legacy.displayHitResults(hits, x89));
            }
        }
    }

    @Test
    void headingsMatch() {
        for (CombatRollType rollType : CombatRollType.values()) {
            for (boolean onPlanet : new boolean[] {false, true}) {
                for (String thalnos : new String[] {"", "true"}) {
                    for (String target : new String[] {"", "jord"}) {
                        // Two identical games so the round tracker each side advances starts equal.
                        Setup legacy = new Setup(thalnos, target);
                        Setup current = new Setup(thalnos, target);
                        String expected = Legacy.displayCombatSummary(
                                legacy.player, legacy.tile, legacy.holder(onPlanet), rollType);
                        CombatMessageHelper.RollHeading heading = CombatMessageHelper.rollHeading(
                                current.player, current.tile, current.holder(onPlanet), rollType);
                        assertThat(heading.line()).isEqualTo(expected);
                        assertThat(heading.name())
                                .isEqualTo(StringUtils.substringBetween(
                                        expected, "rolls for ", " " + MiscEmojis.RollDice + " :"));
                        // A second roll advances the round the same way.
                        assertThat(CombatMessageHelper.displayCombatSummary(
                                        current.player, current.tile, current.holder(onPlanet), rollType))
                                .isEqualTo(Legacy.displayCombatSummary(
                                        legacy.player, legacy.tile, legacy.holder(onPlanet), rollType));
                    }
                }
            }
        }
    }

    private static final class Setup {
        final Game game = new Game();
        final Player player;
        final Tile tile = new Tile("19", "301");

        Setup(String thalnos, String bombardTarget) {
            game.setName("roll-text");
            player = game.addPlayer("sol-user", "sol-user");
            player.setFaction("sol");
            player.setColor("blue");
            game.setTile(tile);
            game.setStoredValue("thalnosPlusOne", thalnos);
            game.setStoredValue("bombardmentTarget" + player.getFaction(), bombardTarget);
        }

        UnitHolder holder(boolean onPlanet) {
            return onPlanet ? tile.getPlanetUnitHolders().getFirst() : tile.getSpaceUnitHolder();
        }
    }

    /** CombatMessageHelper's text code before the move to combat.roll.* keys. */
    private static final class Legacy {
        private static final Pattern MENTIONS_DICE =
                Pattern.compile("(?<![a-z])(die|dice|roll|rolls|rolled)(?![a-z])", Pattern.CASE_INSENSITIVE);

        static String displayUnitRoll(
                UnitModel unitModel,
                int toHit,
                int modifier,
                int unitQuantity,
                int numRollsPerUnit,
                int extraRolls,
                List<Die> resultRolls,
                int numHit,
                String holderLabel,
                List<Integer> modifiersByDie) {
            String hitsSuffix = "";
            if (numHit > 1) {
                hitsSuffix = "s";
            }
            String unitRollsTextInfo = "";
            int totalRolls = (numRollsPerUnit * unitQuantity) + extraRolls;
            if (totalRolls > 1) {
                unitRollsTextInfo = String.format("%s rolls,", numRollsPerUnit);
                if (extraRolls > 0 && numRollsPerUnit > 1) {
                    unitRollsTextInfo = String.format("%s rolls (+%s rolls),", numRollsPerUnit, extraRolls);
                } else if (extraRolls > 0) {
                    unitRollsTextInfo = String.format("(+%s rolls),", extraRolls);
                }
            }
            boolean hasVariableModifiers = hasVariableModifiers(modifier, modifiersByDie, resultRolls.size());
            String unitTypeHitsInfo = getUnitTypeHitsInfo(toHit, modifier, modifiersByDie, resultRolls.size());
            if (!hasVariableModifiers && modifier != 0) {
                String modifierToHitString = Integer.toString(modifier);
                if (modifier > 0) {
                    modifierToHitString = "+" + modifierToHitString;
                }
                if ((toHit - modifier) <= 1) {
                    unitTypeHitsInfo = String.format("always hits (%s mods)", modifierToHitString);
                } else {
                    unitTypeHitsInfo =
                            String.format("hits on **%s** (%s mods)", (toHit - modifier), modifierToHitString);
                }
            }
            String upgradedUnitName = "";
            if (unitModel.getUpgradesFromUnitId().isPresent()
                    || unitModel.getFaction().isPresent()) {
                upgradedUnitName = unitModel.getName();
            }
            String holderLabelSep = StringUtils.isNotBlank(holderLabel) && StringUtils.isBlank(unitRollsTextInfo)
                    ? holderLabel + ","
                    : holderLabel;
            List<String> optionalInfoParts =
                    Arrays.asList(upgradedUnitName, holderLabelSep, unitRollsTextInfo, unitTypeHitsInfo);
            String optionalText =
                    optionalInfoParts.stream().filter(StringUtils::isNotBlank).collect(Collectors.joining(" "));
            String resultRollsString = "["
                    + resultRolls.stream()
                            .map(Die::getRedDieIfSuccessOrGrayDieIfFailure)
                            .collect(Collectors.joining(""))
                    + "]";
            String nice = "";
            if (resultRolls.size() == 2
                    && resultRolls.get(0).getResult() == 6
                    && resultRolls.get(1).getResult() == 9) {
                nice = " (nice)";
            }
            return String.format(
                    "> `%sx`%s %s %s - %s hit%s%s\n%s",
                    unitQuantity,
                    unitModel.getUnitEmoji(),
                    optionalText,
                    resultRollsString,
                    numHit,
                    hitsSuffix,
                    nice,
                    "");
        }

        static String getUnitTypeHitsInfo(int toHit, int modifier, List<Integer> modifiersByDie, int rollCount) {
            if (!hasVariableModifiers(modifier, modifiersByDie, rollCount)) {
                return toHit <= 1 ? "always hits" : String.format("hits on **%s**", toHit);
            }
            List<String> groups = new ArrayList<>();
            int groupStart = 0;
            while (groupStart < modifiersByDie.size()) {
                int groupModifier = modifiersByDie.get(groupStart);
                int groupEnd = groupStart + 1;
                while (groupEnd < modifiersByDie.size() && modifiersByDie.get(groupEnd) == groupModifier) {
                    groupEnd++;
                }
                int groupDice = groupEnd - groupStart;
                String diceLabel = groupStart == 0
                        ? "first " + groupDice + (groupDice == 1 ? " die" : " dice")
                        : "remaining " + groupDice + (groupDice == 1 ? " die" : " dice");
                String modifierLabel = groupModifier > 0 ? "+" + groupModifier : Integer.toString(groupModifier);
                int threshold = Math.max(1, toHit - groupModifier);
                String hitLabel = threshold == 1 ? "always hits" : "hits on **" + threshold + "**";
                groups.add(hitLabel + " for " + diceLabel + " (" + modifierLabel + " mods)");
                groupStart = groupEnd;
            }
            return String.join("; ", groups);
        }

        static boolean hasVariableModifiers(int modifier, List<Integer> modifiersByDie, int rollCount) {
            return modifiersByDie != null
                    && modifiersByDie.size() == rollCount
                    && modifiersByDie.stream().anyMatch(perDieModifier -> perDieModifier != modifier);
        }

        static String displayModifiers(
                String prefixText, Map<UnitModel, Integer> units, List<NamedCombatModifierModel> modifiers) {
            String result = "";
            if (!modifiers.isEmpty()) {
                result += prefixText;
                List<String> modifierMessages = new ArrayList<>();
                for (NamedCombatModifierModel namedModifier : modifiers) {
                    CombatModifierModel mod = namedModifier.getModifier();
                    String unitScope = mod.getScope();
                    if (StringUtils.isNotBlank(unitScope)) {
                        Optional<UnitModel> unitScopeModel = units.keySet().stream()
                                .filter(unit -> unit.getAsyncId().equals(mod.getScope()))
                                .findFirst();
                        if (unitScopeModel.isPresent()) {
                            unitScope = unitScopeModel.get().getUnitEmoji().toString();
                        }
                    } else {
                        unitScope = "all";
                    }
                    String plusPrefix = "+";
                    Integer modifierValue = mod.getValue();
                    if (modifierValue < 0) {
                        plusPrefix = "";
                    }
                    String modifierName = namedModifier.getName();
                    String modifierMessage;
                    if (StringUtils.isNotBlank(modifierName)) {
                        if (mod.getMaxDice() != null) {
                            modifierMessage = String.format(
                                    "%s%s to up to %s %s from %s",
                                    plusPrefix,
                                    modifierValue,
                                    mod.getMaxDice(),
                                    mod.getMaxDice() == 1 ? "die" : "dice",
                                    modifierName);
                        } else {
                            modifierMessage = modifierName;
                        }
                    } else {
                        if (mod.getMaxDice() != null) {
                            modifierMessage = String.format(
                                    "%s%s to up to %s %s for %s",
                                    plusPrefix,
                                    modifierValue,
                                    mod.getMaxDice(),
                                    mod.getMaxDice() == 1 ? "die" : "dice",
                                    unitScope);
                        } else {
                            modifierMessage = String.format("%s%s for %s", plusPrefix, modifierValue, unitScope);
                        }
                    }
                    modifierMessages.add(withExtraDiceNotice(
                            mod.getType(), mod.getValue(), mod.getValueScalingType(), modifierMessage));
                }
                result += String.join("\n", modifierMessages).replace("Optional[", "") + "\n";
            }
            return result;
        }

        static String withExtraDiceNotice(
                String modifierType, int value, String valueScalingType, String modifierMessage) {
            if (!Constants.COMBAT_EXTRA_ROLLS.equals(modifierType)
                    || MENTIONS_DICE.matcher(modifierMessage).find()) {
                return modifierMessage;
            }
            String scaling =
                    StringUtils.isBlank(valueScalingType) ? "" : ", scaling with " + valueScalingType.replace('_', ' ');
            return String.format(
                    "%s (%+d extra %s%s)", modifierMessage, value, Math.abs(value) == 1 ? "die" : "dice", scaling);
        }

        static String displayHitResults(int totalHits, boolean x89) {
            String fmt = "\n**Total hits %s** %s\n";
            String emoji = x89 ? MiscEmojis.DoubleBoom.emojiString() : ":boom:";
            int hits = Math.max(0, x89 ? totalHits / 2 : totalHits);
            return String.format(fmt, totalHits, emoji.repeat(hits));
        }

        static String displayCombatSummary(
                Player player, Tile tile, UnitHolder combatOnHolder, CombatRollType rollType) {
            String holderName = combatOnHolder.getName();
            Planet holderPlanet = null;
            if (combatOnHolder instanceof Planet) {
                holderPlanet = (Planet) combatOnHolder;
            } else {
                holderName = tile.getRepresentation();
            }
            if (holderPlanet != null) {
                holderName = Mapper.getPlanet(holderPlanet.getName()).getName();
            }
            String combatTypeName = StringUtils.capitalize(holderName) + " combat";
            if (rollType != CombatRollType.combatround) {
                combatTypeName = rollType.getValue();
                if (rollType == CombatRollType.bombardment || rollType == CombatRollType.AFB) {
                    combatTypeName = combatTypeName.toUpperCase();
                }
                if (holderPlanet != null) {
                    combatTypeName += " on " + StringUtils.capitalize(holderName);
                }
                if (rollType == CombatRollType.SpaceCannonOffence) {
                    combatTypeName += " at " + tile.getRepresentation();
                }
            } else {
                int round;
                Game game = player.getGame();
                String combatName =
                        "combatRoundTracker" + player.getFaction() + tile.getPosition() + combatOnHolder.getName();
                if (game.getStoredValue(combatName).isEmpty()) {
                    round = 1;
                } else {
                    if ("true".equalsIgnoreCase(game.getStoredValue("thalnosPlusOne"))) {
                        round = Integer.parseInt(game.getStoredValue(combatName));
                    } else {
                        round = Integer.parseInt(game.getStoredValue(combatName)) + 1;
                    }
                }
                game.setStoredValue(combatName, "" + round);
                if ("true".equalsIgnoreCase(game.getStoredValue("thalnosPlusOne"))) {
                    combatTypeName += " (_Crown of Thalnos_ reroll for round #" + round + ")";
                } else {
                    combatTypeName += " (round #" + round + ")";
                }
            }
            if (rollType == CombatRollType.bombardment
                    && !player.getGame()
                            .getStoredValue("bombardmentTarget" + player.getFaction())
                            .isEmpty()) {
                String planet = player.getGame().getStoredValue("bombardmentTarget" + player.getFaction());
                return String.format(
                        "%s rolls for %s on %s %s :\n",
                        player.getFactionEmoji(),
                        combatTypeName,
                        Helper.getPlanetRepresentationNoResInf(planet, player.getGame()),
                        MiscEmojis.RollDice);
            }
            return String.format(
                    "%s rolls for %s %s :\n", player.getFactionEmoji(), combatTypeName, MiscEmojis.RollDice);
        }
    }
}
