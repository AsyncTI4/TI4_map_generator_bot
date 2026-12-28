package ti4.service.leader.agent.modules.homebrew;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static ti4.service.leader.agent.modules.AgentModuleFixture.assertOwnedBy;
import static ti4.service.leader.agent.modules.AgentModuleFixture.assertOwnedStep;

import java.util.Map;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.discord.interactions.routing.ComponentIdEnvelope;
import ti4.game.Player;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.model.UnitModel;
import ti4.service.combat.CombatRollService;
import ti4.service.combat.CombatRollType;
import ti4.service.leader.agent.AgentLifecycle;
import ti4.service.leader.agent.AgentOutcome;
import ti4.service.leader.agent.modules.AgentModuleFixture;
import ti4.service.tactical.PostMovementButtonContext;
import ti4.service.tactical.postmovement.BombardmentButton;
import ti4.service.tactical.postmovement.TnelisAgentButton;
import ti4.testUtils.BaseTi4Test;

class TnelisAgentTest extends BaseTi4Test {

    private AgentModuleFixture fixture;
    private final TnelisAgent tnelis = new TnelisAgent();

    @BeforeEach
    void setUp() {
        fixture = new AgentModuleFixture("tnelis");
        // Blockade Runner I: ANTI-FIGHTER BARRAGE 9 (x3), no BOMBARDMENT.
        fixture.user.addOwnedUnitByID("tnelis_destroyer");
        fixture.user.addOwnedUnitByID("dreadnought");
        fixture.target.addOwnedUnitByID("destroyer");
    }

    private void addShips(Player owner, UnitType type, int count) {
        fixture.tile.addUnit("space", Units.getUnitKey(type, owner.getColorID()), count);
    }

    private Map<Pair<UnitModel, UnitHolder>, Integer> bombardingUnits(Player player) {
        return CombatRollService.getUnitsInBombardment(fixture.tile, player, null);
    }

    @Test
    void onlyOneOfSeveralDestroyersBombardsWithItsBarrage() {
        addShips(fixture.user, UnitType.Destroyer, 3);
        assertThat(bombardingUnits(fixture.user)).isEmpty();

        AgentOutcome outcome = tnelis.resolve(fixture.use(tnelis, fixture.user));

        var units = bombardingUnits(fixture.user);
        assertThat(units.values()).containsExactly(1);
        UnitModel ship = units.keySet().iterator().next().getLeft();
        assertThat(ship.getCombatDieCountForAbility(CombatRollType.bombardment, fixture.user))
                .isEqualTo(3);
        assertThat(ship.getCombatDieHitsOnForAbility(CombatRollType.bombardment, fixture.user))
                .isEqualTo(9);
        var message = outcome.messages().getFirst();
        assertThat(message.recipient()).isSameAs(fixture.user);
        assertThat(message.buttons()).hasSize(1);
        assertOwnedBy(message.buttons().getFirst(), fixture.user);
        assertThat(message.buttons().getFirst().getCustomId()).endsWith("combatRoll_101_space_bombardment");
    }

    @Test
    void theChosenShipJoinsTheRegularBombardment() {
        addShips(fixture.user, UnitType.Destroyer, 2);
        addShips(fixture.user, UnitType.Dreadnought, 2);

        tnelis.resolve(fixture.use(tnelis, fixture.user));

        assertThat(bombardingUnits(fixture.user).values()).containsExactlyInAnyOrder(1, 2);
    }

    @Test
    void theHolderChoosesBetweenShipTypes() {
        fixture.user.addOwnedUnitByID("nomad_flagship");
        addShips(fixture.user, UnitType.Destroyer, 1);
        addShips(fixture.user, UnitType.Flagship, 1);
        // A dreadnought has no ANTI-FIGHTER BARRAGE, so it is never offered.
        addShips(fixture.user, UnitType.Dreadnought, 1);

        AgentOutcome outcome = tnelis.resolve(fixture.use(tnelis, fixture.user));

        var message = outcome.messages().getFirst();
        assertThat(message.recipient()).isSameAs(fixture.user);
        assertThat(message.buttons())
                .extracting(button ->
                        ComponentIdEnvelope.decode(button.getCustomId()).handlerId())
                .containsExactlyInAnyOrder("tnelisAgentShip_dd_tnelis", "tnelisAgentShip_fs_tnelis");
        message.buttons().forEach(button -> assertOwnedStep(button, fixture.user, false));
        // Nothing bombards with its barrage until the ship is chosen.
        assertThat(bombardingUnits(fixture.user).values()).containsExactly(1);

        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);
        try (MockedStatic<AgentLifecycle> lifecycle = mockStatic(AgentLifecycle.class);
                MockedStatic<ButtonHelper> buttonHelper = mockStatic(ButtonHelper.class, CALLS_REAL_METHODS)) {
            buttonHelper.when(() -> ButtonHelper.deleteMessage(event)).thenAnswer(invocation -> null);
            TnelisAgent.resolveShipStep(event, fixture.game, fixture.user, "tnelisAgentShip_fs_tnelis");
            lifecycle.verify(() -> AgentLifecycle.deliver(any(), any(), any()));
        }

        assertThat(bombardingUnits(fixture.user).keySet())
                .extracting(unit -> unit.getLeft().getId())
                .containsExactlyInAnyOrder("dreadnought", "nomad_flagship");
    }

    @Test
    void anotherPlayersShipCanBeChosen() {
        addShips(fixture.target, UnitType.Destroyer, 2);

        AgentOutcome outcome = tnelis.resolve(fixture.use(tnelis, fixture.target));

        assertThat(bombardingUnits(fixture.target).values()).containsExactly(1);
        assertThat(outcome.messages().getFirst().recipient()).isSameAs(fixture.target);
        assertOwnedBy(outcome.messages().getFirst().buttons().getFirst(), fixture.target);
    }

    @Test
    void theChoiceEndsWithTheInvasion() {
        addShips(fixture.user, UnitType.Destroyer, 1);
        tnelis.resolve(fixture.use(tnelis, fixture.user));

        TnelisAgent.clearChosenShips(fixture.game);

        assertThat(bombardingUnits(fixture.user)).isEmpty();
    }

    @Test
    void aDestroyedShipDoesNotBombard() {
        addShips(fixture.user, UnitType.Destroyer, 1);
        tnelis.resolve(fixture.use(tnelis, fixture.user));

        fixture.tile.removeUnit("space", Units.getUnitKey(UnitType.Destroyer, fixture.user.getColorID()), 1);

        assertThat(bombardingUnits(fixture.user)).isEmpty();
    }

    @Test
    void isNotExhaustedWithoutAShipWithBarrage() {
        addShips(fixture.user, UnitType.Dreadnought, 1);

        assertThat(AgentLifecycle.use(fixture.game, fixture.user, "tnelisagent", "tnelis", null))
                .isFalse();
        assertThat(fixture.user.getLeader("tnelisagent").orElseThrow().isExhausted())
                .isFalse();
    }

    @Test
    void theInvasionButtonsOfferTheAgentAndThenTheRoll() {
        addShips(fixture.user, UnitType.Destroyer, 1);
        var context = new PostMovementButtonContext(fixture.game, fixture.user, fixture.tile);
        assertThat(new TnelisAgentButton().enabled(context)).isTrue();
        assertThat(new BombardmentButton().enabled(context)).isFalse();

        tnelis.resolve(fixture.use(tnelis, fixture.user));

        assertThat(new BombardmentButton().enabled(context)).isTrue();
    }
}
