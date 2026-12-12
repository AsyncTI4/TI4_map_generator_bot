package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mockStatic;

import java.io.File;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.image.draw.ImageText;
import ti4.image.map.MapRenderProbe;
import ti4.message.MessageHelper;
import ti4.service.emoji.CardEmojis;
import ti4.service.option.GameOptionService;
import ti4.testUtils.BaseTi4Test;
import ti4.testUtils.discord.FakeDiscord;
import ti4.testUtils.discord.FakeMessage;

/**
 * End-to-end PSEUDO (en-XA) run: a game on the language allowlist with its language set to en-XA sends messages and a
 * button through the real MessageHelper and Buttons overloads into the in-memory FakeDiscord, then renders a fixture
 * map. Everything must come out bracketed and accented, with player names untouched, no failed Discord actions and
 * no undrawable glyphs. Texts are rendered from the test-only golden bundle (English copies of real call sites).
 */
class PseudoGameSmokeTest extends BaseTi4Test {

    private static final Texts GOLDEN = new Texts(IcuMessageSources.create(List.of("i18n/golden/golden")));
    private static final File SAVE = new File("src/test/resources/maps/pbd15036.txt");

    private final AtomicLong clock = new AtomicLong(1_800_000_000_000L);
    private LanguageAllowlist allowlist;
    private FakeDiscord discord;
    private TextChannel channel;

    @BeforeEach
    void setUp() {
        allowlist = LanguageAllowlist.capture();
        discord = new FakeDiscord(clock::get);
        JdaService.jda = discord.jda();
        JdaService.guildPrimary = discord.guild();
        channel = discord.createTextChannel("pseudogame-actions");
    }

    @AfterEach
    void tearDown() {
        allowlist.restore();
    }

    @Test
    void aPseudoGameSendsBracketedAccentedText() {
        Game game = new Game();
        game.setName("pseudogame");
        game.setLanguage(SupportedLanguage.PSEUDO.tag());
        Player player = game.addPlayer("sol-user", "Sol Player");
        player.setFaction("sol");
        player.setColor("blue");
        allowlist.set(game.getName());
        SupportedLanguage lang = Lang.of(game);
        assertThat(lang).isEqualTo(SupportedLanguage.PSEUDO);

        List<FakeMessage> sent;
        try (MockedStatic<Texts> textsBean = mockStatic(Texts.class)) {
            textsBean.when(Texts::getBean).thenReturn(GOLDEN);
            int before = discord.channel(channel.getIdLong()).liveMessages().size();
            assertThatCode(() -> {
                        MessageHelper.sendMessageToChannel(
                                channel,
                                Msg.of("golden.drewActionCards")
                                        .with("player", Arg.player(player))
                                        .with("count", Arg.count(3)),
                                game);
                        MessageHelper.sendMessageToChannel(
                                channel, Msg.of("golden.arbitrate").with("resolver", Arg.player(player)), game);
                        MessageHelper.sendMessageToChannel(channel, Msg.of("golden.noEdynRider"), game);
                        List<Button> buttons = List.of(Buttons.green(
                                "refreshACInfo", Msg.of("golden.actionCardInfo.button"), lang, CardEmojis.ActionCard));
                        MessageHelper.sendMessageToChannelWithButtons(
                                channel, Msg.of("golden.tsaoResolved"), game, buttons);
                    })
                    .doesNotThrowAnyException();
            List<FakeMessage> live = discord.channel(channel.getIdLong()).liveMessages();
            sent = List.copyOf(live.subList(before, live.size()));
        }

        assertThat(sent).hasSize(4);
        String playerName = player.getRepresentationNoPing();
        assertThat(sent.get(0).content())
                .startsWith("[" + playerName + " dréw 3 áçtíóñ çárds. ")
                .endsWith("]");
        // The subtext prefix stays outside the brackets so Discord still renders it small.
        assertThat(sent.get(1).content())
                .startsWith("-# [Yóú múst gét pérmíssíóñ fróm " + playerName)
                .endsWith("]");
        assertThat(sent.get(2).content()).startsWith("[Yóú dóñ't hávé thé _Édyñ Rídér_. ");
        assertThat(sent.get(3).content()).startsWith("[**Tsáó** hás fíñíshéd résólvíñg. ");
        Button button = sent.get(3).buttons().getFirst();
        assertThat(button.getCustomId()).isEqualTo("refreshACInfo");
        assertThat(button.getLabel()).startsWith("[Áçtíóñ Çárd Íñfó ").endsWith("]");
        assertThat(button.getLabel().length()).isLessThanOrEqualTo(DiscordLimits.BUTTON_LABEL);

        assertThat(discord.actionFailures()).isEmpty();
        assertThat(discord.callbackFailures()).isEmpty();
    }

    @Test
    void pseudoIsOfferedInGameOptionsOnlyWithDebug() {
        Game game = new Game();
        game.setName("pseudogame");
        allowlist.set(game.getName());
        String pseudoId = GameOptionService.GAME_LANGUAGE_PREFIX + SupportedLanguage.PSEUDO.tag();

        allowlist.setDebug(false);
        assertThat(GameOptionService.languageButtons(game))
                .extracting(Button::getCustomId)
                .doesNotContain(pseudoId);

        allowlist.setDebug(true);
        assertThat(GameOptionService.languageButtons(game))
                .extracting(Button::getCustomId)
                .contains(pseudoId);
        // Players never pick PSEUDO for themselves.
        assertThat(SupportedLanguage.playerSelectable()).doesNotContain(SupportedLanguage.PSEUDO);
    }

    @Test
    void aPseudoGameMapRendersWithoutUndrawableGlyphs() throws Exception {
        Game game = load();
        game.setLanguage(SupportedLanguage.PSEUDO.tag());
        allowlist.set(game.getName());
        // No image keys exist yet, so only user names and arguments reach the image; stretch one through PSEUDO so
        // the accented letters and the padding glyphs are drawn.
        Player player = game.getRealPlayers().getFirst();
        player.setUserName(PseudoLocalizer.decorate(PseudoLocalizer.transformPattern(player.getUserName())));

        long undrawableBefore = ImageText.undrawableCodePoints().sum();
        MapRenderProbe.Result render = MapRenderProbe.paintAll(game);

        assertThat(render.language()).isEqualTo(SupportedLanguage.PSEUDO);
        assertThat(render.canvas()).isNotNull();
        assertThat(ImageText.undrawableCodePoints().sum()).isEqualTo(undrawableBefore);
    }

    private static Game load() throws Exception {
        Class<?> loader = Class.forName("ti4.game.persistence.GameLoadService");
        Method readGame = loader.getDeclaredMethod("readGame", File.class);
        readGame.setAccessible(true);
        return (Game) readGame.invoke(null, SAVE);
    }
}
