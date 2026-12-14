package ti4.discord.interactions.commands.game;

import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class Tags extends GameStateSubcommand {

    public Tags() {
        super("tags", "Add or remove a 'tag' to a game for sorting/reference", true, false);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Button button = Buttons.green("editTags~MDL", Msg.of("setup.tags.editTags.button"), Lang.of(getGame()));
        MessageHelper.sendMessageToChannelWithButton(
                event.getChannel(),
                Texts.getBean().render(Msg.of("setup.tags.pressBelowButtonEditGame"), Lang.of(getGame()), getGame()),
                button);
    }
}
