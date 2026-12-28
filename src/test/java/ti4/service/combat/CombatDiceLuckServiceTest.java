package ti4.service.combat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ti4.discord.interactions.buttons.handlers.combat.CombatButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperActionCards;
import ti4.helpers.ButtonHelperTacticalAction;
import ti4.helpers.DiceHelper;
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.Helper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.testUtils.BaseTi4Test;

class CombatDiceLuckServiceTest extends BaseTi4Test {

    private static final String NO_DICE = "No dice have been rolled for this combat yet.";
    private static final String SPACE_TITLE = "__Dice luck in space__";

    private final ButtonInteractionEvent actionsChannel = eventIn("actions", ChannelType.TEXT);
    private final ButtonInteractionEvent thread = eventIn("100", ChannelType.GUILD_PUBLIC_THREAD);

    private Game game;
    private Player sol;
    private Player winnu;
    private Tile tile;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("combat-dice-luck");
        sol = addPlayer("1", "sol", "blue");
        winnu = addPlayer("2", "winnu", "red");
        // Tile 26 has two planets.
        tile = new Tile("26", "301");
        game.setTile(tile);
        startTurn(sol, 1, "301");
    }

    @Test
    void bothSidesAreListedLuckiestFirst() {
        // Two dice on a 9 expect 0.4 hits, four dice on a 6 expect 2.0 hits.
        recordSpaceRoll(sol, die(9, 1), die(9, 2));
        recordSpaceRoll(winnu, die(6, 6), die(6, 10), die(6, 7), die(6, 1));

        assertThat(pressButton(sol).split("\n"))
                .containsExactly(
                        SPACE_TITLE,
                        "> " + winnu.getFactionEmoji() + ": 3 of 4 dice hit, 2.0 expected (`+1.0`)",
                        "> " + sol.getFactionEmoji() + ": 0 of 2 dice hit, 0.4 expected (`-0.4`)");
    }

    @Test
    void aDieThatAlwaysHitsExpectsExactlyOneHit() {
        recordSpaceRoll(sol, die(-1, 4), die(11, 10));

        assertThat(pressButton(sol)).contains("1 of 2 dice hit, 1.0 expected (`+0.0`)");
    }

    @Test
    void rollsInAndOutsideTheThreadAddUp() {
        recordRoll(sol, actionsChannel, tile, "space", CombatRollType.SpaceCannonOffence, die(6, 9));
        recordRoll(sol, thread, tile, "space", CombatRollType.combatround, die(7, 1));

        assertThat(pressButton(sol)).contains("1 of 2 dice hit, 0.9 expected (`+0.1`)");
    }

    @Test
    void aSimulatedRollWithoutAnInteractionIsNotCounted() {
        recordRoll(sol, null, tile, "space", CombatRollType.combatround, die(6, 9));

        assertThat(pressButton(sol)).isEqualTo(NO_DICE);
    }

    @Test
    void aRealCombatRollIsCounted() {
        tile.addUnit("space", Units.getUnitKey(UnitType.Cruiser, sol.getColorID()), 2);
        tile.addUnit("space", Units.getUnitKey(UnitType.Carrier, winnu.getColorID()), 1);

        rollSpaceCombat(sol, 7, 3);

        assertThat(pressButton(sol)).contains("1 of 2 dice hit, 0.8 expected (`+0.2`)");
    }

    @Test
    void spaceAndEachPlanetAreSummarizedSeparately() {
        recordSpaceRoll(sol, die(9, 9));
        for (UnitHolder planet : tile.getPlanetUnitHolders()) {
            recordRoll(sol, thread, tile, planet.getName(), CombatRollType.combatround, die(8, 1), die(8, 2));
        }

        String summary = pressButton(sol);
        assertThat(summary).containsOnlyOnce(SPACE_TITLE).contains("1 of 1 dice hit, 0.2 expected (`+0.8`)");
        for (UnitHolder planet : tile.getPlanetUnitHolders()) {
            assertThat(summary)
                    .contains(planetTitle(planet.getName()) + "\n> " + sol.getFactionEmoji()
                            + ": 0 of 2 dice hit, 0.6 expected (`-0.6`)");
        }
    }

    @Test
    void bombardmentCountsTowardsTheBombardedPlanetWithTheRestOfTheInvasion() {
        String target = tile.getPlanetUnitHolders().getLast().getName();
        game.setStoredValue("bombardmentTarget" + sol.getFaction(), target);
        recordRoll(sol, actionsChannel, tile, "space", CombatRollType.bombardment, die(5, 5));
        recordRoll(winnu, actionsChannel, tile, target, CombatRollType.SpaceCannonDefence, die(6, 1));
        recordRoll(sol, thread, tile, target, CombatRollType.combatround, die(8, 1));

        assertThat(pressButton(sol))
                .startsWith(planetTitle(target))
                .contains("1 of 2 dice hit, 0.9 expected")
                .contains("0 of 1 dice hit, 0.5 expected")
                .doesNotContain(SPACE_TITLE);
    }

    @Test
    void aLaterTurnInTheSameSystemStartsANewCount() {
        recordSpaceRoll(sol, die(9, 9));
        String firstButton = diceLuckButtonId();
        endTurn();
        startTurn(winnu, 1, "301");
        recordSpaceRoll(winnu, die(9, 1));

        assertThat(pressButton(sol, firstButton)).contains("1 of 1 dice hit").doesNotContain("0 of 1");
        assertThat(pressButton(sol)).contains("0 of 1 dice hit").doesNotContain("1 of 1");
    }

    @Test
    void aSecondActivationOfTheSameSystemInOneTurnStartsANewCount() {
        // Fleet Logistics gives the second action, and Unexpected Action has taken the command token back.
        activateSystem(sol, "301");
        recordSpaceRoll(sol, die(9, 9));
        String firstButton = diceLuckButtonId();
        activateSystem(sol, "301");
        recordSpaceRoll(sol, die(9, 1), die(9, 2));

        assertThat(pressButton(sol, firstButton)).contains("1 of 1 dice hit").doesNotContain("0 of 2");
        assertThat(pressButton(sol)).contains("0 of 2 dice hit").doesNotContain("1 of 1");
    }

    @Test
    void anAllyJoiningTheSameActivationKeepsTheCount() {
        // The simultaneous tactical action of alliance mode runs the activation again for the ally.
        activateSystem(sol, "301");
        recordSpaceRoll(sol, die(9, 9));
        activateSystem(winnu, "301");
        recordSpaceRoll(winnu, die(9, 1));

        assertThat(pressButton(sol)).contains("1 of 1 dice hit").contains("0 of 1 dice hit");
    }

    @Test
    void aCombatWithoutAnActivationInALaterTurnStartsANewCount() {
        activateSystem(sol, "301");
        recordSpaceRoll(sol, die(9, 9));
        endTurn();
        startTurn(winnu, 1, "");
        CombatDiceLuckService.onCombatStart(game, tile);
        recordSpaceRoll(winnu, die(9, 1));

        assertThat(pressButton(sol)).contains("0 of 1 dice hit").doesNotContain("1 of 1");
    }

    @Test
    void diceRolledAfterTheTurnEndedStillCountTowardsTheirCombat() {
        activateSystem(sol, "301");
        recordSpaceRoll(sol, die(9, 9));
        String button = diceLuckButtonId();
        endTurn();
        startTurn(winnu, 1, "");
        recordSpaceRoll(winnu, die(9, 1));

        assertThat(pressButton(sol, button)).contains("1 of 1 dice hit").contains("0 of 1 dice hit");
    }

    @Test
    void aCombatStartedOutsideTheActiveSystemDoesNotJoinAnEarlierOne() {
        recordSpaceRoll(sol, die(9, 9));
        endTurn();
        startTurn(winnu, 1, "302");
        CombatDiceLuckService.onCombatStart(game, tile);

        assertThat(pressButton(sol)).isEqualTo(NO_DICE);
    }

    @Test
    void raidingPartiesCountsBothSetsOfDice() {
        Player ghemina = addPlayer("3", "ghemina", "green");
        ghemina.addBreakthrough("gheminabt");
        ghemina.setBreakthroughUnlocked("gheminabt", true);
        tile.addUnit("space", Units.getUnitKey(UnitType.Cruiser, ghemina.getColorID()), 1);
        tile.addUnit("space", Units.getUnitKey(UnitType.Carrier, winnu.getColorID()), 1);
        String selection = "301|space|"
                + Units.getUnitKey(UnitType.Cruiser, ghemina.getColorID()).asyncID();

        // Once the second set is kept, once the first.
        game.setStoredValue("gheminaRaidingParties_" + ghemina.getColor(), selection);
        rollSpaceCombat(ghemina, 1, 10);
        assertThat(pressButton(sol)).contains("1 of 2 dice hit, 0.8 expected (`+0.2`)");
        game.setStoredValue("gheminaRaidingParties_" + ghemina.getColor(), selection);
        rollSpaceCombat(ghemina, 10, 1);
        assertThat(pressButton(sol)).contains("2 of 4 dice hit, 1.6 expected (`+0.4`)");
    }

    @Test
    void fireTeamCountsTowardsTheLastRolledGroundCombat() {
        String planet = tile.getPlanetUnitHolders().getFirst().getName();
        recordSpaceRoll(sol, die(9, 9));
        recordRoll(sol, thread, tile, planet, CombatRollType.combatround, die(8, 1), die(8, 2));
        game.setStoredValue("warFundingRolls" + sol.getFaction(), ";2_8_infantry");

        press(() -> ButtonHelper.resolveFireTeam(sol, game, "resolveFireTeam", actionsChannel), 8, 3);

        assertThat(pressButton(sol))
                .contains(planetTitle(planet) + "\n> " + sol.getFactionEmoji() + ": 1 of 4 dice hit, 1.2 expected");
    }

    @Test
    void courageousCountsTowardsTheSpaceCombatEvenBeforeItsPlayerHasRolled() {
        CombatDiceLuckService.onCombatStart(game, tile);

        press(
                () -> ButtonHelperActionCards.resolveCourageousFire(
                        sol, game, actionsChannel, "courageousFire_cruiser_7_courageous"),
                7,
                1);

        assertThat(pressButton(sol)).contains(SPACE_TITLE).contains("1 of 2 dice hit, 0.8 expected");
    }

    @Test
    void fogSummaryShowsOnlyTheViewersOwnDiceAndNoFactions() {
        game.setFowMode(true);
        recordSpaceRoll(sol, die(9, 9));
        recordSpaceRoll(winnu, die(9, 1));

        assertThat(pressButton(sol))
                .contains("1 of 1 dice hit")
                .contains("only your own dice")
                .doesNotContain("0 of 1")
                .doesNotContainIgnoringCase("sol")
                .doesNotContainIgnoringCase("winnu");
    }

    @Test
    void onlyCombatsOfferTheButton() {
        assertThat(diceLuckButtonIds("space")).hasSize(1);
        assertThat(diceLuckButtonIds("ground")).hasSize(1);
        assertThat(diceLuckButtonIds("justPicture")).isEmpty();
    }

    private void startTurn(Player player, int turnCount, String activeSystem) {
        game.setActivePlayerID(player.getUserID());
        player.setInRoundTurnCount(turnCount);
        game.setActiveSystem(activeSystem);
    }

    private void activateSystem(Player player, String position) {
        press(() ->
                ButtonHelperTacticalAction.selectActiveSystem(player, game, actionsChannel, "ringTile_" + position));
    }

    private void endTurn() {
        game.setActiveSystem("");
    }

    private String planetTitle(String planet) {
        return "__Dice luck on " + Helper.getPlanetRepresentationNoResInf(planet, game) + "__";
    }

    private List<String> diceLuckButtonIds(String groundOrSpace) {
        return StartCombatService.getGeneralCombatButtons(game, "301", sol, winnu, groundOrSpace).stream()
                .map(Button::getCustomId)
                .filter(id -> id.startsWith(CombatDiceLuckService.BUTTON_PREFIX))
                .toList();
    }

    private String diceLuckButtonId() {
        return diceLuckButtonIds("space").getFirst();
    }

    private String pressButton(Player viewer) {
        return pressButton(viewer, diceLuckButtonId());
    }

    private String pressButton(Player viewer, String buttonId) {
        try (var messages = mockStatic(MessageHelper.class)) {
            CombatButtonHandler.showDiceLuck(thread, game, viewer, buttonId);
            ArgumentCaptor<String> text = ArgumentCaptor.forClass(String.class);
            messages.verify(() -> MessageHelper.sendMessageToEventChannel(eq(thread), text.capture()));
            return text.getValue();
        }
    }

    private static void press(Runnable handler, Integer... results) {
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class, CALLS_REAL_METHODS)) {
            buttons.when(() -> ButtonHelper.deleteMessage(any())).thenAnswer(_ -> null);
            DiceHelper.withForcedResults(new ArrayDeque<>(List.of(results)), handler);
        }
    }

    private void recordSpaceRoll(Player player, Die... dice) {
        recordRoll(player, thread, tile, "space", CombatRollType.combatround, dice);
    }

    private void recordRoll(
            Player player,
            ButtonInteractionEvent event,
            Tile combatTile,
            String holder,
            CombatRollType rollType,
            Die... dice) {
        CombatDiceLuckService.recordRoll(
                game, player, event, combatTile, combatTile.getUnitHolders().get(holder), rollType, List.of(dice));
    }

    private void rollSpaceCombat(Player player, Integer... results) {
        Map<UnitModel, Integer> units = CombatRollService.getUnitsInCombat(
                tile, tile.getSpaceUnitHolder(), player, thread, CombatRollType.combatround, game);
        DiceHelper.withForcedResults(
                new ArrayDeque<>(List.of(results)),
                () -> CombatRollService.rollForUnits(
                        units,
                        List.of(),
                        List.of(),
                        List.of(),
                        player,
                        winnu,
                        game,
                        CombatRollType.combatround,
                        thread,
                        tile,
                        tile.getSpaceUnitHolder()));
    }

    private Player addPlayer(String userId, String faction, String color) {
        Player player = game.addPlayer(userId, faction);
        player.setFaction(game, faction);
        player.setColor(color);
        player.setUnitsOwned(new HashSet<>(Mapper.getFaction(faction).getUnits()));
        return player;
    }

    private static Die die(int threshold, int result) {
        return DiceHelper.spoof(threshold, result);
    }

    private static ButtonInteractionEvent eventIn(String channelId, ChannelType type) {
        MessageChannelUnion channel = mock(MessageChannelUnion.class);
        when(channel.getId()).thenReturn(channelId);
        when(((Channel) channel).getType()).thenReturn(type);
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);
        when(event.getMessageChannel()).thenReturn(channel);
        return event;
    }
}
