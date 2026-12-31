package ti4.discord.interactions.commands.homebrew.lost_legacies;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor.VeylorAbilitiesHandler;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.message.MessageHelper;

class ResetTightScheduling extends GameStateSubcommand {
    ResetTightScheduling() {
        super("reset_tight_scheduling", "Return held agendas and draw three new ones", true, true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();
        if (!player.hasAbility("tight_scheduling")) {
            MessageHelper.replyToMessage(event, "You do not have **Tight Scheduling**.");
            return;
        }
        int drawn = VeylorAbilitiesHandler.resetTightScheduling(getGame(), player);
        MessageHelper.replyToMessage(
                event,
                "Returned the available held agendas and drew " + drawn + " agendas. Check your `#cards-info` thread.");
    }
}
