package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEFAULTS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.invocation.InvocationOnMock;
import ti4.discord.JdaService;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.UnusedCommanderHelper;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class BrokeredAllianceFogTest extends BaseTi4Test {

    private static final String IDENTITIES = "(?is).*\\b(sol|hacan|letnev|blue|red|green)\\b.*";

    private final Map<Object, List<String>> textByChannel = new HashMap<>();
    private final ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);
    private Game game;
    private Player sol;
    private Player hacan;
    private Player letnev;
    private MockedStatic<MessageHelper> messages;
    private MockedStatic<ButtonHelper> buttons;
    private MockedStatic<UnusedCommanderHelper> commanders;

    @BeforeEach
    void setUp() {
        JdaService.jda = mock(JDA.class);
        game = new Game();
        game.setName("brokered-fog");
        game.setMainChannelID(channel("300000000000000001"));
        sol = seat("sol", "blue", "300000000000000002");
        hacan = seat("hacan", "red", "300000000000000003");
        letnev = seat("letnev", "green", "300000000000000004");

        messages = mockStatic(MessageHelper.class, this::record);
        buttons = mockStatic(ButtonHelper.class);
        commanders = mockStatic(UnusedCommanderHelper.class);
        commanders
                .when(() -> UnusedCommanderHelper.getUnusedCommander(eq(game), anySet()))
                .thenReturn("jolnarcommander");
    }

    @AfterEach
    void tearDown() {
        commanders.close();
        buttons.close();
        messages.close();
    }

    @Test
    void fogAsksEachPlayerPrivatelyAndNamesNobodyInTheSharedChannel() {
        game.setFowMode(true);

        BrokeredAllianceAcd2ButtonHandler.revealBrokeredAlliance(sol, game, event);

        assertThat(sent(hacan)).contains("Allow (Red)", "Refuse (Red)");
        assertThat(sent(letnev)).contains("Allow (Green)", "Refuse (Green)");
        assertThat(sent(hacan)).noneMatch(text -> text.matches("(?is).*\\b(sol|blue|letnev|green)\\b.*"));
        assertThat(sent(sol)).isEmpty();
        assertThat(shared()).containsExactly("Someone revealed this alliance ability with _Brokered Alliance_.");
    }

    @Test
    void fogKeepsTheAnswerAnonymousButTellsWhoeverPlayedTheCard() {
        game.setFowMode(true);
        BrokeredAllianceAcd2ButtonHandler.revealBrokeredAlliance(sol, game, event);

        BrokeredAllianceAcd2ButtonHandler.refuseBrokeredAlliance(hacan, game, event, "brokeredAllianceRefuse_sol");
        BrokeredAllianceAcd2ButtonHandler.allowBrokeredAlliance(letnev, game, event, "brokeredAllianceAllow_sol");

        assertThat(sol.hasLeader("jolnarcommander")).isTrue();
        assertThat(shared()).hasSize(3).noneMatch(text -> text.matches(IDENTITIES));
        assertThat(sent(sol))
                .singleElement()
                .asString()
                .startsWith("Someone allowed it")
                .doesNotContain("reen");
    }

    @Test
    void fogRemovesAPrivateRequestThatSomeoneElseAlreadySettled() {
        game.setFowMode(true);
        BrokeredAllianceAcd2ButtonHandler.revealBrokeredAlliance(sol, game, event);
        BrokeredAllianceAcd2ButtonHandler.allowBrokeredAlliance(letnev, game, event, "brokeredAllianceAllow_sol");

        ButtonInteractionEvent latePress = mock(ButtonInteractionEvent.class);
        BrokeredAllianceAcd2ButtonHandler.allowBrokeredAlliance(hacan, game, latePress, "brokeredAllianceAllow_sol");

        buttons.verify(() -> ButtonHelper.deleteMessage(latePress), times(1));
    }

    @Test
    void outsideFogOneSharedMessageAsksEveryoneByName() {
        BrokeredAllianceAcd2ButtonHandler.revealBrokeredAlliance(sol, game, event);

        assertThat(shared()).contains("Allow (Hacan)", "Refuse (Hacan)", "Allow (Letnev)", "Refuse (Letnev)");
        assertThat(shared()).anyMatch(text -> text.contains("Blue") && text.contains("revealed this alliance"));
    }

    private String channel(String id) {
        TextChannel channel = mock(TextChannel.class);
        when(channel.getName()).thenReturn("brokered-fog-" + id);
        when(JdaService.jda.getTextChannelById(id)).thenReturn(channel);
        return id;
    }

    private Player seat(String faction, String color, String privateChannelId) {
        Player player = game.addPlayer(faction + "-user", faction + "-user");
        player.setFaction(faction);
        player.setColor(color);
        player.setPrivateChannelID(channel(privateChannelId));
        return player;
    }

    private List<String> shared() {
        return textByChannel.getOrDefault(game.getActionsChannel(), List.of());
    }

    private List<String> sent(Player player) {
        return textByChannel.getOrDefault(player.getPrivateChannel(), List.of());
    }

    // Collects message text and button labels per channel. Embeds are left out: they show the revealed leader.
    private Object record(InvocationOnMock sent) throws Throwable {
        Object[] arguments = sent.getArguments();
        if (arguments.length > 0) {
            Object channel = arguments[0] instanceof Player player ? player.getCorrectChannel() : arguments[0];
            List<String> texts = textByChannel.computeIfAbsent(channel, key -> new ArrayList<>());
            for (Object argument : arguments) {
                if (argument instanceof String text) texts.add(text);
                if (argument instanceof Msg msg) texts.add(msg.build(game));
                if (argument instanceof Collection<?> items) {
                    items.stream()
                            .filter(Button.class::isInstance)
                            .map(item -> ((Button) item).getLabel())
                            .forEach(texts::add);
                }
            }
        }
        return RETURNS_DEFAULTS.answer(sent);
    }
}
