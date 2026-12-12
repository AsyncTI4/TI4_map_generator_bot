package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.mockito.MockedStatic;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.FoWHelper;
import ti4.helpers.StringHelper;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.testUtils.BaseTi4Test;
import ti4.testUtils.discord.FakeDiscord;
import ti4.testUtils.discord.FakeMessage;

/**
 * Byte-identity check for the Msg overloads. Each case builds the legacy String exactly as a real call site does today
 * and sends it through the String overload, then sends the equivalent {@link Msg} (rendered from the test-only golden
 * bundle) through the new overload. Both sends go through the in-memory FakeDiscord, and the posted message contents,
 * and for button cases the button ids, labels, emoji and styles, must match exactly. The game is not on the
 * language allowlist, so Lang resolves to English, as it does for every game while the feature is dark.
 */
class I18nGoldenSendsTest extends BaseTi4Test {

    private static final Texts GOLDEN = new Texts(
            IcuMessageSources.create(List.of("i18n/golden/golden", IcuMessageSources.messageBasename("fow"))));

    private final AtomicLong clock = new AtomicLong(1_800_000_000_000L);
    private FakeDiscord discord;
    private TextChannel channel;
    private Game game;
    private Player player;
    private MockedStatic<Texts> textsBean;

    @BeforeEach
    void setUp() {
        discord = new FakeDiscord(clock::get);
        JdaService.jda = discord.jda();
        JdaService.guildPrimary = discord.guild();
        channel = discord.createTextChannel("goldengame-actions");

        game = new Game();
        game.setName("goldengame");
        player = new Player("sol-user", "sol", game);
        player.setFaction("sol");
        player.setColor("blue");

        textsBean = mockStatic(Texts.class);
        textsBean.when(Texts::getBean).thenReturn(GOLDEN);
    }

    @AfterEach
    void tearDown() {
        textsBean.close();
    }

    @Test
    void gameIsDarkSoLanguageIsEnglish() {
        assertThat(Lang.of(game)).isEqualTo(SupportedLanguage.EN);
        assertThat(Lang.of(player)).isEqualTo(SupportedLanguage.EN);
    }

    @TestFactory
    Stream<DynamicTest> channelSendsAreByteIdentical() {
        return cases().stream()
                .map(c -> DynamicTest.dynamicTest(c.name(), () -> {
                    List<String> legacy = sent(
                            channel,
                            () -> MessageHelper.sendMessageToChannel(
                                    channel, c.legacy().get()));
                    List<String> localized =
                            sent(channel, () -> MessageHelper.sendMessageToChannel(channel, c.msg(), game));

                    assertThat(legacy).isNotEmpty();
                    assertThat(localized).containsExactlyElementsOf(legacy);
                }));
    }

    @Test
    void longMessageSplitsTheSameWay() {
        StringBuilder details = new StringBuilder();
        for (int i = 1; i <= 80; i++) {
            details.append("\n- Sent ")
                    .append(StringHelper.pluralize(i, "trade good"))
                    .append(" to seat ")
                    .append(i);
        }
        String legacyText = "**🤝 Transaction:** " + details;
        Msg msg = Msg.of("golden.transaction").with("details", Arg.raw(details.toString()));

        List<String> legacy = sent(channel, () -> MessageHelper.sendMessageToChannel(channel, legacyText));
        List<String> localized = sent(channel, () -> MessageHelper.sendMessageToChannel(channel, msg, game));

        assertThat(legacyText.length()).isGreaterThan(2000);
        assertThat(legacy).hasSizeGreaterThan(1);
        assertThat(localized).containsExactlyElementsOf(legacy);
    }

    @Test
    void eventChannelAndEphemeralFallbackSendTheSameText() {
        GenericInteractionCreateEvent event = mock(GenericInteractionCreateEvent.class);
        when(event.getMessageChannel()).thenReturn((MessageChannelUnion) channel);
        String legacyText = "Added player must be on the game's server.";
        Msg msg = Msg.of("golden.addedPlayerServer");

        List<String> legacy = sent(channel, () -> MessageHelper.sendMessageToEventChannel(event, legacyText));
        List<String> localized = sent(channel, () -> MessageHelper.sendMessageToEventChannel(event, msg, game));
        // A non-component event has no hook, so the ephemeral overload posts to the event channel like the String one.
        List<String> ephemeralLegacy =
                sent(channel, () -> MessageHelper.sendEphemeralMessageToEventChannel(event, legacyText));
        List<String> ephemeralLocalized =
                sent(channel, () -> MessageHelper.sendEphemeralMessageToEventChannel(event, msg, game));

        assertThat(localized).containsExactlyElementsOf(legacy);
        assertThat(ephemeralLocalized).containsExactlyElementsOf(ephemeralLegacy);
    }

    @Test
    void cardsInfoThreadSendsTheSameText() {
        Message anchor = channel.sendMessage("anchor").complete();
        ThreadChannel thread = channel.createThreadChannel("Cards Info-goldengame-sol", anchor.getIdLong())
                .complete();
        Player threaded = spy(player);
        doReturn(thread).when(threaded).getCardsInfoThread();

        List<String> legacy = sent(
                thread,
                () -> MessageHelper.sendMessageToPlayerCardsInfoThread(threaded, "Secret objective discarded."));
        List<String> localized = sent(
                thread,
                () -> MessageHelper.sendMessageToPlayerCardsInfoThread(threaded, Msg.of("golden.secretDiscarded")));

        assertThat(legacy).containsExactly("Secret objective discarded.");
        assertThat(localized).containsExactlyElementsOf(legacy);
    }

    @Test
    void buttonsMatchTheStringFactories() {
        String transitRiderId = player.factionButtonChecker() + "resolveTransitRider";
        String longLabel =
                "This label copies a long generated button text that runs well past the eighty character Discord cap";
        List<Button> legacyButtons = List.of(
                Buttons.green("refreshACInfo", "Action Card Info", CardEmojis.ActionCard),
                Buttons.green(transitRiderId, "Use Transit Rider"),
                Buttons.red("goldenLongLabel", longLabel));
        List<Button> localizedButtons = List.of(
                Buttons.green(
                        "refreshACInfo",
                        Msg.of("golden.actionCardInfo.button"),
                        SupportedLanguage.EN,
                        CardEmojis.ActionCard),
                Buttons.green(transitRiderId, Msg.of("golden.useTransitRider.button"), SupportedLanguage.EN),
                Buttons.red("goldenLongLabel", Msg.of("golden.longLabel.button"), SupportedLanguage.EN));
        assertThat(longLabel.length()).isGreaterThan(DiscordLimits.BUTTON_LABEL);

        String legacyText = player.getRepresentationNoPing()
                + " correctly predicted the agenda outcome with _Transit Rider_. They may perform a tactical action in a system containing no other player's units without spending a command token.\n"
                + "-# Unit abilities cannot be used during this tactical action; enforce that restriction manually.";
        Msg msg = Msg.of("golden.transitRider").with("player", Arg.player(player));

        List<FakeMessage> legacy = sentMessages(
                channel, () -> MessageHelper.sendMessageToChannelWithButtons(channel, legacyText, legacyButtons));
        List<FakeMessage> localized = sentMessages(
                channel, () -> MessageHelper.sendMessageToChannelWithButtons(channel, msg, game, localizedButtons));

        assertThat(contents(localized)).containsExactlyElementsOf(contents(legacy));
        assertThat(buttonSummaries(localized)).containsExactlyElementsOf(buttonSummaries(legacy));
        assertThat(buttonSummaries(legacy)).hasSize(3);
    }

    @Test
    void fourArgumentChannelOverloadKeepsButtons() {
        List<Button> buttons = List.of(Buttons.gray("goldenGray", "Gray"));
        String legacyText = "**Tsao** has finished resolving.";

        List<FakeMessage> legacy =
                sentMessages(channel, () -> MessageHelper.sendMessageToChannel(channel, legacyText, buttons));
        List<FakeMessage> localized = sentMessages(
                channel,
                () -> MessageHelper.sendMessageToChannel(channel, Msg.of("golden.tsaoResolved"), game, buttons));

        assertThat(contents(localized)).containsExactlyElementsOf(contents(legacy));
        assertThat(buttonSummaries(localized)).containsExactlyElementsOf(buttonSummaries(legacy));
    }

    @Test
    void turnButtonsOverloadSendsTheSameTextAndKeepsTheTurnTag() {
        String legacyText = "Use buttons to end turn or do another action.";
        Msg msg = Msg.of("golden.endTurnOrAction");
        List<Button> legacyButtons = new ArrayList<>(List.of(Buttons.red("turnEnd", "End Turn")));
        List<Button> localizedButtons = new ArrayList<>(List.of(Buttons.red("turnEnd", "End Turn")));

        List<FakeMessage> legacy =
                sentMessages(channel, () -> MessageHelper.sendTurnButtonsToChannel(channel, legacyText, legacyButtons));
        List<FakeMessage> localized;
        // The Msg overload must hand the rendered text to the String overload, which is the one that tags TURN.
        try (MockedStatic<MessageHelper> helper = mockStatic(MessageHelper.class, CALLS_REAL_METHODS)) {
            localized = sentMessages(
                    channel,
                    () -> MessageHelper.sendTurnButtonsToChannel(
                            channel, msg, SupportedLanguage.EN, game, localizedButtons));
            helper.verify(() -> MessageHelper.sendTurnButtonsToChannel(channel, legacyText, localizedButtons));
        }

        assertThat(contents(localized)).containsExactlyElementsOf(contents(legacy));
        assertThat(buttonSummaries(localized)).containsExactlyElementsOf(buttonSummaries(legacy));
    }

    @Test
    void explicitLanguageChannelOverloadsSendTheSameText() {
        Game fogGame = new Game();
        fogGame.setName("goldenfog");
        fogGame.setFowMode(true);
        Player fogPlayer = new Player("sol-user", "sol", fogGame);
        fogPlayer.setFaction("sol");
        fogPlayer.setColor("blue");

        for (Player actor : List.of(player, fogPlayer)) {
            Game actorGame = actor.getGame();
            // ThirtyKAgendaAcButtonHandler
            String legacyText = FoWHelper.actorOrAnon(actorGame, actor, "A player")
                    + " invokes an obscure clause and follows the text" + " of a _" + "Leadership Rider" + "_ on \""
                    + "For" + "\".";
            Msg msg = Msg.of("golden.obscureClause")
                    .with("actor", Arg.playerOrFog(actor, Arg.FOG_A_PLAYER_CAPITAL))
                    .with("rider", Arg.raw("Leadership Rider"))
                    .with("outcome", Arg.raw("For"));
            List<Button> buttons = List.of(Buttons.gray("goldenGray", "Gray"));

            assertThat(sent(
                            channel,
                            () -> MessageHelper.sendMessageToChannel(channel, msg, SupportedLanguage.EN, actorGame)))
                    .containsExactlyElementsOf(
                            sent(channel, () -> MessageHelper.sendMessageToChannel(channel, legacyText)));
            assertThat(summaries(sentMessages(
                            channel,
                            () -> MessageHelper.sendMessageToChannelWithButtons(
                                    channel, msg, SupportedLanguage.EN, actorGame, buttons))))
                    .containsExactlyElementsOf(summaries(sentMessages(
                            channel,
                            () -> MessageHelper.sendMessageToChannelWithButtons(channel, legacyText, buttons))));
            assertThat(summaries(sentMessages(
                            channel,
                            () -> MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                                    channel, msg, SupportedLanguage.EN, actorGame, buttons))))
                    .containsExactlyElementsOf(summaries(sentMessages(
                            channel,
                            () -> MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                                    channel, legacyText, buttons))));
        }
        assertThat(sent(
                        channel,
                        () -> MessageHelper.sendMessageToChannel(
                                channel,
                                Msg.of("golden.obscureClause")
                                        .with("actor", Arg.playerOrFog(fogPlayer, Arg.FOG_A_PLAYER_CAPITAL))
                                        .with("rider", Arg.raw("Leadership Rider"))
                                        .with("outcome", Arg.raw("For")),
                                SupportedLanguage.EN,
                                fogGame)))
                .containsExactly(
                        "A player invokes an obscure clause and follows the text of a _Leadership Rider_ on \"For\".");
    }

    @Test
    void correctChannelOverloadsSendTheSameText() {
        game.setMainChannelID(channel.getId());
        assertThat(player.getCorrectChannel()).isEqualTo(channel);
        // CoreFactoryButtonHandler
        String legacyText =
                player.getRepresentation() + ", please choose the facility you wish to replace the Core Factory.";
        Msg msg = Msg.of("golden.chooseFacility").with("player", Arg.player(player, Arg.PlayerForm.REPRESENTATION));
        List<Button> buttons = List.of(Buttons.green("goldenFacility", "Facility"));

        assertThat(sent(channel, () -> MessageHelper.sendMessageToCorrectChannel(player, msg)))
                .containsExactlyElementsOf(sent(
                        channel, () -> MessageHelper.sendMessageToChannel(player.getCorrectChannel(), legacyText)));
        assertThat(summaries(sentMessages(
                        channel, () -> MessageHelper.sendMessageToCorrectChannelWithButtons(player, msg, buttons))))
                .containsExactlyElementsOf(summaries(sentMessages(
                        channel,
                        () -> MessageHelper.sendMessageToChannelWithButtons(
                                player.getCorrectChannel(), legacyText, buttons))));
    }

    @Test
    void correctChannelOverloadsInFogUseThePrivateChannel() {
        TextChannel privateChannel = discord.createTextChannel("goldenfog-sol-private");
        Game fogGame = new Game();
        fogGame.setName("goldenfog");
        fogGame.setFowMode(true);
        Player fogPlayer = spy(new Player("sol-user", "sol", fogGame));
        fogPlayer.setFaction("sol");
        fogPlayer.setColor("blue");
        doReturn(privateChannel).when(fogPlayer).getCorrectChannel();
        // NiflheimLegendaryButtonHandler, with the owner shown through the fog placeholder
        String legacyText = fogPlayer.getRepresentationUnfogged() + ", discard 1 action card due to "
                + FoWHelper.actorOrAnon(fogGame, fogPlayer, "another player") + "'s _Hvergelmir's Haze_.";
        Msg msg = Msg.of("golden.hvergelmir")
                .with("target", Arg.player(fogPlayer, Arg.PlayerForm.UNFOGGED))
                .with("owner", Arg.playerOrFog(fogPlayer, Arg.FOG_ANOTHER_PLAYER));
        List<Button> buttons = List.of(Buttons.red("goldenDiscard", "Discard"));

        List<String> legacy =
                sent(privateChannel, () -> MessageHelper.sendMessageToChannel(privateChannel, legacyText));
        assertThat(legacy.getFirst()).contains("another player's");
        assertThat(sent(privateChannel, () -> MessageHelper.sendMessageToCorrectChannel(fogPlayer, msg)))
                .containsExactlyElementsOf(legacy);
        assertThat(summaries(sentMessages(
                        privateChannel,
                        () -> MessageHelper.sendMessageToCorrectChannelWithButtons(fogPlayer, msg, buttons))))
                .containsExactlyElementsOf(summaries(sentMessages(
                        privateChannel,
                        () -> MessageHelper.sendMessageToChannelWithButtons(privateChannel, legacyText, buttons))));
    }

    @Test
    void stringEmojiButtonMatchesTheStringFactory() {
        // StartTurnService.offerProveEnduranceQueue
        Button legacy = Buttons.red("autoProveEndurance_no", "Decline Prove Endurance", "🙅");
        Button localized = Buttons.red(
                "autoProveEndurance_no", Msg.of("golden.declineProveEndurance.button"), SupportedLanguage.EN, "🙅");

        assertThat(summary(localized)).isEqualTo(summary(legacy));
        assertThat(summary(
                        Buttons.blue("b", Msg.of("golden.declineProveEndurance.button"), SupportedLanguage.EN, "🙅")))
                .isEqualTo(summary(Buttons.blue("b", "Decline Prove Endurance", "🙅")));
        assertThat(summary(
                        Buttons.gray("b", Msg.of("golden.declineProveEndurance.button"), SupportedLanguage.EN, "🙅")))
                .isEqualTo(summary(Buttons.gray("b", "Decline Prove Endurance", "🙅")));
        assertThat(summary(
                        Buttons.green("b", Msg.of("golden.declineProveEndurance.button"), SupportedLanguage.EN, "🙅")))
                .isEqualTo(summary(Buttons.green("b", "Decline Prove Endurance", "🙅")));
    }

    private static List<String> summaries(List<FakeMessage> messages) {
        List<String> result = new ArrayList<>(contents(messages));
        result.addAll(buttonSummaries(messages));
        return result;
    }

    private static String summary(Button button) {
        return button.getStyle() + "|" + button.getCustomId() + "|" + button.getLabel() + "|"
                + (button.getEmoji() == null ? "" : button.getEmoji().getFormatted());
    }

    private record Case(String name, Supplier<String> legacy, Msg msg) {}

    /** Templates copied from real sends in src/main; the comment on each names the call site. */
    private List<Case> cases() {
        String actionCardId =
                Mapper.getActionCards().keySet().stream().sorted().findFirst().orElseThrow();
        String actionCardTitle = Mapper.getActionCard(actionCardId).getName();
        List<Case> cases = new ArrayList<>();
        // TkEndorseResolver
        cases.add(new Case(
                "endorsed",
                () -> player.getRepresentation() + " has been _Endorse_d.",
                Msg.of("golden.endorsed").with("player", Arg.playerPing(player))));
        // XinHeroHandler
        cases.add(new Case("tsaoResolved", () -> "**Tsao** has finished resolving.", Msg.of("golden.tsaoResolved")));
        // ExhaustSC
        cases.add(new Case(
                "exhaustedSc",
                () -> "Exhausted **" + "Leadership" + "**.",
                Msg.of("golden.exhaustedSc").with("sc", Arg.raw("Leadership"))));
        // AgendaWhensAftersHelper: apostrophe between letters
        cases.add(new Case("noEdynRider", () -> "You don't have the _Edyn Rider_.", Msg.of("golden.noEdynRider")));
        // ButtonHelper
        cases.add(new Case(
                "thundersEdgeRelics",
                () -> "This game will use the Thunder's Edge relics",
                Msg.of("golden.thundersEdgeRelics")));
        cases.add(
                new Case("noPathTokens", () -> "You do not have any **Path** tokens.", Msg.of("golden.noPathTokens")));
        // DiscordantStarsHelper: inline code
        cases.add(new Case("addTile", () -> "Use `/map add_tile` to add it to the map.", Msg.of("golden.addTile")));
        // TkHelperUnits
        cases.add(new Case(
                "moyin",
                () -> player.getRepresentationNoPing() + " is using _Moyin's Chosen_.",
                Msg.of("golden.moyin").with("ident", Arg.player(player))));
        // EndGameService
        cases.add(new Case(
                "gameEnded",
                () -> "**Game: `" + game.getName() + "` has ended!**",
                Msg.of("golden.gameEnded").with("gameName", Arg.raw(game.getName()))));
        // ActionCardHelper: two apostrophes and a model name
        cases.add(new Case(
                "purgedWithDok",
                () -> {
                    String message = FoWHelper.actorOrAnon(game, player, "someone");
                    message += " purged ";
                    message += "the action card _" + actionCardTitle + "_";
                    message += " using _Dok 'N Pic's Salvage Yard_.";
                    return message;
                },
                Msg.of("golden.purgedWithDok")
                        .with("actor", Arg.player(player))
                        .with("card", Arg.model(ModelType.ACTION_CARD, actionCardId))));
        // TfArbitrateResolver: subtext line
        cases.add(new Case(
                "arbitrate",
                () -> "-# You must get permission from " + player.getRepresentation()
                        + " in order to resolve this edict.",
                Msg.of("golden.arbitrate").with("resolver", Arg.playerPing(player))));
        // ActionCardHelper.drawActionCards: plural
        for (int count : new int[] {1, 3}) {
            cases.add(new Case(
                    "drewActionCards" + count,
                    () -> player.getRepresentation() + " drew " + StringHelper.pluralize(count, "action card") + ""
                            + ".",
                    Msg.of("golden.drewActionCards")
                            .with("player", Arg.playerPing(player))
                            .with("count", Arg.count(count))));
        }
        // ActionCardHelper: plural with ::group-off so 1000 matches StringHelper.pluralize
        for (int count : new int[] {1, 2, 1000}) {
            cases.add(new Case(
                    "addedFighters" + count,
                    () -> "Added " + StringHelper.pluralize(count, "fighter") + ".",
                    Msg.of("golden.addedFighters").with("count", Arg.count(count))));
        }
        // SliceDraftableSettings placeholder text: literal braces
        cases.add(new Case(
                "slicePlaceholder", () -> "{112} 25 30 -1 -1 -1 83a 35 40 ...", Msg.of("golden.slicePlaceholder")));
        // CardsInfoService: multi-line text block
        cases.add(new Case("whisperHelp", () -> """
                        You may whisper to people from here by starting a message with `to[color]` or `to[faction]`.\

                        You may schedule a message to yourself (delivered at start of your next turn) by starting a message with `tofutureme`.\

                        You may schedule a message to others (delivered at start of their next turn) by starting a message with `tofuture[color]` or `tofuture[faction]`.""", Msg.of("golden.whisperHelp")));
        // ButtonHelper: emoji and a trailing space
        cases.add(new Case(
                "infantryDied",
                () -> UnitEmojis.infantry + " died. Rolling for resurrection. ",
                Msg.of("golden.infantryDied").with("infantry", Arg.emoji(UnitEmojis.infantry))));
        // AgendaHelper: emoji and a leading space
        cases.add(new Case(
                "speakerToken",
                () -> " and the " + MiscEmojis.SpeakerToken + " Speaker Token",
                Msg.of("golden.speakerToken").with("speaker", Arg.emoji(MiscEmojis.SpeakerToken))));
        // TransactionHelper: emoji literal in the pattern
        cases.add(new Case(
                "transaction",
                () -> "**🤝 Transaction:** " + "sent 2 trade goods",
                Msg.of("golden.transaction").with("details", Arg.raw("sent 2 trade goods"))));
        return cases;
    }

    private List<String> sent(MessageChannel target, Runnable send) {
        return contents(sentMessages(target, send));
    }

    private List<FakeMessage> sentMessages(MessageChannel target, Runnable send) {
        List<FakeMessage> live = discord.channel(target.getIdLong()).liveMessages();
        int before = live.size();
        send.run();
        List<FakeMessage> after = discord.channel(target.getIdLong()).liveMessages();
        return List.copyOf(after.subList(before, after.size()));
    }

    private static List<String> contents(List<FakeMessage> messages) {
        return messages.stream().map(FakeMessage::content).toList();
    }

    private static List<String> buttonSummaries(List<FakeMessage> messages) {
        return messages.stream()
                .flatMap(message -> message.buttons().stream())
                .map(button -> button.getStyle() + "|" + button.getCustomId() + "|" + button.getLabel() + "|"
                        + (button.getEmoji() == null ? "" : button.getEmoji().getFormatted()))
                .toList();
    }
}
