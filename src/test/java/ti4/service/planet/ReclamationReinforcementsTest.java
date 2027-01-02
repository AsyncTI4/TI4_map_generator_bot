package ti4.service.planet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

// Reclamation places 1 PDS and 1 space dock "from your reinforcements", so the plastic limits apply.
class ReclamationReinforcementsTest extends BaseTi4Test {

    private static final String LEGENDARY = "primor";

    private Game game;
    private Player winnu;
    private Tile mecatol;
    private Tile elsewhere;
    private final List<String> offeredIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("reclamation-test");
        game.setCcNPlasticLimit(true);
        mecatol = new Tile("18", "000");
        elsewhere = new Tile("19", "101");
        game.setTile(mecatol);
        game.setTile(elsewhere);
        winnu = game.addPlayer("111", "winnu");
        winnu.setFaction(game, "winnu");
        winnu.setColor("red");
        winnu.setUnitsOwned(new HashSet<>(Mapper.getFaction("winnu").getUnits()));
    }

    @Test
    void placesBothWhileBothAreLeft() {
        assertThat(gainControl(mecatol, "mr"))
                .singleElement()
                .asString()
                .contains("1 PDS and 1 space dock have been added to Mecatol Rex");

        assertStructures(mecatol, "mr", 1, 1);
    }

    @Test
    void placesOnlyThePdsWithEverySpaceDockOut() {
        putElsewhere(UnitType.Spacedock, winnu.getUnitCap("sd"));

        assertThat(gainControl(mecatol, "mr"))
                .singleElement()
                .asString()
                .contains("1 PDS has been added to ")
                .doesNotContain("space dock");

        assertStructures(mecatol, "mr", 0, 1);
    }

    @Test
    void placesOnlyTheSpaceDockWithEveryPdsOut() {
        putElsewhere(UnitType.Pds, winnu.getUnitCap("pd"));

        assertThat(gainControl(mecatol, "mr"))
                .singleElement()
                .asString()
                .contains("1 space dock has been added to ")
                .doesNotContain("PDS");

        assertStructures(mecatol, "mr", 1, 0);
    }

    @Test
    void placesAndSaysNothingWithNeitherLeft() {
        putEveryStructureElsewhere();

        assertThat(gainControl(mecatol, "mr")).isEmpty();

        assertStructures(mecatol, "mr", 0, 0);
    }

    @Test
    void gamesWithoutPlasticLimitsAreNotLimited() {
        game.setCcNPlasticLimit(false);
        putEveryStructureElsewhere();

        assertThat(gainControl(mecatol, "mr")).hasSize(1);

        assertStructures(mecatol, "mr", 1, 1);
    }

    @Test
    void twilightsFallLegendaryPlanetsAreLimitedToo() {
        game.setTwilightsFallMode(true);
        Tile legendary = new Tile("65", "102");
        game.setTile(legendary);
        putElsewhere(UnitType.Spacedock, winnu.getUnitCap("sd"));

        assertThat(gainControl(legendary, LEGENDARY)).singleElement().asString().contains("1 PDS has been added to ");

        assertStructures(legendary, LEGENDARY, 0, 1);
    }

    @Test
    void offersToMoveAMissingStructureFromSystemsWithoutOwnCommandToken() {
        putEveryStructureElsewhere();

        gainControl(mecatol, "mr");

        assertThat(offeredIds)
                .contains("reclamationMove_sd_101_wellon_mr", "reclamationMove_pd_101_wellon_mr", "deleteButtons");
    }

    @Test
    void doesNotOfferStructuresFromSystemsWithOwnCommandToken() {
        putEveryStructureElsewhere();
        elsewhere.addCC(Mapper.getCCID(winnu.getColor()));

        gainControl(mecatol, "mr");

        assertThat(offeredIds).isEmpty();
    }

    @Test
    void offersNothingWhileBothAreLeft() {
        putElsewhere(UnitType.Pds, 1);

        gainControl(mecatol, "mr");

        assertThat(offeredIds).isEmpty();
    }

    @Test
    void movesTheChosenStructure() {
        putEveryStructureElsewhere();

        pressMove("reclamationMove_sd_101_wellon_mr");

        assertStructures(mecatol, "mr", 1, 0);
        assertStructures(elsewhere, "wellon", winnu.getUnitCap("sd") - 1, winnu.getUnitCap("pd"));
    }

    // The command token may have been placed after the buttons were posted.
    @Test
    void refusesAMoveFromASystemThatGainedOwnCommandToken() {
        putEveryStructureElsewhere();
        elsewhere.addCC(Mapper.getCCID(winnu.getColor()));

        pressMove("reclamationMove_sd_101_wellon_mr");

        assertStructures(mecatol, "mr", 0, 0);
        assertStructures(elsewhere, "wellon", winnu.getUnitCap("sd"), winnu.getUnitCap("pd"));
    }

    private void pressMove(String buttonId) {
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, Answers.RETURNS_DEEP_STUBS);
        when(event.getComponentId()).thenReturn(buttonId);
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            ReclamationService.moveStructure(event, game, winnu, buttonId);
        }
    }

    private List<String> gainControl(Tile tile, String planet) {
        game.setActiveSystem(tile.getPosition());
        game.setStoredValue("planetsTakenThisRound", "_" + planet);
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);
        when(event.getComponentId()).thenReturn("doneWithTacticalAction");
        List<String> sent = new ArrayList<>();
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class, call -> {
            for (Object argument : call.getArguments()) {
                if (argument instanceof Msg msg) sent.add(msg.build(SupportedLanguage.EN));
                if (argument instanceof List<?> list) collectButtonIds(list);
            }
            return Answers.RETURNS_DEFAULTS.answer(call);
        })) {
            ButtonHelper.exploreDET(winnu, game, event);
        }
        return sent.stream().filter(text -> text.contains("due to your")).toList();
    }

    private void collectButtonIds(List<?> buttons) {
        for (Object item : buttons) {
            if (item instanceof Button button)
                offeredIds.add(button.getCustomId().replace(winnu.factionButtonChecker(), ""));
        }
    }

    private void putEveryStructureElsewhere() {
        putElsewhere(UnitType.Spacedock, winnu.getUnitCap("sd"));
        putElsewhere(UnitType.Pds, winnu.getUnitCap("pd"));
    }

    private void putElsewhere(UnitType type, int count) {
        elsewhere.addUnit("wellon", Units.getUnitKey(type, winnu.getColorID()), count);
    }

    private void assertStructures(Tile tile, String planet, int spaceDocks, int pds) {
        assertThat(tile.getUnitHolders().get(planet).getUnitCount(UnitType.Spacedock, winnu))
                .isEqualTo(spaceDocks);
        assertThat(tile.getUnitHolders().get(planet).getUnitCount(UnitType.Pds, winnu))
                .isEqualTo(pds);
    }
}
