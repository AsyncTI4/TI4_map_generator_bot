package ti4.discord.interactions.commands.cardsso;

import java.util.Collections;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.RandomHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class ShuffleSecretDeck extends GameStateSubcommand {

    public ShuffleSecretDeck() {
        super("shuffle_deck", "Shuffles the secret objective deck", true, true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Collections.shuffle(getGame().getSecretObjectives(), RandomHelper.current());
        MessageHelper.sendMessageToEventChannel(
                event, Texts.getBean().render(Msg.of("common.game.secretShuffle"), Lang.of(getGame()), getGame()));
    }
}
