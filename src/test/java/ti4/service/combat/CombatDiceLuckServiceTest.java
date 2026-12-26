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

    private static final String NO_DICE = "No dice have been recorded in this thread yet.";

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
        tile = new Tile("19", "301");
        game.setTile(tile);
    }

    @Test
    void bothSidesAreListedLuckiestFirst() {
        ButtonInteractionEvent event = eventIn("100", ChannelType.GUILD_PUBLIC_THREAD);
        // Two dice on a 9 expect 0.4 hits, four dice on a 6 expect 2.0 hits.
        recordSpaceRoll(sol, event, List.of(die(9, 1), die(9, 2)));
        recordSpaceRoll(winnu, event, List.of(die(6, 6), die(6, 10), die(6, 7), die(6, 1)));

        assertThat(pressButton(event).split("\n"))
                .containsExactly(
                        "__Dice luck in the space combat__",
                        "> " + winnu.getFactionEmoji() + ": 3 of 4 dice hit, 2.0 expected (`+1.0`)",
                        "> " + sol.getFactionEmoji() + ": 0 of 2 dice hit, 0.4 expected (`-0.4`)");
    }

    @Test
    void rollsAddUpWithinAThreadAndStayOutOfOtherThreads() {
        ButtonInteractionEvent event = eventIn("100", ChannelType.GUILD_PUBLIC_THREAD);
        ButtonInteractionEvent otherCombat = eventIn("200", ChannelType.GUILD_PUBLIC_THREAD);
        recordSpaceRoll(sol, event, List.of(die(9, 9)));
        recordSpaceRoll(sol, event, List.of(die(8, 1)));
        recordSpaceRoll(sol, otherCombat, List.of(die(5, 5)));

        assertThat(pressButton(event)).contains("1 of 2 dice hit, 0.5 expected (`+0.5`)");
        assertThat(pressButton(otherCombat)).contains("1 of 1 dice hit, 0.6 expected (`+0.4`)");
    }

    @Test
    void aDieThatAlwaysHitsExpectsExactlyOneHit() {
        ButtonInteractionEvent event = eventIn("100", ChannelType.GUILD_PUBLIC_THREAD);
        recordSpaceRoll(sol, event, List.of(die(-1, 4), die(11, 10)));

        assertThat(pressButton(event)).contains("1 of 2 dice hit, 1.0 expected (`+0.0`)");
    }

    @Test
    void diceOutsideAThreadAreNotRecorded() {
        ButtonInteractionEvent event = eventIn("100", ChannelType.TEXT);
        recordSpaceRoll(sol, event, List.of(die(9, 9)));

        assertThat(pressButton(event)).isEqualTo(NO_DICE);
    }

    @Test
    void aCombatRollIsRecordedInTheThreadItIsRolledIn() {
        ButtonInteractionEvent event = eventIn("100", ChannelType.GUILD_PUBLIC_THREAD);
        tile.addUnit("space", Units.getUnitKey(UnitType.Cruiser, sol.getColorID()), 2);
        tile.addUnit("space", Units.getUnitKey(UnitType.Carrier, winnu.getColorID()), 1);

        rollSpaceCombat(sol, event, 7, 3);

        assertThat(pressButton(event)).contains("1 of 2 dice hit, 0.8 expected (`+0.2`)");
    }

    @Test
    void fogSummaryNamesColorsInsteadOfFactions() {
        game.setFowMode(true);
        ButtonInteractionEvent event = eventIn("100", ChannelType.GUILD_PRIVATE_THREAD);
        recordSpaceRoll(sol, event, List.of(die(9, 9)));

        assertThat(pressButton(event)).doesNotContainIgnoringCase("sol");
    }

    @Test
    void onlyCombatsOfferTheButton() {
        assertThat(combatButtonIds("space")).containsOnlyOnce(CombatDiceLuckService.BUTTON_ID);
        assertThat(combatButtonIds("ground")).containsOnlyOnce(CombatDiceLuckService.BUTTON_ID);
        assertThat(combatButtonIds("justPicture")).doesNotContain(CombatDiceLuckService.BUTTON_ID);
    }

    @Test
    void spaceAndEachPlanetAreSummarizedSeparately() {
        Tile twoPlanets = new Tile("26", "302");
        game.setTile(twoPlanets);
        ButtonInteractionEvent event = eventIn("100", ChannelType.GUILD_PUBLIC_THREAD);
        recordRoll(sol, event, twoPlanets, "space", CombatRollType.combatround, die(9, 9));
        for (UnitHolder planet : twoPlanets.getPlanetUnitHolders()) {
            recordRoll(sol, event, twoPlanets, planet.getName(), CombatRollType.combatround, die(8, 1), die(8, 2));
        }

        String summary = pressButton(event);
        assertThat(summary).containsOnlyOnce("the space combat").contains("1 of 1 dice hit, 0.2 expected (`+0.8`)");
        for (UnitHolder planet : twoPlanets.getPlanetUnitHolders()) {
            String name = Helper.getPlanetRepresentationNoResInf(planet.getName(), game);
            assertThat(summary)
                    .contains("__Dice luck in the ground combat on " + name + "__\n> " + sol.getFactionEmoji()
                            + ": 0 of 2 dice hit, 0.6 expected (`-0.6`)");
        }
    }

    @Test
    void bombardmentCountsTowardsTheBombardedPlanet() {
        Tile twoPlanets = new Tile("26", "302");
        game.setTile(twoPlanets);
        String target = twoPlanets.getPlanetUnitHolders().getLast().getName();
        ButtonInteractionEvent event = eventIn("100", ChannelType.GUILD_PUBLIC_THREAD);
        game.setStoredValue("bombardmentTarget" + sol.getFaction(), target);
        recordRoll(sol, event, twoPlanets, "space", CombatRollType.bombardment, die(5, 5));

        assertThat(pressButton(event))
                .contains("ground combat on " + Helper.getPlanetRepresentationNoResInf(target, game))
                .doesNotContain("the space combat");
    }

    @Test
    void raidingPartiesCountsBothSetsOfDice() {
        Player ghemina = addPlayer("3", "ghemina", "green");
        ghemina.addBreakthrough("gheminabt");
        ghemina.setBreakthroughUnlocked("gheminabt", true);
        tile.addUnit("space", Units.getUnitKey(UnitType.Cruiser, ghemina.getColorID()), 1);
        tile.addUnit("space", Units.getUnitKey(UnitType.Carrier, winnu.getColorID()), 1);
        String cruiser =
                Units.getUnitKey(UnitType.Cruiser, ghemina.getColorID()).asyncID();

        // Whichever set is kept, the summary shows two dice.
        for (Integer[] results : new Integer[][] {{1, 10}, {10, 1}}) {
            ButtonInteractionEvent event = eventIn("10" + results[0], ChannelType.GUILD_PUBLIC_THREAD);
            game.setStoredValue("gheminaRaidingParties_" + ghemina.getColor(), "301|space|" + cruiser);
            rollSpaceCombat(ghemina, event, results);
            assertThat(pressButton(event)).contains("1 of 2 dice hit, 0.8 expected (`+0.2`)");
        }
    }

    @Test
    void fireTeamPressedOutsideTheThreadCountsTowardsTheLastRolledGroundCombat() {
        String planet = tile.getPlanetUnitHolders().getFirst().getName();
        ButtonInteractionEvent thread = eventIn("100", ChannelType.GUILD_PUBLIC_THREAD);
        recordRoll(sol, thread, tile, planet, CombatRollType.combatround, die(8, 1), die(8, 2));
        game.setStoredValue("warFundingRolls" + sol.getFaction(), ";2_8_infantry");

        pressFireTeam(eventIn("actions", ChannelType.TEXT), 8, 3);

        assertThat(pressButton(thread))
                .contains("the ground combat on ")
                .contains("1 of 4 dice hit, 1.2 expected (`-0.2`)");
    }

    @Test
    void fireTeamIsNotCountedTowardsAnOlderCombatWhenTheLastRoundWasRolledOutsideAThread() {
        String planet = tile.getPlanetUnitHolders().getFirst().getName();
        ButtonInteractionEvent thread = eventIn("100", ChannelType.GUILD_PUBLIC_THREAD);
        ButtonInteractionEvent actions = eventIn("actions", ChannelType.TEXT);
        recordRoll(sol, thread, tile, planet, CombatRollType.combatround, die(8, 1));
        recordRoll(sol, actions, tile, planet, CombatRollType.combatround, die(8, 1));
        game.setStoredValue("warFundingRolls" + sol.getFaction(), ";1_8_infantry");

        pressFireTeam(actions, 10);

        assertThat(pressButton(thread)).contains("0 of 1 dice hit");
    }

    @Test
    void courageousCountsTowardsTheSpaceCombatEvenBeforeItsPlayerHasRolled() {
        ButtonInteractionEvent thread = eventIn("100", ChannelType.GUILD_PUBLIC_THREAD);
        game.setActiveSystem("301");
        CombatDiceLuckService.startSpaceCombat(game, sol, tile, thread.getMessageChannel());

        pressCourageous(eventIn("actions", ChannelType.TEXT), 7, 1);

        assertThat(pressButton(thread)).contains("the space combat").contains("1 of 2 dice hit, 0.8 expected");
    }

    @Test
    void courageousIsNotCountedTowardsACombatInAnotherSystem() {
        ButtonInteractionEvent thread = eventIn("100", ChannelType.GUILD_PUBLIC_THREAD);
        CombatDiceLuckService.startSpaceCombat(game, sol, tile, thread.getMessageChannel());
        game.setTile(new Tile("20", "302"));
        game.setActiveSystem("302");

        pressCourageous(eventIn("actions", ChannelType.TEXT), 7, 1);

        assertThat(pressButton(thread)).isEqualTo(NO_DICE);
    }

    private void pressFireTeam(ButtonInteractionEvent event, Integer... results) {
        press(results, () -> ButtonHelper.resolveFireTeam(sol, game, "resolveFireTeam", event));
    }

    private void pressCourageous(ButtonInteractionEvent event, Integer... results) {
        press(
                results,
                () -> ButtonHelperActionCards.resolveCourageousFire(
                        sol, game, event, "courageousFire_cruiser_7_courageous"));
    }

    private static void press(Integer[] results, Runnable handler) {
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class, CALLS_REAL_METHODS)) {
            buttons.when(() -> ButtonHelper.deleteMessage(any())).thenAnswer(_ -> null);
            DiceHelper.withForcedResults(new ArrayDeque<>(List.of(results)), handler);
        }
    }

    private void recordSpaceRoll(Player player, ButtonInteractionEvent event, List<Die> dice) {
        recordRoll(player, event, tile, "space", CombatRollType.combatround, dice.toArray(Die[]::new));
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

    private List<String> combatButtonIds(String groundOrSpace) {
        return StartCombatService.getGeneralCombatButtons(game, "301", sol, winnu, groundOrSpace).stream()
                .map(Button::getCustomId)
                .toList();
    }

    private void rollSpaceCombat(Player player, ButtonInteractionEvent event, Integer... results) {
        Map<UnitModel, Integer> units = CombatRollService.getUnitsInCombat(
                tile, tile.getSpaceUnitHolder(), player, event, CombatRollType.combatround, game);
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
                        event,
                        tile,
                        tile.getSpaceUnitHolder()));
    }

    private String pressButton(ButtonInteractionEvent event) {
        try (var messages = mockStatic(MessageHelper.class)) {
            CombatButtonHandler.showDiceLuck(event, game);
            ArgumentCaptor<String> text = ArgumentCaptor.forClass(String.class);
            messages.verify(() -> MessageHelper.sendMessageToEventChannel(eq(event), text.capture()));
            return text.getValue();
        }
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
