package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * The not-neighbors reminder names the players who could carry a transaction between the two sides. The game has
 * no map, so only abilities like Hacan's Guild Ships let anyone transact.
 */
class TransactionHelperBrokerReminderTest extends BaseTi4Test {

    private Game game;
    private Player sol;
    private Player jolnar;
    private Player hacan;
    private Player xxcha;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setPhaseOfGame("action");
        sol = addPlayer("1", "sol", "blue");
        jolnar = addPlayer("2", "jolnar", "purple");
        hacan = addPlayer("3", "hacan", "yellow");
        xxcha = addPlayer("4", "xxcha", "green");
    }

    private Player addPlayer(String userId, String faction, String color) {
        Player player = game.addPlayer(userId, faction + "-user");
        player.setFaction(faction);
        player.setColor(color);
        return player;
    }

    @Test
    void reminderListsPlayersWhoCanTransactWithBothSides() {
        hacan.addAbility("guild_ships");

        Msg reminder = TransactionHelper.notNeighborsReminder(game, sol, jolnar);

        assertThat(reminder.key()).isEqualTo("transaction.legality.notNeighborsWithBrokers");
        assertThat(en(reminder))
                .endsWith("\n-# These players can transact with you both: " + hacan.getRepresentation(false, false)
                        + ".");
    }

    @Test
    void reminderWithoutBrokersKeepsThePlainWording() {
        Msg reminder = TransactionHelper.notNeighborsReminder(game, sol, jolnar);

        assertThat(reminder.key()).isEqualTo("transaction.legality.notNeighbors");
        assertThat(en(reminder)).doesNotContain("transact with you both");
    }

    @Test
    void reminderListsChainsWhenNoSinglePlayerCanTransactWithBothSides() {
        // The game has no map, so the chain is handed in rather than found on a table.
        Msg reminder = TransactionHelper.notNeighborsReminder(sol, jolnar, List.of(List.of(hacan, xxcha)));

        assertThat(reminder.key()).isEqualTo("transaction.legality.notNeighborsWithRoutes");
        assertThat(en(reminder))
                .endsWith("\n-# These players could broker a chain of transactions to "
                        + jolnar.getRepresentation(false, false) + ": "
                        + hacan.getRepresentation(false, false) + " → " + xxcha.getRepresentation(false, false)
                        + ".");
    }

    private String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, game);
    }
}
