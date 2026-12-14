package ti4.discord.interactions.commands.player;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.JdaService;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;

class RemoveAllianceMember extends GameStateSubcommand {

    RemoveAllianceMember() {
        super(Constants.REMOVE_ALLIANCE_MEMBER, "Remove an alliance member", true, true);
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.TARGET_FACTION_OR_COLOR,
                        "Faction or Color with which you wish to remove from your alliance")
                .setAutoComplete(true)
                .setRequired(true));
        addOptions(new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color (defaults you))")
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Player player = getPlayer();
        Player targetPlayer = CommandHelper.getOtherPlayerFromEvent(game, event);
        if (targetPlayer == null) {
            MessageHelper.replyToMessage(event, "Unable to determine who the target player is.");
            return;
        }
        if (targetPlayer.getAllianceMembers().contains(player.getFaction())) {
            targetPlayer.removeAllianceMember(player.getFaction());
        }
        if (player.getAllianceMembers().contains(targetPlayer.getFaction())) {
            player.removeAllianceMember(targetPlayer.getFaction());
        }

        player.getCardsInfoThread()
                .removeThreadMember(JdaService.jda.getUserById(targetPlayer.getUserID()))
                .queue(Consumers.nop(), BotLogger::catchRestError);
        targetPlayer
                .getCardsInfoThread()
                .removeThreadMember(JdaService.jda.getUserById(player.getUserID()))
                .queue(Consumers.nop(), BotLogger::catchRestError);

        MessageHelper.sendMessageToEventChannel(
                event,
                Texts.getBean()
                        .render(
                                Msg.of("common.action.removeAllianceMember.removed")
                                        .with("player", targetPlayer.getFaction())
                                        .with("target", player.getFaction()),
                                Lang.of(game),
                                game));
    }
}
