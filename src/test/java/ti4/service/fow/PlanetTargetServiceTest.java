package ti4.service.fow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.discord.JdaService;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.game.persistence.TestGameHarness;
import ti4.helpers.FoWHelper;
import ti4.service.fow.PlanetTargetService.PlanetTargetSpec;
import ti4.testUtils.BaseTi4Test;

/**
 * Guards the Fog of War rule that a planet may only be offered as a target when the acting player could
 * know it exists: they can see its system, have ever seen its system, or can see its owner's stats.
 *
 * <p>The headline case is {@code targetButtons_includesEverythingTheActorCouldKnowAbout}. Before the fix,
 * the candidate filter discarded tile visibility entirely for any owned planet and kept only planets whose
 * owner's stats were visible - which in a normal fog game is nobody - so every planet-target action card
 * collapsed to showing the player their own planets.
 */
class PlanetTargetServiceTest extends BaseTi4Test {

    private static final String PREFIX = "crippleStep3_" + BlindSelectionService.TBD_FACTION;

    @BeforeEach
    void setUp() {
        JdaService.testingMode = true;
        JdaService.jda = mock(JDA.class);
    }

    private static List<Button> build(Game game, Player actor, PlanetTargetSpec spec) {
        return PlanetTargetService.targetButtons(game, actor, spec, new ArrayList<>());
    }

    private static boolean offers(List<Button> buttons, String planetId) {
        return buttons.stream().anyMatch(b -> (PREFIX + "_" + planetId).equals(b.getCustomId()));
    }

    /**
     * The default fixture is a real saved game, so its players already carry persisted {@code fow_systems}
     * memory. Tests that need "this player has never seen anything" must start from a cleared slate.
     */
    private static void forgetEverything(Player player) {
        player.getFogTiles().clear();
    }

    /** An actor plus a planet that actor genuinely could not know about. */
    private record HiddenCase(Player actor, String planet, Player owner) {}

    /**
     * Finds an actor and a planet the actor could not know about: held by someone else, in a system the actor
     * cannot see, whose owner's stats the actor cannot see either.
     *
     * <p>The fixture is a real saved game, so it is not a given that any particular player is ignorant of any
     * particular opponent - players hold each other's promissory notes, sit in alliances, and have each
     * other's home systems in view. So this searches over every actor rather than assuming the first player
     * works, and the test asserts a case was found rather than silently passing on a vacuous one.
     */
    private static HiddenCase findHiddenCase(Game game) {
        for (Player actor : game.getRealPlayers()) {
            Set<String> visible = FoWHelper.getTilePositionsToShow(game, actor);
            for (Player other : game.getRealPlayers()) {
                if (other == actor || FoWHelper.canSeeStatsOfPlayer(game, other, actor)) continue;
                for (String planet : other.getPlanets()) {
                    Tile tile = game.getTileFromPlanet(planet);
                    if (tile != null && !visible.contains(tile.getPosition())) {
                        return new HiddenCase(actor, planet, other);
                    }
                }
            }
        }
        return null;
    }

    @Test
    void targetButtons_includesEverythingTheActorCouldKnowAbout() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setFowMode(true);

            HiddenCase c = findHiddenCase(game);
            assertThat(c)
                    .as("the default test map should have some player ignorant of some enemy planet")
                    .isNotNull();
            Player actor = c.actor();
            String hidden = c.planet();
            forgetEverything(actor);
            assertThat(offers(build(game, actor, PlanetTargetSpec.of(PREFIX)), hidden))
                    .isFalse();

            // Route 1: scout the system once, then lose sight of it. Memory alone must be enough.
            Tile tile = game.getTileFromPlanet(hidden);
            actor.updateFogTile(tile, null);
            assertThat(FoWHelper.hasEverSeenTile(actor, tile.getPosition())).isTrue();
            assertThat(offers(build(game, actor, PlanetTargetSpec.of(PREFIX)), hidden))
                    .isTrue();

            // Route 2: forget the scout, then learn it instead by seeing the owner's stats (e.g. an alliance).
            forgetEverything(actor);
            assertThat(offers(build(game, actor, PlanetTargetSpec.of(PREFIX)), hidden))
                    .as("clearing fog memory should undo route 1")
                    .isFalse();
            actor.addAllianceMember(c.owner().getFaction());
            assertThat(FoWHelper.canSeeStatsOfPlayer(game, c.owner(), actor)).isTrue();
            assertThat(offers(build(game, actor, PlanetTargetSpec.of(PREFIX)), hidden))
                    .isTrue();

            // Route 3: alwaysInclude bypasses both - an outcome someone already voted for stays selectable.
            var spec = PlanetTargetSpec.of(PREFIX).withAlwaysInclude(Set.of(hidden));
            assertThat(offers(build(game, actor, spec), hidden)).isTrue();
        }
    }

    @Test
    void targetButtons_excludeSelfOwnedDropsOnlyTheActorsPlanets() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setFowMode(true);
            Player actor = game.getRealPlayers().getFirst();
            assertThat(actor.getPlanets()).isNotEmpty();
            String own = actor.getPlanets().getFirst();

            assertThat(offers(build(game, actor, PlanetTargetSpec.of(PREFIX)), own))
                    .isTrue();
            assertThat(offers(build(game, actor, PlanetTargetSpec.of(PREFIX).excludingSelf()), own))
                    .isFalse();
        }
    }

    @Test
    void targetButtons_publicLegalityFiltersTheListAndBlindTargetSurvives() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setFowMode(true);
            Player actor = game.getRealPlayers().getFirst();

            List<Button> all = build(game, actor, PlanetTargetSpec.of(PREFIX));
            List<Button> none = build(game, actor, PlanetTargetSpec.of(PREFIX).where(p -> false));

            assertThat(all.size()).isGreaterThan(none.size());
            // Blind Target survives even when every candidate is filtered out - an empty panel would itself
            // reveal that nothing on the map qualifies.
            assertThat(none)
                    .anyMatch(b -> b.getCustomId() != null && b.getCustomId().startsWith("blindSelection~MDL"));
        }
    }

    @Test
    void targetButtons_outsideFogReturnsTheCallersListUntouched() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setFowMode(false);
            Player actor = game.getRealPlayers().getFirst();

            List<Button> original = new ArrayList<>(List.of(Button.primary("keepMe", "Keep Me")));
            List<Button> result = PlanetTargetService.targetButtons(game, actor, PlanetTargetSpec.of(PREFIX), original);

            assertThat(result).isSameAs(original).hasSize(1);
        }
    }

    @Test
    void targetButtons_labelHidesLiveStatsForRememberedOnlyPlanets() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setFowMode(true);

            HiddenCase c = findHiddenCase(game);
            assertThat(c).isNotNull();
            forgetEverything(c.actor());
            Tile tile = game.getTileFromPlanet(c.planet());
            c.actor().updateFogTile(tile, null);

            String label = build(game, c.actor(), PlanetTargetSpec.of(PREFIX)).stream()
                    .filter(b -> (PREFIX + "_" + c.planet()).equals(b.getCustomId()))
                    .map(Button::getLabel)
                    .findFirst()
                    .orElse(null);

            // Live resources/influence would report attachment changes made since the player last looked.
            assertThat(label).isNotNull().doesNotContain("(").doesNotContain("[DMZ]");
        }
    }

    // ---- resolve: everything that is not a real, owned, legal target comes to nothing ----------

    @Test
    void resolve_returnsNullForNonExistentOrUncontrolledTargets() {
        // Existence guards are unconditional - in fog or out - because they only replace a crash, never
        // change behaviour for an id that previously worked.
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setFowMode(false);
            Player actor = game.getRealPlayers().getFirst();

            assertThat(PlanetTargetService.resolve(game, actor, PREFIX + "_notaplanetatall", null))
                    .isNull();
            assertThat(PlanetTargetService.resolve(
                            game, actor, PREFIX + "_notaplanetatall", PlanetTargetSpec.of(PREFIX), null))
                    .isNull();

            String uncontrolled = game.getTileMap().values().stream()
                    .flatMap(t -> t.getUnitHolders().values().stream())
                    .map(UnitHolder::getName)
                    .filter(name -> game.getTileFromPlanet(name) != null)
                    .filter(name -> game.getPlayerThatControlsPlanet(name, true) == null)
                    .findFirst()
                    .orElse(null);
            assertThat(uncontrolled)
                    .as("the default test map should have at least one uncontrolled planet")
                    .isNotNull();
            assertThat(PlanetTargetService.resolve(game, actor, PREFIX + "_" + uncontrolled, null))
                    .isNull();
        }
    }

    @Test
    void resolve_returnsNullWhenHiddenLegalityFails() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            Player actor = game.getRealPlayers().getFirst();
            String own = actor.getPlanets().getFirst();

            assertThat(PlanetTargetService.resolve(game, actor, PREFIX + "_" + own, t -> true))
                    .isNotNull();
            assertThat(PlanetTargetService.resolve(game, actor, PREFIX + "_" + own, t -> false))
                    .isNull();
        }
    }

    @Test
    void resolve_reRunsThePublicLegalityFilterFromTheSpec() {
        // The whole point: a target typed into Blind Target never passed through the candidate list, so a
        // builder-only filter would be no filter at all for it. resolve() must re-apply the spec.
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setFowMode(true);
            Player actor = game.getRealPlayers().getFirst();
            String own = actor.getPlanets().getFirst();

            var permissive = PlanetTargetSpec.of(PREFIX).where(p -> true);
            var restrictive = PlanetTargetSpec.of(PREFIX).where(p -> false);

            assertThat(PlanetTargetService.resolve(game, actor, PREFIX + "_" + own, permissive, null))
                    .isNotNull();
            assertThat(PlanetTargetService.resolve(game, actor, PREFIX + "_" + own, restrictive, null))
                    .isNull();
        }
    }

    @Test
    void resolve_specDerivedChecksApplyInFogOnly() {
        // Blind Target exists only in fog, so outside it every button id came from the component's own
        // legacy builder, which already applied that component's rules. Re-applying a different rule set
        // here could only diverge from what that builder intended.
        //
        // Not hypothetical: Yin hero's non-fog builder offers a *controlled* space station while its fog spec
        // excludes space stations, and Infiltrate's non-fog builder builds ids from another player's planets,
        // so an unconditional SELF_ONLY fizzled every non-fog play of it. Both broke when this was briefly
        // unconditional.
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            Player actor = game.getRealPlayers().getFirst();
            String own = actor.getPlanets().getFirst();
            var excludeSelf = PlanetTargetSpec.of(PREFIX).excludingSelf();

            game.setFowMode(true);
            assertThat(PlanetTargetService.resolve(game, actor, PREFIX + "_" + own, excludeSelf, null))
                    .as("excludeSelf must reject the actor's own planet in fog")
                    .isNull();

            game.setFowMode(false);
            assertThat(PlanetTargetService.resolve(game, actor, PREFIX + "_" + own, excludeSelf, null))
                    .as("ownership must not apply outside fog")
                    .isNotNull();
            assertThat(PlanetTargetService.resolve(
                            game,
                            actor,
                            PREFIX + "_" + own,
                            PlanetTargetSpec.of(PREFIX).where(p -> false),
                            null))
                    .as("publicLegality must not apply outside fog")
                    .isNotNull();
            assertThat(PlanetTargetService.resolve(
                            game,
                            actor,
                            PREFIX + "_" + own,
                            PlanetTargetSpec.of(PREFIX).selfOnly(),
                            null))
                    .as("SELF_ONLY must not apply outside fog either")
                    .isNotNull();
        }
    }

    // ---- pagination past Discord's 25-buttons-per-message cap -----------------------------------

    @Test
    void targetButtons_paginatesPastTwentyFive() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setFowMode(true);
            Player actor = game.getRealPlayers().getFirst();

            List<String> onMapPlanets = game.getTileMap().values().stream()
                    .flatMap(t -> t.getUnitHolders().values().stream())
                    .filter(uh -> uh instanceof ti4.game.Planet p && !p.isSpaceStation(game))
                    .map(UnitHolder::getName)
                    .distinct()
                    .limit(26)
                    .toList();
            assertThat(onMapPlanets)
                    .as("default test map should have at least 26 non-space-station planets")
                    .hasSizeGreaterThanOrEqualTo(26);

            var spec = PlanetTargetSpec.of(PREFIX).withAlwaysInclude(Set.copyOf(onMapPlanets));
            List<Button> page1 = build(game, actor, spec);

            assertThat(page1).hasSizeLessThanOrEqualTo(25);
            assertThat(page1)
                    .as("a page-25+ list must offer a Next Page button")
                    .anyMatch(b -> b.getCustomId() != null && b.getCustomId().startsWith(PREFIX + "page"));
        }
    }

    @Test
    void targetButtons_belowTheCapIsUnpaginated() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setFowMode(true);
            Player actor = game.getRealPlayers().getFirst();
            String own = actor.getPlanets().getFirst();

            // selfOnly bounds the candidate set to the actor's own planets - always small.
            List<Button> buttons =
                    build(game, actor, PlanetTargetSpec.of(PREFIX).selfOnly());

            assertThat(offers(buttons, own)).isTrue();
            assertThat(buttons)
                    .noneMatch(b -> b.getCustomId() != null && b.getCustomId().contains("page"));
        }
    }

    /**
     * A resolve handler receives {@code buttonID} only after {@code ListenerContext.checkFinsFactionChecker}
     * has already stripped a leading {@code FFCC_<faction>_} gate from it - real target press or page-nav
     * press alike. A spec built from {@code player.factionButtonChecker() + "somePrefix"} (Yin hero, Vyserix,
     * the shared coexistence sink, ...) therefore has a {@code pageNavPrefix} the resolve handler will never
     * see intact. Pins the fix: {@code pageNumberFor} must match against the same stripped form, or a nav
     * press from an FFCC_-gated spec is never recognized as one and silently falls through to fizzle.
     */
    @Test
    void pageNumberFor_matchesAnFfccGatedPrefixAfterTheFrameworkStripsIt() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            Player actor = game.getRealPlayers().getFirst();
            var spec = PlanetTargetSpec.of(actor.factionButtonChecker() + "someCardStep3");

            // The id as it exists on Discord - what NewStuffHelper.buttonPagination actually builds.
            String asBuiltForDiscord = spec.buttonPrefix() + "page1";
            // The id as a resolve handler actually receives it, gate already stripped by the framework.
            String asSeenByHandler = asBuiltForDiscord.replace("FFCC_" + actor.getFaction() + "_", "");

            assertThat(asBuiltForDiscord)
                    .as("sanity: the two forms actually differ")
                    .isNotEqualTo(asSeenByHandler);
            assertThat(PlanetTargetService.pageNumberFor(asSeenByHandler, actor, spec))
                    .as("must recognize the post-strip form, since that's the only form a handler ever sees")
                    .isEqualTo(1);
            assertThat(PlanetTargetService.pageNumberFor("someCardStep3_realplanetid", actor, spec))
                    .as("an ordinary target press must not be misread as a page press")
                    .isNull();
        }
    }

    /**
     * Dummy and NPC seats gate their buttons with {@code dummyPlayerSpoof<faction>_} instead of
     * {@code FFCC_<faction>_}. The router strips that envelope too, so a page press from a dummy seat must be
     * recognized after the same strip, or it falls through to resolve and fizzles.
     */
    @Test
    void pageNumberFor_matchesADummySpoofedPrefixAfterTheFrameworkStripsIt() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            Player actor = game.getRealPlayers().getFirst();
            var spec = PlanetTargetSpec.of(actor.dummyPlayerSpoof() + "someCardStep3");

            String asBuiltForDiscord = spec.buttonPrefix() + "page1";
            String asSeenByHandler = asBuiltForDiscord.replace(actor.dummyPlayerSpoof(), "");

            assertThat(PlanetTargetService.pageNumberFor(asSeenByHandler, actor, spec))
                    .isEqualTo(1);
        }
    }

    /**
     * A different, previously-live bug in the same family: several callers (Yin hero, shrineView,
     * resolveSeethe, vyserixHeroAttach) register their resolve handler under {@code "someCard_"} (a
     * trailing underscore) while their spec's {@code buttonPrefix} is just {@code "someCard"} - the
     * underscore only ever appears because a REAL target press inserts it manually before the planet id
     * ({@code buttonPrefix + "_" + planetId}). The nav id has no such manual insertion
     * ({@code pageNavPrefix + "page" + N}), so without {@code withPageNavPrefix} it comes out as
     * "someCardpage1", which does not start with "someCard_" - the routing framework never dispatches it to
     * any handler at all, and the Next Page button silently does nothing on Discord.
     */
    @Test
    void targetButtonsPage_navIdIsRoutableWhenTheHandlerRequiresATrailingUnderscoreTheBasePrefixLacks() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setFowMode(true);
            Player actor = game.getRealPlayers().getFirst();

            List<String> onMapPlanets = game.getTileMap().values().stream()
                    .flatMap(t -> t.getUnitHolders().values().stream())
                    .filter(uh -> uh instanceof ti4.game.Planet p && !p.isSpaceStation(game))
                    .map(UnitHolder::getName)
                    .distinct()
                    .limit(26)
                    .toList();
            assertThat(onMapPlanets).hasSizeGreaterThanOrEqualTo(26);

            // "someCard" (no underscore) is the buttonPrefix; the handler is registered as "someCard_".
            var spec = PlanetTargetSpec.of("someCard")
                    .withAlwaysInclude(Set.copyOf(onMapPlanets))
                    .withPageNavPrefix("someCard_");

            List<Button> page0 = PlanetTargetService.targetButtonsPage(game, actor, spec, 0);
            String navId = page0.stream()
                    .map(Button::getCustomId)
                    .filter(id -> id != null && id.contains("page"))
                    .findFirst()
                    .orElse(null);
            assertThat(navId)
                    .as("the built nav id must actually start with the registered handler's prefix")
                    .isNotNull()
                    .startsWith("someCard_");

            assertThat(PlanetTargetService.pageNumberFor(navId, actor, spec))
                    .as("and the parser must recognize exactly that id as a page press")
                    .isEqualTo(1);
            assertThat(PlanetTargetService.pageNumberFor("someCard_" + onMapPlanets.getFirst(), actor, spec))
                    .as("while an ordinary target press sharing the same buttonPrefix stays a target press")
                    .isNull();
        }
    }

    @Test
    void ownerFromSegment_readsTargetAndPageIdsAndRejectsOtherTokens() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            Player owner = game.getRealPlayers().getFirst();
            String token = "sporefallTarget_";
            String planet = owner.getPlanets().stream().findFirst().orElse("mr");

            assertThat(PlanetTargetService.ownerFromSegment(game, token + owner.getColor() + "_" + planet, token))
                    .isSameAs(owner);
            assertThat(PlanetTargetService.ownerFromSegment(game, token + owner.getColor() + "page2", token))
                    .isSameAs(owner);
            // Older non-fog ids carry the faction rather than the color.
            assertThat(PlanetTargetService.ownerFromSegment(game, token + owner.getFaction() + "_" + planet, token))
                    .isSameAs(owner);
            assertThat(PlanetTargetService.ownerFromSegment(game, "otherToken_" + owner.getColor() + "_x", token))
                    .isNull();
            assertThat(PlanetTargetService.ownerFromSegment(game, token + "nobody_" + planet, token))
                    .isNull();
        }
    }

    // ---- the shared fizzle pool ---------------------------------------------------------------

    @Test
    void russianFizzleMessagesUseOneTranslatedPool() {
        Game poolGame = new Game();
        poolGame.newGameSetup();
        poolGame.setLanguage("ru");
        var messages = PlanetTargetService.messagePool(poolGame);
        assertThat(messages).hasSize(20).allSatisfy(line -> assertThat(line).doesNotContainPattern("[a-zA-Z]"));
        assertThat(messages).contains(PlanetTargetService.fizzleMessage(poolGame));
    }

    @Test
    void fizzleMessages_comeFromOneSharedPoolAndNeverNameAReason() {
        Game poolGame = new Game();
        poolGame.newGameSetup();
        assertThat(PlanetTargetService.messagePool(poolGame)).isNotEmpty();
        for (int i = 0; i < 30; i++) {
            assertThat(PlanetTargetService.messagePool(poolGame)).contains(PlanetTargetService.fizzleMessage(poolGame));
        }
        // The pool is drawn from for a genuine no-op as well as an illegal target, so no line may hint at
        // which of the two happened.
        for (String message : PlanetTargetService.messagePool(poolGame)) {
            assertThat(message.toLowerCase())
                    .doesNotContain("invalid")
                    .doesNotContain("not valid")
                    .doesNotContain("cannot")
                    .doesNotContain("no longer")
                    .doesNotContain("does not exist")
                    .doesNotContain("unowned");
        }
    }
}
