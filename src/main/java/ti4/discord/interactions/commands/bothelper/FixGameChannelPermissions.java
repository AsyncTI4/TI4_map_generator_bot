package ti4.discord.interactions.commands.bothelper;

import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.JdaService;
import ti4.discord.RecruitmentHub;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

class FixGameChannelPermissions extends GameStateSubcommand {

    public FixGameChannelPermissions() {
        super(Constants.FIX_CHANNEL_PERMISSIONS, "Ensure players in this game have access", false, false);
    }

    public void execute(SlashCommandInteractionEvent event) {
        Guild guild = event.getGuild();
        var game = getGame();
        if (!RecruitmentHub.RUSSIAN.canRepair(event.getMember(), game.getGuild(), Lang.of(game))
                && !CommandHelper.hasRole(event, JdaService.bothelperRoles)) return;
        if (guild != null) {
            Helper.fixGameChannelPermissions(guild, game);
        }
        MessageHelper.sendMessageToEventChannel(
                event, Msg.of("common.support.fixed").build(game));
    }
}
