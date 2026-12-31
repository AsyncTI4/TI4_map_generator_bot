package ti4.discord.interactions.commands.cardspn;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.PromissoryNoteHelper;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.game.SeatNoticeService;
import ti4.service.game.SeatNoticeService.HandCards;

class ShowAllPN extends GameStateSubcommand {

    public ShowAllPN() {
        super(Constants.SHOW_ALL, "Show all your Promissory Notes to a player", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.TARGET_FACTION_OR_COLOR, "Faction or Color")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Source faction or color (default is you)")
                        .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Player targetPlayer = CommandHelper.getOtherPlayerFromEvent(game, event);
        if (targetPlayer == null) {
            MessageHelper.replyToMessage(
                    event, Msg.of("common.unableDetermineWhoTargetPlayer").build(getGame()));
            return;
        }

        if (PromissoryNoteHelper.showAll(getPlayer(), targetPlayer, game)) {
            SeatNoticeService.notifyHandShownByOther(event, getPlayer(), targetPlayer, HandCards.PROMISSORY_NOTES);
        }
    }
}
