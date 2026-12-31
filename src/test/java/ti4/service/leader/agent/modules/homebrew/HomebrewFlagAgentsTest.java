package ti4.service.leader.agent.modules.homebrew;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static ti4.service.leader.agent.modules.AgentModuleFixture.assertOwnedAgentButton;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.helpers.ButtonHelper;
import ti4.i18n.SupportedLanguage;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.service.leader.agent.modules.AgentModuleFixture;
import ti4.testUtils.BaseTi4Test;

class HomebrewFlagAgentsTest extends BaseTi4Test {

    @Test
    void uydaiExplainsTheManualCommand() {
        AgentModuleFixture fixture = new AgentModuleFixture("uydai");
        UydaiAgent uydai = new UydaiAgent();

        assertThat(uydai.resolve(fixture.use(uydai, fixture.user))
                        .messages()
                        .getFirst()
                        .text())
                .contains("/game place_drawable_card");
    }

    @Test
    void tnelisAlwaysResolvesForItsHolder() {
        AgentModuleFixture fixture = new AgentModuleFixture("tnelis");
        TnelisAgent tnelis = new TnelisAgent();

        assertThat(tnelis.decode(fixture.game, fixture.user, "anything")).contains(fixture.user);
        assertOwnedAgentButton(TnelisAgent.button(fixture.user), fixture.user, "exhaustAgent_tnelisagent_tnelis");
    }

    // The unit model reads this flag, so the agent only works when both sides use the same stored key.
    @Test
    void tnelisLetsShipsBombardWithTheirAntiFighterBarrage() {
        AgentModuleFixture fixture = new AgentModuleFixture("tnelis");
        TnelisAgent tnelis = new TnelisAgent();
        UnitModel destroyer = Mapper.getUnit("destroyer");
        assertThat(destroyer.getBombardDieCount(fixture.user)).isZero();
        AtomicInteger diceDuringRoll = new AtomicInteger();

        try (MockedStatic<ButtonHelper> buttonHelper = mockStatic(ButtonHelper.class)) {
            buttonHelper
                    .when(() -> ButtonHelper.resolveCombatRoll(any(), any(), any(), any()))
                    .thenAnswer(invocation -> {
                        diceDuringRoll.set(destroyer.getBombardDieCount(fixture.user));
                        return null;
                    });
            tnelis.resolve(fixture.use(tnelis, fixture.user));
        }

        assertThat(diceDuringRoll).hasValue(destroyer.getAfbDieCount());
        assertThat(destroyer.getBombardDieCount(fixture.user)).isZero();
    }

    @Test
    void toldarNamesItsTarget() {
        AgentModuleFixture fixture = new AgentModuleFixture("toldar");
        var toldar = new ToldarAgent();
        var choice = toldar.decode(fixture.game, fixture.user, "pi_hacan").orElseThrow();

        assertThat(toldar.exhaustAnnouncement(fixture.use(toldar, choice))
                        .with("player", "")
                        .build(SupportedLanguage.EN))
                .contains("Maertin Donaais, the Toldar agent on");
    }
}
