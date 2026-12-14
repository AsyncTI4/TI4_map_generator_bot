package ti4.discord.interactions.commands.custom;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

class SoAddToGame extends GameStateSubcommand {

    SoAddToGame() {
        super(Constants.ADD_SO_TO_GAME, "Add a secret objective to the game", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.SO_ID, "Secret objective ID")
                .setRequired(true)
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        String soID = event.getOption(Constants.SO_ID).getAsString();
        if (!Mapper.getSecretObjectives().containsKey(soID)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), Texts.getBean().render(Msg.of("common.game.secretId"), Lang.of(game), game));
            return;
        }

        game.addSOToGame(soID);
        if (game.getSecretObjectives().contains(soID)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), Texts.getBean().render(Msg.of("common.game.secretAdded"), Lang.of(game), game));
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(Msg.of("status.soAddToGame.secretObjectiveWasNotAdded"), Lang.of(game), game));
        }
    }

    @Override
    public boolean isSuspicious(SlashCommandInteractionEvent event) {
        return true;
    }
}
