package ti4.service.explore;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the exploration texts of ExploreService (1-7a). Each expected value is the text the old code built,
 * written as its old expression, so English output stays byte-identical.
 */
class ExploreServiceTextTest extends BaseTi4Test {

    private static final String[] ARTICLES = {"none", "the", "some", "an", "a"};

    @Test
    void articleKindMatchesTheOldRules() {
        assertThat(ExploreService.articleKind("frln1", "Freelancers")).isEqualTo("none");
        assertThat(ExploreService.articleKind("lf2", "Local Fabricators")).isEqualTo("none");
        assertThat(ExploreService.articleKind("mirage", "Mirage")).isEqualTo("none");
        assertThat(ExploreService.articleKind("dmz", "Demilitarized Zone")).isEqualTo("the");
        assertThat(ExploreService.articleKind("toe", "Tomb of Emphidia")).isEqualTo("the");
        assertThat(ExploreService.articleKind("ls", "Lazax Survivors")).isEqualTo("some");
        assertThat(ExploreService.articleKind("exp1", "Expedition")).isEqualTo("an");
        assertThat(ExploreService.articleKind("cm1", "Core Mine")).isEqualTo("a");
    }

    @Test
    void foundMatchesTheOldConcatenation() {
        for (String article : ARTICLES) {
            for (String planet : new String[] {null, "Jord"}) {
                String old = "<F> found " + oldArticle(article) + "_Core Mine_"
                        + (planet == null ? "" : " on " + planet) + ".";
                assertThat(en(ExploreService.foundMessage("<F>", article, "Core Mine", planet)))
                        .isEqualTo(old);
            }
        }
    }

    @Test
    void distantSunsFoundMatches() {
        for (String a1 : ARTICLES) {
            for (String a2 : ARTICLES) {
                for (boolean same : new boolean[] {false, true}) {
                    String old = "<F> used <N>**Distant Suns** ability and found " + oldArticle(a1) + "_One_ and "
                            + oldArticle(a2) + "_Two_ on Jord." + (same ? " Auto-resolving." : "");
                    Msg msg = Msg.of("explore.distantSuns.found")
                            .with("faction", Arg.raw("<F>"))
                            .with("naaz", Arg.raw("<N>"))
                            .with("article1", a1)
                            .with("card1", Arg.raw("One"))
                            .with("article2", a2)
                            .with("card2", Arg.raw("Two"))
                            .with("planet", Arg.raw("Jord"))
                            .with("auto", same ? "yes" : "no");
                    assertThat(en(msg)).isEqualTo(old);
                }
            }
        }
    }

    @Test
    void dmzMatchesTheOldBuilder() {
        List<List<String>> lists = List.of(List.of(), List.of("i"), List.of("i", "m"));
        for (List<String> ground : lists) {
            for (List<String> structures : lists) {
                if (ground.isEmpty() && structures.isEmpty()) {
                    continue;
                }
                assertThat(en(dmz(ground, structures))).isEqualTo(oldDmz(ground, structures));
            }
        }
    }

    @Test
    void pluralTextsMatch() {
        for (int tg : new int[] {0, 1, 2}) {
            for (int comm : new int[] {0, 1, 3}) {
                for (int ac : new int[] {0, 1, 4}) {
                    String old = "Resolve _Functioning Base_:\n-# You currently have " + oldPluralize(tg, "trade good")
                            + ", " + comm + "/3 commodit" + (comm == 1 ? "y" : "ies") + ", and " + ac + " action card"
                            + (ac == 1 ? "" : "s") + ".";
                    assertThat(en(Msg.of("explore.functioningBase.resolve")
                                    .with("tg", Arg.count(tg))
                                    .with("commodities", Arg.raw(comm + "/3"))
                                    .with("comm", Arg.count(comm))
                                    .with("ac", Arg.count(ac))))
                            .isEqualTo(old);
                }
                String oldLocal = "<P> please resolve _Local Fabricators_:\n-# You currently have "
                        + oldPluralize(tg, "trade good") + " and " + comm + "/3 commodit" + (comm == 1 ? "y" : "ies")
                        + ".";
                assertThat(en(Msg.of("explore.localFabricators.resolve")
                                .with("player", Arg.raw("<P>"))
                                .with("tg", Arg.count(tg))
                                .with("commodities", Arg.raw(comm + "/3"))
                                .with("comm", Arg.count(comm))))
                        .isEqualTo(oldLocal);
            }
        }
        for (int commod : new int[] {1, 2}) {
            String old = "Convert " + commod + " Commodit" + (commod == 1 ? "y" : "ies") + " Into "
                    + (commod == 1 ? "a " : "") + "Trade Good" + (commod == 1 ? "" : "s");
            assertThat(en(Msg.of("explore.abandonedWarehouses.convert.button").with("count", Arg.count(commod))))
                    .isEqualTo(old);
            String oldResolve = "Resolve _Abandoned Warehouses_:\n-# You currently have " + commod + "/3 commodit"
                    + (commod == 1 ? "y" : "ies") + ".";
            assertThat(en(Msg.of("explore.abandonedWarehouses.resolve")
                            .with("commodities", Arg.raw(commod + "/3"))
                            .with("comm", Arg.count(commod))))
                    .isEqualTo(oldResolve);
        }
        for (int ccs : new int[] {1, 2}) {
            String old = "<P>, your current command tokens are 3/3/2. Use buttons to gain " + ccs + " command token"
                    + (ccs > 1 ? "s" : "") + ".";
            assertThat(en(Msg.of("explore.commandTokens.gain")
                            .with("player", Arg.raw("<P>"))
                            .with("tokens", Arg.raw("3/3/2"))
                            .with("count", Arg.count(ccs))))
                    .isEqualTo(old);
        }
    }

    @Test
    void selectsAndQuirksMatch() {
        assertThat(en(Msg.of("explore.gainedTradeGoods")
                        .with("count", Arg.raw("2"))
                        .with("tgEmoji", Arg.raw("<TG>"))
                        .with("change", Arg.raw("(1 -> 3)"))))
                .isEqualTo("Gained 2<TG> (1 -> 3) ");
        for (boolean force : new boolean[] {false, true}) {
            assertThat(en(Msg.of("explore.frontier.explored")
                            .with("player", Arg.raw("<P>"))
                            .with("force", force ? "yes" : "no")
                            .with("frontier", Arg.raw("<FR>"))
                            .with("tile", Arg.raw("305"))))
                    .isEqualTo("<P>" + (force ? " force" : "") + " explored the <FR>frontier token in tile 305:");
        }
        for (String tile : new String[] {null, "305"}) {
            assertThat(en(Msg.of("explore.mirage.explored")
                            .with("player", Arg.raw("<P>"))
                            .with("cultural", Arg.raw("<C>"))
                            .with("planet", Arg.raw("Mirage"))
                            .with("hasTile", tile == null ? "no" : "yes")
                            .with("tile", Arg.raw(tile == null ? "" : tile))))
                    .isEqualTo("<P> explored the planet <C>Mirage" + (tile == null ? "" : " in tile " + tile + ":"));
        }
        assertThat(en(Msg.of("explore.mirage.saarMechOffer").with("player", Arg.raw("<P>"))))
                .isEqualTo(
                        "<P> you may pay 1 trade good to place 1 "
                                + " mech here.\n-# Do not do this prior to exploring; it is an \"after\", while exploring is a \"when\".");
        assertThat(en(Msg.of("explore.volatileFuelSource.resolve")
                        .with("player", Arg.raw("<P>"))
                        .with("tokens", Arg.raw("3/3/2"))
                        .with("units", Arg.raw("<U>"))))
                .isEqualTo("<P>, please resolve _Volatile Fuel Source_:\n-# Your current command tokens are 3/3/2."
                        + " and you have <U>");
        assertThat(en(Msg.of("explore.autoChoseToResolve")
                        .with("player", Arg.raw("<P>"))
                        .with("card", Arg.raw("Mirage"))))
                .isEqualTo("<P> \"chose\" to resolve _Mirage_.");
        assertThat(en(Msg.of("explore.deckInfo.deck")
                        .with("type", Arg.raw("Cultural"))
                        .with("count", Arg.raw("12"))
                        .with("percent", Arg.raw("8.3%"))))
                .isEqualTo("__Cultural exploration deck__ (12 - 8.3%)");
        assertThat(en(Msg.of("explore.deckInfo.empty"))).isEqualTo("> There are no cards here.");
    }

    private static Msg dmz(List<String> ground, List<String> structures) {
        String kind = structures.isEmpty() ? "ground" : ground.isEmpty() ? "structures" : "both";
        return Msg.of("explore.dmz.yoted")
                .with("player", Arg.raw("<P2>"))
                .with("kind", kind)
                .with("ground", Arg.raw(String.join("", ground)))
                .with("groundCount", Arg.count(ground.size()))
                .with("structures", Arg.raw(String.join("", structures)))
                .with("structureCount", Arg.count(structures.size()));
    }

    // The old StringBuilder logic, minus the leading newline the code still appends itself.
    private static String oldDmz(List<String> groundForces, List<String> structures) {
        StringBuilder message = new StringBuilder();
        if (!groundForces.isEmpty()) {
            message.append("<P2>")
                    .append(", your ")
                    .append(String.join("", groundForces))
                    .append(' ')
                    .append(groundForces.size() == 1 ? "has" : "have")
                    .append(" been yote into space")
                    .append(structures.isEmpty() ? "." : "");
        }
        if (!structures.isEmpty()) {
            message.append(groundForces.isEmpty() ? "<P2>, " : ", and ")
                    .append("your ")
                    .append(String.join("", structures))
                    .append(' ')
                    .append(structures.size() == 1 ? "has" : "have")
                    .append(" been yote into the shadow realm.");
        }
        return message.toString();
    }

    private static String oldArticle(String kind) {
        return switch (kind) {
            case "none" -> "";
            case "the" -> "the ";
            case "some" -> "some ";
            case "an" -> "an ";
            default -> "a ";
        };
    }

    private static String oldPluralize(int count, String word) {
        return count + " " + word + (count == 1 ? "" : "s");
    }

    private static String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, null);
    }
}
