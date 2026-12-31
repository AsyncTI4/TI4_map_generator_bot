package ti4.discord.interactions.commands.special;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.zephyrion.ZephyrionBountyHandler;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

class Bounties extends GameStateSubcommand {

    Bounties() {
        super(Constants.BOUNTIES, "Show current bounties and manage bounty tokens", true, true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Player player = getPlayer();
        if (game.getRealPlayers().stream().noneMatch(p -> p.hasAbility("marked_prey"))) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("command.bounties.noPlayerGameHasMarked").build(game));
            return;
        }
        if (!player.hasAbility("marked_prey")) {
            String currentBounties = String.join(", ", ZephyrionBountyHandler.getBountyLabels(game));
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("command.bounties.currentBountiesOther")
                            .with("bounties", String.valueOf(currentBounties))
                            .with("empty", Arg.yesNo(currentBounties.isEmpty()))
                            .build(game));
            return;
        }
        ZephyrionBountyHandler.offerBountyButtons(game, player);
    }
}
