package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AliasHandler;
import ti4.i18n.Arg.PlayerForm;
import ti4.model.ColorModel;
import ti4.model.Mapper;
import ti4.service.emoji.ColorEmojis;
import ti4.testUtils.BaseTi4Test;

class RussianColorNamesTest extends BaseTi4Test {

    private Game game;
    private Player player;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("color-test");
        game.setLanguage("ru");
        player = game.addPlayer("1", "Tito");
        player.setFaction("arborec");
        player.setColor("splitemerald");
    }

    // Players type these names in whispers ("toКрасный hi"), so a name must be one word and lead back to its color.
    @Test
    void everyColorHasAOneWordRussianNameThatCanBeTyped() {
        List<ColorModel> colors = List.copyOf(Mapper.getColors());
        assertThat(colors).isNotEmpty().allSatisfy(color -> {
            String russian = color.localizedName(SupportedLanguage.RU);
            assertThat(SearchText.hasCyrillic(russian)).as(color.getName()).isTrue();
            assertThat(russian).matches("[\\p{L}-]+");
            assertThat(AliasHandler.resolveColor(russian.toLowerCase())).isEqualTo(color.getName());
        });
    }

    @Test
    void playerNamesUseTheColorNameOfTheGameLanguage() {
        assertThat(player.getRepresentation()).endsWith("**Изумрудно-серый**");
        assertThat(player.getRepresentationNoPing()).contains("Tito").endsWith("**Изумрудно-серый**");
        assertThat(player.getColorDisplayName()).isEqualTo("Изумрудно-серый");
        // The stored color is an id and never changes with the language.
        assertThat(player.getColor()).isEqualTo("splitemerald");

        game.setLanguage("en");
        assertThat(player.getRepresentation()).endsWith("**SplitEmerald**");
    }

    @Test
    void fogNamesUseTheColorNameOfTheGameLanguage() {
        game.setFowMode(true);
        assertThat(player.getFactionNameOrColor()).isEqualTo("Изумрудно-серый");
        assertThat(player.getFactionEmojiOrColor()).endsWith("**Изумрудно-серый**");
        assertThat(Msg.of("fow.conversation.intro")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("color", Arg.color(player.getColor()))
                        .build(game))
                .contains("Изумрудно-серый");

        game.setLanguage("en");
        assertThat(player.getFactionNameOrColor()).isEqualTo("Splitemerald");
    }

    @Test
    void englishColorTextIsUnchanged() {
        assertThat(Mapper.getColors()).allSatisfy(color -> {
            assertThat(color.localizedName(SupportedLanguage.EN)).isEqualTo(color.getName());
            assertThat(ColorEmojis.getColorEmojiWithName(color.getName(), SupportedLanguage.EN))
                    .isEqualTo(ColorEmojis.getColorEmojiWithName(color.getName()));
        });
    }

    @Test
    void unknownColorsAreShownAsTheyAre() {
        Msg message = Msg.of("setup.player.chosenColor");
        assertThat(message.with("color", Arg.color("nonsense")).build(SupportedLanguage.RU))
                .contains("nonsense");
        assertThat(message.with("color", Arg.color("null")).build(SupportedLanguage.RU))
                .contains("null");
        assertThat(AliasHandler.resolveColor("несуществующий")).isEqualTo("несуществующий");
        assertThat(AliasHandler.resolveColor(null)).isNull();
    }
}
