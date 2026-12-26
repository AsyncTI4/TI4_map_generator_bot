package ti4.service.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import java.util.Collection;
import java.util.List;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.attribute.ICategorizableChannel;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.ForumChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.unions.IThreadContainerUnion;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ti4.discord.JdaService;
import ti4.testUtils.BaseTi4Test;

class CreateGameLaunchPostServiceTest extends BaseTi4Test {

    private final Guild guild = mock(Guild.class);
    private final Category russianCategory = mock(Category.class);
    private Guild previous;

    @BeforeEach
    void russianSection() {
        previous = JdaService.guildPrimary;
        JdaService.guildPrimary = guild;
        ForumChannel recruitment = mock(ForumChannel.class);
        when(recruitment.getId()).thenReturn("102");
        when(recruitment.getParentCategory()).thenReturn(russianCategory);
        when(guild.getForumChannelsByName("создание-игр", true)).thenReturn(List.of(recruitment));
    }

    @AfterEach
    void restoreGuild() {
        JdaService.guildPrimary = previous;
    }

    @Test
    void russianPrivatePostHasRussianSignupButtonsWithoutMatchmaking() {
        List<Button> buttons = postedButtons("103", "создание-закрытых-игр");

        assertThat(buttons)
                .extracting(Button::getCustomId)
                .contains("joinGameList", "launchGame")
                .doesNotContain("searchForPlayers~MDL", "queueForGame~MDL");
        assertThat(buttons).extracting(Button::getLabel).contains("Запустить игру");
    }

    @Test
    void russianRecruitmentPostHasTheEnglishButtonLayout() {
        assertThat(postedButtons("102", "создание-игр"))
                .extracting(Button::getCustomId)
                .containsExactly(
                        "joinGameList",
                        "leaveGameList",
                        "editPlayers~MDL",
                        "removePlayers~MDL",
                        "addSillyName~MDL",
                        "searchForPlayers~MDL",
                        "leaveMatchmaking",
                        "launchGame");
    }

    private List<Button> postedButtons(String forumId, String forumName) {
        ThreadChannel post = mock(ThreadChannel.class);
        IThreadContainerUnion forum =
                mock(IThreadContainerUnion.class, withSettings().extraInterfaces(ICategorizableChannel.class));
        when(post.getGuild()).thenReturn(guild);
        when(post.getParentChannel()).thenReturn(forum);
        when(forum.getId()).thenReturn(forumId);
        when(forum.getName()).thenReturn(forumName);
        when(((ICategorizableChannel) forum).getParentCategory()).thenReturn(russianCategory);
        MessageCreateAction action = mock(MessageCreateAction.class);
        when(post.sendMessage(anyString())).thenReturn(action);
        when(action.addComponents(anyCollection())).thenReturn(action);

        CreateGameLaunchPostService.postLaunchButtons(post, List.of(), "");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<ActionRow>> rows = ArgumentCaptor.forClass(Collection.class);
        verify(action).addComponents(rows.capture());
        return rows.getValue().stream()
                .flatMap(row -> row.getButtons().stream())
                .toList();
    }
}
