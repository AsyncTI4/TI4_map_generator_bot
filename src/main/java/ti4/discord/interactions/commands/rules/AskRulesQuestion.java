package ti4.discord.interactions.commands.rules;

import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import ti4.discord.DiscordLanguageConstants;
import ti4.discord.JdaService;
import ti4.discord.interactions.commands.Subcommand;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SearchText;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;

class AskRulesQuestion extends Subcommand {

    private static final String QUESTION_OPTION = "question";
    private static final String RULES_CHANNEL_NAME =
            DiscordLanguageConstants.ENGLISH.names().rules();

    AskRulesQuestion() {
        super("ask", "Ask a rules question in the hub's ti4-rules channel");
        addOptions(new OptionData(OptionType.STRING, QUESTION_OPTION, "The rules question to ask").setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String question = event.getOption(QUESTION_OPTION).getAsString();

        TextChannel rulesChannel = rulesChannelFor(event, question);
        if (rulesChannel == null) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("command.askRulesQuestion.couldNotFindChannel")
                            .with("rULES", String.valueOf(RULES_CHANNEL_NAME))
                            .build(Lang.of(event, null)));
            return;
        }

        String message = Msg.of("command.askRulesQuestion.playerAsked")
                .with("question", question)
                .build(languageOf(rulesChannel));
        var messageData = new MessageCreateBuilder()
                .addContent(message)
                .setAllowedMentions(Collections.emptyList())
                .build();
        rulesChannel
                .sendMessage(messageData)
                .queue(
                        sentMessage -> MessageHelper.sendMessageToEventChannel(
                                event,
                                Msg.of("command.askRulesQuestion.questionHasBeenSentChannel")
                                        .with("rulesChannel", String.valueOf(rulesChannel.getJumpUrl()))
                                        .build(Lang.of(event, null))),
                        throwable -> {
                            BotLogger.catchRestError(throwable);
                            MessageHelper.sendMessageToEventChannel(
                                    event,
                                    Msg.of("command.askRulesQuestion.failedSendQuestionChannel")
                                            .with("rULES", rulesChannel.getName())
                                            .with("error", String.valueOf(throwable.getMessage()))
                                            .build(Lang.of(event, null)));
                        });
    }

    @Nullable
    private static TextChannel rulesChannelFor(SlashCommandInteractionEvent event, String question) {
        TextChannel russianChannel = DiscordLanguageConstants.RUSSIAN.rulesQuestions(JdaService.guildPrimary);
        if (russianChannel != null && isAskedInRussian(event, question)) return russianChannel;

        List<TextChannel> channels = JdaService.guildPrimary.getTextChannelsByName(RULES_CHANNEL_NAME, true);
        return channels.isEmpty() ? null : channels.getFirst();
    }

    private static SupportedLanguage languageOf(TextChannel rulesChannel) {
        return rulesChannel.equals(DiscordLanguageConstants.RUSSIAN.rulesQuestions(JdaService.guildPrimary))
                ? DiscordLanguageConstants.RUSSIAN.language()
                : SupportedLanguage.EN;
    }

    private static boolean isAskedInRussian(SlashCommandInteractionEvent event, String question) {
        return SearchText.hasCyrillic(question) || event.getUserLocale() == DiscordLocale.RUSSIAN;
    }
}
