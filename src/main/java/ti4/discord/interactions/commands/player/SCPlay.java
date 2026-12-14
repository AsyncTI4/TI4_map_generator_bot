package ti4.discord.interactions.commands.player;

import java.util.Collections;
import java.util.Set;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.strategycard.PlayStrategyCardService;

class SCPlay extends GameStateSubcommand {

    SCPlay() {
        super(Constants.SC_PLAY, "Play a Strategy Card", true, true);
        addOptions(new OptionData(
                OptionType.INTEGER,
                Constants.STRATEGY_CARD,
                "Which strategy card to play. If you have more than 1 strategy card, this is mandatory"));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER, "Player"));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color").setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        MessageChannel eventChannel = event.getChannel();
        Game game = getGame();
        MessageChannel mainGameChannel = game.getMainGameChannel() == null ? eventChannel : game.getMainGameChannel();
        Player player = getPlayer();
        Set<Integer> playersSCs = player.getSCs();
        if (playersSCs.isEmpty()) {
            MessageHelper.sendMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("common.game.strategyMissing"), Lang.of(game), game));
            return;
        }

        if (playersSCs.size() != 1 && event.getOption(Constants.STRATEGY_CARD) == null) { // Only one SC selected
            MessageHelper.sendMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("common.game.strategySpecify"), Lang.of(game), game));
            return;
        }

        Integer scToPlay =
                event.getOption(Constants.STRATEGY_CARD, Collections.min(player.getSCs()), OptionMapping::getAsInt);
        PlayStrategyCardService.playSC(event, scToPlay, game, mainGameChannel, player);
    }
}
