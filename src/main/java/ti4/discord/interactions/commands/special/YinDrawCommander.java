package ti4.discord.interactions.commands.special;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.BreakthroughHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.message.MessageHelper;

class YinDrawCommander extends GameStateSubcommand {
    YinDrawCommander() {
        super("yin_draw_commander", "Draw a commander using Yin Ascendant", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.PLAYER_FACTION, "Player, faction, or color"));
        addOption(OptionType.BOOLEAN, Constants.FORCE, "Allow the draw without Yin Ascendant");
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();
        OptionMapping target = event.getOption(Constants.PLAYER_FACTION);
        if (target != null) {
            String value = target.getAsString().trim();
            player = getGame().getPlayer(value.replaceAll("^<@!?([0-9]+)>$", "$1"));
            if (player == null) player = getGame().getPlayerFromColorOrFaction(value);
            if (player == null) player = CommandHelper.getPlayerFromReplaceEvent(getGame(), event);
            if (player == null) {
                MessageHelper.replyToMessage(
                        event,
                        getGame().isFowMode()
                                ? "You cannot use this command for that player."
                                : "Could not find that player, faction, or color.");
                return;
            }
        }
        if (getGame().isFowMode()
                && player != getPlayer()
                && !FoWHelper.canSeeStatsOfPlayerInCurrentFog(getGame(), player, getPlayer())) {
            MessageHelper.replyToMessage(event, "You cannot use this command for that player.");
            return;
        }
        boolean force = event.getOption(Constants.FORCE, false, OptionMapping::getAsBoolean);
        if (!force && !player.hasBreakthrough("yinbt")) {
            MessageHelper.replyToMessage(
                    event, "The selected player does not have _Yin Ascendant_. Use `force` to override this.");
            return;
        }
        BreakthroughHelper.resolveYinBreakthroughAbility(getGame(), player);
    }
}
