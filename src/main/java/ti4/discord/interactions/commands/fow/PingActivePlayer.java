package ti4.discord.interactions.commands.fow;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.metadata.AutoPingMetadataManager;
import ti4.service.fow.GMService;

class PingActivePlayer extends GameStateSubcommand {

    private static final long PING_COOLDOWN = 28_800_000; // (1000 * 60 * 60 * 8); //eight hours

    public PingActivePlayer() {
        super(Constants.PING_ACTIVE_PLAYER, "Ping the active player in this game", true, true);
    }

    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();

        String playerID = game.getActivePlayerID();
        if (playerID == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.game.noActive"), Lang.of(game), game));
            return;
        }
        Player activePlayer = game.getPlayer(playerID);
        if (activePlayer == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.game.noActive"), Lang.of(game), game));
            return;
        }

        if (!game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.pingActivePlayer.notFogWarGameJust")
                                            .with(
                                                    "activePlayer",
                                                    String.valueOf(activePlayer.getRepresentationNoPing())),
                                    Lang.of(game),
                                    game));
            return;
        }

        Player playerThatRanCommand = getPlayer();
        boolean samePlayer = playerThatRanCommand.getUserID().equalsIgnoreCase(activePlayer.getUserID());

        long latestPingMilliseconds = 0;
        AutoPingMetadataManager.AutoPing autoPing = AutoPingMetadataManager.getLatestAutoPing(game.getName());
        if (autoPing != null) {
            latestPingMilliseconds = autoPing.lastPingTimeEpochMilliseconds();
        } else if (game.getLastActivePlayerChange() != null) {
            latestPingMilliseconds = game.getLastActivePlayerChange().getTime();
        }

        String isAfk = activePlayer.isAFK() ? "yes" : "no";
        long milliSinceLastPing = System.currentTimeMillis() - latestPingMilliseconds;
        if (!game.getPlayersWithGMRole().contains(playerThatRanCommand)
                && milliSinceLastPing < PING_COOLDOWN
                && !samePlayer) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.pingActivePlayer.activePlayerWasPingedRecently")
                                            .with("isAfk", isAfk),
                                    Lang.of(game),
                                    game));
        } else {
            String ping = Texts.getBean()
                    .render(
                            Msg.of("setup.pingActivePlayer.reminder")
                                    .with("player", activePlayer.getRepresentationUnfogged()),
                            Lang.of(game),
                            game);
            if (game.isFowMode()) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("setup.pingActivePlayer.sent")
                                                .with(
                                                        "player",
                                                        event.getChannelIdLong()
                                                                        == GMService.getGMChannel(game)
                                                                                .getIdLong()
                                                                ? activePlayer.getRepresentationUnfoggedNoPing()
                                                                : Texts.getBean()
                                                                        .render(
                                                                                Msg.of(
                                                                                        "setup.pingActivePlayer.anonymous"),
                                                                                Lang.of(game),
                                                                                game))
                                                .with("isAfk", isAfk),
                                        Lang.of(game),
                                        game));
                MessageHelper.sendPrivateMessageToPlayer(activePlayer, game, ping);
            } else {
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), ping);
            }
            AutoPingMetadataManager.addPing(game.getName());
        }
    }
}
