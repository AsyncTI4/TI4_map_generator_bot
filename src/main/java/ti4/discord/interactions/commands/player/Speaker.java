package ti4.discord.interactions.commands.player;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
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
import ti4.service.emoji.MiscEmojis;

class Speaker extends GameStateSubcommand {

    public Speaker() {
        super(Constants.SPEAKER, "Speaker selection", true, true);
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color for which you set stats")
                        .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Player player = getPlayer();
        game.setSpeakerUserID(player.getUserID());
        String msg = Texts.getBean()
                .render(
                        Msg.of("common.action.speaker.speaker")
                                .with("actor", MiscEmojis.SpeakerToken)
                                .with("target", player.getRepresentationNoPing()),
                        Lang.of(game),
                        game);
        MessageHelper.sendMessageToEventChannel(event, msg);
    }
}
