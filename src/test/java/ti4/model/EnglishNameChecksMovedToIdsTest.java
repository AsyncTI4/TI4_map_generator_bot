package ti4.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.AgendaHelper;
import ti4.testUtils.BaseTi4Test;

/**
 * Each id check replaced a comparison against an English card name. These tests walk the whole card data so the id
 * sets cannot drift from what the old name check matched.
 */
class EnglishNameChecksMovedToIdsTest extends BaseTi4Test {

    @Test
    void emergencySessionIdsMatchTheFormerNameCheck() {
        Mapper.getAgendas()
                .forEach((id, agenda) -> assertThat(AgendaHelper.isEmergencySession(id))
                        .as(id)
                        .isEqualTo("Emergency Session".equalsIgnoreCase(agenda.getName())));
    }

    @Test
    void covertLegislationIdsMatchTheFormerNameCheck() {
        Mapper.getAgendas()
                .forEach((id, agenda) -> assertThat(AgendaHelper.isCovertLegislation(id))
                        .as(id)
                        .isEqualTo("Covert Legislation".equalsIgnoreCase(agenda.getName())));
    }

    @Test
    void moraleBoostIdsMatchTheFormerNameCheck() {
        Mapper.getActionCards()
                .values()
                .forEach(card -> assertThat(ActionCardHelper.isAnyMoraleBoost(card))
                        .as(card.getAlias())
                        .isEqualTo(card.getName().toLowerCase().contains("morale boost")));
    }

    @Test
    void everyCardNamedRoutHasARoutAlias() {
        // The Rout combat replay check dropped its name test and kept only alias.startsWith("rout").
        Mapper.getActionCards().values().stream()
                .filter(card -> "Rout".equalsIgnoreCase(card.getName()))
                .forEach(card -> assertThat(card.getAlias()).startsWith("rout"));
    }

    @Test
    void ssruuIdsMatchTheFormerNameCheck() {
        Mapper.getLeaders()
                .values()
                .forEach(leader -> assertThat(leader.isSsruu())
                        .as(leader.getId())
                        .isEqualTo(leader.getName().contains("Ssruu")));
    }

    @Test
    void trapIdsMatchTheFormerNameChecks() {
        Mapper.getTraps().forEach((id, trap) -> {
            assertThat("dshc_3_lizho".equals(trap.getAlias()))
                    .as(id)
                    .isEqualTo("Minefields".equalsIgnoreCase(trap.getName()));
            assertThat("dshc_2_lizho".equals(trap.getAlias()))
                    .as(id)
                    .isEqualTo("Account Siphon".equalsIgnoreCase(trap.getName()));
        });
    }
}
