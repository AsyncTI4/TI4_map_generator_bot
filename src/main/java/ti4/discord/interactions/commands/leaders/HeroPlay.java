package ti4.discord.interactions.commands.leaders;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.leader.PlayHeroService;

class HeroPlay extends GameStateSubcommand {

    public HeroPlay() {
        super(Constants.ACTIVE_LEADER, "Play Hero", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.LEADER, "Leader for which to do action")
                .setAutoComplete(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color for which you set stats")
                        .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Player player = getPlayer();
        String leader = event.getOption(Constants.LEADER, "hero", OptionMapping::getAsString);

        Leader playerLeader = player.unsafeGetLeader(leader);

        if (playerLeader == null) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.heroPlay.leaderCouldNotBeFound")
                                            .with("leader", String.valueOf(leader)),
                                    Lang.of(game),
                                    game));
            return;
        }

        if (playerLeader.isLocked()) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.heroPlay.leaderLockedUseCommandUnlock")
                                            .with("leader", String.valueOf(leader)),
                                    Lang.of(game),
                                    game));
            MessageHelper.sendMessageToEventChannel(event, Helper.getLeaderLockedRepresentation(playerLeader));
            return;
        }

        if (!Constants.HERO.equals(playerLeader.getType())) {
            MessageHelper.sendMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("common.game.notHero"), Lang.of(game), game));
            return;
        }

        PlayHeroService.playHero(event, game, player, playerLeader);
    }
}
