package ti4.ai.strategy;

import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.game.Player;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;

@UtilityClass
class ResearchPrior {

    static final double WEIGHT = 1.0;
    private static final double TYPICAL_RATE = 0.25;
    private static final double RATE_SCALE = 2;
    private static final double SIGNATURE_RATE = 0.7;
    private static final double SIGNATURE_VALUE = 4.0;
    private static final Set<String> WITHOUT_RULES = Set.of("executiveorder", "as");
    private static final Set<String> FACTIONS_UNDER_TEST = Set.of("l1z1x", "naalu", "jolnar", "yin", "winnu", "nekro");
    private static final int HACAN_GAMES = 993;
    private static final int XXCHA_GAMES = 791;
    private static final int SARDAKK_GAMES = 991;
    private static final Map<String, Integer> SARDAKK_RESEARCH = Map.ofEntries(
            Map.entry("cv2", 831),
            Map.entry("gd", 821),
            Map.entry("exo2", 813),
            Map.entry("aida", 730),
            Map.entry("vpw", 591),
            Map.entry("lwd", 423),
            Map.entry("dd2", 420),
            Map.entry("ff2", 408),
            Map.entry("amd", 276),
            Map.entry("ws", 261),
            Map.entry("inf2", 255),
            Map.entry("det", 245),
            Map.entry("asc", 217),
            Map.entry("sr", 216),
            Map.entry("x89c4", 167),
            Map.entry("fl", 165),
            Map.entry("pa", 162),
            Map.entry("da", 142),
            Map.entry("md", 141),
            Map.entry("sdn", 140),
            Map.entry("cr2", 133),
            Map.entry("st", 121),
            Map.entry("pds2", 116),
            Map.entry("sd2", 102),
            Map.entry("bs", 93),
            Map.entry("nm", 86),
            Map.entry("sar", 60),
            Map.entry("td", 53),
            Map.entry("hm", 52),
            Map.entry("ie", 36),
            Map.entry("dxa", 30),
            Map.entry("ps", 26),
            Map.entry("pi", 16),
            Map.entry("gls", 6));
    private static final Map<String, Integer> HACAN_RESEARCH = Map.ofEntries(
            Map.entry("gd", 846),
            Map.entry("ws", 785),
            Map.entry("qdn", 687),
            Map.entry("dn2", 459),
            Map.entry("aida", 439),
            Map.entry("asc", 313),
            Map.entry("md", 312),
            Map.entry("cv2", 285),
            Map.entry("sd2", 249),
            Map.entry("lwd", 238),
            Map.entry("fl", 236),
            Map.entry("det", 189),
            Map.entry("pi", 189),
            Map.entry("da", 179),
            Map.entry("pm", 172),
            Map.entry("sdn", 162),
            Map.entry("sr", 148),
            Map.entry("dd2", 143),
            Map.entry("td", 131),
            Map.entry("nm", 100),
            Map.entry("x89c4", 82),
            Map.entry("cr2", 82),
            Map.entry("hm", 82),
            Map.entry("sar", 76),
            Map.entry("ie", 71),
            Map.entry("bs", 62),
            Map.entry("pa", 57),
            Map.entry("ps", 53),
            Map.entry("ff2", 32),
            Map.entry("pds2", 28),
            Map.entry("gls", 11),
            Map.entry("inf2", 5),
            Map.entry("dxa", 1));
    private static final Map<String, Integer> XXCHA_RESEARCH = Map.ofEntries(
            Map.entry("pds2", 494),
            Map.entry("ps", 436),
            Map.entry("gd", 413),
            Map.entry("x89c4", 217),
            Map.entry("cr2", 217),
            Map.entry("aida", 214),
            Map.entry("amd", 204),
            Map.entry("det", 197),
            Map.entry("hm", 186),
            Map.entry("md", 185),
            Map.entry("ws", 177),
            Map.entry("bs", 166),
            Map.entry("dn2", 163),
            Map.entry("cv2", 129),
            Map.entry("sr", 95),
            Map.entry("nm", 87),
            Map.entry("sdn", 83),
            Map.entry("lwd", 79),
            Map.entry("fl", 56),
            Map.entry("sd2", 53),
            Map.entry("ie", 47),
            Map.entry("ff2", 47),
            Map.entry("asc", 44),
            Map.entry("td", 33),
            Map.entry("pi", 32),
            Map.entry("pa", 32),
            Map.entry("st", 28),
            Map.entry("sar", 28),
            Map.entry("dd2", 26),
            Map.entry("inf2", 19),
            Map.entry("da", 17),
            Map.entry("dxa", 1));

    private static final int LETNEV_GAMES = 1099;
    private static final Map<String, Integer> LETNEV_RESEARCH = Map.ofEntries(
            Map.entry("nes", 945),
            Map.entry("gd", 888),
            Map.entry("da", 584),
            Map.entry("lwd", 546),
            Map.entry("dn2", 372),
            Map.entry("dd2", 359),
            Map.entry("asc", 327),
            Map.entry("cv2", 266),
            Map.entry("ws", 238),
            Map.entry("sr", 186),
            Map.entry("fl", 185),
            Map.entry("aida", 167),
            Map.entry("det", 153),
            Map.entry("st", 132),
            Map.entry("sdn", 127),
            Map.entry("x89c4", 120),
            Map.entry("l4", 115),
            Map.entry("cr2", 82),
            Map.entry("nm", 64),
            Map.entry("md", 45),
            Map.entry("pa", 41),
            Map.entry("hm", 35),
            Map.entry("sar", 34),
            Map.entry("pi", 29),
            Map.entry("bs", 23),
            Map.entry("ie", 17),
            Map.entry("ff2", 17),
            Map.entry("pds2", 16),
            Map.entry("td", 11),
            Map.entry("sd2", 7),
            Map.entry("dxa", 2),
            Map.entry("inf2", 2),
            Map.entry("gls", 2));
    private static final int SOL_GAMES = 1194;
    private static final Map<String, Integer> SOL_RESEARCH = Map.ofEntries(
            Map.entry("ac2", 1124),
            Map.entry("gd", 1082),
            Map.entry("sr", 654),
            Map.entry("ff2", 540),
            Map.entry("lwd", 506),
            Map.entry("so2", 497),
            Map.entry("x89c4", 396),
            Map.entry("bs", 369),
            Map.entry("fl", 326),
            Map.entry("hm", 232),
            Map.entry("dn2", 208),
            Map.entry("det", 178),
            Map.entry("aida", 137),
            Map.entry("sdn", 106),
            Map.entry("ws", 97),
            Map.entry("td", 85),
            Map.entry("st", 85),
            Map.entry("md", 49),
            Map.entry("dxa", 48),
            Map.entry("pi", 47),
            Map.entry("ie", 45),
            Map.entry("pa", 45),
            Map.entry("asc", 34),
            Map.entry("sd2", 32),
            Map.entry("ps", 31),
            Map.entry("dd2", 31),
            Map.entry("da", 23),
            Map.entry("pds2", 14),
            Map.entry("cr2", 11),
            Map.entry("gls", 9),
            Map.entry("sar", 8));

    private static final int L1Z1X_GAMES = 897;
    private static final Map<String, Integer> L1Z1X_RESEARCH = Map.ofEntries(
            Map.entry("sdn2", 764),
            Map.entry("gd", 657),
            Map.entry("x89c4", 511),
            Map.entry("hm", 357),
            Map.entry("amd", 347),
            Map.entry("det", 255),
            Map.entry("da", 253),
            Map.entry("asc", 222),
            Map.entry("lwd", 188),
            Map.entry("fl", 181),
            Map.entry("sdn", 168),
            Map.entry("sr", 157),
            Map.entry("st", 143),
            Map.entry("aida", 143),
            Map.entry("is", 136),
            Map.entry("ws", 128),
            Map.entry("dd2", 126),
            Map.entry("cv2", 123),
            Map.entry("inf2", 103),
            Map.entry("md", 91),
            Map.entry("ff2", 75),
            Map.entry("bs", 56),
            Map.entry("pa", 29),
            Map.entry("pds2", 28),
            Map.entry("pi", 21),
            Map.entry("cr2", 19),
            Map.entry("ie", 16),
            Map.entry("td", 14),
            Map.entry("gls", 11),
            Map.entry("sar", 11),
            Map.entry("sd2", 10),
            Map.entry("dxa", 4));

    private static final int NAALU_GAMES = 872;
    private static final Map<String, Integer> NAALU_RESEARCH = Map.ofEntries(
            Map.entry("hcf2", 773),
            Map.entry("gd", 650),
            Map.entry("ng", 552),
            Map.entry("det", 420),
            Map.entry("cv2", 417),
            Map.entry("amd", 284),
            Map.entry("fl", 243),
            Map.entry("x89c4", 242),
            Map.entry("hm", 215),
            Map.entry("lwd", 211),
            Map.entry("md", 205),
            Map.entry("aida", 160),
            Map.entry("ws", 141),
            Map.entry("bs", 134),
            Map.entry("asc", 132),
            Map.entry("sr", 119),
            Map.entry("sdn", 91),
            Map.entry("dd2", 70),
            Map.entry("dn2", 65),
            Map.entry("pa", 59),
            Map.entry("cr2", 57),
            Map.entry("sd2", 51),
            Map.entry("pds2", 50),
            Map.entry("pi", 34),
            Map.entry("inf2", 33),
            Map.entry("da", 28),
            Map.entry("ps", 26),
            Map.entry("td", 12),
            Map.entry("ie", 9),
            Map.entry("gls", 9),
            Map.entry("sar", 9),
            Map.entry("dxa", 8));
    private static final int JOLNAR_GAMES = 1012;
    private static final Map<String, Integer> JOLNAR_RESEARCH = Map.ofEntries(
            Map.entry("gd", 937),
            Map.entry("ers", 856),
            Map.entry("x89c4", 851),
            Map.entry("lwd", 762),
            Map.entry("dn2", 697),
            Map.entry("asc", 684),
            Map.entry("md", 671),
            Map.entry("cv2", 538),
            Map.entry("hm", 521),
            Map.entry("pds2", 514),
            Map.entry("fl", 492),
            Map.entry("sr", 432),
            Map.entry("ws", 413),
            Map.entry("bs", 407),
            Map.entry("da", 320),
            Map.entry("gls", 295),
            Map.entry("ie", 289),
            Map.entry("dd2", 284),
            Map.entry("td", 246),
            Map.entry("ff2", 170),
            Map.entry("scc", 169),
            Map.entry("sd2", 130),
            Map.entry("cr2", 121),
            Map.entry("pi", 118),
            Map.entry("aida", 111),
            Map.entry("sdn", 105),
            Map.entry("det", 104),
            Map.entry("inf2", 76),
            Map.entry("dxa", 38),
            Map.entry("sar", 25),
            Map.entry("pa", 15));
    private static final int YIN_GAMES = 970;
    private static final Map<String, Integer> YIN_RESEARCH = Map.ofEntries(
            Map.entry("yso", 847),
            Map.entry("x89c4", 670),
            Map.entry("gd", 575),
            Map.entry("ie", 448),
            Map.entry("cv2", 318),
            Map.entry("det", 265),
            Map.entry("sr", 258),
            Map.entry("inf2", 234),
            Map.entry("amd", 211),
            Map.entry("bs", 179),
            Map.entry("lwd", 168),
            Map.entry("nm", 156),
            Map.entry("hm", 148),
            Map.entry("ic", 143),
            Map.entry("dn2", 115),
            Map.entry("sdn", 109),
            Map.entry("fl", 92),
            Map.entry("aida", 81),
            Map.entry("ff2", 73),
            Map.entry("ws", 70),
            Map.entry("td", 67),
            Map.entry("cr2", 64),
            Map.entry("sd2", 62),
            Map.entry("pa", 58),
            Map.entry("asc", 54),
            Map.entry("dd2", 53),
            Map.entry("pi", 48),
            Map.entry("md", 47),
            Map.entry("dxa", 32),
            Map.entry("ps", 24),
            Map.entry("pds2", 12),
            Map.entry("da", 11),
            Map.entry("gls", 5),
            Map.entry("sar", 5));
    private static final int WINNU_GAMES = 685;
    private static final Map<String, Integer> WINNU_RESEARCH = Map.ofEntries(
            Map.entry("gd", 505),
            Map.entry("md", 441),
            Map.entry("cv2", 327),
            Map.entry("det", 288),
            Map.entry("amd", 228),
            Map.entry("pds2", 210),
            Map.entry("fl", 206),
            Map.entry("aida", 195),
            Map.entry("lwd", 177),
            Map.entry("asc", 150),
            Map.entry("st", 132),
            Map.entry("sr", 126),
            Map.entry("htp", 120),
            Map.entry("lgf", 111),
            Map.entry("dn2", 110),
            Map.entry("ws", 108),
            Map.entry("ps", 105),
            Map.entry("dd2", 102),
            Map.entry("sdn", 74),
            Map.entry("x89c4", 58),
            Map.entry("gls", 58),
            Map.entry("da", 48),
            Map.entry("ff2", 45),
            Map.entry("nm", 44),
            Map.entry("pa", 36),
            Map.entry("cr2", 27),
            Map.entry("sar", 25),
            Map.entry("hm", 20),
            Map.entry("bs", 20),
            Map.entry("pi", 16),
            Map.entry("inf2", 8),
            Map.entry("sd2", 6),
            Map.entry("ie", 5),
            Map.entry("td", 4),
            Map.entry("dxa", 3));

    private static final int NEKRO_GAMES = 860;
    private static final Map<String, Integer> NEKRO_RESEARCH = Map.ofEntries(
            Map.entry("gd", 773),
            Map.entry("x89c4", 511),
            Map.entry("lwd", 467),
            Map.entry("cv2", 444),
            Map.entry("amd", 424),
            Map.entry("asc", 366),
            Map.entry("sr", 348),
            Map.entry("dn2", 321),
            Map.entry("det", 307),
            Map.entry("st", 265),
            Map.entry("fl", 248),
            Map.entry("md", 234),
            Map.entry("ws", 224),
            Map.entry("bs", 222),
            Map.entry("ps", 201),
            Map.entry("aida", 190),
            Map.entry("nm", 166),
            Map.entry("ie", 164),
            Map.entry("dd2", 152),
            Map.entry("ff2", 152),
            Map.entry("sdn", 150),
            Map.entry("hm", 147),
            Map.entry("cr2", 146),
            Map.entry("da", 143),
            Map.entry("se2", 110),
            Map.entry("td", 99),
            Map.entry("sar", 95),
            Map.entry("pws2", 91),
            Map.entry("pds2", 82),
            Map.entry("mi", 73),
            Map.entry("nes", 72),
            Map.entry("pi", 71),
            Map.entry("as", 66),
            Map.entry("cm", 65),
            Map.entry("ac2", 58),
            Map.entry("mc", 57),
            Map.entry("swa2", 54),
            Map.entry("exo2", 53),
            Map.entry("sdn2", 53),
            Map.entry("inf2", 50),
            Map.entry("helios2", 48),
            Map.entry("ers", 48),
            Map.entry("sd2", 42),
            Map.entry("yso", 42),
            Map.entry("qdn", 39),
            Map.entry("pa", 38),
            Map.entry("nanomachines", 34),
            Map.entry("lw2", 33),
            Map.entry("gls", 32),
            Map.entry("hcf2", 32),
            Map.entry("asn", 32),
            Map.entry("exile2", 31),
            Map.entry("ng", 23),
            Map.entry("cl2", 22),
            Map.entry("so2", 20),
            Map.entry("wg", 17),
            Map.entry("linkship2", 17),
            Map.entry("nf", 17),
            Map.entry("vpw", 15),
            Map.entry("pfa", 15),
            Map.entry("ffac2", 14),
            Map.entry("dt2", 11),
            Map.entry("it", 10),
            Map.entry("executiveorder", 10),
            Map.entry("m2", 9),
            Map.entry("ds", 6),
            Map.entry("so", 6),
            Map.entry("vtx", 6),
            Map.entry("ht2", 6),
            Map.entry("parasite-obs", 5),
            Map.entry("planesplitter-obs", 5),
            Map.entry("mr", 5),
            Map.entry("ah", 4),
            Map.entry("subatomic", 4),
            Map.entry("tcs", 3),
            Map.entry("pm", 3),
            Map.entry("vw", 3),
            Map.entry("radical", 3),
            Map.entry("lgf", 2),
            Map.entry("sc", 2),
            Map.entry("hydrothermal", 2),
            Map.entry("gr", 2),
            Map.entry("htp", 2),
            Map.entry("tp", 1),
            Map.entry("proxima", 1));

    static double nudge(Player seat, String alias) {
        if (FACTIONS_UNDER_TEST.contains(seat.getFaction()) && !testedPriorsOn(seat)) return 0;
        if (!AiExperiments.enabled(seat, Experiment.HUMAN_RESEARCH)) return nudge(seat.getFaction(), alias);
        OptionalDouble rate = HumanResearch.rate(seat.getFaction(), alias);
        if (rate.isEmpty()) return nudge(seat.getFaction(), alias);
        return isSignature(seat, alias) ? signatureNudge(alias, nudge(rate.getAsDouble())) : nudge(rate.getAsDouble());
    }

    static boolean isSignature(Player seat, String alias) {
        return AiExperiments.enabled(seat, Experiment.HUMAN_RESEARCH)
                && seat.getFactionTechs().contains(alias)
                && !WITHOUT_RULES.contains(alias)
                && HumanResearch.rate(seat.getFaction(), alias).orElse(0) >= SIGNATURE_RATE;
    }

    private static double signatureNudge(String alias, double nudge) {
        TechnologyModel tech = Mapper.getTech(alias);
        return tech == null ? nudge : Math.max(nudge, SIGNATURE_VALUE - ResearchPolicy.baseValue(tech));
    }

    static double copyNudge(Player seat, String alias) {
        return testedPriorsOn(seat) ? nudge(seat, alias) : 0;
    }

    private static boolean testedPriorsOn(Player seat) {
        return AiExperiments.enabled(seat, Experiment.FACTION_RESEARCH_PRIORS);
    }

    static double nudge(String faction, String alias) {
        return switch (faction) {
            case "sol" -> nudge(SOL_RESEARCH, SOL_GAMES, alias);
            case "hacan" -> nudge(HACAN_RESEARCH, HACAN_GAMES, alias);
            case "xxcha" -> nudge(XXCHA_RESEARCH, XXCHA_GAMES, alias);
            case "sardakk" -> nudge(SARDAKK_RESEARCH, SARDAKK_GAMES, alias);
            case "letnev" -> nudge(LETNEV_RESEARCH, LETNEV_GAMES, alias);
            case "l1z1x" -> nudge(L1Z1X_RESEARCH, L1Z1X_GAMES, alias);
            case "naalu" -> nudge(NAALU_RESEARCH, NAALU_GAMES, alias);
            case "jolnar" -> nudge(JOLNAR_RESEARCH, JOLNAR_GAMES, alias);
            case "yin" -> nudge(YIN_RESEARCH, YIN_GAMES, alias);
            case "winnu" -> nudge(WINNU_RESEARCH, WINNU_GAMES, alias);
            case "nekro" -> nudge(NEKRO_RESEARCH, NEKRO_GAMES, alias);
            default -> 0;
        };
    }

    private static double nudge(Map<String, Integer> researched, int games, String alias) {
        Integer count = researched.get(alias);
        if (count == null) return 0;
        return nudge((double) count / games);
    }

    private static double nudge(double rate) {
        return WEIGHT * Math.clamp(RATE_SCALE * (rate - TYPICAL_RATE), -WEIGHT, WEIGHT);
    }
}
