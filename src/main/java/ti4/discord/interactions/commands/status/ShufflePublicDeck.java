package ti4.discord.interactions.commands.status;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

public class ShufflePublicDeck extends GameStateSubcommand {

    private static final String STAGE_OPTION_NAME = "stage";

    ShufflePublicDeck() {
        super("shuffle_public_objective_deck", "Shuffle Public Objective deck", true, false);
        addOptions(new OptionData(OptionType.INTEGER, STAGE_OPTION_NAME, "1 or 2")
                .setRequiredRange(1, 2)
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        int stage = event.getOption(STAGE_OPTION_NAME).getAsInt();
        if (stage != 1 && stage != 2) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("status.command.stageMustBe1or2"), getGame());
            return;
        }

        getGame().shuffleObjectiveDeck(stage);

        MessageHelper.sendMessageToEventChannel(
                event, Msg.of("status.command.deckShuffled").with("stage", Arg.raw(String.valueOf(stage))), getGame());
    }
}
