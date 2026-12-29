package ti4.discord.interactions.buttons.handlers.galacticevent;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import ti4.game.Game;
import ti4.model.Mapper;
import ti4.service.option.GalacticEventToggle;
import ti4.service.option.TEOptionService;
import ti4.testUtils.BaseTi4Test;

class GalacticEventButtonHandlerTest extends BaseTi4Test {

    @ParameterizedTest
    @EnumSource(GalacticEventToggle.class)
    void everyToggleNamesARealEventAndFlipsItsOwnButton(GalacticEventToggle toggle) {
        String name = Mapper.getGalacticEvent(toggle.getEventId()).getName();
        Game game = new Game();
        game.newGameSetup();

        Button enable = toggle.button(game);
        assertThat(enable.getLabel()).isEqualTo("Enable " + name);
        assertThat(GalacticEventToggle.fromMode(enable.getCustomId().split("_")[1]))
                .contains(toggle);

        toggle.set(game, true);
        assertThat(toggle.button(game).getLabel()).isEqualTo("Disable " + name);
        assertThat(toggle.resultText(game, true)).startsWith("Successfully enabled the " + name + " Mode.");

        toggle.set(game, false);
        assertThat(toggle.button(game)).isEqualTo(enable);
        assertThat(toggle.resultText(game, false)).startsWith("Successfully disabled the " + name + " Mode.");
    }

    // Buttons with these ids are already posted in live games, so they must keep working.
    @Test
    void customIdsStayTheSame() {
        Game game = new Game();
        game.newGameSetup();
        List<String> ids = TEOptionService.getGalacticEventButtons(game).stream()
                .map(Button::getCustomId)
                .filter(id -> id.startsWith("enableDaneMode_"))
                .toList();
        assertThat(ids)
                .containsExactly(
                        "enableDaneMode_minorFactions_enable",
                        "enableDaneMode_hiddenAgenda_enable",
                        "enableDaneMode_ageOfExploration_enable",
                        "enableDaneMode_totalWar_enable",
                        "enableDaneMode_DangerousWilds_enable",
                        "enableDaneMode_AgeOfFighters_enable",
                        "enableDaneMode_MercenariesForHire_enable",
                        "enableDaneMode_ZealousOrthodoxy_enable",
                        "enableDaneMode_CulturalExchangeProgram_enable",
                        "enableDaneMode_RapidMobilization_enable",
                        "enableDaneMode_Cosmic_enable",
                        "enableDaneMode_Monument_enable",
                        "enableDaneMode_WeirdWormholes_enable",
                        "enableDaneMode_CosmicConvergence_enable",
                        "enableDaneMode_WildGalaxy_enable",
                        "enableDaneMode_CallOfTheVoid_enable",
                        "enableDaneMode_Conventions_enable",
                        "enableDaneMode_AdventOfTheWarsun_enable",
                        "enableDaneMode_CivilizedSociety_enable",
                        "enableDaneMode_StellarAtomics_enable",
                        "enableDaneMode_ageOfCommerce_enable",
                        "enableDaneMode_PlayersChoice_enable",
                        "enableDaneMode_artificialGods_enable");
    }
}
