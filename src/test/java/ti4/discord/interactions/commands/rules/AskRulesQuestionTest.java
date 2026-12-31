package ti4.discord.interactions.commands.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ti4.discord.JdaService;
import ti4.testUtils.BaseTi4Test;

class AskRulesQuestionTest extends BaseTi4Test {

    private static final String RUSSIAN_CHANNEL = "вопросы-по-правилам";

    private final Guild hub = mock(Guild.class);
    private final TextChannel english = channel();
    private final TextChannel russian = channel();
    private Guild previousHub;

    @BeforeEach
    void bothRulesChannels() {
        previousHub = JdaService.guildPrimary;
        JdaService.guildPrimary = hub;
        when(hub.getTextChannelsByName("ti4-rules", true)).thenReturn(List.of(english));
        when(hub.getTextChannelsByName(RUSSIAN_CHANNEL, true)).thenReturn(List.of(russian));
    }

    @AfterEach
    void restoreHub() {
        JdaService.guildPrimary = previousHub;
    }

    @Test
    void englishQuestionsKeepTheirChannelAndWording() {
        ask("Can I retreat?", DiscordLocale.ENGLISH_US);

        assertThat(sentTo(english)).isEqualTo("A player asked, \"Can I retreat?\"");
        verify(russian, never()).sendMessage(any(MessageCreateData.class));
    }

    @Test
    void cyrillicQuestionsGoToTheRussianChannelEvenFromAnEnglishClient() {
        ask("Можно ли отступить?", DiscordLocale.ENGLISH_US);

        assertThat(sentTo(russian)).isEqualTo("Игрок спрашивает: «Можно ли отступить?»");
        verify(english, never()).sendMessage(any(MessageCreateData.class));
    }

    // Discord shows the command as "/правила спросить" to these players, whatever they type into it.
    @Test
    void theRussianCommandGoesToTheRussianChannelWithoutCyrillicInTheQuestion() {
        ask("PDS II + Nekro?", DiscordLocale.RUSSIAN);

        assertThat(sentTo(russian)).contains("PDS II + Nekro?");
        verify(english, never()).sendMessage(any(MessageCreateData.class));
    }

    @Test
    void russianQuestionsAreNotLostWhileTheRussianChannelIsMissingOrAmbiguous() {
        when(hub.getTextChannelsByName(RUSSIAN_CHANNEL, true)).thenReturn(List.of());
        ask("Можно ли отступить?", DiscordLocale.RUSSIAN);
        assertThat(sentTo(english)).contains("Можно ли отступить?");

        TextChannel duplicate = channel();
        when(hub.getTextChannelsByName(RUSSIAN_CHANNEL, true)).thenReturn(List.of(russian, duplicate));
        ask("Можно ли отступить?", DiscordLocale.RUSSIAN);
        verify(russian, never()).sendMessage(any(MessageCreateData.class));
    }

    private static void ask(String question, DiscordLocale locale) {
        SlashCommandInteractionEvent event = mock(SlashCommandInteractionEvent.class);
        OptionMapping option = mock(OptionMapping.class);
        when(option.getAsString()).thenReturn(question);
        when(event.getOption("question")).thenReturn(option);
        when(event.getUserLocale()).thenReturn(locale);
        new AskRulesQuestion().execute(event);
    }

    private static String sentTo(TextChannel channel) {
        ArgumentCaptor<MessageCreateData> message = ArgumentCaptor.forClass(MessageCreateData.class);
        verify(channel).sendMessage(message.capture());
        return message.getValue().getContent();
    }

    private static TextChannel channel() {
        TextChannel channel = mock(TextChannel.class);
        MessageCreateAction action = mock(MessageCreateAction.class);
        when(channel.sendMessage(any(MessageCreateData.class))).thenReturn(action);
        return channel;
    }
}
