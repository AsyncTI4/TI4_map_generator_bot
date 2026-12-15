package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.service.player.PlayerColorService;
import ti4.testUtils.BaseTi4Test;

class SpendSummaryTextTest extends BaseTi4Test {

    // The Done-producing check before SPEND_SUMMARY, copied as the oracle.
    private static boolean oldDeletesPreviousMessage(String previousMessageContent) {
        return previousMessageContent.contains("You have available to you");
    }

    @Test
    void everySummaryTextMatchedTheOldCheckSoEverySenderIsTagged() {
        // The 25 senders now go through MessageHelper.sendSpendSummaryToChannel*; each text includes this summary,
        // so the old check matched each of them, and the tag reproduces that.
        for (String phase : List.of("action", "agenda", "statusScoring")) {
            for (boolean production : List.of(false, true)) {
                for (int tradeGoods : List.of(0, 1, 2)) {
                    Game game = game(phase);
                    Player player = player(game, "sol");
                    player.setTg(tradeGoods);
                    String summary = ButtonHelper.getListOfStuffAvailableToSpend(player, game, null, production);

                    assertThat(oldDeletesPreviousMessage(summary)).isTrue();
                    assertThat(oldDeletesPreviousMessage("<@1>, use these buttons to produce." + summary))
                            .isTrue();
                }
            }
        }
    }

    @Test
    void theButtonMessagesThatFollowASummaryNeverMatchedTheOldCheck() {
        // Untagged now as before: the old check never deleted them.
        for (String text : List.of(
                "Produce Units",
                "__Produce Units__",
                "<@1>, please choose the planets you wish to exhaust to pay a cost of 3.",
                "Sol is producing units in Jord (001).\n> <:carrier:1>\n")) {
            assertThat(oldDeletesPreviousMessage(text)).isFalse();
        }
    }

    private static Game game(String phase) {
        Game game = new Game();
        game.newGameSetup();
        game.setName("pbd-spend-summary");
        game.setPhaseOfGame(phase);
        return game;
    }

    private static Player player(Game game, String faction) {
        FactionModel model = Mapper.getFaction(faction);
        Player player = game.addPlayer(model.getAlias(), model.getFactionName());
        player.setFaction(game, faction);
        player.setFactionEmoji("<" + faction + ">");
        player.setColor(PlayerColorService.getPreferredColor(player));
        player.setUnitsOwned(new HashSet<>(model.getUnits()));
        return player;
    }
}
