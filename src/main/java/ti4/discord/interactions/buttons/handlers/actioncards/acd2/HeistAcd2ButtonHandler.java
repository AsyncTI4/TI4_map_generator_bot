package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.MiscEmojis;

@UtilityClass
class HeistAcd2ButtonHandler {

    @ButtonHandler("resolveHeist")
    public static void resolveHeist(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            String id = player.factionButtonChecker() + "heistStep2_" + p2.getFaction() + "_2";
            buttons.add(Buttons.gray(id, p2.getLocalizedColorName()).withEmoji(Emoji.fromFormatted(p2.fogSafeEmoji())));
        }
        buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));

        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.heistAcd2.chooseTarget")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("heistStep2_")
    public static void heistStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String payload = buttonID.replace("heistStep2_", "");
        int separator = payload.lastIndexOf('_');
        Player p2 = separator < 0 ? null : game.getPlayerFromColorOrFaction(payload.substring(0, separator));
        int remaining = separator < 0 ? 0 : parseInt(payload.substring(separator + 1));
        ButtonHelper.deleteMessage(event);
        if (p2 == null || remaining <= 0) {
            return;
        }

        List<Button> buttons = new ArrayList<>();
        for (String fragId : p2.getFragments()) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "heistTake_" + p2.getFaction() + "_frag-" + fragId + "_"
                            + remaining,
                    Msg.of("faction.yssaril.hero.take.button").with("card", fragmentLabel(fragId)),
                    game,
                    fragmentEmoji(fragId)));
        }
        if (p2.getTg() > 0) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "heistTake_" + p2.getFaction() + "_tg_" + remaining,
                    Msg.of("ac.heistAcd2.takeTradeGood.button"),
                    game,
                    MiscEmojis.tg));
        }
        if (p2.getCommodities() > 0) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "heistTake_" + p2.getFaction() + "_comm_" + remaining,
                    Msg.of("ac.heistAcd2.takeCommodity.button"),
                    game,
                    MiscEmojis.comm));
        }

        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.heistAcd2.nothingToTake")
                            .withPlayer(p2, PlayerForm.REPRESENTATION_NO_PING)
                            .build(game));
            return;
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.heistAcd2.chooseItem")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("target", Arg.player(p2, PlayerForm.REPRESENTATION_NO_PING))
                        .with("count", remaining)
                        .build(game),
                buttons);
    }

    @ButtonHandler("heistTake_")
    public static void heistTake(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.replace("heistTake_", "").split("_");
        if (parts.length < 3) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        Player p2 = game.getPlayerFromColorOrFaction(parts[0]);
        String kind = parts[1];
        int remaining = parseInt(parts[2]);
        ButtonHelper.deleteMessage(event);
        if (p2 == null || remaining <= 0) {
            return;
        }

        Msg took;
        if (kind.startsWith("frag-")) {
            String fragId = kind.substring("frag-".length());
            if (!p2.getFragments().contains(fragId)) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "heist")),
                        game);
                return;
            }
            p2.removeFragment(fragId);
            player.addFragment(fragId);
            took = Msg.of("ac.heistAcd2.tookFragment")
                    .with("emoji", fragmentEmoji(fragId))
                    .with("fragment", fragmentLabel(fragId));
        } else if ("tg".equals(kind)) {
            if (p2.getTg() <= 0) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "heist")),
                        game);
                return;
            }
            p2.setTg(p2.getTg() - 1);
            player.setTg(player.getTg() + 1);
            took = Msg.of("ac.heistAcd2.tookTradeGood").with("tg", MiscEmojis.tg);
        } else if ("comm".equals(kind)) {
            if (p2.getCommodities() <= 0) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "heist")),
                        game);
                return;
            }
            p2.setCommodities(p2.getCommodities() - 1);
            // Commodities taken from another player become trade goods.
            player.setTg(player.getTg() + 1);
            took = Msg.of("ac.heistAcd2.tookCommodity")
                    .with("commodity", MiscEmojis.comm)
                    .with("tg", MiscEmojis.tg);
        } else {
            return;
        }

        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                took.withPlayer(player, PlayerForm.UNFOGGED)
                        .with("target", Arg.player(p2, PlayerForm.REPRESENTATION_NO_PING))
                        .build(game));

        if (remaining > 1) {
            heistStep2(player, game, event, "heistStep2_" + p2.getFaction() + "_" + (remaining - 1));
        }
    }

    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static Msg fragmentLabel(String fragId) {
        return switch (Mapper.getExplore(fragId).getType().toLowerCase()) {
            case "cultural" -> Msg.of("ac.effect.cultural");
            case "industrial" -> Msg.of("ac.effect.industrial");
            case "hazardous" -> Msg.of("ac.effect.hazardous");
            default -> Msg.of("ac.effect.unknown");
        };
    }

    private static String fragmentEmoji(String fragId) {
        return switch (Mapper.getExplore(fragId).getType().toLowerCase()) {
            case "cultural" -> ExploreEmojis.CFrag.toString();
            case "industrial" -> ExploreEmojis.IFrag.toString();
            case "hazardous" -> ExploreEmojis.HFrag.toString();
            default -> ExploreEmojis.UFrag.toString();
        };
    }
}
