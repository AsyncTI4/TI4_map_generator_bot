package ti4.discord.interactions.commands.rules;

import java.util.Collections;
import java.util.List;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import ti4.discord.JdaService;
import ti4.discord.interactions.commands.Subcommand;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;

class AskRulesQuestion extends Subcommand {

    private static final String QUESTION_OPTION = "question";
    private static final String RULES_CHANNEL_NAME = "ti4-rules";

    AskRulesQuestion() {
        super("ask", "Ask a rules question in the hub's ti4-rules channel");
        addOptions(new OptionData(OptionType.STRING, QUESTION_OPTION, "The rules question to ask").setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String question = event.getOption(QUESTION_OPTION).getAsString();

        List<TextChannel> channels = JdaService.guildPrimary.getTextChannelsByName(RULES_CHANNEL_NAME, true);
        if (channels.isEmpty()) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.askRulesQuestion.couldNotFindChannel")
                                            .with("rULES", String.valueOf(RULES_CHANNEL_NAME)),
                                    Lang.of(event, null),
                                    null));
            return;
        }

        TextChannel rulesChannel = channels.getFirst();
        String message = "A player asked, \"" + question + "\"";
        var messageData = new MessageCreateBuilder()
                .addContent(message)
                .setAllowedMentions(Collections.emptyList())
                .build();
        rulesChannel
                .sendMessage(messageData)
                .queue(
                        sentMessage -> MessageHelper.sendMessageToEventChannel(
                                event,
                                Texts.getBean()
                                        .render(
                                                Msg.of("common.askRulesQuestion.questionHasBeenSentChannel")
                                                        .with(
                                                                "rulesChannel",
                                                                String.valueOf(rulesChannel.getJumpUrl())),
                                                Lang.of(event, null),
                                                null)),
                        throwable -> {
                            BotLogger.catchRestError(throwable);
                            MessageHelper.sendMessageToEventChannel(
                                    event,
                                    Texts.getBean()
                                            .render(
                                                    Msg.of("common.askRulesQuestion.failedSendQuestionChannel")
                                                            .with("rULES", String.valueOf(RULES_CHANNEL_NAME))
                                                            .with("error", String.valueOf(throwable.getMessage())),
                                                    Lang.of(event, null),
                                                    null));
                        });
    }
}
