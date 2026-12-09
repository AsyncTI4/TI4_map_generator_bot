package ti4.service.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.utils.FileUpload;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class RoundOneFactionReferencesTest extends BaseTi4Test {
    private final Game game = mock(Game.class);
    private final TextChannel actions = mock(TextChannel.class);

    @Test
    void russianGameUsesBothScansAndFallsBackForHomebrewFactions() {
        Player keleres = player("keleresm");
        Player vaden = player("vaden");
        when(game.getActionsChannel()).thenReturn(actions);
        when(game.getRealPlayers()).thenReturn(List.of(keleres, vaden));

        try (var lang = mockStatic(Lang.class);
                var messages = mockStatic(MessageHelper.class)) {
            lang.when(() -> Lang.of(game)).thenReturn(SupportedLanguage.RU);
            RoundOneFactionReferences.send(game);

            messages.verify(() -> MessageHelper.sendMessageWithFiles(
                    eq(actions),
                    argThat(files -> files.size() == 3
                            && "keleres-front.webp".equals(files.get(0).getName())
                            && "keleres-back.webp".equals(files.get(1).getName())
                            && files.get(2).getName().startsWith("vaden_ref_")),
                    argThat(text -> text.startsWith("Справочные материалы")),
                    eq(true),
                    eq(false)));
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void russianPreferenceSendsOnlyThePlayersOwnScansPrivately(boolean fog) {
        Player russian = player("mahact");
        Player english = player("sol");
        ThreadChannel cards = mock(ThreadChannel.class);
        when(russian.getCardsInfoThread()).thenReturn(cards);
        when(game.getActionsChannel()).thenReturn(actions);
        when(game.getRealPlayers()).thenReturn(List.of(russian, english));
        when(game.isFowMode()).thenReturn(fog);

        try (var lang = mockStatic(Lang.class);
                var messages = mockStatic(MessageHelper.class)) {
            lang.when(() -> Lang.of(game)).thenReturn(SupportedLanguage.EN);
            lang.when(() -> Lang.of(russian)).thenReturn(SupportedLanguage.RU);
            lang.when(() -> Lang.of(english)).thenReturn(SupportedLanguage.EN);
            RoundOneFactionReferences.send(game);

            messages.verify(() -> MessageHelper.sendMessageWithFiles(
                    eq(cards),
                    argThat(files -> names(files).equals(List.of("mahact-front.webp", "mahact-back.webp"))),
                    argThat(text -> text.startsWith("Лицевая и оборотная стороны")),
                    eq(false),
                    eq(false)));
            if (!fog) {
                messages.verify(() -> MessageHelper.sendMessageWithFiles(
                        eq(actions),
                        argThat(files -> files.size() == 2
                                && files.get(0).getName().startsWith("mahact_ref_")
                                && files.get(1).getName().startsWith("sol_ref_")),
                        argThat(text -> text.startsWith("Here are")),
                        eq(true),
                        eq(false)));
            }
            messages.verifyNoMoreInteractions();
        }
    }

    @Test
    void thundersEdgeUsesTheEditionSpecificEnglishReferenceInRussianGames() {
        when(game.getActionsChannel()).thenReturn(actions);
        Player mahact = player("mahact");
        when(game.getRealPlayers()).thenReturn(List.of(mahact));
        when(game.isThundersEdge()).thenReturn(true);

        try (var lang = mockStatic(Lang.class);
                var messages = mockStatic(MessageHelper.class)) {
            lang.when(() -> Lang.of(game)).thenReturn(SupportedLanguage.RU);
            RoundOneFactionReferences.send(game);

            messages.verify(() -> MessageHelper.sendMessageWithFiles(
                    eq(actions),
                    argThat(files ->
                            files.size() == 1 && files.getFirst().getName().startsWith("mahact_ref_")),
                    argThat(text -> text.startsWith("Справочные материалы")),
                    eq(true),
                    eq(false)));
            messages.verifyNoMoreInteractions();
        }
    }

    @Test
    void sharedBoardsRespectTheAttachmentLimit() {
        when(game.getActionsChannel()).thenReturn(actions);
        List<Player> seats = List.of(
                player("sol"), player("yin"), player("winnu"), player("mahact"), player("cabal"), player("naalu"));
        when(game.getRealPlayers()).thenReturn(seats);

        try (var lang = mockStatic(Lang.class);
                var messages = mockStatic(MessageHelper.class)) {
            lang.when(() -> Lang.of(game)).thenReturn(SupportedLanguage.RU);
            RoundOneFactionReferences.send(game);

            var attachments = ArgumentCaptor.<List<FileUpload>>captor();
            messages.verify(
                    () -> MessageHelper.sendMessageWithFiles(
                            eq(actions),
                            attachments.capture(),
                            argThat(text -> text.startsWith("Справочные материалы")),
                            eq(true),
                            eq(false)),
                    times(2));
            assertThat(attachments.getAllValues()).extracting(List::size).containsExactly(10, 2);
            assertThat(names(attachments.getValue())).containsExactly("naalu-front.webp", "naalu-back.webp");
        }
    }

    private static Player player(String faction) {
        Player player = mock(Player.class);
        when(player.getFaction()).thenReturn(faction);
        return player;
    }

    private static List<String> names(List<FileUpload> files) {
        return files.stream().map(FileUpload::getName).toList();
    }
}
