package ti4.discord.interactions.commands.explore;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.PatternHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.ExploreModel;
import ti4.model.Mapper;

class ExploreShuffleIntoDeckFromHand extends GameStateSubcommand {

    ExploreShuffleIntoDeckFromHand() {
        super(Constants.SHUFFLE_INTO_DECK_FROM_HAND, "Discard an Exploration Card from the hand to deck.", true, true);
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.EXPLORE_CARD_ID,
                        "Exploration card ids. May include multiple comma-separated ids.")
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Player activePlayer = getPlayer();
        String ids = PatternHelper.SPACE_PATTERN
                .matcher(event.getOption(Constants.EXPLORE_CARD_ID).getAsString())
                .replaceAll("");
        String[] idList = ids.split(",");
        StringBuilder sb = new StringBuilder();
        for (String id : idList) {
            ExploreModel explore = Mapper.getExplore(id);
            if (explore != null) {
                activePlayer.removeFragment(id);
                sb.append(Msg.of("explore.command.discardedFragment")
                                .with("card", explore.textRepresentation(Lang.of(game)))
                                .build(game))
                        .append(System.lineSeparator());
                game.addExplore(id);
            } else {
                sb.append(Msg.of("explore.command.missingId").with("id", id).build(game))
                        .append(System.lineSeparator());
            }
        }
        MessageHelper.sendMessageToEventChannel(event, sb.toString());
    }
}
