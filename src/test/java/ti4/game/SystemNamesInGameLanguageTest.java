package ti4.game;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.helpers.CombatMessageHelper;
import ti4.i18n.SupportedLanguage;
import ti4.model.Mapper;
import ti4.service.combat.CombatRollType;
import ti4.testUtils.BaseTi4Test;

class SystemNamesInGameLanguageTest extends BaseTi4Test {

    private static final String LODOR = "26";

    @Test
    void englishNamesAreUnchanged() {
        Tile tile = new Tile(LODOR, "101");
        String name = Mapper.getTileRepresentation(LODOR);

        assertThat(tile.getRepresentation()).isEqualTo(name);
        assertThat(tile.getRepresentationForButtons()).isEqualTo("101 (" + name + ")");
        assertThat(tile.getRepresentationForButtons(game("en"), null)).isEqualTo("101 (" + name + ")");
        assertThat(tile.getAutoCompleteName()).isEqualTo("101 (" + name + ")");
    }

    @Test
    void russianGamesShowTheRussianName() {
        Tile tile = new Tile(LODOR, "101");
        String russian = russianName();

        assertThat(russian).containsPattern("[а-яА-Я]");
        assertThat(tile.getRepresentation(SupportedLanguage.RU)).isEqualTo(russian);
        assertThat(tile.getRepresentationForButtons(game("ru"), null)).isEqualTo("101 (" + russian + ")");
        assertThat(tile.getRepresentationForButtons(SupportedLanguage.RU)).isEqualTo("101 (" + russian + ")");
    }

    // In Fog of War, a viewer who cannot see the system gets only its position, in any language.
    @Test
    void fogStillHidesTheName() {
        Game game = game("ru");
        game.setFowMode(true);

        assertThat(new Tile(LODOR, "101").getRepresentationForButtons(game, null))
                .isEqualTo("101");
    }

    // The roll name is kept in English for records, and only the subject follows the game language.
    @Test
    void spaceCombatRollNameStaysEnglishWhileTheSubjectIsRussian() {
        Game game = game("ru");
        Tile tile = new Tile(LODOR, "101");
        game.setTile(tile);
        Player player = game.addPlayer("200000000000000001", "Sol");
        player.setFaction("sol");
        player.setColor("blue");

        CombatMessageHelper.RollHeading heading =
                CombatMessageHelper.rollHeading(player, tile, tile.getSpaceUnitHolder(), CombatRollType.combatround);

        assertThat(heading.name()).contains(Mapper.getTileRepresentation(LODOR)).doesNotContainPattern("[а-яА-Я]");
        assertThat(heading.subject()).contains(russianName());
    }

    private static String russianName() {
        return Mapper.getTileRepresentation(LODOR, SupportedLanguage.RU);
    }

    private static Game game(String language) {
        Game game = new Game();
        game.setName("system-names-" + language);
        game.setLanguage(language);
        return game;
    }
}
