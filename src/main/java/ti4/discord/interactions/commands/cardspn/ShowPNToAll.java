package ti4.discord.interactions.commands.cardspn;

import java.util.Map;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.PromissoryNoteHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

class ShowPNToAll extends GameStateSubcommand {

    public ShowPNToAll() {
        super(Constants.SHOW_TO_ALL, "Show Promissory Note to table", true, true);
        addOptions(new OptionData(
                        OptionType.INTEGER,
                        Constants.PROMISSORY_NOTE_ID,
                        "Promissory note ID, which is found between ()")
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();
        int pnIndex = event.getOption(Constants.PROMISSORY_NOTE_ID).getAsInt();
        String pnID = null;
        for (Map.Entry<String, Integer> pn : player.getPromissoryNotes().entrySet()) {
            if (pn.getValue().equals(pnIndex)) {
                pnID = pn.getKey();
                break;
            }
        }

        if (pnID == null) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("transaction.command.noSuchId"), getGame());
            return;
        }

        SupportedLanguage language = Lang.of(getGame());
        MessageEmbed pnEmbed = Mapper.getPromissoryNote(pnID).getRepresentationEmbed(false, false, false, language);
        player.setPromissoryNote(pnID);

        String message = Texts.getBean()
                .render(
                        Msg.of("transaction.command.shownAll")
                                .with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING)),
                        language,
                        getGame());
        PromissoryNoteHelper.sendPromissoryNoteInfo(getGame(), player, false);
        MessageHelper.sendMessageToChannelWithEmbed(event.getChannel(), message, pnEmbed);
    }
}
