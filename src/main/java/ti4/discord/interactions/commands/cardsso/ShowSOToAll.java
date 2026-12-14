package ti4.discord.interactions.commands.cardsso;

import java.util.Map;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.info.KnownCardsService;
import ti4.service.info.KnownCardsService.KnownCardType;
import ti4.service.info.SecretObjectiveInfoService;

class ShowSOToAll extends GameStateSubcommand {

    ShowSOToAll() {
        super(Constants.SHOW_TO_ALL, "Show a secret objective to all players", true, true);
        addOptions(new OptionData(
                        OptionType.INTEGER,
                        Constants.SECRET_OBJECTIVE_ID,
                        "Secret objective ID, which is found between ()")
                .setRequired(true));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.ONLY_PHASE,
                "Show only the phase of the secret objective (action/agenda/status). Default false"));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        int soIndex = event.getOption(Constants.SECRET_OBJECTIVE_ID).getAsInt();
        String soID = null;
        boolean scored = false;
        Player player = getPlayer();
        for (Map.Entry<String, Integer> so : player.getSecrets().entrySet()) {
            if (so.getValue().equals(soIndex)) {
                soID = so.getKey();
                break;
            }
        }
        if (soID == null) {
            for (Map.Entry<String, Integer> so : player.getSecretsScored().entrySet()) {
                if (so.getValue().equals(soIndex)) {
                    soID = so.getKey();
                    scored = true;
                    break;
                }
            }
        }
        boolean onlyPhase = event.getOption(Constants.ONLY_PHASE) != null
                && event.getOption(Constants.ONLY_PHASE).getAsBoolean();
        if (soID == null) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(Msg.of("common.game.secretRetry"), Lang.of(player.getGame()), player.getGame()));
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Game: ").append(getGame().getName()).append('\n');
        sb.append("Player: ").append(player.getUserName()).append('\n');
        if (scored) {
            sb.append("Showed Scored Secret Objectives:").append('\n');
        } else {
            sb.append("Showed Secret Objectives:").append('\n');
        }
        String info = SecretObjectiveInfoService.getSecretObjectiveRepresentation(soID);
        if (onlyPhase) {
            info = Mapper.getSecretObjective(soID).getPhase();
        }
        sb.append(info).append('\n');
        if (!scored) {
            player.setSecret(soID);
            if (!onlyPhase) {
                KnownCardsService.recordCardShownToAll(
                        getGame(), player, KnownCardType.SECRET_OBJECTIVE, KnownCardsService.secretObjectiveName(soID));
            }
        }
        MessageHelper.sendMessageToEventChannel(event, sb.toString());
    }
}
