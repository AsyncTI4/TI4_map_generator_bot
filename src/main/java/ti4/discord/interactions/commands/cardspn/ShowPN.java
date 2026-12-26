package ti4.discord.interactions.commands.cardspn;

import java.util.List;
import java.util.Map;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.PromissoryNoteHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.game.SeatNoticeService;
import ti4.service.game.SeatNoticeService.HandCards;

class ShowPN extends GameStateSubcommand {

    public ShowPN() {
        super(Constants.SHOW_PN, "Show one of your Promissory Notes to a player", true, true);
        addOptions(new OptionData(
                        OptionType.INTEGER,
                        Constants.PROMISSORY_NOTE_ID,
                        "Promissory Note ID which is found between ()")
                .setRequired(true));
        addOptions(new OptionData(OptionType.STRING, Constants.TARGET_FACTION_OR_COLOR, "Faction or Color")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Source faction or color (default is you)")
                        .setAutoComplete(true));
        addOptions(new OptionData(
                OptionType.STRING, Constants.LONG_PN_DISPLAY, "Long promissory display, \"y\" or \"yes\" to enable"));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();
        int index = event.getOption(Constants.PROMISSORY_NOTE_ID).getAsInt();
        String pnID = null;
        for (Map.Entry<String, Integer> so : player.getPromissoryNotes().entrySet()) {
            if (so.getValue().equals(index)) {
                pnID = so.getKey();
            }
        }

        if (pnID == null) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("transaction.command.noSuchId"), getGame());
            return;
        }

        OptionMapping longPNOption = event.getOption(Constants.LONG_PN_DISPLAY);
        boolean longPNDisplay = false;
        if (longPNOption != null) {
            longPNDisplay = "y".equalsIgnoreCase(longPNOption.getAsString())
                    || "yes".equalsIgnoreCase(longPNOption.getAsString());
        }

        Game game = getGame();
        Player targetPlayer = CommandHelper.getOtherPlayerFromEvent(game, event);
        if (targetPlayer == null) {
            MessageHelper.replyToMessage(
                    event, Msg.of("common.unableDetermineWhoTargetPlayer").build(getGame()));
            return;
        }

        SupportedLanguage language = Lang.of(targetPlayer);
        MessageEmbed pnEmbed =
                Mapper.getPromissoryNote(pnID).getRepresentationEmbed(!longPNDisplay, false, false, language);
        player.setPromissoryNote(pnID);

        if (game.isFowMode()) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("transaction.command.shown"), game);
        } else {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("transaction.command.shownTo")
                            .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                            .with("target", Arg.player(targetPlayer, PlayerForm.REPRESENTATION)),
                    game);
        }
        String message = Msg.of("transaction.command.shownYou")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                .build(language);
        PromissoryNoteHelper.sendPromissoryNoteInfo(game, player, longPNDisplay);
        MessageHelper.sendMessageEmbedsToCardsInfoThread(targetPlayer, message, List.of(pnEmbed));
        SeatNoticeService.notifyCardShownByOther(
                event,
                player,
                targetPlayer,
                HandCards.PROMISSORY_NOTES,
                Mapper.getPromissoryNote(pnID).getName());
    }
}
