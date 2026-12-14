package ti4.discord.interactions.commands.map;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class ShowMapSetup extends GameStateSubcommand {

    ShowMapSetup() {
        super("show_setup_positions", "Show the system positions to aid in manually building the map.", true, false);
        addOption(OptionType.BOOLEAN, "show", "True = ON | False = OFF", true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        var game = getGame();
        game.setShowMapSetup(event.getOption("show", Boolean.FALSE, OptionMapping::getAsBoolean));
        MessageHelper.sendMessageToEventChannel(
                event,
                Texts.getBean()
                        .render(
                                Msg.of("common.showMapSetup.setupOptionSet")
                                        .with("game", String.valueOf(game.isShowMapSetup())),
                                Lang.of(getGame()),
                                getGame()));
    }
}
