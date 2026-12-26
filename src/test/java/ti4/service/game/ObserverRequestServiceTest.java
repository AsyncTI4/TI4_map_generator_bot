package ti4.service.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.message.MessageHelper;
import ti4.service.game.ObserverRequestService.Outcome;
import ti4.testUtils.BaseTi4Test;

class ObserverRequestServiceTest extends BaseTi4Test {

    private static final String PING = "<@&role>";

    private final Guild guild = mock(Guild.class);
    private final TextChannel tableTalk = mock(TextChannel.class);
    private Game game;
    private Player other;
    private MockedStatic<MessageHelper> messages;
    private MockedStatic<ObserverAccessService> access;

    @BeforeEach
    void setUp() {
        Game real = new Game();
        real.newGameSetup();
        real.setName("pbd1");
        game = spy(real);
        other = seat("other", "hacan", "yellow");
        doReturn(guild).when(game).getGuild();
        doReturn(tableTalk).when(game).getTableTalkChannel();
        doReturn(PING).when(game).getPing();
        messages = mockStatic(MessageHelper.class);
        access = mockStatic(ObserverAccessService.class);
    }

    @AfterEach
    void closeMocks() {
        messages.close();
        access.close();
    }

    @Test
    void aRequestPingsTheTableAndGivesNoAccessYet() {
        assertThat(request("asker", "watcher")).isEqualTo(Outcome.AWAITING_APPROVAL);

        verifyRequestsPosted(1);
        verifyPings(1);
        verifyGranted(never());
    }

    @Test
    void aSeatedPlayerAddsAnObserverWithoutApproval() {
        assertThat(request("other", "watcher")).isEqualTo(Outcome.GRANTED);

        verifyRequestsPosted(0);
        verifyGranted(times(1));
    }

    // Anyone can use /game join, so an outsider must not be able to approve themself that way.
    @Test
    void someoneWhoJoinedWithoutAFactionStillNeedsApproval() {
        game.addPlayer("joined", "joined");

        assertThat(request("joined", "watcher")).isEqualTo(Outcome.AWAITING_APPROVAL);
        verifyGranted(never());
    }

    // An observer of a fog game can read every private channel, so a player alone may not let someone in.
    @Test
    void aSeatedPlayerInFogStillNeedsTheGm() {
        game.setFowMode(true);
        Player gm = game.addPlayer("gm", "gm");
        doReturn(List.of(gm)).when(game).getPlayersWithGMRole();

        assertThat(request("other", "watcher")).isEqualTo(Outcome.AWAITING_APPROVAL);
        verifyGranted(never());
    }

    @Test
    void aPlayerCanApprove() {
        request("asker", "watcher");
        approve("other", other, "watcher");

        verifyGranted(times(1));
    }

    @Test
    void theAskerAndTheObserverCannotApprove() {
        request("asker", "watcher");
        approve("asker", seat("asker", "arborec", "green"), "watcher");
        approve("watcher", other, "watcher");

        verifyGranted(never());
    }

    // Anyone can use /game join, which makes them a player without a faction.
    @Test
    void someoneWhoJoinedWithoutAFactionCannotApprove() {
        Player joined = game.addPlayer("joined", "joined");
        request("asker", "watcher");
        approve("joined", joined, "watcher");

        verifyGranted(never());
    }

    @Test
    void repeatingAnOpenRequestPostsNothingNew() {
        request("asker", "watcher");
        assertThat(request("asker", "watcher")).isEqualTo(Outcome.REFUSED);

        verifyRequestsPosted(1);
    }

    @Test
    void onlyTheFirstOfSeveralOpenRequestsPingsAndTheFourthIsRefused() {
        request("asker", "one");
        request("asker", "two");
        request("asker", "three");
        assertThat(request("asker", "four")).isEqualTo(Outcome.REFUSED);

        verifyRequestsPosted(3);
        verifyPings(1);
    }

    @Test
    void aDeniedObserverCannotBeRequestedAgainStraightAway() {
        request("asker", "watcher");
        ObserverRequestService.deny(press("other"), game, other, "observerDeny_watcher");

        assertThat(request("asker", "watcher")).isEqualTo(Outcome.REFUSED);
        verifyRequestsPosted(1);
        verifyGranted(never());
    }

    @Test
    void anOldButtonCannotApproveADeniedRequest() {
        request("asker", "watcher");
        ObserverRequestService.deny(press("other"), game, other, "observerDeny_watcher");
        approve("other", other, "watcher");

        verifyGranted(never());
    }

    @Test
    void removingAnApprovedObserverMeansANewApprovalIsNeeded() {
        request("asker", "watcher");
        approve("other", other, "watcher");
        assertThat(request("asker", "watcher")).isEqualTo(Outcome.GRANTED);

        ObserverRequestService.forgetApproval(game, "watcher");

        assertThat(request("asker", "watcher")).isEqualTo(Outcome.AWAITING_APPROVAL);
    }

    @Test
    void aFinishedGameNeedsNoApproval() {
        game.setHasEnded(true);

        assertThat(request("asker", "watcher")).isEqualTo(Outcome.GRANTED);
    }

    @Test
    void inFogOnlyTheGmCanApprove() {
        game.setFowMode(true);
        TextChannel gmRoom = mock(TextChannel.class);
        when(guild.getTextChannelsByName("pbd1-gm-room", true)).thenReturn(List.of(gmRoom));
        Player gm = game.addPlayer("gm", "gm");
        doReturn(List.of(gm)).when(game).getPlayersWithGMRole();

        request("asker", "watcher");
        messages.verify(() -> MessageHelper.sendMessageToChannelWithButtons(
                org.mockito.ArgumentMatchers.eq(gmRoom), contains("<@gm>"), any(List.class)));

        approve("other", other, "watcher");
        verifyGranted(never());
        approve("gm", gm, "watcher");
        verifyGranted(times(1));
    }

    @Test
    void fogWithoutAGmRefusesObservers() {
        game.setFowMode(true);
        doReturn(List.of()).when(game).getPlayersWithGMRole();

        assertThat(request("asker", "watcher")).isEqualTo(Outcome.REFUSED);
    }

    private Outcome request(String askerId, String observerId) {
        SlashCommandInteractionEvent event = mock(SlashCommandInteractionEvent.class);
        User user = user(askerId);
        when(event.getUser()).thenReturn(user);
        return ObserverRequestService.request(event, game, member(observerId));
    }

    private void approve(String userId, Player presser, String observerId) {
        member(observerId);
        ObserverRequestService.approve(press(userId), game, presser, "observerApprove_" + observerId);
    }

    private static ButtonInteractionEvent press(String userId) {
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, org.mockito.Mockito.RETURNS_DEEP_STUBS);
        User user = user(userId);
        when(event.getUser()).thenReturn(user);
        return event;
    }

    private Member member(String id) {
        Member member = mock(Member.class);
        User user = user(id);
        when(member.getId()).thenReturn(id);
        when(member.getUser()).thenReturn(user);
        when(guild.getMemberById(id)).thenReturn(member);
        return member;
    }

    private static User user(String id) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        when(user.getName()).thenReturn(id);
        return user;
    }

    private Player seat(String userId, String faction, String color) {
        Player player = game.addPlayer(userId, userId);
        player.setFaction(faction);
        player.setColor(color);
        return player;
    }

    private void verifyRequestsPosted(int count) {
        messages.verify(
                () -> MessageHelper.sendMessageToChannelWithButtons(any(), anyString(), any(List.class)), times(count));
    }

    private void verifyPings(int count) {
        messages.verify(
                () -> MessageHelper.sendMessageToChannelWithButtons(any(), contains(PING), any(List.class)),
                times(count));
    }

    private void verifyGranted(org.mockito.verification.VerificationMode mode) {
        access.verify(() -> ObserverAccessService.grant(any(), any()), mode);
    }
}
