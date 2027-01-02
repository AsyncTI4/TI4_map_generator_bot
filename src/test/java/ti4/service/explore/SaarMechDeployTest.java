package ti4.service.explore;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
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
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.Constants;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

// Scavenger Zeta: "After you gain control of a planet, you may spend 1 trade good to place 1 mech on that planet."
class SaarMechDeployTest extends BaseTi4Test {

    private Game game;
    private Player saar;
    private Tile wellon;
    private Tile emptySpace;
    private final List<String> sentTexts = new ArrayList<>();
    private final List<String> sentButtonIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("saar-mech-test");
        game.setCcNPlasticLimit(true);
        game.setPhaseOfGame("action");
        wellon = new Tile("19", "101");
        emptySpace = new Tile("47", "102");
        game.setTile(wellon);
        game.setTile(emptySpace);
        saar = game.addPlayer("111", "saar");
        saar.setFaction(game, "saar");
        saar.setColor("red");
        saar.setUnitsOwned(new HashSet<>(Mapper.getFaction("saar").getUnits()));
        game.setActivePlayerID(saar.getUserID());
        saar.addPlanet("wellon");
        saar.setTg(2);
    }

    @Test
    void gainingMirageOffersTheMechOnce() {
        game.setExploreDeck(new ArrayList<>(List.of("crf1")));

        recordingMessages(() -> ExploreService.resolveExplore(
                pressOf("resolve_explore_mirage"), Constants.MIRAGE, emptySpace, null, "explored", saar, game));

        assertThat(saar.getPlanets()).contains(Constants.MIRAGE);
        assertThat(sentButtonIds.stream().filter(id -> id.contains("saarMechRes_")))
                .containsExactly("saarMechRes_mirage");
    }

    @Test
    void spendsATradeGoodToPlaceAMechWhileOneIsLeft() {
        putMechsInSpace(saar.getUnitCap("mf") - 1);

        pressDeploy();

        assertThat(mechsOnWellon()).isEqualTo(1);
        assertThat(saar.getTg()).isEqualTo(1);
    }

    @Test
    void refusesWithoutSpendingWhenNoMechIsLeft() {
        putMechsInSpace(saar.getUnitCap("mf"));

        pressDeploy();

        assertThat(mechsOnWellon()).isZero();
        assertThat(saar.getTg()).isEqualTo(2);
        assertThat(sentTexts).singleElement().asString().contains("no mech left in your reinforcements");
    }

    @Test
    void gamesWithoutPlasticLimitsAreNotLimited() {
        game.setCcNPlasticLimit(false);
        putMechsInSpace(saar.getUnitCap("mf"));

        pressDeploy();

        assertThat(mechsOnWellon()).isEqualTo(1);
        assertThat(saar.getTg()).isEqualTo(1);
    }

    private void pressDeploy() {
        recordingMessages(() -> ButtonHelperFactionSpecific.placeSaarMech(
                saar, game, pressOf("saarMechRes_wellon"), "saarMechRes_wellon"));
    }

    private static ButtonInteractionEvent pressOf(String buttonId) {
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);
        when(event.getComponentId()).thenReturn(buttonId);
        return event;
    }

    private void putMechsInSpace(int count) {
        emptySpace.addUnit(Constants.SPACE, Units.getUnitKey(UnitType.Mech, saar.getColorID()), count);
    }

    private int mechsOnWellon() {
        return wellon.getUnitHolders().get("wellon").getUnitCount(UnitType.Mech, saar);
    }

    private void recordingMessages(Runnable action) {
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class, call -> {
            for (Object argument : call.getArguments()) {
                if (argument instanceof Msg msg) sentTexts.add(msg.build(SupportedLanguage.EN));
                if (argument instanceof List<?> list) {
                    list.stream()
                            .filter(Button.class::isInstance)
                            .map(button -> ((Button) button).getCustomId())
                            .forEach(sentButtonIds::add);
                }
            }
            return Answers.RETURNS_DEFAULTS.answer(call);
        })) {
            action.run();
        }
    }
}
