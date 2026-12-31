package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.i18n.SupportedLanguage;
import ti4.model.Mapper;
import ti4.service.combat.CombatRollType;
import ti4.testUtils.BaseTi4Test;

class PlanetNamesInGameLanguageTest extends BaseTi4Test {

    private static final String RU_MECATOL = Mapper.getPlanet("mr").localizedName(SupportedLanguage.RU);

    @Test
    void englishGamesKeepTheEnglishNames() {
        Game game = gameWithMecatol("en");

        assertThat(Helper.getPlanetRepresentation("mr", game)).isEqualTo("Mecatol Rex (1/6)");
        assertThat(Helper.getPlanetRepresentationNoResInf("mr", game)).isEqualTo("Mecatol Rex");
        assertThat(Helper.getPlanetRepresentationPlusEmoji("mr")).endsWith(" Mecatol Rex");
        assertThat(Helper.getPlanetName("mr")).isEqualTo("Mecatol Rex");
    }

    @Test
    void russianGamesShowTheRussianNames() {
        Game game = gameWithMecatol("ru");

        assertThat(RU_MECATOL).containsPattern("[а-яА-Я]");
        assertThat(Helper.getPlanetRepresentation("mr", game)).isEqualTo(RU_MECATOL + " (1/6)");
        assertThat(Helper.getPlanetRepresentationNoResInf("mr", game)).isEqualTo(RU_MECATOL);
        assertThat(Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence("mr", game))
                .contains(RU_MECATOL);
        assertThat(Helper.getPlanetRepresentation("mr", game, SupportedLanguage.EN))
                .isEqualTo("Mecatol Rex (1/6)");
    }

    // Diplomacy may not pick the Mecatol Rex system. The check used to read the displayed planet name.
    @Test
    void diplomacyStillSkipsMecatolInRussianGames() {
        for (String language : List.of("en", "ru")) {
            Game game = gameWithMecatol(language);
            Player player = game.getPlayer("200000000000000001");
            player.addPlanet("mr");

            assertThat(Helper.getPlanetSystemDiploButtons(player, game, false, null))
                    .extracting(Button::getCustomId)
                    .noneMatch(id -> id.contains("diplo_mr_"));
            assertThat(Helper.getPlanetSystemDiploButtons(player, game, true, null))
                    .extracting(Button::getCustomId)
                    .anyMatch(id -> id.contains("diplo_mr_"));
        }
    }

    // The roll name is kept in English for records, and only the subject follows the game language.
    @Test
    void combatRollNameStaysEnglishWhileTheSubjectIsRussian() {
        Game game = gameWithMecatol("ru");
        Player player = game.getPlayer("200000000000000001");
        Tile tile = game.getTileByPosition("000");

        CombatMessageHelper.RollHeading heading = CombatMessageHelper.rollHeading(
                player, tile, tile.getUnitHolders().get("mr"), CombatRollType.combatround);

        assertThat(heading.name()).contains("Mecatol Rex").doesNotContainPattern("[а-яА-Я]");
        assertThat(heading.subject()).contains(RU_MECATOL).doesNotContain("Mecatol Rex");
    }

    private static Game gameWithMecatol(String language) {
        Game game = new Game();
        game.setName("planet-names-" + language);
        game.setLanguage(language);
        game.setTile(new Tile("18", "000"));
        Player player = game.addPlayer("200000000000000001", "Sol");
        player.setFaction("sol");
        player.setColor("blue");
        return game;
    }
}
