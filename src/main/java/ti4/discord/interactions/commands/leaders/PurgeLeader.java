package ti4.discord.interactions.commands.leaders;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantTechHandler;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.emoji.LeaderEmojis;
import ti4.service.leader.PlayHeroService;

class PurgeLeader extends GameStateSubcommand {

    public PurgeLeader() {
        super(Constants.PURGE_LEADER, "Purge leader", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.LEADER, "Leader for which to do action")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color for which you set stats")
                        .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String leaderID = event.getOption(Constants.LEADER, null, OptionMapping::getAsString);
        Player player = getPlayer();
        Leader playerLeader = player.unsafeGetLeader(leaderID);
        PlayHeroService.rememberFrankenFirmamentHero(player, playerLeader);
        boolean purged = player.removeLeader(playerLeader);
        if (purged) {
            if (Constants.COMMANDER.equals(playerLeader.getType()) || Constants.HERO.equals(playerLeader.getType())) {
                RevenantTechHandler.doLazarusPodsLeaderCheck(getGame(), player);
            }
            MessageHelper.sendMessageToEventChannel(
                    event, LeaderEmojis.getLeaderEmoji(playerLeader).toString());
            String message =
                    player.getRepresentation() + " purged " + Helper.getLeaderShortRepresentation(playerLeader);
            MessageHelper.sendMessageToEventChannel(event, message);
        } else {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(Msg.of("common.game.leaderMissing"), Lang.of(player.getGame()), player.getGame()));
        }
    }
}
