package ti4.discord.interactions.commands.cardspn;

import java.util.Map;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.PromissoryNoteHelper;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

class PlayPN extends GameStateSubcommand {

    public PlayPN() {
        super(Constants.PLAY_PN, "Play Promissory Note", true, true);
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.PROMISSORY_NOTE_ID,
                        "Promissory note ID, which is found between (), or name/part of name")
                .setRequired(true));
        addOptions(new OptionData(
                        OptionType.STRING, Constants.FACTION_COLOR, "Faction or color who plays the promissory note")
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();

        String value =
                event.getOption(Constants.PROMISSORY_NOTE_ID).getAsString().toLowerCase();
        String pnID = null;
        int pnIndex;
        try {
            pnIndex = Integer.parseInt(value);
            for (Map.Entry<String, Integer> pn : player.getPromissoryNotes().entrySet()) {
                if (pn.getValue().equals(pnIndex)) {
                    pnID = pn.getKey();
                }
            }
        } catch (Exception e) {
            boolean foundSimilarName = false;
            String cardName = "";
            for (Map.Entry<String, Integer> pn : player.getPromissoryNotes().entrySet()) {
                String pnName = Mapper.getPromissoryNote(pn.getKey()).getName();
                if (pnName != null) {
                    pnName = pnName.toLowerCase();
                    if (pnName.contains(value) || pn.getKey().contains(value)) {
                        if (foundSimilarName && !cardName.equals(pnName)) {
                            MessageHelper.sendMessageToEventChannel(
                                    event, Msg.of("transaction.command.multipleMatches"), getGame());
                            return;
                        }
                        pnID = pn.getKey();
                        foundSimilarName = true;
                        cardName = pnName;
                    }
                }
            }
        }

        if (pnID == null) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("transaction.command.noSuchId"), getGame());
            return;
        }

        PromissoryNoteHelper.resolvePNPlay(pnID, player, getGame(), event);
    }
}
