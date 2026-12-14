package ti4.discord.interactions.commands.game;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.TIGLHelper;
import ti4.helpers.TIGLHelper.TIGLRank;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

@UtilityClass
public class ReplaceRankButtonHandler {

    private static final String CONFIRM_PREFIX = "tiglReplaceLowerRank_";

    public static void askToLowerGameRank(
            MessageChannel channel, Game game, Player replacedPlayer, User replacementUser, TIGLRank incomingRank) {
        TIGLRank gameRank = game.getMinimumTIGLRankAtGameStart();

        String message = Texts.getBean()
                .render(
                        Msg.of("common.action.replaceRankButtonHandler.rank")
                                .with("actor", ti4.service.emoji.MiscEmojis.TIGL)
                                .with("name", replacementUser.getName())
                                .with("detail", incomingRank.getShortName())
                                .with("rank", gameRank.getShortName())
                                .with("result", incomingRank.getShortName()),
                        Lang.of(game),
                        game);

        String buttonId = CONFIRM_PREFIX + replacedPlayer.getUserID() + "_" + replacementUser.getId();
        MessageHelper.sendMessageToChannelWithButtons(
                channel,
                message,
                List.of(
                        Buttons.red(buttonId, "Yes - lower the game to " + incomingRank.getShortName()),
                        Buttons.CANCEL));
    }

    public static void warnRankUnverified(MessageChannel channel, Game game, User replacementUser) {
        TIGLRank gameRank = game.getMinimumTIGLRankAtGameStart();
        String required = gameRank == null ? "an unknown rank" : "**" + gameRank.getShortName() + "**";

        MessageHelper.sendMessageToChannel(
                channel,
                Texts.getBean()
                        .render(
                                Msg.of("common.action.replaceRankButtonHandler.unavailable")
                                        .with("name", replacementUser.getName())
                                        .with("required", required)
                                        .with("detail", Helper.getDateRepresentation(game.getCreationDateTime())),
                                Lang.of(game),
                                game));
    }

    @ButtonHandler(CONFIRM_PREFIX)
    public static void confirmLowerGameRank(ButtonInteractionEvent event, Game game, String buttonID) {
        if (game == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("setup.replaceRank.buttonOnlyWorksGameS"), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        String remainder = StringUtils.substringAfter(buttonID, CONFIRM_PREFIX);
        String replacedUserId = StringUtils.substringBeforeLast(remainder, "_");
        String replacementUserId = StringUtils.substringAfterLast(remainder, "_");

        Player replacedPlayer = game.getPlayer(replacedUserId);
        User replacementUser = JdaService.jda.getUserById(replacementUserId);
        if (replacedPlayer == null
                || !replacedPlayer.isRealPlayer()
                || replacementUser == null
                || isAlreadySeated(game, replacementUserId)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(Msg.of("setup.replaceRank.couldNotResolveReplacementAny"), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        Guild guild = game.getGuild() == null ? event.getGuild() : game.getGuild();
        Member newMember = guild == null ? null : guild.getMemberById(replacementUserId);
        if (newMember == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("setup.replaceRank.addedPlayerMustBeGame"), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        ButtonHelper.deleteMessage(event);
        Replace.performReplacement(game, replacedPlayer, replacementUser, guild, newMember, event.getMessageChannel());
        TIGLHelper.initializeRanksAsync(game, event.getMessageChannel());
    }

    private static boolean isAlreadySeated(Game game, String userId) {
        Player seated = game.getPlayer(userId);
        return seated != null && !Replace.isSpectator(seated);
    }
}
