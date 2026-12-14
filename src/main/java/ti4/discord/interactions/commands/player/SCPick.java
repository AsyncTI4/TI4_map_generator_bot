package ti4.discord.interactions.commands.player;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.game.StartPhaseService;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.player.PlayerStatsService;
import ti4.service.strategycard.PickStrategyCardService;

class SCPick extends GameStateSubcommand {

    public SCPick() {
        super(Constants.SC_PICK, "Pick a strategy card", true, true);
        addOptions(new OptionData(OptionType.INTEGER, Constants.STRATEGY_CARD, "Strategy card initiative number")
                .setRequired(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color for which you set stats")
                        .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();

        Collection<Player> activePlayers = game.getRealPlayers();
        if (activePlayers.isEmpty()) {
            MessageHelper.sendMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("common.game.activeMissing"), Lang.of(game), game));
            return;
        }

        int maxSCsPerPlayer = game.getStrategyCardsPerPlayer();
        if (maxSCsPerPlayer <= 0) maxSCsPerPlayer = 1;

        Player player = getPlayer();
        int playerSCCount = player.getSCs().size();
        if (playerSCCount >= maxSCsPerPlayer) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.sCPick.playerMayNotPickAnother")
                                            .with("maxSCsPerPlayer", String.valueOf(maxSCsPerPlayer)),
                                    Lang.of(game),
                                    game));
            return;
        }

        OptionMapping option = event.getOption(Constants.STRATEGY_CARD);
        int scPicked = option.getAsInt();

        boolean pickSuccessful = PlayerStatsService.pickSC(event, game, player, option);
        Set<Integer> playerSCs = player.getSCs();
        if (!pickSuccessful) {
            MessageHelper.sendMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("common.game.noStrategy"), Lang.of(game), game));
            return;
        }
        // ONLY DEAL WITH EXTRA PICKS IF IN FoW
        if (playerSCs.isEmpty()) {
            MessageHelper.sendMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("common.game.noStrategy"), Lang.of(game), game));
            return;
        }
        if (MegagameGroupService.isActive(game)) {
            if (!game.getStoredValue("exhaustedSC" + scPicked).isEmpty()) {
                game.getRealPlayers().forEach(p2 -> p2.addFollowedSC(scPicked));
            }
            PickStrategyCardService.secondHalfOfSCPick(event, player, game, scPicked);
            return;
        }
        secondHalfOfSCPick(event, player, game, scPicked);
    }

    private static void secondHalfOfSCPick(
            GenericInteractionCreateEvent event, Player player, Game game, int scPicked) {
        boolean isFowPrivateGame = FoWHelper.isPrivateGame(game, event);

        String msgExtra = "";
        boolean allPicked = true;
        Player privatePlayer = null;
        List<Player> activePlayers = PickStrategyCardService.getSCPickOrder(game);
        int maxSCsPerPlayer = game.getStrategyCardsPerPlayer();
        if (maxSCsPerPlayer < 1) {
            maxSCsPerPlayer = 1;
        }
        if (!game.getStoredValue("exhaustedSC" + scPicked).isEmpty()) {
            game.setSCPlayed(scPicked, Boolean.TRUE);
            for (Player p2 : game.getRealPlayers()) {
                p2.addFollowedSC(scPicked);
            }
        }

        boolean nextCorrectPing = false;
        Queue<Player> players = new ArrayDeque<>(activePlayers);
        while (players.iterator().hasNext() && player.isRealPlayer()) {
            Player currentPlayer = players.poll();
            if (currentPlayer == player) {
                nextCorrectPing = true;
            }
            if (currentPlayer == null || !currentPlayer.isRealPlayer()) {
                continue;
            }
            int playerScCount = currentPlayer.getSCs().size();
            if (nextCorrectPing && playerScCount < maxSCsPerPlayer && currentPlayer.getFaction() != null) {
                msgExtra += currentPlayer.getRepresentationUnfogged() + " is up to pick their strategy card.";
                game.setPhaseOfGame("strategy");
                privatePlayer = currentPlayer;
                allPicked = false;
                break;
            }

            if (playerScCount < maxSCsPerPlayer && currentPlayer.getFaction() != null) {
                players.add(currentPlayer);
            }
        }

        // SEND EXTRA MESSAGE
        if (isFowPrivateGame) {
            if (!allPicked) {
                MessageHelper.sendMessageToChannel(privatePlayer.getPrivateChannel(), msgExtra);
                game.updateActivePlayer(privatePlayer);
                game.setPhaseOfGame("strategy");
                MessageHelper.sendMessageToChannelWithButtons(
                        privatePlayer.getPrivateChannel(),
                        Texts.getBean().render(Msg.of("common.game.pickStrategy"), Lang.of(game), game),
                        Helper.getRemainingSCButtons(game, privatePlayer));
            }
        } else {
            if (!allPicked) {
                game.updateActivePlayer(privatePlayer);
                game.setPhaseOfGame("strategy");
                PickStrategyCardService.checkForForcePickLastStratCard(event, privatePlayer, game, msgExtra);
            }
        }
        if (allPicked) {
            StartPhaseService.startActionPhase(event, game);
        }
    }
}
