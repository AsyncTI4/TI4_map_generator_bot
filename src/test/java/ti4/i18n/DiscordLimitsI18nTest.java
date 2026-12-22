package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import com.ibm.icu.text.MessagePattern;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Every key whose suffix names a Discord surface (.button, .select, .placeholder, .modalTitle, .modalLabel,
 * .embedField, .embedTitle) must render within that surface's limit, in English and Russian, with long sample
 * arguments: 40-character strings for text arguments and the counts 1, 2, 5, 21 and 1000 for numeric ones. A key with
 * no translation renders the English text, so this also guards the fallback. PSEUDO (en-XA) is report-only: its
 * stretched, bracketed text is printed when it overflows, so overflow-prone keys are visible early, but it never fails.
 */
class DiscordLimitsI18nTest {

    private static final Path MAIN_RESOURCES = Path.of("src", "main", "resources");
    private static final Path TEST_RESOURCES = Path.of("src", "test", "resources");
    private static final String LONG_TEXT = "W".repeat(40);
    // Labels built from several short game names (count, an ally's colour, a unit state, a unit type, a system, a
    // planet), as
    // they were before localization. Several 40-character samples can never fit 80, so these are checked with
    // 12-character
    // samples instead; a longer planet name is still cut by Buttons.of at runtime, as it always was.
    private static final Map<String, Integer> SHORT_SAMPLE_KEYS = Map.ofEntries(
            Map.entry("common.agent.use.button", 22),
            Map.entry("common.axis.return.button", 27),
            Map.entry("common.deepgloom.revoke.button", 22),
            Map.entry("common.deepgloom.allow.button", 22),
            Map.entry("tactical.landing.land.button", 12),
            Map.entry("tactical.landing.unland.button", 12),
            Map.entry("tactical.remove.fromSpace.button", 12),
            Map.entry("tactical.remove.fromPlanet.button", 12),
            Map.entry("tactical.capture.fromSpace.button", 12),
            Map.entry("tactical.capture.fromPlanet.button", 12),
            Map.entry("tactical.retreat.infantry.button", 12),
            Map.entry("combat.hitOpponent.sustain.button", 12),
            Map.entry("combat.hitOpponent.destroy.button", 12),
            Map.entry("combat.hitOpponentGround.sustain.button", 12),
            Map.entry("combat.hitOpponentGround.destroy.button", 12),
            Map.entry("combat.bombard.assign.button", 12),
            Map.entry("combat.bombard.assignGalvanized.button", 12),
            Map.entry("combat.bombard.unassign.button", 12),
            Map.entry("combat.bombard.unassignGalvanized.button", 12),
            Map.entry("tactical.unitPick.move.button", 12),
            Map.entry("tactical.unitPick.unmove.button", 12),
            Map.entry("combat.unitPick.repair.button", 12),
            Map.entry("combat.unitPick.sustain.button", 12),
            Map.entry("combat.unitPick.destroy.button", 12),
            Map.entry("combat.unitPick.remove.button", 12),
            Map.entry("ac.resolve.strategyCard.button", 12),
            Map.entry("ac.hand.card.button", 30),
            Map.entry("transaction.pn.blackMarketForgery.frontier.button", 12),
            Map.entry("transaction.pn.play.colored.button", 30),
            Map.entry("agenda.vote.planet.button", 30),
            Map.entry("ac.play.numberedStrategyCard.button", 30),
            Map.entry("ac.resolve.explorationRider.exploreBreakthrough.button", 12),
            Map.entry("ac.resolve.courageous.choose.button", 12),
            Map.entry("ac.resolve.directHit.destroy.button", 12),
            Map.entry("ac.resolve.luckyShot.destroy.button", 12),
            Map.entry("ac.resolve.scuttle.remove.button", 12),
            Map.entry("explore.localFabricators.mech.button", 30),
            Map.entry("explore.coreMine.infantry.button", 30),
            Map.entry("explore.volatileFuelSource.infantry.button", 30),
            Map.entry("combat.infantry.placeRevived.button", 30),
            Map.entry("tactical.ouranos.replacePds.button", 12),
            Map.entry("tactical.groundForceMove.button", 12),
            Map.entry("common.commanders.sardakk.move.button", 12),
            Map.entry("common.twilightsFallAc.locust.space.button", 30),
            Map.entry("common.componentAction.tcs.button", 20),
            Map.entry("common.agents.arborec.remove.button", 30),
            Map.entry("setup.auctionFrankenDraft.nominate.button", 30),
            Map.entry("common.riftUnits.rift.button", 30),
            Map.entry("common.voidTether.access.button", 30),
            Map.entry("common.voidTether.remove.button", 30),
            Map.entry("common.voidTether.place.button", 30),
            Map.entry("common.techUse.juggernaut.dock.button", 30),
            Map.entry("common.teAbilities.survival.move.button", 30),
            Map.entry("common.teAbilities.survival.return.button", 30),
            Map.entry("common.teAbilities.miniLanding.button", 20),
            Map.entry("common.teCommanders.ojz.move.button", 30),
            Map.entry("common.galvanize.toggle.button", 25),
            Map.entry("common.cabal.removeUnit.button", 30),
            Map.entry("common.fracture.ingress.add.button", 30),
            Map.entry("common.faction.vortex.capture.button", 30),
            Map.entry("common.faction.swapStrategyCards.swap.button", 30),
            Map.entry("common.faction.creussIff.position.modalLabel", 12));
    private static final long[] COUNTS = {1, 2, 5, 21, 1000};
    private static final List<SupportedLanguage> LANGUAGES = List.of(SupportedLanguage.EN, SupportedLanguage.RU);

    @Test
    void realBundlesFitDiscordLimits() throws IOException {
        Report report = check(MAIN_RESOURCES, "i18n", IcuMessageSources.BASENAMES, IcuMessageSources.create());
        System.out.println("DiscordLimitsI18nTest: checked " + report.checkedKeys() + " limited keys");

        assertThat(report.violations()).isEmpty();
    }

    @Test
    void selfTestCatchesOverlongKeys() throws IOException {
        List<String> basenames = List.of("i18n/limits/limits");
        Report report = check(TEST_RESOURCES, "i18n/limits", basenames, IcuMessageSources.create(basenames));
        report.violations().forEach(System.out::println);

        assertThat(report.checkedKeys()).isEqualTo(4);
        assertThat(report.violations())
                .anySatisfy(
                        v -> assertThat(v).contains("limits.overlong.button").contains("(en"))
                .anySatisfy(
                        v -> assertThat(v).contains("limits.overlong.button").contains("(ru"))
                // Only the 40-character sample arguments push this one past 80.
                .anySatisfy(v -> assertThat(v).contains("limits.longArgs.button"))
                .noneSatisfy(v -> assertThat(v).contains("limits.fits"))
                .noneSatisfy(v -> assertThat(v).contains("limits.body"));
    }

    @Test
    void pseudoOverflowsAreReportedOnly() throws IOException {
        Report real = checkPseudo(MAIN_RESOURCES, "i18n", IcuMessageSources.BASENAMES, IcuMessageSources.create());
        System.out.println("DiscordLimitsI18nTest: PSEUDO checked " + real.checkedKeys() + " limited keys, "
                + real.violations().size() + " overflow(s) (report only)");
        real.violations().forEach(v -> System.out.println("  PSEUDO overflow: " + v));

        List<String> basenames = List.of("i18n/limits/limits");
        Report sample = checkPseudo(TEST_RESOURCES, "i18n/limits", basenames, IcuMessageSources.create(basenames));
        sample.violations().forEach(v -> System.out.println("  PSEUDO sample overflow: " + v));

        // The report itself must work: the overlong sample key overflows in PSEUDO too, and a short key does not.
        assertThat(sample.violations())
                .anySatisfy(v -> assertThat(v).contains("limits.overlong.button"))
                .noneSatisfy(v -> assertThat(v).contains("limits.fits"));
    }

    record Report(int checkedKeys, List<String> violations) {}

    static Report checkPseudo(Path root, String scanDir, List<String> basenames, IcuMessageSource source)
            throws IOException {
        BundleChecks.Result bundles = BundleChecks.check(root, scanDir, basenames, "");
        Set<String> checked = new LinkedHashSet<>();
        List<String> violations = new ArrayList<>();
        Locale pseudo = SupportedLanguage.PSEUDO.locale();
        for (BundleChecks.BundleFile file : bundles.files()) {
            if (!file.isBase()) {
                continue;
            }
            for (Map.Entry<String, String> entry : file.entries().entrySet()) {
                String key = entry.getKey();
                OptionalInt limit = DiscordLimits.limitForKey(key);
                if (limit.isEmpty() || !checked.add(key)) {
                    continue;
                }
                Set<String> numeric = numericArguments(entry.getValue());
                Set<String> names = BundleChecks.argumentNames(entry.getValue());
                for (long count : COUNTS) {
                    String rendered = PseudoLocalizer.decorate(
                            source.format(key, sampleArgs(key, names, numeric, count), pseudo));
                    if (rendered.length() > limit.getAsInt()) {
                        violations.add(key + " (count " + count + "): " + rendered.length() + " > " + limit.getAsInt()
                                + ": " + rendered);
                    }
                }
            }
        }
        return new Report(checked.size(), violations);
    }

    static Report check(Path root, String scanDir, List<String> basenames, IcuMessageSource source) throws IOException {
        BundleChecks.Result bundles = BundleChecks.check(root, scanDir, basenames, "");
        Set<String> checked = new LinkedHashSet<>();
        List<String> violations = new ArrayList<>();
        for (BundleChecks.BundleFile file : bundles.files()) {
            for (Map.Entry<String, String> entry : file.entries().entrySet()) {
                String key = entry.getKey();
                OptionalInt limit = DiscordLimits.limitForKey(key);
                if (limit.isEmpty()) {
                    continue;
                }
                checked.add(key);
                Set<String> numeric = numericArguments(entry.getValue());
                Set<String> names = BundleChecks.argumentNames(entry.getValue());
                for (Locale locale : locales(file)) {
                    for (long count : COUNTS) {
                        String rendered = source.format(key, sampleArgs(key, names, numeric, count), locale);
                        if (rendered.length() > limit.getAsInt()) {
                            violations.add(key + " (" + locale.toLanguageTag() + ", count " + count + ") in "
                                    + file.path() + ": " + rendered.length() + " > " + limit.getAsInt() + ": "
                                    + rendered);
                        }
                    }
                }
            }
        }
        return new Report(checked.size(), violations);
    }

    private static List<Locale> locales(BundleChecks.BundleFile file) {
        Set<Locale> locales = new LinkedHashSet<>();
        LANGUAGES.forEach(language -> locales.add(language.locale()));
        if (!file.isBase()) {
            locales.add(file.locale().toLocale());
        }
        return List.copyOf(locales);
    }

    private static Map<String, Object> sampleArgs(String key, Set<String> names, Set<String> numeric, long count) {
        Map<String, Object> args = new LinkedHashMap<>();
        if (names == null) {
            return args;
        }
        String text = SHORT_SAMPLE_KEYS.containsKey(key) ? "W".repeat(SHORT_SAMPLE_KEYS.get(key)) : LONG_TEXT;
        for (String name : names) {
            args.put(name, numeric.contains(name) ? (Object) count : text);
        }
        return args;
    }

    /** Arguments used as plural, selectordinal, choice or number: they need a number, not a string. */
    private static Set<String> numericArguments(String value) {
        Set<String> numeric = new LinkedHashSet<>();
        MessagePattern pattern;
        try {
            pattern = new MessagePattern(value);
        } catch (IllegalArgumentException e) {
            return numeric;
        }
        for (int i = 0; i < pattern.countParts(); i++) {
            MessagePattern.Part part = pattern.getPart(i);
            if (part.getType() != MessagePattern.Part.Type.ARG_START) {
                continue;
            }
            String name = pattern.getSubstring(pattern.getPart(i + 1));
            if (isNumeric(pattern, part, i)) {
                numeric.add(name);
            }
        }
        return numeric;
    }

    private static boolean isNumeric(MessagePattern pattern, MessagePattern.Part start, int index) {
        MessagePattern.ArgType type = start.getArgType();
        if (type == MessagePattern.ArgType.PLURAL
                || type == MessagePattern.ArgType.SELECTORDINAL
                || type == MessagePattern.ArgType.CHOICE) {
            return true;
        }
        if (type != MessagePattern.ArgType.SIMPLE) {
            return false;
        }
        MessagePattern.Part typePart = pattern.getPart(index + 2);
        return typePart.getType() == MessagePattern.Part.Type.ARG_TYPE
                && "number".equals(pattern.getSubstring(typePart));
    }
}
