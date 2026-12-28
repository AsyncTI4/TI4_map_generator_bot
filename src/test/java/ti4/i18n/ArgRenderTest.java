package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.FoWHelper;
import ti4.model.Mapper;
import ti4.service.emoji.ColorEmojis;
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

        assertThat(texts.build(Msg.of("fow.someone"), SupportedLanguage.EN)).isEqualTo("someone");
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

    /**
     * Each non-default form must print exactly what the legacy call site printed by calling the Player method.
     * Exception: FACTION_EMOJI is fog-safe on purpose. It matches getFactionEmoji outside fog (asserted
     * separately below) and prints the color chip in fog, where the faction emoji leaked identity.
     */
    private static final Map<Arg.PlayerForm, Function<Player, String>> LEGACY_FORMS = Map.of(
            Arg.PlayerForm.REPRESENTATION, Player::getRepresentation,
            Arg.PlayerForm.REPRESENTATION_NO_PING, Player::getRepresentationNoPing,
            Arg.PlayerForm.UNFOGGED, Player::getRepresentationUnfogged,
            Arg.PlayerForm.UNFOGGED_NO_PING, p -> p.getRepresentation(true, false),
            Arg.PlayerForm.FACTION_EMOJI, Player::fogSafeEmoji,
            Arg.PlayerForm.FACTION_EMOJI_OR_COLOR, Player::getFactionEmojiOrColor);

    @Test
    void factionEmojiForm_isTheFactionEmojiOutsideFog_andTheColorChipInFog() {
        Texts texts = texts();
        Game normal = game(false);
        Player normalPlayer = player(normal);
        assertThat(resolve(texts, Arg.player(normalPlayer, Arg.PlayerForm.FACTION_EMOJI), normal))
                .isEqualTo(normalPlayer.getFactionEmoji());

        Game fog = game(true);
        Player fogPlayer = player(fog);
        assertThat(resolve(texts, Arg.player(fogPlayer, Arg.PlayerForm.FACTION_EMOJI), fog))
                .isEqualTo(ColorEmojis.getColorEmoji(fogPlayer.getColor()).toString())
                .isNotEqualTo(fogPlayer.getFactionEmoji());
    }

    @Test
    void everyPlayerFormMatchesItsLegacyPlayerMethod() {
        assertThat(LEGACY_FORMS.keySet()).hasSize(Arg.PlayerForm.values().length - 1);
        Texts texts = texts();
        for (boolean fog : new boolean[] {false, true}) {
            Game game = game(fog);
            Player player = player(game);
            // FoWHelper.isPrivateGame(game) without a channel follows the fog flag, so both branches of
            // Player.getRepresentation are covered by these two games.
            assertThat(FoWHelper.isPrivateGame(game)).isEqualTo(fog);
            LEGACY_FORMS.forEach((form, legacy) -> {
                String expected = legacy.apply(player);
                assertThat(resolve(texts, Arg.player(player, form), game))
                        .as("%s fog=%s", form, fog)
                        .isEqualTo(expected);
                assertThat(resolve(texts, Arg.player(player, form), null))
                        .as("%s fog=%s without explicit game", form, fog)
                        .isEqualTo(expected);
            });
        }
    }

    @Test
    void actorOrAnonFormIsTheDefault() {
        Texts texts = texts();
        for (boolean fog : new boolean[] {false, true}) {
            Game game = game(fog);
            Player player = player(game);
            assertThat(resolve(texts, Arg.player(player, Arg.PlayerForm.ACTOR_OR_ANON), game))
                    .isEqualTo(resolve(texts, Arg.player(player), game))
                    .isEqualTo(FoWHelper.actorOrAnon(game, player, "someone"));
        }
    }

    @Test
    void playerFormsInACommunityGame() {
        Game game = game(false);
        game.setCommunityMode(true);
        Player player = player(game);
        Texts texts = texts();

        LEGACY_FORMS.forEach((form, legacy) -> assertThat(resolve(texts, Arg.player(player, form), game))
                .as("%s", form)
                .isEqualTo(legacy.apply(player)));
    }

    @Test
    void playerOrFogMatchesActorOrAnonForEachPlaceholder() {
        Map<String, String> placeholders = Map.of(
                Arg.FOG_SOMEONE, "someone",
                Arg.FOG_SOMEONE_CAPITAL, "Someone",
                Arg.FOG_A_PLAYER, "a player",
                Arg.FOG_A_PLAYER_CAPITAL, "A player",
                Arg.FOG_ANOTHER_PLAYER, "another player");
        Texts texts = texts();
        for (boolean fog : new boolean[] {false, true}) {
            Game game = game(fog);
            Player player = player(game);
            placeholders.forEach((key, phrase) -> {
                String expected = FoWHelper.actorOrAnon(game, player, phrase);
                assertThat(resolve(texts, Arg.playerOrFog(player, key), game))
                        .as("%s fog=%s", key, fog)
                        .isEqualTo(expected);
                assertThat(resolve(texts, Arg.playerOrFog(player, key), null))
                        .as("%s fog=%s without explicit game", key, fog)
                        .isEqualTo(expected);
            });
        }
    }

    @Test
    void existingPlayerNameConstructorKeepsTheDefaultForm() {
        Game game = game(false);
        Player player = player(game);

        assertThat(new Arg.PlayerName(player, true))
                .isEqualTo(new Arg.PlayerName(player, true, Arg.PlayerForm.ACTOR_OR_ANON, null));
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
    void modelArgumentUsesTheRequestedLanguageAndBaseCardId(@TempDir Path overlays) throws IOException {
        Path file = overlays.resolve("ru/action_cards/test.json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, """
                {"sabo1": {"name": "Проверка карты"}}
                """);
        LocalizedText localized = new LocalizedText(DataTranslations.load(overlays));
        Texts texts = texts();
        Msg translated = Msg.of("sample.braces").with("name", Arg.model(ModelType.ACTION_CARD, "sabo1extra1"));
        Msg missing = Msg.of("sample.braces").with("name", Arg.model(ModelType.ACTION_CARD, "sabo2"));

        try (var mapper = mockStatic(Mapper.class, CALLS_REAL_METHODS)) {
            mapper.when(Mapper::getLocalizedText).thenReturn(localized);
            assertThat(texts.build(translated, SupportedLanguage.RU)).endsWith("Проверка карты");
            assertThat(texts.build(translated, SupportedLanguage.EN))
                    .endsWith(Mapper.getActionCard("sabo1extra1").getName());
            assertThat(texts.build(missing, SupportedLanguage.RU))
                    .endsWith(Mapper.getActionCard("sabo2").getName());
        }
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

        assertThat(texts.build(Msg.of("sample.decimal").with("d", Arg.number(1.5)), SupportedLanguage.EN))
                .isEqualTo("Value 1.5");
        assertThat(texts.build(Msg.of("sample.count").with("n", Arg.count(1)), SupportedLanguage.EN))
                .isEqualTo("1 item");
    }

    @Test
    void rawAndPlainValuesPassThrough() {
        Texts texts = texts();

        assertThat(texts.build(Msg.of("sample.braces").with("name", Arg.raw("**bold**")), SupportedLanguage.EN))
                .isEqualTo("Literal {braces} around **bold**");
        assertThat(texts.build(Msg.of("sample.braces").with("name", "plain"), SupportedLanguage.EN))
                .isEqualTo("Literal {braces} around plain");
    }

    // Msg.with takes any Object, so a bare Player compiles. It must never print the PlayerProperties dump.
    @Test
    void barePlayerRendersTheRepresentation() {
        Texts texts = texts();
        for (boolean fog : new boolean[] {false, true}) {
            Player player = player(game(fog));
            Msg message = Msg.of("sample.braces").with("name", player);

            assertThat(texts.build(message, SupportedLanguage.EN))
                    .as("fog=%s", fog)
                    .isEqualTo("Literal {braces} around " + player.getRepresentation())
                    .doesNotContain("PlayerProperties");
        }
    }

    /** Renders a single value through a tiny pattern from the sample test bundle. */
    private static String resolve(Texts texts, Arg.Value value, Game game) {
        String rendered = texts.build(Msg.of("sample.braces").with("name", value), SupportedLanguage.EN);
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
