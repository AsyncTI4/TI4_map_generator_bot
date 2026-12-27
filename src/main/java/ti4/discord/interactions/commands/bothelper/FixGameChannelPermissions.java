package ti4.discord.interactions.commands.bothelper;

import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.DiscordLanguageConstants;
import ti4.discord.JdaService;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.game.LanguageHelperAccessService;

class FixGameChannelPermissions extends GameStateSubcommand {

    public FixGameChannelPermissions() {
        super(Constants.FIX_CHANNEL_PERMISSIONS, "Ensure players in this game have access", false, false);
        addOptions(new OptionData(OptionType.STRING, Constants.GAME_NAME, "Game name").setAutoComplete(true));
    }

    public void execute(SlashCommandInteractionEvent event) {
        var game = getGame();
        Guild guild = game.getGuild() == null ? event.getGuild() : game.getGuild();
        if (!DiscordLanguageConstants.RUSSIAN.canRepair(event.getMember(), game.getGuild(), Lang.of(game))
                && !CommandHelper.hasRole(event, JdaService.bothelperRoles)) return;
        if (guild != null) {
            Helper.fixGameChannelPermissions(guild, game);
            LanguageHelperAccessService.grantAfterOtherChannelEdits(game);
        }
        MessageHelper.sendMessageToEventChannel(
                event, Msg.of("common.support.fixed").build(game));
    }
}
