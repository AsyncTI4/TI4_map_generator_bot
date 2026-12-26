package ti4.discord.interactions.commands.cardsac;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.Constants;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.game.SeatNoticeService;
import ti4.service.game.SeatNoticeService.HandCards;

class ShowAllAC extends GameStateSubcommand {

    ShowAllAC() {
        super(Constants.SHOW_ALL, "Show all Action Cards to one player", true, true);
        addOptions(new OptionData(
                        OptionType.STRING, Constants.TARGET_FACTION_OR_COLOR, "Faction or Color being shown cards")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color showing cards")
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Player factionToShowTo = CommandHelper.getOtherPlayerFromEvent(game, event);
        if (factionToShowTo == null) {
            MessageHelper.replyToMessage(
                    event, Msg.of("common.unableDetermineWhoTargetPlayer").build(getGame()));
            return;
        }
        Player player = getPlayer();
        if (ActionCardHelper.showAll(player, factionToShowTo, game)) {
            SeatNoticeService.notifyHandShownByOther(event, player, factionToShowTo, HandCards.ACTION_CARDS);
        }
    }
}
