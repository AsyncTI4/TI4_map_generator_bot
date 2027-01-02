package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperStats;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.MiscEmojis;

@UtilityClass
class MysteriousBrokersAcd2ButtonHandler {

    @ButtonHandler("resolveMysteriousBrokers")
    public static void resolveMysteriousBrokers(Player player, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);

        List<Button> buttons = new ArrayList<>();
        for (String relicId : player.getActualRelics()) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "mysteriousBrokersPurge_" + relicId,
                    Msg.of("common.purge.button")
                            .with("relic", Mapper.getRelic(relicId).localizedName(Lang.of(player))),
                    Lang.of(player.getGame())));
        }
        int tgGain = neighborsNotPassed(player);
        buttons.add(Buttons.blue(
                player.factionButtonChecker() + "mysteriousBrokersTg",
                Msg.of("ac.effect.gain.button").with("count", tgGain),
                Lang.of(player.getGame()),
                MiscEmojis.tg));

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.effect.brokers")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player.getGame()),
                buttons);
    }

    @ButtonHandler("mysteriousBrokersPurge_")
    public static void mysteriousBrokersPurge(Player player, ButtonInteractionEvent event, String buttonID) {
        String relicId = buttonID.replace("mysteriousBrokersPurge_", "");
        if (!player.hasRelic(relicId)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "mysterious_brokers")),
                    player.getGame());
            ButtonHelper.deleteMessage(event);
            return;
        }

        ButtonHelper.deleteMessage(event);

        player.removeRelic(relicId);
        player.removeExhaustedRelic(relicId);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.effect.purgedRelic")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("relic", Arg.model(ModelType.RELIC, relicId))
                        .build(player.getGame()));
        MessageHelper.sendMessageToChannelWithButton(
                player.getCorrectChannel(),
                Msg.of("ac.effect.drawRelic")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player.getGame()),
                Buttons.green(
                        player.factionButtonChecker() + "drawRelic",
                        Msg.of("common.drawRelic.button"),
                        Lang.of(player)));
    }

    @ButtonHandler("mysteriousBrokersTg")
    public static void mysteriousBrokersTg(Player player, Game game, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        int tgGain = neighborsNotPassed(player);
        if (tgGain == 0) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.noGoods")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            return;
        }
        ButtonHelperStats.gainTGs(event, game, player, tgGain, false);
    }

    private static int neighborsNotPassed(Player player) {
        return (int) player.getAbilityNeighbours().stream()
                .filter(p2 -> !p2.isPassed())
                .count();
    }
}
