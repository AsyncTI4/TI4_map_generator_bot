package ti4.helpers.omega_phase;

import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AgendaHelper;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.objectives.CustomObjective;

public final class VoiceOfTheCouncilHelper {
    public static void ResetVoiceOfTheCouncil(Game game) {
        // Clean everything in case it got put somewhere weird
        game.getLaws().remove(Constants.VOICE_OF_THE_COUNCIL_ID);
        game.getLawsInfo().remove(Constants.VOICE_OF_THE_COUNCIL_ID);
        game.getDiscardAgendas().remove(Constants.VOICE_OF_THE_COUNCIL_ID);
        game.getAgendas().remove(Constants.VOICE_OF_THE_COUNCIL_ID);

        game.addLaw(Constants.VOICE_OF_THE_COUNCIL_ID, null);

        game.removeCustomPO(CustomObjective.VOICE_OF_THE_COUNCIL);

        game.addCustomPO(CustomObjective.VOICE_OF_THE_COUNCIL, 1);
    }

    public static void ElectVoiceOfTheCouncil(Game game, Player player) {
        var lawID = game.getLaws().get(Constants.VOICE_OF_THE_COUNCIL_ID);
        var poID = game.revealedIndex(CustomObjective.VOICE_OF_THE_COUNCIL);
        if (lawID == null || poID == null) {
            MessageHelper.sendMessageToChannel(
                    game.getActionsChannel(),
                    Msg.of("setup.voiceOfTheCouncil.cannotElectVoiceCouncilMissing")
                            .build(game));
            return;
        }

        var previousElectee = game.getLawsInfo().get(Constants.VOICE_OF_THE_COUNCIL_ID);
        game.customPOKey(CustomObjective.VOICE_OF_THE_COUNCIL).ifPresent(game.getScoredPublicObjectives()::remove);
        game.reviseLaw(lawID, player.getFaction());
        game.scorePublicObjective(player.getUserID(), poID);

        Msg previous = Msg.EMPTY;
        if (previousElectee != null && !previousElectee.equalsIgnoreCase(player.getFaction())) {
            previous = Msg.of("setup.voiceOfTheCouncil.replaced")
                    .withPlayer(game.getPlayerFromColorOrFaction(previousElectee));
        }
        MessageHelper.sendMessageToChannel(
                game.getActionsChannel(),
                Msg.of("setup.voiceOfTheCouncil.elected")
                        .with("previous", previous)
                        .withPlayer(player)
                        .build(game));
        Helper.checkEndGame(game, player);
    }

    public static void RevealVoiceOfTheCouncil(Game game, GenericInteractionCreateEvent event) {
        game.revealAgenda(Constants.VOICE_OF_THE_COUNCIL_ID, true);
        game.customPOKey(CustomObjective.VOICE_OF_THE_COUNCIL).ifPresent(game.getScoredPublicObjectives()::remove);

        game.putAgendaBackIntoDeckOnTop(Constants.VOICE_OF_THE_COUNCIL_ID);
        AgendaHelper.revealAgenda(event, false, game, event.getMessageChannel());
    }
}
