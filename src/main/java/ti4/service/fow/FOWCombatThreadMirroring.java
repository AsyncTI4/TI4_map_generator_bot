package ti4.service.fow;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.helpers.ButtonHelper;
import ti4.helpers.CombatMessageHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.testbed.TestBedService;

@UtilityClass
public class FOWCombatThreadMirroring {

    /*
      Checks that event occured in a valid thread and is a message from a player
      participating in the combat
    */
    public static void mirrorEvent(MessageReceivedEvent event) {
        if (!isFowCombatThread(event.getChannel()) || event.getAuthor().isBot()) {
            return;
        }

        String threadName = event.getChannel().getName();
        String gameName = threadName.substring(0, threadName.indexOf('-'));
        ManagedGame managedGame = GameManager.getManagedGame(gameName);
        if (managedGame == null) {
            return;
        }

        Game game = managedGame.getGame();
        Player player = getCommunityModePlayer(event.getMember(), event.getChannel(), game);
        Set<Player> combatParticipants = getCombatParticipants((ThreadChannel) event.getChannel(), game);
        if (player == null || !player.isRealPlayer() || !combatParticipants.contains(player)) {
            return;
        }

        String messageText = event.getMessage().getContentRaw();
        Msg said = spokenLine("combat.mirror.said", player, messageText);

        boolean messageMirrored = mirrorMessage(
                (ThreadChannel) event.getChannel(), player, game, recipient -> render(said, recipient, game));
        if (messageMirrored) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), render(spokenLine("combat.mirror.youSaid", player, messageText), player, game));
            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    private static Msg spokenLine(String key, Player player, String messageText) {
        return Msg.of(key)
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                .with("text", Arg.raw(messageText));
    }

    private static String render(Msg msg, Player recipient, Game game) {
        return Texts.getBean().render(msg, Lang.forCorrectChannel(recipient), game);
    }

    public static String combatRollResult(Player player, String rollSubject, int hits, SupportedLanguage lang) {
        Msg msg = Msg.of("combat.mirror.rolledFor")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                .with("subject", Arg.raw(rollSubject))
                .with(
                        "hitResults",
                        Arg.raw(CombatMessageHelper.displayHitResults(hits, lang)
                                .replace("\n", "")));
        return Texts.getBean().render(msg, lang, player.getGame());
    }

    private static boolean isFowCombatThread(Channel eventChannel) {
        String threadName = eventChannel.getName();
        return eventChannel instanceof ThreadChannel && threadName.contains("vs") && threadName.contains("private");
    }

    private static String matchPattern(String input, String regex) {
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(input);
        return matcher.find() ? matcher.group(1).trim() : null;
    }

    private static Player getCommunityModePlayer(Member member, Channel channel, Game game) {
        Player player = game.getPlayer(member.getUser().getId());
        if (game.isCommunityMode()) {
            List<Role> roles = member.getRoles();
            for (Player player2 : game.getPlayers().values()) {
                if (roles.contains(player2.getRoleForCommunity())) {
                    player = player2;
                }
            }
        }
        return TestBedService.resolveActingPlayer(
                game, member, member.getUser().getId(), channel == null ? null : channel.getId(), player);
    }

    private static Set<Player> getCombatParticipants(ThreadChannel combatChannel, Game game) {
        String threadName = combatChannel.getName();
        String systemPos = threadName.split("-")[4];
        Tile tile = game.getTileByPosition(systemPos);

        Player p1 = game.getPlayerFromColorOrFaction(matchPattern(threadName, "(?<=-)([^-]+)(?=-vs-)"));
        Player p2 = game.getPlayerFromColorOrFaction(matchPattern(threadName, "(?<=-vs-)([^-]+)(?=-)"));
        List<Player> playersWithUnits = ButtonHelper.getPlayersWithUnitsInTheSystem(game, tile);
        Set<Player> combatParticipants = new HashSet<>(playersWithUnits);
        if (p1 != null) combatParticipants.add(p1);
        if (p2 != null) combatParticipants.add(p2);

        if (game.isAllianceMode()) {
            for (Player p : playersWithUnits) {
                if (!p.getAllianceMembers().isEmpty()) {
                    for (Player alliancePlayer : game.getRealPlayers()) {
                        if (p.getAllianceMembers().contains(alliancePlayer.getFaction())) {
                            combatParticipants.add(alliancePlayer);
                        }
                    }
                }
            }
        }
        return combatParticipants;
    }

    public static boolean mirrorCombatMessage(
            GenericInteractionCreateEvent event, Player combatPlayer, Game game, String rollSubject, int hits) {
        if (!isFowCombatThread(event.getChannel())) return false;

        Player actualPlayer = combatPlayer.getFaction() != null && !"neutral".equals(combatPlayer.getFaction())
                ? getCommunityModePlayer(event.getMember(), event.getChannel(), game)
                : combatPlayer;
        return mirrorMessage(
                (ThreadChannel) event.getChannel(),
                actualPlayer,
                game,
                recipient -> combatRollResult(combatPlayer, rollSubject, hits, Lang.forCorrectChannel(recipient)));
    }

    public static boolean mirrorMessage(GenericInteractionCreateEvent event, Game game, String message) {
        return mirrorMessage(event, game, recipient -> message);
    }

    public static boolean mirrorMessage(GenericInteractionCreateEvent event, Game game, Msg message) {
        return mirrorMessage(event, game, recipient -> render(message, recipient, game));
    }

    private static boolean mirrorMessage(
            GenericInteractionCreateEvent event, Game game, Function<Player, String> messageFor) {
        if (!isFowCombatThread(event.getChannel())) return false;

        return mirrorMessage(
                (ThreadChannel) event.getChannel(),
                getCommunityModePlayer(event.getMember(), event.getChannel(), game),
                game,
                messageFor);
    }

    private static boolean mirrorMessage(
            ThreadChannel channel, Player player, Game game, Function<Player, String> messageFor) {
        boolean messageMirrored = false;
        String threadName = channel.getName();
        Set<Player> combatParticipants = getCombatParticipants(channel, game);

        for (Player playerOther : game.getRealPlayers()) {
            if (player != null && playerOther == player) {
                continue;
            }
            TextChannel pChannel = playerOther.getPrivateChannel();
            TextChannel pChan = pChannel;
            if (pChan != null) {
                boolean combatParticipant = combatParticipants.contains(playerOther);
                String newMessage = (combatParticipant ? playerOther.getRepresentation(true, true) + " " : "")
                        + messageFor.apply(playerOther);

                List<ThreadChannel> threadChannels = pChan.getThreadChannels();
                for (ThreadChannel threadChannel_ : threadChannels) {
                    if (threadChannel_.getName().equals(threadName) && threadChannel_ != channel) {
                        MessageHelper.sendMessageToChannel(threadChannel_, newMessage);
                        messageMirrored = true;
                        break;
                    }
                }
            }
        }
        return messageMirrored;
    }
}
