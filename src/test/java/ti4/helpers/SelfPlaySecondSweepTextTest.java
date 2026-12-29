package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.Mapper;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.tech.ListTechService;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the English texts the second Russian self-play sweep found, written as the old English expressions.
 * Each Russian row must also render without falling back to English.
 */
class SelfPlaySecondSweepTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static void assertBoth(Msg msg, String oldEnglish) {
        assertThat(msg.build(SupportedLanguage.EN)).isEqualTo(oldEnglish);
        assertThat(msg.build(SupportedLanguage.RU))
                .isNotEqualTo(oldEnglish)
                .doesNotContain("{")
                .containsPattern("[а-яА-Я]");
    }

    @Test
    void mindsieve() {
        String mindsieve = Mapper.getBreakthrough("naalubt").getNameRepresentation();
        assertBoth(
                Msg.of("faction.mindsieve.offer")
                        .with("player", P)
                        .with("mindsieve", Arg.raw(mindsieve))
                        .with("target", "blue")
                        .with("strategyCard", Arg.model(ModelType.STRATEGY_CARD, "pok3politics")),
                P + " since you have " + mindsieve + " you may send a promissory note to blue instead of spending a"
                        + " command token to follow **Politics**. If you wish to do so, please choose which promissory"
                        + " note to send.");
        for (boolean franken : List.of(true, false)) {
            assertBoth(
                    Msg.of("faction.mindsieve.hubris")
                            .with("franken", franken ? "yes" : "no")
                            .with("ability", Arg.model(ModelType.ABILITY, "hubris"))
                            .with("note", "Alliance"),
                    String.format(
                            "\n-# Since they %s, you cannot send them your _Alliance_ promissory note.",
                            franken ? "have the **Hubris** ability" : "are playing Mahact"));
        }
        assertBoth(Msg.of("faction.mindsieve.send.button").with("note", "Alliance"), "Send Alliance");
        assertBoth(
                Msg.of("faction.mindsieve.decline.button")
                        .with("mindsieve", Arg.model(ModelType.BREAKTHROUGH, "naalubt")),
                "Decline Mindsieve");
        assertBoth(
                Msg.of("faction.mindsieve.sent")
                        .with("player", P)
                        .with("target", "blue")
                        .with("mindsieve", Arg.raw(mindsieve))
                        .with("strategyCard", "Politics"),
                P + " sent a promissory note to blue via " + mindsieve + " to perform the secondary ability of"
                        + " **Politics** without spending a command token.");
        assertBoth(
                Msg.of("faction.mindsieve.failed").with("mindsieve", Arg.model(ModelType.BREAKTHROUGH, "naalubt")),
                "Failed to send promissory note using _Mindsieve_. Are you sure you still have that promissory note in"
                        + " your hand?");
    }

    @Test
    void yinAscendantAndIconoclast() {
        assertBoth(
                Msg.of("common.yinAscendant.none").with("player", P),
                P + " cannot gain a new commander, as all commanders are already in play.");
        assertBoth(
                Msg.of("common.yinAscendant.gained")
                        .with("player", P)
                        .with("breakthrough", Arg.model(ModelType.BREAKTHROUGH, "yinbt"))
                        .with("leader", "Brother Omar"),
                P + " has used _Yin Ascendant_ to acquire a new commander, Brother Omar!");
        String unit = Mapper.getUnit("naalu_mech_te").getNameRepresentation();
        assertBoth(
                Msg.of("faction.iconoclast.deploy").with("player", P).with("unit", Arg.raw(unit)),
                P + ", you have " + unit + ", and somebody just drew a relic."
                        + " You may use the buttons to DEPLOY 1 Iconoclast onto a planet you control:");
        assertBoth(Msg.of("faction.iconoclast.decline.button"), "Decline To Deploy Mech");
    }

    @Test
    void queuedSecrets() {
        for (boolean second : List.of(true, false)) {
            assertBoth(
                    Msg.of("common.queuedSecret.drew")
                            .with("player", P)
                            .with("strategyCard", Arg.model(ModelType.STRATEGY_CARD, "pok8imperial"))
                            .with("second", second ? "yes" : "no")
                            .with("ability", Arg.model(ModelType.ABILITY, "plausible_deniability")),
                    P + " drew their queued secret objective from **Imperial**. "
                            + (second ? " Drew a second secret objective due to **Plausible Deniability**." : ""));
        }
        assertBoth(Msg.of("common.queuedSecret.yours").with("player", P), P + " you drew your queued secret.");
        assertBoth(
                Msg.of("common.queuedSecret.blocker")
                        .with("player", P)
                        .with("strategyCard", Arg.model(ModelType.STRATEGY_CARD, "pok8imperial")),
                P + " is the one the game is currently waiting on before advancing to the next player, with regards to"
                        + " queued **Imperial** follows.");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 5})
    void malliceConversion(int commodities) {
        assertBoth(
                Msg.of("planet.mallice.converted")
                        .with("player", P)
                        .with("count", commodities)
                        .with("before", 3)
                        .with("after", 3 + commodities),
                P + " converted their " + commodities + " commodit" + (commodities == 1 ? "y" : "ies") + " to "
                        + (commodities == 1 ? "a trade good" : commodities + " trade goods") + " (trade goods: 3->"
                        + (3 + commodities) + ").");
    }

    @Test
    void planetAndTechnologyTexts() {
        assertBoth(
                Msg.of("planet.mallice.exhausted")
                        .with("player", P)
                        .with("planet", Arg.model(ModelType.PLANET, "mallice"))
                        .with("gain", "(1->3)"),
                P + " exhausted Mallice ability and gained trade goods (1->3).");
        assertBoth(
                Msg.of("faction.jolnarHero.chooseTech").with("player", P).with("status", "no"),
                P + ", please choose the technology you wish to acquire.");
        assertBoth(
                Msg.of("faction.jolnarHero.chooseTech").with("player", P).with("status", "yes"),
                P + ", please choose the technology you wish to acquire. It must contain exactly 1 more prerequisite"
                        + " than the technology you are swapping out.");
        assertBoth(
                Msg.of("planet.industrex.chooseTile").with("unit", Arg.emoji(UnitEmojis.carrier)),
                "Choose a tile in which to place your " + UnitEmojis.carrier);
        assertBoth(
                Msg.of("common.playerPromissory.researchAgreement")
                        .with("player", P)
                        .with("tech", Arg.raw("_Antimass Deflectors_"))
                        .with("note", Arg.model(ModelType.PROMISSORY_NOTE, "ra")),
                P + " acquired the technology _Antimass Deflectors_ via _Research Agreement_.");
        assertBoth(
                Msg.of("leader.readiedPlanet.byYou").with("player", P).with("planet", "Meer (0/4)"),
                P + ", you readied Meer (0/4).");
        assertBoth(
                Msg.of("leader.readiedPlanet.yours").with("player", P).with("planet", "Meer (0/4)"),
                P + " your planet Meer (0/4) was readied.");
        assertBoth(
                Msg.of("leader.readiedPlanet.removeInfantry").with("player", P),
                P + " you have the opportunity to remove 1 of the infantry on the readied planet if you wish.");
        assertBoth(
                Msg.of("explore.relicDraw.choose").with("player", P),
                P + ", please choose the relic that you wish to draw. The relic text is reproduced for your"
                        + " convenience.");
    }

    @ParameterizedTest
    @EnumSource(
            value = UnitType.class,
            names = {"Fighter", "Destroyer", "Cruiser", "Carrier", "Dreadnought", "Flagship", "Warsun"})
    void industrexButtons(UnitType type) {
        assertBoth(
                Msg.of("planet.industrex.place.button")
                        .with("type", type.plainName())
                        .with("name", type.humanReadableName()),
                "Place " + type.humanReadableName());
    }

    @Test
    void entropicScar() {
        assertBoth(
                Msg.of("tech.entropicScar.noTokens").with("player", P),
                P + ", you seem to have misplaced your strategy tokens, and cannot use the Entropic Scar anomaly.");
        assertBoth(
                Msg.of("tech.entropicScar.alreadyOwned").with("player", P).with("tech", "Neuroglaive"),
                P + ", you already have Neuroglaive");
        Msg gained = Msg.of("tech.entropicScar.gained")
                .with("player", P)
                .with("tech", "Neuroglaive")
                .with("scrambledScepter", "Scepter of Emelpar")
                .with("before", 3)
                .with("after", 2);
        assertBoth(
                gained.with("scepter", "yes"),
                P + ", you gained Neuroglaive using the Entropic Scar anomaly. Exhausted the _Scepter of Emelpar_.");
        assertBoth(
                gained.with("scepter", "no"),
                P + ", you gained Neuroglaive using the Entropic Scar anomaly. Spent 1 token from their strategy pool"
                        + " (3->2).");
    }

    @Test
    void deepgloomExploreAndRules() {
        Arg.Value scheming = Arg.model(ModelType.ABILITY, "scheming");
        assertBoth(
                Msg.of("faction.deepgloom.revoke.button")
                        .with("ability", scheming)
                        .with("player", "Hacan"),
                "Revoke Scheming For Hacan");
        assertBoth(
                Msg.of("faction.deepgloom.allow.button")
                        .with("ability", scheming)
                        .with("player", "Hacan"),
                "Allow Scheming For Hacan");
        Msg spent = Msg.of("explore.localFab.spent.reaction").with("planet", "Meer");
        assertBoth(spent.with("spent", "commodity"), "Spent a commodity for a mech on Meer.");
        assertBoth(spent.with("spent", "tradeGood"), "Spent a trade good for a mech on Meer.");
        assertBoth(
                spent.with("spent", "darkPact"),
                "Spent a commodity (though you may wish to manually spend a trade good instead because of _Dark Pact_)"
                        + " for a mech on Meer.");
        assertBoth(
                Msg.of("explore.localFab.nothingToSpend"),
                "Didn't have any commodities or trade goods to spend, so no mech has been placed.");
        assertBoth(
                Msg.of("setup.thundersEdge.draftRules").with("ping", P),
                "Hello " + P + "!\nIt looks like you are playing with Thunder's Edge. Since it's new, you might like"
                        + " some of the rules posted here for your convenience:");
        assertBoth(
                Msg.of("setup.thundersEdge.fractureRules").with("ping", P),
                "Hello " + P + "!\nIt looks like The Fracture has spawned, and since it's a new feature you might like"
                        + " some of the rules posted here for your convenience:");
    }

    @Test
    void agendaNotes() {
        assertNote("commandTokens", "Command tokens: <list>");
        assertNote("wormholeResearch.researchOnly", "Research without losing ships: <list>");
        assertNote("armsReduction.losses", "For: <list>", "For: nobody loses ships.");
        assertNote(
                "plowshares.destroyed",
                "For: infantry destroyed and trade goods gained: <list>",
                "For: infantry destroyed and trade goods gained: none.");
        assertNote("plowshares.placed", "Against: infantry placed: <list>", "Against: infantry placed: none.");
        assertNote("defenseAct.losses", "Against: loses 1 PDS: <list>", "Against: nobody has a PDS.");
        assertNote(
                "wormholeRecon.placed",
                "Against: command tokens placed: <list>",
                "Against: command tokens placed: none.");
        assertNote("rearmament.mechs", "Mechs on the board: <list>");
        assertNote("regulations.fleets", "Fleet pools: <list>");
        assertNote("standardization.changes", "Command token change if elected: <list>");
        assertNote("sanctions.losses", "Action cards lost (For/Against): <list>");
        assertNote("schematics.owners", "War sun technology: <list>", "War sun technology: nobody owns one.");
        assertNote("economicEquality.tradeGoods", "Trade goods: <list>");
        assertBoth(
                Msg.of("agenda.revealNotes.wormholeResearch.noShips"),
                "For: no ships in alpha or beta wormhole systems.");
        assertBoth(Msg.of("agenda.revealNotes.travelBan.noPds"), "Against: no PDS in or adjacent to wormhole systems.");
        assertBoth(Msg.of("agenda.revealNotes.travelBan.destroyed"), "Against: PDS destroyed");
        assertBoth(
                Msg.of("agenda.revealNotes.wormholeResearch.destroyed")
                        .with("resources", Arg.emoji(MiscEmojis.resources)),
                "For: " + MiscEmojis.resources + " resources of ships destroyed");
        Msg exhausted = Msg.of("agenda.revealNotes.armsReduction.exhausted")
                .with("resources", "R")
                .with("influence", "I")
                .with("list", "<N> 2/3");
        assertBoth(exhausted.with("empty", "no"), "Against: R/I exhausted next strategy phase: <N> 2/3");
        assertBoth(exhausted.with("empty", "yes"), "Against: R/I exhausted next strategy phase: none.");
    }

    @Test
    void agendaNoteCounts() {
        assertShipsLost(1, 0, "1 dreadnought");
        assertShipsLost(0, 2, "2 cruisers");
        assertShipsLost(3, 1, "3 dreadnoughts and 1 cruiser");
        for (int cards : List.of(0, 1, 5)) {
            assertBoth(
                    Msg.of("agenda.revealNotes.schematics.owner")
                            .with("player", P)
                            .with("count", cards),
                    P + " (" + StringHelper.pluralize(cards, "action card") + ")");
        }
        Msg fleet = Msg.of("agenda.revealNotes.regulations.fleet").with("player", P);
        assertBoth(fleet.with("fleet", 6).with("exceeds", "yes").with("over", 2), P + " 6 (For: -2)");
        assertThat(fleet.with("fleet", 3).with("exceeds", "no").with("over", 0).build(SupportedLanguage.EN))
                .isEqualTo(P + " 3");
    }

    /** Technology buttons carried the raw English name, so a Russian game mixed both languages in one prompt. */
    @Test
    void technologyButtonsUseTheGameLanguage() {
        assertThat(techButtonLabel("en")).isEqualTo(Mapper.getTech("amd").getName());
        assertThat(techButtonLabel("ru"))
                .isEqualTo(Mapper.getTech("amd").localizedName(SupportedLanguage.RU))
                .containsPattern("[а-яА-Я]");
    }

    private static String techButtonLabel(String language) {
        Game game = new Game();
        game.setName("second-sweep-" + language);
        game.setLanguage(language);
        Player player = game.addPlayer("200000000000000001", "Sol");
        player.setFaction("sol");
        player.setColor("blue");
        List<Button> buttons =
                ListTechService.getTechButtons(new ArrayList<>(List.of(Mapper.getTech("amd"))), player, "free");
        return buttons.getFirst().getLabel();
    }

    @Test
    void agendaOutcomeNamesUseTheGameLanguage() {
        assertOutcomeName("Agenda_Elect Strategy Card_1", "1", "Leadership");
        assertOutcomeName(
                "Law_Elect Law_1", "mutiny", Mapper.getAgenda("mutiny").getName());
        assertOutcomeName(
                "Law_Elect Secret_1", "ans", Mapper.getSecretObjective("ans").getName());
        assertOutcomeName(
                "Law_Elect unit upgrade_1", "cr2", Mapper.getTech("cr2").getName());
    }

    private static void assertOutcomeName(String agendaInfo, String outcome, String oldEnglish) {
        Game game = new Game();
        game.setStrategyCardSet("pok");
        game.setCurrentAgendaInfo(agendaInfo);
        assertThat(AgendaHelper.getAgendaOutcomeName(game, outcome, true)).isEqualTo(oldEnglish);
        game.setLanguage("ru");
        assertThat(AgendaHelper.getAgendaOutcomeName(game, outcome, true))
                .isNotEqualTo(oldEnglish)
                .containsPattern("[а-яА-Я]");
    }

    private static void assertShipsLost(int dreadnoughts, int cruisers, String oldEnglish) {
        assertBoth(
                Msg.of("agenda.revealNotes.armsReduction.ships")
                        .with("dreadnoughts", dreadnoughts)
                        .with("both", dreadnoughts > 0 && cruisers > 0 ? "yes" : "no")
                        .with("cruisers", cruisers),
                oldEnglish);
    }

    private static void assertNote(String key, String oldEnglish) {
        assertBoth(
                Msg.of("agenda.revealNotes." + key)
                        .with("list", Arg.raw("<list>"))
                        .with("empty", "no"),
                oldEnglish);
    }

    private static void assertNote(String key, String oldEnglish, String oldEnglishWhenEmpty) {
        assertNote(key, oldEnglish);
        assertBoth(
                Msg.of("agenda.revealNotes." + key).with("list", Arg.raw("")).with("empty", "yes"),
                oldEnglishWhenEmpty);
    }
}
