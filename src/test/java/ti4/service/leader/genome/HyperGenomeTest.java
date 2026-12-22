package ti4.service.leader.genome;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.SupportedLanguage;
import ti4.service.leader.agent.AgentOutcome;
import ti4.service.leader.agent.modules.AgentModuleFixture;
import ti4.testUtils.BaseTi4Test;

class HyperGenomeTest extends BaseTi4Test {

    @Test
    void decodesFactionsColoursAndProjectPiIds() {
        new AgentModuleFixture("mentak").assertDecodesTargets(new HyperGenome());
    }

    @Test
    void hyperGenomeStealsATradeGoodAndBothDraw() {
        AgentModuleFixture fixture = new AgentModuleFixture("yssaril");
        fixture.target.setTg(2);
        fixture.user.setTg(0);
        HyperGenome hyper = new HyperGenome();

        AgentOutcome outcome = hyper.resolve(fixture.use(hyper, fixture.target));

        assertThat(fixture.target.getTg()).isEqualTo(1);
        assertThat(fixture.user.getTg()).isEqualTo(1);
        assertThat(outcome.messages()).hasSize(2);
        assertThat(outcome.messages().get(0).recipient()).isSameAs(fixture.user);
        assertThat(outcome.messages().get(0).text()).contains("took 1 TG");
        assertThat(outcome.messages().get(1).recipient()).isSameAs(fixture.target);
        assertThat(outcome.messages().get(1).text()).contains("gave 1 TG");
    }

    @Test
    void hyperGenomeNoLongerPutsTheTargetsSchemingIntoTheUsersMessage() {
        AgentModuleFixture fixture = new AgentModuleFixture("yssaril");
        // Yssaril has Scheming by default; take it away so only the target has it.
        fixture.user.removeAbility("scheming");
        fixture.target.addAbility("scheming");
        HyperGenome hyper = new HyperGenome();

        AgentOutcome outcome = hyper.resolve(fixture.use(hyper, fixture.target));

        // The lifecycle puts the user's name in front when it delivers the message.
        assertThat(outcome.messages().get(0).namesRecipient()).isTrue();
        assertThat(outcome.messages().get(0).text()).startsWith(" drew 1 action card");
        assertThat(outcome.messages().get(1).text()).contains("drew 2 action cards (Scheming)");
    }

    @Test
    void hyperGenomeIsAnnouncedAsTheGenome() {
        AgentModuleFixture fixture = new AgentModuleFixture("mentak");
        HyperGenome hyper = new HyperGenome();

        assertThat(hyper.exhaustAnnouncement(fixture.use(hyper, fixture.target))
                        .with("player", "")
                        .build(SupportedLanguage.EN))
                .endsWith(" has exhausted the _Hyper Genome_.");
    }
}
