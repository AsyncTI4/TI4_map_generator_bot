package ti4.service.unit;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.RegexHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.combat.CombatRollService;
import ti4.service.emoji.UnitEmojis;
import ti4.service.regex.RegexService;

@UtilityClass
public class HacanFlagshipService {

    public static void startHacanFlagshipNormal(
            GenericInteractionCreateEvent event, Game game, Player player, Tile tile, int amount) {
        if (player.getTg() == 0 && amount > 0) {
            String message = player.getRepresentation() + ", you would have been able to score up to ";
            message += amount + " extra hits, but you don't have any trade goods :(";
            if (game.isFowMode()) {
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
            } else {
                MessageHelper.sendMessageToEventChannel(event, message);
            }
        } else if (amount > 0) {
            sendHacanFlagshipButtons(event, game, player, tile.getPosition(), amount, 0);
        }
    }

    private static Button hacanFSButton(Player player, String pos, int misses, int hits, int added) {
        String id = player.factionButtonChecker() + "hacanFlagship_" + pos + "_" + misses + "_" + hits;
        Msg label =
                Msg.of("common.hacanFlagship.add.button").with("count", added).with("flagship", flagship());
        return Buttons.green(id, label, Lang.of(player), UnitEmojis.flagship);
    }

    private static Arg.Value flagship() {
        return Arg.model(ModelType.UNIT, "hacan_flagship");
    }

    private static void sendHacanFlagshipButtons(
            GenericInteractionCreateEvent event, Game game, Player player, String pos, int nearMisses, int hitsSoFar) {
        List<Button> buttons = new ArrayList<>();
        if (hitsSoFar > 0) {
            String id = "hacanFlagship_" + pos + "_" + (nearMisses + hitsSoFar) + "_0";
            buttons.add(Buttons.gray(id, Msg.of("common.hacanFlagship.startOver.button"), Lang.of(game)));
        }

        int tot = hitsSoFar + nearMisses;
        int mostHits = Math.min(tot, player.getTg());
        int amtRemaining = Math.min(tot - hitsSoFar, player.getTg() - hitsSoFar);
        // +1 hit button
        if (amtRemaining >= 1) {
            buttons.add(hacanFSButton(player, pos, nearMisses - 1, hitsSoFar + 1, 1));
        }
        // +5 hits button (if applicable)
        if (amtRemaining >= 6) {
            buttons.add(hacanFSButton(player, pos, nearMisses - 5, hitsSoFar + 5, 5));
        }
        // max hits button
        if (amtRemaining >= 2) {
            buttons.add(hacanFSButton(player, pos, tot - mostHits, mostHits, amtRemaining));
        }
        if (hitsSoFar > 0) {
            String id = "hacanFlagshipFinish_" + pos + "_" + hitsSoFar;
            buttons.add(Buttons.red(
                    id, Msg.of("common.hacanFlagship.finish.button").with("count", hitsSoFar), Lang.of(game)));
        }
        Msg closeLabel = Msg.of(hitsSoFar > 0 ? "common.cancel.button" : "common.decline.button");
        buttons.add(Buttons.doneDeleteButtons(Lang.of(game)).withLabel(closeLabel.build(game)));

        String message = Msg.of("common.hacanFlagship.prompt")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                .with("dice", String.valueOf(tot))
                .with("flagship", flagship())
                .with("fog", game.isFowMode() ? "yes" : "no")
                .with("tg", String.valueOf(player.getTg()))
                .build(game);
        if (game.isFowMode()) {
            MessageHelper.sendMessageToCorrectChannel(
                    player,
                    Msg.of("common.hacanFlagship.fogTradeGoods")
                            .with("tg", String.valueOf(player.getTg()))
                            .with("flagship", flagship()));
        }
        MessageHelper.sendMessageToEventChannelWithButtons(event, message, buttons);
    }

    @ButtonHandler("hacanFlagship_")
    private static void hacanFlagshipEditing(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String rx = "hacanFlagship_" + RegexHelper.posRegex() + "_" + RegexHelper.intRegex("misses") + "_"
                + RegexHelper.intRegex("hits");
        RegexService.runMatcher(rx, buttonID, matcher -> {
            int misses = Integer.parseInt(matcher.group("misses"));
            int hits = Integer.parseInt(matcher.group("hits"));
            String pos = matcher.group("pos");
            sendHacanFlagshipButtons(event, game, player, pos, misses, hits);
            ButtonHelper.deleteMessage(event);
        });
    }

    @ButtonHandler("hacanFlagshipFinish_")
    private static void hacanFlagshipFinish(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String rx = "hacanFlagshipFinish_" + RegexHelper.posRegex() + "_" + RegexHelper.intRegex("hits");
        RegexService.runMatcher(rx, buttonID, matcher -> {
            int hits = Integer.parseInt(matcher.group("hits"));
            Tile tile = game.getTileByPosition(matcher.group("pos"));

            String playersInCombat = game.getStoredValue("factionsInCombat");
            if (!playersInCombat.isBlank() && playersInCombat.contains(player.getFaction())) {
                for (Player opponent : game.getRealPlayersExcludingThis(player)) {
                    if (playersInCombat.contains(opponent.getFaction())) {
                        CombatRollService.sendSpaceAssignHitsButtons(event, game, opponent, tile, hits);
                        break;
                    }
                }
            }

            String gain = player.gainTG(-1 * hits);
            String msg = Msg.of("common.hacanFlagship.spent")
                    .with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                    .with("hits", hits)
                    .with("gain", Arg.raw(game.isFowMode() ? "" : " " + gain))
                    .build(game);
            MessageHelper.sendMessageToEventChannel(event, msg);

            ButtonHelper.deleteMessage(event);
        });
    }

    @ButtonHandler("hacanFlagshipThalnos_")
    private static void hacanFlagshipThalnos() {
        // This is a whole other can of worms
    }
}
