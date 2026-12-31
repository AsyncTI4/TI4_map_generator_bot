package ti4.service.leader;

import static org.assertj.core.api.Assertions.assertThat;

import net.dv8tion.jda.api.entities.MessageEmbed;
import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.Mapper;
import ti4.service.franken.FrankenAlternateTextService;
import ti4.service.leader.agent.AgentLifecycle;
import ti4.service.leader.agent.modules.AgentModuleFixture;
import ti4.testUtils.BaseTi4Test;

class LeaderCardLanguageTest extends BaseTi4Test {

    @Test
    void russianGamesShowTheRussianLeaderCard() {
        AgentModuleFixture fixture = russianGame();

        MessageEmbed card = FrankenAlternateTextService.getLeaderEmbed(
                fixture.game, Mapper.getLeader("dihmohncommander"), false, true, true, false, false);

        assertThat(card.getTitle()).contains("Клона Батру").doesNotContain("Founder");
        assertThat(card.getDescription())
                .contains("Флотилия Ди-Монов — командир")
                .contains("Условие разблокировки")
                .doesNotContain("Commander");
        assertThat(card.getFields().getFirst().getValue()).contains("красному требованию технологии");
    }

    @Test
    void englishGamesKeepTheEnglishLeaderCard() {
        MessageEmbed card = FrankenAlternateTextService.getLeaderEmbed(
                new AgentModuleFixture("tnelis").game,
                Mapper.getLeader("tnelisagent"),
                false,
                true,
                false,
                false,
                false);

        assertThat(card.getTitle()).contains("Davish S'Norri");
        assertThat(card.getDescription()).endsWith("Tnelis Syndicate  Agent");
    }

    @Test
    void agentsAreNamedInTheGameLanguage() {
        AgentModuleFixture fixture = russianGame();

        assertThat(AgentLifecycle.agentName(fixture.game, "tnelisagent", false)).isEqualTo("Дэвиш С'норри");
        assertThat(AgentLifecycle.agentName(fixture.game, "tnelisagent", true)).isEqualTo("Умный, умный Дэвиш С'норри");
    }

    @Test
    void missingUnitsNoticeHasNoEnglishPlaceInRussian() {
        String notice = Msg.of("combat.notes.noUnits")
                .with("place", Arg.spaceOrPlanet(true))
                .with("planet", Arg.raw(""))
                .with("tile", Arg.raw("210"))
                .with("color", Arg.raw("Щербет"))
                .with("player", Arg.raw(""))
                .with("type", Msg.of("combat.roll.type.bombardment"))
                .build(SupportedLanguage.RU);

        assertThat(notice)
                .startsWith("В космосе системы 210 нет отрядов игрока Щербет")
                .contains("«БОМБАРДИРОВКА»");
    }

    @Test
    void unitNotesFollowTheCardLanguage() {
        String russian = Mapper.getUnit("tnelis_mech_br")
                .getRepresentationEmbed(false, SupportedLanguage.RU)
                .toData()
                .toString();
        String english = Mapper.getUnit("tnelis_mech_br")
                .getRepresentationEmbed(false, SupportedLanguage.EN)
                .toData()
                .toString();

        assertThat(russian).contains("один раз после перемещения").doesNotContain("once after movement");
        assertThat(english).contains("once after movement");
    }

    private static AgentModuleFixture russianGame() {
        AgentModuleFixture fixture = new AgentModuleFixture("tnelis");
        fixture.game.setLanguage(SupportedLanguage.RU.tag());
        return fixture;
    }
}
