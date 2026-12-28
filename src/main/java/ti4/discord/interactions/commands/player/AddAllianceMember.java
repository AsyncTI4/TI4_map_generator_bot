package ti4.discord.interactions.commands.player;

import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.abilities.MahactTokenService;

public class AddAllianceMember extends GameStateSubcommand {

    public AddAllianceMember() {
        super(Constants.ADD_ALLIANCE_MEMBER, "Add an alliance member", true, true);
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.TARGET_FACTION_OR_COLOR,
                        "Faction or Color with which you are in an alliance")
                .setAutoComplete(true)
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Player player = getPlayer();
        if (!player.isRealPlayer()) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("common.playerCouldNotFound").build(game));
            return;
        }
        Player otherPlayer = CommandHelper.getOtherPlayerFromEvent(game, event);
        if (otherPlayer == null) {
            MessageHelper.replyToMessage(
                    event, Msg.of("common.unableDetermineWhoTargetPlayer").build(getGame()));
            return;
        }
        makeAlliancePartners(player, otherPlayer, event, game);
    }

    public static void makeAlliancePartners(
            Player player, Player otherPlayer, GenericInteractionCreateEvent event, Game game) {
        String currentMembers = otherPlayer.getAllianceMembers();
        if (!otherPlayer.getAllianceMembers().contains(player.getFaction())) {
            otherPlayer.addAllianceMember(player.getFaction() + player.getAllianceMembers());
        }
        if (!player.getAllianceMembers().contains(otherPlayer.getFaction())) {
            player.addAllianceMember(otherPlayer.getFaction() + currentMembers);
        }
        player.removeOwnedPromissoryNoteByID(player.getColor() + "_an");
        player.removePromissoryNote(player.getColor() + "_an");
        otherPlayer.removeOwnedPromissoryNoteByID(otherPlayer.getColor() + "_an");
        otherPlayer.removePromissoryNote(otherPlayer.getColor() + "_an");
        if (!game.isLiberationC4Mode() && game.getVp() == 10) {
            game.setVp(14);
        }
        for (String leaderID : otherPlayer.getLeaderIDs()) {
            if (leaderID.contains("commander") && !player.hasLeader(leaderID)) {
                if (!leaderID.contains("mahact") && !player.hasAbility("edict")) {
                    player.addLeader(leaderID);
                    if (!leaderID.contains("celdauri")) {
                        game.addFakeCommander(leaderID);
                    }
                    player.getLeader(leaderID).ifPresent(leader -> leader.setLocked(false));
                }
                otherPlayer.getLeader(leaderID).ifPresent(leader -> leader.setLocked(false));
            }
        }
        for (String leaderID : player.getLeaderIDs()) {
            if (leaderID.contains("commander") && !otherPlayer.hasLeader(leaderID)) {
                if (!leaderID.contains("mahact") && !otherPlayer.hasAbility("edict")) {
                    otherPlayer.addLeader(leaderID);
                    if (!leaderID.contains("celdauri")) {
                        game.addFakeCommander(leaderID);
                    }
                    otherPlayer.getLeader(leaderID).ifPresent(leader -> leader.setLocked(false));
                }
                player.getLeader(leaderID).ifPresent(leader -> leader.setLocked(false));
            }
        }
        if (player.hasAbility("edict")) {
            MahactTokenService.addMahactToken(game, player, otherPlayer.getColor());
            MessageHelper.sendMessageToChannel(
                    otherPlayer.getCorrectChannel(),
                    Msg.of("command.addAllianceMember.headsUpAllianceGameMahact")
                            .with("otherPlayer", String.valueOf(otherPlayer.getRepresentation()))
                            .build(game));
        }
        if (otherPlayer.hasAbility("edict")) {
            MahactTokenService.addMahactToken(game, otherPlayer, player.getColor());
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("command.addAllianceMember.headsUpAllianceGameMahactAs")
                            .with("player", String.valueOf(player.getRepresentation()))
                            .build(game));
        }
        String msg = Msg.of("command.addAllianceMember.notify")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .with("target", Arg.player(otherPlayer, PlayerForm.UNFOGGED))
                .build(game);
        MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), msg);
        MessageHelper.sendMessageToChannel(otherPlayer.getCardsInfoThread(), msg);

        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("command.addAllianceMember.allied")
                        .with("player", otherPlayer.getFaction())
                        .with("target", player.getFaction())
                        .build(game));

        if (Lang.of(game).isEnglish() && game.getStoredValue("allianceMsgSent").isEmpty()) {
            game.setStoredValue("allianceMsgSent", "Yes");
            String msg2 = Msg.of("command.addAllianceMember.handbook")
                    .with("actor", game.getPing())
                    .build(game);
            if (game.getTableTalkChannel() != null) {
                MessageHelper.sendMessageToChannelAndPin(game.getTableTalkChannel(), msg2);
            }
        }
    }
}
