package ti4.helpers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;

import java.util.HashSet;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.service.player.PlayerColorService;
import ti4.testUtils.BaseTi4Test;

class DirectHitTargetTest extends BaseTi4Test {

    private static final String ACTIVE_POSITION = "101";

    private Game game;
    private Player bastion;
    private Player nekro;
    private Tile activeSystem;
    private MockedStatic<MessageHelper> messageHelper;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("Direct Hit Targets");
        game.setupNeutralPlayer("gray");
        bastion = addPlayer("bastion");
        nekro = addPlayer("nekro");

        activeSystem = new Tile("37", ACTIVE_POSITION);
        game.setTile(activeSystem);
        game.setActivePlayerID(nekro.getUserID());
        game.setActiveSystem(ACTIVE_POSITION);
        messageHelper = mockStatic(MessageHelper.class);
    }

    @AfterEach
    void tearDown() {
        messageHelper.close();
    }

    @Test
    void damagedNekroCruiserWithCopiedSaturnEngineIsATarget() {
        nekro.addTech("se2");
        addDamagedShip(UnitType.Cruiser);

        playDirectHit();

        messageHelper.verify(() -> MessageHelper.sendMessageToChannelWithButtons(
                any(), anyString(), argThat(DirectHitTargetTest::offersOnlyTheNekroCruiser)));
    }

    @Test
    void damagedUpgradedDreadnoughtIsNotATarget() {
        nekro.addTech("dn2");
        addDamagedShip(UnitType.Dreadnought);

        playDirectHit();

        messageHelper.verify(
                () -> MessageHelper.sendMessageToChannelWithButtons(any(), anyString(), anyList()), never());
        messageHelper.verify(() -> MessageHelper.sendMessageToChannel(any(), anyString()));
    }

    private void playDirectHit() {
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);
        ButtonHelperActionCards.resolveDirectHit(bastion, game, event);
    }

    private static boolean offersOnlyTheNekroCruiser(List<Button> buttons) {
        return buttons.size() == 1
                && buttons.getFirst().getCustomId().contains("directHitOn_" + ACTIVE_POSITION + "_cruiser_");
    }

    private void addDamagedShip(UnitType type) {
        UnitKey ship = Units.getUnitKey(type, nekro.getColorID());
        activeSystem.addUnit("space", ship, 1);
        activeSystem.addUnitDamage("space", ship, 1);
    }

    private Player addPlayer(String faction) {
        Player player = game.addPlayer(faction, faction);
        FactionModel model = Mapper.getFaction(faction);
        player.setFaction(game, faction);
        player.setColor(PlayerColorService.getPreferredColor(player));
        player.setUnitsOwned(new HashSet<>(model.getUnits()));
        return player;
    }
}
