package ti4.discord.interactions.commands.homebrew.lost_legacies;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantAbilityHandler;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class RevLeaderFix extends GameStateSubcommand {
    RevLeaderFix() {
        super("rev_leader_fix", "Reset your Revenant pantheon leader set", true, true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        if (!RevenantAbilityHandler.resetCallOfTheHauntedLeaders(getGame(), getPlayer())) {
            MessageHelper.sendMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("common.game.haunted"), Lang.of(getGame()), getGame()));
        }
    }
}
