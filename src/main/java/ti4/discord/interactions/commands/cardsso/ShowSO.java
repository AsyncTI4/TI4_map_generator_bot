package ti4.discord.interactions.commands.cardsso;

import java.util.Map;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.game.SeatNoticeService;
import ti4.service.game.SeatNoticeService.HandCards;
import ti4.service.info.KnownCardsService;
import ti4.service.info.KnownCardsService.KnownCardType;
import ti4.service.info.SecretObjectiveInfoService;

class ShowSO extends GameStateSubcommand {

    ShowSO() {
        super(Constants.SHOW_SO, "Show a chosen Secret Objective to a player", true, true);
        addOptions(new OptionData(
                        OptionType.INTEGER,
                        Constants.SECRET_OBJECTIVE_ID,
                        "Secret objective ID, which is found between ()")
                .setRequired(true));
        addOptions(new OptionData(OptionType.STRING, Constants.TARGET_FACTION_OR_COLOR, "Target faction or color")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color (defaults to you)")
                .setAutoComplete(true));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.ONLY_PHASE,
                "Show only the phase of the secret objective (action/agenda/status). Default false"));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();
        int soIndex = event.getOption(Constants.SECRET_OBJECTIVE_ID).getAsInt();
        String soID = null;
        for (Map.Entry<String, Integer> so : player.getSecrets().entrySet()) {
            if (so.getValue().equals(soIndex)) {
                soID = so.getKey();
            }
        }

        if (soID == null) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("common.noSuchSecretObjectiveId").build(player.getGame()));
            return;
        }

        String info = SecretObjectiveInfoService.getSecretObjectiveRepresentation(soID);
        boolean onlyPhase = event.getOption(Constants.ONLY_PHASE, Boolean.FALSE, OptionMapping::getAsBoolean);
        if (onlyPhase) {
            info = Mapper.getSecretObjective(soID).getPhase();
        }
        Game game = getGame();
        String sb = "Game: " + game.getName() + "\n" + "Player: "
                + player.getUserName() + "\n" + "Showed Secret Objectives:"
                + "\n" + info
                + "\n";

        player.setSecret(soID);

        Player targetPlayer = CommandHelper.getOtherPlayerFromEvent(game, event);
        if (targetPlayer == null) {
            MessageHelper.replyToMessage(
                    event, Msg.of("common.unableDetermineWhoTargetPlayer").build(getGame()));
            return;
        }

        if (!onlyPhase) {
            KnownCardsService.recordCardShown(
                    targetPlayer, player, KnownCardType.SECRET_OBJECTIVE, KnownCardsService.secretObjectiveName(soID));
        }
        MessageHelper.sendMessageToEventChannel(
                event, Msg.of("command.secretObjectiveShownPlayer").build(game));
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);
        MessageHelper.sendMessageToPlayerCardsInfoThread(targetPlayer, sb);
        SeatNoticeService.notifyCardShownByOther(
                event, player, targetPlayer, HandCards.SECRET_OBJECTIVES, KnownCardsService.secretObjectiveName(soID));
    }
}
