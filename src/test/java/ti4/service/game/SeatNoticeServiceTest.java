package ti4.service.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.service.game.SeatNoticeService.HandCards;
import ti4.testUtils.BaseTi4Test;

class SeatNoticeServiceTest extends BaseTi4Test {

    private Game game;
    private Player victim;
    private Player culprit;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("pbd1");
        victim = seat("victimId", "Vic", "arborec", "green");
        culprit = seat("culpritId", "Cul", "hacan", "yellow");
    }

    @Test
    void theOwnerIsToldWhoShowedTheirHand() {
        assertThat(noticesTo(
                        victim,
                        () -> SeatNoticeService.notifyHandShownByOther(
                                event("culpritId", "Cul"), victim, culprit, HandCards.SECRET_OBJECTIVES)))
                .singleElement()
                .asString()
                .contains("Cul used `/so show_all`", "all of your secret objectives");
    }

    @Test
    void theOwnerIsToldWhichCardWasShown() {
        assertThat(noticesTo(
                        victim,
                        () -> SeatNoticeService.notifyCardShownByOther(
                                event("culpritId", "Cul"), victim, culprit, HandCards.ACTION_CARDS, "Sabotage")))
                .singleElement()
                .asString()
                .contains("one of your action cards", "It was _Sabotage_.");
    }

    @Test
    void showingYourOwnCardsSendsNoNotice() {
        assertThat(noticesTo(
                        victim,
                        () -> SeatNoticeService.notifyHandShownByOther(
                                event("victimId", "Vic"), victim, culprit, HandCards.ACTION_CARDS)))
                .isEmpty();
    }

    @Test
    void fogHidesTheCulpritAndTheViewer() {
        game.setFowMode(true);

        assertThat(noticesTo(
                        victim,
                        () -> SeatNoticeService.notifyHandShownByOther(
                                event("culpritId", "Cul"), victim, culprit, HandCards.PROMISSORY_NOTES)))
                .singleElement()
                .asString()
                .contains("someone used", "another player")
                .doesNotContain("Cul", "acan", "ellow");
    }

    @Test
    void theOwnerIsToldAboutTheSearchWarrant() {
        victim.setSearchWarrant(true);

        assertThat(noticesTo(
                        victim,
                        () -> SeatNoticeService.notifySearchWarrantFlippedByOther(event("culpritId", "Cul"), victim)))
                .singleElement()
                .asString()
                .contains("your secret objectives are now public");
    }

    // The player is pinged directly, since in a community game the usual name pings the team and not the seat's owner.
    @Test
    void theOwnerIsPingedAboutANewTeammate() {
        User added = user("newId", "Newbie");

        assertThat(noticesTo(
                        victim,
                        () -> SeatNoticeService.notifyTeammatesAdded(
                                event("culpritId", "Cul"), victim, List.of(added))))
                .singleElement()
                .asString()
                .contains("<@victimId>", "Cul added Newbie to your team");
    }

    @Test
    void bothSeatsAreToldAboutASwap() {
        assertThat(noticesTo(
                        victim, () -> SeatNoticeService.notifySeatsSwapped(event("culpritId", "Cul"), victim, culprit)))
                .singleElement()
                .asString()
                .contains("swap you with Cul");
        assertThat(noticesTo(
                        culprit,
                        () -> SeatNoticeService.notifySeatsSwapped(event("culpritId", "Cul"), victim, culprit)))
                .singleElement()
                .asString()
                .contains("swap you with Vic");
    }

    private static List<String> noticesTo(Player player, Runnable action) {
        List<String> sent = new ArrayList<>();
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            messages.when(() -> MessageHelper.sendMessageToPlayerCardsInfoThread(eq(player), any(Msg.class)))
                    .thenAnswer(call -> sent.add(call.<Msg>getArgument(1).build(SupportedLanguage.EN)));
            action.run();
        }
        return sent;
    }

    private Player seat(String userId, String name, String faction, String color) {
        Player player = game.addPlayer(userId, name);
        player.setFaction(faction);
        player.setColor(color);
        return player;
    }

    private static SlashCommandInteractionEvent event(String userId, String name) {
        SlashCommandInteractionEvent event = mock(SlashCommandInteractionEvent.class);
        User user = user(userId, name);
        when(event.getUser()).thenReturn(user);
        when(event.getFullCommandName()).thenReturn("so show_all");
        return event;
    }

    private static User user(String userId, String name) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(userId);
        when(user.getName()).thenReturn(name);
        return user;
    }
}
