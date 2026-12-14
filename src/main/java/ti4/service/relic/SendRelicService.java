package ti4.service.relic;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.iron.IronSalvageRelicHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kairn.KairnBreakthroughHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Helper;
import ti4.helpers.RelicExploreTexts;
import ti4.helpers.RelicHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.RelicModel;

@UtilityClass
public class SendRelicService {

    public static void handleSendRelic(
            GenericInteractionCreateEvent event, Game game, Player player1, Player player2, String relicID) {
        handleSendRelic(event, game, player1, player2, relicID, true);
    }

    public static void handleSendRelic(
            GenericInteractionCreateEvent event,
            Game game,
            Player player1,
            Player player2,
            String relicID,
            boolean resolveGainEffects) {
        if (java.util.Set.of(
                        "beans_research_grant",
                        "beans_temporal_distortion",
                        "beans_buried_supercomputer",
                        "beans_anomalous_energy")
                .contains(relicID)) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("explore.beans.cannotTrade"), game);
            return;
        }
        boolean exhausted = player1.getExhaustedRelics().contains(relicID);
        if ("thetriad".equals(relicID)) {
            exhausted = player1.getExhaustedPlanets().contains("triad");
        }

        // Transfer the relic
        player1.removeRelic(relicID);
        player2.addRelic(relicID);
        if (IronSalvageRelicHandler.isSalvageRelic(relicID)) {
            IronSalvageRelicHandler.onSalvageGained(player2);
        }

        // Remove points etc from p1, then resolve effects for p2
        RelicHelper.resolveRelicLossEffects(game, player1, relicID);
        if (resolveGainEffects) {
            RelicHelper.resolveRelicEffects(event, game, player2, relicID);
        } else {
            KairnBreakthroughHandler.offerRelicGainPrompts(game, player2, relicID);
        }

        // Additionally exhaust the relic after gaining, if applicable
        if (exhausted && !"thetriad".equals(relicID)) player2.addExhaustedRelic(relicID);
        if ("thetriad".equals(relicID)) {
            if (exhausted) player2.exhaustPlanet("triad");
        }

        if (player1.hasRelic(relicID) || !player2.hasRelic(relicID)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean().render(Msg.of("explore.relic.send.checkRelics"), Lang.of(event, game), game));
            return;
        }

        RelicModel relicModel = Mapper.getRelic(relicID);
        Msg sent = RelicExploreTexts.withRaw(
                        RelicExploreTexts.withPlayer(
                                Msg.of("explore.relic.send.sent"), player1, PlayerForm.REPRESENTATION),
                        "receiver",
                        player2.getRepresentation())
                .with("relic", Arg.raw(relicModel.getSimpleRepresentation()));
        MessageHelper.sendMessageToCorrectChannel(player1, sent);
        if (game.isFowMode()) MessageHelper.sendMessageToCorrectChannel(player2, sent);
        Helper.checkEndGame(game, player2);
    }
}
