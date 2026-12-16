package ti4.game.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.service.transaction.SentOfferService;
import ti4.testUtils.BaseTi4Test;

class SentOfferSaveLoadTest extends BaseTi4Test {

    @Test
    void sentOfferAndDraftSurviveSaveAndLoadSeparately() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            Player offerer = game.getRealPlayers().getFirst();
            Player receiver = game.getRealPlayers().get(1);
            String prefix = "sending" + offerer.getFaction() + "_receiving" + receiver.getFaction() + "_";
            // Unit trades use pipes and deal terms are free text, so both need the stored list's escaping.
            List<String> sent = List.of(
                    prefix + "TGs_3", prefix + "MonumentUnits_101|cv|none|1", prefix + "details_deal:fin777a;b|c-d");
            sent.forEach(offerer::addTransactionItem);
            SentOfferService.moveDraftToSentOffer(game, offerer, receiver);
            offerer.addTransactionItem(prefix + "TGs_5");
            GameSaveService.save(game, "test");

            Game reloaded = harness.load();
            Player reloadedOfferer = reloaded.getPlayer(offerer.getUserID());
            Player reloadedReceiver = reloaded.getPlayer(receiver.getUserID());

            assertThat(SentOfferService.getSentItems(reloadedOfferer, reloadedReceiver))
                    .containsExactlyElementsOf(sent);
            assertThat(SentOfferService.getUnsentItems(reloadedOfferer, reloadedReceiver))
                    .containsExactly(prefix + "TGs_5");
        }
    }
}
