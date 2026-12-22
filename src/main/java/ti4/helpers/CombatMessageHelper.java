package ti4.helpers;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.DiceHelper.Die;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.CombatModifierModel;
import ti4.model.Mapper;
import ti4.model.NamedCombatModifierModel;
import ti4.model.PlanetModel;
import ti4.model.UnitModel;
import ti4.service.combat.CombatRollType;
import ti4.service.emoji.DiceEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.leader.genome.homebrew.tknova.AristocraticGenome;
import ti4.service.leader.genome.homebrew.tknova.HumanGenome;

public final class CombatMessageHelper {
    private static final Pattern MENTIONS_DICE =
            Pattern.compile("(?<![a-z])(die|dice|roll|rolls|rolled)(?![a-z])", Pattern.CASE_INSENSITIVE);

    public static void displayDuplicateUnits(
            GenericInteractionCreateEvent event, List<String> dupes, SupportedLanguage lang) {
        if (dupes.isEmpty() || event == null) return;
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                text(Msg.of("combat.roll.duplicateUnits").with("units", Arg.raw(dupes.toString())), lang));
    }

    public static void displayMissingUnits(
            GenericInteractionCreateEvent event, List<String> missing, SupportedLanguage lang) {
        if (missing.isEmpty() || event == null) return;
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                text(Msg.of("combat.roll.missingUnits").with("units", Arg.raw(missing.toString())), lang) + "\n");
    }

    public static String displayUnitRoll(
            UnitModel unitModel,
            int toHit,
            int modifier,
            int unitQuantity,
            int numRollsPerUnit,
            int extraRolls,
            List<Die> resultRolls,
            int numHit) {
        return displayUnitRoll(
                unitModel,
                toHit,
                modifier,
                unitQuantity,
                numRollsPerUnit,
                extraRolls,
                resultRolls,
                numHit,
                SupportedLanguage.EN);
    }

    public static String displayUnitRoll(
            UnitModel unitModel,
            int toHit,
            int modifier,
            int unitQuantity,
            int numRollsPerUnit,
            int extraRolls,
            List<Die> resultRolls,
            int numHit,
            SupportedLanguage lang) {
        return displayUnitRoll(
                unitModel,
                toHit,
                modifier,
                unitQuantity,
                numRollsPerUnit,
                extraRolls,
                resultRolls,
                numHit,
                "",
                List.of(),
                lang);
    }

    public static String displayUnitRoll(
            UnitModel unitModel,
            int toHit,
            int modifier,
            int unitQuantity,
            int numRollsPerUnit,
            int extraRolls,
            List<Die> resultRolls,
            int numHit,
            String holderLabel) {
        return displayUnitRoll(
                unitModel,
                toHit,
                modifier,
                unitQuantity,
                numRollsPerUnit,
                extraRolls,
                resultRolls,
                numHit,
                holderLabel,
                List.of(),
                SupportedLanguage.EN);
    }

    public static String displayUnitRoll(
            UnitModel unitModel,
            int toHit,
            int modifier,
            int unitQuantity,
            int numRollsPerUnit,
            int extraRolls,
            List<Die> resultRolls,
            int numHit,
            String holderLabel,
            List<Integer> modifiersByDie,
            SupportedLanguage lang) {
        String unitRollsTextInfo = rollCountInfo(unitQuantity, numRollsPerUnit, extraRolls, lang);
        String unitTypeHitsInfo = hitsInfo(toHit, modifier, modifiersByDie, resultRolls.size(), lang);

        String upgradedUnitName = "";
        if (unitModel.getUpgradesFromUnitId().isPresent()
                || unitModel.getFaction().isPresent()) {
            upgradedUnitName = unitModel.getName();
        }

        String holderLabelSep = StringUtils.isNotBlank(holderLabel) && StringUtils.isBlank(unitRollsTextInfo)
                ? holderLabel + ","
                : holderLabel;
        String optionalText = Stream.of(upgradedUnitName, holderLabelSep, unitRollsTextInfo, unitTypeHitsInfo)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining(" "));

        TI4Emoji unitEmoji = unitModel.getUnitEmoji();

        String resultRollsString = "["
                + resultRolls.stream()
                        .map(Die::getRedDieIfSuccessOrGrayDieIfFailure)
                        .collect(Collectors.joining("")) + "]";
        if ("jolnar_flagship".equals(unitModel.getId())) {
            resultRollsString =
                    resultRollsString.replace(DiceEmojis.d10red_9.toString(), DiceEmojis.d10blue_9.toString());
            resultRollsString =
                    resultRollsString.replace(DiceEmojis.d10red_0.toString(), DiceEmojis.d10blue_0.toString());
        }

        String nice = "";
        if (resultRolls.size() == 2
                && resultRolls.get(0).getResult() == 6
                && resultRolls.get(1).getResult() == 9) {
            nice = " " + text(Msg.of("combat.roll.unit.nice"), lang);
        }

        String winnu_sigma = "";
        if ("sigma_winnu_flagship_2".equals(unitModel.getId())) {
            winnu_sigma =
                    "-# The number of dice may not be correct; if so, you will need to manually roll the extra.\n";
        }

        String hits = text(Msg.of("combat.roll.unit.hits").with("hits", Arg.count(numHit)), lang);
        return String.format(
                "> `%sx`%s %s %s - %s%s\n%s",
                unitQuantity, unitEmoji, optionalText, resultRollsString, hits, nice, winnu_sigma);
    }

    private static String rollCountInfo(int unitQuantity, int numRollsPerUnit, int extraRolls, SupportedLanguage lang) {
        int totalRolls = (numRollsPerUnit * unitQuantity) + extraRolls;
        if (totalRolls <= 1) {
            return "";
        }
        if (extraRolls > 0 && numRollsPerUnit > 1) {
            return text(
                    Msg.of("combat.roll.unit.rollsWithExtra")
                            .with("rolls", Arg.count(numRollsPerUnit))
                            .with("extra", Arg.count(extraRolls)),
                    lang);
        }
        if (extraRolls > 0) {
            return text(Msg.of("combat.roll.unit.extraRolls").with("extra", Arg.count(extraRolls)), lang);
        }
        return text(Msg.of("combat.roll.unit.rolls").with("rolls", Arg.count(numRollsPerUnit)), lang);
    }

    private static String hitsInfo(
            int toHit, int modifier, List<Integer> modifiersByDie, int rollCount, SupportedLanguage lang) {
        if (hasVariableModifiers(modifier, modifiersByDie, rollCount)) {
            return hitsInfoPerDieGroup(toHit, modifiersByDie, lang);
        }
        if (modifier == 0) {
            return text(
                    Msg.of("combat.roll.unit.hitsOn")
                            .with("always", toHit <= 1 ? "yes" : "no")
                            .with("target", Arg.raw(String.valueOf(toHit))),
                    lang);
        }
        int target = toHit - modifier;
        return text(
                Msg.of("combat.roll.unit.hitsOnWithMods")
                        .with("always", target <= 1 ? "yes" : "no")
                        .with("target", Arg.raw(String.valueOf(target)))
                        .with("mods", Arg.raw(signed(modifier))),
                lang);
    }

    private static String hitsInfoPerDieGroup(int toHit, List<Integer> modifiersByDie, SupportedLanguage lang) {
        List<String> groups = new ArrayList<>();
        int groupStart = 0;
        while (groupStart < modifiersByDie.size()) {
            int groupModifier = modifiersByDie.get(groupStart);
            int groupEnd = groupStart + 1;
            while (groupEnd < modifiersByDie.size() && modifiersByDie.get(groupEnd) == groupModifier) {
                groupEnd++;
            }
            int threshold = Math.max(1, toHit - groupModifier);
            groups.add(text(
                    Msg.of("combat.roll.unit.hitsForDice")
                            .with("always", threshold == 1 ? "yes" : "no")
                            .with("target", Arg.raw(String.valueOf(threshold)))
                            .with("position", groupStart == 0 ? "first" : "remaining")
                            .with("dice", Arg.count(groupEnd - groupStart))
                            .with("mods", Arg.raw(signed(groupModifier))),
                    lang));
            groupStart = groupEnd;
        }
        return String.join("; ", groups);
    }

    private static String signed(int value) {
        return value > 0 ? "+" + value : Integer.toString(value);
    }

    private static boolean hasVariableModifiers(int modifier, List<Integer> modifiersByDie, int rollCount) {
        return modifiersByDie != null
                && modifiersByDie.size() == rollCount
                && modifiersByDie.stream().anyMatch(perDieModifier -> perDieModifier != modifier);
    }

    public static String displayModifiers(
            String prefixText, Map<UnitModel, Integer> units, List<NamedCombatModifierModel> modifiers) {
        return displayModifiers(prefixText, units, modifiers, SupportedLanguage.EN);
    }

    public static String displayModifiers(
            String prefixText,
            Map<UnitModel, Integer> units,
            List<NamedCombatModifierModel> modifiers,
            SupportedLanguage lang) {
        if (modifiers.isEmpty()) {
            return "";
        }
        List<String> modifierMessages = new ArrayList<>();
        for (NamedCombatModifierModel namedModifier : modifiers) {
            CombatModifierModel mod = namedModifier.getModifier();
            String modifierMessage = modifierText(namedModifier, unitScope(mod, units, lang), lang);
            modifierMessages.add(withExtraDiceNotice(
                    mod.getType(), mod.getValue(), mod.getValueScalingType(), modifierMessage, lang));
        }
        return prefixText + String.join("\n", modifierMessages).replace("Optional[", "") + "\n";
    }

    private static String unitScope(CombatModifierModel mod, Map<UnitModel, Integer> units, SupportedLanguage lang) {
        String unitScope = mod.getScope();
        if (StringUtils.isBlank(unitScope)) {
            return text(Msg.of("combat.roll.modifier.allUnits"), lang);
        }
        Optional<UnitModel> unitScopeModel = units.keySet().stream()
                .filter(unit -> unit.getAsyncId().equals(mod.getScope()))
                .findFirst();
        return unitScopeModel.map(unit -> unit.getUnitEmoji().toString()).orElse(unitScope);
    }

    private static String modifierText(
            NamedCombatModifierModel namedModifier, String unitScope, SupportedLanguage lang) {
        CombatModifierModel mod = namedModifier.getModifier();
        String value = (mod.getValue() < 0 ? "" : "+") + mod.getValue();
        String modifierName = namedModifier.getName();
        boolean named = StringUtils.isNotBlank(modifierName);
        if (mod.getMaxDice() == null) {
            if (named) {
                return modifierName;
            }
            return text(
                    Msg.of("combat.roll.modifier.forUnits")
                            .with("value", Arg.raw(value))
                            .with("scope", Arg.raw(unitScope)),
                    lang);
        }
        Msg capped = Msg.of(named ? "combat.roll.modifier.cappedFrom" : "combat.roll.modifier.cappedFor")
                .with("value", Arg.raw(value))
                .with("max", Arg.count(mod.getMaxDice()))
                .with("source", Arg.raw(named ? modifierName : unitScope));
        return text(capped, lang);
    }

    public static String withExtraDiceNotice(
            String modifierType, int value, String valueScalingType, String modifierMessage) {
        return withExtraDiceNotice(modifierType, value, valueScalingType, modifierMessage, SupportedLanguage.EN);
    }

    public static String withExtraDiceNotice(
            String modifierType, int value, String valueScalingType, String modifierMessage, SupportedLanguage lang) {
        if (!Constants.COMBAT_EXTRA_ROLLS.equals(modifierType)
                || MENTIONS_DICE.matcher(modifierMessage).find()) {
            return modifierMessage;
        }
        boolean scales = StringUtils.isNotBlank(valueScalingType);
        Msg notice = Msg.of(scales ? "combat.roll.modifier.extraDiceScaling" : "combat.roll.modifier.extraDice")
                .with("modifier", Arg.raw(modifierMessage))
                .with("value", Arg.raw(String.format("%+d", value)))
                .with("dice", Arg.count(Math.abs(value)))
                .with("scaling", Arg.raw(scales ? valueScalingType.replace('_', ' ') : ""));
        return text(notice, lang);
    }

    public static String modifiersHeader(SupportedLanguage lang) {
        return text(Msg.of("combat.roll.withModifiers"), lang) + " \n";
    }

    public static String displayHitResults(int totalHits) {
        return displayHitResults(totalHits, false, SupportedLanguage.EN);
    }

    public static String displayHitResults(int totalHits, SupportedLanguage lang) {
        return displayHitResults(totalHits, false, lang);
    }

    public static String displayHitResults(int totalHits, boolean x89) {
        return displayHitResults(totalHits, x89, SupportedLanguage.EN);
    }

    public static String displayHitResults(int totalHits, boolean x89, SupportedLanguage lang) {
        String emoji = x89 ? MiscEmojis.DoubleBoom.emojiString() : ":boom:";
        int hits = Math.max(0, x89 ? totalHits / 2 : totalHits);
        String total = text(Msg.of("combat.roll.totalHits").with("hits", Arg.raw(String.valueOf(totalHits))), lang);
        return "\n" + total + " " + emoji.repeat(hits) + "\n";
    }

    public record RollHeading(String name, String subject, String line) {}

    private record RollTitle(
            CombatRollType rollType,
            PlanetModel planet,
            Tile tile,
            int round,
            boolean thalnosReroll,
            String bombardTarget,
            Game game) {
        boolean onPlanet() {
            return planet != null;
        }

        String holderName(SupportedLanguage lang) {
            return planet == null ? tile.getRepresentation(lang) : planet.localizedName(lang);
        }
    }

    public static String displayCombatSummary(
            Player player, Tile tile, UnitHolder combatOnHolder, CombatRollType rollType) {
        return rollHeading(player, tile, combatOnHolder, rollType).line();
    }

    public static RollHeading rollHeading(
            Player player, Tile tile, UnitHolder combatOnHolder, CombatRollType rollType) {
        RollTitle title = rollTitle(player, tile, combatOnHolder, rollType);
        SupportedLanguage lang = Lang.forCorrectChannel(player);
        String subject = combatName(title, lang) + " " + MiscEmojis.RollDice;
        String line = text(
                        Msg.of("combat.roll.heading")
                                .with("actor", Arg.raw(player.getFactionEmoji()))
                                .with("subject", Arg.raw(subject)),
                        lang)
                + "\n";
        return new RollHeading(combatName(title, SupportedLanguage.EN), subject, line);
    }

    private static RollTitle rollTitle(Player player, Tile tile, UnitHolder combatOnHolder, CombatRollType rollType) {
        PlanetModel planet =
                combatOnHolder instanceof Planet holderPlanet ? Mapper.getPlanet(holderPlanet.getName()) : null;
        int round = 0;
        boolean thalnosReroll = false;
        if (rollType == CombatRollType.combatround) {
            Game game = player.getGame();
            thalnosReroll = "true".equalsIgnoreCase(game.getStoredValue("thalnosPlusOne"));
            round = advanceCombatRound(player, tile, combatOnHolder, thalnosReroll);
            if (!thalnosReroll) {
                clearOncePerRoundAgentMarkers(game, player);
            }
        }
        String bombardTarget = null;
        String storedTarget = player.getGame().getStoredValue("bombardmentTarget" + player.getFaction());
        if (rollType == CombatRollType.bombardment && !storedTarget.isEmpty()) {
            bombardTarget = storedTarget;
        }
        return new RollTitle(rollType, planet, tile, round, thalnosReroll, bombardTarget, player.getGame());
    }

    private static int advanceCombatRound(Player player, Tile tile, UnitHolder combatOnHolder, boolean thalnosReroll) {
        Game game = player.getGame();
        String combatName = "combatRoundTracker" + player.getFaction() + tile.getPosition() + combatOnHolder.getName();
        int round;
        if (game.getStoredValue(combatName).isEmpty()) {
            round = 1;
        } else if (thalnosReroll) {
            round = Integer.parseInt(game.getStoredValue(combatName));
        } else {
            round = Integer.parseInt(game.getStoredValue(combatName)) + 1;
        }
        game.setStoredValue(combatName, "" + round);
        return round;
    }

    private static void clearOncePerRoundAgentMarkers(Game game, Player player) {
        if (game.getStoredValue("solagent").equalsIgnoreCase(player.getFaction())) {
            game.setStoredValue("solagent", "");
        }
        if (game.getStoredValue("letnevagent").equalsIgnoreCase(player.getFaction())) {
            game.setStoredValue("letnevagent", "");
        }
        if (game.getStoredValue(HumanGenome.ID).equalsIgnoreCase(player.getFaction())) {
            game.setStoredValue(HumanGenome.ID, "");
        }
        if (game.getStoredValue(AristocraticGenome.ID).equalsIgnoreCase(player.getFaction())) {
            game.setStoredValue(AristocraticGenome.ID, "");
        }
        if (game.getStoredValue("classifiedWeapons").startsWith(player.getFaction() + ";")) {
            game.setStoredValue("classifiedWeapons", "");
        }
    }

    private static String combatName(RollTitle title, SupportedLanguage lang) {
        String name = baseCombatName(title, lang);
        if (title.bombardTarget() == null) {
            return name;
        }
        return text(
                Msg.of("combat.roll.name.onPlanet")
                        .with("type", Arg.raw(name))
                        .with(
                                "planet",
                                Arg.raw(Helper.getPlanetRepresentationNoResInf(
                                        title.bombardTarget(), title.game(), lang))),
                lang);
    }

    private static String baseCombatName(RollTitle title, SupportedLanguage lang) {
        String holder = StringUtils.capitalize(title.holderName(lang));
        if (title.rollType() == CombatRollType.combatround) {
            return text(
                    Msg.of(title.thalnosReroll() ? "combat.roll.name.thalnosReroll" : "combat.roll.name.combatRound")
                            .with("holder", Arg.raw(holder))
                            .with("round", Arg.raw(String.valueOf(title.round()))),
                    lang);
        }
        boolean atSystem = title.rollType() == CombatRollType.SpaceCannonOffence;
        String key;
        if (title.onPlanet()) {
            key = atSystem ? "combat.roll.name.onPlanetAtSystem" : "combat.roll.name.onPlanet";
        } else {
            key = atSystem ? "combat.roll.name.atSystem" : "combat.roll.name.plain";
        }
        return text(
                Msg.of(key)
                        .with("type", Arg.raw(text(rollTypeName(title.rollType()), lang)))
                        .with("planet", Arg.raw(holder))
                        .with("system", Arg.raw(title.tile().getRepresentation(lang))),
                lang);
    }

    private static Msg rollTypeName(CombatRollType rollType) {
        return switch (rollType) {
            case combatround -> Msg.of("combat.roll.type.combatRound");
            case AFB -> Msg.of("combat.roll.type.antiFighterBarrage");
            case bombardment -> Msg.of("combat.roll.type.bombardment");
            case SpaceCannonOffence -> Msg.of("combat.roll.type.spaceCannonOffence");
            case SpaceCannonDefence -> Msg.of("combat.roll.type.spaceCannonDefence");
        };
    }

    private static String text(Msg msg, SupportedLanguage lang) {
        return msg.build(lang);
    }
}
