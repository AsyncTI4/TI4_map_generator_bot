package ti4.discord.interactions.commands.game;

import java.util.List;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.Subcommand;
import ti4.executors.ExecutionLockManager;
import ti4.executors.ExecutionLockType;
import ti4.game.Game;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.game.CreateGameService;
import ti4.service.game.ObserverAccessService;
import ti4.service.game.ObserverRequestService;

class Observer extends Subcommand {

    public Observer() {
        super(Constants.OBSERVER, "Add or remove observers to game channels");
        addOptions(new OptionData(OptionType.STRING, Constants.GAME_NAME, "The game name I.E. pbd###-xxxxxx")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER, "Player @playername").setRequired(true));
        addOptions(new OptionData(OptionType.STRING, Constants.ADD_REMOVE, "add or remove player as observer")
                .setRequired(true)
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        User user = event.getOption(Constants.PLAYER).getAsUser();
        String gameName = event.getOption("game_name", null, OptionMapping::getAsString);
        String addOrRemove =
                event.getOption("add_remove", "", OptionMapping::getAsString).toLowerCase();

        if (!GameManager.isValid(gameName)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("game.observer.missing").with("gameName", gameName).build(Lang.of(event, null)));
            return;
        }

        if (!"add".equals(addOrRemove) && !"remove".equals(addOrRemove)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), Msg.of("game.observer.operation").build(Lang.of(event, null)));
            return;
        }

        ManagedGame managedGame = GameManager.getManagedGame(gameName);
        Guild guild = managedGame.getGuild();
        if (guild == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("game.observer.server").with("gameName", gameName).build(Lang.of(event, null)));
            return;
        }

        Member member = guild.getMemberById(user.getId());

        if (member == null && event.getGuild() != null) {
            member = event.getGuild().getMemberById(user.getId());
        }

        // INVITE TO GAME SERVER IF MISSING
        if (member == null
                || !CreateGameService.inviteUsersToServer(guild, List.of(member), event.getChannel())
                        .isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("game.observer.join").with("name", guild.getName()).build(Lang.of(event, null)));
            return;
        }

        Member observer = member;
        boolean add = "add".equals(addOrRemove);
        ExecutionLockManager.wrapWithLockAndRelease(gameName, ExecutionLockType.WRITE, () -> {
                    Game game = managedGame.getGame();
                    if (add) {
                        addObserver(event, game, observer);
                    } else {
                        removeObserver(event, game, observer);
                    }
                    GameManager.save(game, event.getCommandString());
                })
                .run();
    }

    private static void addObserver(SlashCommandInteractionEvent event, Game game, Member observer) {
        ObserverRequestService.Outcome outcome = ObserverRequestService.request(event, game, observer);
        if (outcome == ObserverRequestService.Outcome.GRANTED) {
            reportChannels(event, game, observer, "game.observer.grant");
        }
    }

    private static void removeObserver(SlashCommandInteractionEvent event, Game game, Member observer) {
        ObserverRequestService.forgetApproval(game, observer.getId());
        ObserverAccessService.resetToDefault(game, observer);
        reportChannels(event, game, observer, "game.observer.revoke");
    }

    private static void reportChannels(
            SlashCommandInteractionEvent event, Game game, Member observer, String messageKey) {
        for (GuildChannel channel : ObserverAccessService.channelsToReport(game)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of(messageKey)
                            .with("player", observer.getAsMention())
                            .with("name", channel.getName())
                            .with("detail", channel.getJumpUrl())
                            .build(Lang.of(event, null)));
        }
    }
}
