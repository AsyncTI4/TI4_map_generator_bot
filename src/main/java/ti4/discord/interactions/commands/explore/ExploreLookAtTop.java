package ti4.discord.interactions.commands.explore;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.ExploreModel;
import ti4.model.Mapper;
import ti4.service.emoji.ExploreEmojis;

class ExploreLookAtTop extends GameStateSubcommand {

    public ExploreLookAtTop() {
        super(Constants.LOOK_AT_TOP, "Privately look at the top card of an exploration deck.", false, true);
        addOptions(new OptionData(OptionType.STRING, Constants.TRAIT, "Cultural, Industrial, Hazardous, or Frontier.")
                .setAutoComplete(true)
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String trait = event.getOption(Constants.TRAIT).getAsString();
        if (trait.isBlank()) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("explore.command.traitNotFound"), getGame());
            return;
        }

        Game game = getGame();
        List<String> deck = game.getExploreDeck(trait);
        List<String> discardPile = game.getExploreDiscard(trait);

        String traitNameWithEmoji = ExploreEmojis.getTraitEmoji(trait) + trait;
        Player player = getPlayer();
        String playerFactionNameWithEmoji = player.getFactionEmoji();
        if (deck.isEmpty() && discardPile.isEmpty()) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("explore.lookAtTop.empty").with("trait", Arg.raw(traitNameWithEmoji)), game);
        }

        String topCard = deck.getFirst();
        ExploreModel explore = Mapper.getExplore(topCard);
        String header = Texts.getBean()
                .render(
                        Msg.of("explore.lookAtTop.header").with("trait", Arg.raw(traitNameWithEmoji)),
                        Lang.of(player),
                        game);

        MessageHelper.sendMessageToPlayerCardsInfoThread(player, header + "\n" + explore.textRepresentation());
        MessageHelper.sendMessageToCorrectChannel(
                player,
                Msg.of("explore.lookAtTop.sent")
                        .with("trait", Arg.raw(traitNameWithEmoji))
                        .with("player", Arg.raw(playerFactionNameWithEmoji)));
    }

    @Override
    public boolean isSuspicious(SlashCommandInteractionEvent event) {
        return true;
    }
}
