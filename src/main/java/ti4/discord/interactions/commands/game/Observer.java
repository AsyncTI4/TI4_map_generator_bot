package ti4.discord.interactions.commands.game;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.commands.Subcommand;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.game.CreateGameService;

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
                    Texts.getBean()
                            .render(
                                    Msg.of("common.action.observer.missing").with("gameName", gameName),
                                    Lang.of(event, null),
                                    null));
            return;
        }

        if (!"add".equals(addOrRemove) && !"remove".equals(addOrRemove)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.action.observer.operation"), Lang.of(event, null), null));
            return;
        }

        ManagedGame game = GameManager.getManagedGame(gameName);
        Guild guild = game.getGuild();
        if (guild == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.action.observer.server").with("gameName", gameName),
                                    Lang.of(event, null),
                                    null));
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
                    Texts.getBean()
                            .render(
                                    Msg.of("common.action.observer.join").with("name", guild.getName()),
                                    Lang.of(event, null),
                                    null));
            return;
        }

        List<GuildChannel> channels = new ArrayList<>(guild.getChannels());

        // ADD TO GAME's SET CHANNELS
        GuildChannel tableTalkChannel = game.getTableTalkChannel();
        GuildChannel mainGameChannel = game.getMainGameChannel();
        if ("add".equals(addOrRemove)) {
            addObserver(event, member.getUser().getId(), tableTalkChannel, false);
            addObserver(event, member.getUser().getId(), mainGameChannel, false);
        } else {
            removeObserver(event, member.getUser().getId(), tableTalkChannel, false);
            removeObserver(event, member.getUser().getId(), mainGameChannel, false);
        }

        channels.remove(tableTalkChannel);
        channels.remove(mainGameChannel);

        // ADD TO ALL OTHER CHANNELS
        for (GuildChannel channel : channels) {
            if (channel.getName().contains(gameName)) {
                if ("add".equals(addOrRemove)) {
                    addObserver(event, member.getUser().getId(), channel, game.isFowMode());
                } else {
                    removeObserver(event, member.getUser().getId(), channel, game.isFowMode());
                }
            }
        }
    }

    private static void addObserver(
            SlashCommandInteractionEvent event, String userID, GuildChannel channel, boolean skipMessage) {
        if (channel == null) return;
        Guild guild = channel.getGuild();
        Member user = guild.getMemberById(userID);
        channel.getPermissionContainer()
                .upsertPermissionOverride(user)
                .grant(Permission.VIEW_CHANNEL, Permission.MESSAGE_SEND)
                .queue(Consumers.nop(), BotLogger::catchRestError);
        if (!skipMessage) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.action.observer.grant")
                                            .with("player", user.getAsMention())
                                            .with("name", channel.getName())
                                            .with("detail", channel.getJumpUrl()),
                                    Lang.of(event, null),
                                    null));
        }
    }

    private static void removeObserver(
            SlashCommandInteractionEvent event, String userID, GuildChannel channel, boolean skipMessage) {
        if (channel == null) return;
        // clear permissions instead of revoking permissions.
        // This resets the member's perms to the default value,
        //   -> -> ->  SO IF THE USER IS IN THE GAME, THEY DON'T GET REMOVED
        Guild guild = channel.getGuild();
        Member user = guild.getMemberById(userID);
        channel.getPermissionContainer()
                .upsertPermissionOverride(user)
                .clear(Permission.VIEW_CHANNEL, Permission.MESSAGE_SEND)
                .queue(Consumers.nop(), BotLogger::catchRestError);
        if (!skipMessage) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.action.observer.revoke")
                                            .with("player", user.getAsMention())
                                            .with("name", channel.getName())
                                            .with("detail", channel.getJumpUrl()),
                                    Lang.of(event, null),
                                    null));
        }
    }
}
