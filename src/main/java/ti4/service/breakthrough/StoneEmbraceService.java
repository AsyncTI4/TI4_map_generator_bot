package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.Helper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.StrategyCardModel;
import ti4.service.button.ReactionService;
import ti4.service.emoji.FactionEmojis;
import ti4.service.strategycard.StrategyCardMessageService;

@UtilityClass
public class StoneEmbraceService {

    public boolean canUseStoneEmbrace(Player khrask, Player primary, StrategyCardModel scModel) {
        if (scModel == null || scModel.usesAutomationForSCID("pok1leadership")) return false;
        if (!khrask.hasTech("dskhrag")) return false;
        return !khrask.getReadiedPlanets().isEmpty();
    }

    public void serveStoneEmbraceButtons(Game game, Player player, int sc) {
        Player primary = game.getPlayerFromSC(sc);
        StrategyCardModel scModel = game.getStrategyCardModelByInitiative(sc).orElse(null);
        if (!canUseStoneEmbrace(player, primary, scModel)) return;

        String msg = Msg.of("scs.stone.offer")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .with("card", scModel.localizedName(Lang.of(player)))
                .build(player);
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getReadiedPlanets()) {
            buttons.add(Buttons.green(
                    "stoneEmbraceFollow_" + sc + "_" + planet,
                    Msg.of("common.exhaust.button")
                            .with("planet", Helper.getPlanetRepresentation(planet, game))
                            .build(player)));
        }
        buttons.add(Buttons.doneDeleteButtons(Lang.of(game))
                .withLabel(Msg.of("scs.stone.decline.button").build(player))
                .withEmoji(FactionEmojis.khrask.asEmoji()));
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
    }

    @ButtonHandler("stoneEmbraceFollow_")
    private void followWithMindsieve(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        int sc = Integer.parseInt(buttonID.split("_")[1]);
        String planet = buttonID.split("_")[2];
        StrategyCardModel scModel = game.getStrategyCardModelByInitiative(sc).orElse(null);
        if (!player.getFollowedSCs().contains(sc))
            ButtonHelperFactionSpecific.resolveVadenSCDebt(player, sc, game, event);
        player.addFollowedSC(sc, event);
        StrategyCardMessageService.getStrategyCardMessage(game.getName(), game.getRound(), sc)
                .ifPresent(scMessage ->
                        ReactionService.addReaction(player, false, null, null, scMessage.messageId(), game));
        player.exhaustPlanet(planet);
        MessageChannel channel =
                game.isFowMode() ? player.getCorrectChannel() : ButtonHelper.getSCFollowChannel(game, player, sc);
        MessageHelper.sendMessageToChannel(
                channel,
                Msg.of("scs.stone.used")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("card", scModel.localizedName(Lang.of(game)))
                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }
}
