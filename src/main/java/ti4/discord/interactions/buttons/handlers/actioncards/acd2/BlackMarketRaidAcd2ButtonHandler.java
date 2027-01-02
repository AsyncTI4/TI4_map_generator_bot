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
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.ExploreEmojis;

@UtilityClass
class BlackMarketRaidAcd2ButtonHandler {

    @ButtonHandler("resolveBlackMarketRaid")
    public static void resolveBlackMarketRaid(Player player, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        int totalFragments = player.getCrf() + player.getHrf() + player.getIrf() + player.getUrf();
        int commandSheetTokens = player.getTacticalCC() + player.getStrategicCC() + player.getFleetCC();
        List<Button> buttons = new ArrayList<>();
        for (int fragsToPurge = 0; fragsToPurge <= Math.min(totalFragments, 3); fragsToPurge++) {
            int tokenCost = 3 - fragsToPurge;
            if (commandSheetTokens < tokenCost) {
                continue;
            }
            Msg label = Msg.of("ac.blackMarketRaidAcd2.cost.button")
                    .with("fragments", fragsToPurge)
                    .with("tokens", tokenCost);
            buttons.add(Buttons.green("resolveBlackMarketRaidStep2_" + fragsToPurge, label, player));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.blackMarketRaidAcd2.cannotResolve")
                            .withPlayer(player)
                            .build(player.getGame()));
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.blackMarketRaidAcd2.chooseFragments")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player.getGame()),
                buttons);
    }

    @ButtonHandler("resolveBlackMarketRaidStep2_")
    public static void resolveBlackMarketRaidStep2(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        int fragsToPurge;
        try {
            fragsToPurge = Integer.parseInt(buttonID.replace("resolveBlackMarketRaidStep2_", ""));
        } catch (NumberFormatException e) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "black_market_raid")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }
        ButtonHelper.deleteMessage(event);

        // Purge relic fragments
        int purged = 0;
        StringBuilder fragMsg = new StringBuilder();
        if (fragsToPurge > 0) {
            List<String> fragments = new ArrayList<>(player.getFragments());
            for (String fragId : fragments) {
                if (purged >= fragsToPurge) break;
                player.removeFragment(fragId);
                game.setNumberOfPurgedFragments(game.getNumberOfPurgedFragments() + 1);
                String emoji = switch (Mapper.getExplore(fragId).getType().toLowerCase()) {
                    case "cultural" -> ExploreEmojis.CFrag.toString();
                    case "industrial" -> ExploreEmojis.IFrag.toString();
                    case "hazardous" -> ExploreEmojis.HFrag.toString();
                    default -> ExploreEmojis.UFrag.toString();
                };
                fragMsg.append(emoji);
                purged++;
            }
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.blackMarketRaidAcd2.resolved")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("count", purged)
                        .with("fragments", fragMsg.toString())
                        .build(game));

        // Prompt player to manually remove command tokens if needed
        int tokenCost = 3 - fragsToPurge;
        if (tokenCost > 0) {
            String tokenMsg = Msg.of("ac.blackMarketRaidAcd2.removeTokens")
                    .withPlayer(player, PlayerForm.UNFOGGED)
                    .with("count", tokenCost)
                    .with("tokens", player.getCCRepresentation())
                    .build(game);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(), tokenMsg, ButtonHelper.getLoseCCButtons(player));
        }

        // Give a button to draw the relic rather than drawing it automatically
        MessageHelper.sendMessageToChannelWithButton(
                player.getCorrectChannel(),
                Msg.of("ac.blackMarketRaidAcd2.useButton")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                Buttons.green(player.factionButtonChecker() + "drawRelic", Msg.of("common.drawRelic.button"), game));
    }
}
