package ti4.discord.interactions.commands.help;

import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.commands.ParentCommand;
import ti4.discord.interactions.commands.Subcommand;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

public class HelpCommand implements ParentCommand {

    private final Map<String, Subcommand> subcommands = Stream.of(
                    new HelpAction(),
                    new HowToMoveUnits(),
                    new SampleColors(),
                    new SampleDecals(),
                    new WhatsTIGL(),
                    new Absol(),
                    new Monuments(),
                    new DiscordantStars(),
                    new NewPlayerInfo(),
                    new HowToPlayTI4(),
                    new FoWHelp(),
                    new FoWPlusHelp())
            .collect(Collectors.toMap(Subcommand::getName, subcommand -> subcommand));

    @Override
    public String getName() {
        return Constants.HELP;
    }

    @Override
    public String getDescription() {
        return "Help";
    }

    @Override
    public Map<String, Subcommand> getSubcommands() {
        return subcommands;
    }

    static void showHelpText(GenericInteractionCreateEvent event, String helpFileName) {
        String message = HelpFiles.read(helpFileName, HelpFiles.languageFor(event, helpFileName));
        if (message == null) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.helpCommand.helpFileBlank")
                                            .with("helpFileName", String.valueOf(helpFileName)),
                                    Lang.of(event, null),
                                    null));
            return;
        }
        MessageHelper.sendMessageToEventChannel(event, message);
    }
}
