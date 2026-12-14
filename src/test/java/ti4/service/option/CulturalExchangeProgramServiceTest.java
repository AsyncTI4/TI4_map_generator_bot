package ti4.service.option;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.leader.UnlockLeaderService;
import ti4.testUtils.BaseTi4Test;

class CulturalExchangeProgramServiceTest extends BaseTi4Test {

    private static final String PANTHEON_AGENT = "revenantstonebornagent";

    private MockedStatic<MessageHelper> messages;
    private MockedStatic<UnlockLeaderService> unlocks;
    private Game game;

    @BeforeEach
    void setUp() {
        messages = mockStatic(MessageHelper.class);
        unlocks = mockStatic(UnlockLeaderService.class);
        game = new Game();
        game.newGameSetup();
        game.setName("cultural-exchange-test");
        game.setCulturalExchangeProgramMode(true);
    }

    @AfterEach
    void tearDown() {
        unlocks.close();
        messages.close();
    }

    private Player addPlayer(String faction, String color) {
        Player player = game.addPlayer(faction + "Id", faction + "User");
        player.setFaction(game, faction);
        player.setColor(color);
        player.initLeadersForFaction(faction);
        return player;
    }

    // Pantheon leaders come from Call of the Haunted, not the Revenant reference card, so the exchange leaves
    // them with the Revenant player.
    @Test
    void revenantKeepsPantheonLeaders() {
        Player revenant = addPlayer("revenant", "red");
        Player xin = addPlayer("xin", "blue");
        revenant.addLeader(PANTHEON_AGENT);

        CulturalExchangeProgramService.exchangeLeaders(game);

        assertThat(revenant.getLeaderIDs()).contains(PANTHEON_AGENT);
        assertThat(xin.getLeaderIDs()).doesNotContain(PANTHEON_AGENT);
        assertThat(sheetLeadersHeld(revenant)).hasSize(3);
        assertThat(sheetLeadersHeld(xin)).hasSize(3);
    }

    @Test
    void eachPlayerHoldsExactlyOneFactionsSheetLeaders() {
        Player revenant = addPlayer("revenant", "red");
        Player xin = addPlayer("xin", "blue");

        CulturalExchangeProgramService.exchangeLeaders(game);

        List<String> all = new ArrayList<>(revenant.getLeaderIDs());
        all.addAll(xin.getLeaderIDs());
        assertThat(all)
                .containsExactlyInAnyOrderElementsOf(concat(
                        Mapper.getFaction("revenant").getLeaders(),
                        Mapper.getFaction("xin").getLeaders()));
    }

    @Test
    void doesNothingWhenTheEventIsOff() {
        game.setCulturalExchangeProgramMode(false);
        Player revenant = addPlayer("revenant", "red");
        revenant.addLeader(PANTHEON_AGENT);
        List<String> before = List.copyOf(revenant.getLeaderIDs());

        CulturalExchangeProgramService.exchangeLeaders(game);

        assertThat(revenant.getLeaderIDs()).isEqualTo(before);
    }

    private static List<String> sheetLeadersHeld(Player player) {
        return player.getLeaderIDs().stream()
                .filter(id -> Mapper.getFaction("revenant").getLeaders().contains(id)
                        || Mapper.getFaction("xin").getLeaders().contains(id))
                .toList();
    }

    private static List<String> concat(List<String> a, List<String> b) {
        List<String> all = new ArrayList<>(a);
        all.addAll(b);
        return all;
    }
}
