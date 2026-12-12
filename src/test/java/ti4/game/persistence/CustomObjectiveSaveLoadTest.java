package ti4.game.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.Storage;
import ti4.service.game.GameSummaryService;
import ti4.service.objectives.CustomObjective;
import ti4.testUtils.BaseTi4Test;

class CustomObjectiveSaveLoadTest extends BaseTi4Test {

    @Test
    void newGameStoresCustodiansUnderItsId() {
        Game game = new Game();
        game.newGameSetup();

        assertThat(game.getCustomPublicVP()).containsKey("custodians").doesNotContainKey("Custodian/Imperial");
    }

    @Test
    void idKeysSurviveSaveAndLoadAndStillBehave() throws IOException {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            clearRegistryObjectives(game);
            Player player = game.getRealPlayers().getFirst();

            game.scorePublicObjective(player.getUserID(), game.addCustomPO(CustomObjective.POLITICAL_CENSURE, 1));
            game.scorePublicObjective(player.getUserID(), game.addCustomPO(CustomObjective.SHARD_OF_THE_THRONE, 2, 1));
            game.scorePublicObjective(player.getUserID(), game.addCustomPO(CustomObjective.STELLAR_ATOMICS, 0));
            game.addLaw("censure", player.getFaction());
            GameSaveService.save(game, "test");

            String saveFile = Files.readString(Storage.getGamePath(harness.getGameName() + Constants.TXT));
            assertThat(saveFile).contains("political_censure", "shard_of_the_throne (2)", "stellar_atomics");
            assertThat(saveFile).doesNotContain("Political Censure", "Stellar Atomics");

            Game reloaded = harness.load();
            String userID = player.getUserID();
            assertThat(reloaded.isScoredBy(CustomObjective.STELLAR_ATOMICS, userID))
                    .isTrue();
            assertThat(reloaded.isScoredBy(CustomObjective.POLITICAL_CENSURE, userID))
                    .isTrue();

            String shardKey = reloaded.customPOKey(CustomObjective.SHARD_OF_THE_THRONE, 2);
            assertThat(shardKey).isEqualTo("shard_of_the_throne (2)");
            assertThat(reloaded.unscorePublicObjective(userID, shardKey)).isTrue();
            assertThat(reloaded.getScoredPublicObjectives().get(shardKey)).doesNotContain(userID);

            assertThat(otherObjectivesText(reloaded))
                    .contains("Political Censure", "Shard of the Throne (2)", "Stellar Atomics")
                    .doesNotContain("political_censure", "shard_of_the_throne", "stellar_atomics");

            assertThat(reloaded.removeLaw("censure")).isTrue();
            assertThat(reloaded.hasCustomPO(CustomObjective.POLITICAL_CENSURE)).isFalse();
        }
    }

    @Test
    void legacyEnglishKeysStillWorkAndAreNotDuplicated() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            clearRegistryObjectives(game);
            Player player = game.getRealPlayers().getFirst();
            // Saves written before the id switch hold the English names.
            Integer censure = game.addCustomPO("Political Censure", 1);
            game.scorePublicObjective(player.getUserID(), censure);
            game.addCustomPO("Shard of the Throne (1)", 1);
            game.addCustomPO("Custodian/Imperial", 1);
            GameSaveService.save(game, "test");

            Game reloaded = harness.load();

            assertThat(reloaded.addCustomPO(CustomObjective.POLITICAL_CENSURE, 1))
                    .isEqualTo(reloaded.revealedIndex(CustomObjective.POLITICAL_CENSURE));
            assertThat(reloaded.addCustomPO(CustomObjective.SHARD_OF_THE_THRONE, 1, 1))
                    .isEqualTo(reloaded.revealedIndex(CustomObjective.SHARD_OF_THE_THRONE, 1));
            assertThat(reloaded.addCustomPO(CustomObjective.CUSTODIANS, 1))
                    .isEqualTo(reloaded.revealedIndex(CustomObjective.CUSTODIANS));
            assertThat(reloaded.getCustomPublicVP())
                    .containsKeys("Political Censure", "Shard of the Throne (1)", "Custodian/Imperial")
                    .doesNotContainKeys("political_censure", "shard_of_the_throne (1)", "custodians");
            assertThat(reloaded.isScoredBy(CustomObjective.POLITICAL_CENSURE, player.getUserID()))
                    .isTrue();
            assertThat(reloaded.customPOKey(CustomObjective.SHARD_OF_THE_THRONE, 1))
                    .isEqualTo("Shard of the Throne (1)");
        }
    }

    private static void clearRegistryObjectives(Game game) {
        for (String key : List.copyOf(game.getCustomPublicVP().keySet())) {
            if (CustomObjective.fromKeyOrNumbered(key).isPresent()) {
                game.removeCustomPO(key);
            }
        }
    }

    private static String otherObjectivesText(Game game) {
        return GameSummaryService.progress(game, true).getFields().stream()
                .filter(field -> "Other objectives".equals(field.getName()))
                .map(MessageEmbed.Field::getValue)
                .findFirst()
                .orElse("");
    }
}
