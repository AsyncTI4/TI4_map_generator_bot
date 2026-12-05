package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class ArgRenderTest extends BaseTi4Test {

    private static Texts texts() {
        List<String> basenames = new ArrayList<>(IcuMessageSources.BASENAMES);
        basenames.add("i18n/test/sample");
        return new Texts(IcuMessageSources.create(basenames));
    }

    @Test
    void playerIsSomeoneInFog() {
        Game game = game(true);
        Player player = player(game);
        Texts texts = texts();

        assertThat(texts.render(Msg.of("fow.someone"), SupportedLanguage.EN, game))
                .isEqualTo("someone");
        assertThat(resolve(texts, Arg.player(player), game)).isEqualTo("someone");
        assertThat(resolve(texts, Arg.playerPing(player), game)).isEqualTo("someone");
        // Without an explicit game the player's own game decides.
        assertThat(resolve(texts, Arg.player(player), null)).isEqualTo("someone");
    }

    @Test
    void playerOutsideFogUsesTheRepresentation() {
        Game game = game(false);
        Player player = player(game);
        Texts texts = texts();

        assertThat(resolve(texts, Arg.player(player), game)).isEqualTo(player.getRepresentationNoPing());
        assertThat(resolve(texts, Arg.playerPing(player), game)).isEqualTo(player.getRepresentation());
        assertThat(resolve(texts, Arg.player(player), null)).isEqualTo(player.getRepresentationNoPing());
    }

    @Test
    void modelRendersTheEnglishName() {
        String id =
                Mapper.getActionCards().keySet().stream().sorted().findFirst().orElseThrow();
        Texts texts = texts();

        assertThat(resolve(texts, Arg.model(ModelType.ACTION_CARD, id), null))
                .isEqualTo(Mapper.getActionCard(id).getName());
        assertThat(ModelType.ACTION_CARD.englishName(id))
                .isEqualTo(Mapper.getActionCard(id).getName());
    }

    @Test
    void unknownModelIdRendersTheId() {
        for (ModelType type : ModelType.values()) {
            assertThat(type.englishName("no_such_id_xyz")).as("%s", type).isEqualTo("no_such_id_xyz");
        }
    }

    @Test
    void numberFormatsDecimalsForEnglish() {
        Texts texts = texts();

        assertThat(texts.render(Msg.of("sample.decimal").with("d", Arg.number(1.5)), SupportedLanguage.EN, null))
                .isEqualTo("Value 1.5");
        assertThat(texts.render(Msg.of("sample.count").with("n", Arg.count(1)), SupportedLanguage.EN, null))
                .isEqualTo("1 item");
    }

    @Test
    void rawAndPlainValuesPassThrough() {
        Texts texts = texts();

        assertThat(texts.render(Msg.of("sample.braces").with("name", Arg.raw("**bold**")), SupportedLanguage.EN, null))
                .isEqualTo("Literal {braces} around **bold**");
        assertThat(texts.render(Msg.of("sample.braces").with("name", "plain"), SupportedLanguage.EN, null))
                .isEqualTo("Literal {braces} around plain");
    }

    /** Renders a single value through a tiny pattern from the sample test bundle. */
    private static String resolve(Texts texts, Arg.Value value, Game game) {
        String rendered = texts.render(Msg.of("sample.braces").with("name", value), SupportedLanguage.EN, game);
        return rendered.substring("Literal {braces} around ".length());
    }

    private static Game game(boolean fog) {
        Game game = new Game();
        game.setName("argrender");
        game.setFowMode(fog);
        return game;
    }

    private static Player player(Game game) {
        Player player = new Player("sol-user", "sol", game);
        player.setFaction("sol");
        player.setColor("blue");
        return player;
    }
}
