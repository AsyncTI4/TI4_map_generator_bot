package ti4.helpers.thundersedge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ashen.AshenBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.dream.DreamBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.iron.IronBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.netrunners.NetrunnersBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ardentia.ArdentiaBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.verydith.VerydithBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.arvaxi.ArvaxiBreakthroughHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.SecretObjectiveHelper;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.breakthrough.CymiaeBreakthroughService;
import ti4.service.breakthrough.DeorbitBarrageService;
import ti4.service.breakthrough.GledgeBreakthroughService;
import ti4.service.breakthrough.PsychosporeService;
import ti4.service.breakthrough.ResonanceGeneratorService;
import ti4.service.breakthrough.TheIconService;
import ti4.service.breakthrough.VaultsOfTheHeirService;
import ti4.service.breakthrough.VisionariaSelectService;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;

@UtilityClass
public class TeHelperBreakthroughs {
    public static boolean handleBreakthroughExhaust(
            GenericInteractionCreateEvent event, Game game, Player player, String breakthroughID) {
        GameEventService.commit(game, GameEventType.CARD_PLAY_BREAKTHROUGH, player, Map.of("cardId", breakthroughID));
        switch (breakthroughID) {
            case "arvaxibt" -> ArvaxiBreakthroughHandler.postInitialButtons(event, game, player);
            case "arborecbt" -> PsychosporeService.postInitialButtons(event, game, player);
            case "zooidbt" -> {
                ThreadChannel channel = player.getCardsInfoThread();
                String output = player.getRepresentation()
                        + ", please choose a secret objective to discard - the bot will automatically draw a replacement:";
                List<Button> buttons =
                        new ArrayList<>(SecretObjectiveHelper.getSODiscardButtonsWithSuffix(player, "redraw"));
                MessageHelper.sendMessageToChannelWithButtons(channel, output, buttons);
            }
            case "crimsonbt" -> ResonanceGeneratorService.postInitialButtons(event, game, player);
            case "deepwroughtbt" -> VisionariaSelectService.postInitialButtons(event, game, player);
            case "saarbt" -> DeorbitBarrageService.postInitialButtons(game, player);
            case "mahactbt" -> VaultsOfTheHeirService.postInitialButtons(event, game, player);
            case "bastionbt" -> TheIconService.iconStepOne(event, game, player);
            case "edynbt" -> DSHelperBreakthroughs.edynBTStep1(game, player);
            case "bentorbt" -> DSHelperBreakthroughs.bentorBTStep1(game, player);
            case "kolumebt" -> DSHelperBreakthroughs.kolumeBTStep1(game, player);
            case "nokarbt" -> TeHelperActionCards.beginPirates(game, player, "resolveNokarBt", 0, false);
            case "cheiranbt" -> DSHelperBreakthroughs.cheiranBTExhaust(game, player);
            case "cymiaebt" -> CymiaeBreakthroughService.discardActionCards(game, player);
            case "gledgebt" -> GledgeBreakthroughService.offerPlanets(game, player);
            case "ashenbt" -> AshenBreakthroughHandler.postInitialButtons(event, game, player);
            case "dreambt" -> DreamBreakthroughHandler.postDreamBtMoveNexusButtons(event, game, player);
            case "ironbt" -> IronBreakthroughHandler.offerHyperstaticRelaySystems(game, player);
            case "netrunnersbt" -> NetrunnersBreakthroughHandler.offerEmotetTargetButtons(event, game, player);
            case "ardentiabt" -> ArdentiaBreakthroughHandler.startSubjugate(event, game, player);
            case "verydithbt" -> VerydithBreakthroughHandler.verydithBTExhaust(event, game, player);
            case "scrapyardbt" -> ScrapyardBreakthroughHandler.resolveCompactorAction(event, game, player);
            case "oblivionbt" -> OblivionBreakthroughHandler.startCosmicManifestations(event, game, player);
            case "stonebornbt", "stonebornbtunleashed" ->
                StonebornBreakthroughHandler.startRefragment(event, game, player, breakthroughID);
            default -> {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("common.teHelperBreakthroughs.breakthroughEitherDoesNotExhaust")
                                .build(game));
                return false;
            }
        }
        return true;
    }
}
