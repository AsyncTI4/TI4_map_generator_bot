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
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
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
                    event, Texts.getBean().render(Msg.of("common.game.playerLookup"), Lang.of(game), game));
            return;
        }
        Player otherPlayer = CommandHelper.getOtherPlayerFromEvent(game, event);
        if (otherPlayer == null) {
            MessageHelper.replyToMessage(event, "Unable to determine who the target player is.");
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
                    Texts.getBean()
                            .render(
                                    Msg.of("common.addAllianceMember.headsUpAllianceGameMahact")
                                            .with("otherPlayer", String.valueOf(otherPlayer.getRepresentation())),
                                    Lang.of(game),
                                    game));
        }
        if (otherPlayer.hasAbility("edict")) {
            MahactTokenService.addMahactToken(game, otherPlayer, player.getColor());
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.addAllianceMember.headsUpAllianceGameMahactAs")
                                            .with("player", String.valueOf(player.getRepresentation())),
                                    Lang.of(game),
                                    game));
        }
        String msg = Texts.getBean()
                .render(
                        Msg.of("common.action.addAllianceMember.notify")
                                .with("player", player.getRepresentationUnfogged())
                                .with("target", otherPlayer.getRepresentationUnfogged()),
                        Lang.of(game),
                        game);
        MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), msg);
        MessageHelper.sendMessageToChannel(otherPlayer.getCardsInfoThread(), msg);

        MessageHelper.sendMessageToEventChannel(
                event,
                Texts.getBean()
                        .render(
                                Msg.of("common.action.addAllianceMember.allied")
                                        .with("player", otherPlayer.getFaction())
                                        .with("target", player.getFaction()),
                                Lang.of(game),
                                game));

        if (game.getStoredValue("allianceMsgSent").isEmpty()) {
            game.setStoredValue("allianceMsgSent", "Yes");
            String msg2 = Texts.getBean()
                    .render(
                            Msg.of("common.action.addAllianceMember.handbook").with("actor", game.getPing()),
                            Lang.of(game),
                            game);
            if (game.getTableTalkChannel() != null) {
                MessageHelper.sendMessageToChannelAndPin(game.getTableTalkChannel(), msg2);
            }
        }
    }
}
